package com.hikemusic.app.auth

import android.content.Context
import android.util.Log
import coil.imageLoader
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.data.sync.CloudUserDocument
import com.hikemusic.app.data.sync.SyncRepository
import com.hikemusic.app.data.sync.SyncResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class GoogleAccountPayload(
    val userId: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val idToken: String? = null
)

sealed interface UserState {
    object Guest : UserState

    data class LoggedIn(
        val userId: String,
        val displayName: String,
        val email: String,
        val photoUrl: String,
        val lastSyncedAt: Long = System.currentTimeMillis()
    ) : UserState
}

class GoogleAuthManager(
    private val context: Context,
    private val authRepository: AuthRepository,
    private val syncRepository: SyncRepository
) {
    private val TAG = "GoogleAuthManager"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _userState = MutableStateFlow<UserState>(UserState.Guest)
    val userState: StateFlow<UserState> = _userState.asStateFlow()

    init {
        // Sync with existing session on launch
        val current = authRepository.session.value
        if (current.isLoggedIn && !current.email.isNullOrBlank()) {
            _userState.value = UserState.LoggedIn(
                userId = current.userId,
                displayName = current.displayName,
                email = current.email,
                photoUrl = current.avatarUrl ?: ""
            )
        }
    }

    /**
     * Authenticates with Google, extracts credentials, saves user metadata in cloud,
     * and triggers automatic multi-device restoration.
     */
    suspend fun signInWithGoogle(account: GoogleAccountPayload): SyncResult = withContext(Dispatchers.IO) {
        Log.i(TAG, "Signing in with Google Account: ${account.email}")

        // 1. Update internal state
        val loggedInState = UserState.LoggedIn(
            userId = account.userId,
            displayName = account.displayName,
            email = account.email,
            photoUrl = account.photoUrl
        )
        _userState.value = loggedInState

        // 2. Persist session in AuthRepository
        authRepository.connectGoogle(
            displayName = account.displayName,
            email = account.email,
            avatarUrl = account.photoUrl,
            token = account.idToken
        )

        // 3. Save / Update User document in Cloud
        syncRepository.cloudClient.saveUserDocument(
            CloudUserDocument(
                userId = account.userId,
                email = account.email,
                displayName = account.displayName,
                photoUrl = account.photoUrl
            )
        )

        // 4. Multi-Device Restoration: pull down cloud history for this account
        syncRepository.restoreCloudDataOnLogin(account.userId)
    }

    /**
     * Automatic DP / Profile Updates:
     * Checks for profile picture or display name updates from Google.
     * If changed, dynamically invalidates image cache and updates state across all screens.
     */
    suspend fun checkProfileUpdates(freshFetcher: suspend () -> GoogleAccountPayload?): Boolean = withContext(Dispatchers.IO) {
        val current = _userState.value as? UserState.LoggedIn ?: return@withContext false
        val fresh = freshFetcher() ?: return@withContext false

        if (fresh.photoUrl != current.photoUrl || fresh.displayName != current.displayName) {
            Log.i(TAG, "Detected Google Profile update: DP or name changed. Invalidating cache and refreshing UI...")

            // Invalidate Coil disk & memory cache for the previous image URL
            try {
                context.imageLoader.diskCache?.remove(current.photoUrl)
                context.imageLoader.memoryCache?.remove(coil.memory.MemoryCache.Key(current.photoUrl))
            } catch (e: Exception) {
                Log.w(TAG, "Cache invalidation notice: ${e.message}")
            }

            // Update user state
            _userState.value = current.copy(
                displayName = fresh.displayName,
                photoUrl = fresh.photoUrl,
                lastSyncedAt = System.currentTimeMillis()
            )

            // Update session in AuthRepository
            authRepository.connectGoogle(
                displayName = fresh.displayName,
                email = current.email,
                avatarUrl = fresh.photoUrl,
                token = fresh.idToken
            )

            // Update cloud document
            syncRepository.cloudClient.saveUserDocument(
                CloudUserDocument(
                    userId = current.userId,
                    email = current.email,
                    displayName = fresh.displayName,
                    photoUrl = fresh.photoUrl
                )
            )
            return@withContext true
        }
        return@withContext false
    }

    /**
     * Account Switcher:
     * Switch between multiple Google accounts. Clears previous in-memory user cache
     * and immediately binds the new account's profile photo, email, and synchronized history.
     */
    suspend fun switchAccount(newAccount: GoogleAccountPayload): SyncResult = withContext(Dispatchers.IO) {
        Log.i(TAG, "Switching Google Account to: ${newAccount.email}")
        // Detach previous listeners
        syncRepository.detachCloudListeners()
        // Sign in with new account and restore history
        signInWithGoogle(newAccount)
    }

    /**
     * Safe Sign-Out:
     * Detaches cloud listeners, resets session, and reverts cleanly to Guest Mode.
     * Offline downloads and local cache remain 100% intact.
     */
    suspend fun signOut() = withContext(Dispatchers.IO) {
        Log.i(TAG, "Signing out of Google Account. Reverting to Guest Mode.")
        syncRepository.detachCloudListeners()
        authRepository.logout()
        _userState.value = UserState.Guest
    }

    companion object {
        @Volatile
        private var instance: GoogleAuthManager? = null

        fun getInstance(
            context: Context,
            authRepository: AuthRepository,
            syncRepository: SyncRepository
        ): GoogleAuthManager {
            return instance ?: synchronized(this) {
                instance ?: GoogleAuthManager(context.applicationContext, authRepository, syncRepository).also {
                    instance = it
                }
            }
        }
    }
}
