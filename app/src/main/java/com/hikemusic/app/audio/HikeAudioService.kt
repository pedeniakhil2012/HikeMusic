package com.hikemusic.app.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.hikemusic.app.MainActivity
import com.hikemusic.app.R
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class HikeAudioService : MediaSessionService() {

    companion object {
        const val CHANNEL_ID = "hike_music_playback_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_TOGGLE_SPATIAL = "com.hikemusic.app.ACTION_TOGGLE_SPATIAL"
        const val KEY_SPATIAL_ENABLED = "spatial_enabled"
        const val KEY_SPATIAL_WIDTH = "spatial_width"
        const val KEY_SPATIAL_PRESET = "spatial_preset"
        const val KEY_BASS_STRENGTH = "bass_strength"
    }

    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private var spatialAudioEngine: SpatialAudioEngine? = null
    private var audioEffectManager: HikeAudioEffectManager? = null

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()
        audioEffectManager = HikeAudioEffectManager.getInstance(this)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        // 1. Configure dedicated high-performance OkHttpClient for continuous audio streaming
        val standardBrowserUserAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"

        val streamingHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val origReq = chain.request()
                val reqBuilder = origReq.newBuilder()
                    .header("Accept", "audio/*,*/*;q=0.8")
                    .header("Accept-Encoding", "identity")

                if (origReq.header("User-Agent").isNullOrBlank()) {
                    reqBuilder.header("User-Agent", standardBrowserUserAgent)
                }
                chain.proceed(reqBuilder.build())
            }
            .build()

        // 2. Wrap in OkHttpDataSource with standard headers
        val okHttpDataSourceFactory = OkHttpDataSource.Factory(streamingHttpClient)
            .setUserAgent(standardBrowserUserAgent)

        // 3. Wrap in ChunkedRangeDataSource for YouTube bounded range chunks (512 KB) to prevent HTTP 403 Forbidden
        val chunkedDataSourceFactory = androidx.media3.datasource.DataSource.Factory {
            ChunkedRangeDataSource(
                upstream = okHttpDataSourceFactory.createDataSource(),
                chunkSize = ChunkedRangeDataSource.DEFAULT_CHUNK_SIZE,
                refresher = { failedUri ->
                    try {
                        val currentTrack = AudioPlayerManager.getInstance(this).currentTrack.value
                        val currentQuality = AudioPlayerManager.getInstance(this).currentQuality.value
                        if (currentTrack != null) {
                            com.hikemusic.app.data.repository.AudioStreamRepository.getInstance().evictCache(currentTrack.id)
                            val refreshed = kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                                com.hikemusic.app.data.repository.AudioStreamRepository.getInstance()
                                    .getPlayableAudioUrl(
                                        videoId = currentTrack.id,
                                        qualityTier = currentQuality,
                                        excludeUrl = failedUri.toString()
                                    )
                            }
                            if (!refreshed.isNullOrBlank() && refreshed != failedUri.toString()) {
                                ChunkedRangeDataSource.Replacement(
                                    uri = android.net.Uri.parse(refreshed),
                                    requestHeaders = mapOf(
                                        "User-Agent" to standardBrowserUserAgent,
                                        "Accept" to "audio/*,*/*;q=0.8",
                                        "Accept-Encoding" to "identity"
                                    )
                                )
                            } else null
                        } else null
                    } catch (e: Exception) {
                        null
                    }
                }
            )
        }

        // 4. Wrap in DefaultDataSource.Factory for file:/// and content:// local playback support
        val defaultDataSourceFactory = DefaultDataSource.Factory(this, chunkedDataSourceFactory)

        // 5. Configure MediaSource Factory with Constant Bitrate Seeking Enabled (Continuous unfragmented streaming)
        val mediaSourceFactory = DefaultMediaSourceFactory(
            defaultDataSourceFactory,
            DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        )

        // Adaptive Load Control: Instantaneous audio startup (500ms initial buffer) with stable buffer
        val aggressiveLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 3_000,           // 3 seconds min buffer
                /* maxBufferMs = */ 30_000,          // Keep up to 30 seconds buffered ahead
                /* bufferForPlaybackMs = */ 500,     // Start playback immediately after 0.5s!
                /* bufferForPlaybackAfterRebufferMs = */ 1_000
            )
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(
                /* backBufferDurationMs = */ 15_000, // Retain 15s past audio for rewind
                /* retainBackBufferFromKeyframe = */ true
            )
            .build()

        // Strictly disable video and text tracks so ExoPlayer never awaits video Surface or codecs
        val trackSelector = DefaultTrackSelector(this).apply {
            parameters = buildUponParameters()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
        }

        val exoPlayer = ExoPlayer.Builder(this)
            .setTrackSelector(trackSelector)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setLoadControl(aggressiveLoadControl)
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()

        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()

        player = exoPlayer
        spatialAudioEngine = SpatialAudioEngine(this)

        // Session intent back to MainActivity
        val activityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            activityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val sessionCallback = object : MediaSession.Callback {
            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                if (customCommand.customAction == ACTION_TOGGLE_SPATIAL) {
                    val enabled = args.getBoolean(KEY_SPATIAL_ENABLED, true)
                    val width = args.getFloat(KEY_SPATIAL_WIDTH, 0.85f)
                    val presetName = args.getString(KEY_SPATIAL_PRESET, SpatialPreset.DOLBY_EXPANSIVE.name)
                    val bass = args.getInt(KEY_BASS_STRENGTH, 450)
                    val preset = try {
                        SpatialPreset.valueOf(presetName)
                    } catch (e: Exception) {
                        SpatialPreset.DOLBY_EXPANSIVE
                    }

                    val newSettings = SpatialAudioSettings(
                        isEnabled = enabled,
                        soundstageWidth = width,
                        preset = preset,
                        bassBoostStrength = bass
                    )
                    spatialAudioEngine?.applySettings(newSettings)
                    return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
                return super.onCustomCommand(session, controller, customCommand, args)
            }
        }

        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setSessionActivity(pendingIntent)
            .setCallback(sessionCallback)
            .build()

        exoPlayer.addListener(object : Player.Listener {
            private var lastReportedPosition = 0L
            private var consecutiveErrorRetries = 0

            override fun onPlaybackStateChanged(playbackState: Int) {
                val stateName = when (playbackState) {
                    Player.STATE_IDLE -> "STATE_IDLE"
                    Player.STATE_BUFFERING -> "STATE_BUFFERING"
                    Player.STATE_READY -> "STATE_READY"
                    Player.STATE_ENDED -> "STATE_ENDED"
                    else -> "UNKNOWN($playbackState)"
                }
                val currentPos = exoPlayer.currentPosition
                Log.i("HikeAudioService", "onPlaybackStateChanged: $stateName at pos ${currentPos}ms | playWhenReady=${exoPlayer.playWhenReady} | isPlaying=${exoPlayer.isPlaying}")

                if (playbackState == Player.STATE_BUFFERING) {
                    lastReportedPosition = currentPos
                } else if (playbackState == Player.STATE_READY) {
                    consecutiveErrorRetries = 0
                    val sessionId = exoPlayer.audioSessionId
                    if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId != 0) {
                        runCatching { audioEffectManager?.attachToAudioSession(sessionId) }
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                Log.d("HikeAudioService", "onIsPlayingChanged: isPlaying=$isPlaying")
                if (!isPlaying) {
                    // When music is paused or stopped, release the foreground media playback lock!
                    // This allows other apps (Instagram, TikTok, Reels, YouTube, Calls) to acquire audio focus
                    // without their audio getting muted by Android OS audio policy manager.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        stopForeground(STOP_FOREGROUND_DETACH)
                    } else {
                        @Suppress("DEPRECATION")
                        stopForeground(false)
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                Log.d("HikeAudioService", "onAudioSessionIdChanged: $audioSessionId")
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    runCatching { audioEffectManager?.attachToAudioSession(audioSessionId) }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val cause = error.cause
                Log.e("HikeAudioService", "onPlayerError: [${error.errorCodeName}] code=${error.errorCode} msg=${error.message}", error)
                if (cause != null) {
                    Log.e("HikeAudioService", "Player root cause: ${cause.javaClass.simpleName}: ${cause.message}", cause)
                }

                val isBadHttpStatus = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                        (cause is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException && cause.responseCode in 400..499)

                val isNetworkStall = !isBadHttpStatus && (cause is androidx.media3.datasource.HttpDataSource.HttpDataSourceException ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED)

                // If playback stalled mid-track (> 5000ms), attempt at most ONE quick resume
                if (isNetworkStall && lastReportedPosition > 5000L && consecutiveErrorRetries < 1) {
                    consecutiveErrorRetries++
                    Log.w("HikeAudio", "Mid-track network stall at ${lastReportedPosition}ms. Fast-retrying connection (attempt $consecutiveErrorRetries)...")
                    val currentItem = exoPlayer.currentMediaItem
                    if (currentItem != null) {
                        exoPlayer.seekTo(lastReportedPosition)
                        exoPlayer.prepare()
                        exoPlayer.playWhenReady = true
                        exoPlayer.play()
                        return
                    }
                }
                // At 0ms or after 1 retry, DO NOT intercept or swallow the error!
                // Let the error reach MediaController / AudioPlayerManager to trigger full format failover and unthrottled recovery!
            }
        })
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "HikeMusic Audio Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Foreground playback notification for HikeMusic"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        Log.i("HikeAudioService", "onTaskRemoved: app closed/swiped from recents. Releasing playback and audio focus.")
        val p = player
        if (p != null) {
            p.stop()
            p.clearMediaItems()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.cancel(NOTIFICATION_ID)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        Log.i("HikeAudioService", "onDestroy: releasing all audio resources and media session.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.cancel(NOTIFICATION_ID)

        audioEffectManager?.release()
        audioEffectManager = null
        spatialAudioEngine?.release()
        spatialAudioEngine = null

        mediaSession?.run {
            player.stop()
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}
