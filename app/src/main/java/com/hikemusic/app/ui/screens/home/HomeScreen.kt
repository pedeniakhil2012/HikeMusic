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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.hikemusic.app.ui.components.AlbumDetailView
import com.hikemusic.app.ui.components.CreatePlaylistBottomSheet
import com.hikemusic.app.ui.components.GlassSearchBar
import com.hikemusic.app.recommendation.MusicTasteRecommender
import com.hikemusic.app.stats.UserStatsManager
import com.hikemusic.app.ui.components.TrackListItem
import com.hikemusic.app.ui.components.UserAvatarHeader
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.HikeTheme
import com.hikemusic.app.ui.theme.ArtworkShape
import com.hikemusic.app.ui.theme.BadgePillShape
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.HeroCardShape
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidControlPlay
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidPillElevated
import com.hikemusic.app.ui.theme.LiquidSurfaceCard
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.LiquidSurfaceLight
import com.hikemusic.app.ui.theme.NowPlayingCardShape
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.ui.theme.TrackRowShape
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
    onOpenSearch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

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

    var selectedMoodChip by remember { mutableStateOf<String?>(null) }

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
    val favoriteTracks by repository.getFavoriteTracksFlow().collectAsState(initial = emptyList())

    val statsManager = remember { UserStatsManager.getInstance(context) }
    val userStats by statsManager.stats.collectAsState()

    var selectedTasteFilter by remember {
        mutableStateOf(MusicTasteRecommender.getPreferredLanguage(context))
    }

    val tasteProfile = remember(favoriteTracks, recentlyPlayedTracks, userStats.topArtist) {
        MusicTasteRecommender.analyzeTaste(
            favoriteTracks = favoriteTracks,
            recentTracks = recentlyPlayedTracks,
            statsTopArtist = userStats.topArtist
        )
    }

    var recommendedTracks by remember { mutableStateOf<List<Track>>(emptyList()) }
    var isRecommendationsLoading by remember { mutableStateOf(false) }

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

    LaunchedEffect(selectedTasteFilter, tasteProfile.dominantLanguage, tasteProfile.topArtists.firstOrNull(), isEffectivelyOffline) {
        if (!isEffectivelyOffline) {
            isRecommendationsLoading = true
            recommendedTracks = MusicTasteRecommender.fetchRecommendations(
                tasteProfile = tasteProfile,
                selectedLanguage = if (selectedTasteFilter == "For You") null else selectedTasteFilter,
                repository = repository
            )
            isRecommendationsLoading = false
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
    BackHandler(enabled = selectedAlbumDetail != null || (hasPerformedSearch && searchQuery.isNotBlank()) || (!initialSearchFocus && isSearchFocused) || selectedMoodChip != null) {
        if (selectedAlbumDetail != null) {
            selectedAlbumDetail = null
        } else if (hasPerformedSearch && searchQuery.isNotBlank()) {
            hasPerformedSearch = false
            searchResults = emptyList()
            searchQuery = ""
            focusManager.clearFocus()
        } else if (!initialSearchFocus && isSearchFocused) {
            isSearchFocused = false
            focusManager.clearFocus()
        } else if (selectedMoodChip != null) {
            selectedMoodChip = null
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
        // LastWave Expressive Top Header
        val calendar = remember { java.util.Calendar.getInstance() }
        val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour in 5..11 -> "Good Morning"
            hour in 12..16 -> "Good Afternoon"
            hour in 17..21 -> "Good Evening"
            else -> "Late Night Chill"
        }
        val greetingEmoji = when {
            hour in 5..11 -> "☀️"
            hour in 12..16 -> "⛅"
            hour in 17..21 -> "🌇"
            else -> "🌙"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Frosted Greeting Pill Badge
            Box(
                modifier = Modifier
                    .clip(BadgePillShape)
                    .background(HikeTheme.colors.cardBackground)
                    .border(1.dp, HikeTheme.colors.cardBorder, BadgePillShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = greetingEmoji,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (userSession.isLoggedIn && userSession.displayName.isNotBlank()) {
                            "$greeting, ${userSession.displayName}"
                        } else {
                            greeting
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = HikeTheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Right Frosted Circle Action Icons (Search & Account/Settings)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Trigger Icon
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(elevation = 6.dp, shape = CircleShape, spotColor = Color(0x33007AFF), ambientColor = Color(0x1A000000))
                        .clip(CircleShape)
                        .background(HikeTheme.colors.cardBackground)
                        .border(1.dp, HikeTheme.colors.cardBorder, CircleShape)
                        .clickable {
                            if (onOpenSearch != null && !initialSearchFocus) {
                                onOpenSearch()
                            } else {
                                isSearchFocused = true
                                try {
                                    searchFocusRequester.requestFocus()
                                } catch (_: Exception) {}
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = HikeTheme.colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Account Avatar Icon
                UserAvatarHeader(
                    userProfile = userSession.userProfile,
                    isGuest = !userSession.isLoggedIn,
                    onClick = onOpenAccount
                )
            }
        }

        // Section 1: Quick Search Tags Carousel
        val quickSearchTags = listOf(
            "🔥 Trending",
            "💖 Romantic Hits",
            "⚡ Workout Beats",
            "🎧 Lo-Fi Chill",
            "✨ Party Mix",
            "🧠 Deep Focus",
            "🌙 Late Night",
            "🚀 Top 50 Global",
            "🎸 Acoustic"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            items(quickSearchTags) { tag ->
                val cleanQuery = tag.replace(Regex("^[\\p{So}\\p{Sk}\\p{Sm}\\p{Sc}\\p{P}]+\\s*"), "").trim()
                val isSelected = hasPerformedSearch && searchQuery.equals(cleanQuery, ignoreCase = true)

                Box(
                    modifier = Modifier
                        .clip(BadgePillShape)
                        .background(
                            if (isSelected) {
                                if (HikeTheme.colors.isLight) Color(0x280067D9) else Color(0x400067D9)
                            } else {
                                HikeTheme.colors.cardBackground
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) Color(0xFF0067D9) else HikeTheme.colors.cardBorder,
                            shape = BadgePillShape
                        )
                        .clickable {
                            searchQuery = cleanQuery
                            executeSearch(cleanQuery)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = tag,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) Color(0xFF0067D9) else HikeTheme.colors.textPrimary
                    )
                }
            }
        }

        // Section 1.A: Offline Mode Indicator Banner (When Offline)
        AnimatedVisibility(visible = isEffectivelyOffline) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp)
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

        // Section 2: Taste & Language Discovery Chips (LastWave Liquid Glass FeedChips)
        val tasteChips = listOf(
            "For You", "Hindi", "Telugu", "English", "Punjabi", "Tamil", "Lo-Fi", "Spatial Audio", "+ Create"
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            items(tasteChips) { chip ->
                val isSelected = selectedTasteFilter == chip
                val isCreate = chip == "+ Create"

                val chipBackground = when {
                    isSelected -> if (HikeTheme.colors.isLight) Color(0x200067D9) else Color(0x350067D9)
                    isCreate -> if (HikeTheme.colors.isLight) Color(0x120067D9) else Color(0x200067D9)
                    else -> HikeTheme.colors.cardBackground
                }

                val chipBorder = when {
                    isSelected -> if (HikeTheme.colors.isLight) Color(0x600067D9) else Color(0x700067D9)
                    isCreate -> if (HikeTheme.colors.isLight) Color(0x350067D9) else Color(0x450067D9)
                    else -> HikeTheme.colors.cardBorder
                }

                val chipTextColor = when {
                    isSelected -> if (HikeTheme.colors.isLight) Color(0xFF0067D9) else Color(0xFF64B5F6)
                    isCreate -> if (HikeTheme.colors.isLight) Color(0xFF0067D9) else Color(0xFF64B5F6)
                    else -> HikeTheme.colors.textPrimary
                }

                Box(
                    modifier = Modifier
                        .clip(BadgePillShape)
                        .background(chipBackground)
                        .border(1.dp, chipBorder, BadgePillShape)
                        .clickable {
                            if (isCreate) {
                                showCreateAlbumSheet = true
                            } else {
                                selectedTasteFilter = chip
                                MusicTasteRecommender.setPreferredLanguage(context, chip)
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = chip,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected || isCreate) FontWeight.Bold else FontWeight.Medium,
                        color = chipTextColor
                    )
                }
            }
        }

        // Search Bar (Permanently visible on Search tab or when focused/active on Home)
        val isSearchBarVisible = initialSearchFocus || isSearchFocused || hasPerformedSearch
        if (isSearchBarVisible) {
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
        }

        // Section 2.A: Recent Searches Log (Always shown when query is blank and recent searches exist)
        val showSearchLog = searchQuery.isBlank() && (initialSearchFocus || isSearchFocused || hasPerformedSearch)
        if (showSearchLog && recentSearches.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(TrackRowShape)
                    .background(HikeTheme.colors.cardBackground)
                    .border(1.dp, HikeTheme.colors.cardBorder, TrackRowShape)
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
                        onClick = { scope.launch { repository.clearAllSearchQueries() } }
                    ) {
                        Text(
                            text = "Clear All",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = LiquidAccentCyan
                        )
                    }
                }

                recentSearches.take(8).forEach { historyQuery ->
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
                                color = HikeTheme.colors.textPrimary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { scope.launch { repository.deleteSearchQuery(historyQuery) } },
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

        // Section 2.B: Live Autocomplete Suggestions
        if (suggestions.isNotEmpty() && !isEffectivelyOffline) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
                    .clip(TrackRowShape)
                    .background(HikeTheme.colors.cardBackground)
                    .border(1.dp, HikeTheme.colors.cardBorder, TrackRowShape)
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
                            color = HikeTheme.colors.textPrimary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        // MAIN CONTENT SCROLL AREA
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
                        contentPadding = PaddingValues(bottom = 150.dp)
                    ) {
                        itemsIndexed(searchResults) { index, track ->
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
                                onTrackClick = { onTrackSelect(track, listOf(track)) },
                                onDownloadClick = { downloadManager.startDownload(track) },
                                onOptionsClick = if (onAddToPlaylist != null) { { onAddToPlaylist(track) } } else null
                            )
                        }
                    }
                }
            }
        } else if (initialSearchFocus) {
            // DEDICATED SEARCH TAB LANDING (Empty State & Explore Categories)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentPadding = PaddingValues(bottom = 150.dp)
            ) {
                if (recentSearches.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = LiquidDurationText,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Search for songs, artists, or paste YouTube links",
                                    color = FrostSilver,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "EXPLORE CATEGORIES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = LiquidDurationText,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp)
                    )
                }
                val categories = listOf(
                    "Trending Songs", "Bollywood Hits", "Top 50 Global", "Punjabi Hits",
                    "Hip-Hop & Rap", "Lo-Fi Beats", "Acoustic & Indie", "EDM & Dance",
                    "Relax & Chill", "Workout Motivation", "Focus & Study", "Rock Classics"
                )
                items(categories.chunked(2)) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { category ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(TrackRowShape)
                                    .background(LiquidSurfaceDark)
                                    .border(1.dp, LiquidBorderCrisp, TrackRowShape)
                                    .clickable {
                                        searchQuery = category
                                        executeSearch(category)
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = LiquidAccentCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = category,
                                        color = FrostWhite,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else if (isEffectivelyOffline) {
            // OFFLINE DOWNLOADED VAULT VIEW
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 150.dp)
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
                    }
                }

                if (downloadedTracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 50.dp, horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = FrostSilver,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No Offline Tracks Available",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FrostWhite
                                )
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
                                onDownloadClick = { }
                            )
                        }
                    }
                }
            }
        } else {
            // ONLINE FEED SCREEN (Pure LastWave-Native layout)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 150.dp)
            ) {
                // 1. Featured Spotlight Hero Card (28dp Squircle HeroCardShape)
                val spotlightTrack = trendingTracks.firstOrNull() ?: currentTrack
                if (spotlightTrack != null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .height(210.dp)
                                .shadow(elevation = 12.dp, shape = HeroCardShape, spotColor = AppleDynamicBlue.copy(alpha = 0.25f), ambientColor = Color(0x1A000000))
                                .clip(HeroCardShape)
                                .background(LiquidSurfaceDark)
                                .border(1.dp, LiquidBorderCrisp, HeroCardShape)
                                .clickable { onTrackSelect(spotlightTrack, trendingTracks.ifEmpty { listOf(spotlightTrack) }) }
                        ) {
                            // Backdrop cover artwork
                            AsyncImage(
                                model = spotlightTrack.artworkUrl,
                                contentDescription = spotlightTrack.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            // Glass scrim overlay
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x33000000),
                                                Color(0x99000000),
                                                Color(0xEA000000)
                                            )
                                        )
                                    )
                            )

                            // Spotlight Content
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Top row: Tag + Animated Wave
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(BadgePillShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color(0x550067D9), Color(0x330067D9))
                                                )
                                            )
                                            .border(1.dp, Color(0x770067D9), BadgePillShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "FEATURED SPOTLIGHT",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.1.sp,
                                            color = Color.White
                                        )
                                    }

                                    if (isPlaying && currentTrack?.id == spotlightTrack.id) {
                                        Icon(
                                            imageVector = Icons.Rounded.GraphicEq,
                                            contentDescription = "Playing",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // Bottom row: Track title + Artist + Play Pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = spotlightTrack.title,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = spotlightTrack.artist,
                                            fontSize = 13.sp,
                                            color = Color.White.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(AppleDynamicBlue)
                                            .shadow(elevation = 6.dp, shape = CircleShape)
                                            .clickable { onTrackSelect(spotlightTrack, trendingTracks.ifEmpty { listOf(spotlightTrack) }) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isPlaying && currentTrack?.id == spotlightTrack.id) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                            contentDescription = "Play",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 1.B: Taste-Based Personalized Recommendations ("Made For You / Based on Your Taste")
                if (recommendedTracks.isNotEmpty()) {
                    item(key = "taste_recommendations_header") {
                        Column(modifier = Modifier.padding(top = 16.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (selectedTasteFilter == "For You") "Made For You" else "$selectedTasteFilter Hits",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = HikeTheme.colors.textPrimary
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (HikeTheme.colors.isLight) Color(0x200067D9) else Color(0x350067D9)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (HikeTheme.colors.isLight) Color(0x600067D9) else Color(0x700067D9),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (selectedTasteFilter == "For You") tasteProfile.dominantLanguage.uppercase() else selectedTasteFilter.uppercase(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (HikeTheme.colors.isLight) Color(0xFF0067D9) else Color(0xFF64B5F6)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (selectedTasteFilter == "For You") {
                                            "Based on your favorites • ${tasteProfile.tasteSummary}"
                                        } else {
                                            "Top trending songs in $selectedTasteFilter"
                                        },
                                        fontSize = 12.sp,
                                        color = HikeTheme.colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Text(
                                    text = "Play All",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (HikeTheme.colors.isLight) Color(0xFF0067D9) else Color(0xFF64B5F6),
                                    modifier = Modifier.clickable {
                                        if (recommendedTracks.isNotEmpty()) {
                                            onTrackSelect(recommendedTracks.first(), recommendedTracks)
                                        }
                                    }
                                )
                            }

                            // Horizontal Cards of Recommended Tracks (LastWave Squircle style)
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(recommendedTracks.take(8)) { recTrack ->
                                    Box(
                                        modifier = Modifier
                                            .width(140.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(HikeTheme.colors.cardBackground)
                                            .border(1.dp, HikeTheme.colors.cardBorder, RoundedCornerShape(20.dp))
                                            .clickable { onTrackSelect(recTrack, recommendedTracks) }
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Box(
                                                modifier = Modifier
                                                    .size(124.dp)
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(HikeTheme.colors.canvasElevated)
                                            ) {
                                                AsyncImage(
                                                    model = recTrack.artworkUrl,
                                                    contentDescription = recTrack.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                                // Mini play pill overlay on bottom-right of artwork
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(6.dp)
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xCC000000))
                                                        .border(1.dp, Color(0x66FFFFFF), CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PlayArrow,
                                                        contentDescription = "Play",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = recTrack.title,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = HikeTheme.colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = recTrack.artist,
                                                fontSize = 11.sp,
                                                color = HikeTheme.colors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Quick Play 2x2 Grid (Recently Played, Top Hits, Daily Mix, Loved Tracks)
                item {
                    Column(modifier = Modifier.padding(top = 14.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Quick Play",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = HikeTheme.colors.textPrimary
                            )
                        }

                        val quickTiles = listOf(
                            Triple("Recently Played", Icons.Rounded.History, recentlyPlayedTracks.firstOrNull()?.artworkUrl),
                            Triple("Top Hits", Icons.Rounded.Whatshot, trendingTracks.getOrNull(1)?.artworkUrl),
                            Triple("Daily Mix", Icons.AutoMirrored.Rounded.QueueMusic, trendingTracks.getOrNull(2)?.artworkUrl),
                            Triple("Loved Songs", Icons.Rounded.Favorite, trendingTracks.getOrNull(3)?.artworkUrl)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickPlayTile(
                                title = quickTiles[0].first,
                                icon = quickTiles[0].second,
                                artworkUrl = quickTiles[0].third,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (recentlyPlayedTracks.isNotEmpty()) {
                                        onTrackSelect(recentlyPlayedTracks.first(), recentlyPlayedTracks)
                                    }
                                }
                            )
                            QuickPlayTile(
                                title = quickTiles[1].first,
                                icon = quickTiles[1].second,
                                artworkUrl = quickTiles[1].third,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (trendingTracks.isNotEmpty()) {
                                        onTrackSelect(trendingTracks.first(), trendingTracks)
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickPlayTile(
                                title = quickTiles[2].first,
                                icon = quickTiles[2].second,
                                artworkUrl = quickTiles[2].third,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (trendingTracks.size > 2) {
                                        onTrackSelect(trendingTracks[2], trendingTracks)
                                    }
                                }
                            )
                            QuickPlayTile(
                                title = quickTiles[3].first,
                                icon = quickTiles[3].second,
                                artworkUrl = quickTiles[3].third,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    if (trendingTracks.size > 3) {
                                        onTrackSelect(trendingTracks[3], trendingTracks)
                                    }
                                }
                            )
                        }
                    }
                }

                // 3. New Albums & Playlists Shelf with "+ Create" Button
                item {
                    Column(modifier = Modifier.padding(top = 22.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "New Albums",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = HikeTheme.colors.textPrimary
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(BadgePillShape)
                                        .background(AppleDynamicBlue.copy(alpha = 0.15f))
                                        .border(1.dp, AppleDynamicBlue.copy(alpha = 0.35f), BadgePillShape)
                                        .clickable { showCreateAlbumSheet = true }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = "Create",
                                            tint = AppleDynamicBlue,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Create",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = AppleDynamicBlue
                                        )
                                    }
                                }
                            }
                        }

                        val albumList = if (curatedPlaylists.isNotEmpty()) {
                            curatedPlaylists
                        } else {
                            listOf(
                                Playlist(
                                    id = "album_rich_brian",
                                    title = "WHERE IS MY HEAD?",
                                    description = "Rich Brian's new electronic & hip-hop masterpiece",
                                    coverUrl = "https://images.unsplash.com/photo-1511671782779-c97d3d27a1d4?w=800&auto=format&fit=crop",
                                    trackCount = trendingTracks.size.coerceAtLeast(3),
                                    tracks = trendingTracks
                                )
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(albumList) { album ->
                                LastWaveAlbumCard(
                                    title = album.title,
                                    artist = album.artistOrOwner,
                                    artworkUrl = album.coverUrl,
                                    trackCount = album.trackCount,
                                    onClick = { selectedAlbumDetail = album }
                                )
                            }
                        }
                    }
                }

                // 4. Trending & Quick Picks (18dp Squircle Track Rows)
                if (trendingTracks.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 22.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Quick Picks",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HikeTheme.colors.textPrimary
                                )
                                Text(
                                    text = "See All",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppleDynamicBlue,
                                    modifier = Modifier.clickable {
                                        searchQuery = "Popular"
                                        executeSearch("Popular")
                                    }
                                )
                            }
                        }
                    }

                    itemsIndexed(trendingTracks.take(12)) { index, track ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)) {
                            TrackListItem(
                                track = track,
                                index = index + 1,
                                isCurrentTrack = currentTrack?.id == track.id,
                                isPlaying = isPlaying,
                                downloadItem = downloadStates[track.id],
                                onTrackClick = { onTrackSelect(track, trendingTracks) },
                                onDownloadClick = { downloadManager.startDownload(track) },
                                onOptionsClick = if (onAddToPlaylist != null) { { onAddToPlaylist(track) } } else null
                            )
                        }
                    }
                }

                // 5. 3D Spatial Audio Experience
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
                                        text = "Spatial Audio Experience",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HikeTheme.colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    itemsIndexed(spatialTracks.take(4)) { idx, track ->
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 3.dp)) {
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
fun QuickPlayTile(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    artworkUrl: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(58.dp)
            .clip(TrackRowShape)
            .background(LiquidSurfaceCard)
            .border(1.dp, LiquidBorderCrisp, TrackRowShape)
            .clickable { onClick() }
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(ArtworkShape)
                    .background(LiquidSurfaceDark),
                contentAlignment = Alignment.Center
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = AppleDynamicBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = HikeTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun LastWaveAlbumCard(
    title: String,
    artist: String,
    artworkUrl: String,
    trackCount: Int,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(160.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .shadow(elevation = 6.dp, shape = NowPlayingCardShape, spotColor = AppleDynamicBlue.copy(alpha = 0.15f))
                .clip(NowPlayingCardShape)
                .background(LiquidSurfaceDark)
                .border(1.dp, LiquidBorderCrisp, NowPlayingCardShape)
        ) {
            if (artworkUrl.isNotBlank()) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = FrostSilver,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = HikeTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "$artist • $trackCount songs",
            fontSize = 12.sp,
            color = LiquidDurationText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
