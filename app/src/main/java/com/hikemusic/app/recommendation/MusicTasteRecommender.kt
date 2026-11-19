package com.hikemusic.app.recommendation

import android.content.Context
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class TasteProfile(
    val dominantLanguage: String,
    val topArtists: List<String>,
    val tasteSummary: String
)

object MusicTasteRecommender {
    private const val PREFS_NAME = "hike_music_taste_prefs"
    private const val KEY_PREFERRED_LANGUAGE = "preferred_music_language"

    fun getPreferredLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PREFERRED_LANGUAGE, "For You") ?: "For You"
    }

    fun setPreferredLanguage(context: Context, language: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_PREFERRED_LANGUAGE, language).apply()
    }

    // Artist mappings to languages for intelligent detection
    private val hindiArtists = setOf(
        "arijit singh", "pritam", "shreya ghoshal", "neha kakkar", "badshah",
        "jubin nautiyal", "atif aslam", "kk", "mohit chauhan", "anuv jain",
        "sachet-parampara", "vishal-shekhar", "amit trivedi", "armaan malik",
        "darshan raval", "jasleen royal", "kumar sanu", "alka yagnik", "sonu nigam",
        "lata mangeshkar", "kishore kumar", "rd burman", "ar rahman", "sunidhi chauhan"
    )

    private val teluguArtists = setOf(
        "sid sriram", "devi sri prasad", "dsp", "thaman s", "s. thaman",
        "anirudh ravichander", "s. p. balasubrahmanyam", "spb", "ram miriyala",
        "anurag kulkarni", "mangli", "kaala bhairava", "arman malik", "hema chandra",
        "geetha madhuri", "sunitha", "chithra", "mm keeravani", "keeravani", "koti",
        "mani sharma", "mickey j meyer", "anup rubens", "gopi sundar"
    )

    private val punjabiArtists = setOf(
        "diljit dosanjh", "sidhu moose wala", "karan aujla", "shubh", "ap dhillon",
        "amrinder gill", "guru randhawa", "b praak", "jaani", "harrdy sandhu",
        "jassie gill", "ammy virk", "gurdas maan", "maninder buttar", "kaka"
    )

    private val tamilArtists = setOf(
        "anirudh ravichander", "anirudh", "ar rahman", "yuvan shankar raja",
        "harris jayaraj", "d. imman", "gv prakash", "santhosh narayanan",
        "vidyasagar", "ilayaraja", "sid sriram", "dhanush", "pradeep kumar"
    )

    private val englishArtists = setOf(
        "the weeknd", "taylor swift", "drake", "ed sheeran", "bruno mars",
        "dua lipa", "billie eilish", "post malone", "justin bieber", "ariana grande",
        "eminem", "coldplay", "imagine dragons", "maroon 5", "rihanna",
        "adele", "shawn mendes", "charlie puth", "kendrick lamar", "travis scott"
    )

    fun analyzeTaste(
        favoriteTracks: List<Track>,
        recentTracks: List<Track>,
        statsTopArtist: String?
    ): TasteProfile {
        val combinedTracks = (favoriteTracks + recentTracks).distinctBy { it.id }

        if (combinedTracks.isEmpty() && (statsTopArtist.isNullOrBlank() || statsTopArtist == "Various Artists")) {
            return TasteProfile(
                dominantLanguage = "All Hits",
                topArtists = emptyList(),
                tasteSummary = "Personalized from your favorites & listening habits"
            )
        }

        // 1. Calculate artist frequencies
        val artistCounts = mutableMapOf<String, Int>()
        for (track in combinedTracks) {
            val art = track.artist.trim()
            if (art.isNotBlank()) {
                artistCounts[art] = (artistCounts[art] ?: 0) + 1
            }
        }
        if (!statsTopArtist.isNullOrBlank() && statsTopArtist != "Various Artists") {
            artistCounts[statsTopArtist] = (artistCounts[statsTopArtist] ?: 0) + 3
        }

        val sortedArtists = artistCounts.entries.sortedByDescending { it.value }.map { it.key }
        val topArtists = sortedArtists.take(3)

        // 2. Detect language based on artists and song titles
        var hindiScore = 0
        var teluguScore = 0
        var punjabiScore = 0
        var tamilScore = 0
        var englishScore = 0

        for (track in combinedTracks) {
            val artLower = track.artist.lowercase()
            val titleLower = track.title.lowercase()

            if (hindiArtists.any { artLower.contains(it) }) hindiScore += 2
            if (teluguArtists.any { artLower.contains(it) }) teluguScore += 2
            if (punjabiArtists.any { artLower.contains(it) }) punjabiScore += 2
            if (tamilArtists.any { artLower.contains(it) }) tamilScore += 2
            if (englishArtists.any { artLower.contains(it) }) englishScore += 2

            if (titleLower.contains("hindi") || titleLower.contains("bollywood")) hindiScore += 3
            if (titleLower.contains("telugu") || titleLower.contains("tollywood")) teluguScore += 3
            if (titleLower.contains("punjabi")) punjabiScore += 3
            if (titleLower.contains("tamil") || titleLower.contains("kollywood")) tamilScore += 3
        }

        val languageScores = listOf(
            "Telugu" to teluguScore,
            "Hindi" to hindiScore,
            "Punjabi" to punjabiScore,
            "Tamil" to tamilScore,
            "English" to englishScore
        )

        val dominant = languageScores.maxByOrNull { it.second }
        val dominantLanguage = if ((dominant?.second ?: 0) > 0) dominant!!.first else "Global"

        val summary = if (topArtists.isNotEmpty()) {
            "${topArtists.joinToString(", ")} • $dominantLanguage Mix"
        } else {
            "$dominantLanguage Music Mix"
        }

        return TasteProfile(
            dominantLanguage = dominantLanguage,
            topArtists = topArtists,
            tasteSummary = summary
        )
    }

    suspend fun fetchRecommendations(
        tasteProfile: TasteProfile,
        selectedLanguage: String?,
        repository: MusicRepository
    ): List<Track> = withContext(Dispatchers.IO) {
        val query = when {
            // User selected an explicit language
            selectedLanguage == "Hindi" -> "Top Hindi Bollywood Songs"
            selectedLanguage == "Telugu" -> "Top Telugu Hit Songs"
            selectedLanguage == "Punjabi" -> "Top Punjabi Songs"
            selectedLanguage == "Tamil" -> "Top Tamil Hit Songs"
            selectedLanguage == "English" -> "Billboard Top Hits Songs"
            selectedLanguage == "K-Pop" -> "K-Pop Top Hits Songs"
            selectedLanguage == "Lo-Fi" -> "Lofi Chill Hindi English Songs"
            // "For You" - Personalized to analyzed taste!
            tasteProfile.topArtists.isNotEmpty() -> {
                val primaryArtist = tasteProfile.topArtists.first()
                val lang = if (tasteProfile.dominantLanguage != "All Hits" && tasteProfile.dominantLanguage != "Global") {
                    tasteProfile.dominantLanguage
                } else ""
                "$primaryArtist $lang hit songs"
            }
            tasteProfile.dominantLanguage == "Telugu" -> "Top Telugu Songs"
            tasteProfile.dominantLanguage == "Hindi" -> "Top Hindi Songs"
            tasteProfile.dominantLanguage == "Punjabi" -> "Top Punjabi Songs"
            tasteProfile.dominantLanguage == "Tamil" -> "Top Tamil Songs"
            tasteProfile.dominantLanguage == "English" -> "Top English Pop Songs"
            else -> "Trending Music Hits"
        }

        try {
            val results = repository.searchTracks(query)
            if (results.isNotEmpty()) {
                results.take(15)
            } else {
                repository.getTrendingTracks().take(15)
            }
        } catch (e: Exception) {
            repository.getTrendingTracks().take(15)
        }
    }
}
