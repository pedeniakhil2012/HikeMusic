package com.hikemusic.app.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import com.hikemusic.app.data.lyrics.LyricLine
import com.hikemusic.app.data.lyrics.LyricsRepository
import com.hikemusic.app.data.lyrics.TrackLyrics
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import com.hikemusic.app.model.DownloadState
import com.hikemusic.app.ui.theme.PixelPlayButtonLight
import com.hikemusic.app.ui.theme.PixelPlayIconDark
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.model.AudioQualityTier
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.components.AudioQualityBottomSheet
import com.hikemusic.app.ui.components.EqualizerSheet
import com.hikemusic.app.ui.components.PlaybackSpeedBottomSheet
import com.hikemusic.app.ui.components.SpatialSettingsSheet
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidAccentSlate
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidControlIconDark
import com.hikemusic.app.ui.theme.LiquidControlPlay
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidPillElevated
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.ui.theme.rememberArtworkColors

@OptIn(ExperimentalMaterial3Api::class)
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
    queue: List<Track> = emptyList(),
    currentQuality: AudioQualityTier = AudioQualityTier.MAX_QUALITY,
    playbackSpeed: Float = 1.0f,
    isFavorite: Boolean = false,
    onToggleFavorite: () -> Unit = {},
    onQualitySelected: (AudioQualityTier) -> Unit = {},
    onSpeedSelected: (Float) -> Unit = {},
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleSpatial: () -> Unit = {},
    onUpdateSpatialSettings: (SpatialAudioSettings) -> Unit = {},
    onStartDownload: () -> Unit = {},
    onCancelDownload: () -> Unit = {},
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onSelectQueueTrack: (Track) -> Unit = {},
    onTrackSelect: ((Track, List<Track>) -> Unit)? = null,
    onOpenEqualizer: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    // Guarantee that software keyboard is dismissed and focus cleared when in player
    LaunchedEffect(Unit) {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
    }

    val colors = rememberArtworkColors(track.artworkUrl)

    var showOptionsMenu by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showSpatialSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showLyricsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showArtistSheet by remember { mutableStateOf(false) }

    // Android Back Handler: If sub-sheets are open, close them; otherwise collapse NowPlayingScreen back to home/vault!
    BackHandler(enabled = true) {
        when {
            showArtistSheet -> showArtistSheet = false
            showOptionsMenu -> showOptionsMenu = false
            showSpeedSheet -> showSpeedSheet = false
            showQualitySheet -> showQualitySheet = false
            showSpatialSheet -> showSpatialSheet = false
            showEqualizerSheet -> showEqualizerSheet = false
            showLyricsSheet -> showLyricsSheet = false
            showQueueSheet -> showQueueSheet = false
            else -> onDismiss()
        }
    }

    // Breathing artwork animation
    val infiniteTransition = rememberInfiniteTransition(label = "liquidArtworkBreathing")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )
    val currentArtworkScale = if (isPlaying) breathScale else 1.0f

    var isUserScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableStateOf(0f) }
    val effectivePosition = if (isUserScrubbing) {
        (scrubFraction * durationMs.coerceAtLeast(1L)).toLong()
    } else {
        positionMs
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas)
    ) {
        // Dynamic Ambient Backdrop Halo: Extract dominant colors with soft blurred halo (alpha = 0.25f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.dominant.copy(alpha = 0.25f),
                            colors.vibrant.copy(alpha = 0.12f),
                            LiquidCanvas,
                            LiquidCanvas
                        ),
                        radius = 1200f
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Navigation Bar: Back button, album context, and 3-dots MoreVert button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderCrisp, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = FrostWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = LiquidDurationText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (track.album.isNotBlank()) track.album.uppercase() else "HIKE MUSIC",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(AppleDynamicBlue.copy(alpha = 0.15f))
                                .border(1.dp, AppleDynamicBlue.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    showQualitySheet = true
                                }
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = currentQuality.badge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AppleDynamicBlue
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { showOptionsMenu = true },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderCrisp, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Track Options & Download",
                        tint = FrostWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 1. Full-Bleed Rounded Artwork Card (Screen 2: 28dp corner radius)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .aspectRatio(1f)
                    .scale(currentArtworkScale)
                    .clip(RoundedCornerShape(28.dp))
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(28.dp))
                    .background(LiquidSurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 2. Track Title & Artist with Loop/Queue Action Badge (Screen 2)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showLyricsSheet = true }
                ) {
                    Text(
                        text = track.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = track.artist,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = LiquidDurationText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { showArtistSheet = true }
                            .padding(vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Favorite / Liked Heart Pill Button
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (isFavorite) Color(0x28FF2D55) else LiquidPillBackground
                        )
                        .border(
                            1.dp,
                            if (isFavorite) Color(0x99FF2D55) else LiquidBorderCrisp,
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (isFavorite) "Liked" else "Like",
                        tint = if (isFavorite) Color(0xFFFF2D55) else FrostWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Download Action & Live Progress Graph Pill
                val isDownloading = downloadItem?.state == DownloadState.DOWNLOADING || downloadItem?.state == DownloadState.QUEUED
                val isDownloaded = track.isDownloaded || downloadItem?.state == DownloadState.COMPLETED
                val dlPercent = ((downloadItem?.progress ?: 0f) * 100).toInt().coerceIn(0, 100)

                if (isDownloading) {
                    // Live download progress graph ring with % and cancel button
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(AppleDynamicBlue.copy(alpha = 0.15f))
                            .border(1.dp, AppleDynamicBlue.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                progress = { (downloadItem?.progress ?: 0.1f).coerceIn(0.05f, 1f) },
                                modifier = Modifier.size(26.dp),
                                color = AppleDynamicBlue,
                                strokeWidth = 2.5.dp,
                                trackColor = AppleDynamicBlue.copy(alpha = 0.2f)
                            )
                            Text(
                                text = "$dlPercent%",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AppleDynamicBlue
                            )
                        }
                        IconButton(
                            onClick = onCancelDownload,
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancel Download",
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else if (isDownloaded) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(AppleDynamicBlue.copy(alpha = 0.18f))
                            .border(1.dp, AppleDynamicBlue.copy(alpha = 0.5f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadDone,
                            contentDescription = "Saved Offline",
                            tint = AppleDynamicBlue,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(22.dp))
                            .clickable { onStartDownload() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download Song",
                            tint = FrostWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Queue Action Badge
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(22.dp))
                        .clickable { showQueueSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QueueMusic,
                        contentDescription = "Queue",
                        tint = FrostWhite,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Apple-Style Spring Animated Interactive Scrubber Bar (6.dp -> 12.dp on touch)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {
                val currentProgress = if (durationMs > 0) {
                    (effectivePosition.toFloat() / durationMs).coerceIn(0f, 1f)
                } else 0f

                val animatedScrubberProgress by animateFloatAsState(
                    targetValue = currentProgress,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "ScrubberProgress"
                )

                val animatedScrubberHeight by animateDpAsState(
                    targetValue = if (isUserScrubbing) 12.dp else 6.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "ScrubberHeight"
                )

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                                onSeekTo((fraction * durationMs.coerceAtLeast(1L)).toLong())
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    isUserScrubbing = true
                                    scrubFraction = (offset.x / size.width).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    isUserScrubbing = false
                                    onSeekTo((scrubFraction * durationMs.coerceAtLeast(1L)).toLong())
                                },
                                onDragCancel = {
                                    isUserScrubbing = false
                                },
                                onDrag = { change, _ ->
                                    scrubFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                }
                            )
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    // Background Track Capsule (Translucent dynamic blue Color(0x26007AFF))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(animatedScrubberHeight)
                            .clip(RoundedCornerShape(animatedScrubberHeight / 2))
                            .background(Color(0x26007AFF))
                    )

                    // Active Progress Capsule (Apple Dynamic Blue #007AFF)
                    Box(
                        modifier = Modifier
                            .height(animatedScrubberHeight)
                            .width(maxWidth * animatedScrubberProgress)
                            .clip(RoundedCornerShape(animatedScrubberHeight / 2))
                            .background(Color(0xFF007AFF))
                    )

                    // Tactile Scrubber Capsule Thumb Indicator
                    Box(
                        modifier = Modifier
                            .offset(x = (maxWidth * animatedScrubberProgress - 12.dp).coerceAtLeast(0.dp))
                            .size(width = 24.dp, height = if (isUserScrubbing) 16.dp else 12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0x29000000), RoundedCornerShape(8.dp))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatMs(effectivePosition),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = LiquidDurationText
                    )
                    Text(
                        text = if (durationMs > 0L) "-${formatMs((durationMs - effectivePosition).coerceAtLeast(0L))}" else "--:--",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = LiquidDurationText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Media Control Cluster: Squircle Buttons (RoundedCornerShape 22.dp) and Main Play Button (72x72dp squircle #E2E8F0)
            val isLight = com.hikemusic.app.ui.theme.HikeTheme.colors.isLight
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shuffle Toggle (Glassy UI Pill Slab)
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (shuffleEnabled) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x550067D9), Color(0x330067D9))
                                )
                            } else if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x12000000), Color(0x06000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x22FFFFFF), Color(0x0FFFFFFF))
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (shuffleEnabled) Color(0x800067D9) else if (isLight) Color(0x1E000000) else Color(0x26FFFFFF),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) Color.White else if (isLight) com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary else Color(0xFF8E8E93),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Previous Button (Glassy Slab) - Left Player Button
                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onPreviousClick()
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x18000000), Color(0x0A000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x2E000000), Color(0x14000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                                )
                            },
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Glassy UI Prominent Blue Glass Play/Pause Slab (Resting just above page, 74dp)
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = RoundedCornerShape(26.dp),
                            spotColor = Color(0x770067D9),
                            ambientColor = Color(0x55000000)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    Color(0xFF0D7EFA),
                                    Color(0xFF0067D9)
                                )
                            )
                        )
                        .border(
                            1.2.dp,
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.55f), // Specular rim reflection
                                    Color.White.copy(alpha = 0.12f)
                                )
                            ),
                            RoundedCornerShape(26.dp)
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            onPlayPauseClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }

                // Next Button (Glassy Slab) - Right Player Button
                IconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onNextClick()
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x18000000), Color(0x0A000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x33FFFFFF), Color(0x14FFFFFF))
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x2E000000), Color(0x14000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                                )
                            },
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Repeat Toggle (Glassy UI Pill Slab)
                IconButton(
                    onClick = onToggleRepeat,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            if (repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x550067D9), Color(0x330067D9))
                                )
                            } else if (isLight) {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x12000000), Color(0x06000000))
                                )
                            } else {
                                androidx.compose.ui.graphics.Brush.verticalGradient(
                                    listOf(Color(0x22FFFFFF), Color(0x0FFFFFFF))
                                )
                            }
                        )
                        .border(
                            1.dp,
                            if (repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) Color(0x800067D9) else if (isLight) Color(0x1E000000) else Color(0x26FFFFFF),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Icon(
                        imageVector = if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) Color.White else if (isLight) com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary else Color(0xFF8E8E93),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Bottom Utility Row: Lyrics, Speed, High-Res Quality & 3D Spatial Audio Badges
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Lyrics Pill Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(20.dp))
                        .clickable { showLyricsSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "Lyrics",
                            tint = FrostSilver,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Lyrics",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 2. Playback Speed Pill Button
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (playbackSpeed != 1.0f) Color(0x33007AFF) else LiquidPillBackground)
                        .border(1.dp, if (playbackSpeed != 1.0f) Color(0xFF007AFF) else LiquidBorderCrisp, RoundedCornerShape(20.dp))
                        .clickable { showSpeedSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = "Playback Speed",
                            tint = if (playbackSpeed != 1.0f) Color(0xFF007AFF) else FrostSilver,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (playbackSpeed == 1.0f) "1.0x" else "${playbackSpeed}x",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (playbackSpeed != 1.0f) Color(0xFF007AFF) else FrostWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 3. High-Res Quality Badge Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(20.dp))
                        .clickable { showQualitySheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = "Audio Quality",
                            tint = LiquidAccentCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = currentQuality.badge,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // 4. 3D Spatial Audio Indicator Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (spatialSettings.isEnabled) LiquidAccentGlow else LiquidPillBackground)
                        .border(1.dp, if (spatialSettings.isEnabled) LiquidAccentCyan else LiquidBorderSubtle, RoundedCornerShape(20.dp))
                        .clickable { showSpatialSheet = true }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (spatialSettings.isEnabled) "3D Spatial ON" else "Dolby 3D",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (spatialSettings.isEnabled) LiquidAccentCyan else FrostSilver,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Streaming Audio Quality Bottom Sheet
        if (showQualitySheet) {
            AudioQualityBottomSheet(
                selectedTier = currentQuality,
                onTierSelected = { tier ->
                    onQualitySelected(tier)
                },
                onDismiss = { showQualitySheet = false }
            )
        }

        // Custom Playback Speed Bottom Sheet
        if (showSpeedSheet) {
            PlaybackSpeedBottomSheet(
                currentSpeed = playbackSpeed,
                onSpeedSelected = onSpeedSelected,
                onDismiss = { showSpeedSheet = false }
            )
        }

        // Full Screen Frosted Lyrics View
        if (showLyricsSheet) {
            LyricsBottomSheet(
                track = track,
                positionMs = effectivePosition,
                isPlaying = isPlaying,
                onSeekTo = onSeekTo,
                onDismiss = { showLyricsSheet = false }
            )
        }

        // Queue Sheet
        if (showQueueSheet) {
            QueueBottomSheet(
                currentTrack = track,
                queue = queue,
                onSelectTrack = { trk ->
                    onSelectQueueTrack(trk)
                    showQueueSheet = false
                },
                onDismiss = { showQueueSheet = false }
            )
        }

        // Now Playing Options & Actions Bottom Sheet (Top-Right 3-Dots MoreVert)
        if (showOptionsMenu) {
            NowPlayingOptionsBottomSheet(
                track = track,
                downloadItem = downloadItem,
                currentQuality = currentQuality,
                playbackSpeed = playbackSpeed,
                onViewArtist = {
                    showOptionsMenu = false
                    showArtistSheet = true
                },
                onStartDownload = {
                    onStartDownload()
                    showOptionsMenu = false
                },
                onCancelDownload = {
                    onCancelDownload()
                    showOptionsMenu = false
                },
                onOpenQuality = {
                    showOptionsMenu = false
                    keyboardController?.hide()
                    focusManager.clearFocus(force = true)
                    showQualitySheet = true
                },
                onOpenSpeed = {
                    showOptionsMenu = false
                    showSpeedSheet = true
                },
                onOpenEqualizer = {
                    showOptionsMenu = false
                    showEqualizerSheet = true
                    onOpenEqualizer()
                },
                onShare = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Listen to ${track.title} on HikeMusic")
                        putExtra(Intent.EXTRA_TEXT, "Listen to \"${track.title}\" by ${track.artist} on HikeMusic: https://youtu.be/${track.id}")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Track"))
                    showOptionsMenu = false
                },
                onAddToPlaylist = {
                    showOptionsMenu = false
                    onAddToPlaylist()
                },
                onDismiss = { showOptionsMenu = false }
            )
        }

        // Artist Details & Releases Bottom Sheet
        if (showArtistSheet) {
            ArtistDetailBottomSheet(
                artistName = track.artist,
                currentTrackId = track.id,
                onTrackSelect = { trk, q ->
                    if (onTrackSelect != null) {
                        onTrackSelect(trk, q)
                    } else {
                        onSelectQueueTrack(trk)
                    }
                    showArtistSheet = false
                },
                onStartDownload = { artistTrack ->
                    com.hikemusic.app.HikeMusicApplication.instance.downloadManager.startDownload(artistTrack)
                },
                onDismiss = { showArtistSheet = false }
            )
        }

        // 3D Spatial Audio Settings Modal
        if (showSpatialSheet) {
            SpatialSettingsSheet(
                settings = spatialSettings,
                onSettingsChanged = onUpdateSpatialSettings,
                onDismiss = { showSpatialSheet = false }
            )
        }

        // Hardware Equalizer & DSP Bottom Sheet
        if (showEqualizerSheet) {
            EqualizerSheet(
                onDismiss = { showEqualizerSheet = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsBottomSheet(
    track: Track,
    positionMs: Long,
    isPlaying: Boolean,
    onSeekTo: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var trackLyrics by remember(track.id) { mutableStateOf<TrackLyrics?>(null) }
    var isLoadingLyrics by remember(track.id) { mutableStateOf(true) }
    var loadAttempt by remember(track.id) { mutableStateOf(0) }

    LaunchedEffect(track.id, loadAttempt) {
        isLoadingLyrics = true
        val repo = LyricsRepository.getInstance(context)
        val fetched = repo.getLyrics(track)
        trackLyrics = fetched
        isLoadingLyrics = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas.copy(alpha = 0.98f),
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header Row: Track Info + Synced Badge + Close Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Lyrics",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        if (trackLyrics?.isSynced == true) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AppleDynamicBlue.copy(alpha = 0.25f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "SYNCED",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AppleDynamicBlue,
                                    letterSpacing = 0.5.sp
                                )
                            }
                        }
                    }
                    Text(
                        text = "${track.title} • ${track.artist}",
                        fontSize = 12.sp,
                        color = LiquidDurationText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = FrostSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            when {
                isLoadingLyrics -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = AppleDynamicBlue,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Finding & Syncing Lyrics...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FrostWhite
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Connecting with LRCLIB & Offline Cache",
                                fontSize = 12.sp,
                                color = LiquidDurationText
                            )
                        }
                    }
                }
                trackLyrics == null || (trackLyrics!!.lines.isEmpty() && trackLyrics!!.plainLyrics.isNullOrBlank()) -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = LiquidDurationText,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No Lyrics Available",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Couldn't locate synced lyrics for '${track.title}'.",
                                fontSize = 12.sp,
                                color = LiquidDurationText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AppleDynamicBlue)
                                    .clickable { loadAttempt++ }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "Retry Search",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                trackLyrics!!.isSynced && trackLyrics!!.lines.isNotEmpty() -> {
                    val lines = trackLyrics!!.lines
                    val activeIndex = lines.indexOfLast { it.timestampMs <= positionMs }.coerceAtLeast(0)
                    val listState = rememberLazyListState()

                    LaunchedEffect(activeIndex) {
                        if (activeIndex in lines.indices) {
                            listState.animateScrollToItem(index = activeIndex, scrollOffset = -220)
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        itemsIndexed(lines, key = { idx, line -> "${line.timestampMs}_$idx" }) { index, line ->
                            val isActive = index == activeIndex
                            val animatedColor by animateColorAsState(
                                targetValue = if (isActive) FrostWhite else LiquidDurationText.copy(alpha = 0.4f),
                                label = "lyric_color"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isActive) Color(0x26007AFF) else Color.Transparent
                                    )
                                    .clickable { onSeekTo(line.timestampMs) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = line.text,
                                    fontSize = if (isActive) 22.sp else 17.sp,
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = animatedColor,
                                    lineHeight = if (isActive) 30.sp else 24.sp
                                )
                            }
                        }
                    }
                }
                else -> {
                    // Plain text lyrics
                    val plain = trackLyrics!!.plainLyrics.orEmpty()
                    val plainLines = plain.lines()
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(plainLines) { _, line ->
                            Text(
                                text = line,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = FrostWhite,
                                lineHeight = 24.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QueueBottomSheet(
    currentTrack: Track,
    queue: List<Track>,
    onSelectTrack: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas.copy(alpha = 0.98f),
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Playing Next",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = FrostWhite
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = FrostSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "NOW PLAYING",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = LiquidDurationText
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = currentTrack.artworkUrl,
                    contentDescription = currentTrack.title,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = currentTrack.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = currentTrack.artist,
                        fontSize = 12.sp,
                        color = LiquidDurationText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = currentTrack.durationFormatted,
                    fontSize = 11.sp,
                    color = LiquidDurationText
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "COMING UP",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = LiquidDurationText
            )
            Spacer(modifier = Modifier.height(8.dp))

            val upNext = queue.filter { it.id != currentTrack.id }

            if (upNext.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "End of queue. Search or add more songs!",
                        fontSize = 13.sp,
                        color = LiquidDurationText
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(upNext) { _, trk ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(LiquidPillBackground)
                                .clickable { onSelectTrack(trk) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AsyncImage(
                                model = trk.artworkUrl,
                                contentDescription = trk.title,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trk.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FrostWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = trk.artist,
                                    fontSize = 11.sp,
                                    color = LiquidDurationText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Options",
                                tint = LiquidDurationText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingOptionsBottomSheet(
    track: Track,
    downloadItem: DownloadItem?,
    currentQuality: AudioQualityTier,
    playbackSpeed: Float = 1.0f,
    onViewArtist: () -> Unit = {},
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit = {},
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit = {},
    onOpenEqualizer: () -> Unit,
    onShare: () -> Unit,
    onAddToPlaylist: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDownloaded = downloadItem?.state == DownloadState.COMPLETED || track.isDownloaded
    val isDownloading = downloadItem?.state == DownloadState.DOWNLOADING || downloadItem?.state == DownloadState.QUEUED

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas.copy(alpha = 0.98f),
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header: Track thumbnail & title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        fontSize = 13.sp,
                        color = LiquidDurationText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = FrostSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action 1: Download / Cancel Download
            if (isDownloading) {
                val dlPercent = ((downloadItem?.progress ?: 0f) * 100).toInt().coerceIn(0, 100)
                NowPlayingOptionRow(
                    icon = Icons.Rounded.Close,
                    title = "Cancel Download ($dlPercent%)",
                    subtitle = "Tap to cancel active background download and delete temporary file",
                    iconTint = Color(0xFFEF4444),
                    onClick = onCancelDownload
                )
            } else {
                NowPlayingOptionRow(
                    icon = if (isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                    title = if (isDownloaded) "Downloaded in Vault" else "Download Song",
                    subtitle = if (isDownloaded) "Available offline in HikeDownloads/" else "Save high quality audio to offline storage",
                    iconTint = if (isDownloaded) AppleDynamicBlue else FrostWhite,
                    onClick = onStartDownload
                )
            }

            // Action 2: View Artist
            NowPlayingOptionRow(
                icon = Icons.Rounded.Person,
                title = "View Artist",
                subtitle = "Browse releases and tracks by ${track.artist}",
                iconTint = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                onClick = onViewArtist
            )

            // Action 3: Add to Playlist
            NowPlayingOptionRow(
                icon = Icons.Rounded.PlaylistAdd,
                title = "Add to Playlist",
                subtitle = "Save to your custom personal playlists",
                iconTint = FrostWhite,
                onClick = {
                    onDismiss()
                    onAddToPlaylist()
                }
            )

            // Action 4: Audio Quality Info
            NowPlayingOptionRow(
                icon = Icons.Rounded.HighQuality,
                title = "Audio Quality Info",
                subtitle = "${currentQuality.badge} • ${track.audioFormat.ifBlank { "Direct Hi-Res Stream" }}",
                iconTint = LiquidAccentCyan,
                onClick = onOpenQuality
            )

            // Action 4b: Custom Playback Speed
            NowPlayingOptionRow(
                icon = Icons.Rounded.Speed,
                title = "Playback Speed (${if (playbackSpeed == 1.0f) "1.0x Normal" else "${playbackSpeed}x"})",
                subtitle = "Adjust audio tempo from 0.25x to 2.50x without pitch distortion",
                iconTint = Color(0xFF007AFF),
                onClick = onOpenSpeed
            )

            // Action 5: Audio Equalizer & 3D DSP
            NowPlayingOptionRow(
                icon = Icons.Rounded.Equalizer,
                title = "Hardware Equalizer & DSP",
                subtitle = "5-band frequency equalizer, Bass Boost & 3D Spatial audio",
                iconTint = AppleDynamicBlue,
                onClick = onOpenEqualizer
            )

            // Action 6: Share Track
            NowPlayingOptionRow(
                icon = Icons.Rounded.Share,
                title = "Share Track",
                subtitle = "Share song link with friends",
                iconTint = FrostWhite,
                onClick = onShare
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistDetailBottomSheet(
    artistName: String,
    currentTrackId: String?,
    onTrackSelect: (Track, List<Track>) -> Unit,
    onStartDownload: (Track) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { com.hikemusic.app.data.repository.MusicRepository.getInstance(context) }
    var artistTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(artistName) {
        isLoading = true
        artistTracks = try {
            repository.searchTracks(artistName)
        } catch (_: Exception) {
            emptyList()
        }
        isLoading = false
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = com.hikemusic.app.ui.theme.HikeTheme.colors.canvasElevated,
        scrimColor = Color(0xB3000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Artist Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0067D9), Color(0xFF5856D6))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = artistName.firstOrNull()?.uppercase() ?: "A",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = artistName,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isLoading) "Loading artist songs..." else "${artistTracks.size} songs found",
                            fontSize = 12.sp,
                            color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(com.hikemusic.app.ui.theme.HikeTheme.colors.cardBackground)
                        .border(1.dp, com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action: Play All Button
            if (artistTracks.isNotEmpty()) {
                Button(
                    onClick = {
                        onTrackSelect(artistTracks.first(), artistTracks)
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0067D9),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Play All Songs (${artistTracks.size})", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Artist Songs List
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF0067D9),
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            } else if (artistTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No songs found for $artistName",
                        color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(artistTracks) { index, trk ->
                        val isCurrent = currentTrackId == trk.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isCurrent) {
                                        if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x180067D9) else Color(0x330067D9)
                                    } else {
                                        com.hikemusic.app.ui.theme.HikeTheme.colors.cardBackground
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (isCurrent) Color(0xFF0067D9) else com.hikemusic.app.ui.theme.HikeTheme.colors.cardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    onTrackSelect(trk, artistTracks)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${index + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) Color(0xFF0067D9) else com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                                modifier = Modifier.width(24.dp)
                            )

                            AsyncImage(
                                model = trk.artworkUrl,
                                contentDescription = trk.title,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = trk.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCurrent) Color(0xFF0067D9) else com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = trk.album.ifBlank { trk.artist },
                                    fontSize = 11.sp,
                                    color = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { onStartDownload(trk) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download",
                                    tint = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary,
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

@Composable
private fun NowPlayingOptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(LiquidPillBackground)
                .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = FrostWhite
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = LiquidDurationText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
