package com.hikemusic.app.util

object PlaylistParser {

    /**
     * Extracts a YouTube / YouTube Music playlist ID from a full URL, short URL, or raw ID.
     * Uses the universal YouTubeUrlParser.
     */
    fun extractPlaylistId(input: String): String? {
        return YouTubeUrlParser.extractPlaylistId(input)
    }

    /**
     * Returns true if input looks like a valid YouTube playlist URL or ID.
     */
    fun isValidPlaylistIdentifier(input: String): Boolean {
        return extractPlaylistId(input) != null
    }
}
