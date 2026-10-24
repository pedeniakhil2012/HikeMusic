package com.hikemusic.app.audio

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import androidx.media3.common.C
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqualizerState(
    val isEnabled: Boolean = true,
    val preset: String = "Flat",
    val bandLevels: Map<Short, Short> = emptyMap(), // Band index to level in mB (e.g. -1500 to 1500)
    val bassStrength: Short = 450, // 0 to 1000
    val virtualizerStrength: Short = 850 // 0 to 1000
)

class HikeAudioEffectManager(private val context: Context) {

    companion object {
        private const val TAG = "HikeAudioEffect"

        val DEFAULT_BANDS = listOf(
            60 to (-1500..1500),
            230 to (-1500..1500),
            910 to (-1500..1500),
            3600 to (-1500..1500),
            14000 to (-1500..1500)
        )

        @Volatile
        private var instance: HikeAudioEffectManager? = null

        fun getInstance(context: Context): HikeAudioEffectManager {
            return instance ?: synchronized(this) {
                instance ?: HikeAudioEffectManager(context.applicationContext).also { instance = it }
            }
        }
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    @Synchronized
    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) {
            Log.w(TAG, "Cannot attach to invalid audioSessionId: $audioSessionId")
            return
        }

        if (currentSessionId == audioSessionId && equalizer != null) {
            return
        }

        release()
        currentSessionId = audioSessionId

        try {
            // 1. Native Equalizer
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = _state.value.isEnabled
            }

            // 2. Hardware Bass Boost
            bassBoost = BassBoost(0, audioSessionId).apply {
                if (strengthSupported) {
                    setStrength(_state.value.bassStrength)
                }
                enabled = _state.value.isEnabled
            }

            // 3. 3D Spatial Virtualizer
            virtualizer = Virtualizer(0, audioSessionId).apply {
                if (strengthSupported) {
                    setStrength(_state.value.virtualizerStrength)
                }
                enabled = _state.value.isEnabled
            }

            // Re-apply cached band levels to the new hardware session
            _state.value.bandLevels.forEach { (band, level) ->
                try {
                    equalizer?.setBandLevel(band, level)
                } catch (e: Exception) {
                    Log.w(TAG, "Error applying band $band to level $level", e)
                }
            }

            Log.d(TAG, "Hardware Equalizer successfully bound to session: $audioSessionId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize hardware audio effects on session $audioSessionId", e)
        }
    }

    fun getBandFrequencies(): List<Pair<Int, IntRange>> {
        val eq = equalizer
        if (eq == null) {
            return DEFAULT_BANDS
        }

        return try {
            val numBands = eq.numberOfBands.toInt()
            val minLevel = eq.bandLevelRange[0].toInt()
            val maxLevel = eq.bandLevelRange[1].toInt()

            (0 until numBands).map { band ->
                val centerFreq = eq.getCenterFreq(band.toShort()) / 1000 // Convert mHz to Hz
                centerFreq to (minLevel..maxLevel)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Falling back to default bands: ${e.message}")
            DEFAULT_BANDS
        }
    }

    fun getBandLevel(band: Short): Short {
        return _state.value.bandLevels[band] ?: try {
            equalizer?.getBandLevel(band) ?: 0
        } catch (e: Exception) {
            0
        }
    }

    fun setBandLevel(band: Short, level: Short) {
        val updatedMap = _state.value.bandLevels.toMutableMap()
        updatedMap[band] = level
        _state.value = _state.value.copy(bandLevels = updatedMap, preset = "Custom")

        try {
            equalizer?.setBandLevel(band, level)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to setBandLevel($band, $level)", e)
        }
    }

    fun setBassStrength(strength: Short) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(bassStrength = clamped)
        try {
            if (bassBoost?.strengthSupported == true) {
                bassBoost?.setStrength(clamped)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to setBassStrength($strength)", e)
        }
    }

    fun setVirtualizerStrength(strength: Short) {
        val clamped = strength.coerceIn(0, 1000)
        _state.value = _state.value.copy(virtualizerStrength = clamped)
        try {
            if (virtualizer?.strengthSupported == true) {
                virtualizer?.setStrength(clamped)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to setVirtualizerStrength($strength)", e)
        }
    }

    fun setEnabled(enabled: Boolean) {
        _state.value = _state.value.copy(isEnabled = enabled)
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled
            virtualizer?.enabled = enabled
        } catch (e: Exception) {
            Log.w(TAG, "Failed to setEnabled($enabled)", e)
        }
    }

    fun applyPreset(presetName: String) {
        val currentBands = getBandFrequencies()
        val numBands = currentBands.size.coerceAtLeast(5)
        val newLevels = mutableMapOf<Short, Short>()

        var targetBass: Short
        var targetVirt: Short

        when (presetName) {
            "Bass Boost" -> {
                targetBass = 850
                targetVirt = 700
                if (numBands >= 5) {
                    newLevels[0] = 700
                    newLevels[1] = 400
                    newLevels[2] = 0
                    newLevels[3] = 0
                    newLevels[4] = 200
                }
            }
            "Vocal Enhance" -> {
                targetBass = 200
                targetVirt = 900
                if (numBands >= 5) {
                    newLevels[0] = -200
                    newLevels[1] = -100
                    newLevels[2] = 400
                    newLevels[3] = 600
                    newLevels[4] = 300
                }
            }
            "Rock" -> {
                targetBass = 600
                targetVirt = 800
                if (numBands >= 5) {
                    newLevels[0] = 500
                    newLevels[1] = 300
                    newLevels[2] = -100
                    newLevels[3] = 400
                    newLevels[4] = 600
                }
            }
            "Electronic" -> {
                targetBass = 800
                targetVirt = 950
                if (numBands >= 5) {
                    newLevels[0] = 600
                    newLevels[1] = 350
                    newLevels[2] = 0
                    newLevels[3] = 300
                    newLevels[4] = 500
                }
            }
            else -> { // Flat
                targetBass = 0
                targetVirt = 0
                for (b in 0 until numBands) {
                    newLevels[b.toShort()] = 0
                }
            }
        }

        _state.value = _state.value.copy(
            preset = presetName,
            bandLevels = newLevels,
            bassStrength = targetBass,
            virtualizerStrength = targetVirt
        )

        newLevels.forEach { (band, level) ->
            try {
                equalizer?.setBandLevel(band, level)
            } catch (e: Exception) {
                // Ignore
            }
        }

        try {
            if (bassBoost?.strengthSupported == true) bassBoost?.setStrength(targetBass)
            if (virtualizer?.strengthSupported == true) virtualizer?.setStrength(targetVirt)
        } catch (e: Exception) {
            // Ignore
        }
    }

    @Synchronized
    fun release() {
        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
        } catch (e: Exception) {
            Log.w(TAG, "Error releasing audio effects", e)
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        currentSessionId = 0
    }
}
