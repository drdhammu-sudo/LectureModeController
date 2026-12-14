package com.lecturemode.controller

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("lecture_mode_settings", Context.MODE_PRIVATE)

    var lectureMode: Boolean
        get() = prefs.getBoolean("lecture_mode", false)
        set(value) { prefs.edit().putBoolean("lecture_mode", value).apply() }

    var seekSeconds: Int
        get() = prefs.getInt("seek_seconds", 5).coerceIn(1, 60)
        set(value) { prefs.edit().putInt("seek_seconds", value.coerceIn(1, 60)).apply() }
}
