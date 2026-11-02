package com.hikemusic.app.data.tidb

import android.util.Log
import com.hikemusic.app.data.sync.CloudFavoriteEntry
import com.hikemusic.app.data.sync.CloudPlaybackEntry
import com.hikemusic.app.data.sync.CloudSearchEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Statement

class TiDBManager private constructor() {

    private val TAG = "TiDBManager"

    init {
        try {
            Class.forName("org.mariadb.jdbc.Driver")
            try {
                DriverManager.registerDriver(org.mariadb.jdbc.Driver())
            } catch (t: Throwable) {
                Log.w(TAG, "Explicit driver registration: ${t.message}")
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to load MariaDB / MySQL JDBC Driver", t)
        }
    }

    private fun openConnection(): Connection {
        val props = java.util.Properties().apply {
            put("user", TiDBConfig.USERNAME)
            put("password", TiDBConfig.PASSWORD)
            put("useSsl", "true")
            put("trustServerCertificate", "true")
            put("disableSslHostnameVerification", "true")
            put("tlsSocketType", "ANDROID")
            put("connectTimeout", "8000")
            put("socketTimeout", "10000")
            put("tcpKeepAlive", "true")
        }
        return try {
            val driver = org.mariadb.jdbc.Driver()
            driver.connect(TiDBConfig.JDBC_URL, props)
                ?: DriverManager.getConnection(TiDBConfig.JDBC_URL, props)
        } catch (t: Throwable) {
            val userMsg = when {
                t is NoClassDefFoundError || t is ClassNotFoundException ->
                    "Database driver initialization failed: ${t.message ?: "Class not found"}. Please check app updates."
                t.message?.contains("timed out", ignoreCase = true) == true || t.message?.contains("timeout", ignoreCase = true) == true ->
                    "Cloud connection timed out (Mobile data may block port 4000). Offline mode enabled."
                t.message?.contains("refused", ignoreCase = true) == true ->
                    "Connection refused on port 4000. Mobile data may block port 4000."
                t.message?.contains("unreachable", ignoreCase = true) == true || t.message?.contains("unknown host", ignoreCase = true) == true ->
                    "Cloud server unreachable. Please check network connection."
                t.message?.contains("Access denied", ignoreCase = true) == true ->
                    "Database access denied. Invalid credentials."
                else -> t.localizedMessage ?: t.message ?: "Cloud connection failed"
            }
            Log.e(TAG, "Failed to open TiDB connection: ${t.javaClass.name}: ${t.message}", t)
            throw java.sql.SQLException(userMsg, t)
        }
    }

    suspend fun testConnection(): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            openConnection().use { conn ->
                conn.createStatement().use { stmt ->
                    stmt.executeQuery("SELECT 1;").use { rs ->
                        rs.next()
                    }
                }
            }
        }
    }

    // =========================================================================
    // User Authentication & Profile
    // =========================================================================

    fun hashPassword(password: String): String {
        return try {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
            val hash = digest.digest(password.trim().toByteArray(Charsets.UTF_8))
            hash.joinToString("") { "%02x".format(it) }
        } catch (e: Exception) {
            password.trim()
        }
    }

    suspend fun registerUser(
        username: String,
        fullName: String,
        email: String,
        phoneNumber: String? = null,
        passwordHash: String,
        profilePicUrl: String? = null
    ): Result<Long> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim().replace("\\s+".toRegex(), "_")
        val cleanEmail = email.trim().lowercase()
        val cleanFullName = fullName.trim()
        val cleanPhone = phoneNumber?.trim()?.ifBlank { null }

        if (cleanUsername.length < 3) {
            return@withContext Result.failure(IllegalArgumentException("Username must be at least 3 characters"))
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a valid email address"))
        }
        if (passwordHash.trim().length < 4) {
            return@withContext Result.failure(IllegalArgumentException("Password must be at least 4 characters"))
        }

        try {
            // Check if username or email already exists
            val existingUsername = getUserByUsername(cleanUsername)
            if (existingUsername != null) {
                return@withContext Result.failure(IllegalStateException("Username '@$cleanUsername' is already taken. Please choose another."))
            }
            val existingEmail = getUserByEmail(cleanEmail)
            if (existingEmail != null) {
                return@withContext Result.failure(IllegalStateException("An account with email '$cleanEmail' already exists. Please sign in instead."))
            }

            val finalPasswordHash = if (passwordHash.length == 64 && passwordHash.all { it.isDigit() || it in 'a'..'f' }) {
                passwordHash
            } else {
                hashPassword(passwordHash)
            }

            val sql = """
                INSERT INTO users (username, full_name, email, phone_number, password_hash, profile_picture_url)
                VALUES (?, ?, ?, ?, ?, ?)
            """.trimIndent()

            openConnection().use { conn ->
                conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { stmt ->
                    stmt.setString(1, cleanUsername)
                    stmt.setString(2, cleanFullName)
                    stmt.setString(3, cleanEmail)
                    stmt.setString(4, cleanPhone)
                    stmt.setString(5, finalPasswordHash)
                    stmt.setString(6, profilePicUrl)
                    stmt.executeUpdate()

                    stmt.generatedKeys.use { rs ->
                        val generatedId = if (rs.next()) rs.getLong(1) else System.currentTimeMillis()
                        Result.success(generatedId)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Registration error: ${t.message}", t)
            Result.failure(Exception(t.localizedMessage ?: "Unable to connect to Hike Cloud. Please check network."))
        }
    }

    suspend fun loginUser(
        identifier: String,
        password: String
    ): Result<TiDBUser> = withContext(Dispatchers.IO) {
        val cleanId = identifier.trim()
        val cleanPass = password.trim()
        if (cleanId.isBlank() || cleanPass.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter your username/email and password"))
        }

        try {
            val sql = """
                SELECT id, username, full_name, email, phone_number, password_hash, profile_picture_url, 
                       UNIX_TIMESTAMP(created_at) * 1000 AS created_ms 
                FROM users 
                WHERE email = ? OR username = ? 
                LIMIT 1;
            """.trimIndent()

            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, cleanId.lowercase())
                    stmt.setString(2, cleanId)
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            val storedHash = rs.getString("password_hash")
                            val expectedHash = hashPassword(cleanPass)
                            val passwordMatches = (storedHash == expectedHash || storedHash == cleanPass)

                            if (passwordMatches) {
                                val user = mapUser(rs)
                                Result.success(user)
                            } else {
                                Result.failure(Exception("Incorrect password for '$cleanId'. Please try again."))
                            }
                        } else {
                            Result.failure(Exception("No Hike account found matching '$cleanId'. Please register first."))
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Login failed for identifier $cleanId", t)
            Result.failure(Exception("Unable to connect to Hike Cloud: ${t.message ?: "Network error"}"))
        }
    }

    suspend fun getUserByEmail(email: String): TiDBUser? = withContext(Dispatchers.IO) {
        try {
            val sql = "SELECT id, username, full_name, email, phone_number, profile_picture_url, UNIX_TIMESTAMP(created_at) * 1000 AS created_ms FROM users WHERE email = ? LIMIT 1;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, email.trim().lowercase())
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            mapUser(rs)
                        } else null
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to fetch user by email: $email", t)
            null
        }
    }

    suspend fun getUserByUsername(username: String): TiDBUser? = withContext(Dispatchers.IO) {
        try {
            val sql = "SELECT id, username, full_name, email, phone_number, profile_picture_url, UNIX_TIMESTAMP(created_at) * 1000 AS created_ms FROM users WHERE username = ? LIMIT 1;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, username.trim())
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            mapUser(rs)
                        } else null
                    }
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to fetch user by username: $username", t)
            null
        }
    }

    suspend fun getOrCreateUserFromGoogle(
        googleId: String,
        email: String,
        displayName: String,
        photoUrl: String?
    ): TiDBUser = withContext(Dispatchers.IO) {
        val existing = getUserByEmail(email)
        if (existing != null) {
            // Update profile image and name if provided
            updateUserProfile(existing.id, displayName, existing.phoneNumber, photoUrl ?: existing.profilePictureUrl)
            return@withContext existing.copy(fullName = displayName, profilePictureUrl = photoUrl ?: existing.profilePictureUrl)
        }

        val baseUsername = email.substringBefore("@").replace(".", "_").filter { it.isLetterOrDigit() || it == '_' }
        val finalUsername = if (baseUsername.length >= 3) baseUsername else "user_${System.currentTimeMillis() % 100000}"

        val regResult = registerUser(
            username = finalUsername,
            fullName = displayName.ifBlank { "Hike Music User" },
            email = email,
            phoneNumber = null,
            passwordHash = "google_oauth_${googleId.takeLast(12)}",
            profilePicUrl = photoUrl
        )

        val newId = regResult.getOrDefault(-1L)
        TiDBUser(
            id = newId,
            username = finalUsername,
            fullName = displayName,
            email = email,
            phoneNumber = null,
            profilePictureUrl = photoUrl
        )
    }

    suspend fun getOrCreateUserFromGitHub(
        githubUsername: String,
        displayName: String,
        email: String?,
        avatarUrl: String?
    ): TiDBUser = withContext(Dispatchers.IO) {
        val cleanEmail = email?.takeIf { it.isNotBlank() && !it.contains("pedeniakhil", ignoreCase = true) && !it.contains("@hikemusic.app", ignoreCase = true) }

        // 1. Check if email exists
        if (cleanEmail != null) {
            val existingByEmail = getUserByEmail(cleanEmail)
            if (existingByEmail != null) {
                updateUserProfile(existingByEmail.id, displayName.ifBlank { githubUsername }, existingByEmail.phoneNumber, avatarUrl ?: existingByEmail.profilePictureUrl)
                return@withContext existingByEmail.copy(fullName = displayName.ifBlank { githubUsername }, profilePictureUrl = avatarUrl ?: existingByEmail.profilePictureUrl)
            }
        }

        // 2. Check if username exists
        val cleanUsername = "gh_${githubUsername.filter { it.isLetterOrDigit() || it == '_' }.take(25)}"
        val existingByUsername = getUserByUsername(cleanUsername)
        if (existingByUsername != null) {
            updateUserProfile(existingByUsername.id, displayName.ifBlank { githubUsername }, existingByUsername.phoneNumber, avatarUrl ?: existingByUsername.profilePictureUrl)
            return@withContext existingByUsername.copy(fullName = displayName.ifBlank { githubUsername }, profilePictureUrl = avatarUrl ?: existingByUsername.profilePictureUrl)
        }

        // 3. Register user
        val regEmail = cleanEmail ?: "${cleanUsername.lowercase()}@github.users.hike"
        val regResult = registerUser(
            username = cleanUsername,
            fullName = displayName.ifBlank { githubUsername },
            email = regEmail,
            phoneNumber = null,
            passwordHash = "github_oauth_${githubUsername.hashCode()}",
            profilePicUrl = avatarUrl
        )

        val newId = regResult.getOrDefault(System.currentTimeMillis())
        TiDBUser(
            id = newId,
            username = cleanUsername,
            fullName = displayName.ifBlank { githubUsername },
            email = cleanEmail ?: "",
            phoneNumber = null,
            profilePictureUrl = avatarUrl
        )
    }

    suspend fun updateUserProfile(
        userId: Long,
        fullName: String,
        phoneNumber: String?,
        profilePicUrl: String?,
        email: String? = null
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = if (email != null) {
                "UPDATE users SET full_name = ?, phone_number = ?, profile_picture_url = ?, email = ? WHERE id = ?;"
            } else {
                "UPDATE users SET full_name = ?, phone_number = ?, profile_picture_url = ? WHERE id = ?;"
            }
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setString(1, fullName.trim())
                    stmt.setString(2, phoneNumber?.trim())
                    stmt.setString(3, profilePicUrl)
                    if (email != null) {
                        stmt.setString(4, email.trim())
                        stmt.setLong(5, userId)
                    } else {
                        stmt.setLong(4, userId)
                    }
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update profile for user: $userId", e)
            false
        }
    }

    // =========================================================================
    // Favorites (Liked Tracks)
    // =========================================================================

    suspend fun addFavorite(
        userId: Long,
        videoId: String,
        title: String,
        artist: String,
        artworkUrl: String?
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = """
                INSERT INTO user_favorites (user_id, video_id, title, artist, artwork_url)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE title = VALUES(title), artist = VALUES(artist), artwork_url = VALUES(artwork_url);
            """.trimIndent()
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, videoId)
                    stmt.setString(3, title)
                    stmt.setString(4, artist)
                    stmt.setString(5, artworkUrl)
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add favorite to TiDB for user $userId, track $videoId", e)
            false
        }
    }

    suspend fun removeFavorite(userId: Long, videoId: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = "DELETE FROM user_favorites WHERE user_id = ? AND video_id = ?;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, videoId)
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove favorite from TiDB", e)
            false
        }
    }

    suspend fun getFavorites(userId: Long): List<CloudFavoriteEntry> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CloudFavoriteEntry>()
        try {
            val sql = "SELECT video_id, title, artist, artwork_url, UNIX_TIMESTAMP(created_at) * 1000 AS created_ms FROM user_favorites WHERE user_id = ? ORDER BY created_at DESC;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) {
                            list.add(
                                CloudFavoriteEntry(
                                    trackId = rs.getString("video_id"),
                                    title = rs.getString("title"),
                                    artist = rs.getString("artist"),
                                    coverUrl = rs.getString("artwork_url") ?: "",
                                    addedTimestamp = rs.getLong("created_ms")
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load favorites from TiDB for user $userId", e)
        }
        list
    }

    // =========================================================================
    // Search History
    // =========================================================================

    suspend fun addSearchQuery(userId: Long, query: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = "INSERT INTO user_search_history (user_id, search_query) VALUES (?, ?);"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, query.trim())
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to write search query to TiDB", e)
            false
        }
    }

    suspend fun deleteSearchQuery(userId: Long, query: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = "DELETE FROM user_search_history WHERE user_id = ? AND search_query = ?;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, query.trim())
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete search query from TiDB", e)
            false
        }
    }

    suspend fun clearSearchHistory(userId: Long): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = "DELETE FROM user_search_history WHERE user_id = ?;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeUpdate() >= 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear search history in TiDB", e)
            false
        }
    }

    suspend fun getSearchHistory(userId: Long): List<CloudSearchEntry> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CloudSearchEntry>()
        try {
            val sql = "SELECT id, search_query, UNIX_TIMESTAMP(searched_at) * 1000 AS searched_ms FROM user_search_history WHERE user_id = ? ORDER BY searched_at DESC LIMIT 30;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) {
                            list.add(
                                CloudSearchEntry(
                                    queryId = rs.getLong("id").toString(),
                                    queryText = rs.getString("search_query"),
                                    timestamp = rs.getLong("searched_ms")
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get search history from TiDB", e)
        }
        list
    }

    // =========================================================================
    // Listening History & Analytics
    // =========================================================================

    suspend fun recordPlayback(
        userId: Long,
        videoId: String,
        title: String,
        artist: String,
        artworkUrl: String?
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = """
                INSERT INTO user_listening_history (user_id, video_id, title, artist, artwork_url, play_count, last_played_at)
                VALUES (?, ?, ?, ?, ?, 1, CURRENT_TIMESTAMP)
                ON DUPLICATE KEY UPDATE
                    play_count = play_count + 1,
                    title = VALUES(title),
                    artist = VALUES(artist),
                    artwork_url = VALUES(artwork_url),
                    last_played_at = CURRENT_TIMESTAMP;
            """.trimIndent()

            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, videoId)
                    stmt.setString(3, title)
                    stmt.setString(4, artist)
                    stmt.setString(5, artworkUrl)
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record playback analytics to TiDB", e)
            false
        }
    }

    suspend fun getListeningHistory(userId: Long): List<CloudPlaybackEntry> = withContext(Dispatchers.IO) {
        val list = mutableListOf<CloudPlaybackEntry>()
        try {
            val sql = "SELECT video_id, title, artist, artwork_url, UNIX_TIMESTAMP(last_played_at) * 1000 AS played_ms FROM user_listening_history WHERE user_id = ? ORDER BY last_played_at DESC LIMIT 50;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) {
                            list.add(
                                CloudPlaybackEntry(
                                    trackId = rs.getString("video_id"),
                                    title = rs.getString("title"),
                                    artist = rs.getString("artist"),
                                    coverUrl = rs.getString("artwork_url") ?: "",
                                    lastPlayedTimestamp = rs.getLong("played_ms")
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to fetch listening history from TiDB", e)
        }
        list
    }

    // =========================================================================
    // User Playlists
    // =========================================================================

    suspend fun createPlaylist(
        userId: Long,
        title: String,
        description: String? = null,
        thumbnailUrl: String? = null,
        isPublic: Boolean = false
    ): Result<Long> = withContext(Dispatchers.IO) {
        runCatching {
            val sql = "INSERT INTO playlists (user_id, title, description, thumbnail_url, is_public) VALUES (?, ?, ?, ?, ?);"
            openConnection().use { conn ->
                conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.setString(2, title.trim())
                    stmt.setString(3, description?.trim())
                    stmt.setString(4, thumbnailUrl)
                    stmt.setBoolean(5, isPublic)
                    stmt.executeUpdate()

                    stmt.generatedKeys.use { rs ->
                        if (rs.next()) rs.getLong(1) else -1L
                    }
                }
            }
        }
    }

    suspend fun addTrackToPlaylist(
        playlistId: Long,
        videoId: String,
        title: String,
        artist: String,
        artworkUrl: String?,
        durationSeconds: Int = 0
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val sql = """
                INSERT INTO playlist_tracks (playlist_id, video_id, title, artist, artwork_url, duration_seconds)
                VALUES (?, ?, ?, ?, ?, ?);
            """.trimIndent()
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, playlistId)
                    stmt.setString(2, videoId)
                    stmt.setString(3, title)
                    stmt.setString(4, artist)
                    stmt.setString(5, artworkUrl)
                    stmt.setInt(6, durationSeconds)
                    stmt.executeUpdate() > 0
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to add track to playlist in TiDB", e)
            false
        }
    }

    suspend fun getPlaylists(userId: Long): List<TiDBPlaylist> = withContext(Dispatchers.IO) {
        val list = mutableListOf<TiDBPlaylist>()
        try {
            val sql = """
                SELECT p.id, p.user_id, p.title, p.thumbnail_url, p.description, p.is_public,
                       UNIX_TIMESTAMP(p.created_at) * 1000 AS created_ms,
                       COUNT(pt.id) AS track_count
                FROM playlists p
                LEFT JOIN playlist_tracks pt ON p.id = pt.playlist_id
                WHERE p.user_id = ?
                GROUP BY p.id
                ORDER BY p.created_at DESC;
            """.trimIndent()

            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, userId)
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) {
                            list.add(
                                TiDBPlaylist(
                                    id = rs.getLong("id"),
                                    userId = rs.getLong("user_id"),
                                    title = rs.getString("title"),
                                    thumbnailUrl = rs.getString("thumbnail_url"),
                                    description = rs.getString("description"),
                                    isPublic = rs.getBoolean("is_public"),
                                    trackCount = rs.getInt("track_count"),
                                    createdAt = rs.getLong("created_ms")
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load playlists from TiDB", e)
        }
        list
    }

    suspend fun getPlaylistTracks(playlistId: Long): List<TiDBPlaylistTrack> = withContext(Dispatchers.IO) {
        val list = mutableListOf<TiDBPlaylistTrack>()
        try {
            val sql = "SELECT id, playlist_id, video_id, title, artist, artwork_url, duration_seconds, UNIX_TIMESTAMP(added_at) * 1000 AS added_ms FROM playlist_tracks WHERE playlist_id = ? ORDER BY added_at ASC;"
            openConnection().use { conn ->
                conn.prepareStatement(sql).use { stmt ->
                    stmt.setLong(1, playlistId)
                    stmt.executeQuery().use { rs ->
                        while (rs.next()) {
                            list.add(
                                TiDBPlaylistTrack(
                                    id = rs.getLong("id"),
                                    playlistId = rs.getLong("playlist_id"),
                                    videoId = rs.getString("video_id"),
                                    title = rs.getString("title"),
                                    artist = rs.getString("artist"),
                                    artworkUrl = rs.getString("artwork_url"),
                                    durationSeconds = rs.getInt("duration_seconds"),
                                    addedAt = rs.getLong("added_ms")
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load playlist tracks from TiDB", e)
        }
        list
    }

    private fun mapUser(rs: ResultSet): TiDBUser {
        return TiDBUser(
            id = rs.getLong("id"),
            username = rs.getString("username") ?: "",
            fullName = rs.getString("full_name") ?: "",
            email = rs.getString("email") ?: "",
            phoneNumber = rs.getString("phone_number"),
            profilePictureUrl = rs.getString("profile_picture_url"),
            createdAt = rs.getLong("created_ms")
        )
    }

    companion object {
        @Volatile
        private var instance: TiDBManager? = null

        fun getInstance(): TiDBManager {
            return instance ?: synchronized(this) {
                instance ?: TiDBManager().also { instance = it }
            }
        }
    }
}
