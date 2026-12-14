package com.lecturemode.controller

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class DiagnosticsState(
    val lastKeyEvent: String = "No volume key received yet",
    val intercepted: String = "Not tested",
    val activeMediaApp: String = "Not checked",
    val lastCommand: String = "None",
    val lastError: String = "None"
)

object DiagnosticsRepository {
    private val _state = MutableStateFlow(DiagnosticsState())
    val state: StateFlow<DiagnosticsState> = _state

    fun update(transform: (DiagnosticsState) -> DiagnosticsState) {
        _state.value = transform(_state.value)
    }
}
