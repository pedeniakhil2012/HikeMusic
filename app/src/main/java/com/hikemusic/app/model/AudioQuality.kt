package com.hikemusic.app.model

import java.io.Serializable

enum class AudioQualityTier(
    val title: String,
    val badge: String,
    val description: String,
    val bitrateKbps: Int
) : Serializable {
    MAX_QUALITY(
        title = "Max Quality",
        badge = "24-BIT / 192k",
        description = "Up to 24-bit / 192 kHz • Lossless Studio FLAC",
        bitrateKbps = 1920
    ),
    HI_RES_AUDIO(
        title = "Hi-Res Audio",
        badge = "24-BIT / 96k",
        description = "24-bit / 96 kHz • Lossless Studio FLAC",
        bitrateKbps = 960
    ),
    CD_LOSSLESS(
        title = "CD Lossless",
        badge = "16-BIT / 44.1k",
        description = "16-bit / 44.1 kHz • Lossless CD FLAC",
        bitrateKbps = 1411
    ),
    STANDARD_QUALITY(
        title = "Standard Quality",
        badge = "320 kbps",
        description = "320 kbps • MP3 (Data Saver)",
        bitrateKbps = 320
    )
}
