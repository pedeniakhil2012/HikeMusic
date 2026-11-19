package com.hikemusic.app

import android.app.Application
import android.util.Log
import com.hikemusic.app.audio.AudioPlayerManager
import com.hikemusic.app.data.local.HikeMusicDatabase
import com.hikemusic.app.data.repository.MusicRepository
import com.hikemusic.app.download.TrackDownloadManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HikeMusicApplication : Application() {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: HikeMusicDatabase
        private set

    lateinit var playerManager: AudioPlayerManager
        private set

    lateinit var downloadManager: TrackDownloadManager
        private set

    lateinit var repository: MusicRepository
        private set

    lateinit var authRepository: com.hikemusic.app.data.repository.AuthRepository
        private set

    lateinit var networkMonitor: com.hikemusic.app.util.NetworkMonitor
        private set

    lateinit var syncRepository: com.hikemusic.app.data.sync.SyncRepository
        private set

    lateinit var googleAuthManager: com.hikemusic.app.auth.GoogleAuthManager
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        database = HikeMusicDatabase.getDatabase(this)
        repository = MusicRepository.getInstance(this)
        authRepository = com.hikemusic.app.data.repository.AuthRepository.getInstance(this)
        networkMonitor = com.hikemusic.app.util.NetworkMonitor.getInstance(this)
        syncRepository = com.hikemusic.app.data.sync.SyncRepository.getInstance(database, networkMonitor)
        repository.syncRepository = syncRepository
        googleAuthManager = com.hikemusic.app.auth.GoogleAuthManager.getInstance(this, authRepository, syncRepository)
        downloadManager = TrackDownloadManager.getInstance(this)
        playerManager = AudioPlayerManager.getInstance(this)

        // Initialize BotGuard Headless PO-Token generator and prewarm for instant playback
        com.hikemusic.app.data.potoken.BotGuardTokenGenerator.initialize(this)
        applicationScope.launch {
            try {
                com.hikemusic.app.data.potoken.BotGuardTokenGenerator.preWarm()
            } catch (e: Exception) {
                Log.w("HikeMusicApp", "BotGuard prewarm failed: ${e.message}")
            }
        }

        // Restore persistent queue and playback state across app restarts
        applicationScope.launch {
            try {
                val state = repository.loadPlaybackState()
                if (state != null && state.track != null) {
                    playerManager.restoreLastState(
                        track = state.track,
                        position = state.positionMs,
                        queue = state.queue
                    )
                    playerManager.updateSpatialSettings(state.spatialSettings)
                    Log.i("HikeMusicApp", "Restored previous playback session: ${state.track.title}")
                }
            } catch (e: Exception) {
                Log.e("HikeMusicApp", "Failed to restore playback state", e)
            }
        }
    }

    companion object {
        lateinit var instance: HikeMusicApplication
            private set
    }
}
