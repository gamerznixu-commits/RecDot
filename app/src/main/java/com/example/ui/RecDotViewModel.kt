package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlinkStyle
import com.example.data.BlinkWaveEngine
import com.example.data.GlyphDiagnostics
import com.example.data.MonitorStatus
import com.example.data.RecDotSettings
import com.example.data.RecDotUiState
import com.example.data.SegmentMode
import com.example.data.SettingsRepository
import com.example.data.SingleDotTarget
import com.example.glyph.GlyphController
import com.example.monitor.RecDotMonitorService
import com.example.monitor.RecDotRuntimeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RecDotViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SettingsRepository(application)
    private val glyphController = GlyphController(application).apply {
        onStatusChanged = { status, _, _ ->
            RecDotRuntimeState.updateGlyphStatus(status)
        }
        connect()
    }

    private val _isTestingBlink = MutableStateFlow(false)
    private val _testSegmentLevels = MutableStateFlow(List(5) { 0f })
    private val _showDiagnosticsSheet = MutableStateFlow(false)
    private val _notificationPermissionGranted = MutableStateFlow(checkNotificationPermission())

    private var testBlinkJob: Job? = null
    private var currentSettings: RecDotSettings = RecDotSettings()
    private val manifestKey: String? = glyphController.readManifestKey()

    private data class RuntimeSnapshot(
        val activeCameras: Set<String>,
        val lastEvent: String,
        val simulatedOpen: Boolean,
        val serviceRunning: Boolean,
        val hardwareLevels: List<Float>
    )

    private val runtimeSnapshotFlow = combine(
        RecDotRuntimeState.activeCameraIds,
        RecDotRuntimeState.lastCameraEvent,
        RecDotRuntimeState.simulatedCameraActive,
        RecDotRuntimeState.isServiceRunning,
        RecDotRuntimeState.hardwareSegmentLevels
    ) { activeCameras, lastEvent, simulatedOpen, serviceRunning, hwLevels ->
        RuntimeSnapshot(
            activeCameras = activeCameras,
            lastEvent = lastEvent,
            simulatedOpen = simulatedOpen,
            serviceRunning = serviceRunning,
            hardwareLevels = hwLevels
        )
    }

    val uiState: StateFlow<RecDotUiState> = combine(
        repository.settingsFlow,
        runtimeSnapshotFlow,
        _isTestingBlink,
        _testSegmentLevels,
        _showDiagnosticsSheet
    ) { settings, runtime, isTesting, testLevels, showSheet ->
        currentSettings = settings
        val isCameraActive = runtime.activeCameras.isNotEmpty() || runtime.simulatedOpen
        val status = when {
            settings.isArmed && isCameraActive -> MonitorStatus.RECORDING
            settings.isArmed -> MonitorStatus.ARMED
            else -> MonitorStatus.OFF
        }
        val activeLevels = when {
            isTesting -> testLevels
            status == MonitorStatus.RECORDING -> runtime.hardwareLevels
            else -> List(5) { 0f }
        }
        RecDotUiState(
            settings = settings,
            monitorStatus = status,
            isTestingBlink = isTesting,
            isCameraActive = isCameraActive,
            segmentLevels = activeLevels,
            diagnostics = GlyphDiagnostics(
                deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
                isPhone3a24111 = glyphController.isPhone3a24111,
                isSdkClassPresent = glyphController.sdkPresent,
                runtimeStatus = RecDotRuntimeState.glyphStatus.value,
                manifestKeyPresent = !manifestKey.isNullOrBlank(),
                manifestKeyValue = manifestKey.orEmpty(),
                activeCameraIds = runtime.activeCameras,
                lastCameraEventText = runtime.lastEvent,
                isServiceRunning = runtime.serviceRunning,
                notificationPermissionGranted = _notificationPermissionGranted.value
            ),
            showDiagnosticsSheet = showSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecDotUiState()
    )

    init {
        // Restore armed foreground monitor cleanly if the user left it enabled
        viewModelScope.launch {
            val saved = repository.settingsFlow.first()
            currentSettings = saved
            if (saved.isArmed && !RecDotRuntimeState.isServiceRunning.value) {
                RecDotMonitorService.start(getApplication())
            }
        }
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        _notificationPermissionGranted.value = granted
    }

    fun setArmed(armed: Boolean) {
        viewModelScope.launch {
            repository.setArmed(armed)
            val app = getApplication<Application>()
            if (armed) {
                RecDotMonitorService.start(app)
            } else {
                RecDotRuntimeState.setSimulatedCameraActive(false)
                RecDotMonitorService.stop(app)
                if (!_isTestingBlink.value) {
                    glyphController.turnOff()
                }
            }
        }
    }

    fun toggleSimulatedCamera() {
        val next = !RecDotRuntimeState.simulatedCameraActive.value
        RecDotRuntimeState.setSimulatedCameraActive(next)
        if (!next && !_isTestingBlink.value) {
            glyphController.turnOff()
        }
    }

    fun setSegmentMode(mode: SegmentMode) {
        viewModelScope.launch {
            repository.setSegmentMode(mode)
        }
    }

    fun setSingleDotTarget(target: SingleDotTarget) {
        viewModelScope.launch {
            repository.setSingleDotTarget(target)
            if (currentSettings.segmentMode != SegmentMode.SINGLE_DOT) {
                repository.setSegmentMode(SegmentMode.SINGLE_DOT)
            }
        }
    }

    fun setBlinkStyle(style: BlinkStyle) {
        viewModelScope.launch {
            repository.setBlinkStyle(style)
        }
    }

    fun setSpeed(normalized: Float) {
        viewModelScope.launch {
            repository.setSpeed(normalized.coerceIn(0f, 1f))
        }
    }

    fun setBrightness(normalized: Float) {
        viewModelScope.launch {
            repository.setBrightness(normalized.coerceIn(0.1f, 1f))
        }
    }

    fun toggleTestBlink() {
        if (_isTestingBlink.value) {
            stopTestBlink()
        } else {
            startTestBlink()
        }
    }

    private fun startTestBlink() {
        testBlinkJob?.cancel()
        _isTestingBlink.value = true
        testBlinkJob = viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            while (true) {
                val settings = currentSettings
                val elapsed = System.currentTimeMillis() - startedAt
                val intensity = BlinkWaveEngine.computeIntensity(
                    elapsedMs = elapsed,
                    style = settings.blinkStyle,
                    cycleMs = settings.cycleDurationMs,
                    brightness = settings.brightnessNormalized
                )
                _testSegmentLevels.value = BlinkWaveEngine.computeSegmentLevels(settings, intensity)
                glyphController.applyZoneBFrame(settings, intensity)
                delay(
                    if (settings.blinkStyle == BlinkStyle.SOLID_ON) 100L else 24L
                )
            }
        }
    }

    private fun stopTestBlink() {
        testBlinkJob?.cancel()
        testBlinkJob = null
        _isTestingBlink.value = false
        _testSegmentLevels.value = List(5) { 0f }
        glyphController.turnOff()
    }

    fun setDiagnosticsSheetVisible(visible: Boolean) {
        if (visible) {
            _notificationPermissionGranted.value = checkNotificationPermission()
        }
        _showDiagnosticsSheet.value = visible
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                getApplication(),
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    override fun onCleared() {
        stopTestBlink()
        glyphController.release()
        super.onCleared()
    }
}
