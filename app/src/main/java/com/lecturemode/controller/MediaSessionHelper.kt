package com.lecturemode.controller

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState

class MediaSessionHelper(private val context: Context) {
    private val manager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager

    private fun activeSeekController(): MediaController? {
        return try {
            val listener = ComponentName(context, MediaSessionAccessService::class.java)
            val sessions = manager.getActiveSessions(listener)
            // Prefer a session that is actively playing and explicitly advertises SEEK_TO.
            sessions.firstOrNull { controller ->
                val state = controller.playbackState
                state != null &&
                    state.state == PlaybackState.STATE_PLAYING &&
                    state.position >= 0L &&
                    (state.actions and PlaybackState.ACTION_SEEK_TO) != 0L
            } ?: sessions.firstOrNull { controller ->
                val state = controller.playbackState
                state != null &&
                    state.position >= 0L &&
                    (state.actions and PlaybackState.ACTION_SEEK_TO) != 0L
            }
        } catch (e: SecurityException) {
            DiagnosticsRepository.update {
                it.copy(
                    activeMediaApp = "Notification access not enabled",
                    lastError = "Enable Notification Access for Lecture Mode Controller."
                )
            }
            null
        } catch (e: Exception) {
            DiagnosticsRepository.update {
                it.copy(lastError = e.message ?: "Could not read media session.")
            }
            null
        }
    }

    fun seekBy(deltaSeconds: Int): Boolean {
        val controller = activeSeekController()
        if (controller == null) {
            DiagnosticsRepository.update {
                it.copy(
                    lastCommand = "No active media session with seek support",
                    lastError = "The current app may not expose seek controls to Android."
                )
            }
            return false
        }

        val state = controller.playbackState ?: return false
        val target = (state.position + deltaSeconds * 1000L).coerceAtLeast(0L)

        return try {
            controller.transportControls.seekTo(target)
            DiagnosticsRepository.update {
                it.copy(
                    activeMediaApp = controller.packageName,
                    lastCommand = "Requested ${if (deltaSeconds > 0) "+" else ""}${deltaSeconds}s seek",
                    lastError = "Command sent; this does not guarantee the media app accepted it."
                )
            }
            true
        } catch (e: Exception) {
            DiagnosticsRepository.update {
                it.copy(
                    lastCommand = "Seek command failed",
                    lastError = e.message ?: "Unknown media-session error"
                )
            }
            false
        }
    }

    fun refreshDiagnostics() {
        val controller = activeSeekController()
        DiagnosticsRepository.update {
            it.copy(
                activeMediaApp = controller?.packageName ?: "No seek-capable active session",
                lastError = if (controller == null)
                    "Start a video/audio session and ensure Notification Access is enabled."
                else "Media session detected."
            )
        }
    }
}
