package com.hikemusic.app.data.sync

import android.util.Log
import com.hikemusic.app.data.tidb.TiDBManager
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
 * TiDB Serverless Cloud Sync Client Implementation.
 * Persists user document, searches, favorites, and listening history into TiDB Serverless (MySQL 8.0 Protocol).
 */
class CloudSyncClientImpl(
    private val tiDBManager: TiDBManager = TiDBManager.getInstance()
) : CloudSyncClient {

    private val TAG = "CloudSyncClient"

    // In-memory cache for ultra-low latency & offline fallback
    private val cloudSearchStorage = ConcurrentHashMap<String, MutableMap<String, CloudSearchEntry>>()
    private val cloudPlaybackStorage = ConcurrentHashMap<String, MutableMap<String, CloudPlaybackEntry>>()
    private val cloudFavoriteStorage = ConcurrentHashMap<String, MutableMap<String, CloudFavoriteEntry>>()
    private val cloudUserStorage = ConcurrentHashMap<String, CloudUserDocument>()

    // Mapping from Google/Client userId or email to TiDB numeric userId
    private val userNumericIdCache = ConcurrentHashMap<String, Long>()

    private val _lastDispatchedPayload = MutableStateFlow<String?>(null)
    val lastDispatchedPayload: Flow<String?> = _lastDispatchedPayload.asStateFlow()

    private suspend fun resolveNumericUserId(userId: String): Long {
        val cached = userNumericIdCache[userId]
        if (cached != null) return cached

        // If userId is already numeric:
        val parsed = userId.toLongOrNull()
        if (parsed != null && parsed > 0) {
            userNumericIdCache[userId] = parsed
            return parsed
        }

        // Try lookup in cached user document
        val doc = cloudUserStorage[userId]
        if (doc != null) {
            val user = tiDBManager.getUserByEmail(doc.email)
            if (user != null) {
                userNumericIdCache[userId] = user.id
                return user.id
            }
        }

        // Create or get user in TiDB
        val dummyEmail = if (userId.contains("@")) userId else "user_${userId.take(8)}@hikemusic.app"
        val user = tiDBManager.getOrCreateUserFromGoogle(
            googleId = userId,
            email = dummyEmail,
            displayName = doc?.displayName ?: "Hike User",
            photoUrl = doc?.photoUrl
        )
        userNumericIdCache[userId] = user.id
        return user.id
    }

    override suspend fun saveUserDocument(user: CloudUserDocument): Unit = withContext(Dispatchers.IO) {
        cloudUserStorage[user.userId] = user
        try {
            val tiUser = tiDBManager.getOrCreateUserFromGoogle(
                googleId = user.userId,
                email = user.email.ifBlank { "user_${user.userId}@hikemusic.app" },
                displayName = user.displayName,
                photoUrl = user.photoUrl
            )
            userNumericIdCache[user.userId] = tiUser.id
            _lastDispatchedPayload.value = "TiDB: users/${tiUser.id} -> Document Saved"
            Log.i(TAG, "Saved user profile in TiDB: users/${tiUser.id} (${user.email})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save user in TiDB, saved in local cache", e)
        }
    }

    override suspend fun getUserDocument(userId: String): CloudUserDocument? = withContext(Dispatchers.IO) {
        val cached = cloudUserStorage[userId]
        if (cached != null) return@withContext cached

        try {
            resolveNumericUserId(userId)
            val tiUser = if (userId.contains("@")) tiDBManager.getUserByEmail(userId) else null
            if (tiUser != null) {
                val doc = CloudUserDocument(
                    userId = tiUser.id.toString(),
                    email = tiUser.email,
                    displayName = tiUser.fullName,
                    photoUrl = tiUser.profilePictureUrl ?: "",
                    updatedAt = System.currentTimeMillis()
                )
                cloudUserStorage[userId] = doc
                return@withContext doc
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load user document from TiDB", e)
        }
        null
    }

    override suspend fun writeSearchQuery(userId: String, entry: CloudSearchEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudSearchStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.queryText] = entry
        _lastDispatchedPayload.value = "TiDB: users/$userId/search_history -> '${entry.queryText}'"

        try {
            val numId = resolveNumericUserId(userId)
            tiDBManager.addSearchQuery(numId, entry.queryText)
            Log.i(TAG, "Dispatched search query to TiDB: users/$numId/user_search_history -> '${entry.queryText}'")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write search query to TiDB", e)
        }
    }

    override suspend fun deleteSearchQuery(userId: String, queryText: String): Unit = withContext(Dispatchers.IO) {
        cloudSearchStorage[userId]?.remove(queryText)
        _lastDispatchedPayload.value = "TiDB: users/$userId/search_history/delete -> '$queryText'"

        try {
            val numId = resolveNumericUserId(userId)
            tiDBManager.deleteSearchQuery(numId, queryText)
            Log.i(TAG, "Deleted search query in TiDB: users/$numId -> '$queryText'")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete search query in TiDB", e)
        }
    }

    override suspend fun clearSearchHistory(userId: String): Unit = withContext(Dispatchers.IO) {
        cloudSearchStorage[userId]?.clear()
        _lastDispatchedPayload.value = "TiDB: users/$userId/search_history/clear_all"

        try {
            val numId = resolveNumericUserId(userId)
            tiDBManager.clearSearchHistory(numId)
            Log.i(TAG, "Cleared search history in TiDB for user $numId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear search history in TiDB", e)
        }
    }

    override suspend fun getSearchHistory(userId: String): List<CloudSearchEntry> = withContext(Dispatchers.IO) {
        val cached = cloudSearchStorage[userId]?.values?.sortedByDescending { it.timestamp }
        if (!cached.isNullOrEmpty()) return@withContext cached

        try {
            val numId = resolveNumericUserId(userId)
            val remote = tiDBManager.getSearchHistory(numId)
            if (remote.isNotEmpty()) return@withContext remote
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read search history from TiDB, falling back to cache", e)
        }
        emptyList()
    }

    override suspend fun writePlaybackEntry(userId: String, entry: CloudPlaybackEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudPlaybackStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.trackId] = entry
        _lastDispatchedPayload.value = "TiDB: users/$userId/recently_played/${entry.trackId}"

        try {
            val numId = resolveNumericUserId(userId)
            tiDBManager.recordPlayback(numId, entry.trackId, entry.title, entry.artist, entry.coverUrl)
            Log.i(TAG, "Dispatched playback analytics to TiDB: users/$numId/user_listening_history -> '${entry.title}'")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write playback history to TiDB", e)
        }
    }

    override suspend fun getPlaybackHistory(userId: String): List<CloudPlaybackEntry> = withContext(Dispatchers.IO) {
        val cached = cloudPlaybackStorage[userId]?.values?.sortedByDescending { it.lastPlayedTimestamp }
        if (!cached.isNullOrEmpty()) return@withContext cached

        try {
            val numId = resolveNumericUserId(userId)
            val remote = tiDBManager.getListeningHistory(numId)
            if (remote.isNotEmpty()) return@withContext remote
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load listening history from TiDB", e)
        }
        emptyList()
    }

    override suspend fun writeFavorite(userId: String, entry: CloudFavoriteEntry): Unit = withContext(Dispatchers.IO) {
        val userMap = cloudFavoriteStorage.getOrPut(userId) { ConcurrentHashMap() }
        userMap[entry.trackId] = entry
        _lastDispatchedPayload.value = "TiDB: users/$userId/user_library/${entry.trackId}"

        try {
            val numId = resolveNumericUserId(userId)
            tiDBManager.addFavorite(numId, entry.trackId, entry.title, entry.artist, entry.coverUrl)
            Log.i(TAG, "Dispatched favorite to TiDB: users/$numId/user_favorites -> '${entry.title}'")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write favorite to TiDB", e)
        }
    }

    override suspend fun getFavorites(userId: String): List<CloudFavoriteEntry> = withContext(Dispatchers.IO) {
        val cached = cloudFavoriteStorage[userId]?.values?.sortedByDescending { it.addedTimestamp }
        if (!cached.isNullOrEmpty()) return@withContext cached

        try {
            val numId = resolveNumericUserId(userId)
            val remote = tiDBManager.getFavorites(numId)
            if (remote.isNotEmpty()) return@withContext remote
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load favorites from TiDB", e)
        }
        emptyList()
    }

    override fun detachListeners() {
        Log.i(TAG, "All TiDB and local realtime listeners detached on logout.")
    }
}
