package com.hikemusic.app.ui.screens.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.LiquidSurfaceLight
import com.hikemusic.app.ui.theme.TextPureWhite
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
    onTrackSelect: (Track, List<Track>) -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSpatialSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    var searchQuery by remember { mutableStateOf("") }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchResults by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isSearchActive by remember { mutableStateOf(false) }

    val savedPlaylists by repository.getSavedPlaylistsFlow().collectAsState(initial = emptyList())
    var trendingTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var curatedPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var spatialTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    LaunchedEffect(Unit) {
        trendingTracks = repository.getTrendingTracks()
        curatedPlaylists = repository.getCuratedPlaylists()
        spatialTracks = repository.getSpatialExperienceTracks()
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.length >= 2 && isSearchActive) {
            delay(280)
            suggestions = repository.getQuerySuggestions(searchQuery)
        } else {
            suggestions = emptyList()
        }
    }

    fun executeSearch(query: String) {
        if (query.isBlank()) return
        focusManager.clearFocus()
        isSearching = true
        isSearchActive = true
        suggestions = emptyList()
        scope.launch {
            searchResults = repository.searchTracks(query)
            isSearching = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas)
    ) {
        // App Header: Liquid Glass Branding + Profile Chip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Hike",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = FrostWhite,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "Music",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light,
                        color = FrostSilver,
                        letterSpacing = (-0.5).sp
                    )
                }
                Text(
                    text = "LIQUID GLASS AUDIO",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LiquidDurationText,
                    letterSpacing = 1.2.sp
                )
            }

            // Top Profile Chip (Displays Avatar + Name if Logged in, or Icons.Rounded.AccountCircle with "Guest" badge)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(LiquidPillBackground)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(22.dp))
                    .clickable { onOpenAccount() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (userSession.isLoggedIn && !userSession.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = userSession.avatarUrl,
                            contentDescription = userSession.displayName,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .border(1.dp, LiquidAccentCyan, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = "Guest",
                            tint = LiquidAccentCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = if (userSession.isLoggedIn) userSession.shortName else "Guest",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = FrostWhite
                    )
                }
            }
        }

        // Search Bar (Liquid Glass Translucent Pill)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    if (it.isNotBlank()) isSearchActive = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp)),
                placeholder = {
                    Text(
                        text = "Search songs, artists, Dolby 3D tracks...",
                        color = LiquidDurationText,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = FrostSilver,
                        modifier = Modifier.size(20.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchResults = emptyList()
                            suggestions = emptyList()
                            isSearchActive = false
                            focusManager.clearFocus()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = "Clear",
                                tint = FrostSilver,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { executeSearch(searchQuery) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TextPureWhite,
                    unfocusedTextColor = TextPureWhite,
                    focusedContainerColor = LiquidSurfaceDark,
                    unfocusedContainerColor = LiquidSurfaceDark,
                    focusedBorderColor = LiquidAccentCyan,
                    unfocusedBorderColor = LiquidBorderSubtle
                )
            )
        }

        // Autocomplete Suggestions Dropdown
        if (suggestions.isNotEmpty()) {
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

        // Main Content Area
        if (isSearchActive && (isSearching || searchResults.isNotEmpty())) {
            // SEARCH RESULTS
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
                            onTrackClick = { onTrackSelect(track, searchResults) },
                            onDownloadClick = { downloadManager.startDownload(track) }
                        )
                    }
                }
            }
        } else {
            // DISCOVERY HOME FEED
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                // 1. Curated Playlists Carousel
                if (curatedPlaylists.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 10.dp)) {
                            Text(
                                text = "CURATED AUDIO EXPERIENCES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp,
                                color = LiquidDurationText,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )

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

                // 2. Spatial 3D Masterpieces
                if (spatialTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 20.dp)) {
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
                                        text = "3D SPATIAL AUDIO MASTERED",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = LiquidDurationText
                                    )
                                }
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

                // 3. Trending YouTube Hits
                if (trendingTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            Text(
                                text = "GLOBAL TRENDING HITS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.2.sp,
                                color = LiquidDurationText,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                            )

                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                trendingTracks.take(10).forEachIndexed { idx, track ->
                                    TrackListItem(
                                        track = track,
                                        index = idx + 1,
                                        isCurrentTrack = currentTrack?.id == track.id,
                                        isPlaying = isPlaying,
                                        downloadItem = downloadStates[track.id],
                                        onTrackClick = { onTrackSelect(track, trendingTracks) },
                                        onDownloadClick = { downloadManager.startDownload(track) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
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
