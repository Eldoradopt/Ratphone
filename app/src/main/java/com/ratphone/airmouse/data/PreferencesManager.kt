package com.ratphone.airmouse.data

import android.content.Context
import android.content.SharedPreferences

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("ratphone_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_SENSITIVITY = "sensitivity"
        private const val KEY_UPDATE_RATE = "update_rate"
        private const val KEY_DEAD_ZONE = "dead_zone"
        private const val KEY_SMOOTHING = "smoothing"
        private const val KEY_THEME = "theme"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SCROLL_SENSITIVITY = "scroll_sensitivity"
        private const val KEY_LASER_COLOR = "laser_color"

        // Valores padrão
        const val DEFAULT_SENSITIVITY = 1.0f
        const val DEFAULT_SCROLL_SENSITIVITY = 1.0f
        const val DEFAULT_UPDATE_RATE = 30
        const val DEFAULT_DEAD_ZONE = 0.5f
        const val DEFAULT_SMOOTHING = 0.8f
        const val DEFAULT_THEME = "system"
        const val DEFAULT_LANGUAGE = "system"
        const val DEFAULT_LASER_COLOR = "#FF0000"  // Vermelho
    }

    var sensitivity: Float
        get() = prefs.getFloat(KEY_SENSITIVITY, DEFAULT_SENSITIVITY)
        set(value) = prefs.edit().putFloat(KEY_SENSITIVITY, value).apply()

    var scrollSensitivity: Float
        get() = prefs.getFloat(KEY_SCROLL_SENSITIVITY, DEFAULT_SCROLL_SENSITIVITY)
        set(value) = prefs.edit().putFloat(KEY_SCROLL_SENSITIVITY, value).apply()

    var updateRate: Int
        get() = prefs.getInt(KEY_UPDATE_RATE, DEFAULT_UPDATE_RATE)
        set(value) = prefs.edit().putInt(KEY_UPDATE_RATE, value).apply()

    var deadZone: Float
        get() = prefs.getFloat(KEY_DEAD_ZONE, DEFAULT_DEAD_ZONE)
        set(value) = prefs.edit().putFloat(KEY_DEAD_ZONE, value).apply()

    var smoothing: Float
        get() = prefs.getFloat(KEY_SMOOTHING, DEFAULT_SMOOTHING)
        set(value) = prefs.edit().putFloat(KEY_SMOOTHING, value).apply()

    var theme: String
        get() = prefs.getString(KEY_THEME, DEFAULT_THEME) ?: DEFAULT_THEME
        set(value) = prefs.edit().putString(KEY_THEME, value).apply()

    var language: String
        get() = prefs.getString(KEY_LANGUAGE, DEFAULT_LANGUAGE) ?: DEFAULT_LANGUAGE
        set(value) = prefs.edit().putString(KEY_LANGUAGE, value).apply()

    var laserColor: String
        get() = prefs.getString(KEY_LASER_COLOR, DEFAULT_LASER_COLOR) ?: DEFAULT_LASER_COLOR
        set(value) = prefs.edit().putString(KEY_LASER_COLOR, value).apply()

    fun resetToDefaults() {
        prefs.edit()
            .putFloat(KEY_SENSITIVITY, DEFAULT_SENSITIVITY)
            .putFloat(KEY_SCROLL_SENSITIVITY, DEFAULT_SCROLL_SENSITIVITY)
            .putInt(KEY_UPDATE_RATE, DEFAULT_UPDATE_RATE)
            .putFloat(KEY_DEAD_ZONE, DEFAULT_DEAD_ZONE)
            .putFloat(KEY_SMOOTHING, DEFAULT_SMOOTHING)
            .putString(KEY_THEME, DEFAULT_THEME)
            .putString(KEY_LANGUAGE, DEFAULT_LANGUAGE)
            .putString(KEY_LASER_COLOR, DEFAULT_LASER_COLOR)
            .apply()
    }
}
