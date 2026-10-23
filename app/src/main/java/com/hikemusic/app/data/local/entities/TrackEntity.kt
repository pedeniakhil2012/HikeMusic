package com.hikemusic.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hikemusic.app.model.Track

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val artworkUrl: String,
    val streamUrl: String?,
    val localFilePath: String?,
    val isDownloaded: Boolean,
    val audioFormat: String,
    val bitRate: Int,
    val addedAt: Long = System.currentTimeMillis()
) {
    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        localFilePath = localFilePath,
        isDownloaded = isDownloaded,
        audioFormat = audioFormat,
        bitRate = bitRate
    )

    companion object {
        fun fromTrack(track: Track): TrackEntity = TrackEntity(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            durationMs = track.durationMs,
            artworkUrl = track.artworkUrl,
            streamUrl = null, // Never persist expiring YouTube streaming URLs in Room DB
            localFilePath = track.localFilePath,
            isDownloaded = track.isDownloaded,
            audioFormat = track.audioFormat,
            bitRate = track.bitRate
        )
    }
}
