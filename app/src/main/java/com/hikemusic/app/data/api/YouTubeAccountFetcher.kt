package com.hikemusic.app.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class YouTubeAccountProfile(
    val displayName: String,
    val avatarUrl: String,
    val emailOrHandle: String? = null
)

object YouTubeAccountFetcher {
    private const val TAG = "YouTubeAccountFetcher"
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    fun extractSapisid(cookieString: String): String? {
        val cookies = cookieString.split(";")
        for (cookie in cookies) {
            val trimmed = cookie.trim()
            if (trimmed.startsWith("SAPISID=") || trimmed.startsWith("__Secure-3PAPISID=")) {
                return trimmed.substringAfter("=").trim()
            }
        }
        return null
    }

    fun generateSapisidHash(sapisid: String, origin: String = "https://music.youtube.com"): String {
        val timestamp = System.currentTimeMillis() / 1000
        val input = "$timestamp $sapisid $origin"
        val digest = MessageDigest.getInstance("SHA-1")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        val sha1Hex = hashBytes.joinToString("") { "%02x".format(it) }
        return "SAPISIDHASH ${timestamp}_$sha1Hex"
    }

    /**
     * Intercepts authenticated cookies and calls the YouTube InnerTube account_menu API
     * to fetch the user's actual Google Account name and profile picture URL.
     */
    suspend fun fetchAccountProfile(cookieString: String): YouTubeAccountProfile? = withContext(Dispatchers.IO) {
        if (cookieString.isBlank()) return@withContext null

        val sapisid = extractSapisid(cookieString)

        val endpoints = listOf(
            "https://music.youtube.com/youtubei/v1/account/account_menu",
            "https://www.youtube.com/youtubei/v1/account/account_menu"
        )

        for (endpoint in endpoints) {
            try {
                val origin = if (endpoint.contains("music.youtube")) "https://music.youtube.com" else "https://www.youtube.com"
                val auth = sapisid?.let { generateSapisidHash(it, origin) }

                val payload = JsonObject().apply {
                    val contextObj = JsonObject().apply {
                        val clientObj = JsonObject().apply {
                            addProperty("clientName", if (endpoint.contains("music.youtube")) "WEB_REMIX" else "WEB")
                            addProperty("clientVersion", if (endpoint.contains("music.youtube")) "1.20240101.01.00" else "2.20240101.00.00")
                            addProperty("hl", "en")
                        }
                        add("client", clientObj)
                    }
                    add("context", contextObj)
                }

                val requestBuilder = Request.Builder()
                    .url(endpoint)
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .header("Content-Type", "application/json")
                    .header("Origin", origin)
                    .header("Referer", "$origin/")
                    .header("Cookie", cookieString)

                if (!auth.isNullOrBlank()) {
                    requestBuilder.header("Authorization", auth)
                }

                val request = requestBuilder.build()
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val profile = parseAccountMenuResponse(body)
                        if (profile != null && profile.displayName.isNotBlank()) {
                            Log.i(TAG, "Successfully extracted YouTube Account: ${profile.displayName}, avatar: ${profile.avatarUrl}")
                            return@withContext profile
                        }
                    } else {
                        Log.w(TAG, "Account menu returned ${response.code} on $endpoint")
                    }
                    Unit
                }
            } catch (e: Exception) {
                Log.w(TAG, "Account menu request failed on $endpoint: ${e.message}")
            }
        }
        null
    }

    private fun parseAccountMenuResponse(json: String): YouTubeAccountProfile? {
        return try {
            val root = gson.fromJson(json, JsonObject::class.java) ?: return null
            // Standard path: actions[0].openPopupAction.popup.multiPageMenuRenderer.header.activeAccountHeaderRenderer
            val actions = root.getAsJsonArray("actions")
            if (actions != null && actions.size() > 0) {
                val action0 = actions.get(0).asJsonObject
                val popup = action0.getAsJsonObject("openPopupAction")?.getAsJsonObject("popup")
                val header = popup?.getAsJsonObject("multiPageMenuRenderer")?.getAsJsonObject("header")
                val activeHeader = header?.getAsJsonObject("activeAccountHeaderRenderer")
                if (activeHeader != null) {
                    val profile = extractFromActiveHeader(activeHeader)
                    if (profile != null) return profile
                }
            }
            // Fallback recursive search
            findRendererRecursively(root)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse account menu response", e)
            null
        }
    }

    private fun extractFromActiveHeader(activeHeader: JsonObject): YouTubeAccountProfile? {
        val nameRuns = activeHeader.getAsJsonObject("accountName")?.getAsJsonArray("runs")
        val displayName = nameRuns?.get(0)?.asJsonObject?.get("text")?.asString ?: "Google User"

        val handleRuns = activeHeader.getAsJsonObject("channelHandle")?.getAsJsonArray("runs")
        val handle = handleRuns?.get(0)?.asJsonObject?.get("text")?.asString
            ?: activeHeader.getAsJsonObject("email")?.getAsJsonArray("runs")?.get(0)?.asJsonObject?.get("text")?.asString

        val thumbnails = activeHeader.getAsJsonObject("accountPhoto")?.getAsJsonArray("thumbnails")
        val avatarUrl = if (thumbnails != null && thumbnails.size() > 0) {
            thumbnails.get(thumbnails.size() - 1).asJsonObject.get("url")?.asString.orEmpty()
        } else {
            ""
        }

        return YouTubeAccountProfile(
            displayName = displayName,
            avatarUrl = avatarUrl,
            emailOrHandle = handle
        )
    }

    private fun findRendererRecursively(element: JsonElement): YouTubeAccountProfile? {
        if (element.isJsonObject) {
            val obj = element.asJsonObject
            if (obj.has("activeAccountHeaderRenderer")) {
                val sub = obj.getAsJsonObject("activeAccountHeaderRenderer")
                val profile = extractFromActiveHeader(sub)
                if (profile != null) return profile
            }
            for (entry in obj.entrySet()) {
                val found = findRendererRecursively(entry.value)
                if (found != null) return found
            }
        } else if (element.isJsonArray) {
            for (item in element.asJsonArray) {
                val found = findRendererRecursively(item)
                if (found != null) return found
            }
        }
        return null
    }
}
