package com.hikemusic.app.data.repository

import android.util.Log
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AudioStreamRepository @Inject constructor() {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6000, TimeUnit.MILLISECONDS)
        .readTimeout(10000, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    // Verified public Invidious instances supporting ?local=true proxying
    private val invidiousInstances = CopyOnWriteArrayList(listOf(
        "https://yt.chocolatemoo53.com",
        "https://invidious.projectsegfau.lt",
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://invidious.jing.rocks",
        "https://inv.tux.pizza",
        "https://invidious.privacyredirect.com"
    ))

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.leptons.xyz",
        "https://pipedapi.adminforge.de",
        "https://api.piped.privacydev.net"
    )

    /**
     * Resolves a direct, playable audio stream URL by videoId.
     * Uses resilient multi-tier failover:
     * 1. Primary: Direct InnerTube Android client extraction (Target Region IN - Instant <200ms latency, zero proxy delays)
     * 2. Secondary: Direct InnerTube Android client extraction (Fallback Region US)
     * 3. Alternate: Inverted format (AAC <-> Opus) extraction to bypass codec stalls
     * 4. Tertiary: Verified Invidious with ?local=true proxying
     * 5. Quaternary: Public Piped instances failover
     */
    suspend fun getPlayableAudioUrl(
        videoId: String,
        preferAac: Boolean = true,
        excludeUrl: String? = null
    ): String? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null

        // 1. Primary: Direct InnerTube Android client (Target Region IN - unthrottled direct stream)
        try {
            val innerTubeUrl = resolveDirectInnerTubeAudioUrl(videoId, gl = "IN", preferAac = preferAac, excludeUrl = excludeUrl)
            if (!innerTubeUrl.isNullOrBlank() && innerTubeUrl != excludeUrl) {
                Log.d(TAG, "Resolved audio stream via Direct InnerTube (IN) for $videoId (preferAac=$preferAac)")
                return@withContext innerTubeUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct InnerTube (IN) extraction failed for $videoId: ${e.message}")
        }

        // 2. Secondary: Direct InnerTube Android client (Fallback Region US)
        try {
            val innerTubeUrlUS = resolveDirectInnerTubeAudioUrl(videoId, gl = "US", preferAac = preferAac, excludeUrl = excludeUrl)
            if (!innerTubeUrlUS.isNullOrBlank() && innerTubeUrlUS != excludeUrl) {
                Log.d(TAG, "Resolved audio stream via Direct InnerTube (US) for $videoId")
                return@withContext innerTubeUrlUS
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct InnerTube (US) extraction failed for $videoId: ${e.message}")
        }

        // 3. Alternate format fallback: Invert AAC <-> Opus preference to bypass potential container/codec stall
        if (excludeUrl != null) {
            try {
                val alternateUrl = resolveDirectInnerTubeAudioUrl(videoId, gl = "IN", preferAac = !preferAac, excludeUrl = excludeUrl)
                if (!alternateUrl.isNullOrBlank() && alternateUrl != excludeUrl) {
                    Log.d(TAG, "Resolved audio stream via alternate format for $videoId (preferAac=${!preferAac})")
                    return@withContext alternateUrl
                }
            } catch (e: Exception) {
                Log.w(TAG, "Direct InnerTube alternate format extraction failed for $videoId: ${e.message}")
            }
        }

        // 4. Tertiary: Verified Invidious instance resolution with ?local=true
        try {
            val invidiousUrl = resolveViaInvidious(videoId)
            if (!invidiousUrl.isNullOrBlank() && invidiousUrl != excludeUrl) {
                Log.d(TAG, "Resolved audio stream via Invidious (?local=true) for $videoId")
                return@withContext invidiousUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Invidious resolution failed for $videoId: ${e.message}")
        }

        // 5. Quaternary: Public Piped instances failover
        try {
            val pipedUrl = resolveViaPiped(videoId)
            if (!pipedUrl.isNullOrBlank() && pipedUrl != excludeUrl) {
                Log.d(TAG, "Resolved audio stream via Piped for $videoId")
                return@withContext pipedUrl
            }
        } catch (e: Exception) {
            Log.w(TAG, "Piped resolution failed for $videoId: ${e.message}")
        }

        Log.e(TAG, "All audio stream resolution tiers exhausted for videoId: $videoId")
        null
    }

    /**
     * Extracts direct, unthrottled audio streams using YouTube's Android mobile client endpoint.
     * Bypasses botguard challenges and yields direct googlevideo.com URLs with status 206 partial content support.
     */
    private fun resolveDirectInnerTubeAudioUrl(
        videoId: String,
        gl: String = "IN",
        preferAac: Boolean = true,
        excludeUrl: String? = null
    ): String? {
        val clientVersion = "20.10.38"
        val payload = """
            {
                "context": {
                    "client": {
                        "clientName": "ANDROID",
                        "clientVersion": "$clientVersion",
                        "androidSdkVersion": 34,
                        "hl": "en",
                        "gl": "$gl"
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
            .header("User-Agent", "com.google.android.youtube/$clientVersion (Linux; U; Android 14; Pixel 8) gzip")
            .header("Content-Type", "application/json")
            .build()

        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                Log.w(TAG, "InnerTube HTTP error: ${response.code} for $videoId")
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
                Log.w(TAG, "InnerTube playability status '$status' for $videoId: $reason")
                return null
            }

            val streamingData = root.getAsJsonObject("streamingData") ?: return null
            val adaptiveFormats = streamingData.getAsJsonArray("adaptiveFormats")
            val muxedFormats = streamingData.getAsJsonArray("formats")

            val formatsToInspect = mutableListOf<com.google.gson.JsonObject>()
            adaptiveFormats?.forEach { if (it.isJsonObject) formatsToInspect.add(it.asJsonObject) }
            muxedFormats?.forEach { if (it.isJsonObject) formatsToInspect.add(it.asJsonObject) }

            if (formatsToInspect.isEmpty()) return null

            var itag18Url: String? = null
            var itag22Url: String? = null
            var bestUrl: String? = null
            var bestScore = 0

            for (formatObj in formatsToInspect) {
                val mimeType = formatObj.get("mimeType")?.asString ?: ""
                val streamUrl = formatObj.get("url")?.asString ?: ""
                if (streamUrl.isBlank() || streamUrl == excludeUrl) continue

                val itag = formatObj.get("itag")?.asInt ?: 0
                val bitrate = formatObj.get("bitrate")?.asInt ?: 0
                val isItag18 = (itag == 18)
                val isItag22 = (itag == 22)
                val isOpus251 = (itag == 251)
                val isAac140 = (itag == 140)
                val isAudioOnly = mimeType.contains("audio", ignoreCase = true) && !mimeType.contains("video", ignoreCase = true)
                val isMuxed = mimeType.contains("video", ignoreCase = true) && mimeType.contains("audio", ignoreCase = true)

                // Must contain audio track
                if (!isAudioOnly && !isMuxed && !mimeType.contains("audio", ignoreCase = true)) continue

                if (isItag18 && itag18Url == null) itag18Url = streamUrl
                if (isItag22 && itag22Url == null) itag22Url = streamUrl

                val baseScore = when {
                    isItag18 -> 10_000_000
                    isItag22 -> 9_000_000
                    isAac140 -> if (preferAac) 8_000_000 else 7_000_000
                    isOpus251 -> if (preferAac) 7_000_000 else 8_000_000
                    isAudioOnly -> 6_000_000
                    else -> 5_000_000
                }
                val score = baseScore + bitrate
                if (score > bestScore) {
                    bestScore = score
                    bestUrl = streamUrl
                }
            }

            // PRIORITY ORDER:
            // 1. itag 18 (unthrottled progressive MP4) - works for all song lengths up to ~8min
            // 2. itag 22 (unthrottled progressive MP4 720p) - works up to ~10min
            // 3. HLS manifest (properly segmented, no throttling) - best for long songs
            // 4. itag 140/251 as last resort (throttled, may stall)

            val itag18ResolvedUrl = itag18Url?.let { com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(it) }
            val itag22ResolvedUrl = itag22Url?.let { com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(it) }

            if (!itag18ResolvedUrl.isNullOrBlank() && itag18ResolvedUrl != excludeUrl) {
                return itag18ResolvedUrl
            }
            if (!itag22ResolvedUrl.isNullOrBlank() && itag22ResolvedUrl != excludeUrl) {
                return itag22ResolvedUrl
            }

            // For long songs without itag 18/22 - prefer HLS manifest over throttled adaptive formats
            val hlsManifest = streamingData.get("hlsManifestUrl")?.asString ?: ""
            if (hlsManifest.isNotBlank()) {
                return hlsManifest
            }

            if (!bestUrl.isNullOrBlank()) {
                return com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(bestUrl)
            }
        }
        return null
    }

    /**
     * Queries Invidious /api/v1/videos/{videoId}?local=true.
     * "?local=true" ensures media streams are proxied through the Invidious server,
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
                    val root = try {
                        JsonParser.parseString(body).asJsonObject
                    } catch (e: Exception) {
                        return@use
                    }
                    val adaptiveFormats = root.getAsJsonArray("adaptiveFormats")
                    val formatStreams = root.getAsJsonArray("formatStreams")
                    val allFormats = mutableListOf<com.google.gson.JsonObject>()
                    adaptiveFormats?.forEach { if (it.isJsonObject) allFormats.add(it.asJsonObject) }
                    formatStreams?.forEach { if (it.isJsonObject) allFormats.add(it.asJsonObject) }

                    if (allFormats.isEmpty()) return@use

                    var bestUrl: String? = null
                    var bestScore = 0

                    for (formatObj in allFormats) {
                        val mimeType = (formatObj.get("type") ?: formatObj.get("mimeType"))?.asString ?: ""
                        var streamUrl = formatObj.get("url")?.asString ?: ""
                        if (streamUrl.isBlank()) continue

                        // Convert relative proxy URLs to absolute
                        if (streamUrl.startsWith("/")) {
                            streamUrl = base + streamUrl
                        }

                        val itag = formatObj.get("itag")?.asInt ?: 0
                        val bitrate = formatObj.get("bitrate")?.asInt ?: 0
                        val isItag18 = (itag == 18)
                        val isItag22 = (itag == 22)
                        val isOpus251 = (itag == 251)
                        val isAac140 = (itag == 140)
                        val isAudioOnly = mimeType.contains("audio", ignoreCase = true) && !mimeType.contains("video", ignoreCase = true)
                        val isMuxed = mimeType.contains("video", ignoreCase = true) && mimeType.contains("audio", ignoreCase = true)

                        if (!isAudioOnly && !isMuxed && !mimeType.contains("audio", ignoreCase = true)) continue

                        val baseScore = when {
                            isItag18 -> 10_000_000
                            isItag22 -> 9_000_000
                            isAac140 -> 8_000_000
                            isOpus251 -> 7_000_000
                            isAudioOnly -> 6_000_000
                            else -> 5_000_000
                        }
                        val score = baseScore + bitrate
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
                        return if (bestUrl.contains("googlevideo.com")) {
                            com.hikemusic.app.util.YouTubeCipherDeobfuscator.resolveNParameter(bestUrl)
                        } else {
                            bestUrl
                        }
                    }

                    // Fallback to HLS manifest if present
                    val hlsUrl = root.get("hlsUrl")?.asString ?: ""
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
                    val json = try {
                        JsonParser.parseString(bodyString).asJsonObject
                    } catch (e: Exception) {
                        return@use
                    }

                    val audioStreams = json.getAsJsonArray("audioStreams")
                    if (audioStreams != null && audioStreams.size() > 0) {
                        var selectedUrl: String? = null
                        for (i in 0 until audioStreams.size()) {
                            val streamObj = audioStreams.get(i).asJsonObject
                            val format = streamObj.get("format")?.asString ?: ""
                            val url = streamObj.get("url")?.asString ?: ""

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

                    val hlsUrl = json.get("hls")?.asString ?: ""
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
