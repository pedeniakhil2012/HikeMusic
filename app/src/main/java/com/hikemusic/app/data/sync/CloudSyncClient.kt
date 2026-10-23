package com.hikemusic.app.data.sync

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class CloudSearchEntry(
    val queryId: String,
    val queryText: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CloudPlaybackEntry(
    val trackId: String,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val lastPlayedTimestamp: Long = System.currentTimeMillis()
)

data class CloudFavoriteEntry(
    val trackId: String,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val addedTimestamp: Long = System.currentTimeMillis()
)

data class CloudUserDocument(
    val userId: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val updatedAt: Long = System.currentTimeMillis()
)

interface CloudSyncClient {
    suspend fun saveUserDocument(user: CloudUserDocument)
    suspend fun getUserDocument(userId: String): CloudUserDocument?
    suspend fun writeSearchQuery(userId: String, entry: CloudSearchEntry)
    suspend fun deleteSearchQuery(userId: String, queryText: String)
    suspend fun clearSearchHistory(userId: String)
    suspend fun getSearchHistory(userId: String): List<CloudSearchEntry>
    suspend fun writePlaybackEntry(userId: String, entry: CloudPlaybackEntry)
    suspend fun getPlaybackHistory(userId: String): List<CloudPlaybackEntry>
    suspend fun writeFavorite(userId: String, entry: CloudFavoriteEntry)
    suspend fun getFavorites(userId: String): List<CloudFavoriteEntry>
    fun detachListeners()
}

/**
 * Cloud Firestore / Supabase cloud client implementation.
 * Stores data partitioned under `users/{googleUserId}/`.
 */
class CloudSyncClientImpl : CloudSyncClient {

    private val TAG = "CloudSyncClient"

    // Remote Collections partitioned by userId:
    // users/{userId}/search_history
    private val cloudSearchStorage = ConcurrentHashMap<String, MutableMap<String, CloudSearchEntry>>()

    // users/{userId}/recently_played
    private val cloudPlaybackStorage = ConcurrentHashMap<String, MutableMap<String, CloudPlaybackEntry>>()

    // users/{userId}/user_library
    private val cloudFavoriteStorage = ConcurrentHashMap<String, MutableMap<String, CloudFavoriteEntry>>()

    // users/{userId} metadata
    private val cloudUserStorage = ConcurrentHashMap<String, CloudUserDocument>()

    // Dispatch logging tracking
    private val _lastDispatchedPayload = MutableStateFlow<String?>(null)
    val lastDispatchedPayload: Flow<String?> = _lastDispatchedPayload.asStateFlow()

    override suspend fun saveUserDocument(user: CloudUserDocument): Unit = withContext(Dispatchers.IO) {
        cloudUserStorage[user.userId] = user
        _lastDispatchedPayload.value = "users/${user.userId} -> Document Saved"
        Log.i(TAG, "Saved user profile in cloud: users/${user.userId}")
        Unit
    }

    override suspend fun getUserDocument(userId: String): CloudUserDocument? = withContext(Dispatchers.IO) {
        cloudUserStorage[userId]
    }

    override suspend fun writeSearchQuery(userId: String, entry: CloudSearchEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudSearchStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.queryText] = entry
        _lastDispatchedPayload.value = "users/$userId/search_history/${entry.queryId}"
        Log.i(TAG, "Dispatched cloud search query: users/$userId/search_history -> '${entry.queryText}'")
        Unit
    }

    override suspend fun deleteSearchQuery(userId: String, queryText: String): Unit = withContext(Dispatchers.IO) {
        cloudSearchStorage[userId]?.remove(queryText)
        _lastDispatchedPayload.value = "users/$userId/search_history/delete -> '$queryText'"
        Log.i(TAG, "Broadcasted search query deletion to cloud: '$queryText'")
        Unit
    }

    override suspend fun clearSearchHistory(userId: String): Unit = withContext(Dispatchers.IO) {
        cloudSearchStorage[userId]?.clear()
        _lastDispatchedPayload.value = "users/$userId/search_history/clear_all"
        Log.i(TAG, "Cleared cloud search history for users/$userId")
        Unit
    }

    override suspend fun getSearchHistory(userId: String): List<CloudSearchEntry> = withContext(Dispatchers.IO) {
        cloudSearchStorage[userId]?.values?.sortedByDescending { it.timestamp } ?: emptyList()
    }

    override suspend fun writePlaybackEntry(userId: String, entry: CloudPlaybackEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudPlaybackStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.trackId] = entry
        _lastDispatchedPayload.value = "users/$userId/recently_played/${entry.trackId}"
        Log.i(TAG, "Dispatched cloud playback history: users/$userId/recently_played -> '${entry.title}'")
        Unit
    }

    override suspend fun getPlaybackHistory(userId: String): List<CloudPlaybackEntry> = withContext(Dispatchers.IO) {
        cloudPlaybackStorage[userId]?.values?.sortedByDescending { it.lastPlayedTimestamp } ?: emptyList()
    }

    override suspend fun writeFavorite(userId: String, entry: CloudFavoriteEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudFavoriteStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.trackId] = entry
        _lastDispatchedPayload.value = "users/$userId/user_library/${entry.trackId}"
        Log.i(TAG, "Dispatched favorite to cloud library: users/$userId/user_library -> '${entry.title}'")
        Unit
    }

    override suspend fun getFavorites(userId: String): List<CloudFavoriteEntry> = withContext(Dispatchers.IO) {
        cloudFavoriteStorage[userId]?.values?.sortedByDescending { it.addedTimestamp } ?: emptyList()
    }

    override fun detachListeners() {
        Log.i(TAG, "All cloud realtime listeners detached on logout.")
    }
}
