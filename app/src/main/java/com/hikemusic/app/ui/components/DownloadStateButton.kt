package com.hikemusic.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.DownloadState
import com.hikemusic.app.ui.theme.EmeraldGreen
import com.hikemusic.app.ui.theme.NeonCyan
import com.hikemusic.app.ui.theme.TextPrimary
import com.hikemusic.app.ui.theme.TextSecondary

@Composable
fun DownloadStateButton(
    downloadItem: DownloadItem?,
    isTrackDownloaded: Boolean,
    onStartDownload: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp
) {
    val state = when {
        isTrackDownloaded || downloadItem?.state == DownloadState.COMPLETED -> DownloadState.COMPLETED
        downloadItem?.state == DownloadState.DOWNLOADING -> DownloadState.DOWNLOADING
        downloadItem?.state == DownloadState.FAILED -> DownloadState.FAILED
        else -> DownloadState.IDLE
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0x1AFFFFFF))
            .clickable(enabled = state == DownloadState.IDLE || state == DownloadState.FAILED) {
                onStartDownload()
            },
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "downloadButtonAnim"
        ) { targetState ->
            when (targetState) {
                DownloadState.IDLE -> {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download Track",
                        tint = TextPrimary,
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
                DownloadState.DOWNLOADING -> {
                    val progress = downloadItem?.progress ?: 0f
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = progress,
                            modifier = Modifier.size(size * 0.75f),
                            color = NeonCyan,
                            strokeWidth = 2.5.dp,
                            trackColor = Color(0x33FFFFFF)
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontSize = 8.sp,
                            color = NeonCyan
                        )
                    }
                }
                DownloadState.COMPLETED -> {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Downloaded",
                        tint = EmeraldGreen,
                        modifier = Modifier.size(size * 0.6f)
                    )
                }
                DownloadState.FAILED -> {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Download Retry",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
                else -> {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download",
                        tint = TextSecondary,
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
            }
        }
    }
}
