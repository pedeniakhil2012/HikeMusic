package com.hikemusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite

@Composable
fun TrackListItem(
    track: Track,
    index: Int? = null,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    downloadItem: DownloadItem? = null,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onTrackClick: () -> Unit,
    onDownloadClick: () -> Unit = {},
    onOptionsClick: (() -> Unit)? = null,
    onLyricsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {

    val bgModifier = if (isSelected) {
        Modifier
            .background(LiquidAccentGlow)
            .border(1.dp, LiquidAccentCyan, RoundedCornerShape(14.dp))
    } else if (isCurrentTrack) {
        Modifier
            .background(LiquidAccentGlow)
            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(14.dp))
    } else {
        Modifier.background(Color.Transparent)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(bgModifier)
            .clickable { onTrackClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelectionMode) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) LiquidAccentCyan else Color(0x1F000000))
                    .border(1.5.dp, if (isSelected) LiquidAccentCyan else Color(0x33000000), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else if (index != null) {
            // Item Index Number (1, 2, 3...) in muted grey
            Text(
                text = "$index",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = LiquidDurationText,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(26.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
        }

        // Album Thumbnail (48dp x 48dp, corner radius: 12dp)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(LiquidSurfaceDark)
                .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (track.artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(48.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = LiquidDurationText,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (isCurrentTrack && isPlaying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0x990A0A0C)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = FrostWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Title in bold white, Artist in secondary grey
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrentTrack) FrostWhite else TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.artist,
                    fontSize = 12.sp,
                    color = LiquidDurationText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (track.audioFormat.isNotBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = track.audioFormat,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = FrostSilver
                        )
                    }
                }
            }
        }

        // Trailing Vector Button: Icons.Rounded.MoreVert for options menu
        if (onOptionsClick != null) {
            IconButton(
                onClick = onOptionsClick,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Options",
                    tint = LiquidDurationText,
                    modifier = Modifier.size(20.dp)
                )
            }
        } else {
            DownloadStateButton(
                downloadItem = downloadItem,
                isTrackDownloaded = track.isDownloaded,
                onStartDownload = onDownloadClick,
                size = 36.dp
            )
        }
    }
}
