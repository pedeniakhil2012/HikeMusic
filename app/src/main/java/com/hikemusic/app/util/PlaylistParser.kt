package com.hikemusic.app.util

object PlaylistParser {

    /**
     * Universal regex extractor that parses standard YouTube URLs, YouTube Music URLs,
     * shortlinks, tracking links (e.g. ?si=...), and raw playlist IDs.
     */
    fun parsePlaylistId(input: String): String? {
        val trimmed = input.trim()
        // Match ?list= or &list= in standard or music YouTube URLs
        val regex = Regex("[?&]list=([a-zA-Z0-9_-]+)")
        val match = regex.find(trimmed)
        if (match != null) {
            return match.groupValues[1]
        }
        // Direct playlist ID check
        if (trimmed.startsWith("PL") || trimmed.startsWith("OLAK5uy_") || trimmed.startsWith("RDCLAK5uy_")) {
            return trimmed
        }
        return null
    }

    /**
     * Backward-compatible alias for parsePlaylistId.
     */
    fun extractPlaylistId(input: String): String? {
        return parsePlaylistId(input)
    }

    /**
     * Returns true if input looks like a valid YouTube playlist URL or ID.
     */
    fun isValidPlaylistIdentifier(input: String): Boolean {
        return parsePlaylistId(input) != null
    }
}
