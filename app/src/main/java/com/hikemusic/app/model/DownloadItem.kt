package com.hikemusic.app.model

enum class DownloadState {
    IDLE,
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED
}

data class DownloadItem(
    val trackId: String,
    val trackTitle: String,
    val artist: String,
    val artworkUrl: String,
    val progress: Float = 0f,
    val state: DownloadState = DownloadState.IDLE,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = 0L,
    val localFilePath: String? = null,
    val error: String? = null
)
