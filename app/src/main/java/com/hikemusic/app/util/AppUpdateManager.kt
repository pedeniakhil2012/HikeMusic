package com.hikemusic.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class UpdateInfo(
    val latestVersion: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val hasUpdate: Boolean
)

class AppUpdateManager(private val context: Context? = null) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun checkForUpdates(owner: String = "pedeniakhil2012"): Result<UpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://api.github.com/repos/$owner/HikeMusic/releases/latest"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/vnd.github.v3+json")
                .header("User-Agent", "HikeMusic-Android")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                if (response.code == 404) {
                    throw IOException("GitHub release endpoint returned 404. Verify repository visibility or check back later.")
                }
                throw IOException("Failed to check for updates: HTTP ${response.code}")
            }

            val body = response.body?.string() ?: throw IOException("Empty response")
            val json = JSONObject(body)

            val tagName = json.getString("tag_name").removePrefix("v") // e.g., "1.1.10"
            val bodyNotes = json.optString("body", "No release notes provided.")

            // Find APK asset download URL
            var apkDownloadUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    val name = asset.getString("name")
                    if (name.endsWith(".apk")) {
                        apkDownloadUrl = asset.getString("browser_download_url")
                        break
                    }
                }
            }

            if (apkDownloadUrl.isBlank()) {
                apkDownloadUrl = json.optString("html_url", "https://github.com/$owner/HikeMusic/releases/latest")
            }

            val currentVersion = getCurrentVersionName()
            val isNewer = isVersionGreater(tagName, currentVersion)

            UpdateInfo(
                latestVersion = tagName,
                downloadUrl = apkDownloadUrl,
                releaseNotes = bodyNotes,
                hasUpdate = isNewer
            )
        }
    }

    fun getCurrentVersionName(): String {
        val ctx = context ?: return "1.5.4"
        return try {
            val pInfo = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            pInfo.versionName ?: "1.5.4"
        } catch (e: Exception) {
            "1.5.4"
        }
    }

    fun getCurrentVersionCode(): Long {
        val ctx = context ?: return 17L
        return try {
            val pInfo = ctx.packageManager.getPackageInfo(ctx.packageName, 0)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
        } catch (e: Exception) {
            17L
        }
    }

    fun openDownloadUrl(downloadUrl: String) {
        val ctx = context ?: return
        val targetUrl = if (downloadUrl.isNotBlank()) downloadUrl else "https://github.com/pedeniakhil2012/HikeMusic/releases/latest"
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
        } catch (e: Exception) {
            Log.e("AppUpdateManager", "Failed to launch download URL: $targetUrl", e)
        }
    }

    fun isVersionGreater(remote: String, local: String): Boolean = Companion.isVersionGreater(remote, local)

    companion object {
        fun isVersionGreater(remote: String, local: String): Boolean {
            val remoteParts = remote.split(".").mapNotNull { it.toIntOrNull() }
            val localParts = local.split(".").mapNotNull { it.toIntOrNull() }
            val length = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until length) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }
    }
}
