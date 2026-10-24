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

        // 1. Configure dedicated high-performance OkHttpClient for audio streaming
        val streamingHttpClient = OkHttpClient.Builder()
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .header("Origin", "https://www.youtube.com")
                    .header("Referer", "https://www.youtube.com/")
                    .header("Accept", "*/*")
                    .header("Connection", "keep-alive")
                    .build()
                chain.proceed(request)
            }
            .build()

        // 2. Wrap in OkHttpDataSource with cross-protocol redirect support and explicit headers
        val okHttpDataSourceFactory = OkHttpDataSource.Factory(streamingHttpClient)
            .setDefaultRequestProperties(mapOf(
                "Origin" to "https://www.youtube.com",
                "Referer" to "https://www.youtube.com/",
                "Accept" to "*/*"
            ))

        // 3. Wrap in DefaultDataSource.Factory for file:/// and content:// support
        val dataSourceFactory = DefaultDataSource.Factory(this, okHttpDataSourceFactory)

        // 4. Configure MediaSource Factory with Constant Bitrate Seeking Enabled
        val mediaSourceFactory = DefaultMediaSourceFactory(
            dataSourceFactory,
            DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)
        )

        // Adaptive Load Control: Aggressively buffer long audio tracks (keeping 60 seconds buffered ahead) and retain 30-second back-buffer
        val aggressiveLoadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 30_000,          // 30 seconds min buffer
                /* maxBufferMs = */ 60_000,          // Keep 60 seconds buffered ahead
                /* bufferForPlaybackMs = */ 2_500,   // Start playback after 2.5s
                /* bufferForPlaybackAfterRebufferMs = */ 5_000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(
                /* backBufferDurationMs = */ 30_000, // Retain 30s past audio for instant rewind
                /* retainBackBufferFromKeyframe = */ true
            )
            .build()

        val exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setLoadControl(aggressiveLoadControl)
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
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

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_BUFFERING) {
                    val currentPos = exoPlayer.currentPosition
                    Log.d("HikeAudio", "Buffering at position: ${currentPos}ms")
                    lastReportedPosition = currentPos
                } else if (playbackState == Player.STATE_READY) {
                    val sessionId = exoPlayer.audioSessionId
                    if (sessionId != C.AUDIO_SESSION_ID_UNSET && sessionId != 0) {
                        audioEffectManager?.attachToAudioSession(sessionId)
                        spatialAudioEngine?.attachToAudioSession(sessionId)
                    }
                }
            }

            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                if (audioSessionId != C.AUDIO_SESSION_ID_UNSET && audioSessionId != 0) {
                    audioEffectManager?.attachToAudioSession(audioSessionId)
                    spatialAudioEngine?.attachToAudioSession(audioSessionId)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                val cause = error.cause
                val isNetworkIssue = cause is androidx.media3.datasource.HttpDataSource.HttpDataSourceException ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                        error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS

                if (isNetworkIssue) {
                    Log.w("HikeAudio", "Network chunk stalled at ${lastReportedPosition}ms. Resuming connection...")
                    val currentItem = exoPlayer.currentMediaItem
                    if (currentItem != null) {
                        // Re-prepare player at the exact paused timestamp without resetting the track
                        exoPlayer.seekTo(lastReportedPosition)
                        exoPlayer.prepare()
                        exoPlayer.play()
                        return
                    }
                }
                Log.e("HikeAudioService", "ExoPlayer playback error: ${error.errorCodeName} (${error.errorCode})", error)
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

    override fun onDestroy() {
        audioEffectManager?.release()
        audioEffectManager = null
        spatialAudioEngine?.release()
        spatialAudioEngine = null

        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        player = null
        super.onDestroy()
    }
}
