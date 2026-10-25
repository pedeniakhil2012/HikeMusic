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
     * Import a YouTube / YouTube Music playlist from a URL or raw ID using PlaylistImportRepository.
     */
    suspend fun importYouTubePlaylist(urlOrId: String): Result<Playlist> = withContext(Dispatchers.IO) {
        PlaylistImportRepository.getInstance(context).importPlaylist(urlOrId)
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

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) = withContext(Dispatchers.IO) {
        val entity = database.playlistDao().getPlaylistById(playlistId) ?: return@withContext
        val currentPlaylist = entity.toPlaylist(gson)
        if (!currentPlaylist.tracks.any { it.id == track.id }) {
            val updatedTracks = currentPlaylist.tracks + track
            val updated = currentPlaylist.copy(
                tracks = updatedTracks,
                trackCount = updatedTracks.size,
                coverUrl = if (currentPlaylist.coverUrl.isBlank()) track.artworkUrl else currentPlaylist.coverUrl
            )
            savePlaylist(updated)
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        val entity = database.playlistDao().getPlaylistById(playlistId) ?: return@withContext
        val currentPlaylist = entity.toPlaylist(gson)
        val updatedTracks = currentPlaylist.tracks.filter { it.id != trackId }
        val updated = currentPlaylist.copy(
            tracks = updatedTracks,
            trackCount = updatedTracks.size
        )
        savePlaylist(updated)
    }

    suspend fun updatePlaylistTitle(playlistId: String, newTitle: String) = withContext(Dispatchers.IO) {
        val trimmed = newTitle.trim()
        if (trimmed.isBlank()) return@withContext
        val entity = database.playlistDao().getPlaylistById(playlistId) ?: return@withContext
        val currentPlaylist = entity.toPlaylist(gson)
        val updated = currentPlaylist.copy(title = trimmed)
        savePlaylist(updated)
    }

    suspend fun resolveStreamUrl(
        track: Track,
        forceRefresh: Boolean = false,
        preferAac: Boolean = true,
        excludeUrl: String? = null
    ): Track = withContext(Dispatchers.IO) {
        // 1. If track has a local file that exists, use it directly!
        if (track.isDownloaded && !track.localFilePath.isNullOrBlank()) {
            val localFile = java.io.File(track.localFilePath)
            if (localFile.exists()) {
                return@withContext track
            }
        }

        // 2. Direct Audio Streams (MP3, OGG, AAC, HTTP streams) that are not googlevideo URLs don't expire
        if (!forceRefresh && excludeUrl == null && !track.streamUrl.isNullOrBlank()) {
            if (!track.streamUrl.contains("googlevideo.com")) {
                return@withContext track
            }
            // For googlevideo URLs, ensure token is not expired (300s / 5min safety buffer)
            val expireMatch = Regex("[?&]expire=([0-9]+)").find(track.streamUrl)
            val expireTime = expireMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val isExpired = expireTime > 0L && (System.currentTimeMillis() / 1000) > (expireTime - 300)
            if (!isExpired) {
                return@withContext track
            }
        }

        // 3. Extract fresh direct playable stream via AudioStreamRepository multi-backend failover
        val targetExcludeUrl = excludeUrl ?: if (forceRefresh) track.streamUrl else null
        val playableUrl = AudioStreamRepository.getInstance().getPlayableAudioUrl(
            videoId = track.id,
            preferAac = preferAac,
            excludeUrl = targetExcludeUrl
        )
        if (!playableUrl.isNullOrBlank()) {
            val isOpus = playableUrl.contains("opus", ignoreCase = true) || playableUrl.contains("audio%2Fwebm", ignoreCase = true) || playableUrl.contains("itag=251")
            val isAac = playableUrl.contains("audio%2Fmp4", ignoreCase = true) || playableUrl.contains("itag=140") || playableUrl.contains("itag=139") || playableUrl.contains("itag=18") || playableUrl.contains("itag=22")
            val updated = track.copy(
                streamUrl = playableUrl,
                audioFormat = if (isOpus) "OPUS 160k" else if (isAac) "AAC 130k" else "HQ AUDIO",
                bitRate = if (isOpus) 160000 else 130000
            )
            return@withContext updated
        }

        // 4. Safe fallback: If resolution failed but the track already has a streamUrl (e.g. curated audio), retain it!
        if (!track.streamUrl.isNullOrBlank() && track.streamUrl != targetExcludeUrl) {
            android.util.Log.w("MusicRepository", "Falling back to existing streamUrl for track ${track.id} (${track.title})")
            return@withContext track
        }

        android.util.Log.e("MusicRepository", "Failed to resolve stream URL for videoId: ${track.id} (${track.title})")
        // Return track with empty streamUrl so player handles error gracefully rather than playing fake song
        track.copy(streamUrl = "")
    }

    fun getDownloadedTracksFlow(): Flow<List<Track>> {
        val base = context.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC)
            ?: java.io.File(context.filesDir, "Music")
        val storageDir = java.io.File(base, "HikeDownloads")

        return kotlinx.coroutines.flow.combine(
            database.downloadDao().getAllDownloads(),
            database.trackDao().getDownloadedTracks()
        ) { downloads, tracks ->
            val trackMap = tracks.associate { it.id to it.toTrack() }
            val downloadTracks = downloads
                .filter { it.state == com.hikemusic.app.model.DownloadState.COMPLETED.name }
                .mapNotNull { entity ->
                    val path = entity.localFilePath
                    val directFile = if (!path.isNullOrBlank()) java.io.File(path) else null
                    val validFile = when {
                        directFile != null && directFile.exists() && directFile.length() > 0 -> directFile
                        !path.isNullOrBlank() -> {
                            val fallback = java.io.File(storageDir, java.io.File(path).name)
                            if (fallback.exists() && fallback.length() > 0) fallback else null
                        }
                        else -> {
                            val safeId = entity.trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
                            listOf("$safeId.webm", "$safeId.m4a", "$safeId.opus")
                                .map { java.io.File(storageDir, it) }
                                .firstOrNull { it.exists() && it.length() > 0 }
                        }
                    }

                    if (validFile != null) {
                        trackMap[entity.trackId]?.copy(
                            localFilePath = validFile.absolutePath,
                            isDownloaded = true
                        ) ?: Track(
                            id = entity.trackId,
                            title = entity.trackTitle,
                            artist = entity.artist,
                            album = "Downloaded",
                            durationMs = 0L,
                            artworkUrl = entity.artworkUrl,
                            streamUrl = validFile.absolutePath,
                            localFilePath = validFile.absolutePath,
                            isDownloaded = true,
                            audioFormat = "Offline Audio",
                            bitRate = 320000
                        )
                    } else null
                }

            val diskTracks = tracks.map { it.toTrack() }.filter {
                it.isDownloaded && !it.localFilePath.isNullOrBlank() && (
                    java.io.File(it.localFilePath).exists() || java.io.File(storageDir, java.io.File(it.localFilePath).name).exists()
                )
            }

            (downloadTracks + diskTracks).distinctBy { it.id }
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
