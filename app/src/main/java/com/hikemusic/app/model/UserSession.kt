package com.hikemusic.app.model

import java.io.Serializable

data class UserProfile(
    val name: String,
    val email: String,
    val avatarUrl: String?
) : Serializable

data class UserSession(
    val isLoggedIn: Boolean = false,
    val userId: String = "guest_default",
    val displayName: String = "Guest User",
    val email: String? = null,
    val avatarUrl: String? = null,
    val authCookie: String? = null,
    val oauthToken: String? = null,
    val isGoogleConnected: Boolean = false,
    val isGitHubConnected: Boolean = false,
    val githubUsername: String? = null
) : Serializable {

    val isGuest: Boolean
        get() = !isLoggedIn

    val shortName: String
        get() = if (isLoggedIn) displayName.split(" ").firstOrNull() ?: displayName else "Guest"

    val userProfile: UserProfile
        get() = UserProfile(
            name = if (isLoggedIn && displayName.isNotBlank()) displayName else "Guest User",
            email = email ?: "",
            avatarUrl = avatarUrl
        )
}
