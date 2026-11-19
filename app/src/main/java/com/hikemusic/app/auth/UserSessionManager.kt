package com.hikemusic.app.auth

import android.content.Context
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.model.UserSession
import kotlinx.coroutines.flow.StateFlow

class UserSessionManager private constructor(private val context: Context) {

    private val authRepository: AuthRepository = AuthRepository.getInstance(context)

    val session: StateFlow<UserSession> = authRepository.session

    suspend fun saveUserProfile(
        name: String,
        email: String,
        avatarUrl: String?
    ) {
        authRepository.connectGoogle(
            displayName = name,
            email = email,
            avatarUrl = avatarUrl
        )
    }

    suspend fun updateCustomProfile(
        name: String,
        avatarUrl: String?
    ) {
        authRepository.updateCustomProfile(name, avatarUrl)
    }

    suspend fun saveSession(
        displayName: String,
        avatarUrl: String?,
        email: String? = null,
        cookie: String? = null
    ) {
        if (!cookie.isNullOrBlank()) {
            authRepository.connectWithCookie(
                cookieString = cookie,
                displayName = displayName,
                avatarUrl = avatarUrl,
                email = email
            )
        } else {
            authRepository.connectGoogle(
                displayName = displayName,
                email = email ?: "",
                avatarUrl = avatarUrl
            )
        }
    }

    suspend fun saveGitHubSession(
        username: String,
        displayName: String,
        avatarUrl: String?,
        email: String? = null,
        token: String? = null
    ) {
        authRepository.connectGitHub(
            username = username,
            displayName = displayName,
            avatarUrl = avatarUrl,
            email = email,
            token = token
        )
    }

    suspend fun clearSession() {
        authRepository.logout()
    }

    companion object {
        @Volatile
        private var instance: UserSessionManager? = null

        fun getInstance(context: Context): UserSessionManager {
            return instance ?: synchronized(this) {
                instance ?: UserSessionManager(context.applicationContext).also { instance = it }
            }
        }

        suspend fun saveUserProfile(
            context: Context,
            name: String,
            email: String,
            avatarUrl: String?
        ) {
            getInstance(context).saveUserProfile(name, email, avatarUrl)
        }
    }
}
