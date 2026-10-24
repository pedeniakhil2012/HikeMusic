package com.hikemusic.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.theme.CeramicCanvasDark
import com.hikemusic.app.ui.theme.CeramicCanvasLight
import com.hikemusic.app.ui.theme.EmeraldCanvas
import com.hikemusic.app.ui.theme.EmeraldCanvasDark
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

/**
 * Screen 3: Album / Playlist Detail View (Direct Image Mapping)
 * - Dynamic top banner with album art, title ("WHERE IS MY HEAD?"), artist name ("Rich Brian").
 * - Action buttons: Shuffle circular button, Play pill button (white capsule), Add '+' button.
 * - Bio / Description text with expandable "Read More".
 * - Tracklist container enclosed in a dark translucent glass sheet with track numbering ("1", "2", "3").
 */
@Composable
fun AlbumDetailView(
    playlist: Playlist,
    currentTrack: Track?,
    isPlaying: Boolean,
    onTrackSelect: (Track, List<Track>) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isBioExpanded by remember { mutableStateOf(false) }

    val bioText = if (playlist.description.isNotBlank()) {
        playlist.description
    } else {
        "Casual music fans will know ${playlist.artistOrOwner} thanks to their breakthrough hits and global streaming sensation with immersive spatial audio."
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(EmeraldCanvas)
    ) {
        // Ambient Light Ceramic Gradient Backdrop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            CeramicCanvasDark,
                            CeramicCanvasLight,
                            CeramicCanvasLight
                        )
                    )
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Upper Hero Banner: Artwork & Title (Screen 3)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
            ) {
                // Background Artwork Image with soft gradient fade
                if (playlist.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = playlist.coverUrl,
                        contentDescription = playlist.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                // Overlay gradient for seamless readability
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x33000000),
                                    Color(0x66000000),
                                    CeramicCanvasLight.copy(alpha = 0.85f),
                                    CeramicCanvasLight
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top App Bar: Back Button & Options Menu
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(LiquidPillBackground)
                                .border(1.dp, LiquidBorderSubtle, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = FrostWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { /* Menu */ },
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(LiquidPillBackground)
                                .border(1.dp, LiquidBorderSubtle, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Options",
                                tint = FrostWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Album Title, Artist & Action Controls Cluster
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = playlist.title.uppercase(),
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPureWhite,
                            letterSpacing = 1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = playlist.artistOrOwner,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = FrostSilver
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Action Buttons: [ Shuffle ]  [ ▶ Play ]  [ + ]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Circular Shuffle Button
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderCrisp, CircleShape)
                                    .clickable {
                                        if (playlist.tracks.isNotEmpty()) {
                                            val shuffled = playlist.tracks.shuffled()
                                            onTrackSelect(shuffled.first(), shuffled)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = FrostWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // Primary Rounded-Pill Action Button (Play)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Color.White)
                                    .clickable {
                                        if (playlist.tracks.isNotEmpty()) {
                                            onTrackSelect(playlist.tracks.first(), playlist.tracks)
                                        }
                                    }
                                    .padding(horizontal = 28.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color(0xFF0A140F),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0A140F)
                                    )
                                }
                            }

                            // Circular Add '+' Button
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderCrisp, CircleShape)
                                    .clickable { /* Add to library */ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add",
                                    tint = FrostWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Bio / Description with Expandable "Read More"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = bioText,
                                fontSize = 12.sp,
                                color = LiquidDurationText,
                                maxLines = if (isBioExpanded) 6 else 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 17.sp
                            )
                            if (bioText.length > 80) {
                                Text(
                                    text = if (isBioExpanded) "Show Less" else "Read More",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostWhite,
                                    modifier = Modifier
                                        .clickable { isBioExpanded = !isBioExpanded }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tracklist Container: Dark translucent glass sheet
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(LiquidSurfaceDark)
                    .border(
                        1.dp,
                        LiquidBorderCrisp,
                        RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                    )
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    itemsIndexed(playlist.tracks) { index, track ->
                        val isSelected = currentTrack?.id == track.id

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) LiquidAccentGlow else Color.Transparent)
                                .clickable { onTrackSelect(track, playlist.tracks) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                // Track Number ("1", "2", "3")
                                Text(
                                    text = "${index + 1}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSelected) LiquidAccentCyan else LiquidDurationText,
                                    modifier = Modifier.width(28.dp)
                                )

                                Column {
                                    Text(
                                        text = track.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) LiquidAccentCyan else FrostWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = track.artist,
                                        fontSize = 12.sp,
                                        color = LiquidDurationText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            IconButton(
                                onClick = { /* track options */ },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreHoriz,
                                    contentDescription = "Options",
                                    tint = FrostSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
