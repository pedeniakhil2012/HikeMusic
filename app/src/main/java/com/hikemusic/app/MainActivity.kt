package com.hikemusic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.model.AudioQualityTier
import com.hikemusic.app.model.DownloadState
import com.hikemusic.app.model.Track
import androidx.compose.ui.platform.LocalContext
import com.hikemusic.app.ui.components.AddToPlaylistBottomSheet
import com.hikemusic.app.ui.components.CreatePlaylistBottomSheet
import com.hikemusic.app.ui.components.DownloadProgressBanner
import com.hikemusic.app.ui.components.DraggableDownloadOverlay
import com.hikemusic.app.ui.components.EqualizerSheet
import com.hikemusic.app.ui.components.MiniPlayerBar
import com.hikemusic.app.ui.components.SpatialSettingsSheet
import com.hikemusic.app.ui.components.UserProfileBottomSheet
import com.hikemusic.app.ui.navigation.Screen
import com.hikemusic.app.ui.screens.home.HomeScreen
import com.hikemusic.app.ui.screens.onboarding.OnboardingPreferences
import com.hikemusic.app.ui.screens.onboarding.OnboardingScreen
import com.hikemusic.app.ui.screens.player.NowPlayingScreen
import com.hikemusic.app.ui.screens.settings.SettingsScreen
import com.hikemusic.app.ui.screens.vault.VaultScreen
import com.hikemusic.app.ui.theme.EmeraldBorderFrosted
import com.hikemusic.app.ui.theme.EmeraldDockBackdrop
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.HikeMusicTheme
import com.hikemusic.app.ui.theme.HikeTheme
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.util.debouncedClickable
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* granted -> noop */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val app = HikeMusicApplication.instance
            val playerManager = app.playerManager
            val repository = app.repository
            val authRepository = app.authRepository
            val downloadManager = app.downloadManager
            val networkMonitor = app.networkMonitor
            val context = LocalContext.current

            var showOnboarding by remember {
                mutableStateOf(!OnboardingPreferences.hasCompletedOnboarding(context))
            }
            var themeMode by remember {
                mutableStateOf(com.hikemusic.app.util.ThemePreferences.getTheme(context))
            }
            var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
            var isPlayerExpanded by remember { mutableStateOf(false) }
            var showSpatialConfigSheet by remember { mutableStateOf(false) }
            var showEqualizerSheet by remember { mutableStateOf(false) }
            var showAccountSheet by remember { mutableStateOf(false) }
            var showCreateSheet by remember { mutableStateOf(false) }
            var trackToAddToPlaylist by remember { mutableStateOf<Track?>(null) }
            var selectedAudioQuality by remember {
                mutableStateOf<AudioQualityTier>(com.hikemusic.app.util.AudioQualityPreferences.getQualityTier(context))
            }

            LaunchedEffect(selectedAudioQuality) {
                playerManager.setAudioQualityTier(selectedAudioQuality)
            }

            // Root Android Back Handler: Handles sheets, NowPlaying collapse, tab navigation back to Home, and graceful backgrounding
            BackHandler(enabled = true) {
                when {
                    trackToAddToPlaylist != null -> trackToAddToPlaylist = null
                    showSpatialConfigSheet -> showSpatialConfigSheet = false
                    showEqualizerSheet -> showEqualizerSheet = false
                    showAccountSheet -> showAccountSheet = false
                    showCreateSheet -> showCreateSheet = false
                    isPlayerExpanded -> isPlayerExpanded = false
                    currentScreen != Screen.Home -> currentScreen = Screen.Home
                    else -> {
                        // Smoothly minimize app so music continues playing uninterrupted
                        moveTaskToBack(true)
                    }
                }
            }

            val userSession by authRepository.session.collectAsState()
            val currentTrack by playerManager.currentTrack.collectAsState()
            val isPlaying by playerManager.isPlaying.collectAsState()
            val isBuffering by playerManager.isBuffering.collectAsState()
            val positionMs by playerManager.playbackPosition.collectAsState()
            val durationMs by playerManager.duration.collectAsState()
            val spatialSettings by playerManager.spatialSettings.collectAsState()
            val shuffleMode by playerManager.shuffleMode.collectAsState()
            val repeatMode by playerManager.repeatMode.collectAsState()
            val playbackSpeed by playerManager.playbackSpeed.collectAsState()
            val queue by playerManager.playbackQueue.collectAsState()
            val downloadStates by downloadManager.downloadStates.collectAsState()
            val favoriteTracks by repository.getFavoriteTracksFlow().collectAsState(initial = emptyList())
            val isCurrentFavorite = currentTrack != null && favoriteTracks.any { it.id == currentTrack!!.id }

            val scope = rememberCoroutineScope()

            fun handleTrackSelection(track: Track, newQueue: List<Track>) {
                if (track.id == currentTrack?.id && isPlaying) {
                    isPlayerExpanded = true
                    return
                }
                if (newQueue.size == 1) {
                    playerManager.loadAndPlayExactTrack(track)
                } else {
                    playerManager.playTrack(track, newQueue)
                }
                isPlayerExpanded = true
                scope.launch {
                    repository.recordTrackPlayed(track)
                    repository.savePlaybackState(
                        currentTrack = track,
                        positionMs = 0L,
                        queue = newQueue,
                        spatialSettings = playerManager.spatialSettings.value
                    )
                }
            }

            HikeMusicTheme(themeMode = themeMode) {
                if (showOnboarding) {
                    OnboardingScreen(
                        onFinish = { showOnboarding = false }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(HikeTheme.colors.canvas)
                    ) {
                        // Main screen content layer (full-screen, glides underneath bottom bar)
                        Box(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            AnimatedContent(
                                targetState = currentScreen,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(220, easing = FastOutSlowInEasing))
                                        .togetherWith(fadeOut(animationSpec = tween(160, easing = FastOutSlowInEasing)))
                                },
                                label = "ScreenTransition",
                                modifier = Modifier.fillMaxSize()
                            ) { targetScreen ->
                                when (targetScreen) {
                                    Screen.Home -> {
                                        HomeScreen(
                                            repository = repository,
                                            userSession = userSession,
                                            downloadManager = downloadManager,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            spatialSettings = spatialSettings,
                                            downloadStates = downloadStates,
                                            networkMonitor = networkMonitor,
                                            initialSearchFocus = false,
                                            onTrackSelect = { trk, q -> handleTrackSelection(trk, q) },
                                            onOpenAccount = { showAccountSheet = true },
                                            onOpenSpatialSheet = { showSpatialConfigSheet = true },
                                            onAddToPlaylist = { trackToAddToPlaylist = it },
                                            onOpenSearch = { currentScreen = Screen.Search }
                                        )
                                    }
                                    Screen.Search -> {
                                        HomeScreen(
                                            repository = repository,
                                            userSession = userSession,
                                            downloadManager = downloadManager,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            spatialSettings = spatialSettings,
                                            downloadStates = downloadStates,
                                            networkMonitor = networkMonitor,
                                            initialSearchFocus = true,
                                            onTrackSelect = { trk, q -> handleTrackSelection(trk, q) },
                                            onOpenAccount = { showAccountSheet = true },
                                            onOpenSpatialSheet = { showSpatialConfigSheet = true },
                                            onAddToPlaylist = { trackToAddToPlaylist = it },
                                            onOpenSearch = { /* already on search */ }
                                        )
                                    }
                                    Screen.Stats -> {
                                        com.hikemusic.app.ui.screens.stats.StatsScreen(
                                            statsManager = com.hikemusic.app.stats.UserStatsManager.getInstance(context)
                                        )
                                    }
                                    Screen.Browse, Screen.Favorites, Screen.Library, Screen.Vault -> {
                                        VaultScreen(
                                            repository = repository,
                                            downloadManager = downloadManager,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            downloadStates = downloadStates,
                                            networkMonitor = networkMonitor,
                                            onTrackSelect = { trk, q -> handleTrackSelection(trk, q) }
                                        )
                                    }
                                    Screen.Profile, Screen.Settings -> {
                                        val storageBytes = downloadManager.getTotalOfflineBytes()
                                        val storageMb = "%.1f MB".format(storageBytes.toFloat() / (1024 * 1024))
                                        SettingsScreen(
                                            currentTheme = themeMode,
                                            onThemeChanged = { mode ->
                                                themeMode = mode
                                                com.hikemusic.app.util.ThemePreferences.setTheme(context, mode)
                                            },
                                            spatialSettings = spatialSettings,
                                            onUpdateSpatialSettings = { playerManager.updateSpatialSettings(it) },
                                            userSession = userSession,
                                            authRepository = authRepository,
                                            selectedQuality = selectedAudioQuality,
                                            onQualitySelected = { tier ->
                                                selectedAudioQuality = tier
                                                com.hikemusic.app.util.AudioQualityPreferences.setQualityTier(context, tier)
                                                playerManager.setAudioQualityTier(tier)
                                            },
                                            totalStorageMb = storageMb,
                                            onClearStorage = { downloadManager.clearAllOfflineStorage() },
                                            onOpenConnectYouTube = { showAccountSheet = true },
                                            networkMonitor = networkMonitor,
                                            onReplayOnboarding = { showOnboarding = true }
                                        )
                                    }
                                    else -> {
                                        HomeScreen(
                                            repository = repository,
                                            userSession = userSession,
                                            downloadManager = downloadManager,
                                            currentTrack = currentTrack,
                                            isPlaying = isPlaying,
                                            spatialSettings = spatialSettings,
                                            downloadStates = downloadStates,
                                            networkMonitor = networkMonitor,
                                            initialSearchFocus = false,
                                            onTrackSelect = { trk, q -> handleTrackSelection(trk, q) },
                                            onOpenAccount = { showAccountSheet = true },
                                            onOpenSpatialSheet = { showSpatialConfigSheet = true }
                                        )
                                    }
                                }
                            }
                        }

                        // Floating Island Overlay (Banner + MiniPlayer + Floating Island Dock)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            // Floating Glass Download Progress Banner (active downloads)
                            DownloadProgressBanner(
                                downloadStates = downloadStates,
                                onOpenVault = { currentScreen = Screen.Vault },
                                onCancelDownload = { trackId -> downloadManager.cancelDownload(trackId) }
                            )

                            // Floating Glass Mini Player docked directly above bottom nav dock
                            MiniPlayerBar(
                                track = currentTrack,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                spatialSettings = spatialSettings,
                                isFavorite = isCurrentFavorite,
                                onToggleFavorite = {
                                    currentTrack?.let { trk ->
                                        scope.launch { repository.toggleFavorite(trk) }
                                    }
                                },
                                onPlayPauseClick = { playerManager.togglePlayPause() },
                                onNextClick = { playerManager.next() },
                                onExpandClick = { isPlayerExpanded = true }
                            )

                            // Section 2.B: Floating Island Dock (docked near bottom center, 36dp corner radius)
                            FloatingIslandBottomNavigation(
                                currentScreen = currentScreen,
                                onScreenSelected = { currentScreen = it }
                            )
                        }

                    // Full Immersive Now Playing Overlay (Section 2.A specifications)
                    AnimatedVisibility(
                        visible = isPlayerExpanded && currentTrack != null,
                        enter = slideInVertically(initialOffsetY = { it }),
                        exit = slideOutVertically(targetOffsetY = { it }),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        currentTrack?.let { trk ->
                            NowPlayingScreen(
                                track = trk,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                positionMs = positionMs,
                                durationMs = durationMs,
                                spatialSettings = spatialSettings,
                                isFavorite = isCurrentFavorite,
                                onToggleFavorite = {
                                    scope.launch { repository.toggleFavorite(trk) }
                                },
                                downloadItem = downloadStates[trk.id],
                                shuffleEnabled = shuffleMode,
                                repeatMode = repeatMode,
                                playbackSpeed = playbackSpeed,
                                queue = queue,
                                currentQuality = selectedAudioQuality,
                                onQualitySelected = { tier ->
                                    selectedAudioQuality = tier
                                    com.hikemusic.app.util.AudioQualityPreferences.setQualityTier(context, tier)
                                    playerManager.setAudioQualityTier(tier)
                                },
                                onSpeedSelected = { playerManager.setPlaybackSpeed(it) },
                                onPlayPauseClick = { playerManager.togglePlayPause() },
                                onNextClick = { playerManager.next() },
                                onPreviousClick = { playerManager.previous() },
                                onSeekTo = { playerManager.seekTo(it) },
                                onToggleSpatial = { playerManager.toggleSpatialAudio() },
                                onUpdateSpatialSettings = { playerManager.updateSpatialSettings(it) },
                                onStartDownload = { downloadManager.startDownload(trk) },
                                onCancelDownload = { downloadManager.cancelDownload(trk.id) },
                                onToggleShuffle = { playerManager.toggleShuffle() },
                                onToggleRepeat = { playerManager.toggleRepeat() },
                                onSelectQueueTrack = { nextTrk -> handleTrackSelection(nextTrk, queue) },
                                onTrackSelect = { selectedTrack, artistQueue -> handleTrackSelection(selectedTrack, artistQueue) },
                                onOpenEqualizer = { showEqualizerSheet = true },
                                onAddToPlaylist = { trackToAddToPlaylist = trk },
                                onDismiss = { isPlayerExpanded = false }
                            )
                        }
                    }

                    // Add to Playlist Bottom Sheet (Modal for selected track)
                    if (trackToAddToPlaylist != null) {
                        AddToPlaylistBottomSheet(
                            track = trackToAddToPlaylist!!,
                            repository = repository,
                            onDismiss = { trackToAddToPlaylist = null }
                        )
                    }

                    // 3D Spatial Audio Settings Modal
                    if (showSpatialConfigSheet) {
                        SpatialSettingsSheet(
                            settings = spatialSettings,
                            onSettingsChanged = { playerManager.updateSpatialSettings(it) },
                            onDismiss = { showSpatialConfigSheet = false }
                        )
                    }

                    // Hardware Audio Equalizer & DSP Modal
                    if (showEqualizerSheet) {
                        EqualizerSheet(
                            onDismiss = { showEqualizerSheet = false }
                        )
                    }

                    // Section 3: Hike Account Profile Modal (TiDB)
                    if (showAccountSheet) {
                        UserProfileBottomSheet(
                            session = userSession,
                            authRepository = authRepository,
                            onReplayOnboarding = { showOnboarding = true },
                            onDismiss = { showAccountSheet = false }
                        )
                    }

                    // Create / Add Playlist Bottom Sheet
                    if (showCreateSheet) {
                        CreatePlaylistBottomSheet(
                            repository = repository,
                            onPlaylistCreated = { pl ->
                                currentScreen = Screen.Library
                                if (pl.tracks.isNotEmpty()) {
                                    handleTrackSelection(pl.tracks.first(), pl.tracks)
                                }
                            },
                            onDismiss = { showCreateSheet = false }
                        )
                    }

                    // Floating Draggable Download Overlay (Visual circular progress graph indicator)
                    val activeDownloads = downloadStates.values.filter {
                        it.state == DownloadState.DOWNLOADING || it.state == DownloadState.QUEUED
                    }
                    val latestProgressPercent = activeDownloads.firstOrNull()?.let { (it.progress * 100).toInt() } ?: 0

                    DraggableDownloadOverlay(
                        activeDownloadsCount = activeDownloads.size,
                        latestProgressPercent = latestProgressPercent,
                        onOpenDownloads = {
                            currentScreen = Screen.Vault
                            isPlayerExpanded = false
                        }
                    )
                }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        val app = HikeMusicApplication.instance
        val pm = app.playerManager
        app.applicationContext?.let {
            val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
            scope.launch {
                app.repository.savePlaybackState(
                    currentTrack = pm.currentTrack.value,
                    positionMs = pm.playbackPosition.value,
                    queue = pm.playbackQueue.value,
                    spatialSettings = pm.spatialSettings.value
                )
            }
        }
    }
}

