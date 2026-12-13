package com.lecturemode.controller

import android.accessibilityservice.AccessibilityService
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class VolumeKeyAccessibilityService : AccessibilityService() {
    private lateinit var settings: SettingsRepository
    private lateinit var media: MediaSessionHelper

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(this)
        media = MediaSessionHelper(this)
        DiagnosticsRepository.update {
            it.copy(lastError = "Accessibility key-filter service connected.")
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!::settings.isInitialized || !settings.lectureMode) return false

        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                // Consume DOWN and UP while Lecture Mode is active so volume cannot change.
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    DiagnosticsRepository.update {
                        it.copy(
                            lastKeyEvent = "VOLUME_UP",
                            intercepted = "Consumed by Lecture Mode"
                        )
                    }
                    media.seekBy(settings.seekSeconds)
                }
                return true
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    DiagnosticsRepository.update {
                        it.copy(
                            lastKeyEvent = "VOLUME_DOWN",
                            intercepted = "Consumed by Lecture Mode"
                        )
                    }
                    media.seekBy(-settings.seekSeconds)
                }
                return true
            }

            else -> return false
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit
}
