package com.hikemusic.app.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Build
import android.util.Log
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset

class SpatialAudioEngine(private val context: Context) {

    companion object {
        private const val TAG = "SpatialAudioEngine"
        private const val EFFECT_PRIORITY = 1000
    }

    private var virtualizer: Virtualizer? = null
    private var presetReverb: PresetReverb? = null
    private var bassBoost: BassBoost? = null
    private var currentAudioSessionId: Int = 0

    private var currentSettings: SpatialAudioSettings = SpatialAudioSettings()

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == 0) {
            Log.w(TAG, "Audio session ID is 0, skipping effect attachment")
            return
        }

        if (currentAudioSessionId == audioSessionId && virtualizer != null) {
            return
        }

        release()
        currentAudioSessionId = audioSessionId

        try {
            // 1. Initialize Virtualizer for 3D Soundstage Widening
            virtualizer = Virtualizer(EFFECT_PRIORITY, audioSessionId).apply {
                if (strengthSupported) {
                    setStrength(currentSettings.virtualizerStrength.toShort().coerceIn(0, 1000))
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && currentSettings.isHeadphoneVirtualizerForced) {
                    try {
                        forceVirtualizationMode(Virtualizer.VIRTUALIZATION_MODE_BINAURAL)
                    } catch (e: Exception) {
                        Log.d(TAG, "Force binaural virtualization mode not supported: ${e.message}")
                    }
                }
                enabled = currentSettings.isEnabled
            }
            Log.d(TAG, "Virtualizer attached to session $audioSessionId (enabled=${currentSettings.isEnabled})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Virtualizer", e)
        }

        try {
            // 2. Initialize Preset Reverb for spatial acoustic reverberation
            presetReverb = PresetReverb(EFFECT_PRIORITY, audioSessionId).apply {
                preset = mapPresetToAudioFx(currentSettings.preset)
                enabled = currentSettings.isEnabled && currentSettings.preset != SpatialPreset.INTIMATE_STUDIO
            }
            Log.d(TAG, "PresetReverb attached to session $audioSessionId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize PresetReverb", e)
        }

        try {
            // 3. Initialize BassBoost for acoustic weight and punchy low end
            bassBoost = BassBoost(EFFECT_PRIORITY, audioSessionId).apply {
                if (strengthSupported) {
                    setStrength(currentSettings.bassBoostStrength.toShort().coerceIn(0, 1000))
                }
                enabled = currentSettings.isEnabled
            }
            Log.d(TAG, "BassBoost attached to session $audioSessionId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize BassBoost", e)
        }
    }

    fun applySettings(settings: SpatialAudioSettings) {
        currentSettings = settings

        try {
            virtualizer?.let { virt ->
                virt.enabled = settings.isEnabled
                if (virt.strengthSupported && settings.isEnabled) {
                    val strength = (settings.soundstageWidth * 1000f).toInt().coerceIn(0, 1000)
                    virt.setStrength(strength.toShort())
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && settings.isHeadphoneVirtualizerForced) {
                    try {
                        virt.forceVirtualizationMode(Virtualizer.VIRTUALIZATION_MODE_BINAURAL)
                    } catch (e: Exception) {
                        // ignore if unsupported
                    }
                }
            }

            presetReverb?.let { rev ->
                rev.enabled = settings.isEnabled && settings.preset != SpatialPreset.INTIMATE_STUDIO
                if (settings.isEnabled) {
                    rev.preset = mapPresetToAudioFx(settings.preset)
                }
            }

            bassBoost?.let { bb ->
                bb.enabled = settings.isEnabled
                if (bb.strengthSupported && settings.isEnabled) {
                    bb.setStrength(settings.bassBoostStrength.toShort().coerceIn(0, 1000))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error applying spatial audio settings", e)
        }
    }

    private fun mapPresetToAudioFx(preset: SpatialPreset): Short {
        return when (preset) {
            SpatialPreset.DOLBY_EXPANSIVE -> PresetReverb.PRESET_LARGEROOM
            SpatialPreset.WIDE_SOUNDSTAGE -> PresetReverb.PRESET_MEDIUMHALL
            SpatialPreset.CONCERT_HALL -> PresetReverb.PRESET_LARGEHALL
            SpatialPreset.INTIMATE_STUDIO -> PresetReverb.PRESET_SMALLROOM
        }
    }

    fun release() {
        try {
            virtualizer?.enabled = false
            virtualizer?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing virtualizer", e)
        } finally {
            virtualizer = null
        }

        try {
            presetReverb?.enabled = false
            presetReverb?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing presetReverb", e)
        } finally {
            presetReverb = null
        }

        try {
            bassBoost?.enabled = false
            bassBoost?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing bassBoost", e)
        } finally {
            bassBoost = null
        }

        currentAudioSessionId = 0
    }
}
