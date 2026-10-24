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

        scope.launch {
            val ctrl = getController() ?: run {
                Log.w(TAG, "Controller not ready yet, queuing track")
                _isBuffering.value = false
                return@launch
            }

            // Immediately stop and clear any existing media item to prevent cross-track bleeds
            ctrl.stop()
            ctrl.clearMediaItems()

            // Direct Video ID Resolution & Dynamic Stream URLs:
            val playableTrack = if (track.isDownloaded && !track.localFilePath.isNullOrBlank() && java.io.File(track.localFilePath).exists()) {
                track
            } else {
                com.hikemusic.app.data.repository.MusicRepository.getInstance(context).resolveStreamUrl(track)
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
            ctrl.playWhenReady = true
            ctrl.play()
            Log.d("PlaybackSync", "Requested ID: ${track.id} | MediaItem ID: ${mediaItem.mediaId} | Playing: ${playableTrack.title}")

            // Push current spatial settings to ensure active pipeline
            dispatchSpatialSettingsToService(_spatialSettings.value)
            startProgressTracker()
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
                if (ctrl.playbackState == Player.STATE_IDLE || ctrl.playbackState == Player.STATE_ENDED) {
                    if (ctrl.currentMediaItem == null && _currentTrack.value != null) {
                        val item = buildMediaItem(_currentTrack.value!!)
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
        if (queue.isEmpty()) return

        var nextIndex = _queueIndex.value + 1
        if (nextIndex >= queue.size) {
            if (_repeatMode.value == Player.REPEAT_MODE_ALL) {
                nextIndex = 0
            } else {
                return
            }
        }
        _queueIndex.value = nextIndex
        playTrack(queue[nextIndex])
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

        return MediaItem.Builder()
            .setMediaId(track.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun startProgressTracker() {
        progressTrackerJob?.cancel()
        progressTrackerJob = scope.launch {
            var consecutiveBufferingTicks = 0
            while (isActive) {
                controller?.let { c ->
                    val pos = c.currentPosition.coerceAtLeast(0L)
                    _playbackPosition.value = pos
                    val dur = c.duration
                    if (dur > 0L) {
                        _duration.value = dur
                    }

                    if (c.playbackState == Player.STATE_BUFFERING) {
                        consecutiveBufferingTicks++
                        // If buffering locks up continuously for > 4.4 seconds (22 ticks * 200ms) on long audio
                        if (consecutiveBufferingTicks == 22) {
                            Log.w("HikeAudio", "Network chunk stalled at ${pos}ms. Resuming connection...")
                            try {
                                c.seekTo(pos)
                                c.prepare()
                                c.play()
                            } catch (e: Exception) {
                                Log.w("HikeAudio", "Immediate seek-resume failed: ${e.message}")
                            }
                        } else if (consecutiveBufferingTicks == 35) {
                            // If still stuck at 7 seconds, refresh unthrottled stream token from API
                            val current = _currentTrack.value
                            if (current != null && !current.isDownloaded) {
                                Log.w("HikeAudio", "Persistent buffering stall at ${pos}ms. Refreshing unthrottled stream...")
                                scope.launch {
                                    try {
                                        val refreshed = com.hikemusic.app.data.repository.MusicRepository.getInstance(context)
                                            .resolveStreamUrl(current, forceRefresh = true)
                                        if (refreshed.playbackUri.isNotBlank()) {
                                            _currentTrack.value = refreshed
                                            val mediaItem = buildMediaItem(refreshed)
                                            c.setMediaItem(mediaItem, pos)
                                            c.prepare()
                                            c.play()
                                            Log.i("HikeAudio", "Unthrottled stream re-established at ${pos}ms")
                                        }
                                    } catch (e: Exception) {
                                        Log.e("HikeAudio", "Stream re-establishment failed", e)
                                    }
                                }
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
            _isBuffering.value = (player.playbackState == Player.STATE_BUFFERING)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            if (isPlaying) {
                startProgressTracker()
            } else {
                stopProgressTracker()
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

            _isBuffering.value = (playbackState == Player.STATE_BUFFERING)
            if (playbackState == Player.STATE_BUFFERING) {
                lastReportedPosition = currentPos
            } else if (playbackState == Player.STATE_READY) {
                val dur = controller?.duration ?: 0L
                if (dur > 0L) {
                    _duration.value = dur
                }
            } else if (playbackState == Player.STATE_ENDED) {
                val dur = _duration.value
                val pos = _playbackPosition.value
                // Only advance to next track if track actually reached near its end (within 3 seconds or duration unknown)
                if (dur <= 0L || pos >= (dur - 3000L).coerceAtLeast(0L)) {
                    next()
                } else {
                    Log.w(TAG, "STATE_ENDED received prematurely at ${pos}ms / ${dur}ms, attempting to resume")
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

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "MediaController playback error: ${error.errorCodeName} (${error.errorCode})", error)

            // Detect HTTP 403 Forbidden, IO network errors, or throttled connection drop
            val cause = error.cause
            val isBadHttpStatus = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                    (cause is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException && cause.responseCode in 400..499) ||
                    cause?.message?.contains("403") == true

            val isNetworkIssue = isBadHttpStatus ||
                    cause is androidx.media3.datasource.HttpDataSource.HttpDataSourceException ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED

            if (isNetworkIssue) {
                val resumePos = if (lastReportedPosition > 0L) lastReportedPosition else _playbackPosition.value
                Log.w("HikeAudio", "Network chunk stalled at ${resumePos}ms (badHttp=$isBadHttpStatus). Resuming connection...")
                val current = _currentTrack.value
                val ctrl = controller

                // Only fast-seek retry if it is NOT a permanent HTTP error (403/404)
                if (!isBadHttpStatus && ctrl != null) {
                    try {
                        ctrl.seekTo(resumePos)
                        ctrl.prepare()
                        ctrl.play()
                    } catch (e: Exception) {
                        Log.w("HikeAudio", "Fast resume failed: ${e.message}")
                    }
                }

                if (current != null && !current.isDownloaded) {
                    Log.i(TAG, "Attempting automatic stream refresh recovery for ${current.id} at ${resumePos}ms")
                    _isBuffering.value = true
                    scope.launch {
                        try {
                            val refreshed = com.hikemusic.app.data.repository.MusicRepository.getInstance(context)
                                .resolveStreamUrl(current, forceRefresh = true)
                            if (refreshed.playbackUri.isNotBlank()) {
                                val c = getController() ?: return@launch
                                _currentTrack.value = refreshed
                                val mediaItem = buildMediaItem(refreshed)
                                c.setMediaItem(mediaItem, resumePos)
                                c.prepare()
                                c.play()
                                Log.i("HikeAudio", "Successfully refreshed YouTube stream after chunk stall at ${resumePos}ms")
                                return@launch
                            }
                        } catch (e: Exception) {
                            Log.e(TAG, "Chunk stall stream recovery failed: ${e.message}", e)
                        }
                        _isPlaying.value = false
                        _isBuffering.value = false
                        stopProgressTracker()
                    }
                    return
                }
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
