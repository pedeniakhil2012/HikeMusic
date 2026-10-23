package com.hikemusic.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.components.ConnectYouTubeSheet
import com.hikemusic.app.ui.components.MiniPlayerBar
import com.hikemusic.app.ui.components.SpatialSettingsSheet
import com.hikemusic.app.ui.navigation.Screen
import com.hikemusic.app.ui.screens.home.HomeScreen
import com.hikemusic.app.ui.screens.player.NowPlayingScreen
import com.hikemusic.app.ui.screens.settings.SettingsScreen
import com.hikemusic.app.ui.screens.vault.VaultScreen
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorder
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.GlassSurfaceElevated
import com.hikemusic.app.ui.theme.HikeMusicTheme
import com.hikemusic.app.ui.theme.ObsidianBase
import com.hikemusic.app.ui.theme.ObsidianCard
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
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
            val downloadManager = app.downloadManager

            var themeMode by remember { mutableStateOf(AppThemeMode.FROSTED_GLASSMORPHISM) }
            var currentScreen by remember { mutableStateOf<Screen>(Screen.Home) }
            var isPlayerExpanded by remember { mutableStateOf(false) }
            var showSpatialConfigSheet by remember { mutableStateOf(false) }
            var showConnectYouTubeSheet by remember { mutableStateOf(false) }

            val currentTrack by playerManager.currentTrack.collectAsState()
            val isPlaying by playerManager.isPlaying.collectAsState()
            val isBuffering by playerManager.isBuffering.collectAsState()
            val positionMs by playerManager.playbackPosition.collectAsState()
            val durationMs by playerManager.duration.collectAsState()
            val spatialSettings by playerManager.spatialSettings.collectAsState()
            val shuffleMode by playerManager.shuffleMode.collectAsState()
            val repeatMode by playerManager.repeatMode.collectAsState()
            val queue by playerManager.playbackQueue.collectAsState()
            val downloadStates by downloadManager.downloadStates.collectAsState()

            val scope = rememberCoroutineScope()

            fun handleTrackSelection(track: Track, newQueue: List<Track>) {
                scope.launch {
                    val resolved = repository.resolveStreamUrl(track)
                    playerManager.playTrack(resolved, newQueue)
                    repository.savePlaybackState(
                        currentTrack = resolved,
                        positionMs = 0L,
                        queue = newQueue,
                        spatialSettings = playerManager.spatialSettings.value
                    )
                }
            }

            HikeMusicTheme(themeMode = themeMode) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBase)
                ) {
                    Scaffold(
                        bottomBar = {
                            Column(modifier = Modifier.navigationBarsPadding()) {
                                // Floating Glass Mini Player docked directly above bottom bar
                                MiniPlayerBar(
                                    track = currentTrack,
                                    isPlaying = isPlaying,
                                    isBuffering = isBuffering,
                                    positionMs = positionMs,
                                    durationMs = durationMs,
                                    spatialSettings = spatialSettings,
                                    onPlayPauseClick = { playerManager.togglePlayPause() },
                                    onNextClick = { playerManager.next() },
                                    onExpandClick = { isPlayerExpanded = true }
                                )

                                // Floating Bottom Navigation Bar (LastWave style)
                                HikeBottomNavigation(
                                    currentScreen = currentScreen,
                                    onScreenSelected = { currentScreen = it }
                                )
                            }
                        },
                        containerColor = ObsidianBase
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            when (currentScreen) {
                                Screen.Home -> {
                                    HomeScreen(
                                        repository = repository,
                                        downloadManager = downloadManager,
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        spatialSettings = spatialSettings,
                                        downloadStates = downloadStates,
                                        onTrackSelect = { trk, q -> handleTrackSelection(trk, q) },
                                        onSpatialToggle = { playerManager.toggleSpatialAudio() },
                                        onOpenSpatialSheet = { showSpatialConfigSheet = true }
                                    )
                                }
                                Screen.Vault -> {
                                    VaultScreen(
                                        repository = repository,
                                        downloadManager = downloadManager,
                                        currentTrack = currentTrack,
                                        isPlaying = isPlaying,
                                        onTrackSelect = { trk, q -> handleTrackSelection(trk, q) }
                                    )
                                }
                                Screen.Settings -> {
                                    val storageBytes = downloadManager.getTotalOfflineBytes()
                                    val storageMb = "%.1f MB".format(storageBytes.toFloat() / (1024 * 1024))
                                    SettingsScreen(
                                        currentTheme = themeMode,
                                        onThemeChanged = { themeMode = it },
                                        spatialSettings = spatialSettings,
                                        onUpdateSpatialSettings = { playerManager.updateSpatialSettings(it) },
                                        totalStorageMb = storageMb,
                                        onClearStorage = { downloadManager.clearAllOfflineStorage() },
                                        onOpenConnectYouTube = { showConnectYouTubeSheet = true }
                                    )
                                }
                            }
                        }
                    }

                    // Full Immersive Now Playing Overlay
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
                                downloadItem = downloadStates[trk.id],
                                shuffleEnabled = shuffleMode,
                                repeatMode = repeatMode,
                                queue = queue,
                                onPlayPauseClick = { playerManager.togglePlayPause() },
                                onNextClick = { playerManager.next() },
                                onPreviousClick = { playerManager.previous() },
                                onSeekTo = { playerManager.seekTo(it) },
                                onToggleSpatial = { playerManager.toggleSpatialAudio() },
                                onUpdateSpatialSettings = { playerManager.updateSpatialSettings(it) },
                                onStartDownload = { downloadManager.startDownload(trk) },
                                onToggleShuffle = { playerManager.toggleShuffle() },
                                onToggleRepeat = { playerManager.toggleRepeat() },
                                onSelectQueueTrack = { nextTrk -> handleTrackSelection(nextTrk, queue) },
                                onDismiss = { isPlayerExpanded = false }
                            )
                        }
                    }

                    // 3D Spatial Audio Settings Modal
                    if (showSpatialConfigSheet) {
                        SpatialSettingsSheet(
                            settings = spatialSettings,
                            onSettingsChanged = { playerManager.updateSpatialSettings(it) },
                            onDismiss = { showSpatialConfigSheet = false }
                        )
                    }

                    // Connect YouTube Modal Sheet (Accessible globally)
                    if (showConnectYouTubeSheet) {
                        ConnectYouTubeSheet(
                            repository = repository,
                            onPlaylistImported = { playlist ->
                                if (playlist.tracks.isNotEmpty()) {
                                    handleTrackSelection(playlist.tracks.first(), playlist.tracks)
                                }
                            },
                            onDismiss = { showConnectYouTubeSheet = false }
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        // Save state when backgrounded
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

@Composable
fun HikeBottomNavigation(
    currentScreen: Screen,
    onScreenSelected: (Screen) -> Unit
) {
    val items = listOf(Screen.Home, Screen.Vault, Screen.Settings)
    val selectedIndex = items.indexOf(currentScreen).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(30.dp))
            .border(
                1.dp,
                Brush.verticalGradient(listOf(GlassBorder, GlassBorderSubtle)),
                RoundedCornerShape(30.dp)
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x38182030),
                        ObsidianCard.copy(alpha = 0.98f)
                    )
                )
            )
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val totalWidth = maxWidth
            val tabWidth = totalWidth / items.size

            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                ),
                label = "indicatorOffset"
            )

            // Animated Sliding Liquid Glass Pill Indicator
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .height(44.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0x38FFFFFF),
                                Color(0x1AFFFFFF)
                            )
                        )
                    )
                    .border(1.dp, GlassBorder, RoundedCornerShape(26.dp))
            )

            // Navigation Tabs Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { screen ->
                    val isSelected = currentScreen == screen
                    Box(
                        modifier = Modifier
                            .width(tabWidth)
                            .height(44.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .clickable { onScreenSelected(screen) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                tint = if (isSelected) FrostWhite else TextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                            if (isSelected) {
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = screen.title,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
