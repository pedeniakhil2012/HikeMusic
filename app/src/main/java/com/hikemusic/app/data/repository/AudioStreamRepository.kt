package com.hikemusic.app.data.repository

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.hikemusic.app.data.potoken.BotGuardTokenGenerator
import com.hikemusic.app.model.AudioQualityTier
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
 * via official YouTube InnerTube mobile client endpoints (IOS, ANDROID_VR, ANDROID).
 * Completely eliminates slow, fragile third-party proxy scraping.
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
    @Volatile private var cachedVisitorData: String? = null
    @Volatile private var lastVisitorFetchMs: Long = 0L

    private data class InnerTubeClient(
        val name: String,
        val version: String,
        val apiKey: String,
        val userAgent: String,
        val clientId: String? = null,
        val clientScreen: String? = null,
        val osName: String? = null,
        val osVersion: String? = null,
        val deviceMake: String? = null,
        val deviceModel: String? = null,
        val androidSdkVersion: Int? = null,
        val formatVersion: String = "1",
        val gl: String = "US"
    )

    private val CLIENTS = listOf(
        // 1. Apple VisionOS Client: Pristine unthrottled direct audio streams (AAC itag 140 & Opus itag 251)
        // without 1MB cut-off or bot challenge. Supports full scrubbing, seeking, and downloads.
        InnerTubeClient(
            name = "VISIONOS",
            version = "0.1",
            apiKey = "AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
            osName = "visionOS",
            osVersion = "1.3.21O771",
            deviceMake = "Apple",
            deviceModel = "RealityDevice14,1",
            formatVersion = "1",
            gl = "US"
        ),
        InnerTubeClient(
            name = "VISIONOS",
            version = "0.1",
            apiKey = "AIzaSyB-63vPrdThhKuerbB2N_l7Kwwcxj6yUAc",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15",
            osName = "visionOS",
            osVersion = "1.3.21O771",
            deviceMake = "Apple",
            deviceModel = "RealityDevice14,1",
            formatVersion = "1",
            gl = "IN"
        ),
        // 2. Android VR Client (Oculus Quest 3): Token-free mobile streaming client
        InnerTubeClient(
            name = "ANDROID_VR",
            version = "1.60.19",
            apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12; en_US; Quest 3; Build/SQ3A.220605.009.A1) gzip",
            clientId = "28",
            osName = "Android",
            osVersion = "12",
            deviceMake = "Oculus",
            deviceModel = "Quest 3",
            androidSdkVersion = 32,
            formatVersion = "1",
            gl = "US"
        ),
        // 3. Android Mobile Client (Pixel 8)
        InnerTubeClient(
            name = "ANDROID",
            version = "20.10.38",
            apiKey = "AIzaSyD-p045F_WzU-vA_YgX20SCx4KAo",
            userAgent = "com.google.android.youtube/20.10.38 (Linux; U; Android 14; Pixel 8) gzip",
            clientId = "3",
            osName = "Android",
            osVersion = "14",
            deviceMake = "Google",
            deviceModel = "Pixel 8",
            androidSdkVersion = 34,
            formatVersion = "1",
            gl = "US"
        )
    )

    private fun cacheKey(videoId: String, qualityTier: AudioQualityTier): String = "$videoId:${qualityTier.name}"

    /**
     * Resolves a direct, playable audio stream URL by videoId and quality tier.
     * Checks in-memory cache first, then queries direct InnerTube clients in failover order.
     */
    suspend fun getPlayableAudioUrl(
        videoId: String,
        qualityTier: AudioQualityTier = AudioQualityTier.MAX_QUALITY,
        preferAac: Boolean = (qualityTier == AudioQualityTier.HIGH_QUALITY),
        excludeUrl: String? = null
    ): String? = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext null

        val now = System.currentTimeMillis()
        val cKey = cacheKey(videoId, qualityTier)

        // 1. Check in-memory cache
        val cached = streamCache[cKey]
        if (cached != null) {
            val remainingMs = cached.expiresAtMs - now
            if (remainingMs > 60_000L && cached.url != excludeUrl) {
                Log.d(TAG, "Serving audio stream from cache for $videoId [${qualityTier.name}] (expires in ${remainingMs / 1000}s)")
                return@withContext cached.url
            } else {
                streamCache.remove(cKey)
            }
        }

        // 2. Fetch / ensure visitorData and mint PoToken
        val visitorData = getOrFetchVisitorData()
        val poTokenResult = runCatching {
            BotGuardTokenGenerator.mintToken(videoId, visitorData ?: "lastwave_session")
        }.getOrNull()
        val poToken = poTokenResult?.playerToken

        // 3. Query direct YouTube InnerTube clients in failover order
        for (client in CLIENTS) {
            try {
                val resolved = resolveFromClient(
                    videoId = videoId,
                    client = client,
                    visitorData = visitorData,
                    poToken = poToken,
                    qualityTier = qualityTier,
                    preferAac = preferAac,
                    excludeUrl = excludeUrl
                )
                if (!resolved.isNullOrBlank() && resolved != excludeUrl) {
                    Log.i(TAG, "Direct InnerTube stream resolved via ${client.name} (gl=${client.gl}, tier=${qualityTier.name}) for $videoId")
                    // Google Video links expire after ~6 hours; cache for 5.5 hours
                    val expiresAt = now + (5.5 * 3600 * 1000).toLong()
                    streamCache[cKey] = CachedStream(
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

        // 4. Fallback: try alternate format (Opus <-> AAC inversion) across clients
        if (excludeUrl != null) {
            for (client in CLIENTS) {
                try {
                    val alternate = resolveFromClient(
                        videoId = videoId,
                        client = client,
                        visitorData = visitorData,
                        poToken = poToken,
                        qualityTier = qualityTier,
                        preferAac = !preferAac,
                        excludeUrl = excludeUrl
                    )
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

    private fun getOrFetchVisitorData(): String? {
        val now = System.currentTimeMillis()
        if (!cachedVisitorData.isNullOrBlank() && now - lastVisitorFetchMs < 4 * 3600 * 1000L) {
            return cachedVisitorData
        }
        try {
            val body = JsonObject().apply {
                val ctx = JsonObject().apply {
                    val cl = JsonObject().apply {
                        addProperty("clientName", "WEB_REMIX")
                        addProperty("clientVersion", "1.20260707.12.00")
                        addProperty("hl", "en")
                        addProperty("gl", "US")
                    }
                    add("client", cl)
                }
                add("context", ctx)
            }
            val req = Request.Builder()
                .url("https://music.youtube.com/youtubei/v1/visitor_id")
                .header("Content-Type", "application/json")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0")
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("Cookie", "CONSENT=YES+cb.20210328-17-p0.en+FX+100; SOCS=CAISEwgDEgk0ODE3Nzk3MjQaAmVuIAEaBgiA_LyaBg")
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val jsonStr = resp.body?.string().orEmpty()
                    val root = JsonParser.parseString(jsonStr).asJsonObject
                    val token = root.getAsJsonObject("responseContext")?.get("visitorData")?.asString
                    if (!token.isNullOrBlank()) {
                        cachedVisitorData = token
                        lastVisitorFetchMs = now
                        return token
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch visitorData: ${e.message}")
        }
        return cachedVisitorData
    }

    private fun resolveFromClient(
        videoId: String,
        client: InnerTubeClient,
        visitorData: String?,
        poToken: String?,
        qualityTier: AudioQualityTier,
        preferAac: Boolean,
        excludeUrl: String?
    ): String? {
        val clientJson = JsonObject().apply {
            addProperty("clientName", client.name)
            addProperty("clientVersion", client.version)
            addProperty("hl", "en")
            addProperty("gl", client.gl)
            client.clientScreen?.let { addProperty("clientScreen", it) }
            client.osName?.let { addProperty("osName", it) }
            client.osVersion?.let { addProperty("osVersion", it) }
            client.deviceMake?.let { addProperty("deviceMake", it) }
            client.deviceModel?.let { addProperty("deviceModel", it) }
            client.androidSdkVersion?.let { addProperty("androidSdkVersion", it) }
            if (!visitorData.isNullOrBlank()) {
                addProperty("visitorData", visitorData)
            }
        }

        val contextJson = JsonObject().apply {
            add("client", clientJson)
        }

        val payload = JsonObject().apply {
            add("context", contextJson)
            addProperty("videoId", videoId)
            addProperty("contentCheckOk", true)
            addProperty("racyCheckOk", true)
            if (!poToken.isNullOrBlank()) {
                val integrity = JsonObject().apply {
                    addProperty("poToken", poToken)
                }
                add("serviceIntegrityDimensions", integrity)
            }
        }

        val requestUrl = "https://www.youtube.com/youtubei/v1/player?key=${client.apiKey}&prettyPrint=false"
        val reqBuilder = Request.Builder()
            .url(requestUrl)
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", client.userAgent)
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Format-Version", client.formatVersion)

        client.clientId?.let { reqBuilder.header("X-YouTube-Client-Name", it) }
        reqBuilder.header("X-YouTube-Client-Version", client.version)
        if (!visitorData.isNullOrBlank()) {
            reqBuilder.header("X-Goog-Visitor-Id", visitorData)
        }

        httpClient.newCall(reqBuilder.build()).execute().use { response ->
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
                val isAudioOnly = mimeType.contains("audio", ignoreCase = true) && !mimeType.contains("video", ignoreCase = true)
                val isMuxed = mimeType.contains("video", ignoreCase = true) && mimeType.contains("audio", ignoreCase = true)

                if (!isAudioOnly && !isMuxed && !mimeType.contains("audio", ignoreCase = true)) return@mapNotNull null

                // Precise scoring by user-selected AudioQualityTier to directly control streaming bitrate & data usage:
                val score: Long = when (qualityTier) {
                    AudioQualityTier.DATA_SAVER -> {
                        // Data Saver: Priority on low-bitrate streams (itag 249 ~50kbps OPUS, itag 139 ~48kbps AAC)
                        when {
                            itag == 249 -> 10_000_000L - bitrate
                            itag == 139 -> 9_500_000L - bitrate
                            itag == 250 -> 8_000_000L - bitrate
                            isAudioOnly -> 6_000_000L - bitrate
                            else -> 2_000_000L - bitrate
                        }
                    }
                    AudioQualityTier.STANDARD_QUALITY -> {
                        // Medium Quality: Priority on ~70kbps OPUS (itag 250) or low-data fallback
                        when {
                            itag == 250 -> 10_000_000L
                            itag == 249 -> 9_000_000L
                            itag == 139 -> 8_500_000L
                            itag == 140 -> 8_000_000L
                            isAudioOnly -> 6_000_000L - kotlin.math.abs(bitrate - 70_000)
                            else -> 2_000_000L
                        }
                    }
                    AudioQualityTier.HIGH_QUALITY -> {
                        // Balanced Audio: Priority on standard 128kbps AAC (itag 140)
                        when {
                            itag == 140 -> 10_000_000L
                            itag == 251 -> 9_000_000L
                            itag == 250 -> 8_000_000L
                            isAudioOnly -> 7_000_000L - kotlin.math.abs(bitrate - 128_000)
                            else -> 3_000_000L
                        }
                    }
                    AudioQualityTier.MAX_QUALITY -> {
                        // High Quality (HQ): Pristine 160kbps OPUS (itag 251) or highest available audio stream (itag 141)
                        when {
                            itag == 141 -> 12_000_000L + bitrate
                            itag == 251 -> 11_000_000L + bitrate
                            itag == 140 -> 9_000_000L + bitrate
                            isAudioOnly -> 8_000_000L + bitrate
                            else -> 3_000_000L + bitrate
                        }
                    }
                }
                score to streamUrl
            }.sortedByDescending { it.first }

            // Probe candidates to guarantee stream playability before returning
            for ((_, candidateUrl) in scoredCandidates) {
                if (probePlayable(candidateUrl, client.userAgent)) {
                    Log.i(TAG, "Stream probe validated (HTTP 206) for $videoId [${qualityTier.name}] via ${client.name}")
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

    fun evictCache(videoId: String) {
        val prefix = "$videoId:"
        val toRemove = streamCache.keys.filter { it == videoId || it.startsWith(prefix) }
        toRemove.forEach { streamCache.remove(it) }
    }

    private fun probePlayable(url: String, userAgent: String): Boolean {
        // Probe at 1 MiB boundary (1048576-1310719) if contentLength allows,
        // or 0-262143 for smaller files. This completely eliminates streams that cut off after 1MB!
        val clenMatch = Regex("[?&]clen=([0-9]+)").find(url)
        val clen = clenMatch?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val rangeHeader = if (clen > 1_500_000L) {
            "bytes=1048576-1310719"
        } else {
            "bytes=0-262143"
        }
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "audio/*,*/*;q=0.8")
            .header("Accept-Encoding", "identity")
            .header("Range", rangeHeader)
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
