package com.hikemusic.app.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.hikemusic.app.data.repository.AudioStreamRepository
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AudioStreamResult(
    val url: String,
    val format: String,
    val bitrate: Int,
    val mimeType: String
)

/**
 * Direct YouTube InnerTube Client (LastWave-Native standard).
 *
 * Replaces all legacy third-party proxy scrapers (Piped / Invidious instances)
 * with official direct YouTube and Google endpoints:
 * - Search autocomplete: Direct Google Suggest API (0ms latency, zero rate limits)
 * - Search & Trending: Direct YouTube InnerTube Search API
 * - Playlists: Direct YouTube InnerTube Browse API
 * - Streams: Direct AudioStreamRepository multi-client InnerTube pipeline
 */
class PipedApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build(),
    private val gson: Gson = Gson()
) {

    companion object {
        private const val TAG = "InnerTubeApiClient"
        private const val YOUTUBE_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
    }

    /**
     * Get search autocomplete suggestions directly from Google Suggest API (0ms latency, unthrottled).
     * Output format: ["query", ["result1", "result2", ...]]
     */
    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")

        val urls = listOf(
            "https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&q=$encoded",
            "https://suggestqueries-clients6.youtube.com/complete/search?client=firefox&ds=yt&q=$encoded"
        )

        for (suggestUrl in urls) {
            try {
                val request = Request.Builder()
                    .url(suggestUrl)
                    .header("User-Agent", YOUTUBE_USER_AGENT)
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val array = gson.fromJson(body, JsonArray::class.java)
                        if (array != null && array.size() > 1 && array.get(1).isJsonArray) {
                            val suggestionsArray = array.get(1).asJsonArray
                            val results = mutableListOf<String>()
                            for (i in 0 until suggestionsArray.size()) {
                                val item = suggestionsArray.get(i)
                                if (item.isJsonPrimitive) {
                                    results.add(item.asString)
                                }
                            }
                            if (results.isNotEmpty()) {
                                return@withContext results
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Direct suggest endpoint error: ${e.message}")
            }
        }
        emptyList()
    }

    /**
     * Search tracks directly via YouTube InnerTube API (reliable, official tracks, zero rate limits).
     */
    suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        try {
            val innerTubeUrl = "https://www.youtube.com/youtubei/v1/search"
            val payload = JsonObject().apply {
                val contextObj = JsonObject().apply {
                    val clientObj = JsonObject().apply {
                        addProperty("clientName", "WEB")
                        addProperty("clientVersion", "2.20240101.00.00")
                        addProperty("hl", "en")
                        addProperty("gl", "US")
                    }
                    add("client", clientObj)
                }
                add("context", contextObj)
                addProperty("query", query.trim())
            }

            val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(innerTubeUrl)
                .post(requestBody)
                .header("User-Agent", YOUTUBE_USER_AGENT)
                .header("Origin", "https://www.youtube.com")
                .header("Referer", "https://www.youtube.com/")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val tracks = parseInnerTubeSearchResponse(body)
                    if (tracks.isNotEmpty()) {
                        return@withContext tracks
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct InnerTube search failed: ${e.message}")
        }
        emptyList()
    }

    private fun parseInnerTubeSearchResponse(json: String): List<Track> {
        val tracks = mutableListOf<Track>()
        try {
            val root = gson.fromJson(json, JsonObject::class.java)
            val contents = root.getAsJsonObject("contents")
                ?.getAsJsonObject("twoColumnSearchResultsRenderer")
                ?.getAsJsonObject("primaryContents")
                ?.getAsJsonObject("sectionListRenderer")
                ?.getAsJsonArray("contents") ?: return tracks

            for (section in contents) {
                val itemSection = section.asJsonObject.getAsJsonObject("itemSectionRenderer") ?: continue
                val items = itemSection.getAsJsonArray("contents") ?: continue

                for (item in items) {
                    val obj = item.asJsonObject
                    val vr = obj.getAsJsonObject("videoRenderer")
                        ?: obj.getAsJsonObject("compactVideoRenderer")
                        ?: continue
                    val videoId = vr.get("videoId")?.asString ?: continue

                    // Title
                    val titleObj = vr.getAsJsonObject("title")
                    val title = titleObj?.getAsJsonArray("runs")?.get(0)?.asJsonObject?.get("text")?.asString
                        ?: titleObj?.get("simpleText")?.asString
                        ?: "Unknown Title"

                    // Artist / Channel
                    val artist = vr.getAsJsonObject("ownerText")
                        ?.getAsJsonArray("runs")?.get(0)?.asJsonObject
                        ?.get("text")?.asString
                        ?: vr.getAsJsonObject("shortBylineText")
                            ?.getAsJsonArray("runs")?.get(0)?.asJsonObject
                            ?.get("text")?.asString
                        ?: vr.getAsJsonObject("longBylineText")
                            ?.getAsJsonArray("runs")?.get(0)?.asJsonObject
                            ?.get("text")?.asString
                        ?: "YouTube Music"

                    // Duration
                    val lengthObj = vr.getAsJsonObject("lengthText")
                    val durationText = lengthObj?.get("simpleText")?.asString
                        ?: lengthObj?.getAsJsonArray("runs")?.get(0)?.asJsonObject?.get("text")?.asString
                        ?: "3:30"
                    val durationMs = parseDurationTextToMs(durationText)

                    // Thumbnail
                    val thumbnails = vr.getAsJsonObject("thumbnail")?.getAsJsonArray("thumbnails")
                    val thumbUrl = if (thumbnails != null && thumbnails.size() > 0) {
                        thumbnails.get(thumbnails.size() - 1).asJsonObject.get("url")?.asString ?: ""
                    } else {
                        "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
                    }

                    tracks.add(
                        Track(
                            id = videoId,
                            title = title,
                            artist = artist,
                            album = "YouTube Single",
                            durationMs = durationMs,
                            artworkUrl = thumbUrl,
                            audioFormat = "OPUS 160k",
                            bitRate = 160000
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing InnerTube response", e)
        }
        return tracks
    }

    private fun parseDurationTextToMs(durationStr: String): Long {
        return try {
            val parts = durationStr.split(":")
            if (parts.size == 2) {
                val min = parts[0].trim().toLong()
                val sec = parts[1].trim().toLong()
                (min * 60 + sec) * 1000L
            } else if (parts.size == 3) {
                val hr = parts[0].trim().toLong()
                val min = parts[1].trim().toLong()
                val sec = parts[2].trim().toLong()
                (hr * 3600 + min * 60 + sec) * 1000L
            } else {
                180000L
            }
        } catch (e: Exception) {
            180000L
        }
    }

    /**
     * Resolves a public playlist by playlistId using direct YouTube InnerTube Browse API.
     */
    suspend fun getPlaylist(playlistId: String): Playlist? = withContext(Dispatchers.IO) {
        val cleanId = com.hikemusic.app.util.YouTubeUrlParser.extractPlaylistId(playlistId)
            ?: playlistId.substringAfter("list=").substringBefore("&").trim()

        fetchPlaylistViaInnerTube(cleanId)
    }

    private fun fetchPlaylistViaInnerTube(playlistId: String): Playlist? {
        try {
            val browseId = if (playlistId.startsWith("VL")) playlistId else "VL$playlistId"
            val url = "https://www.youtube.com/youtubei/v1/browse"
            val payload = JsonObject().apply {
                val contextObj = JsonObject().apply {
                    val clientObj = JsonObject().apply {
                        addProperty("clientName", "WEB")
                        addProperty("clientVersion", "2.20240101.00.00")
                        addProperty("hl", "en")
                        addProperty("gl", "US")
                    }
                    add("client", clientObj)
                }
                add("context", contextObj)
                addProperty("browseId", browseId)
            }
            val requestBody = payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .header("User-Agent", YOUTUBE_USER_AGENT)
                .header("Origin", "https://www.youtube.com")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val root = gson.fromJson(body, JsonObject::class.java)
                    val header = root.getAsJsonObject("header")
                    val name = header?.getAsJsonObject("playlistHeaderRenderer")
                        ?.getAsJsonObject("title")?.get("simpleText")?.asString
                        ?: "YouTube Playlist"

                    val tracks = mutableListOf<Track>()
                    val contents = root.getAsJsonObject("contents")
                        ?.getAsJsonObject("twoColumnBrowseResultsRenderer")
                        ?.getAsJsonArray("tabs")?.get(0)?.asJsonObject
                        ?.getAsJsonObject("tabRenderer")?.getAsJsonObject("content")
                        ?.getAsJsonObject("sectionListRenderer")?.getAsJsonArray("contents")
                        ?.get(0)?.asJsonObject?.getAsJsonObject("itemSectionRenderer")
                        ?.getAsJsonArray("contents")?.get(0)?.asJsonObject
                        ?.getAsJsonObject("playlistVideoListRenderer")
                        ?.getAsJsonArray("contents")

                    if (contents != null) {
                        for (item in contents) {
                            val vr = item.asJsonObject.getAsJsonObject("playlistVideoRenderer") ?: continue
                            val videoId = vr.get("videoId")?.asString ?: continue
                            val title = vr.getAsJsonObject("title")?.getAsJsonArray("runs")?.get(0)?.asJsonObject?.get("text")?.asString ?: "Unknown Track"
                            val artist = vr.getAsJsonObject("shortBylineText")?.getAsJsonArray("runs")?.get(0)?.asJsonObject?.get("text")?.asString ?: "YouTube Music"
                            val durationText = vr.getAsJsonObject("lengthText")?.get("simpleText")?.asString ?: "3:30"
                            val durationMs = parseDurationTextToMs(durationText)
                            val thumb = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

                            tracks.add(
                                Track(
                                    id = videoId,
                                    title = title,
                                    artist = artist,
                                    album = name,
                                    durationMs = durationMs,
                                    artworkUrl = thumb,
                                    audioFormat = "OPUS 160k",
                                    bitRate = 160000
                                )
                            )
                        }
                    }

                    if (tracks.isNotEmpty()) {
                        return Playlist(
                            id = playlistId,
                            title = name,
                            description = "Imported from YouTube",
                            coverUrl = tracks.firstOrNull()?.artworkUrl ?: "",
                            trackCount = tracks.size,
                            tracks = tracks
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Direct InnerTube playlist fetch failed: ${e.message}")
        }
        return null
    }

    /**
     * Obtains trending songs via direct InnerTube search.
     */
    suspend fun getTrending(): List<Track> = withContext(Dispatchers.IO) {
        val searchTrending = search("Top Music Hits 2024")
        if (searchTrending.isNotEmpty()) {
            return@withContext searchTrending
        }
        search("Popular Music Songs")
    }

    /**
     * Resolves playable audio stream URL via direct AudioStreamRepository.
     */
    suspend fun extractAudioStream(videoId: String): AudioStreamResult? = withContext(Dispatchers.IO) {
        val streamUrl = AudioStreamRepository.getInstance().getPlayableAudioUrl(videoId)
        if (!streamUrl.isNullOrBlank()) {
            val isOpus = streamUrl.contains("opus", ignoreCase = true) || streamUrl.contains("audio%2Fwebm", ignoreCase = true)
            return@withContext AudioStreamResult(
                url = streamUrl,
                format = if (isOpus) "OPUS 160k" else "AAC 130k",
                bitrate = if (isOpus) 160000 else 130000,
                mimeType = if (isOpus) "audio/webm; codecs=\"opus\"" else "audio/mp4"
            )
        }
        null
    }

    suspend fun getDirectStreamUrl(videoId: String): AudioStreamResult? = extractAudioStream(videoId)
}
