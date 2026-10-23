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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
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
import com.hikemusic.app.ui.components.ConnectYouTubeSheet
import com.hikemusic.app.ui.components.GlassmorphicCard
import com.hikemusic.app.ui.components.SpatialAudioBadge
import com.hikemusic.app.ui.components.TrackListItem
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
import com.hikemusic.app.ui.theme.YouTubeRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: MusicRepository,
    downloadManager: TrackDownloadManager,
    currentTrack: Track?,
    isPlaying: Boolean,
    spatialSettings: SpatialAudioSettings,
    downloadStates: Map<String, DownloadItem>,
    onTrackSelect: (Track, List<Track>) -> Unit,
    onSpatialToggle: () -> Unit,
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
    var showConnectYouTube by remember { mutableStateOf(false) }

    val savedPlaylists by repository.getSavedPlaylistsFlow().collectAsState(initial = emptyList())
    var trendingTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var curatedPlaylists by remember { mutableStateOf<List<Playlist>>(emptyList()) }
    var spatialTracks by remember { mutableStateOf<List<Track>>(emptyList()) }

    LaunchedEffect(Unit) {
        trendingTracks = repository.getTrendingTracks()
        curatedPlaylists = repository.getCuratedPlaylists()
        spatialTracks = repository.getSpatialExperienceTracks()
    }

    // Auto-fetch suggestions on typing debounce
    LaunchedEffect(searchQuery) {
        if (searchQuery.length >= 2 && isSearchActive) {
            delay(300)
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

    if (showConnectYouTube) {
        ConnectYouTubeSheet(
            repository = repository,
            onPlaylistImported = { playlist ->
                if (playlist.tracks.isNotEmpty()) {
                    onTrackSelect(playlist.tracks.first(), playlist.tracks)
                }
            },
            onDismiss = { showConnectYouTube = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
    ) {
        // App Header & Branding (LastWave style)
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
                    color = TextMuted,
                    letterSpacing = 1.2.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Connect YouTube Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(GlassSurface)
                        .border(1.dp, GlassBorderSubtle, RoundedCornerShape(20.dp))
                        .clickable { showConnectYouTube = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(YouTubeRed)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Connect YouTube",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FrostWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Spatial Audio Pill Button
                SpatialAudioBadge(
                    settings = spatialSettings,
                    onToggle = onSpatialToggle
                )
            }
        }

        // Search Bar (Frosted Glass Pill)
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
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = FrostSilver,
                        modifier = Modifier.size(18.dp)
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
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear Search",
                                tint = FrostSilver,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { executeSearch(searchQuery) }),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    containerColor = ObsidianCard,
                    focusedBorderColor = FrostWhite,
                    unfocusedBorderColor = GlassBorderSubtle,
                    focusedTextColor = TextPureWhite,
                    unfocusedTextColor = TextPureWhite
                )
            )
        }

        // Suggestions Dropdown
        if (suggestions.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ObsidianElevated)
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(14.dp))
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
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = item,
                            fontSize = 13.sp,
                            color = FrostSilver
                        )
                    }
                }
            }
        }

        // Main Content Area
        if (isSearchActive && searchQuery.isNotBlank()) {
            // Search Results Mode
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = FrostWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(32.dp)
                    )
                }
            } else if (searchResults.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No results found for \"$searchQuery\"",
                        color = TextMuted,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item {
                        Text(
                            text = "SEARCH RESULTS (${searchResults.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostSilver,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    }
                    items(searchResults) { track ->
                        TrackListItem(
                            track = track,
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
            // Default Discovery Feed
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
            ) {
                // Connected YouTube Banner / Carousel
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    if (savedPlaylists.isNotEmpty()) {
                        SectionHeader(title = "Connected YouTube Playlists", onActionClick = { showConnectYouTube = true }, actionLabel = "+ Add")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(savedPlaylists) { pl ->
                                PlaylistCard(
                                    playlist = pl,
                                    onPlay = {
                                        if (pl.tracks.isNotEmpty()) {
                                            onTrackSelect(pl.tracks.first(), pl.tracks)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        // YouTube Connect Prompt Card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp)
                        ) {
                            GlassmorphicCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showConnectYouTube = true }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(YouTubeRed.copy(alpha = 0.15f))
                                            .border(1.dp, YouTubeRed.copy(alpha = 0.4f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            tint = YouTubeRed,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Connect YouTube Music",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPureWhite
                                        )
                                        Text(
                                            text = "Sync & stream your playlists directly in HikeMusic",
                                            fontSize = 12.sp,
                                            color = TextMuted
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(GlassSurfaceElevated)
                                            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "Connect",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = FrostWhite
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3D Spatial Audio Virtualizer Promo Glass Card
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                    ) {
                        GlassmorphicCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenSpatialSheet() }
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (spatialSettings.isEnabled) FrostWhite else TextMuted)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = if (spatialSettings.isEnabled) "3D SOUNDSTAGE ACTIVE" else "STEREO SOUNDSTAGE",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (spatialSettings.isEnabled) FrostWhite else TextMuted,
                                            letterSpacing = 1.sp
                                        )
                                    }

                                    Icon(
                                        imageVector = Icons.Default.SurroundSound,
                                        contentDescription = null,
                                        tint = FrostWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "3D Spatial Virtualizer & Acoustic Engine",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPureWhite
                                )
                                Text(
                                    text = "Emulates multi-channel Dolby Atmos soundstage widening and sub-bass depth over any headphones.",
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(top = 4.dp)
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "Tap to configure soundstage →",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostSilver
                                )
                            }
                        }
                    }
                }

                // 3D Spatial Audio Experience Showcase
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    SectionHeader(title = "3D Spatial Soundstage Showcase")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(spatialTracks) { track ->
                            SpatialTrackCard(
                                track = track,
                                onPlay = { onTrackSelect(track, spatialTracks) }
                            )
                        }
                    }
                }

                // Curated Playlists
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionHeader(title = "Curated Selections")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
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

                // Trending Streams
                item {
                    Spacer(modifier = Modifier.height(18.dp))
                    SectionHeader(title = "Trending Streams")
                }

                items(trendingTracks) { track ->
                    Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)) {
                        TrackListItem(
                            track = track,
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

@Composable
fun SectionHeader(
    title: String,
    onActionClick: (() -> Unit)? = null,
    actionLabel: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = FrostWhite
        )
        if (onActionClick != null && actionLabel != null) {
            Text(
                text = actionLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = FrostSilver,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onActionClick() }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun SpatialTrackCard(track: Track, onPlay: () -> Unit) {
    Box(
        modifier = Modifier
            .width(148.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .padding(8.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(132.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated)
            ) {
                AsyncImage(
                    model = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(FrostWhite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = ObsidianBase,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = track.title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                fontSize = 11.sp,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PlaylistCard(playlist: Playlist, onPlay: () -> Unit) {
    Box(
        modifier = Modifier
            .width(152.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ObsidianCard)
            .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
            .clickable { onPlay() }
            .padding(8.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianElevated)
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
                            imageVector = Icons.Default.PlayCircle,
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
                fontWeight = FontWeight.SemiBold,
                color = TextPureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${playlist.trackCount} Tracks",
                fontSize = 11.sp,
                color = FrostSilver
            )
        }
    }
}
