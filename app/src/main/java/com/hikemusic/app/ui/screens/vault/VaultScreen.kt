package com.hikemusic.app.ui.screens.vault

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.components.CreatePlaylistBottomSheet
import com.hikemusic.app.ui.components.TrackListItem
import com.hikemusic.app.ui.theme.EmeraldCanvas
import com.hikemusic.app.ui.theme.EmeraldCanvasDark
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidControlIconDark
import com.hikemusic.app.ui.theme.LiquidControlPlay
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.LiquidSurfaceLight
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.launch

@Composable
fun VaultScreen(
    repository: MusicRepository,
    downloadManager: TrackDownloadManager,
    currentTrack: Track?,
    isPlaying: Boolean,
    networkMonitor: NetworkMonitor,
    onTrackSelect: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val isNetworkOnline by networkMonitor.isOnline.collectAsState(initial = networkMonitor.isCurrentlyOnline())
    val isManualOffline by networkMonitor.isManualOffline.collectAsState()
    val isEffectivelyOffline = !isNetworkOnline || isManualOffline

    val downloadedTracks by repository.getDownloadedTracksFlow().collectAsState(initial = emptyList())
    val savedPlaylists by repository.getSavedPlaylistsFlow().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = if (isEffectivelyOffline) listOf("Downloaded Vault") else listOf("Downloaded Vault", "Library Playlists")
    var showClearDialog by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var isImportModeForSheet by remember { mutableStateOf(false) }
    var selectedPlaylistDetail by remember { mutableStateOf<Playlist?>(null) }

    // Batch Download Deletion State
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedTrackIds = remember { mutableStateListOf<String>() }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    val totalBytes = remember(downloadedTracks) {
        downloadManager.getTotalOfflineBytes()
    }
    val totalMegabytes = "%.1f MB".format(totalBytes.toFloat() / (1024 * 1024))

    if (showCreateSheet) {
        CreatePlaylistBottomSheet(
            repository = repository,
            initialImportMode = isImportModeForSheet,
            onPlaylistCreated = { pl ->
                selectedPlaylistDetail = pl
            },
            onDismiss = { showCreateSheet = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        EmeraldCanvas,
                        EmeraldCanvasDark,
                        Color.Black
                    )
                )
            )
    ) {
        // If viewing playlist detail with Hero Header
        if (selectedPlaylistDetail != null) {
            val playlist = selectedPlaylistDetail!!
            Column(modifier = Modifier.fillMaxSize()) {
                // Section 2.C Hero Header (Immersive dynamic artwork fading smoothly into black canvas with 28dp rounded bottom)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                        .background(LiquidSurfaceDark)
                ) {
                    if (playlist.coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = playlist.coverUrl,
                            contentDescription = playlist.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Fading Gradient Overlay
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x66000000),
                                        Color(0xCC0A0A0C),
                                        LiquidCanvas
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Top Navigation in Hero Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { selectedPlaylistDetail = null },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderSubtle, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = FrostWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    scope.launch {
                                        repository.deleteSavedPlaylist(playlist.id)
                                        selectedPlaylistDetail = null
                                    }
                                },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderSubtle, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = FrostSilver,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Title & Metadata Badges
                        Column {
                            Text(
                                text = playlist.title,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = FrostWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Metadata Badges (Track count, release year, format chip)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LiquidPillBackground)
                                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "${playlist.tracks.size} Songs",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FrostSilver
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LiquidPillBackground)
                                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "2026 Master",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = FrostSilver
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(LiquidPillBackground)
                                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Lossless",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LiquidAccentCyan
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Shuffle and Play Action Row (Matching reference Image 5)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Shuffle Circle Button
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
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                // Play Pill Button (Light Solid Capsule)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(LiquidControlPlay)
                                        .clickable {
                                            if (playlist.tracks.isNotEmpty()) {
                                                onTrackSelect(playlist.tracks.first(), playlist.tracks)
                                            }
                                        }
                                        .padding(horizontal = 24.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Play",
                                            tint = LiquidControlIconDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Play",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LiquidControlIconDark
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Custom order & track count filter row (Matching reference Image 5)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(LiquidPillBackground)
                                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(20.dp))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Custom order",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = FrostWhite
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Sort,
                                            contentDescription = null,
                                            tint = FrostWhite,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${playlist.tracks.size} tracks",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = LiquidDurationText
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = LiquidDurationText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Song / Item Rows (Index number, 48dp artwork with 12dp radius, bold title, secondary grey artist, MoreVert)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    itemsIndexed(playlist.tracks) { index, track ->
                        TrackListItem(
                            track = track,
                            index = index + 1,
                            isCurrentTrack = currentTrack?.id == track.id,
                            isPlaying = isPlaying,
                            onTrackClick = { onTrackSelect(track, playlist.tracks) },
                            onOptionsClick = {}
                        )
                    }
                }
            }
        } else {
            // Main Library & Vault Tabs View (Matching reference Image 3)
            val totalTracksCount = savedPlaylists.sumOf { it.tracks.size }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Playlist",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPureWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${savedPlaylists.size} Playlists • $totalTracksCount Tracks",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = LiquidDurationText
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = {
                            isImportModeForSheet = false
                            showCreateSheet = true
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderCrisp, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Playlist",
                            tint = FrostWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            isImportModeForSheet = true
                            showCreateSheet = true
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderCrisp, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Import YouTube Playlist",
                            tint = LiquidAccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(20.dp))
                            .clickable { /* Sort toggle */ }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Sort,
                                contentDescription = "Sort",
                                tint = FrostWhite,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Sort",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                        }
                    }
                }
            }

            // Section 1.A: Offline Mode Indicator Banner
            AnimatedVisibility(visible = isEffectivelyOffline) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x2EFA8C16))
                        .border(1.dp, Color(0x66FA8C16), RoundedCornerShape(16.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = Color(0xFFFFA726),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Offline Mode • Showing Downloaded Vault",
                                color = FrostWhite,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = FrostWhite,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = LiquidAccentCyan,
                        height = 2.dp
                    )
                },
                divider = {}
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            isSelectionMode = false
                            selectedTrackIds.clear()
                        },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTab == index) FrostWhite else LiquidDurationText,
                                fontSize = 13.sp
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                // DOWNLOADED VAULT
                if (downloadedTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = Color(0x33FFFFFF),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Zero Offline Tracks",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Click the download icon on any song to save it for high-fidelity offline listening.",
                                fontSize = 13.sp,
                                color = LiquidDurationText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Batch Download Action Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSelectionMode) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = {
                                        if (selectedTrackIds.size == downloadedTracks.size) {
                                            selectedTrackIds.clear()
                                        } else {
                                            selectedTrackIds.clear()
                                            selectedTrackIds.addAll(downloadedTracks.map { it.id })
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (selectedTrackIds.size == downloadedTracks.size) "Deselect All" else "Select All",
                                        color = LiquidAccentCyan,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${selectedTrackIds.size} Selected",
                                    color = FrostWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectedTrackIds.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0x33FF5252))
                                            .border(1.dp, Color(0x88FF5252), RoundedCornerShape(16.dp))
                                            .clickable { showBatchDeleteConfirm = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = Color(0xFFFF5252),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Delete (${selectedTrackIds.size})",
                                                color = Color(0xFFFF5252),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                TextButton(
                                    onClick = {
                                        isSelectionMode = false
                                        selectedTrackIds.clear()
                                    }
                                ) {
                                    Text(
                                        text = "Cancel",
                                        color = LiquidDurationText,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${downloadedTracks.size} Tracks • $totalMegabytes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = LiquidDurationText
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
                                    .clickable { isSelectionMode = true }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Select",
                                    color = FrostWhite,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        itemsIndexed(downloadedTracks) { index, track ->
                            val isSelected = selectedTrackIds.contains(track.id)
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                isSelectionMode = isSelectionMode,
                                isSelected = isSelected,
                                onTrackClick = {
                                    if (isSelectionMode) {
                                        if (isSelected) {
                                            selectedTrackIds.remove(track.id)
                                        } else {
                                            selectedTrackIds.add(track.id)
                                        }
                                    } else {
                                        onTrackSelect(track, downloadedTracks)
                                    }
                                },
                                onDownloadClick = { downloadManager.deleteDownload(track.id) }
                            )
                        }
                    }
                }
            } else {
                // SAVED PLAYLISTS
                if (savedPlaylists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.QueueMusic,
                                contentDescription = null,
                                tint = Color(0x33FFFFFF),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No Library Playlists",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPureWhite
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Create a custom playlist or paste YouTube playlist URLs to sync your music collection.",
                                fontSize = 13.sp,
                                color = LiquidDurationText,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(LiquidAccentGlow)
                                    .border(1.dp, LiquidAccentCyan.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                    .clickable { showCreateSheet = true }
                                    .padding(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = FrostWhite,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Add / Import Playlist",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FrostWhite
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        items(savedPlaylists) { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(LiquidSurfaceDark)
                                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(18.dp))
                                    .clickable { selectedPlaylistDetail = pl }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = pl.coverUrl,
                                    contentDescription = pl.title,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(LiquidSurfaceLight),
                                    contentScale = ContentScale.Crop
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = pl.title,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = FrostWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = FrostSilver.copy(alpha = 0.7f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${pl.trackCount} tracks • Synced Vault",
                                        fontSize = 12.sp,
                                        color = LiquidDurationText
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Direct Quick-Play Circle Button (Matching reference Image 3)
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x33FFFFFF))
                                        .clickable {
                                            if (pl.tracks.isNotEmpty()) {
                                                onTrackSelect(pl.tracks.first(), pl.tracks)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play Playlist",
                                        tint = FrostWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                IconButton(
                                    onClick = { selectedPlaylistDetail = pl },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More",
                                        tint = LiquidDurationText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                }
            }
        }
    }

    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = Color(0xFF14211A),
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Delete ${selectedTrackIds.size} Download(s)?",
                    color = TextPureWhite,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "These tracks will be deleted from your offline vault storage. You can re-download them anytime online.",
                    color = LiquidDurationText,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val idsToDelete = selectedTrackIds.toList()
                        scope.launch {
                            idsToDelete.forEach { id ->
                                downloadManager.deleteDownload(id)
                            }
                        }
                        selectedTrackIds.clear()
                        isSelectionMode = false
                        showBatchDeleteConfirm = false
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = Color(0xFFFF5252),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(
                        text = "Cancel",
                        color = FrostWhite,
                        fontSize = 14.sp
                    )
                }
            }
        )
    }
}
