package com.hikemusic.app.stats

import android.content.Context
import android.content.SharedPreferences
import com.hikemusic.app.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val target: Long,
    val current: Long,
    val isUnlocked: Boolean,
    val badgeCategory: String
) {
    val progress: Float get() = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
}

data class UserListeningStats(
    val totalSongsPlayed: Int = 0,
    val totalListeningSeconds: Long = 0L,
    val topArtist: String = "Various Artists",
    val achievements: List<Achievement> = emptyList(),
    val unlockedCount: Int = 0
) {
    val totalMinutes: Long get() = totalListeningSeconds / 60
    val totalHours: Double get() = (totalListeningSeconds.toDouble() / 3600.0)
    val formattedDuration: String get() {
        val hrs = totalListeningSeconds / 3600
        val mins = (totalListeningSeconds % 3600) / 60
        return when {
            hrs > 0 -> "${hrs}h ${mins}m"
            mins > 0 -> "${mins} mins"
            else -> "${totalListeningSeconds}s"
        }
    }
}

class UserStatsManager private constructor(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "hike_user_stats_prefs"
        private const val KEY_SONGS_PLAYED = "key_songs_played"
        private const val KEY_LISTENING_SECONDS = "key_listening_seconds"
        private const val KEY_ARTIST_COUNTS = "key_artist_counts"
        private const val KEY_UNLOCKED_ACHIEVEMENTS = "key_unlocked_achievements"

        @Volatile
        private var instance: UserStatsManager? = null

        fun getInstance(context: Context): UserStatsManager {
            return instance ?: synchronized(this) {
                instance ?: UserStatsManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _stats = MutableStateFlow(loadStats())
    val stats: StateFlow<UserListeningStats> = _stats.asStateFlow()

    init {
        refreshStats()
    }

    private fun loadStats(): UserListeningStats {
        val songsPlayed = prefs.getInt(KEY_SONGS_PLAYED, 0)
        val listeningSeconds = prefs.getLong(KEY_LISTENING_SECONDS, 0L)
        val artistJsonStr = prefs.getString(KEY_ARTIST_COUNTS, "{}") ?: "{}"
        val topArtist = findTopArtist(artistJsonStr)
        val unlockedIds = prefs.getStringSet(KEY_UNLOCKED_ACHIEVEMENTS, emptySet()) ?: emptySet()

        val achievements = buildAchievements(songsPlayed, listeningSeconds, unlockedIds)
        val unlockedCount = achievements.count { it.isUnlocked }

        return UserListeningStats(
            totalSongsPlayed = songsPlayed,
            totalListeningSeconds = listeningSeconds,
            topArtist = topArtist,
            achievements = achievements,
            unlockedCount = unlockedCount
        )
    }

    private fun findTopArtist(jsonStr: String): String {
        return try {
            val json = JSONObject(jsonStr)
            var top = "Various Artists"
            var maxCount = 0
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val count = json.optInt(key, 0)
                if (count > maxCount && key.isNotBlank()) {
                    maxCount = count
                    top = key
                }
            }
            top
        } catch (e: Exception) {
            "Various Artists"
        }
    }

    private fun buildAchievements(
        songsPlayed: Int,
        listeningSeconds: Long,
        unlockedIds: Set<String>
    ): List<Achievement> {
        val list = mutableListOf<Achievement>()

        fun addAch(id: String, title: String, desc: String, target: Long, current: Long, cat: String) {
            val unlocked = unlockedIds.contains(id) || (current >= target)
            list.add(
                Achievement(
                    id = id,
                    title = title,
                    description = desc,
                    target = target,
                    current = current,
                    isUnlocked = unlocked,
                    badgeCategory = cat
                )
            )
        }

        // 1. First Track
        addAch("first_song", "First Beat", "Played your first song in HikeMusic", 1, songsPlayed.toLong(), "Explorer")
        // 2. 10 Mins song played (User Requested!)
        addAch("listen_10_min", "10 Mins Session", "Listened for 10 minutes (600 seconds)", 600, listeningSeconds, "Time")
        // 3. 1 Hour song played (User Requested!)
        addAch("listen_1_hour", "1 Hour Groove", "Listened for 1 full hour of music", 3600, listeningSeconds, "Time")
        // 4. 5 Hours Listening
        addAch("listen_5_hours", "5 Hours Maestro", "Reached 5 hours of immersive audio", 18000, listeningSeconds, "Time")
        // 5. 24 Hours Master
        addAch("listen_24_hours", "24h Audio Legend", "Completed a full 24 hours of playback", 86400, listeningSeconds, "Master")
        // 6. 50 Songs
        addAch("songs_50", "Half Century", "Played 50 individual music tracks", 50, songsPlayed.toLong(), "Volume")
        // 7. 100 Songs
        addAch("songs_100", "Century Collector", "Played 100 songs across your library", 100, songsPlayed.toLong(), "Volume")

        return list
    }

    fun recordSongPlayed(track: Track) {
        scope.launch {
            val songsPlayed = prefs.getInt(KEY_SONGS_PLAYED, 0) + 1
            prefs.edit().putInt(KEY_SONGS_PLAYED, songsPlayed).apply()

            // Update artist counts
            try {
                val jsonStr = prefs.getString(KEY_ARTIST_COUNTS, "{}") ?: "{}"
                val json = JSONObject(jsonStr)
                val cur = json.optInt(track.artist, 0)
                json.put(track.artist, cur + 1)
                prefs.edit().putString(KEY_ARTIST_COUNTS, json.toString()).apply()
            } catch (e: Exception) {
                // ignore
            }

            checkAndPersistUnlocks()
            refreshStats()
        }
    }

    fun addListeningDuration(seconds: Long) {
        if (seconds <= 0) return
        scope.launch {
            val currentSec = prefs.getLong(KEY_LISTENING_SECONDS, 0L)
            val updated = currentSec + seconds
            prefs.edit().putLong(KEY_LISTENING_SECONDS, updated).apply()

            checkAndPersistUnlocks()
            refreshStats()
        }
    }

    private fun checkAndPersistUnlocks() {
        val songsPlayed = prefs.getInt(KEY_SONGS_PLAYED, 0)
        val listeningSeconds = prefs.getLong(KEY_LISTENING_SECONDS, 0L)
        val unlocked = prefs.getStringSet(KEY_UNLOCKED_ACHIEVEMENTS, mutableSetOf())?.toMutableSet() ?: mutableSetOf()

        if (songsPlayed >= 1) unlocked.add("first_song")
        if (listeningSeconds >= 600) unlocked.add("listen_10_min")
        if (listeningSeconds >= 3600) unlocked.add("listen_1_hour")
        if (listeningSeconds >= 18000) unlocked.add("listen_5_hours")
        if (listeningSeconds >= 86400) unlocked.add("listen_24_hours")
        if (songsPlayed >= 50) unlocked.add("songs_50")
        if (songsPlayed >= 100) unlocked.add("songs_100")

        prefs.edit().putStringSet(KEY_UNLOCKED_ACHIEVEMENTS, unlocked).apply()
    }

    fun refreshStats() {
        _stats.value = loadStats()
    }
}
