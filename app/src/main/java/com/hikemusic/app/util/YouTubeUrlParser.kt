package com.hikemusic.app.util

object YouTubeUrlParser {
    fun extractPlaylistId(input: String): String? {
        return PlaylistParser.parsePlaylistId(input)
    }
}
