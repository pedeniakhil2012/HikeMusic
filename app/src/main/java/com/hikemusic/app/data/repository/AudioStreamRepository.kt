package com.hikemusic.app.data.repository

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioStreamRepository @Inject constructor() {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(3500, TimeUnit.MILLISECONDS)
        .readTimeout(6000, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(true)
        .build()

    // Verified public Invidious instances supporting ?local=true proxying (zero 403 Forbidden)
    private val invidiousInstances = CopyOnWriteArrayList(listOf(
        "https://yt.chocolatemoo53.com",
        "https://invidious.jing.rocks",
        "https://invidious.privacyredirect.com",
        "https://inv.vern.cc",
        "https://invidious.projectsegfau.lt",
        "https://invidious.einfachzocken.eu"
    ))

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.leptons.xyz",
        "https://pipedapi.adminforge.de",
        "https://api.piped.privacydev.net"
    )

    /**
     * Resolves a direct, playable audio stream URL by videoId.
     * Uses resilient multi-backend failover:
     * 1. Primary: Verified Invidious with ?local=true (proxied streams that bypass IP signature blocks)
     * 2. Secondary: Direct InnerTube resolution (ultra-fast < 1s stream extraction)
     * 3. Tertiary: Public Piped instances failover (audioStreams array & HLS)
     */
    suspend fun getPlayableAudioUrl(videoId: String): String? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null

        // 1. Primary: Verified Invidious instance resolution with ?local=true
        try {
            val invidiousUrl = resolveViaInvidious(videoId)
            if (!invidiousUrl.isNullOrBlank()) {
                Log.d(TAG, "Resolved audio stream via Invidious (?local=true) for $videoId")
                return@withContext invidiousUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Invidious resolution failed for $videoId: ${e.message}")
        }

        // 2. Secondary: Direct InnerTube resolution
        try {
            val innerTubeUrl = resolveDirectInnerTubeAudioUrl(videoId)
            if (!innerTubeUrl.isNullOrBlank()) {
                Log.d(TAG, "Resolved stream via direct InnerTube for $videoId")
                return@withContext innerTubeUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct InnerTube extraction attempt for $videoId failed: ${e.message}")
        }

        // 3. Tertiary: Public Piped instances failover
        try {
            val pipedUrl = resolveViaPiped(videoId)
            if (!pipedUrl.isNullOrBlank()) {
                Log.d(TAG, "Resolved audio stream via Piped for $videoId")
                return@withContext pipedUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Piped resolution failed for $videoId: ${e.message}")
        }

        null
    }

    /**
     * Queries Invidious /api/v1/videos/{videoId}?local=true.
     * Crucial: "?local=true" ensures media streams are proxied through the Invidious server,
     * bypassing Google's IP-bound signature blocks that cause 403 Forbidden.
     */
    private fun resolveViaInvidious(videoId: String): String? {
        for (base in invidiousInstances) {
            try {
                val endpoint = "$base/api/v1/videos/$videoId?local=true"
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use

                    val body = response.body?.string() ?: return@use
                    val root = JSONObject(body)
                    val adaptiveFormats = root.optJSONArray("adaptiveFormats") ?: return@use

                    var bestUrl: String? = null
                    var bestScore = 0

                    for (i in 0 until adaptiveFormats.length()) {
                        val formatObj = adaptiveFormats.getJSONObject(i)
                        val mimeType = formatObj.optString("type", formatObj.optString("mimeType", ""))
                        if (!mimeType.contains("audio", ignoreCase = true)) continue

                        var streamUrl = formatObj.optString("url", "")
                        if (streamUrl.isBlank()) continue

                        // Convert relative proxy URLs to absolute
                        if (streamUrl.startsWith("/")) {
                            streamUrl = base + streamUrl
                        }

                        val itag = formatObj.optInt("itag", 0)
                        val bitrate = formatObj.optInt("bitrate", 0)
                        val isOpus251 = (itag == 251)
                        val isAac140 = (itag == 140)
                        val isOpus = mimeType.contains("opus", ignoreCase = true)

                        val score = bitrate + if (isOpus251) 60000 else if (isOpus) 30000 else if (isAac140) 20000 else 0
                        if (score > bestScore) {
                            bestScore = score
                            bestUrl = streamUrl
                        }
                    }

                    if (!bestUrl.isNullOrBlank()) {
                        // Promote successful instance to front of list for instant future playback
                        if (invidiousInstances.firstOrNull() != base) {
                            invidiousInstances.remove(base)
                            invidiousInstances.add(0, base)
                        }
                        return com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(bestUrl)
                    }

                    // Fallback to HLS manifest if present
                    val hlsUrl = root.optString("hlsUrl", "")
                    if (hlsUrl.isNotBlank()) {
                        val fullHls = if (hlsUrl.startsWith("/")) base + hlsUrl else hlsUrl
                        return fullHls
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Invidious instance $base failed for $videoId: ${e.message}")
            }
        }
        return null
    }

    private fun resolveViaPiped(videoId: String): String? {
        for (baseUrl in pipedInstances) {
            try {
                val endpoint = "$baseUrl/streams/$videoId"
                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use

                    val bodyString = response.body?.string() ?: return@use
                    val json = JSONObject(bodyString)

                    val audioStreams = json.optJSONArray("audioStreams")
                    if (audioStreams != null && audioStreams.length() > 0) {
                        var selectedUrl: String? = null
                        for (i in 0 until audioStreams.length()) {
                            val streamObj = audioStreams.getJSONObject(i)
                            val format = streamObj.optString("format", "")
                            val url = streamObj.optString("url", "")

                            if (url.isNotBlank()) {
                                if (format.contains("OPUS", ignoreCase = true) || format.contains("WEB", ignoreCase = true)) {
                                    selectedUrl = url
                                    break
                                }
                                if (selectedUrl == null) selectedUrl = url
                            }
                        }
                        if (!selectedUrl.isNullOrBlank()) {
                            Log.d(TAG, "Resolved stream via $baseUrl for $videoId")
                            return com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(selectedUrl)
                        }
                    }

                    val hlsUrl = json.optString("hls", "")
                    if (hlsUrl.isNotBlank()) {
                        return hlsUrl
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Piped instance $baseUrl failed for $videoId: ${e.message}")
            }
        }
        return null
    }

    private fun resolveDirectInnerTubeAudioUrl(videoId: String): String? {
        val payload = """
            {
                "context": {
                    "client": {
                        "clientName": "ANDROID_VR",
                        "clientVersion": "1.60.19",
                        "hl": "en",
                        "gl": "US"
                    }
                },
                "videoId": "$videoId",
                "contentCheckOk": true,
                "racyCheckOk": true
            }
        """.trimIndent()

        val request = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14; Quest 3) AppleWebKit/537.36")
            .header("Content-Type", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val bodyString = response.body?.string() ?: return null
            val root = JSONObject(bodyString)

            val streamingData = root.optJSONObject("streamingData") ?: return null
            val adaptiveFormats = streamingData.optJSONArray("adaptiveFormats") ?: return null

            var bestUrl: String? = null
            var bestScore = 0

            for (i in 0 until adaptiveFormats.length()) {
                val formatObj = adaptiveFormats.getJSONObject(i)
                val mimeType = formatObj.optString("mimeType", "")
                if (!mimeType.contains("audio", ignoreCase = true)) continue

                val streamUrl = formatObj.optString("url", "")
                if (streamUrl.isBlank()) continue

                val itag = formatObj.optInt("itag", 0)
                val bitrate = formatObj.optInt("bitrate", 0)
                val isOpus251 = (itag == 251)
                val isAac140 = (itag == 140)
                val isOpus = mimeType.contains("opus", ignoreCase = true)

                val score = bitrate + if (isOpus251) 60000 else if (isOpus) 30000 else if (isAac140) 20000 else 0
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = streamUrl
                }
            }

            if (!bestUrl.isNullOrBlank()) {
                return com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(bestUrl)
            }

            val hlsManifest = streamingData.optString("hlsManifestUrl", "")
            if (hlsManifest.isNotBlank()) {
                return hlsManifest
            }
        }
        return null
    }

    companion object {
        private const val TAG = "AudioStreamRepo"

        @Volatile
        private var instance: AudioStreamRepository? = null

        fun getInstance(): AudioStreamRepository {
            return instance ?: synchronized(this) {
                instance ?: AudioStreamRepository().also { instance = it }
            }
        }
    }
}
