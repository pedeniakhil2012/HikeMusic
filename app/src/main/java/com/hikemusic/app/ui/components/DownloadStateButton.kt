package com.hikemusic.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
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
import com.hikemusic.app.ui.theme.ErrorGlass
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.SuccessGlass
import com.hikemusic.app.ui.theme.TextMuted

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
        downloadItem?.state == DownloadState.QUEUED -> DownloadState.QUEUED
        downloadItem?.state == DownloadState.FAILED -> DownloadState.FAILED
        else -> DownloadState.IDLE
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(GlassSurface)
            .border(1.dp, GlassBorderSubtle, CircleShape)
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
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download Track",
                        tint = FrostSilver,
                        modifier = Modifier.size(size * 0.52f)
                    )
                }
                DownloadState.QUEUED,
                DownloadState.DOWNLOADING -> {
                    val progress = downloadItem?.progress ?: 0f
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = if (progress > 0f) progress else 0.2f,
                            modifier = Modifier.size(size * 0.72f),
                            color = FrostWhite,
                            strokeWidth = 2.dp,
                            trackColor = Color(0x22FFFFFF)
                        )
                        Text(
                            text = if (targetState == DownloadState.QUEUED) "..." else "${(progress * 100).toInt()}%",
                            fontSize = 8.sp,
                            color = FrostWhite
                        )
                    }
                }
                DownloadState.COMPLETED -> {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Downloaded",
                        tint = SuccessGlass,
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
                DownloadState.FAILED -> {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = "Download Failed - Tap to retry",
                        tint = ErrorGlass,
                        modifier = Modifier.size(size * 0.55f)
                    )
                }
            }
        }
    }
}
