package com.hikemusic.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.hikemusic.app.model.UserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AuthRepository(context: Context) {

    companion object {
        private const val PREFS_NAME = "hike_auth_prefs"
        private const val KEY_SESSION = "key_user_session"

        @Volatile
        private var instance: AuthRepository? = null

        fun getInstance(context: Context): AuthRepository {
            return instance ?: synchronized(this) {
                instance ?: AuthRepository(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _session = MutableStateFlow(loadSession())
    val session: StateFlow<UserSession> = _session.asStateFlow()

    private fun loadSession(): UserSession {
        val json = prefs.getString(KEY_SESSION, null) ?: return UserSession(isLoggedIn = false)
        return try {
            val loaded = gson.fromJson(json, UserSession::class.java) ?: UserSession(isLoggedIn = false)
            if (loaded.email?.let { it.contains("pedeniakhil", ignoreCase = true) || it.contains("@hikemusic.app", ignoreCase = true) } == true) {
                val cleaned = loaded.copy(email = null)
                persistSession(cleaned)
                cleaned
            } else {
                loaded
            }
        } catch (e: Exception) {
            UserSession(isLoggedIn = false)
        }
    }

    private fun persistSession(session: UserSession) {
        val sanitized = if (session.email?.let { it.contains("pedeniakhil", ignoreCase = true) || it.contains("@hikemusic.app", ignoreCase = true) } == true) {
            session.copy(email = null)
        } else {
            session
        }
        val json = gson.toJson(sanitized)
        prefs.edit().putString(KEY_SESSION, json).apply()
        _session.value = sanitized
    }

    suspend fun loginHikeAccount(user: com.hikemusic.app.data.tidb.TiDBUser): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = user.email.takeIf { it.isNotBlank() && !it.contains("pedeniakhil", ignoreCase = true) && !it.contains("@hikemusic.app", ignoreCase = true) }
            val updated = UserSession(
                isLoggedIn = true,
                userId = user.id.toString(),
                displayName = user.fullName.ifBlank { user.username },
                email = cleanEmail,
                avatarUrl = user.profilePictureUrl?.takeIf { it.isNotBlank() },
                isGoogleConnected = false
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectGitHub(
        username: String,
        displayName: String,
        avatarUrl: String?,
        email: String? = null,
        token: String? = null
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            val cleanEmail = email?.takeIf { it.isNotBlank() && !it.contains("pedeniakhil", ignoreCase = true) && !it.contains("@hikemusic.app", ignoreCase = true) }
            val updated = UserSession(
                isLoggedIn = true,
                userId = "github_${username.lowercase()}",
                displayName = displayName.ifBlank { username },
                email = cleanEmail,
                avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
                oauthToken = token,
                isGoogleConnected = false,
                isGitHubConnected = true,
                githubUsername = username
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectGoogle(
        displayName: String = "Google User",
        email: String = "",
        avatarUrl: String? = null,
        token: String? = null
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            val updated = UserSession(
                isLoggedIn = true,
                userId = "google_${if (email.isNotBlank()) email.hashCode() else System.currentTimeMillis()}",
                displayName = displayName,
                email = email.ifBlank { null },
                avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
                oauthToken = token,
                isGoogleConnected = true
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun connectWithCookie(
        cookieString: String,
        displayName: String = "Google Account",
        avatarUrl: String? = null,
        email: String? = "Google Account Connected"
    ): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            if (cookieString.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Cookie cannot be empty"))
            }
            val updated = UserSession(
                isLoggedIn = true,
                userId = "yt_${cookieString.hashCode()}",
                displayName = displayName,
                email = email,
                avatarUrl = avatarUrl?.takeIf { it.isNotBlank() },
                authCookie = cookieString,
                isGoogleConnected = true
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAvatarUrl(newAvatarUrl: String): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            val current = _session.value
            val updated = current.copy(
                avatarUrl = newAvatarUrl.ifBlank { null }
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCustomProfile(name: String, avatarUrl: String?): Result<UserSession> = withContext(Dispatchers.IO) {
        try {
            val current = _session.value
            val cleanName = name.trim().ifBlank { "User" }
            val updated = current.copy(
                isLoggedIn = true,
                displayName = cleanName,
                avatarUrl = avatarUrl?.takeIf { it.isNotBlank() }
            )
            persistSession(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            prefs.edit().remove(KEY_SESSION).apply()
            _session.value = UserSession(isLoggedIn = false)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
