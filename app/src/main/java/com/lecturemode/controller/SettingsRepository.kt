package com.lecturemode.controller

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("lecture_mode_settings", Context.MODE_PRIVATE)

    var lectureMode: Boolean
        get() = prefs.getBoolean("lecture_mode", false)
        set(value) { prefs.edit().putBoolean("lecture_mode", value).apply() }

    // User requirement is fixed at five seconds. Keep values persisted in case a future
    // settings screen adds a duration selector, but default and current UI remain 5 sec.
    var seekSeconds: Int
        get() = prefs.getInt("seek_seconds", 5).coerceIn(5, 5)
        set(value) { prefs.edit().putInt("seek_seconds", 5).apply() }
}
