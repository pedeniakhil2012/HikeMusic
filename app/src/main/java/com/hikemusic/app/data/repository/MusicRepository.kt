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
import com.hikemusic.app.model.AudioQualityTier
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
        qualityTier: AudioQualityTier = AudioQualityTier.MAX_QUALITY,
        preferAac: Boolean = (qualityTier == AudioQualityTier.HIGH_QUALITY),
        excludeUrl: String? = null
    ): Track = withContext(Dispatchers.IO) {
        // 0. Quick local file shortcut
        if (track.isDownloaded && !track.localFilePath.isNullOrBlank()) {
            val localFile = java.io.File(track.localFilePath)
            if (localFile.exists()) return@withContext track
        }

        // 1. Determine if we should force a refresh. For long tracks (>4 min) or when the existing URL is a GoogleVideo token that may expire soon, we refresh.
        val shouldForceRefresh = forceRefresh || (track.durationMs > 4 * 60 * 1000L)

        // 2. Use existing non‑GoogleVideo URLs directly (they don't expire)
        if (!shouldForceRefresh && excludeUrl == null && !track.streamUrl.isNullOrBlank()) {
            if (!track.streamUrl.contains("googlevideo.com")) {
                return@withContext track
            }
            // Check token expiry for GoogleVideo URLs
            val expireMatch = Regex("[?&]expire=([0-9]+)").find(track.streamUrl)
            val expireTime = expireMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
            val isExpired = expireTime > 0L && (System.currentTimeMillis() / 1000) > (expireTime - 300)
            if (!isExpired) return@withContext track
        }

        // 3. Attempt to fetch a fresh playable URL (retry up to 2 times)
        var lastUrl: String? = null
        repeat(2) { attempt ->
            val targetExclude = if (attempt == 0) excludeUrl else lastUrl
            val playableUrl = AudioStreamRepository.getInstance().getPlayableAudioUrl(
                videoId = track.id,
                qualityTier = qualityTier,
                preferAac = preferAac,
                excludeUrl = targetExclude
            )
            if (!playableUrl.isNullOrBlank()) {
                val isItag249 = playableUrl.contains("itag=249")
                val isItag139 = playableUrl.contains("itag=139")
                val isItag250 = playableUrl.contains("itag=250")
                val isItag140 = playableUrl.contains("itag=140")
                val isItag251 = playableUrl.contains("itag=251")
                val isItag141 = playableUrl.contains("itag=141")

                val formatBadge: String
                val bitRate: Int
                when {
                    isItag249 -> {
                        formatBadge = "OPUS 50k (Eco)"
                        bitRate = 50_000
                    }
                    isItag139 -> {
                        formatBadge = "AAC 48k (Eco)"
                        bitRate = 48_000
                    }
                    isItag250 -> {
                        formatBadge = "OPUS 70k"
                        bitRate = 70_000
                    }
                    isItag140 -> {
                        formatBadge = "AAC 128k"
                        bitRate = 128_000
                    }
                    isItag251 -> {
                        formatBadge = "OPUS 160k HQ"
                        bitRate = 160_000
                    }
                    isItag141 -> {
                        formatBadge = "AAC 256k HQ"
                        bitRate = 256_000
                    }
                    playableUrl.contains("opus", true) || playableUrl.contains("audio%2Fwebm", true) -> {
                        formatBadge = "OPUS ${qualityTier.bitrateKbps}k"
                        bitRate = qualityTier.bitrateKbps * 1000
                    }
                    else -> {
                        formatBadge = "AAC ${qualityTier.bitrateKbps}k"
                        bitRate = qualityTier.bitrateKbps * 1000
                    }
                }

                return@withContext track.copy(
                    streamUrl = playableUrl,
                    audioFormat = formatBadge,
                    bitRate = bitRate
                )
            }
            lastUrl = null // ensure next attempt tries without exclusion
        }

        // 4. Fallback: keep existing URL if it exists and differs from excluded one
        if (!track.streamUrl.isNullOrBlank() && track.streamUrl != excludeUrl) {
            android.util.Log.w("MusicRepository", "Using existing streamUrl fallback for track ${track.id} (${track.title})")
            return@withContext track
        }

        // 5. Ultimately return a track with empty streamUrl to signal error
        android.util.Log.e("MusicRepository", "Failed to resolve stream URL for videoId: ${track.id} (${track.title})")
        track.copy(streamUrl = "")
    }

    suspend fun fetchLyrics(artist: String, title: String, language: String = "en"): String = withContext(Dispatchers.IO) {
        try {
            val url = "https://lrclib.net/api/get?artist=${java.net.URLEncoder.encode(artist, "UTF-8")}" +
                "&track=${java.net.URLEncoder.encode(title, "UTF-8")}" +
                "&lang=${java.net.URLEncoder.encode(language, "UTF-8")}"
            val client = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            client.requestMethod = "GET"
            client.connectTimeout = 5000
            client.readTimeout = 5000
            client.connect()
            val stream = client.inputStream.bufferedReader().use { it.readText() }
            val start = stream.indexOf("\"syncedLyrics\":\"")
            if (start != -1) {
                val end = stream.indexOf("\"", start + 16)
                if (end != -1) return@withContext stream.substring(start + 16, end)
            }
            ""
        } catch (e: Exception) {
            android.util.Log.e("MusicRepository", "Lyrics fetch failed: ${e.message}")
            ""
        }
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

    // --- Liked Music / Favorites ---
    suspend fun toggleFavorite(track: Track, userId: String? = activeUserId): Boolean = withContext(Dispatchers.IO) {
        database.trackDao().insertTrack(TrackEntity.fromTrack(track))
        val isFav = database.favoriteDao().isFavoriteSync(track.id)
        if (isFav) {
            database.favoriteDao().removeFavorite(track.id)
            false
        } else {
            database.favoriteDao().addFavorite(com.hikemusic.app.data.local.entities.FavoriteEntity(trackId = track.id))
            syncRepository?.syncFavorite(userId, track)
            true
        }
    }

    fun isFavoriteFlow(trackId: String): Flow<Boolean> {
        return database.favoriteDao().isFavoriteFlow(trackId)
    }

    suspend fun isFavoriteSync(trackId: String): Boolean = withContext(Dispatchers.IO) {
        database.favoriteDao().isFavoriteSync(trackId)
    }

    fun getFavoriteTracksFlow(): Flow<List<Track>> {
        return database.favoriteDao().getFavoriteTracks().map { list ->
            list.map { it.toTrack() }
        }
    }

    suspend fun getFavoriteTracksSync(): List<Track> = withContext(Dispatchers.IO) {
        database.favoriteDao().getFavoriteTracksSync().map { it.toTrack() }
    }

    data class RestoredState(
        val track: Track?,
        val positionMs: Long,
        val queue: List<Track>,
        val spatialSettings: SpatialAudioSettings
    )
}
