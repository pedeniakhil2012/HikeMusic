package com.hikemusic.app.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hikemusic.app.data.sync.SyncRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CloudSyncStatus {
    SYNCED_CLOUD,
    SYNCING,
    GUEST_LOCAL
}

class UserProfileViewModel(
    val googleAuthManager: GoogleAuthManager,
    val syncRepository: SyncRepository
) : ViewModel() {

    val userState: StateFlow<UserState> = googleAuthManager.userState

    val isSyncing: StateFlow<Boolean> = syncRepository.isSyncing

    val syncStatus: StateFlow<CloudSyncStatus> = combine(
        userState,
        isSyncing
    ) { user, syncing ->
        when {
            syncing -> CloudSyncStatus.SYNCING
            user is UserState.LoggedIn -> CloudSyncStatus.SYNCED_CLOUD
            else -> CloudSyncStatus.GUEST_LOCAL
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CloudSyncStatus.GUEST_LOCAL)

    fun signIn(account: GoogleAccountPayload) {
        viewModelScope.launch {
            googleAuthManager.signInWithGoogle(account)
        }
    }

    fun handleGoogleSignInResult(credential: androidx.credentials.CustomCredential) {
        viewModelScope.launch {
            googleAuthManager.handleGoogleSignInResult(credential)
        }
    }

    fun switchAccount(account: GoogleAccountPayload) {
        viewModelScope.launch {
            googleAuthManager.switchAccount(account)
        }
    }

    fun signOut() {
        viewModelScope.launch {
            googleAuthManager.signOut()
        }
    }

    fun checkProfileUpdates(freshFetcher: suspend () -> GoogleAccountPayload?) {
        viewModelScope.launch {
            googleAuthManager.checkProfileUpdates(freshFetcher)
        }
    }
}
