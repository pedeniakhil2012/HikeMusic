package com.hikemusic.app.util

object YouTubeUrlParser {
    fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        val listParamRegex = Regex("[?&]list=([a-zA-Z0-9_-]+)")
        val match = listParamRegex.find(trimmed)
        if (match != null) {
            return match.groupValues[1]
        }
        if (trimmed.startsWith("PL") || trimmed.startsWith("OLAK5uy_") || trimmed.startsWith("RDCLAK5uy_")) {
            return trimmed
        }
        return null
    }
}
