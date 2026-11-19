package com.hikemusic.app.data.repository

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Direct YouTube InnerTube Audio Stream Repository (LastWave-Native Architecture).
 *
 * Obtains pristine, unthrottled, direct audio stream URLs directly from Google Video servers
 * via official YouTube InnerTube mobile client endpoints (ANDROID & IOS).
 * Completely eliminates slow, fragile third-party proxy scraping (Invidious / Piped).
 */
@Singleton
class AudioStreamRepository @Inject constructor() {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6000, TimeUnit.MILLISECONDS)
        .readTimeout(10000, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private data class CachedStream(
        val url: String,
        val expiresAtMs: Long,
        val isAac: Boolean
    )

    // In-memory stream cache to avoid repeated round-trips for the same track
    private val streamCache = ConcurrentHashMap<String, CachedStream>()

    private data class InnerTubeClient(
        val name: String,
        val version: String,
        val apiKey: String,
        val userAgent: String,
        val osName: String? = null,
        val osVersion: String? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val androidSdkVersion: Int? = null,
        val gl: String = "US"
    )

    private val CLIENTS = listOf(
        InnerTubeClient(
            name = "ANDROID",
            version = "20.10.38",
            apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14; Pixel 8) gzip",
            osName = "Android",
            osVersion = "14",
            deviceMake = "Google",
            deviceModel = "Pixel 8",
            androidSdkVersion = 34,
            gl = "IN"
        ),
        InnerTubeClient(
            name = "ANDROID",
            version = "20.10.38",
            apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14; Pixel 8) gzip",
            osName = "Android",
            osVersion = "14",
            deviceMake = "Google",
            deviceModel = "Pixel 8",
            androidSdkVersion = 34,
            gl = "US"
        ),
        InnerTubeClient(
            name = "IOS",
            version = "20.03.02",
            apiKey = "AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc",
            userAgent = "com.google.ios.youtube/20.03.02 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)",
            osName = "iOS",
            osVersion = "18.2",
            deviceMake = "Apple",
            deviceModel = "iPhone16,2",
            gl = "US"
        )
    )

    /**
     * Resolves a direct, playable audio stream URL by videoId.
     * Checks in-memory cache first, then queries direct InnerTube clients in failover order.
     */
    suspend fun getPlayableAudioUrl(
        videoId: String,
        preferAac: Boolean = true,
        excludeUrl: String? = null
    ): String? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null

        val now = System.currentTimeMillis()

        // 1. Check in-memory cache
        val cached = streamCache[videoId]
        if (cached != null) {
            val remainingMs = cached.expiresAtMs - now
            if (remainingMs > 60_000L && cached.url != excludeUrl) {
                Log.d(TAG, "Serving audio stream from cache for $videoId (expires in ${remainingMs / 1000}s)")
                return@withContext cached.url
            } else {
                streamCache.remove(videoId)
            }
        }

        // 2. Query direct YouTube InnerTube clients in failover order
        for (client in CLIENTS) {
            try {
                val resolved = resolveFromClient(videoId, client, preferAac = preferAac, excludeUrl = excludeUrl)
                if (!resolved.isNullOrBlank() && resolved != excludeUrl) {
                    Log.i(TAG, "Direct InnerTube stream resolved via ${client.name} (gl=${client.gl}) for $videoId")
                    // Google Video links expire after ~6 hours; cache for 5.5 hours
                    val expiresAt = now + (5.5 * 3600 * 1000).toLong()
                    streamCache[videoId] = CachedStream(
                        url = resolved,
                        expiresAtMs = expiresAt,
                        isAac = preferAac
                    )
                    return@withContext resolved
                }
            } catch (e: Exception) {
                Log.w(TAG, "InnerTube client ${client.name} (gl=${client.gl}) failed for $videoId: ${e.message}")
            }
        }

        // 3. Fallback: try alternate format (Opus <-> AAC inversion) across clients
        if (excludeUrl != null) {
            for (client in CLIENTS) {
                try {
                    val alternate = resolveFromClient(videoId, client, preferAac = !preferAac, excludeUrl = excludeUrl)
                    if (!alternate.isNullOrBlank() && alternate != excludeUrl) {
                        Log.i(TAG, "Alternate format stream resolved via ${client.name} for $videoId")
                        return@withContext alternate
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Alternate format failed for ${client.name}: ${e.message}")
                }
            }
        }

        Log.e(TAG, "All direct InnerTube client tiers exhausted for videoId: $videoId")
        null
    }

    private fun resolveFromClient(
        videoId: String,
        client: InnerTubeClient,
        preferAac: Boolean,
        excludeUrl: String?
    ): String? {
        val clientJson = JsonObject().apply {
            addProperty("clientName", client.name)
            addProperty("clientVersion", client.version)
            addProperty("hl", "en")
            addProperty("gl", client.gl)
            client.osName?.let { addProperty("osName", it) }
            client.osVersion?.let { addProperty("osVersion", it) }
            client.deviceMake?.let { addProperty("deviceMake", it) }
            client.deviceModel?.let { addProperty("deviceModel", it) }
            client.androidSdkVersion?.let { addProperty("androidSdkVersion", it) }
        }

        val contextJson = JsonObject().apply {
            add("client", clientJson)
        }

        val payload = JsonObject().apply {
            add("context", contextJson)
            addProperty("videoId", videoId)
            addProperty("contentCheckOk", true)
            addProperty("racyCheckOk", true)
        }

        val requestUrl = "https://www.youtube.com/youtubei/v1/player?key=${client.apiKey}&prettyPrint=false"
        val request = Request.Builder()
            .url(requestUrl)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", client.userAgent)
            .header("Content-Type", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "InnerTube ${client.name} HTTP error: ${response.code} for $videoId")
                return null
            }
            val bodyString = response.body?.string() ?: return null
            val root = try {
                JsonParser.parseString(bodyString).asJsonObject
            } catch (e: Exception) {
                return null
            }

            val playability = root.getAsJsonObject("playabilityStatus")
            val status = playability?.get("status")?.asString ?: ""
            if (status != "OK") {
                val reason = playability?.get("reason")?.asString ?: "unknown"
                Log.w(TAG, "InnerTube ${client.name} status '$status' for $videoId: $reason")
                return null
            }

            val streamingData = root.getAsJsonObject("streamingData") ?: return null
            val adaptiveFormats = streamingData.getAsJsonArray("adaptiveFormats")
            val muxedFormats = streamingData.getAsJsonArray("formats")

            val formatsToInspect = mutableListOf<JsonObject>()
            adaptiveFormats?.forEach { if (it.isJsonObject) formatsToInspect.add(it.asJsonObject) }
            muxedFormats?.forEach { if (it.isJsonObject) formatsToInspect.add(it.asJsonObject) }

            if (formatsToInspect.isEmpty()) return null

            val scoredCandidates = formatsToInspect.mapNotNull { formatObj ->
                val streamUrl = formatObj.get("url")?.asString ?: return@mapNotNull null
                if (streamUrl.isBlank() || streamUrl == excludeUrl) return@mapNotNull null

                val mimeType = formatObj.get("mimeType")?.asString ?: ""
                val itag = formatObj.get("itag")?.asInt ?: 0
                val bitrate = formatObj.get("bitrate")?.asInt ?: 0
                val isOpus251 = (itag == 251)
                val isAac140 = (itag == 140)
                val isAudioOnly = mimeType.contains("audio", ignoreCase = true) && !mimeType.contains("video", ignoreCase = true)
                val isMuxed = mimeType.contains("video", ignoreCase = true) && mimeType.contains("audio", ignoreCase = true)

                if (!isAudioOnly && !isMuxed && !mimeType.contains("audio", ignoreCase = true)) return@mapNotNull null

                val baseScore = when {
                    isAac140 -> if (preferAac) 10_000_000 else 9_000_000
                    isOpus251 -> if (!preferAac) 10_000_000 else 9_000_000
                    isAudioOnly -> 8_000_000
                    else -> 3_000_000
                }
                (baseScore + bitrate) to streamUrl
            }.sortedByDescending { it.first }

            // Probe candidates to guarantee stream playability before returning
            for ((_, candidateUrl) in scoredCandidates) {
                if (probePlayable(candidateUrl)) {
                    Log.i(TAG, "Stream probe validated (HTTP 206) for $videoId via ${client.name}")
                    return candidateUrl
                }
            }

            // Fallback: HLS segmented manifest
            val hlsManifest = streamingData.get("hlsManifestUrl")?.asString ?: ""
            if (hlsManifest.isNotBlank()) {
                return hlsManifest
            }
        }
        return null
    }

    private fun probePlayable(url: String): Boolean {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "audio/*,*/*;q=0.8")
            .header("Accept-Encoding", "identity")
            .header("Range", "bytes=0-1024")
            .build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                response.code == 200 || response.code == 206
            }
        } catch (e: Exception) {
            false
        }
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
