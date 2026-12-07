package com.blackbars.app.service

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Shared reactive state bridge between [OverlayForegroundService] and the Jetpack Compose UI.
 */
object OverlayServiceState {
    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _activeOverlayCount = MutableStateFlow(0)
    val activeOverlayCount: StateFlow<Int> = _activeOverlayCount.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun setRunning(running: Boolean, renderedCount: Int = 0) {
        _isRunning.value = running
        _activeOverlayCount.value = if (running) renderedCount else 0
        if (running) {
            _lastError.value = null
        }
    }

    fun setError(message: String?) {
        _lastError.value = message
    }
}
