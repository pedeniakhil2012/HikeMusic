package com.hikemusic.app.util

import java.net.URLDecoder

object PlaylistParser {

    /**
     * Universal regex extractor that parses standard YouTube URLs, YouTube Music URLs,
     * shortlinks, tracking links (e.g. ?si=...), and raw playlist IDs.
     */
    fun parsePlaylistId(input: String): String? {
        if (input.isBlank()) return null
        var trimmed = input.trim()

        // Handle URL-encoded inputs (e.g. pasted from share intents with %3D)
        if (trimmed.contains("%")) {
            try {
                trimmed = URLDecoder.decode(trimmed, "UTF-8")
            } catch (e: Exception) {
                // Keep original trimmed
            }
        }

        // Match ?list= or &list= in standard or music YouTube URLs
        val regex = Regex("[?&]list=([a-zA-Z0-9_-]+)")
        val match = regex.find(trimmed)
        if (match != null) {
            val matchedId = match.groupValues[1]
            return if (matchedId.startsWith("VL")) matchedId.removePrefix("VL") else matchedId
        }

        // Strip VL prefix if raw playlist ID was passed with it (e.g. VLPL...)
        val rawCandidate = if (trimmed.startsWith("VL")) trimmed.removePrefix("VL") else trimmed

        // Direct playlist ID check (standard YouTube playlists, albums, mixes, uploads)
        if (rawCandidate.startsWith("PL") ||
            rawCandidate.startsWith("OLAK5uy_") ||
            rawCandidate.startsWith("RDCLAK5uy_") ||
            rawCandidate.startsWith("RD") ||
            rawCandidate.startsWith("UU") ||
            rawCandidate.startsWith("FL") ||
            rawCandidate.startsWith("LL") ||
            rawCandidate.startsWith("WL")
        ) {
            return rawCandidate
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
