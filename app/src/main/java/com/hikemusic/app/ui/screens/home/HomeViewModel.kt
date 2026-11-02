package com.hikemusic.app.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hikemusic.app.data.api.CuratedCatalog
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import com.hikemusic.app.model.Track
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class HomeViewModel(
    private val repository: MusicRepository,
    private val database: HikeMusicDatabase,
    private val networkMonitor: NetworkMonitor,
    private val downloadManager: TrackDownloadManager
) : ViewModel() {

    private val _trendingHero = MutableStateFlow<List<Track>>(emptyList())
    private var trendingPage = 0
    private val pageSize = 20

    // Immediate cached state emission: Start with initial instant state so Compose never freezes
    private val _uiState = MutableStateFlow<HomeUiState>(
        HomeUiState.Online(
            trendingHero = CuratedCatalog.TRENDING_INITIAL_TRACKS,
            recentlyPlayed = emptyList(),
            curatedPlaylists = repository.getCuratedPlaylists()
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentSearches: StateFlow<List<String>> = repository.getRecentSearchesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    init {
        observeNetworkAndState()
        fetchRemoteTrendingWithTimeout()
    }

    private fun fetchRemoteTrendingWithTimeout() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Strict 4-second timeout to guarantee UI launch never stalls
                val remoteTrending = withTimeoutOrNull(4000L) {
                    repository.getTrendingTracks()
                }
                if (!remoteTrending.isNullOrEmpty()) {
                    _trendingHero.value = remoteTrending
                }
            } catch (e: Exception) {
                Log.w("HomeViewModel", "Remote trending load timeout or failed gracefully: ${e.message}")
            }
        }
    }

    private fun observeNetworkAndState() {
        viewModelScope.launch {
            combine(
                networkMonitor.isOnline,
                networkMonitor.isManualOffline,
                database.trackDao().getAllDownloadedTracks(),
                repository.getRecentlyPlayedTracksFlow(),
                _trendingHero
            ) { isOnline, isManualOffline, downloadedEntities, recentlyPlayed, trendingHero ->
                val effectivelyOffline = !isOnline || isManualOffline
                if (effectivelyOffline) {
                    val storageBytes = downloadManager.getTotalOfflineBytes()
                    HomeUiState.OfflineVault(
                        downloadedTracks = downloadedEntities,
                        storageUsedBytes = storageBytes
                    )
                } else {
                    HomeUiState.Online(
                        trendingHero = trendingHero,
                        recentlyPlayed = recentlyPlayed.take(20),
                        curatedPlaylists = repository.getCuratedPlaylists()
                    )
                }
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun deleteQuery(query: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteSearchQuery(query)
        }
    }

    fun clearAllQueries() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllSearchQueries()
        }
    }

    fun executeSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        _isSearching.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.saveSearchQuery(trimmed)
                val results = withTimeoutOrNull(8000L) {
                    repository.searchTracks(trimmed)
                } ?: emptyList()
                _searchResults.value = results
            } catch (e: Exception) {
                when (e) {
                    is SocketTimeoutException, is UnknownHostException -> {
                        Log.w("HomeViewModel", "Search network interruption: ${e.message}")
                    }
                    else -> Log.e("HomeViewModel", "Search failed", e)
                }
                _searchResults.value = emptyList()
            } finally {
                _isSearching.value = false
            }
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
    }
}
