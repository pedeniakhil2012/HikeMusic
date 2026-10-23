package com.hikemusic.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hikemusic.app.model.Playlist

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val coverUrl: String,
    val trackCount: Int,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toPlaylist(): Playlist = Playlist(
        id = id,
        title = title,
        description = description,
        coverUrl = coverUrl,
        trackCount = trackCount
    )
}
