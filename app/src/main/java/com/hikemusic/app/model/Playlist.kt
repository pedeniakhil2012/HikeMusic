package com.hikemusic.app.model

data class Playlist(
    val id: String,
    val title: String,
    val description: String = "",
    val coverUrl: String = "",
    val trackCount: Int = 0,
    val tracks: List<Track> = emptyList(),
    val artistOrOwner: String = "Hike Collection"
)
