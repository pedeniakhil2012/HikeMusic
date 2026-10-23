package com.hikemusic.app.ui.screens.home

import com.hikemusic.app.data.local.entities.TrackEntity
import com.hikemusic.app.model.Playlist
import com.hikemusic.app.model.Track

sealed interface HomeUiState {
    data class Online(
        val trendingHero: List<Track>,
        val recentlyPlayed: List<Track>,
        val curatedPlaylists: List<Playlist>
    ) : HomeUiState

    data class OfflineVault(
        val downloadedTracks: List<TrackEntity>,
        val storageUsedBytes: Long
    ) : HomeUiState

    object Loading : HomeUiState
}
