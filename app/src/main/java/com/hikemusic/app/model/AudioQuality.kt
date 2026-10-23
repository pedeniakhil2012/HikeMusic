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
        description = "Studio master spatial resolution with uncapped dynamic range.",
        bitrateKbps = 1920
    ),
    HI_RES_AUDIO(
        title = "Hi-Res Audio",
        badge = "FLAC 24/96",
        description = "Lossless FLAC studio stream with ultra-wide soundstage.",
        bitrateKbps = 960
    ),
    CD_LOSSLESS(
        title = "CD Lossless",
        badge = "16-BIT / 44.1k",
        description = "Original uncompressed 1411 kbps PCM CD master fidelity.",
        bitrateKbps = 1411
    ),
    HIGH_QUALITY_OPUS(
        title = "High Quality",
        badge = "[HQ] OPUS 320k",
        description = "VBR Opus audio optimized for rich bass and clear acoustics.",
        bitrateKbps = 320
    ),
    STANDARD_QUALITY(
        title = "Standard Quality",
        badge = "AAC 160k",
        description = "Fast buffering and low data usage with crisp vocal reproduction.",
        bitrateKbps = 160
    )
}
