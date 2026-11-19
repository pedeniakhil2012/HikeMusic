package com.hikemusic.app.model

import java.io.Serializable

enum class AudioQualityTier(
    val title: String,
    val badge: String,
    val description: String,
    val dataUsage: String,
    val bitrateKbps: Int
) : Serializable {
    MAX_QUALITY(
        title = "High Quality (HQ)",
        badge = "160k OPUS HQ",
        description = "160 kbps • Pristine Studio Opus Audio (Full Dynamics)",
        dataUsage = "~75 MB/hr",
        bitrateKbps = 160
    ),
    HIGH_QUALITY(
        title = "Balanced Audio",
        badge = "128k AAC",
        description = "128 kbps • High Compatibility AAC Audio",
        dataUsage = "~55 MB/hr",
        bitrateKbps = 128
    ),
    STANDARD_QUALITY(
        title = "Medium Quality",
        badge = "70k OPUS",
        description = "70 kbps • Balanced Opus Audio Stream",
        dataUsage = "~32 MB/hr",
        bitrateKbps = 70
    ),
    DATA_SAVER(
        title = "Data Saver (Eco)",
        badge = "48k ECO",
        description = "48–50 kbps • Minimum Data Usage (Saves ~70% Data)",
        dataUsage = "~22 MB/hr",
        bitrateKbps = 48
    );

    companion object {
        fun fromString(name: String?): AudioQualityTier {
            if (name.isNullOrBlank()) return MAX_QUALITY
            return when (name.uppercase()) {
                "MAX_QUALITY", "HI_RES_AUDIO" -> MAX_QUALITY
                "HIGH_QUALITY", "CD_LOSSLESS" -> HIGH_QUALITY
                "STANDARD_QUALITY" -> STANDARD_QUALITY
                "DATA_SAVER" -> DATA_SAVER
                else -> try {
                    valueOf(name)
                } catch (e: Exception) {
                    MAX_QUALITY
                }
            }
        }
    }
}
