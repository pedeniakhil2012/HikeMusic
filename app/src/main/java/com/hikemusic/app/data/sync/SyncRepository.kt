package com.hikemusic.app.data.sync

import android.util.Log
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.local.entities.RecentlyPlayedEntity
import com.hikemusic.app.data.local.entities.SearchHistoryEntity
import com.hikemusic.app.data.local.entities.TrackEntity
import com.hikemusic.app.model.Track
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

data class SyncResult(
    val restoredSearches: Int,
    val restoredRecentlyPlayed: Int,
    val restoredFavorites: Int,
    val success: Boolean = true
)

class SyncRepository(
    private val database: HikeMusicDatabase,
    val cloudClient: CloudSyncClient = CloudSyncClientImpl(),
    private val networkMonitor: NetworkMonitor? = null
) {
    private val TAG = "SyncRepository"

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(0L)
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    suspend fun syncSearchQuery(userId: String?, queryText: String) = withContext(Dispatchers.IO) {
        val trimmed = queryText.trim()
        if (trimmed.isBlank()) return@withContext

        val now = System.currentTimeMillis()
        // 1. Always write to local Room DB
        database.searchHistoryDao().insertSearch(SearchHistoryEntity(query = trimmed, timestamp = now))

        // 2. If user is authenticated, dispatch to cloud Firestore / Supabase collection
        if (!userId.isNullOrBlank() && userId != "guest_default") {
            try {
                val cloudEntry = CloudSearchEntry(
                    queryId = UUID.randomUUID().toString(),
                    queryText = trimmed,
                    timestamp = now
                )
                cloudClient.writeSearchQuery(userId, cloudEntry)
                _lastSyncTimestamp.value = now
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dispatch search query to cloud", e)
            }
        }
    }

    suspend fun deleteSearchQuery(userId: String?, queryText: String) = withContext(Dispatchers.IO) {
        // 1. Delete locally from Room DB
        database.searchHistoryDao().deleteSearch(queryText)

        // 2. Broadcast deletion to cloud collection
        if (!userId.isNullOrBlank() && userId != "guest_default") {
            try {
                cloudClient.deleteSearchQuery(userId, queryText)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to broadcast search deletion to cloud", e)
            }
        }
    }

    suspend fun clearSearchHistory(userId: String?) = withContext(Dispatchers.IO) {
        // 1. Clear locally
        database.searchHistoryDao().clearAll()

        // 2. Broadcast clear to cloud
        if (!userId.isNullOrBlank() && userId != "guest_default") {
            try {
                cloudClient.clearSearchHistory(userId)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to clear cloud search history", e)
            }
        }
    }

    suspend fun syncPlaybackEvent(userId: String?, track: Track) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        // 1. Local Room DB storage
        database.trackDao().insertTrack(TrackEntity.fromTrack(track))
        database.recentlyPlayedDao().recordPlayed(RecentlyPlayedEntity(trackId = track.id, playedAt = now))

        // 2. Cloud collection dispatch: users/{userId}/recently_played
        if (!userId.isNullOrBlank() && userId != "guest_default") {
            try {
                val cloudEntry = CloudPlaybackEntry(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    coverUrl = track.artworkUrl,
                    lastPlayedTimestamp = now
                )
                cloudClient.writePlaybackEntry(userId, cloudEntry)
                _lastSyncTimestamp.value = now
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dispatch playback event to cloud", e)
            }
        }
    }

    suspend fun syncFavorite(userId: String?, track: Track) = withContext(Dispatchers.IO) {
        if (!userId.isNullOrBlank() && userId != "guest_default") {
            try {
                val cloudEntry = CloudFavoriteEntry(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    coverUrl = track.artworkUrl,
                    addedTimestamp = System.currentTimeMillis()
                )
                cloudClient.writeFavorite(userId, cloudEntry)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dispatch favorite to cloud", e)
            }
        }
    }

    /**
     * Cross-Device History Restoration:
     * Pulls historical searches, recently played, and favorites from the user's cloud document
     * and populates them into the local Room database (ConflictStrategy.REPLACE based on latest timestamp).
     */
    suspend fun restoreCloudDataOnLogin(userId: String): SyncResult = withContext(Dispatchers.IO) {
        if (userId.isBlank() || userId == "guest_default") {
            return@withContext SyncResult(0, 0, 0, success = true)
        }

        _isSyncing.value = true
        try {
            // 1. Fetch remote search history
            val remoteSearches = cloudClient.getSearchHistory(userId)
            remoteSearches.forEach { search ->
                database.searchHistoryDao().insertSearch(
                    SearchHistoryEntity(query = search.queryText, timestamp = search.timestamp)
                )
            }

            // 2. Fetch remote recently played
            val remotePlayback = cloudClient.getPlaybackHistory(userId)
            remotePlayback.forEach { item ->
                val trackEntity = TrackEntity(
                    id = item.trackId,
                    title = item.title,
                    artist = item.artist,
                    album = "Cloud Stream",
                    durationMs = 0L,
                    artworkUrl = item.coverUrl,
                    streamUrl = null,
                    localFilePath = null,
                    isDownloaded = false,
                    audioFormat = "Cloud HQ",
                    bitRate = 320000
                )
                database.trackDao().insertTrack(trackEntity)
                database.recentlyPlayedDao().recordPlayed(
                    RecentlyPlayedEntity(trackId = item.trackId, playedAt = item.lastPlayedTimestamp)
                )
            }

            // 3. Fetch remote favorites
            val remoteFavorites = cloudClient.getFavorites(userId)
            remoteFavorites.forEach { fav ->
                val trackEntity = TrackEntity(
                    id = fav.trackId,
                    title = fav.title,
                    artist = fav.artist,
                    album = "Cloud Library",
                    durationMs = 0L,
                    artworkUrl = fav.coverUrl,
                    streamUrl = null,
                    localFilePath = null,
                    isDownloaded = false,
                    audioFormat = "Cloud HQ",
                    bitRate = 320000
                )
                database.trackDao().insertTrack(trackEntity)
            }

            _lastSyncTimestamp.value = System.currentTimeMillis()
            Log.i(TAG, "Cross-device restoration complete: ${remoteSearches.size} searches, ${remotePlayback.size} playback items, ${remoteFavorites.size} favorites.")

            SyncResult(
                restoredSearches = remoteSearches.size,
                restoredRecentlyPlayed = remotePlayback.size,
                restoredFavorites = remoteFavorites.size,
                success = true
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error restoring cloud data for user $userId", e)
            SyncResult(0, 0, 0, success = false)
        } finally {
            _isSyncing.value = false
        }
    }

    fun detachCloudListeners() {
        cloudClient.detachListeners()
        Log.i(TAG, "Detached all cloud listeners on logout.")
    }

    companion object {
        @Volatile
        private var instance: SyncRepository? = null

        fun getInstance(database: HikeMusicDatabase, networkMonitor: NetworkMonitor? = null): SyncRepository {
            return instance ?: synchronized(this) {
                instance ?: SyncRepository(database, CloudSyncClientImpl(), networkMonitor).also { instance = it }
            }
        }
    }
}
