package com.hikemusic.app.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.DownloadState

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val trackTitle: String,
    val artist: String,
    val artworkUrl: String,
    val progress: Float,
    val state: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val localFilePath: String?,
    val error: String?,
    val downloadedAt: Long = System.currentTimeMillis()
) {
    fun toDownloadItem(): DownloadItem = DownloadItem(
        trackId = trackId,
        trackTitle = trackTitle,
        artist = artist,
        artworkUrl = artworkUrl,
        progress = progress,
        state = try { DownloadState.valueOf(state) } catch (e: Exception) { DownloadState.IDLE },
        bytesDownloaded = bytesDownloaded,
        totalBytes = totalBytes,
        localFilePath = localFilePath,
        error = error
    )

    companion object {
        fun fromDownloadItem(item: DownloadItem): DownloadEntity = DownloadEntity(
            trackId = item.trackId,
            trackTitle = item.trackTitle,
            artist = item.artist,
            artworkUrl = item.artworkUrl,
            progress = item.progress,
            state = item.state.name,
            bytesDownloaded = item.bytesDownloaded,
            totalBytes = item.totalBytes,
            localFilePath = item.localFilePath,
            error = item.error
        )
    }
}
