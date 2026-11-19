package com.hikemusic.app.ui.screens.home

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.hikemusic.app.ui.components.AlbumDetailView
import com.hikemusic.app.ui.components.CreatePlaylistBottomSheet
import com.hikemusic.app.ui.components.GlassSearchBar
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import com.hikemusic.app.model.DownloadItem
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.Track
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.components.TrackListItem
import com.hikemusic.app.ui.components.UserAvatarHeader
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidControlPlay
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.LiquidSurfaceLight
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    repository: MusicRepository,
    userSession: UserSession,
    downloadManager: TrackDownloadManager,
    currentTrack: Track?,
    isPlaying: Boolean,
    spatialSettings: SpatialAudioSettings,
    downloadStates: Map<String, DownloadItem>,
    networkMonitor: NetworkMonitor,
    initialSearchFocus: Boolean = false,
    onTrackSelect: (Track, List<Track>) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSpatialSheet: () -> Unit,
    onAddToPlaylist: ((Track) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    val isNetworkOnline by networkMonitor.isOnline.collectAsState(initial = networkMonitor.isCurrentlyOnline())
    val isManualOffline by networkMonitor.isManualOffline.collectAsState()
    val isEffectivelyOffline = !isNetworkOnline || isManualOffline

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var hasPerformedSearch by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(initialSearchFocus) {
        if (initialSearchFocus) {
            delay(100)
            try {
                searchFocusRequester.requestFocus()
                isSearchFocused = true
            } catch (_: Exception) {}
        }
    }

    val recentSearches by repository.getRecentSearchesFlow().collectAsState(initial = emptyList())
    val downloadedTracks by repository.getDownloadedTracksFlow().collectAsState(initial = emptyList())
    val recentlyPlayedTracks by repository.getRecentlyPlayedTracksFlow().collectAsState(initial = emptyList())

    var trendingTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var curatedPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var spatialTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    LaunchedEffect(isEffectivelyOffline) {
        if (!isEffectivelyOffline) {
            trendingTracks = repository.getTrendingTracks()
            curatedPlaylists = repository.getCuratedPlaylists()
            spatialTracks = repository.getSpatialExperienceTracks()
        }
    }

    // Debounced search autocomplete
    LaunchedEffect(searchQuery, isSearchFocused) {
        if (searchQuery.trim().length >= 2 && !isEffectivelyOffline) {
            delay(250)
            suggestions = repository.getQuerySuggestions(searchQuery.trim())
        } else {
            suggestions = emptyList()
        }
    }

    fun executeSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        focusManager.clearFocus()
        isSearchFocused = false
        hasPerformedSearch = true
        isSearching = true
        suggestions = emptyList()
        scope.launch {
            repository.saveSearchQuery(trimmed)
            searchResults = repository.searchTracks(trimmed)
            isSearching = false
        }
    }

    var selectedAlbumDetail by remember { mutableStateOf<Playlist?>(null) }
    var showCreateAlbumSheet by remember { mutableStateOf(false) }

    // Android Back Handler: Clears search or collapses album detail when back is pressed
    BackHandler(enabled = selectedAlbumDetail != null || hasPerformedSearch || isSearchFocused) {
        if (selectedAlbumDetail != null) {
            selectedAlbumDetail = null
        } else if (hasPerformedSearch || isSearchFocused) {
            hasPerformedSearch = false
            searchResults = emptyList()
            searchQuery = ""
            isSearchFocused = false
            focusManager.clearFocus()
        }
    }

    if (selectedAlbumDetail != null) {
        AlbumDetailView(
            playlist = selectedAlbumDetail!!,
            currentTrack = currentTrack,
            isPlaying = isPlaying,
            onTrackSelect = onTrackSelect,
            onBackClick = { selectedAlbumDetail = null }
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas)
    ) {
        // Apple Music style header with greeting
        val calendar = remember { java.util.Calendar.getInstance() }
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Text(
                    text = greeting,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827),
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (userSession.isLoggedIn && userSession.displayName.isNotBlank()) {
                    userSession.displayName
                } else {
                    "Welcome to HikeMusic"
                }
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF6B7280),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Notification bell
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 4.dp, shape = CircleShape, spotColor = Color(0x1F007AFF), ambientColor = Color(0x0D000000))
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.88f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.95f), CircleShape)
                        .clickable { },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Notifications",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Avatar
                UserAvatarHeader(
                    userProfile = userSession.userProfile,
                    isGuest = !userSession.isLoggedIn,
                    onClick = onOpenAccount
                )
            }
        }

        // Section 1.A: Offline Mode Indicator Banner (When Offline)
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
                    if (isManualOffline) {
                        Text(
                            text = "Disable",
                            color = LiquidAccentCyan,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { networkMonitor.setManualOffline(false) }
                                .padding(4.dp)
                        )
                    }
                }
            }
        }

        // Section 2: Interactive Search Bar with Glowing Blue Bezel on Touch/Focus
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            GlassSearchBar(
                query = searchQuery,
                onQueryChange = {
                    searchQuery = it
                    if (it.isBlank()) {
                        hasPerformedSearch = false
                        searchResults = emptyList()
                    } else {
                        isSearchFocused = true
                    }
                },
                placeholderText = if (isEffectivelyOffline) "Search downloaded vault..." else "Search songs, artists, or paste links...",
                focusRequester = searchFocusRequester,
                onSearch = { executeSearch(searchQuery) }
            )
        }

        // Section 2.A: Recent Searches List (When search is focused and query is blank)
        if (isSearchFocused && searchQuery.isBlank() && recentSearches.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(18.dp))
                    .padding(vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECENT SEARCHES",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = LiquidDurationText
                    )
                    TextButton(
                        onClick = {
                            scope.launch { repository.clearAllSearchQueries() }
                        }
                    ) {
                        Text(
                            text = "Clear All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LiquidAccentCyan
                        )
                    }
                }

                recentSearches.take(6).forEach { historyQuery ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                searchQuery = historyQuery
                                executeSearch(historyQuery)
                            }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = LiquidDurationText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = historyQuery,
                                color = FrostWhite,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Cancel / Delete Action per Item (Icons.Rounded.Close)
                        IconButton(
                            onClick = {
                                scope.launch { repository.deleteSearchQuery(historyQuery) }
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove",
                                tint = FrostSilver,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section 2.B: Live Autocomplete Suggestions (Debounced as user types)
        if (suggestions.isNotEmpty() && !isEffectivelyOffline) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(16.dp))
            ) {
                suggestions.take(5).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                searchQuery = item
                                executeSearch(item)
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = LiquidDurationText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = item,
                            color = FrostWhite,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // MAIN CONTENT AREA
        if (hasPerformedSearch && (isSearching || searchResults.isNotEmpty() || searchQuery.isNotBlank())) {
            // SEARCH RESULTS VIEW
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SEARCH RESULTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = LiquidDurationText
                    )
                    if (isSearching) {
                        CircularProgressIndicator(
                            color = FrostWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = "${searchResults.size} tracks",
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }
                }

                if (!isSearching && searchResults.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching tracks found",
                            color = FrostSilver,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 120.dp)
                    ) {
                        itemsIndexed(searchResults) { index, track ->
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
                                onTrackClick = { 
                                    // Direct 1-to-1 dispatch using unique immutable videoId
                                    onTrackSelect(track, listOf(track)) 
                                },
                                onDownloadClick = { downloadManager.startDownload(track) },
                                onOptionsClick = if (onAddToPlaylist != null) { { onAddToPlaylist(track) } } else null
                            )
                        }
                    }
                }
            }
        } else if (isEffectivelyOffline) {
            // STRICT OFFLINE VIEW (Downloaded Only)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadDone,
                                contentDescription = null,
                                tint = LiquidAccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LOCAL DOWNLOADED VAULT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = LiquidDurationText
                            )
                        }
                        Text(
                            text = "${downloadedTracks.size} saved",
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }
                }

                if (downloadedTracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(LiquidSurfaceDark)
                                .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(20.dp))
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = FrostSilver,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Your Downloaded Vault is Empty",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostWhite
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Connect to Wi-Fi or Mobile Data to stream and download tracks for offline playback.",
                                    fontSize = 12.sp,
                                    color = LiquidDurationText,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                androidx.compose.material3.OutlinedButton(
                                    onClick = {
                                        searchQuery = ""
                                        isSearchFocused = true
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, LiquidAccentCyan),
                                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                        contentColor = LiquidAccentCyan
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Go to Search when connected",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(downloadedTracks) { index, track ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)) {
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
                                onTrackClick = { onTrackSelect(track, downloadedTracks) },
                                onDownloadClick = { /* already downloaded */ }
                            )
                        }
                    }
                }
            }
        } else {
            // ONLINE HOME EXPERIENCE (When Connected)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                // Section 0.A: Apple Music style gradient hero banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(160.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFA233B),
                                        Color(0xFFFC5C7D),
                                        Color(0xFFFF8C94)
                                    ),
                                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                                    end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            )
                    ) {
                        // Decorative circles
                        Box(
                            modifier = Modifier
                                .size(200.dp)
                                .offset(x = 180.dp, y = (-40).dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                        )
                        Box(
                            modifier = Modifier
                                .size(120.dp)
                                .offset(x = 220.dp, y = 60.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.25f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "HIKE MUSIC RADIO",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.2.sp,
                                    color = Color.White
                                )
                            }

                            Column {
                                Text(
                                    text = "Feel The Music",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    letterSpacing = (-0.5).sp
                                )
                                Text(
                                    text = "Stream unthrottled · Offline vault · Spatial audio",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }

                // Section 0.B: Quick Actions pills row
                item {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        val quickActions = listOf(
                            "Create Album" to Icons.Rounded.Add,
                            "Recently Played" to Icons.Rounded.History,
                            "Top Charts" to Icons.Rounded.GraphicEq,
                            "New Releases" to Icons.Rounded.PlayCircle,
                            "Spatial Audio" to Icons.Rounded.GraphicEq
                        )
                        items(quickActions) { (label, icon) ->
                            val isCreate = label == "Create Album"
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isCreate) AppleDynamicBlue.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f))
                                    .border(1.dp, if (isCreate) AppleDynamicBlue.copy(alpha = 0.35f) else Color(0xFFE5E7EB), RoundedCornerShape(20.dp))
                                    .clickable {
                                        if (isCreate) {
                                            showCreateAlbumSheet = true
                                        } else {
                                            searchQuery = label
                                            executeSearch(label)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(imageVector = icon, contentDescription = null, tint = AppleDynamicBlue, modifier = Modifier.size(14.dp))
                                    Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (isCreate) AppleDynamicBlue else Color(0xFF111827))
                                }
                            }
                        }
                    }
                }

                // Section 1: "New Album" (Direct Screen 1 Reference: 28dp rounded vertical cards carousel)
                item {
                    Column(modifier = Modifier.padding(top = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "New Albums",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AppleDynamicBlue.copy(alpha = 0.12f))
                                        .clickable { showCreateAlbumSheet = true }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Create",
                                            tint = AppleDynamicBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Create",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppleDynamicBlue
                                        )
                                    }
                                }
                                Text(
                                    text = "See All",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleDynamicBlue,
                                    modifier = Modifier.clickable {
                                        searchQuery = "Albums"
                                        executeSearch("Albums")
                                    }
                                )
                            }
                        }

                        // Sample rich albums mapped from curated playlists or trending
                        val newAlbums = if (curatedPlaylists.isNotEmpty()) {
                            curatedPlaylists
                        } else {
                            listOf(
                                Playlist(
                                    id = "album_rich_brian",
                                    title = "WHERE IS MY HEAD?",
                                    description = "Casual music fans will know Rich Brian thanks to his breakthrough 2016 hip-hop smash 'Dat \$tick' and his subsequent critically acclaimed work.",
                                    coverUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&auto=format&fit=crop",
                                    trackCount = trendingTracks.size.coerceAtLeast(3),
                                    tracks = trendingTracks
                                )
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(newAlbums) { album ->
                                NewAlbumHeroCard(
                                    title = album.title,
                                    artist = album.artistOrOwner,
                                    tag = "New Release",
                                    artworkUrl = album.coverUrl,
                                    onClick = {
                                        selectedAlbumDetail = album
                                    }
                                )
                            }
                        }
                    }
                }

                // Section 2: "Popular Song" (Direct Screen 1 Reference: compact squircle thumbnails row)
                if (trendingTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Popular Songs",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                text = "See All",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppleDynamicBlue
                            )
                        }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(trendingTracks.take(10)) { track ->
                                    PopularSongCard(
                                        track = track,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        isPlaying = isPlaying,
                                        onPlay = { onTrackSelect(track, trendingTracks) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 3: Jump Back In / Recently Played Section
                if (recentlyPlayedTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jump Back In",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                text = "See All",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppleDynamicBlue
                            )
                        }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(recentlyPlayedTracks.take(8)) { track ->
                                    RecentlyPlayedCard(
                                        track = track,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        isPlaying = isPlaying,
                                        onPlay = { onTrackSelect(track, recentlyPlayedTracks) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 4: 3D Spatial Mastered Tracks
                if (spatialTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = null,
                                        tint = LiquidAccentCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Spatial Audio",
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF111827)
                                    )
                                }
                                Text(
                                    text = "See All",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleDynamicBlue
                                )
                            }

                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                spatialTracks.take(4).forEachIndexed { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        index = idx + 1,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        isPlaying = isPlaying,
                                        downloadItem = downloadStates[track.id],
                                        onTrackClick = { onTrackSelect(track, spatialTracks) },
                                        onDownloadClick = { downloadManager.startDownload(track) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Quick Picks & Curated Playlists
                if (curatedPlaylists.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Curated Playlists",
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827)
                                )
                                Text(
                                    text = "See All",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleDynamicBlue
                                )
                            }

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(curatedPlaylists) { playlist ->
                                    PlaylistCard(
                                        playlist = playlist,
                                        onPlay = {
                                            if (playlist.tracks.isNotEmpty()) {
                                                onTrackSelect(playlist.tracks.first(), playlist.tracks)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Recommended Artists Section
                item {
                    val recommendedArtists = listOf(
                        "The Weeknd", "Dua Lipa", "Hans Zimmer", "Billie Eilish",
                        "Post Malone", "Taylor Swift", "Coldplay", "Drake"
                    )
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Recommended Artists",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            Text(
                                text = "See All",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppleDynamicBlue
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(recommendedArtists) { artist ->
                                ArtistAvatarCard(
                                    artistName = artist,
                                    onClick = {
                                        searchQuery = artist
                                        executeSearch(artist)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateAlbumSheet) {
        CreatePlaylistBottomSheet(
            repository = repository,
            onPlaylistCreated = { newAlbum ->
                showCreateAlbumSheet = false
                curatedPlaylists = listOf(newAlbum) + curatedPlaylists
                selectedAlbumDetail = newAlbum
            },
            onDismiss = { showCreateAlbumSheet = false }
        )
    }
}

@Composable
fun NewAlbumHeroCard(
    title: String,
    artist: String,
    tag: String = "New Release",
    artworkUrl: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(220.dp)
            .height(295.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0x2E14211A))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(28.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Artwork taking upper portion
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(LiquidSurfaceDark)
            ) {
                if (artworkUrl.isNotBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Lower metadata inside the dark glass card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Text(
                    text = tag,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = LiquidAccentCyan
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title.uppercase(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = FrostWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = artist,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = FrostSilver,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun PopularSongCard(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(135.dp)
            .clickable { onPlay() }
    ) {
        Box(
            modifier = Modifier
                .size(135.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0x2E14211A))
                .border(1.dp, if (isCurrentTrack) LiquidAccentCyan else Color(0x26FFFFFF), RoundedCornerShape(20.dp))
        ) {
            AsyncImage(
                model = track.artworkUrl,
                contentDescription = track.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            if (isCurrentTrack && isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = LiquidAccentCyan,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = track.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isCurrentTrack) LiquidAccentCyan else FrostWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = track.artist,
            fontSize = 11.sp,
            color = LiquidDurationText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrendingHeroCard(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(260.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(LiquidSurfaceDark)
            .border(1.dp, if (isCurrentTrack) LiquidAccentCyan else LiquidBorderCrisp, RoundedCornerShape(20.dp))
            .clickable { onPlay() }
    ) {
        // High-res Background Artwork with dark gradient overlay
        AsyncImage(
            model = track.artworkUrl,
            contentDescription = track.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x26000000),
                            Color(0xD90A0A0C),
                            Color(0xFA0A0A0C)
                        )
                    )
                )
        )

        // Metadata & Play Action
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "TRENDING",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LiquidAccentCyan,
                        letterSpacing = 0.8.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = track.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isCurrentTrack && isPlaying) AppleDynamicBlue else Color.White)
                    .clickable { onPlay() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCurrentTrack && isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = if (isCurrentTrack && isPlaying) Color.White else Color(0xFF111827),
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun RecentlyPlayedCard(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(LiquidSurfaceDark)
            .border(1.dp, if (isCurrentTrack) LiquidAccentCyan else LiquidBorderSubtle, RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .padding(8.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(LiquidSurfaceLight)
            ) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = FrostWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                fontSize = 10.sp,
                color = LiquidDurationText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ArtistAvatarCard(
    artistName: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(LiquidSurfaceDark)
                .border(1.5.dp, LiquidBorderCrisp, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = artistName,
                tint = LiquidAccentCyan,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = artistName,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = FrostWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PlaylistCard(playlist: Playlist, onPlay: () -> Unit) {
    Box(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(LiquidSurfaceDark)
            .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(18.dp))
            .clickable { onPlay() }
            .padding(10.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(LiquidSurfaceLight)
            ) {
                if (playlist.coverUrl.isNotBlank()) {
                    AsyncImage(
                        model = playlist.coverUrl,
                        contentDescription = playlist.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = null,
                            tint = FrostSilver,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = playlist.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${playlist.trackCount} Tracks",
                fontSize = 11.sp,
                color = LiquidDurationText
            )
        }
    }
}
