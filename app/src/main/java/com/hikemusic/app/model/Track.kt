package com.hikemusic.app.model

import java.io.Serializable

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val durationMs: Long = 0L,
    val artworkUrl: String = "",
    val streamUrl: String? = null,
    val localFilePath: String? = null,
    val isDownloaded: Boolean = false,
    val audioFormat: String = "OPUS 160kbps",
    val bitRate: Int = 160000
) : Serializable {
    val videoId: String
        get() = id

    val durationFormatted: String
        get() {
            val totalSeconds = durationMs / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return "%d:%02d".format(minutes, seconds)
        }

    val playbackUri: String
        get() {
            if (!localFilePath.isNullOrBlank()) {
                val f = java.io.File(localFilePath)
                if (f.exists()) {
                    return f.toURI().toString()
                }
            }
            return streamUrl ?: ""
        }
}
