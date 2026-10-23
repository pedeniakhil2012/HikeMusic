package com.hikemusic.app.data.api

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class AudioStreamResult(
    val url: String,
    val format: String,
    val bitrate: Int,
    val mimeType: String
)

class PipedApiClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
    private val gson: Gson = Gson()
) {

    companion object {
        private const val TAG = "PipedApiClient"

        private val PIPED_INSTANCES = listOf(
            "https://pipedapi.kavin.rocks",
            "https://api.piped.privacydev.net",
            "https://pipedapi.leptons.xyz",
            "https://piped-api.lunar.icu",
            "https://api.piped.projectsegfau.lt"
        )
    }

    private var activeInstanceIndex = 0

    private val currentBaseUrl: String
        get() = PIPED_INSTANCES[activeInstanceIndex % PIPED_INSTANCES.size]

    private fun rotateInstance() {
        activeInstanceIndex = (activeInstanceIndex + 1) % PIPED_INSTANCES.size
        Log.i(TAG, "Rotated Piped API to: $currentBaseUrl")
    }

    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")

        for (attempt in PIPED_INSTANCES.indices) {
            val url = "$currentBaseUrl/suggestions?query=$encoded"
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HikeMusic/1.0 (Android)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: return@withContext emptyList()
                        val jsonArray = gson.fromJson(body, JsonArray::class.java)
                        val results = mutableListOf<String>()
                        for (i in 0 until jsonArray.size()) {
                            results.add(jsonArray.get(i).asString)
                        }
                        return@withContext results
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Suggestion query failed on $currentBaseUrl: ${e.message}")
                rotateInstance()
            }
        }
        emptyList()
    }

    suspend fun search(query: String): List<Track> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")

        for (attempt in PIPED_INSTANCES.indices) {
            val url = "$currentBaseUrl/search?q=$encoded&filter=music_songs"
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HikeMusic/1.0 (Android)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: return@withContext emptyList()
                        val root = gson.fromJson(body, JsonObject::class.java)
                        val items = root.getAsJsonArray("items") ?: return@withContext emptyList()
                        val tracks = mutableListOf<Track>()

                        for (i in 0 until items.size()) {
                            val item = items.get(i).asJsonObject
                            val type = item.get("type")?.asString ?: "stream"
                            if (type != "stream") continue

                            val rawUrl = item.get("url")?.asString ?: ""
                            val videoId = rawUrl.substringAfter("watch?v=", "").takeIf { it.isNotBlank() } ?: continue
                            val title = item.get("title")?.asString ?: "Unknown Track"
                            val uploader = item.get("uploaderName")?.asString ?: "Unknown Artist"
                            val thumbnail = item.get("thumbnail")?.asString ?: ""
                            val durationSec = item.get("duration")?.asLong ?: 0L

                            tracks.add(
                                Track(
                                    id = videoId,
                                    title = title,
                                    artist = uploader,
                                    durationMs = durationSec * 1000L,
                                    artworkUrl = thumbnail,
                                    audioFormat = "OPUS 160k",
                                    bitRate = 160000
                                )
                            )
                        }
                        if (tracks.isNotEmpty()) return@withContext tracks
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Search failed on $currentBaseUrl: ${e.message}")
                rotateInstance()
            }
        }
        emptyList()
    }

    suspend fun getPlaylist(playlistId: String): com.hikemusic.app.model.Playlist? = withContext(Dispatchers.IO) {
        val cleanId = playlistId.substringAfter("list=").substringBefore("&").trim()
        if (cleanId.isBlank()) return@withContext null

        for (attempt in PIPED_INSTANCES.indices) {
            val url = "$currentBaseUrl/playlists/$cleanId"
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HikeMusic/1.0 (Android)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: return@withContext null
                        val root = gson.fromJson(body, JsonObject::class.java)
                        val name = root.get("name")?.asString ?: "YouTube Playlist"
                        val thumbnail = root.get("thumbnailUrl")?.asString ?: ""
                        val items = root.getAsJsonArray("relatedStreams") ?: JsonArray()

                        val tracks = mutableListOf<Track>()
                        for (i in 0 until items.size()) {
                            val item = items.get(i).asJsonObject
                            val rawUrl = item.get("url")?.asString ?: ""
                            val videoId = rawUrl.substringAfter("watch?v=", "").takeIf { it.isNotBlank() } ?: continue
                            val title = item.get("title")?.asString ?: "Unknown Track"
                            val uploader = item.get("uploaderName")?.asString ?: "Unknown Artist"
                            val thumb = item.get("thumbnail")?.asString ?: thumbnail
                            val durationSec = item.get("duration")?.asLong ?: 0L

                            tracks.add(
                                Track(
                                    id = videoId,
                                    title = title,
                                    artist = uploader,
                                    durationMs = durationSec * 1000L,
                                    artworkUrl = thumb,
                                    audioFormat = "OPUS 160k",
                                    bitRate = 160000
                                )
                            )
                        }

                        return@withContext com.hikemusic.app.model.Playlist(
                            id = cleanId,
                            title = name,
                            description = "Imported from YouTube Music",
                            coverUrl = thumbnail,
                            trackCount = tracks.size,
                            tracks = tracks
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Playlist fetch failed on $currentBaseUrl: ${e.message}")
                rotateInstance()
            }
        }
        null
    }

    suspend fun getTrending(): List<Track> = withContext(Dispatchers.IO) {
        for (attempt in PIPED_INSTANCES.indices) {
            val url = "$currentBaseUrl/trending?region=US"
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HikeMusic/1.0 (Android)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: return@withContext emptyList()
                        val array = gson.fromJson(body, JsonArray::class.java) ?: return@withContext emptyList()
                        val tracks = mutableListOf<Track>()

                        for (i in 0 until array.size()) {
                            val item = array.get(i).asJsonObject
                            val rawUrl = item.get("url")?.asString ?: ""
                            val videoId = rawUrl.substringAfter("watch?v=", "").takeIf { it.isNotBlank() } ?: continue
                            val title = item.get("title")?.asString ?: "Unknown Track"
                            val uploader = item.get("uploaderName")?.asString ?: "Unknown Artist"
                            val thumbnail = item.get("thumbnail")?.asString ?: ""
                            val durationSec = item.get("duration")?.asLong ?: 0L

                            tracks.add(
                                Track(
                                    id = videoId,
                                    title = title,
                                    artist = uploader,
                                    durationMs = durationSec * 1000L,
                                    artworkUrl = thumbnail,
                                    audioFormat = "OPUS 160k",
                                    bitRate = 160000
                                )
                            )
                        }
                        if (tracks.isNotEmpty()) return@withContext tracks
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Trending fetch failed on $currentBaseUrl: ${e.message}")
                rotateInstance()
            }
        }
        emptyList()
    }

    suspend fun extractAudioStream(videoId: String): AudioStreamResult? = withContext(Dispatchers.IO) {
        for (attempt in PIPED_INSTANCES.indices) {
            val url = "$currentBaseUrl/streams/$videoId"
            try {
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "HikeMusic/1.0 (Android)")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string() ?: return@withContext null
                        val root = gson.fromJson(body, JsonObject::class.java)
                        val audioStreams = root.getAsJsonArray("audioStreams") ?: return@withContext null

                        var bestStream: AudioStreamResult? = null
                        var highestBitrate = 0

                        for (i in 0 until audioStreams.size()) {
                            val stream = audioStreams.get(i).asJsonObject
                            val streamUrl = stream.get("url")?.asString ?: continue
                            val bitrate = stream.get("bitrate")?.asInt ?: 0
                            val mimeType = stream.get("mimeType")?.asString ?: ""
                            val format = stream.get("format")?.asString ?: ""

                            val isOpus = mimeType.contains("opus", ignoreCase = true) || format.contains("opus", ignoreCase = true)

                            // Prefer OPUS or highest bitrate
                            val score = bitrate + if (isOpus) 20000 else 0
                            if (score > highestBitrate) {
                                highestBitrate = score
                                val badge = if (isOpus) "OPUS ${bitrate / 1000}k" else "AAC ${bitrate / 1000}k"
                                bestStream = AudioStreamResult(
                                    url = streamUrl,
                                    format = badge,
                                    bitrate = bitrate,
                                    mimeType = mimeType
                                )
                            }
                        }

                        if (bestStream != null) {
                            return@withContext bestStream
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Stream extraction failed on $currentBaseUrl: ${e.message}")
                rotateInstance()
            }
        }
        null
    }
}
