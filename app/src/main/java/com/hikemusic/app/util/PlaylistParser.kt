package com.hikemusic.app.util

object PlaylistParser {

    private val PLAYLIST_PARAM_REGEX = Regex("(?:[?&]list=)([a-zA-Z0-9_-]+)")
    private val RAW_ID_REGEX = Regex("^[a-zA-Z0-9_-]{10,}$")

    /**
     * Extracts a YouTube / YouTube Music playlist ID from a full URL, short URL, or raw ID.
     * Supported formats:
     * - https://music.youtube.com/playlist?list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F
     * - https://www.youtube.com/playlist?list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F
     * - https://youtu.be/dQw4w9WgXcQ?list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F
     * - https://youtube.com/watch?v=dQw4w9WgXcQ&list=PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F
     * - Raw ID: PLrAl5QvDxTfDqE_d0pS1wB_aP0r1F or RDCLAK5uy_...
     */
    fun extractPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return null

        // 1. Try URL parameter extraction (list=...)
        val match = PLAYLIST_PARAM_REGEX.find(trimmed)
        if (match != null) {
            val id = match.groupValues[1]
            if (id.isNotBlank()) return id
        }

        // 2. Direct fallback for pattern "list=" without prefix
        val listIndex = trimmed.indexOf("list=")
        if (listIndex != -1) {
            val sub = trimmed.substring(listIndex + 5)
            val cleanId = sub.substringBefore('&').substringBefore('?').substringBefore('#').trim()
            if (cleanId.isNotBlank()) return cleanId
        }

        // 3. Raw Playlist ID pattern
        if (RAW_ID_REGEX.matches(trimmed)) {
            return trimmed
        }

        return null
    }

    /**
     * Returns true if input looks like a valid YouTube playlist URL or ID.
     */
    fun isValidPlaylistIdentifier(input: String): Boolean {
        return extractPlaylistId(input) != null
    }
}
