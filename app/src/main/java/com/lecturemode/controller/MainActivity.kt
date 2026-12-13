package com.lecturemode.controller

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ControllerApp() }
    }

    override fun onResume() {
        super.onResume()
        DiagnosticsRepository.update { it.copy(lastError = "App resumed. Refresh media status after starting a video.") }
    }
}

@Composable
private fun ControllerApp() {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    var lectureMode by remember { mutableStateOf(settings.lectureMode) }
    val diagnostics by DiagnosticsRepository.state.collectAsStateWithLifecycle()
    var accessibilityEnabled by remember { mutableStateOf(isAccessibilityEnabled(context)) }
    var notificationAccessEnabled by remember { mutableStateOf(isNotificationAccessEnabled(context)) }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF64B5F6),
        background = Color(0xFF081321),
        surface = Color(0xFF14243B),
        onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Lecture Mode Controller", color = Color.White, fontSize = 25.sp)
            Text("Neckband Volume Up = +5 seconds  |  Volume Down = −5 seconds",
                color = Color.LightGray)

            Card {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        if (lectureMode) "LECTURE MODE ON" else "LECTURE MODE OFF",
                        color = if (lectureMode) Color(0xFF81C784) else Color.White
                    )
                    Switch(
                        checked = lectureMode,
                        onCheckedChange = {
                            lectureMode = it
                            settings.lectureMode = it
                        }
                    )
                    Text(
                        if (lectureMode)
                            "Volume Up/Down are intercepted. Normal volume adjustment is disabled while Android delivers these key events."
                        else "Normal volume buttons work normally.",
                        color = Color.LightGray
                    )
                }
            }

            Text("Setup (required)", color = Color.White, fontSize = 19.sp)
            StatusLine("Accessibility service", accessibilityEnabled)
            Button(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("1. Enable Accessibility Service") }

            StatusLine("Notification access", notificationAccessEnabled)
            Button(
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("2. Enable Notification Access") }

            OutlinedButton(
                onClick = {
                    accessibilityEnabled = isAccessibilityEnabled(context)
                    notificationAccessEnabled = isNotificationAccessEnabled(context)
                    MediaSessionHelper(context).refreshDiagnostics()
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("3. Refresh permissions and media status") }

            Text("Seek duration: 5 seconds (fixed)", color = Color.White)
            Text("Supported when the media app exposes an Android seek-capable media session.",
                color = Color.LightGray)

            HorizontalDivider()
            Text("Diagnostics", color = Color.White, fontSize = 20.sp)
            DiagnosticLine("Last key", diagnostics.lastKeyEvent)
            DiagnosticLine("Interception", diagnostics.intercepted)
            DiagnosticLine("Media app", diagnostics.activeMediaApp)
            DiagnosticLine("Last command", diagnostics.lastCommand)
            DiagnosticLine("Last message", diagnostics.lastError)

            Button(
                onClick = { MediaSessionHelper(context).refreshDiagnostics() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Refresh Media Status") }

            Text(
                "Important: This app cannot force YouTube, Telegram, Chrome/browser, or another media app to support seeking. It sends Android's standard seek command only when that app exposes a compatible media session. Some apps/players may ignore it. Test your exact apps and neckband before class.",
                color = Color(0xFFFFCC80),
                fontSize = 13.sp
            )
            Text(
                "If your phone/Android build does not pass volume-key events to Accessibility Service (especially with the screen off), a normal non-root app cannot override that system restriction.",
                color = Color(0xFFFFCC80),
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun StatusLine(label: String, enabled: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White)
        Text(if (enabled) "Enabled" else "Not enabled",
            color = if (enabled) Color(0xFF81C784) else Color(0xFFFF8A80))
    }
}

@Composable
private fun DiagnosticLine(label: String, value: String) {
    Column {
        Text(label, color = Color(0xFF90CAF9), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 14.sp)
    }
}

private fun isAccessibilityEnabled(context: android.content.Context): Boolean {
    val expected = ComponentName(context, VolumeKeyAccessibilityService::class.java).flattenToString()
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}

private fun isNotificationAccessEnabled(context: android.content.Context): Boolean {
    val expected = ComponentName(context, MediaSessionAccessService::class.java).flattenToString()
    val enabled = Settings.Secure.getString(
        context.contentResolver,
        "enabled_notification_listeners"
    ) ?: return false
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}
