package com.hikemusic.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val coverUrl: String,
    val trackCount: Int,
    val tracksJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toPlaylist(gson: Gson = Gson()): Playlist {
        val listType = object : TypeToken<List<Track>>() {}.type
        val tracksList: List<Track> = try {
            gson.fromJson(tracksJson, listType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        return Playlist(
            id = id,
            title = title,
            description = description,
            coverUrl = coverUrl,
            trackCount = if (trackCount > 0) trackCount else tracksList.size,
            tracks = tracksList
        )
    }

    companion object {
        fun fromPlaylist(playlist: Playlist, gson: Gson = Gson()): PlaylistEntity {
            val json = try {
                gson.toJson(playlist.tracks)
            } catch (e: Exception) {
                "[]"
            }
            return PlaylistEntity(
                id = playlist.id,
                title = playlist.title,
                description = playlist.description,
                coverUrl = playlist.coverUrl,
                trackCount = playlist.tracks.size.takeIf { it > 0 } ?: playlist.trackCount,
                tracksJson = json
            )
        }
    }
}
