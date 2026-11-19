package com.hikemusic.app.util

import android.content.Context
import com.hikemusic.app.model.AppThemeMode

object ThemePreferences {
    private const val PREFS_NAME = "hike_theme_prefs"
    private const val KEY_THEME = "app_theme_mode"

    fun getTheme(context: Context): AppThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val name = prefs.getString(KEY_THEME, AppThemeMode.LIGHT_GLASSY.name)
        return AppThemeMode.fromStoredName(name)
    }

    fun setTheme(context: Context, mode: AppThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, mode.name)
            .apply()
    }
}
