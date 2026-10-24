package com.hikemusic.app.data.lyrics

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

data class TrackLyrics(
    val trackId: String,
    val isSynced: Boolean,
    val lines: List<LyricLine> = emptyList(),
    val plainLyrics: String? = null
)
