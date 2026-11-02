package com.hikemusic.app.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class GitHubAccountProfile(
    val username: String,
    val displayName: String,
    val avatarUrl: String,
    val email: String? = null,
    val bio: String? = null,
    val publicRepos: Int = 0,
    val followers: Int = 0,
    val following: Int = 0,
    val htmlUrl: String = "https://github.com/$username"
)

object GitHubAccountFetcher {
    private const val TAG = "GitHubAccountFetcher"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    /**
     * Extracts GitHub username from cookie string (sniffing `dotcom_user`).
     */
    fun extractUsernameFromCookies(cookieString: String): String? {
        if (cookieString.isBlank()) return null
        val cookies = cookieString.split(";")
        for (cookie in cookies) {
            val trimmed = cookie.trim()
            if (trimmed.startsWith("dotcom_user=")) {
                val user = trimmed.substringAfter("=").trim()
                if (user.isNotBlank()) return user
            }
        }
        return null
    }

    /**
     * Extracts username if user navigated to their own profile page like https://github.com/username
     */
    fun extractUsernameFromUrl(url: String): String? {
        if (url.isBlank()) return null
        val lower = url.lowercase()
        // Skip common non-user pages
        val ignoreList = listOf(
            "login", "session", "join", "signup", "settings", "notifications",
            "explore", "trending", "features", "pricing", "about", "contact",
            "security", "terms", "privacy", "orgs", "organizations"
        )
        val regex = Regex("^https?://(?:www\\.)?github\\.com/([a-zA-Z0-9_-]+)(?:/.*)?$")
        val match = regex.find(url) ?: return null
        val segment = match.groupValues.getOrNull(1) ?: return null
        return if (segment.lowercase() in ignoreList) null else segment
    }

    /**
     * Fetches public GitHub user profile by username.
     */
    suspend fun fetchProfileByUsername(username: String): Result<GitHubAccountProfile> = withContext(Dispatchers.IO) {
        val cleanUsername = username.trim().removePrefix("@")
        if (cleanUsername.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Username cannot be empty"))
        }

        try {
            val request = Request.Builder()
                .url("https://api.github.com/users/$cleanUsername")
                .header("User-Agent", "HikeMusic-Android")
                .header("Accept", "application/vnd.github.v3+json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    return@withContext Result.failure(
                        if (code == 404) Exception("GitHub user '@$cleanUsername' not found")
                        else Exception("GitHub API error (HTTP $code)")
                    )
                }

                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty GitHub response"))
                val json = gson.fromJson(body, JsonObject::class.java)

                val login = json.get("login")?.asString ?: cleanUsername
                val name = json.get("name")?.takeIf { !it.isJsonNull }?.asString?.ifBlank { login } ?: login
                val avatar = json.get("avatar_url")?.takeIf { !it.isJsonNull }?.asString ?: "https://github.com/identicons/$login.png"
                val email = json.get("email")?.takeIf { !it.isJsonNull }?.asString
                val bio = json.get("bio")?.takeIf { !it.isJsonNull }?.asString
                val publicRepos = json.get("public_repos")?.asInt ?: 0
                val followers = json.get("followers")?.asInt ?: 0
                val following = json.get("following")?.asInt ?: 0
                val htmlUrl = json.get("html_url")?.takeIf { !it.isJsonNull }?.asString ?: "https://github.com/$login"

                Result.success(
                    GitHubAccountProfile(
                        username = login,
                        displayName = name,
                        avatarUrl = avatar,
                        email = email,
                        bio = bio,
                        publicRepos = publicRepos,
                        followers = followers,
                        following = following,
                        htmlUrl = htmlUrl
                    )
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to fetch GitHub profile for $cleanUsername", t)
            Result.failure(t)
        }
    }

    /**
     * Fetches GitHub user profile using a Personal Access Token (PAT) or OAuth token.
     */
    suspend fun fetchProfileByToken(token: String): Result<GitHubAccountProfile> = withContext(Dispatchers.IO) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Token cannot be empty"))
        }

        try {
            val authHeader = if (cleanToken.startsWith("Bearer ", ignoreCase = true) || cleanToken.startsWith("token ", ignoreCase = true)) {
                cleanToken
            } else {
                "token $cleanToken"
            }

            val request = Request.Builder()
                .url("https://api.github.com/user")
                .header("User-Agent", "HikeMusic-Android")
                .header("Authorization", authHeader)
                .header("Accept", "application/vnd.github.v3+json")
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("Invalid GitHub token (HTTP ${response.code})"))
                }

                val body = response.body?.string() ?: return@withContext Result.failure(Exception("Empty GitHub response"))
                val json = gson.fromJson(body, JsonObject::class.java)

                val login = json.get("login")?.asString ?: "github_user"
                val name = json.get("name")?.takeIf { !it.isJsonNull }?.asString?.ifBlank { login } ?: login
                val avatar = json.get("avatar_url")?.takeIf { !it.isJsonNull }?.asString ?: "https://github.com/identicons/$login.png"
                var email = json.get("email")?.takeIf { !it.isJsonNull }?.asString
                val bio = json.get("bio")?.takeIf { !it.isJsonNull }?.asString
                val publicRepos = json.get("public_repos")?.asInt ?: 0
                val followers = json.get("followers")?.asInt ?: 0
                val following = json.get("following")?.asInt ?: 0
                val htmlUrl = json.get("html_url")?.takeIf { !it.isJsonNull }?.asString ?: "https://github.com/$login"

                // Try fetching primary email if missing
                if (email.isNullOrBlank()) {
                    try {
                        val emailRequest = Request.Builder()
                            .url("https://api.github.com/user/emails")
                            .header("User-Agent", "HikeMusic-Android")
                            .header("Authorization", authHeader)
                            .header("Accept", "application/vnd.github.v3+json")
                            .get()
                            .build()

                        client.newCall(emailRequest).execute().use { emailResponse ->
                            if (emailResponse.isSuccessful) {
                                val emailBody = emailResponse.body?.string()
                                if (!emailBody.isNullOrBlank()) {
                                    val emailsArr = gson.fromJson(emailBody, com.google.gson.JsonArray::class.java)
                                    for (element in emailsArr) {
                                        val obj = element.asJsonObject
                                        val isPrimary = obj.get("primary")?.asBoolean ?: false
                                        val address = obj.get("email")?.asString
                                        if (isPrimary && !address.isNullOrBlank()) {
                                            email = address
                                            break
                                        }
                                    }
                                }
                            }
                        }
                    } catch (_: Exception) {}
                }

                Result.success(
                    GitHubAccountProfile(
                        username = login,
                        displayName = name,
                        avatarUrl = avatar,
                        email = email,
                        bio = bio,
                        publicRepos = publicRepos,
                        followers = followers,
                        following = following,
                        htmlUrl = htmlUrl
                    )
                )
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to authenticate with GitHub token", t)
            Result.failure(t)
        }
    }
}
