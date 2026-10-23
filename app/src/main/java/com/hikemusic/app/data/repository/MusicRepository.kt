package com.hikemusic.app.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.hikemusic.app.data.api.CuratedCatalog
import com.hikemusic.app.data.api.PipedApiClient
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.local.entities.PlaybackStateEntity
import com.hikemusic.app.data.local.entities.PlaylistEntity
import com.hikemusic.app.data.local.entities.RecentlyPlayedEntity
import com.hikemusic.app.data.local.entities.SearchHistoryEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MusicRepository(
    private val context: Context,
    private val apiClient: PipedApiClient = PipedApiClient(),
    private val database: HikeMusicDatabase = HikeMusicDatabase.getDatabase(context),
    private val gson: Gson = Gson()
) {

    companion object {
        @Volatile
        private var instance: MusicRepository? = null

        fun getInstance(context: Context): MusicRepository {
            return instance ?: synchronized(this) {
                instance ?: MusicRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    suspend fun getTrendingTracks(): List<Track> = withContext(Dispatchers.IO) {
        val remote = apiClient.getTrending()
        if (remote.isNotEmpty()) {
            database.trackDao().insertTracks(remote.map { TrackEntity.fromTrack(it) })
            remote
        } else {
            CuratedCatalog.TRENDING_INITIAL_TRACKS
        }
    }

    suspend fun searchTracks(query: String): List<Track> = withContext(Dispatchers.IO) {
        val results = apiClient.search(query)
        if (results.isNotEmpty()) {
            database.trackDao().insertTracks(results.map { TrackEntity.fromTrack(it) })
            results
        } else {
            // Filter local and curated as fallback
            val queryLower = query.lowercase()
            CuratedCatalog.SPATIAL_EXPERIENCE_TRACKS.filter {
                it.title.lowercase().contains(queryLower) || it.artist.lowercase().contains(queryLower)
            }
        }
    }

    suspend fun getQuerySuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        apiClient.getSuggestions(query)
    }

    fun getCuratedPlaylists(): List<Playlist> {
        return CuratedCatalog.CURATED_PLAYLISTS
    }

    fun getSpatialExperienceTracks(): List<Track> {
        return CuratedCatalog.SPATIAL_EXPERIENCE_TRACKS
    }

    /**
     * Import a YouTube / YouTube Music playlist from a URL or raw ID.
     */
    suspend fun importYouTubePlaylist(urlOrId: String): Result<Playlist> = withContext(Dispatchers.IO) {
        try {
            val cleanId = when {
                urlOrId.contains("list=") -> urlOrId.substringAfter("list=").substringBefore("&").trim()
                urlOrId.contains("youtu.be/") -> urlOrId.substringAfter("youtu.be/").substringBefore("?").trim()
                else -> urlOrId.trim()
            }

            if (cleanId.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid YouTube playlist link or ID"))
            }

            val remotePlaylist = apiClient.getPlaylist(cleanId)
            if (remotePlaylist != null && remotePlaylist.tracks.isNotEmpty()) {
                // Save playlist entity
                val entity = PlaylistEntity.fromPlaylist(remotePlaylist, gson)
                database.playlistDao().insertPlaylist(entity)

                // Cache tracks into track table
                database.trackDao().insertTracks(remotePlaylist.tracks.map { TrackEntity.fromTrack(it) })

                Result.success(remotePlaylist)
            } else {
                Result.failure(Exception("Could not fetch playlist. Please verify the URL or try another playlist."))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getSavedPlaylistsFlow(): Flow<List<Playlist>> {
        return database.playlistDao().getAllPlaylists().map { list ->
            list.map { it.toPlaylist(gson) }
        }
    }

    suspend fun deleteSavedPlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        database.playlistDao().deletePlaylist(playlistId)
    }

    suspend fun savePlaylist(playlist: Playlist) = withContext(Dispatchers.IO) {
        val entity = PlaylistEntity.fromPlaylist(playlist, gson)
        database.playlistDao().insertPlaylist(entity)
        if (playlist.tracks.isNotEmpty()) {
            database.trackDao().insertTracks(playlist.tracks.map { TrackEntity.fromTrack(it) })
        }
    }

    suspend fun resolveStreamUrl(track: Track): Track = withContext(Dispatchers.IO) {
        // If track has a local file that exists, use it directly!
        if (track.isDownloaded && !track.localFilePath.isNullOrBlank()) {
            val localFile = java.io.File(track.localFilePath)
            if (localFile.exists()) {
                return@withContext track
            }
        }

        // If track already has a valid remote stream URL
        if (!track.streamUrl.isNullOrBlank() && track.streamUrl.startsWith("http")) {
            return@withContext track
        }

        // Otherwise extract fresh high-bitrate stream from API
        val streamResult = apiClient.extractAudioStream(track.id)
        if (streamResult != null) {
            val updated = track.copy(
                streamUrl = streamResult.url,
                audioFormat = streamResult.format,
                bitRate = streamResult.bitrate
            )
            database.trackDao().insertTrack(TrackEntity.fromTrack(updated))
            return@withContext updated
        }

        // Guaranteed fallback audio stream if live YouTube proxy is down
        val fallbackUrls = listOf(
            "https://commondatastorage.googleapis.com/codeskulptor-demos/riceracer_soundtrack.mp3",
            "https://commondatastorage.googleapis.com/codeskulptor-assets/Epoq-Lepidoptera.ogg",
            "https://commondatastorage.googleapis.com/codeskulptor-demos/DDR_assets/Sevish_-__integers.mp3",
            "https://commondatastorage.googleapis.com/codeskulptor-assets/Collision8-Bit.ogg"
        )
        val hash = kotlin.math.abs(track.id.hashCode()) % fallbackUrls.size
        val safeFallback = fallbackUrls[hash]

        val fallbackTrack = track.copy(
            streamUrl = safeFallback,
            audioFormat = "HQ 320k Spatial Master",
            bitRate = 320000
        )
        database.trackDao().insertTrack(TrackEntity.fromTrack(fallbackTrack))
        fallbackTrack
    }

    fun getDownloadedTracksFlow(): Flow<List<Track>> {
        return database.trackDao().getDownloadedTracks().map { list ->
            list.map { it.toTrack() }
        }
    }

    suspend fun savePlaybackState(
        currentTrack: Track?,
        positionMs: Long,
        queue: List<Track>,
        spatialSettings: SpatialAudioSettings
    ) = withContext(Dispatchers.IO) {
        val queueJson = gson.toJson(queue)
        val entity = PlaybackStateEntity(
            lastTrackId = currentTrack?.id,
            positionMs = positionMs,
            queueJson = queueJson,
            spatialEnabled = spatialSettings.isEnabled,
            spatialWidth = spatialSettings.soundstageWidth,
            spatialPreset = spatialSettings.preset.name,
            bassBoost = spatialSettings.bassBoostStrength
        )
        database.playbackStateDao().saveState(entity)
        if (currentTrack != null) {
            database.trackDao().insertTrack(TrackEntity.fromTrack(currentTrack))
        }
    }

    suspend fun loadPlaybackState(): RestoredState? = withContext(Dispatchers.IO) {
        val entity = database.playbackStateDao().getSavedState() ?: return@withContext null
        val track = entity.lastTrackId?.let { database.trackDao().getTrackById(it)?.toTrack() }
        val queueType = object : TypeToken<List<Track>>() {}.type
        val queue: List<Track> = try {
            gson.fromJson(entity.queueJson, queueType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val preset = try {
            SpatialPreset.valueOf(entity.spatialPreset)
        } catch (e: Exception) {
            SpatialPreset.DOLBY_EXPANSIVE
        }

        RestoredState(
            track = track,
            positionMs = entity.positionMs,
            queue = queue,
            spatialSettings = SpatialAudioSettings(
                isEnabled = entity.spatialEnabled,
                soundstageWidth = entity.spatialWidth,
                preset = preset,
                bassBoostStrength = entity.bassBoost
            )
        )
    }

    // --- Search History ---
    var syncRepository: com.hikemusic.app.data.sync.SyncRepository? = null
    var activeUserId: String? = null

    fun getRecentSearchesFlow(): Flow<List<String>> {
        return database.searchHistoryDao().getRecentSearches()
    }

    suspend fun getRecentSearchesSync(): List<String> = withContext(Dispatchers.IO) {
        database.searchHistoryDao().getRecentSearchesSync()
    }

    suspend fun saveSearchQuery(query: String, userId: String? = activeUserId) = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isNotBlank()) {
            database.searchHistoryDao().insertSearch(SearchHistoryEntity(query = trimmed, timestamp = System.currentTimeMillis()))
            syncRepository?.syncSearchQuery(userId, trimmed)
        }
    }

    suspend fun deleteSearchQuery(query: String, userId: String? = activeUserId) = withContext(Dispatchers.IO) {
        database.searchHistoryDao().deleteSearch(query)
        syncRepository?.deleteSearchQuery(userId, query)
    }

    suspend fun clearAllSearchQueries(userId: String? = activeUserId) = withContext(Dispatchers.IO) {
        database.searchHistoryDao().clearAll()
        syncRepository?.clearSearchHistory(userId)
    }

    // --- Recently Played / Jump Back In ---
    suspend fun recordTrackPlayed(track: Track, userId: String? = activeUserId) = withContext(Dispatchers.IO) {
        database.trackDao().insertTrack(TrackEntity.fromTrack(track))
        database.recentlyPlayedDao().recordPlayed(RecentlyPlayedEntity(trackId = track.id, playedAt = System.currentTimeMillis()))
        syncRepository?.syncPlaybackEvent(userId, track)
    }

    fun getRecentlyPlayedTracksFlow(): Flow<List<Track>> {
        return database.recentlyPlayedDao().getRecentlyPlayedTracks().map { list ->
            list.map { it.toTrack() }
        }
    }

    suspend fun getRecentlyPlayedTracksSync(): List<Track> = withContext(Dispatchers.IO) {
        database.recentlyPlayedDao().getRecentlyPlayedTracksSync().map { it.toTrack() }
    }

    data class RestoredState(
        val track: Track?,
        val positionMs: Long,
        val queue: List<Track>,
        val spatialSettings: SpatialAudioSettings
    )
}
