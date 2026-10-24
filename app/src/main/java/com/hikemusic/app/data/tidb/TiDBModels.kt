package com.hikemusic.app.data.tidb

data class TiDBUser(
    val id: Long,
    val username: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String? = null,
    val profilePictureUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class TiDBPlaylist(
    val id: Long,
    val userId: Long,
    val title: String,
    val thumbnailUrl: String?,
    val description: String?,
    val isPublic: Boolean,
    val trackCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class TiDBPlaylistTrack(
    val id: Long,
    val playlistId: Long,
    val videoId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val durationSeconds: Int,
    val addedAt: Long = System.currentTimeMillis()
)
