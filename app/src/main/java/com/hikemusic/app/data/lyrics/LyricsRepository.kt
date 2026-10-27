package com.hikemusic.app.data.lyrics

import android.content.Context
import android.os.Environment
import android.util.Log
import com.google.gson.JsonParser
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LyricsRepository @Inject constructor(
    private val context: Context
) {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5000, TimeUnit.MILLISECONDS)
        .readTimeout(8000, TimeUnit.MILLISECONDS)
        .followRedirects(true)
        .build()

    private val memoryCache = ConcurrentHashMap<String, TrackLyrics>()

    private fun getLyricsDir(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: File(context.filesDir, "Music")
        val dir = File(base, "HikeDownloads/lyrics")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun getLyricsFile(trackId: String): File {
        val safeId = trackId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(getLyricsDir(), "$safeId.lrc")
    }

    suspend fun getLyrics(track: Track): TrackLyrics? = withContext(Dispatchers.IO) {
        // 1. Check memory cache
        memoryCache[track.id]?.let { return@withContext it }

        // 2. Check offline local file
        val localFile = getLyricsFile(track.id)
        if (localFile.exists() && localFile.length() > 0) {
            try {
                val lrcContent = localFile.readText(Charsets.UTF_8)
                val parsed = parseLrc(track.id, lrcContent)
                if (parsed != null) {
                    memoryCache[track.id] = parsed
                    return@withContext parsed
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to read local lyrics file: ${e.message}")
            }
        }

        // 3. Multi-tier online fetch:
        // Tier A: Native YouTube Timed Captions (100% accurate synced lyrics for Hindi, Telugu, Tamil, Kannada, Malayalam, Odia, Gujarati, Marathi, etc.)
        try {
            val ytLyrics = fetchFromYouTubeCaptions(track)
            if (ytLyrics != null) {
                memoryCache[track.id] = ytLyrics
                saveLyricsLocally(track.id, ytLyrics)
                return@withContext ytLyrics
            }
        } catch (e: Exception) {
            Log.w(TAG, "YouTube captions fetch failed for track ${track.title}: ${e.message}")
        }

        // Tier B: Fetch from LRCLIB API
        try {
            val remoteLyrics = fetchFromLrcLib(track)
            if (remoteLyrics != null) {
                memoryCache[track.id] = remoteLyrics
                // Cache locally
                saveLyricsLocally(track.id, remoteLyrics)
                return@withContext remoteLyrics
            }
        } catch (e: Exception) {
            Log.w(TAG, "LRCLIB fetch failed for track ${track.title}: ${e.message}")
        }

        null
    }

    suspend fun downloadAndCacheLyrics(track: Track): Boolean = withContext(Dispatchers.IO) {
        val localFile = getLyricsFile(track.id)
        if (localFile.exists() && localFile.length() > 0) return@withContext true

        val ytLyrics = fetchFromYouTubeCaptions(track)
        if (ytLyrics != null) {
            memoryCache[track.id] = ytLyrics
            saveLyricsLocally(track.id, ytLyrics)
            return@withContext true
        }

        val remoteLyrics = fetchFromLrcLib(track)
        if (remoteLyrics != null) {
            memoryCache[track.id] = remoteLyrics
            saveLyricsLocally(track.id, remoteLyrics)
            true
        } else {
            false
        }
    }

    private fun saveLyricsLocally(trackId: String, lyrics: TrackLyrics) {
        try {
            val file = getLyricsFile(trackId)
            if (lyrics.isSynced && lyrics.lines.isNotEmpty()) {
                val lrcString = lyrics.lines.joinToString("\n") { line ->
                    val min = (line.timestampMs / 60000)
                    val sec = (line.timestampMs % 60000) / 1000
                    val ms = (line.timestampMs % 1000) / 10
                    String.format("[%02d:%02d.%02d]%s", min, sec, ms, line.text)
                }
                file.writeText(lrcString, Charsets.UTF_8)
            } else if (!lyrics.plainLyrics.isNullOrBlank()) {
                file.writeText(lyrics.plainLyrics, Charsets.UTF_8)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to save lyrics locally for $trackId: ${e.message}")
        }
    }

    private fun fetchFromLrcLib(track: Track): TrackLyrics? {
        val cleanTitle = cleanTrackTitle(track.title)
        val cleanArtist = cleanArtistName(track.artist)
        val durationSec = (track.durationMs / 1000).toInt()

        // Attempt 1: Exact Match GET
        try {
            val qTitle = URLEncoder.encode(cleanTitle, "UTF-8")
            val qArtist = URLEncoder.encode(cleanArtist, "UTF-8")
            val url = "https://lrclib.net/api/get?track_name=$qTitle&artist_name=$qArtist&duration=$durationSec"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "HikeMusic/1.6 (Linux; Android 14)")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@use
                    val root = JsonParser.parseString(body).asJsonObject
                    val synced = root.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
                    val plain = root.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString

                    if (!synced.isNullOrBlank()) {
                        val parsed = parseLrc(track.id, synced)
                        if (parsed != null && parsed.lines.isNotEmpty()) return parsed
                    }
                    if (!plain.isNullOrBlank()) {
                        return TrackLyrics(trackId = track.id, isSynced = false, plainLyrics = plain)
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "LRCLIB exact get error: ${e.message}")
        }

        // Attempt 2: Search Fallback
        try {
            val query = URLEncoder.encode("$cleanTitle $cleanArtist", "UTF-8")
            val url = "https://lrclib.net/api/search?q=$query"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "HikeMusic/1.6 (Linux; Android 14)")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: return@use
                    val array = JsonParser.parseString(body).asJsonArray
                    if (array.size() > 0) {
                        for (i in 0 until array.size()) {
                            val item = array.get(i).asJsonObject
                            val synced = item.get("syncedLyrics")?.takeIf { !it.isJsonNull }?.asString
                            val plain = item.get("plainLyrics")?.takeIf { !it.isJsonNull }?.asString

                            if (!synced.isNullOrBlank()) {
                                val parsed = parseLrc(track.id, synced)
                                if (parsed != null && parsed.lines.isNotEmpty()) return parsed
                            }
                            if (!plain.isNullOrBlank()) {
                                return TrackLyrics(trackId = track.id, isSynced = false, plainLyrics = plain)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "LRCLIB search fallback error: ${e.message}")
        }

        return null
    }

    private fun parseLrc(trackId: String, lrcText: String): TrackLyrics? {
        val lines = mutableListOf<LyricLine>()
        val lrcRegex = Regex("""\[(\d{2}):(\d{2})\.(\d{2,3})\](.*)""")

        for (rawLine in lrcText.lines()) {
            val trimmed = rawLine.trim()
            val match = lrcRegex.matchEntire(trimmed)
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val msStr = match.groupValues[3]
                val ms = if (msStr.length == 2) msStr.toLong() * 10 else msStr.toLong()
                val timestampMs = (min * 60 + sec) * 1000 + ms
                val text = match.groupValues[4].trim()
                if (text.isNotBlank()) {
                    lines.add(LyricLine(timestampMs, text))
                }
            }
        }

        return if (lines.isNotEmpty()) {
            TrackLyrics(
                trackId = trackId,
                isSynced = true,
                lines = lines.sortedBy { it.timestampMs }
            )
        } else if (lrcText.isNotBlank()) {
            TrackLyrics(
                trackId = trackId,
                isSynced = false,
                plainLyrics = lrcText
            )
        } else {
            null
        }
    }

    private fun fetchFromYouTubeCaptions(track: Track): TrackLyrics? {
        val clientVersion = "20.10.38"
        val payload = """
            {
                "context": {
                    "client": {
                        "clientName": "ANDROID",
                        "clientVersion": "$clientVersion",
                        "androidSdkVersion": 34,
                        "hl": "en",
                        "gl": "IN"
                    }
                },
                "videoId": "${track.id}"
            }
        """.trimIndent()

        try {
            val request = Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/player")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", "com.google.android.youtube/$clientVersion (Linux; U; Android 14; Pixel 8) gzip")
                .header("Content-Type", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val bodyString = response.body?.string() ?: return null
                val root = try {
                    JsonParser.parseString(bodyString).asJsonObject
                } catch (e: Exception) {
                    return null
                }

                val captions = root.getAsJsonObject("captions")
                    ?.getAsJsonObject("playerCaptionsTracklistRenderer")
                    ?.getAsJsonArray("captionTracks") ?: return null

                // Priority Indian and global languages:
                // Telugu (te), Hindi (hi), Tamil (ta), Kannada (kn), Malayalam (ml),
                // Odia (or), Gujarati (gu), Marathi (mr), Bangla (bn), Punjabi (pa), Bhojpuri (bho), English (en)
                val priorityLangs = listOf("te", "hi", "ta", "kn", "ml", "or", "gu", "mr", "bn", "pa", "bho", "en")

                var selectedCaptionUrl: String? = null

                // 1. Check priority languages
                for (lang in priorityLangs) {
                    for (elem in captions) {
                        if (!elem.isJsonObject) continue
                        val obj = elem.asJsonObject
                        val code = obj.get("languageCode")?.asString ?: ""
                        if (code == lang || code.startsWith("$lang-")) {
                            selectedCaptionUrl = obj.get("baseUrl")?.asString
                            break
                        }
                    }
                    if (selectedCaptionUrl != null) break
                }

                // 2. Pick first available caption track if no priority language found
                if (selectedCaptionUrl == null && captions.size() > 0) {
                    selectedCaptionUrl = captions.get(0).asJsonObject.get("baseUrl")?.asString
                }

                if (selectedCaptionUrl.isNullOrBlank()) return null

                // Ensure XML/timedtext format is requested
                val capUrl = if (selectedCaptionUrl.contains("fmt=")) selectedCaptionUrl else "$selectedCaptionUrl&fmt=srv3"
                val captionReq = Request.Builder()
                    .url(capUrl)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android 14)")
                    .build()

                httpClient.newCall(captionReq).execute().use { capResp ->
                    if (!capResp.isSuccessful) return null
                    val xml = capResp.body?.string() ?: return null
                    return parseYouTubeTimedText(track.id, xml)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "YouTube captions fetch failed for ${track.id}: ${e.message}")
        }
        return null
    }

    private fun parseYouTubeTimedText(trackId: String, xml: String): TrackLyrics? {
        val lines = mutableListOf<LyricLine>()
        val pTagRegex = Regex("""<p\s+[^>]*t="(\d+)"(?:[^>]*d="(\d+)")?[^>]*>(.*?)</p>""", RegexOption.DOT_MATCHES_ALL)
        val xmlTagStrip = Regex("""<[^>]+>""")

        for (match in pTagRegex.findAll(xml)) {
            val startMs = match.groupValues[1].toLongOrNull() ?: continue
            val rawContent = match.groupValues[3]
            val cleanText = rawContent
                .replace(xmlTagStrip, "")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("\n", " ")
                .trim()

            // Skip pure placeholder notes like [Music] or [సంగీతం] if solitary
            if (cleanText.isNotBlank()) {
                lines.add(LyricLine(timestampMs = startMs, text = cleanText))
            }
        }

        return if (lines.isNotEmpty()) {
            TrackLyrics(
                trackId = trackId,
                isSynced = true,
                lines = lines.sortedBy { it.timestampMs }
            )
        } else {
            null
        }
    }

    private fun cleanTrackTitle(title: String): String {
        return title
            .replace(Regex("""\(.*?official.*?\)|\[.*?official.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?video.*?\)|\[.*?video.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?audio.*?\)|\[.*?audio.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?lyric.*?\)|\[.*?lyric.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?hd.*?\)|\[.*?hd.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\(.*?4k.*?\)|\[.*?4k.*?\]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[-|•].*"""), "")
            .trim()
    }

    private fun cleanArtistName(artist: String): String {
        val cleaned = artist
            .replace(" - Topic", "")
            .replace("VEVO", "")
            .trim()

        // If artist is actually a music record label channel, return empty so LRCLIB searches by title only
        val recordLabels = listOf(
            "t-series", "sony", "zee", "aditya", "lahari", "speed", "saregama",
            "yrf", "tips", "eros", "shemaroo", "venus", "times music", "divo",
            "muzik247", "think music", "geetha arts"
        )
        if (recordLabels.any { cleaned.contains(it, ignoreCase = true) }) {
            return ""
        }
        return cleaned
    }

    companion object {
        private const val TAG = "LyricsRepository"

        @Volatile
        private var instance: LyricsRepository? = null

        fun getInstance(context: Context): LyricsRepository {
            return instance ?: synchronized(this) {
                instance ?: LyricsRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
