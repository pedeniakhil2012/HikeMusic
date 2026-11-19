package com.hikemusic.app.ui.screens.vault

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Downloading
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.DownloadState
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track
import com.hikemusic.app.ui.components.AddSongsToPlaylistSheet
import com.hikemusic.app.ui.components.CreatePlaylistBottomSheet
import com.hikemusic.app.ui.components.TrackListItem
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.HikeTheme
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    repository: MusicRepository,
    downloadManager: TrackDownloadManager,
    currentTrack: Track?,
    isPlaying: Boolean,
    networkMonitor: NetworkMonitor,
    onTrackSelect: (Track, List<Track>) -> Unit,
    modifier: Modifier = Modifier,
    downloadStates: Map<String, DownloadItem> = emptyMap()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isNetworkOnline by networkMonitor.isOnline.collectAsState(initial = networkMonitor.isCurrentlyOnline())
    val isManualOffline by networkMonitor.isManualOffline.collectAsState()
    val isEffectivelyOffline = !isNetworkOnline || isManualOffline

    val downloadedTracks by repository.getDownloadedTracksFlow().collectAsState(initial = emptyList())
    val savedPlaylists by repository.getSavedPlaylistsFlow().collectAsState(initial = emptyList())
    val favoriteTracks by repository.getFavoriteTracksFlow().collectAsState(initial = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = if (isEffectivelyOffline) listOf("Liked Songs", "Downloaded Vault") else listOf("Liked Songs", "Downloaded Vault", "Library Playlists")
    var showCreateSheet by remember { mutableStateOf(false) }
    var isImportModeForSheet by remember { mutableStateOf(false) }
    var selectedPlaylistDetail by remember { mutableStateOf<Playlist?>(null) }

    // Playlist 3-Dot Overflow Menu States
    var playlistForMenu by remember { mutableStateOf<Playlist?>(null) }
    var playlistToRename by remember { mutableStateOf<Playlist?>(null) }
    var renameText by remember { mutableStateOf("") }
    var playlistToDelete by remember { mutableStateOf<Playlist?>(null) }
    var playlistToAddSongsTo by remember { mutableStateOf<Playlist?>(null) }

    // Batch Download Deletion State
    var isSelectionMode by remember { mutableStateOf(false) }
    val selectedTrackIds = remember { mutableStateListOf<String>() }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    // Android Back Handler: If viewing playlist details or selecting items, back key exits that sub-flow first!
    BackHandler(enabled = selectedPlaylistDetail != null || isSelectionMode) {
        if (isSelectionMode) {
            isSelectionMode = false
            selectedTrackIds.clear()
        } else if (selectedPlaylistDetail != null) {
            selectedPlaylistDetail = null
        }
    }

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

    if (playlistToAddSongsTo != null) {
        AddSongsToPlaylistSheet(
            playlist = playlistToAddSongsTo!!,
            repository = repository,
            onTrackAdded = { newTrack ->
                if (selectedPlaylistDetail?.id == playlistToAddSongsTo!!.id) {
                    selectedPlaylistDetail = selectedPlaylistDetail?.copy(
                        tracks = selectedPlaylistDetail!!.tracks + newTrack,
                        trackCount = selectedPlaylistDetail!!.tracks.size + 1
                    )
                }
            },
            onDismiss = { playlistToAddSongsTo = null }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        LiquidCanvas,
                        HikeTheme.colors.canvas,
                        HikeTheme.colors.canvasElevated
                    )
                )
            )
    ) {
        // VIEWING PLAYLIST DETAIL WITH APPLE LIQUID GLASS HERO HEADER
        if (selectedPlaylistDetail != null) {
            val playlist = selectedPlaylistDetail!!
            Column(modifier = Modifier.fillMaxSize()) {
                // Apple Liquid Glass Hero Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color.White.copy(alpha = 0.85f))
                        .border(1.dp, Color.White.copy(alpha = 0.95f), RoundedCornerShape(28.dp))
                        .padding(18.dp)
                ) {
                    Column {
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
                                    .background(Color(0xFFF3F4F6))
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color(0xFF111827),
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Add songs quick button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0x14007AFF))
                                        .border(1.dp, Color(0x33007AFF), RoundedCornerShape(18.dp))
                                        .clickable { playlistToAddSongsTo = playlist }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Add Songs",
                                            tint = AppleDynamicBlue,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Add Songs",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppleDynamicBlue
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // 3-Dot Options Button
                                IconButton(
                                    onClick = { playlistForMenu = playlist },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF3F4F6))
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Playlist Options",
                                        tint = Color(0xFF111827),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Artwork & Metadata Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (playlist.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = playlist.coverUrl,
                                    contentDescription = playlist.title,
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFFE5E7EB)),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFFE5E7EB)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MusicNote,
                                        contentDescription = null,
                                        tint = Color(0xFF9CA3AF),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.title,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF111827),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFF3F4F6))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "${playlist.tracks.size} Songs",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF4B5563)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x1A10B981))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "Lossless",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF047857)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Shuffle and Play Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Play Pill Button
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF0D7EFA), Color(0xFF0067D9))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                        ),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable(enabled = playlist.tracks.isNotEmpty()) {
                                        if (playlist.tracks.isNotEmpty()) {
                                            onTrackSelect(playlist.tracks.first(), playlist.tracks)
                                        }
                                    }
                                    .padding(horizontal = 22.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Play",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Shuffle Circle Button
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFF3F4F6))
                                    .border(1.dp, Color(0xFFE5E7EB), CircleShape)
                                    .clickable(enabled = playlist.tracks.isNotEmpty()) {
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
                                    tint = Color(0xFF111827),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Track list inside playlist
                if (playlist.tracks.isEmpty()) {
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
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Empty Playlist",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add tracks to start building this collection.",
                                fontSize = 13.sp,
                                color = Color(0xFF6B7280),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF0D7EFA), Color(0xFF0067D9))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                        ),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { playlistToAddSongsTo = playlist }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Add Songs Now",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, top = 8.dp, end = 14.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(playlist.tracks) { index, track ->
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                onTrackClick = { onTrackSelect(track, playlist.tracks) },
                                onOptionsClick = {
                                    // Remove track option
                                    scope.launch {
                                        repository.removeTrackFromPlaylist(playlist.id, track.id)
                                        val updatedTracks = playlist.tracks.filter { it.id != track.id }
                                        selectedPlaylistDetail = playlist.copy(
                                            tracks = updatedTracks,
                                            trackCount = updatedTracks.size
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // MAIN LIBRARY & VAULT TABS VIEW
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
                        text = "Your Library",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HikeTheme.colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${savedPlaylists.size} Playlists • $totalTracksCount Tracks • ${favoriteTracks.size} Liked",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = HikeTheme.colors.textSecondary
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
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(1.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Playlist",
                            tint = AppleDynamicBlue,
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
                            .background(Color.White.copy(alpha = 0.85f))
                            .border(1.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = "Import YouTube Playlist",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Offline Mode Indicator Banner
            AnimatedVisibility(visible = isEffectivelyOffline) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFEF3C7))
                        .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(16.dp))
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
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Offline Mode • Showing Downloaded Vault",
                                color = Color(0xFF92400E),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Tab Row (Apple Liquid Glass Segmented Pill)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(HikeTheme.colors.cardBackground)
                    .border(1.dp, HikeTheme.colors.cardBorder, RoundedCornerShape(22.dp))
                    .padding(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        val tabBg = if (isSelected) {
                            if (HikeTheme.colors.isLight) Color(0x200067D9) else Color(0x350067D9)
                        } else Color.Transparent
                        val tabBorder = if (isSelected) {
                            if (HikeTheme.colors.isLight) Color(0x600067D9) else Color(0x700067D9)
                        } else Color.Transparent

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(tabBg)
                                .border(1.dp, tabBorder, RoundedCornerShape(18.dp))
                                .clickable {
                                    selectedTab = index
                                    isSelectionMode = false
                                    selectedTrackIds.clear()
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    if (HikeTheme.colors.isLight) Color(0xFF0067D9) else Color(0xFF64B5F6)
                                } else HikeTheme.colors.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val activeDownloads = remember(downloadStates) {
                downloadStates.values.filter {
                    it.state == DownloadState.DOWNLOADING || it.state == DownloadState.QUEUED
                }
            }

            if (selectedTab == 0) {
                // LIKED SONGS
                if (favoriteTracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFF3B30).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFFFF3B30),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Liked Songs Yet",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = HikeTheme.colors.textPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Heart any song from the player or search to build your personal favorites collection.",
                                fontSize = 13.sp,
                                color = HikeTheme.colors.textSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item(key = "liked_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${favoriteTracks.size} Liked Songs",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HikeTheme.colors.textPrimary
                                    )
                                    Text(
                                        text = "Your favorite audio tracks",
                                        fontSize = 12.sp,
                                        color = HikeTheme.colors.textSecondary
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    // Play All
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF0D7EFA), Color(0xFF0067D9))
                                                )
                                            )
                                            .border(
                                                1.dp,
                                                Brush.verticalGradient(
                                                    listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                                ),
                                                RoundedCornerShape(18.dp)
                                            )
                                            .clickable {
                                                if (favoriteTracks.isNotEmpty()) {
                                                    onTrackSelect(favoriteTracks.first(), favoriteTracks)
                                                }
                                            }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "Play All",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Play",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    // Shuffle
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(HikeTheme.colors.cardBackground)
                                            .border(1.dp, HikeTheme.colors.cardBorder, CircleShape)
                                            .clickable {
                                                if (favoriteTracks.isNotEmpty()) {
                                                    val shuffled = favoriteTracks.shuffled()
                                                    onTrackSelect(shuffled.first(), shuffled)
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = "Shuffle",
                                            tint = HikeTheme.colors.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        itemsIndexed(favoriteTracks, key = { _, track -> "fav_${track.id}" }) { index, track ->
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
                                onTrackClick = { onTrackSelect(track, favoriteTracks) },
                                onDownloadClick = { downloadManager.startDownload(track) }
                            )
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // DOWNLOADED VAULT
                if (downloadedTracks.isEmpty() && activeDownloads.isEmpty()) {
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
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Zero Offline Tracks",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Click the download icon on any song to save it for high-fidelity offline listening.",
                                fontSize = 13.sp,
                                color = Color(0xFF6B7280),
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
                                        color = AppleDynamicBlue,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${selectedTrackIds.size} Selected",
                                    color = Color(0xFF111827),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectedTrackIds.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(Color(0xFFFFE4E6))
                                            .border(1.dp, Color(0xFFFDA4AF), RoundedCornerShape(16.dp))
                                            .clickable { showBatchDeleteConfirm = true }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = Color(0xFFE11D48),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "Delete (${selectedTrackIds.size})",
                                                color = Color(0xFFE11D48),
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
                                        color = Color(0xFF6B7280),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "${downloadedTracks.size} Tracks • $totalMegabytes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF6B7280)
                            )

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.8f))
                                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
                                    .clickable { isSelectionMode = true }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Select",
                                    color = Color(0xFF111827),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 14.dp, top = 6.dp, end = 14.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // In-Progress Live Downloads
                        if (activeDownloads.isNotEmpty()) {
                            item(key = "active_downloads_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Downloading,
                                        contentDescription = null,
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DOWNLOADING (${activeDownloads.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppleDynamicBlue,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            items(activeDownloads, key = { "dl_${it.trackId}" }) { dlItem ->
                                ActiveDownloadCard(
                                    item = dlItem,
                                    onCancel = { downloadManager.cancelDownload(dlItem.trackId) }
                                )
                            }

                            if (downloadedTracks.isNotEmpty()) {
                                item(key = "downloaded_vault_header") {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "OFFLINE VAULT (${downloadedTracks.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF6B7280),
                                        letterSpacing = 1.sp,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Completed Offline Tracks
                        itemsIndexed(downloadedTracks, key = { _, track -> track.id }) { index, track ->
                            val isSelected = selectedTrackIds.contains(track.id)
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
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
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(54.dp)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "No Library Playlists",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Create a custom playlist or paste YouTube playlist URLs to sync your music collection.",
                                fontSize = 13.sp,
                                color = Color(0xFF6B7280),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF0D7EFA), Color(0xFF0067D9))
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        Brush.verticalGradient(
                                            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                                        ),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { showCreateSheet = true }
                                    .padding(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Add / Import Playlist",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 150.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(savedPlaylists) { pl ->
                            // Glassy UI Playlist Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(HikeTheme.colors.cardBackground)
                                    .border(1.dp, HikeTheme.colors.cardBorder, RoundedCornerShape(20.dp))
                                    .clickable { selectedPlaylistDetail = pl }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pl.coverUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = pl.coverUrl,
                                        contentDescription = pl.title,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFE5E7EB)),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFE5E7EB)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MusicNote,
                                            contentDescription = null,
                                            tint = Color(0xFF9CA3AF),
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111827),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${pl.trackCount} tracks • Synced Vault",
                                        fontSize = 12.sp,
                                        color = Color(0xFF6B7280)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Direct Quick-Play Circle Button
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x14007AFF))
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
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(4.dp))

                                // 3-Dot Overflow Menu Button
                                IconButton(
                                    onClick = { playlistForMenu = pl },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More Options",
                                        tint = Color(0xFF6B7280),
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

    // PLAYLIST 3-DOT ACTION BOTTOM SHEET (Apple Liquid Glass)
    if (playlistForMenu != null) {
        val targetPlaylist = playlistForMenu!!
        val optionsSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = { playlistForMenu = null },
            sheetState = optionsSheetState,
            containerColor = Color.White.copy(alpha = 0.98f),
            scrimColor = Color(0x66000000),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp)
                    .padding(bottom = 32.dp)
            ) {
                // Header preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (targetPlaylist.coverUrl.isNotBlank()) {
                        AsyncImage(
                            model = targetPlaylist.coverUrl,
                            contentDescription = targetPlaylist.title,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE5E7EB)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = targetPlaylist.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${targetPlaylist.tracks.size} tracks",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Action 1: Add Songs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            playlistToAddSongsTo = targetPlaylist
                            playlistForMenu = null
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x14007AFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = AppleDynamicBlue,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Add Songs",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = "Search and add tracks to this playlist",
                            fontSize = 11.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                // Action 2: Edit / Rename Playlist
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            playlistToRename = targetPlaylist
                            renameText = targetPlaylist.title
                            playlistForMenu = null
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F4F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = Color(0xFF111827),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Edit Playlist Name",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = "Rename this personal playlist",
                            fontSize = 11.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                // Action 3: Share Playlist
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Listen to playlist: ${targetPlaylist.title}")
                                val previewTracks = targetPlaylist.tracks.take(5).joinToString("\n") { "• ${it.title} - ${it.artist}" }
                                putExtra(Intent.EXTRA_TEXT, "Check out my playlist \"${targetPlaylist.title}\" (${targetPlaylist.tracks.size} tracks) on HikeMusic!\n\n$previewTracks\n\nDownloaded via HikeMusic.")
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "Share Playlist"))
                            playlistForMenu = null
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F4F6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = Color(0xFF111827),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Share Playlist",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = "Send tracklist recommendation to friends",
                            fontSize = 11.sp,
                            color = Color(0xFF6B7280)
                        )
                    }
                }

                // Action 4: Delete Playlist
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            playlistToDelete = targetPlaylist
                            playlistForMenu = null
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFE4E6)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = Color(0xFFE11D48),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Delete Playlist",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE11D48)
                        )
                        Text(
                            text = "Permanently remove from your library",
                            fontSize = 11.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
            }
        }
    }

    // RENAME PLAYLIST DIALOG
    if (playlistToRename != null) {
        val target = playlistToRename!!
        AlertDialog(
            onDismissRequest = { playlistToRename = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Rename Playlist",
                    color = Color(0xFF111827),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column {
                    Text(
                        text = "Enter a new name for '${target.title}'",
                        color = Color(0xFF6B7280),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppleDynamicBlue,
                            unfocusedBorderColor = Color(0xFFD1D5DB)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val newTitle = renameText.trim()
                        if (newTitle.isNotBlank()) {
                            scope.launch {
                                repository.updatePlaylistTitle(target.id, newTitle)
                                if (selectedPlaylistDetail?.id == target.id) {
                                    selectedPlaylistDetail = selectedPlaylistDetail?.copy(title = newTitle)
                                }
                            }
                            playlistToRename = null
                        }
                    }
                ) {
                    Text(
                        text = "Save",
                        color = AppleDynamicBlue,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToRename = null }) {
                    Text(
                        text = "Cancel",
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp
                    )
                }
            }
        )
    }

    // DELETE PLAYLIST CONFIRMATION DIALOG
    if (playlistToDelete != null) {
        val target = playlistToDelete!!
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Delete Playlist?",
                    color = Color(0xFF111827),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${target.title}\"? This action cannot be undone.",
                    color = Color(0xFF6B7280),
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            repository.deleteSavedPlaylist(target.id)
                            if (selectedPlaylistDetail?.id == target.id) {
                                selectedPlaylistDetail = null
                            }
                        }
                        playlistToDelete = null
                    }
                ) {
                    Text(
                        text = "Delete",
                        color = Color(0xFFE11D48),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) {
                    Text(
                        text = "Cancel",
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp
                    )
                }
            }
        )
    }

    // BATCH DOWNLOADS DELETE CONFIRMATION DIALOG
    if (showBatchDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Delete ${selectedTrackIds.size} Download(s)?",
                    color = Color(0xFF111827),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "These tracks will be deleted from your offline vault storage. You can re-download them anytime online.",
                    color = Color(0xFF6B7280),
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
                        color = Color(0xFFE11D48),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text(
                        text = "Cancel",
                        color = Color(0xFF6B7280),
                        fontSize = 14.sp
                    )
                }
            }
        )
    }
}

@Composable
private fun ActiveDownloadCard(
    item: DownloadItem,
    onCancel: () -> Unit
) {
    val percent = (item.progress * 100).toInt().coerceIn(0, 100)
    val downloadedMb = item.bytesDownloaded.toFloat() / (1024f * 1024f)
    val totalMb = item.totalBytes.toFloat() / (1024f * 1024f)
    val isQueued = item.state == DownloadState.QUEUED

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.88f))
            .border(1.dp, Color(0x33007AFF), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AppleDynamicBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Downloading,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.trackTitle.ifBlank { "Downloading Song" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isQueued) "Queued" else "$percent%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppleDynamicBlue
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${item.artist.ifBlank { "High-Quality Audio" }} • AAC 128k",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isQueued && totalMb > 0f) {
                            Text(
                                text = "${"%.1f".format(downloadedMb)} / ${"%.1f".format(totalMb)} MB",
                                fontSize = 11.sp,
                                color = Color(0xFF9CA3AF)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEE2E2))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Cancel Download",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isQueued) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AppleDynamicBlue,
                    trackColor = Color(0x26007AFF)
                )
            } else {
                LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AppleDynamicBlue,
                    trackColor = Color(0x26007AFF)
                )
            }
        }
    }
}
