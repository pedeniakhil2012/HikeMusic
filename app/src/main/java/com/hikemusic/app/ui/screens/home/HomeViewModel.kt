package com.hikemusic.app.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import com.hikemusic.app.model.Playlist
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
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class HomeViewModel(
    private val repository: MusicRepository,
    private val database: HikeMusicDatabase,
    private val networkMonitor: NetworkMonitor,
    private val downloadManager: TrackDownloadManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentSearches: StateFlow<List<String>> = repository.getRecentSearchesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchResults = MutableStateFlow<List<Track>>(emptyList())
    val searchResults: StateFlow<List<Track>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    init {
        observeNetworkAndState()
    }

    private fun observeNetworkAndState() {
        viewModelScope.launch {
            combine(
                networkMonitor.isOnline,
                networkMonitor.isManualOffline,
                database.trackDao().getAllDownloadedTracks(),
                repository.getRecentlyPlayedTracksFlow()
            ) { isOnline, isManualOffline, downloadedEntities, recentlyPlayed ->
                val effectivelyOffline = !isOnline || isManualOffline
                if (effectivelyOffline) {
                    val storageBytes = downloadManager.getTotalOfflineBytes()
                    HomeUiState.OfflineVault(
                        downloadedTracks = downloadedEntities,
                        storageUsedBytes = storageBytes
                    )
                } else {
                    try {
                        val trending = try {
                            repository.getTrendingTracks()
                        } catch (e: Exception) {
                            emptyList()
                        }
                        val curated = repository.getCuratedPlaylists()
                        HomeUiState.Online(
                            trendingHero = trending,
                            recentlyPlayed = recentlyPlayed.take(20),
                            curatedPlaylists = curated
                        )
                    } catch (e: Exception) {
                        Log.w("HomeViewModel", "Network error in online state, falling back to offline vault", e)
                        HomeUiState.OfflineVault(
                            downloadedTracks = downloadedEntities,
                            storageUsedBytes = downloadManager.getTotalOfflineBytes()
                        )
                    }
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
        viewModelScope.launch {
            try {
                repository.saveSearchQuery(trimmed)
                val results = repository.searchTracks(trimmed)
                _searchResults.value = results
            } catch (e: Exception) {
                when (e) {
                    is SocketTimeoutException, is UnknownHostException -> {
                        Log.w("HomeViewModel", "Search network interruption, returning local fallback", e)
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