/**
 * Section 2.B: Floating Island Bottom Navigation (Apple Light-Mode Liquid Glass)
 * - Translucent floating pill anchored above bottom edge (margin = 16.dp, corner radius = 36.dp)
 * - Background: Color.White.copy(alpha = 0.75f) with 1.dp frosted white border (Color.White.copy(alpha = 0.85f))
 * - Active tab wraps inside an animated spring-expanding pill indicator (Color(0x1A007AFF))
 */
@Composable
fun FloatingIslandBottomNavigation(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit
) {
    val items = listOf(Screen.Home, Screen.Search, Screen.Stats, Screen.Vault, Screen.Settings)

    // Outer transparent container
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp)
            .padding(bottom = 10.dp)
    ) {
        // Floating Glass Dock (Glassy UI Shelf, 32dp corner radius)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 18.dp,
                    shape = com.hikemusic.app.ui.theme.DockShape,
                    spotColor = if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x330067D9) else Color(0x550067D9),
                    ambientColor = if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x18000000) else Color(0x66000000)
                )
                .clip(com.hikemusic.app.ui.theme.DockShape)
                .background(
                    Brush.verticalGradient(
                        colors = com.hikemusic.app.ui.theme.HikeTheme.colors.dockGradient
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = com.hikemusic.app.ui.theme.HikeTheme.colors.dockBorder
                    ),
                    shape = com.hikemusic.app.ui.theme.DockShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { screen ->
                    val isSelected = when (screen) {
                        Screen.Home -> currentScreen == Screen.Home
                        Screen.Search -> currentScreen == Screen.Search
                        Screen.Stats -> currentScreen == Screen.Stats
                        Screen.Vault, Screen.Favorites, Screen.Browse ->
                            currentScreen == Screen.Vault || currentScreen == Screen.Favorites || currentScreen == Screen.Library || currentScreen == Screen.Browse
                        Screen.Settings, Screen.Profile ->
                            currentScreen == Screen.Settings || currentScreen == Screen.Profile
                        else -> currentScreen == screen
                    }

                    // Apple Spring Physics on Pill Padding & Icon Scale
                    val animatedPadding by animateDpAsState(
                        targetValue = if (isSelected) 10.dp else 6.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "TabPadding"
                    )

                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "IconScale"
                    )

                    // Glassy UI Dock Button with Blue Tinted Glass on Selection
                    Box(
                        modifier = Modifier
                            .height(46.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (isSelected) {
                                    Brush.horizontalGradient(
                                        listOf(
                                            if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x280067D9) else Color(0x4D0067D9),
                                            if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x180067D9) else Color(0x330067D9)
                                        )
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Transparent)
                                    )
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) {
                                    if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) Color(0x660067D9) else Color(0x800067D9)
                                } else Color.Transparent,
                                shape = RoundedCornerShape(24.dp)
                            )
                            .debouncedClickable(intervalMs = 300L) {
                                onScreenSelected(screen)
                            }
                            .padding(horizontal = animatedPadding, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                tint = if (isSelected) {
                                    if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) com.hikemusic.app.ui.theme.GlassyProminentBlue else Color.White
                                } else com.hikemusic.app.ui.theme.HikeTheme.colors.textTertiary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .scale(iconScale)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = screen.title,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (com.hikemusic.app.ui.theme.HikeTheme.colors.isLight) com.hikemusic.app.ui.theme.GlassyProminentBlue else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
