package com.hikemusic.app.data.lyrics

import android.content.Context
import android.os.Environment
import android.util.Log
import com.google.gson.JsonParser
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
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

        // 3. Fetch from LRCLIB API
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
        return artist
            .replace(" - Topic", "")
            .replace("VEVO", "")
            .trim()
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
