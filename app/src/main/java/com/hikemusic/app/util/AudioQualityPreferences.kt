package com.hikemusic.app.util

import android.content.Context
import com.hikemusic.app.model.AudioQualityTier

object AudioQualityPreferences {
    private const val PREFS_NAME = "hike_audio_quality_prefs"
    private const val KEY_QUALITY = "selected_audio_quality"

    fun getQuality(context: Context): AudioQualityTier {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_QUALITY, AudioQualityTier.MAX_QUALITY.name)
        return try {
            AudioQualityTier.valueOf(name ?: AudioQualityTier.MAX_QUALITY.name)
        } catch (e: Exception) {
            AudioQualityTier.MAX_QUALITY
        }
    }

    fun getQualityTier(context: Context): AudioQualityTier = getQuality(context)

    fun setQuality(context: Context, tier: AudioQualityTier) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_QUALITY, tier.name)
            .apply()
    }

    fun setQualityTier(context: Context, tier: AudioQualityTier) = setQuality(context, tier)
}
