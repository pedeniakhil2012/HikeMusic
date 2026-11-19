package com.hikemusic.app.model

enum class AppThemeMode(val title: String, val subtitle: String) {
    DARK_GLASSY("Glassy Dark", "Frosted charcoal slabs & refractive glass"),
    LIGHT_GLASSY("Glassy Light", "Crisp white frosted glass with vibrant blue"),
    OLED_TRUE_BLACK("OLED Pitch Black", "True #000000 deep contrast & neon clarity");

    companion object {
        val FROSTED_GLASSMORPHISM = DARK_GLASSY

        fun fromStoredName(name: String?): AppThemeMode {
            return when (name) {
                "LIGHT_GLASSY" -> LIGHT_GLASSY
                "OLED_TRUE_BLACK" -> OLED_TRUE_BLACK
                "DARK_GLASSY", "FROSTED_GLASSMORPHISM" -> DARK_GLASSY
                else -> LIGHT_GLASSY
            }
        }
    }
}
