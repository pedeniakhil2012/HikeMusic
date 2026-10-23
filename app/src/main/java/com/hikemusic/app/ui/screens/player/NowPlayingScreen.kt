package com.hikemusic.app.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.components.DownloadStateButton
import com.hikemusic.app.ui.components.SpatialAudioBadge
import com.hikemusic.app.ui.components.SpatialAudioVisualizer
import com.hikemusic.app.ui.components.SpatialSettingsSheet
import com.hikemusic.app.ui.theme.FrostIce
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorder
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.GlassSurfaceElevated
import com.hikemusic.app.ui.theme.ObsidianBase
import com.hikemusic.app.ui.theme.ObsidianCard
import com.hikemusic.app.ui.theme.ObsidianElevated
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.ui.theme.rememberArtworkColors

@Composable
fun NowPlayingScreen(
    track: Track,
    isPlaying: Boolean,
    isBuffering: Boolean,
    positionMs: Long,
    durationMs: Long,
    spatialSettings: SpatialAudioSettings,
    downloadItem: DownloadItem?,
    shuffleEnabled: Boolean,
    repeatMode: Int,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleSpatial: () -> Unit,
    onUpdateSpatialSettings: (SpatialAudioSettings) -> Unit,
    onStartDownload: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val colors = rememberArtworkColors(track.artworkUrl)
    var showSpatialSheet by remember { mutableStateOf(false) }

    // Subtle breathing animation synced to playback
    val infiniteTransition = rememberInfiniteTransition(label = "artworkBreathing")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val currentScale = if (isPlaying) breathScale else 1.0f

    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableStateOf(0f) }

    val effectivePosition = if (isUserScrubbing) scrubPosition.toLong() else positionMs

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        // Diffused ambient aura behind artwork (subtle low opacity - LastWave aesthetic)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.dominant.copy(alpha = if (spatialSettings.isEnabled) 0.22f else 0.12f),
                            colors.vibrant.copy(alpha = 0.08f),
                            ObsidianBase,
                            ObsidianBase
                        ),
                        radius = 1100f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(GlassSurface)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse Player",
                        tint = FrostWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "NOW PLAYING",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp,
                        color = TextMuted
                    )
                    Text(
                        text = if (track.isDownloaded) "Offline Vault Master" else track.audioFormat,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostSilver
                    )
                }

                DownloadStateButton(
                    downloadItem = downloadItem,
                    isTrackDownloaded = track.isDownloaded,
                    onStartDownload = onStartDownload,
                    size = 38.dp
                )
            }

            // High-Resolution Artwork with Specular Glass Stroke & Halo
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .scale(currentScale),
                contentAlignment = Alignment.Center
            ) {
                // Subtle diffuse aura
                Box(
                    modifier = Modifier
                        .size(276.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Color(0x18FFFFFF))
                )

                // Main Cover
                Box(
                    modifier = Modifier
                        .size(266.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
                        .background(ObsidianElevated)
                ) {
                    AsyncImage(
                        model = track.artworkUrl,
                        contentDescription = track.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // One-Tap 3D Spatial Audio Button
            SpatialAudioBadge(
                settings = spatialSettings,
                onToggle = {
                    onToggleSpatial()
                    showSpatialSheet = true
                },
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Dynamic Soundstage Visualizer
            SpatialAudioVisualizer(
                settings = spatialSettings,
                isPlaying = isPlaying,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            )

            // Track Title & Artist
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = track.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    fontSize = 14.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Scrub Bar with Timestamps
            Column(modifier = Modifier.fillMaxWidth()) {
                Slider(
                    value = effectivePosition.toFloat(),
                    onValueChange = {
                        isUserScrubbing = true
                        scrubPosition = it
                    },
                    onValueChangeFinished = {
                        isUserScrubbing = false
                        onSeekTo(scrubPosition.toLong())
                    },
                    valueRange = 0f..(durationMs.toFloat().coerceAtLeast(1f)),
                    colors = SliderDefaults.colors(
                        thumbColor = FrostWhite,
                        activeTrackColor = FrostWhite,
                        inactiveTrackColor = Color(0x28FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(effectivePosition),
                        fontSize = 11.sp,
                        color = FrostSilver
                    )
                    Text(
                        text = "-${formatMs((durationMs - effectivePosition).coerceAtLeast(0L))}",
                        fontSize = 11.sp,
                        color = FrostSilver
                    )
                }
            }

            // Audiophile Playback Controls (Shuffle, Prev, Play/Pause, Next, Repeat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) FrostWhite else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPreviousClick()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        tint = FrostWhite,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Center Play/Pause Capsule
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x38FFFFFF),
                                    Color(0x1AFFFFFF)
                                )
                            )
                        )
                        .border(1.5.dp, GlassBorder, CircleShape)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onPlayPauseClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = FrostWhite,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = FrostWhite,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onNextClick()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        tint = FrostWhite,
                        modifier = Modifier.size(32.dp)
                    )
                }

                IconButton(onClick = onToggleRepeat) {
                    Icon(
                        imageVector = if (repeatMode == 1) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode > 0) FrostWhite else TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Spatial Audio Settings Sheet
        if (showSpatialSheet) {
            SpatialSettingsSheet(
                settings = spatialSettings,
                onSettingsChanged = { updated ->
                    onUpdateSpatialSettings(updated)
                },
                onDismiss = { showSpatialSheet = false }
            )
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}
