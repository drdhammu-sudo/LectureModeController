package com.lecturemode.controller

import android.accessibilityservice.AccessibilityService
import android.database.ContentObserver
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Handles standard volume KeyEvents (wired/compatible remotes) and also experiments
 * with Bluetooth AVRCP volume changes by observing the system music-volume setting.
 * The Bluetooth path is best-effort: Android/OEM builds are not required to publish
 * every AudioManager volume change through this Settings URI.
 */
class VolumeKeyAccessibilityService : AccessibilityService() {
    private lateinit var settings: SettingsRepository
    private lateinit var media: MediaSessionHelper
    private lateinit var audioManager: AudioManager
    private var volumeObserver: ContentObserver? = null
    private var lastMusicVolume: Int = -1

    override fun onServiceConnected() {
        super.onServiceConnected()
        settings = SettingsRepository(this)
        media = MediaSessionHelper(this)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        lastMusicVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        registerMusicVolumeObserver()
        DiagnosticsRepository.update {
            it.copy(lastError = "Accessibility connected. Bluetooth volume monitor armed (best-effort).")
        }
    }

    private fun registerMusicVolumeObserver() {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                handlePossibleBluetoothVolumeChange()
            }

            override fun onChange(selfChange: Boolean, uri: android.net.Uri?) {
                handlePossibleBluetoothVolumeChange()
            }
        }
        volumeObserver = observer
        try {
            // Observe the public System settings table and compare AudioManager's
            // actual STREAM_MUSIC value. The per-stream volume key is hidden/legacy
            // on modern Android SDKs, so do not compile against it directly.
            contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                observer
            )
            DiagnosticsRepository.update {
                it.copy(intercepted = "Key filter active; Bluetooth volume observer registered")
            }
        } catch (e: Exception) {
            DiagnosticsRepository.update {
                it.copy(lastError = "Bluetooth volume observer unavailable: ${e.message ?: "unknown error"}")
            }
        }
    }

    private fun handlePossibleBluetoothVolumeChange() {
        if (!::audioManager.isInitialized) return
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val previous = lastMusicVolume
        if (previous < 0) {
            lastMusicVolume = current
            return
        }
        if (current == previous) return
        // Update the baseline before restoring volume, so our own restore notification
        // does not become a second seek event.
        lastMusicVolume = current

        if (!::settings.isInitialized || !settings.lectureMode) {
            return
        }
        if (!isBluetoothAudioOutputActive()) {
            return
        }

        val delta = if (current > previous) settings.seekSeconds else -settings.seekSeconds
        val direction = if (delta > 0) "up" else "down"
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, previous, 0)
            lastMusicVolume = previous
            DiagnosticsRepository.update {
                it.copy(
                    lastKeyEvent = "Bluetooth media-volume change ($direction)",
                    intercepted = "Bluetooth volume change detected; restored previous volume",
                    lastError = "Bluetooth volume monitoring is best-effort; verify seek result."
                )
            }
            media.seekBy(delta)
        } catch (e: SecurityException) {
            DiagnosticsRepository.update {
                it.copy(lastError = "Could not restore media volume: ${e.message ?: "permission/system restriction"}")
            }
        } catch (e: Exception) {
            DiagnosticsRepository.update {
                it.copy(lastError = "Bluetooth volume handling failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    private fun isBluetoothAudioOutputActive(): Boolean {
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { device ->
                when (device.type) {
                    AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> true
                    else -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                         device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
                }
            }
        } catch (_: Exception) {
            false
        }
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (!::settings.isInitialized || !settings.lectureMode) return false

        when (event.keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    DiagnosticsRepository.update {
                        it.copy(lastKeyEvent = "VOLUME_UP", intercepted = "Consumed by Lecture Mode")
                    }
                    media.seekBy(settings.seekSeconds)
                }
                return true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    DiagnosticsRepository.update {
                        it.copy(lastKeyEvent = "VOLUME_DOWN", intercepted = "Consumed by Lecture Mode")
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

    override fun onDestroy() {
        volumeObserver?.let { contentResolver.unregisterContentObserver(it) }
        volumeObserver = null
        super.onDestroy()
    }
}

