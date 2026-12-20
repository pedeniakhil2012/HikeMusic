package com.hikemusic.app.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import com.hikemusic.app.model.Track
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

@OptIn(UnstableApi::class)
class AudioPlayerManager(private val context: Context) {

    companion object {
        private const val TAG = "AudioPlayerManager"

        @Volatile
        private var instance: AudioPlayerManager? = null

        fun getInstance(context: Context): AudioPlayerManager {
            return instance ?: synchronized(this) {
                instance ?: AudioPlayerManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private val controllerDeferred = CompletableDeferred<MediaController>()

    private suspend fun getController(): MediaController? {
        controller?.let { return it }
        return withTimeoutOrNull(4000L) {
            controllerDeferred.await()
        }
    }

    private val _currentTrack = MutableStateFlow<Track?>(null)
    val currentTrack: StateFlow<Track?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _playbackPosition = MutableStateFlow(0L)
    val playbackPosition: StateFlow<Long> = _playbackPosition.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()

    private val _playbackQueue = MutableStateFlow<List<Track>>(emptyList())
    val playbackQueue: StateFlow<List<Track>> = _playbackQueue.asStateFlow()

    private val _queueIndex = MutableStateFlow(0)
    val queueIndex: StateFlow<Int> = _queueIndex.asStateFlow()

    private val _spatialSettings = MutableStateFlow(SpatialAudioSettings())
    val spatialSettings: StateFlow<SpatialAudioSettings> = _spatialSettings.asStateFlow()

    private val _shuffleMode = MutableStateFlow(false)
    val shuffleMode: StateFlow<Boolean> = _shuffleMode.asStateFlow()

    private val _repeatMode = MutableStateFlow(Player.REPEAT_MODE_OFF)
    val repeatMode: StateFlow<Int> = _repeatMode.asStateFlow()

    private val _currentQuality = MutableStateFlow(com.hikemusic.app.model.AudioQualityTier.MAX_QUALITY)
    val currentQuality: StateFlow<com.hikemusic.app.model.AudioQualityTier> = _currentQuality.asStateFlow()

    private val _playbackSpeed = MutableStateFlow(1.0f)
    val playbackSpeed: StateFlow<Float> = _playbackSpeed.asStateFlow()

    fun setPlaybackSpeed(speed: Float) {
        val clamped = (Math.round(speed * 20) / 20f).coerceIn(0.25f, 3.0f)
        _playbackSpeed.value = clamped
        try {
            controller?.setPlaybackSpeed(clamped)
            Log.i(TAG, "Playback speed updated to ${clamped}x")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to set playback speed on MediaController", e)
        }
    }

    fun setAudioQualityTier(tier: com.hikemusic.app.model.AudioQualityTier) {
        if (_currentQuality.value == tier) return
        _currentQuality.value = tier
        com.hikemusic.app.util.AudioQualityPreferences.setQuality(context, tier)

        val cur = _currentTrack.value ?: return
        if (cur.isDownloaded && !cur.localFilePath.isNullOrBlank() && java.io.File(cur.localFilePath).exists()) {
            _currentTrack.value = cur.copy(audioFormat = "${tier.badge} (Offline)")
            return
        }

        // Live Dynamic Hot-Switch of audio stream bitrate at current playback position:
        val ctrl = controller
        val currentPos = ctrl?.currentPosition ?: _playbackPosition.value
        val isPlaying = ctrl?.isPlaying == true

        scope.launch {
            try {
                _isBuffering.value = true
                com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().evictCache(cur.id)
                val refreshed = com.hikemusic.app.data.repository.MusicRepository.getInstance(context).resolveStreamUrl(
                    track = cur,
                    forceRefresh = true,
                    qualityTier = tier
                )
                if (refreshed.playbackUri.isNotBlank()) {
                    _currentTrack.value = refreshed
                    val activeCtrl = getController() ?: return@launch
                    val mediaItem = buildMediaItem(refreshed)
                    activeCtrl.setMediaItem(mediaItem, currentPos)
                    activeCtrl.prepare()
                    activeCtrl.playWhenReady = isPlaying
                    if (isPlaying) activeCtrl.play()
                    Log.i(TAG, "Audio quality dynamically switched to ${tier.title} (${refreshed.audioFormat}) at ${currentPos}ms")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to dynamically switch audio quality tier", e)
            } finally {
                _isBuffering.value = false
            }
        }
    }

    private var progressTrackerJob: Job? = null

    init {
        initializeMediaController()
    }

    private fun initializeMediaController() {
        val sessionToken = SessionToken(context, ComponentName(context, HikeAudioService::class.java))
        controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture?.addListener({
            try {
                controller = controllerFuture?.get()
                controller?.let { c ->
                    c.addListener(PlayerEventListener())
                    syncControllerState(c)
                    if (!controllerDeferred.isCompleted) {
                        controllerDeferred.complete(c)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect to MediaSession", e)
            }
        }, context.mainExecutor)
    }

    private fun syncControllerState(c: MediaController) {
        _isPlaying.value = c.isPlaying
        _isBuffering.value = c.playbackState == Player.STATE_BUFFERING
        val dur = c.duration
        if (dur > 0L) {
            _duration.value = dur
        }
        _playbackPosition.value = c.currentPosition.coerceAtLeast(0L)
        _shuffleMode.value = c.shuffleModeEnabled
        _repeatMode.value = c.repeatMode
        val spd = c.playbackParameters.speed
        if (spd in 0.25f..3.0f) {
            _playbackSpeed.value = spd
        }
        if (c.isPlaying) {
            startProgressTracker()
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        if (newQueue != null && newQueue.isNotEmpty()) {
            _playbackQueue.value = newQueue
            val index = newQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            _queueIndex.value = index
        } else if (_playbackQueue.value.none { it.id == track.id }) {
            val updated = _playbackQueue.value.toMutableList().apply { add(track) }
            _playbackQueue.value = updated
            _queueIndex.value = updated.size - 1
        } else {
            _queueIndex.value = _playbackQueue.value.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        }

        _currentTrack.value = track
        _duration.value = if (track.durationMs > 0L) track.durationMs else 180_000L
        _isBuffering.value = true
        recoveryAttempts = 0
        lastRecoveredTrackId = null

        scope.launch {
            val ctrl = getController() ?: run {
                Log.w(TAG, "Controller not ready yet, queuing track")
                _isBuffering.value = false
                return@launch
            }

            try {
                // Immediately stop and clear any existing media item to prevent cross-track bleeds
                ctrl.stop()
                ctrl.clearMediaItems()

                // Direct Video ID Resolution & Dynamic Stream URLs:
                val playableTrack = if (track.isDownloaded && !track.localFilePath.isNullOrBlank() && java.io.File(track.localFilePath).exists()) {
                    track
                } else {
                    com.hikemusic.app.data.repository.MusicRepository.getInstance(context).resolveStreamUrl(
                        track = track,
                        qualityTier = _currentQuality.value
                    )
                }

                // Discard stale resolution if user tapped another track during async fetch
                if (_currentTrack.value?.id != track.id) {
                    Log.w(TAG, "Discarding stale resolution for ${track.id} because current track is ${_currentTrack.value?.id}")
                    return@launch
                }

                if (playableTrack.playbackUri.isBlank()) {
                    Log.e(TAG, "Cannot play track ${track.id}: No valid playback URI")
                    _isBuffering.value = false
                    return@launch
                }

                _currentTrack.value = playableTrack
                val mediaItem = buildMediaItem(playableTrack)
                ctrl.setMediaItem(mediaItem)
                ctrl.prepare()
                if (_playbackSpeed.value != 1.0f) {
                    ctrl.setPlaybackSpeed(_playbackSpeed.value)
                }
                ctrl.playWhenReady = true
                ctrl.play()
                Log.d("PlaybackSync", "Requested ID: ${track.id} | MediaItem ID: ${mediaItem.mediaId} | Format: ${playableTrack.audioFormat} | Playing: ${playableTrack.title}")

                // Push current spatial settings to ensure active pipeline
                dispatchSpatialSettingsToService(_spatialSettings.value)
                com.hikemusic.app.stats.UserStatsManager.getInstance(context).recordSongPlayed(playableTrack)
                startProgressTracker()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start playback for ${track.id}: ${e.message}", e)
                _isBuffering.value = false
            }
        }
    }

    /**
     * Direct playback initiation pipeline to play song immediately out loud.
     */
    fun playTrackNow(track: Track) {
        loadAndPlayExactTrack(track)
    }

    fun playExactVideoId(
        videoId: String,
        title: String,
        artist: String,
        artworkUrl: String,
        queue: List<Track>? = null
    ) {
        val track = Track(
            id = videoId,
            title = title,
            artist = artist,
            artworkUrl = artworkUrl
        )
        playTrack(track, queue)
    }

    fun playQueue(tracks: List<Track>, startIndex: Int = 0) {
        if (tracks.isEmpty()) return
        val validIndex = startIndex.coerceIn(0, tracks.size - 1)
        _playbackQueue.value = tracks
        _queueIndex.value = validIndex
        playTrack(tracks[validIndex], tracks)
    }

    fun togglePlayPause() {
        val ctrl = controller ?: return
        try {
            if (ctrl.isPlaying) {
                ctrl.pause()
                _isPlaying.value = false
                stopProgressTracker()
            } else {
                val current = _currentTrack.value
                if (current != null && current.playbackUri.isBlank()) {
                    playTrack(current)
                    return
                }
                if (ctrl.playbackState == Player.STATE_IDLE || ctrl.playbackState == Player.STATE_ENDED) {
                    if (ctrl.currentMediaItem == null && current != null) {
                        val item = buildMediaItem(current)
                        ctrl.setMediaItem(item, _playbackPosition.value)
                    }
                    ctrl.prepare()
                }
                ctrl.playWhenReady = true
                ctrl.play()
                _isPlaying.value = true
                startProgressTracker()
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaController togglePlayPause failed gracefully during reconnection", e)
        }
    }

    /**
     * Strict 1-to-1 Track Identification on Search Click:
     * Clears queue, resolves stream exclusively using track.id / videoId,
     * sets exact media item, prepares and plays without appending unrelated tracks.
     */
    fun loadAndPlayExactTrack(track: Track) {
        _playbackQueue.value = listOf(track)
        _queueIndex.value = 0
        playTrack(track, listOf(track))
    }

    fun seekTo(positionMs: Long) {
        try {
            controller?.seekTo(positionMs)
        } catch (e: Exception) {
            Log.w(TAG, "MediaController seekTo failed gracefully", e)
        }
        _playbackPosition.value = positionMs
    }

    fun next() {
        val queue = _playbackQueue.value
        if (queue.isEmpty()) {
            triggerAutoPlayNext()
            return
        }

        if (_repeatMode.value == Player.REPEAT_MODE_ONE) {
            seekTo(0L)
            try {
                controller?.play()
            } catch (e: Exception) {
                Log.w(TAG, "Replay failed", e)
            }
            return
        }

        var nextIndex = _queueIndex.value + 1
        if (nextIndex >= queue.size) {
            if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
                nextIndex = 0
                _queueIndex.value = nextIndex
                playTrack(queue[nextIndex])
            } else {
                // Seamless Autoplay: automatically fetch and play another related song when queue finishes
                triggerAutoPlayNext()
            }
        } else {
            _queueIndex.value = nextIndex
            playTrack(queue[nextIndex])
        }
    }

    /**
     * Seamless Autoplay / Continuous Playback:
     * When current playlist or song completes, automatically queries candidate related tracks
     * by the same artist or trending hits, appends to the queue, and begins playback.
     */
    private fun triggerAutoPlayNext() {
        val current = _currentTrack.value
        scope.launch {
            try {
                val repo = com.hikemusic.app.data.repository.MusicRepository.getInstance(context)
                val existingIds = _playbackQueue.value.map { it.id }.toSet()

                // 1. Try artist search candidates
                var candidateTracks: List<Track> = emptyList()
                if (current != null && current.artist.isNotBlank() && current.artist != "Unknown Artist") {
                    candidateTracks = repo.searchTracks(current.artist).filter { it.id !in existingIds }
                }

                // 2. Fall back to trending tracks
                if (candidateTracks.isEmpty()) {
                    candidateTracks = repo.getTrendingTracks().filter { it.id !in existingIds }
                }

                // 3. Fall back to spatial catalogue
                if (candidateTracks.isEmpty()) {
                    candidateTracks = repo.getSpatialExperienceTracks().filter { it.id !in existingIds }
                }

                val nextTrack = candidateTracks.firstOrNull()
                if (nextTrack != null) {
                    Log.i(TAG, "Autoplay: Enqueueing next track '${nextTrack.title}' by '${nextTrack.artist}'")
                    val updatedQueue = _playbackQueue.value + nextTrack
                    _playbackQueue.value = updatedQueue
                    _queueIndex.value = updatedQueue.size - 1
                    playTrack(nextTrack, updatedQueue)
                } else if (_playbackQueue.value.isNotEmpty()) {
                    // Loop queue back to start if no new remote tracks found
                    Log.i(TAG, "Autoplay: Looping back to first song in queue")
                    _queueIndex.value = 0
                    playTrack(_playbackQueue.value[0])
                }
            } catch (e: Exception) {
                Log.w(TAG, "Autoplay next song failed gracefully", e)
                if (_playbackQueue.value.isNotEmpty()) {
                    _queueIndex.value = 0
                    playTrack(_playbackQueue.value[0])
                }
            }
        }
    }

    fun previous() {
        val queue = _playbackQueue.value
        if (queue.isEmpty()) return

        if (_playbackPosition.value > 3000L) {
            seekTo(0L)
            return
        }

        var prevIndex = _queueIndex.value - 1
        if (prevIndex < 0) {
            prevIndex = if (_repeatMode.value == Player.REPEAT_MODE_ALL) queue.size - 1 else 0
        }
        _queueIndex.value = prevIndex
        playTrack(queue[prevIndex])
    }

    fun toggleSpatialAudio() {
        val current = _spatialSettings.value
        val updated = current.copy(isEnabled = !current.isEnabled)
        _spatialSettings.value = updated
        dispatchSpatialSettingsToService(updated)
    }

    fun updateSpatialSettings(newSettings: SpatialAudioSettings) {
        _spatialSettings.value = newSettings
        dispatchSpatialSettingsToService(newSettings)
    }

    fun setSpatialPreset(preset: SpatialPreset) {
        val updated = _spatialSettings.value.copy(preset = preset, isEnabled = true)
        _spatialSettings.value = updated
        dispatchSpatialSettingsToService(updated)
    }

    fun setSoundstageWidth(width: Float) {
        val updated = _spatialSettings.value.copy(soundstageWidth = width)
        _spatialSettings.value = updated
        dispatchSpatialSettingsToService(updated)
    }

    fun setBassBoostStrength(strength: Int) {
        val updated = _spatialSettings.value.copy(bassBoostStrength = strength)
        _spatialSettings.value = updated
        dispatchSpatialSettingsToService(updated)
    }

    private fun dispatchSpatialSettingsToService(settings: SpatialAudioSettings) {
        try {
            controller?.let { c ->
                val command = SessionCommand(HikeAudioService.ACTION_TOGGLE_SPATIAL, Bundle.EMPTY)
                val args = Bundle().apply {
                    putBoolean(HikeAudioService.KEY_SPATIAL_ENABLED, settings.isEnabled)
                    putFloat(HikeAudioService.KEY_SPATIAL_WIDTH, settings.soundstageWidth)
                    putString(HikeAudioService.KEY_SPATIAL_PRESET, settings.preset.name)
                    putInt(HikeAudioService.KEY_BASS_STRENGTH, settings.bassBoostStrength)
                }
                c.sendCustomCommand(command, args)
            }
        } catch (e: Exception) {
            Log.w(TAG, "dispatchSpatialSettingsToService failed gracefully", e)
        }
    }

    fun toggleShuffle() {
        val ctrl = controller ?: return
        val newMode = !ctrl.shuffleModeEnabled
        ctrl.shuffleModeEnabled = newMode
        _shuffleMode.value = newMode
    }

    fun toggleRepeat() {
        val ctrl = controller ?: return
        val newMode = when (ctrl.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        ctrl.repeatMode = newMode
        _repeatMode.value = newMode
    }

    fun restoreLastState(track: Track?, position: Long, queue: List<Track>) {
        if (track != null) {
            _currentTrack.value = track
            _playbackPosition.value = position
            _duration.value = track.durationMs
            if (queue.isNotEmpty()) {
                _playbackQueue.value = queue
                _queueIndex.value = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            }
        }
    }

    private fun buildMediaItem(track: Track): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(if (track.artworkUrl.isNotBlank()) Uri.parse(track.artworkUrl) else null)
            .build()

        val uri = if (track.isDownloaded && !track.localFilePath.isNullOrBlank()) {
            val file = java.io.File(track.localFilePath)
            if (file.exists()) Uri.fromFile(file) else Uri.parse(track.playbackUri)
        } else {
            Uri.parse(track.playbackUri)
        }

        val builder = MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)

        // Only explicitly set container MIME type for segmented HLS playlists (.m3u8);
        // for progressive streams (mp4, webm, opus, m4a, mp3), allow ExoPlayer's extractors
        // to auto-sniff the container format safely without sample/container MIME mismatches.
        if (track.playbackUri.contains(".m3u8", ignoreCase = true) || track.playbackUri.contains("hlsManifestUrl", ignoreCase = true)) {
            builder.setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8)
        }

        return builder.build()
    }

    private var isRecoveringPlayback = false
    private var recoveryAttempts = 0
    private var lastRecoveredTrackId: String? = null

    private fun triggerStreamRecovery(stalledTrack: Track, targetPosition: Long = 0L) {
        if (isRecoveringPlayback) return

        if (lastRecoveredTrackId != stalledTrack.id) {
            lastRecoveredTrackId = stalledTrack.id
            recoveryAttempts = 0
        }

        if (recoveryAttempts >= 2) {
            Log.e(TAG, "Recovery attempts exhausted (count=$recoveryAttempts) for ${stalledTrack.id}. Stopping infinite recovery bounce.")
            _isBuffering.value = false
            _isPlaying.value = false
            return
        }
        recoveryAttempts++

        isRecoveringPlayback = true
        _isBuffering.value = true

        scope.launch {
            try {
                val previousUrl = stalledTrack.streamUrl
                val wasOpus = previousUrl?.contains("opus", ignoreCase = true) == true || previousUrl?.contains("itag=251") == true
                val preferAac = wasOpus // Invert format preference: if Opus stalled, try AAC; if AAC stalled, try Opus

                Log.i(TAG, "Triggering stream recovery for ${stalledTrack.id} (${stalledTrack.title}), preferAac=$preferAac, excluding failed URL")

                val refreshed = com.hikemusic.app.data.repository.MusicRepository.getInstance(context)
                    .resolveStreamUrl(
                        track = stalledTrack,
                        forceRefresh = true,
                        qualityTier = _currentQuality.value,
                        preferAac = preferAac,
                        excludeUrl = previousUrl
                    )

                if (refreshed.playbackUri.isNotBlank() && refreshed.playbackUri != previousUrl) {
                    val ctrl = getController() ?: run {
                        isRecoveringPlayback = false
                        _isBuffering.value = false
                        return@launch
                    }
                    _currentTrack.value = refreshed
                    val mediaItem = buildMediaItem(refreshed)
                    ctrl.setMediaItem(mediaItem, targetPosition)
                    ctrl.prepare()
                    ctrl.playWhenReady = true
                    ctrl.play()
                    Log.i(TAG, "Stream recovery succeeded for ${refreshed.id} with ${refreshed.audioFormat}")
                    return@launch
                } else {
                    Log.e(TAG, "Stream recovery returned no valid alternate stream for ${stalledTrack.id}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Stream recovery failed for ${stalledTrack.id}", e)
            } finally {
                isRecoveringPlayback = false
            }
            _isBuffering.value = false
        }
    }

    private fun startProgressTracker() {
        progressTrackerJob?.cancel()
        progressTrackerJob = scope.launch {
            var consecutiveBufferingTicks = 0
            var listeningTicks = 0
            while (isActive) {
                controller?.let { c ->
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    _playbackPosition.value = pos
                    val dur = c.duration
                    if (dur > 0L) {
                        _duration.value = dur
                    }

                    if (c.isPlaying && c.playbackState == Player.STATE_READY) {
                        listeningTicks++
                        if (listeningTicks >= 5) {
                            listeningTicks = 0
                            com.hikemusic.app.stats.UserStatsManager.getInstance(context).addListeningDuration(1)
                        }
                    }

                    if (c.playbackState == Player.STATE_BUFFERING) {
                        consecutiveBufferingTicks++
                        // If buffering locks up continuously for > 20 seconds (100 ticks * 200ms) on a weak connection
                        if (consecutiveBufferingTicks == 100) {
                            val current = _currentTrack.value
                            if (current != null && !current.isDownloaded) {
                                Log.w("HikeAudio", "Persistent buffering stall at ${pos}ms. Triggering unthrottled failover...")
                                triggerStreamRecovery(current, pos)
                            }
                        }
                    } else {
                        consecutiveBufferingTicks = 0
                    }
                    Unit
                }
                delay(200)
            }
        }
    }

    private fun stopProgressTracker() {
        progressTrackerJob?.cancel()
        progressTrackerJob = null
    }

    private inner class PlayerEventListener : Player.Listener {
        private var lastReportedPosition = 0L

        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            val dur = controller?.duration ?: 0L
            if (dur > 0L) {
                _duration.value = dur
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val dur = controller?.duration ?: 0L
            if (dur > 0L) {
                _duration.value = dur
            }
        }

        override fun onEvents(player: Player, events: Player.Events) {
            val dur = player.duration
            if (dur > 0L && _duration.value != dur) {
                _duration.value = dur
            }
            val pos = player.currentPosition
            if (pos >= 0L) {
                _playbackPosition.value = pos
            }
            _isPlaying.value = player.isPlaying
            _isBuffering.value = (player.playbackState == Player.STATE_BUFFERING && !player.isPlaying)
        }

        override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
            val speed = playbackParameters.speed
            if (speed in 0.25f..3.0f) {
                _playbackSpeed.value = speed
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                _isBuffering.value = false
                startProgressTracker()
            } else {
                if (controller?.playbackState != Player.STATE_BUFFERING) {
                    stopProgressTracker()
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val stateName = when (playbackState) {
                Player.STATE_IDLE -> "STATE_IDLE"
                Player.STATE_BUFFERING -> "STATE_BUFFERING"
                Player.STATE_READY -> "STATE_READY"
                Player.STATE_ENDED -> "STATE_ENDED"
                else -> "UNKNOWN($playbackState)"
            }
            val currentPos = controller?.currentPosition ?: _playbackPosition.value
            Log.i(TAG, "Controller onPlaybackStateChanged: $stateName at ${currentPos}ms (playWhenReady=${controller?.playWhenReady}, isPlaying=${controller?.isPlaying})")

            _isBuffering.value = (playbackState == Player.STATE_BUFFERING && controller?.isPlaying != true)
            if (playbackState == Player.STATE_BUFFERING) {
                lastReportedPosition = currentPos
            } else if (playbackState == Player.STATE_READY) {
                _isBuffering.value = false
                val dur = controller?.duration ?: 0L
                if (dur > 0L) {
                    _duration.value = dur
                }
            } else if (playbackState == Player.STATE_ENDED) {
                val dur = _duration.value
                val pos = _playbackPosition.value
                val isNearEnd = dur <= 0L || pos >= (dur - 6000L).coerceAtLeast(0L) || (dur > 30000L && pos >= (dur * 0.95f).toLong())
                if (isNearEnd) {
                    Log.i(TAG, "Track completed normally at ${pos}ms / ${dur}ms. Advancing to next track automatically.")
                    next()
                } else {
                    Log.w(TAG, "STATE_ENDED received prematurely at ${pos}ms / ${dur}ms, attempting stream recovery")
                    val current = _currentTrack.value
                    if (current != null && !current.isDownloaded) {
                        triggerStreamRecovery(current, pos)
                    } else {
                        try {
                            controller?.seekTo(pos)
                            controller?.prepare()
                            controller?.play()
                        } catch (e: Exception) {
                            Log.w(TAG, "Resume after premature STATE_ENDED failed", e)
                            next()
                        }
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val currentPos = controller?.currentPosition ?: _playbackPosition.value
            Log.w(TAG, "AudioPlayerManager onPlayerError [${error.errorCodeName} / ${error.errorCode}] at ${currentPos}ms: ${error.message}", error)
            val current = _currentTrack.value
            if (current != null && !current.isDownloaded) {
                Log.i(TAG, "Triggering automatic stream failover recovery for ${current.title} (${current.id}) at ${currentPos}ms")
                triggerStreamRecovery(current, currentPos)
                return
            }

            _isPlaying.value = false
            _isBuffering.value = false
            stopProgressTracker()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _shuffleMode.value = shuffleModeEnabled
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _repeatMode.value = repeatMode
        }
    }
}
