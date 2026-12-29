package com.example.monitor

import com.example.data.GlyphRuntimeStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight reactive bridge connecting [RecDotMonitorService] and the UI ViewModel
 * without any polling or broadcast churn.
 */
object RecDotRuntimeState {
    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _activeCameraIds = MutableStateFlow<Set<String>>(emptySet())
    val activeCameraIds: StateFlow<Set<String>> = _activeCameraIds.asStateFlow()

    private val _lastCameraEvent = MutableStateFlow("No camera events yet")
    val lastCameraEvent: StateFlow<String> = _lastCameraEvent.asStateFlow()

    private val _simulatedCameraActive = MutableStateFlow(false)
    val simulatedCameraActive: StateFlow<Boolean> = _simulatedCameraActive.asStateFlow()

    private val _glyphStatus = MutableStateFlow(GlyphRuntimeStatus.PREVIEW_FALLBACK)
    val glyphStatus: StateFlow<GlyphRuntimeStatus> = _glyphStatus.asStateFlow()

    private val _hardwareSegmentLevels = MutableStateFlow(List(5) { 0f })
    val hardwareSegmentLevels: StateFlow<List<Float>> = _hardwareSegmentLevels.asStateFlow()

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
    }

    fun updateCameraState(activeIds: Set<String>, eventText: String) {
        _activeCameraIds.value = activeIds
        _lastCameraEvent.value = eventText
    }

    fun setSimulatedCameraActive(active: Boolean) {
        _simulatedCameraActive.value = active
        _lastCameraEvent.value = if (active) "Simulated camera opened" else "Simulated camera closed"
    }

    fun updateGlyphStatus(status: GlyphRuntimeStatus) {
        _glyphStatus.value = status
    }

    fun updateSegmentLevels(levels: List<Float>) {
        _hardwareSegmentLevels.value = levels
    }
}
