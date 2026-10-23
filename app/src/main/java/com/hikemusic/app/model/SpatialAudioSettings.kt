package com.hikemusic.app.model

enum class SpatialPreset(val label: String, val description: String) {
    DOLBY_EXPANSIVE("Dolby-style Spatial", "Expanded 3D soundfield for cinematic immersion"),
    WIDE_SOUNDSTAGE("Wide Soundstage", "Widened stereo acoustic boundaries over headphones"),
    CONCERT_HALL("Concert Hall 3D", "Lush ambient reverb emulating a live venue"),
    INTIMATE_STUDIO("Intimate Studio", "Clean nearfield binaural monitoring with crisp vocals")
}

data class SpatialAudioSettings(
    val isEnabled: Boolean = true,
    val soundstageWidth: Float = 0.85f, // 0.0 to 1.0
    val virtualizerStrength: Int = 850, // 0 to 1000
    val preset: SpatialPreset = SpatialPreset.DOLBY_EXPANSIVE,
    val bassBoostStrength: Int = 450, // 0 to 1000
    val isHeadphoneVirtualizerForced: Boolean = true
)
