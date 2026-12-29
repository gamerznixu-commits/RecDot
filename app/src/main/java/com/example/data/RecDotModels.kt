package com.example.data

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

enum class SegmentMode(val key: String) {
    FULL_ZONE_B("full_zone_b"),
    SINGLE_DOT("single_dot");

    companion object {
        fun fromKey(key: String?): SegmentMode =
            entries.firstOrNull { it.key == key } ?: FULL_ZONE_B
    }
}

enum class SingleDotTarget(val key: String, val segmentIndex: Int, val codeName: String) {
    B1("B1", 0, "B1"),
    B3("B3", 2, "B3");

    companion object {
        fun fromKey(key: String?): SingleDotTarget =
            entries.firstOrNull { it.key == key } ?: B3
    }
}

enum class BlinkStyle(val key: String) {
    SHARP_BLINK("sharp_blink"),
    SMOOTH_PULSE("smooth_pulse"),
    SOLID_ON("solid_on");

    companion object {
        fun fromKey(key: String?): BlinkStyle =
            entries.firstOrNull { it.key == key } ?: SHARP_BLINK
    }
}

enum class MonitorStatus {
    OFF,
    ARMED,
    RECORDING
}

enum class GlyphRuntimeStatus {
    INITIALIZING,
    LINKED_PHONE_3A,
    LINKED_OTHER_NOTHING,
    PREVIEW_FALLBACK,
    DISCONNECTED
}

data class RecDotSettings(
    val isArmed: Boolean = false,
    val segmentMode: SegmentMode = SegmentMode.FULL_ZONE_B,
    val singleDotTarget: SingleDotTarget = SingleDotTarget.B3,
    val blinkStyle: BlinkStyle = BlinkStyle.SHARP_BLINK,
    /** Normalized speed from 0f (Slow) to 1f (Fast), default 0.5f (Normal). */
    val speedNormalized: Float = 0.5f,
    /** Normalized brightness from 0.1f to 1.0f. */
    val brightnessNormalized: Float = 0.85f
) {
    /** Full cycle duration in milliseconds derived from speed slider. */
    val cycleDurationMs: Long
        get() = when {
            speedNormalized < 0.01f -> 1500L
            else -> (1500f - (speedNormalized.coerceIn(0f, 1f) * 1050f)).toLong().coerceIn(450L, 1500L)
        }

    /** Speed tier label key helper: 0 = Slow, 1 = Normal, 2 = Fast. */
    val speedTier: Int
        get() = when {
            speedNormalized < 0.33f -> 0
            speedNormalized < 0.67f -> 1
            else -> 2
        }

    /** Active Nothing Glyph SDK channel level (0..4095). */
    val sdkBrightnessLevel: Int
        get() = (brightnessNormalized.coerceIn(0.1f, 1f) * 4095f).toInt().coerceIn(1, 4095)

    /** Returns the 5-element mask (B1..B5) indicating which LEDs belong to the current selection. */
    fun activeSegmentMask(): List<Boolean> = when (segmentMode) {
        SegmentMode.FULL_ZONE_B -> List(5) { true }
        SegmentMode.SINGLE_DOT -> List(5) { index -> index == singleDotTarget.segmentIndex }
    }
}

data class GlyphDiagnostics(
    val deviceModel: String = "",
    val isPhone3a24111: Boolean = false,
    val isSdkClassPresent: Boolean = false,
    val runtimeStatus: GlyphRuntimeStatus = GlyphRuntimeStatus.PREVIEW_FALLBACK,
    val manifestKeyPresent: Boolean = false,
    val manifestKeyValue: String = "",
    val activeCameraIds: Set<String> = emptySet(),
    val lastCameraEventText: String = "No camera events yet",
    val isServiceRunning: Boolean = false,
    val notificationPermissionGranted: Boolean = true
)

data class RecDotUiState(
    val settings: RecDotSettings = RecDotSettings(),
    val monitorStatus: MonitorStatus = MonitorStatus.OFF,
    val isTestingBlink: Boolean = false,
    val isCameraActive: Boolean = false,
    /** Real-time per-segment normalized glow intensities for B1..B5 (0f..1f). */
    val segmentLevels: List<Float> = List(5) { 0f },
    val diagnostics: GlyphDiagnostics = GlyphDiagnostics(),
    val showDiagnosticsSheet: Boolean = false
)

/**
 * Pure waveform computation shared by both the Phone (3a) Canvas preview
 * and the hardware Glyph blink dispatcher so visual output stays 1:1.
 */
object BlinkWaveEngine {
    /**
     * @param elapsedMs Milliseconds elapsed since recording/test started.
     * @param style Selected blink style.
     * @param cycleMs Full period in milliseconds.
     * @param brightness Normalized brightness cap (0.1..1.0).
     */
    fun computeIntensity(
        elapsedMs: Long,
        style: BlinkStyle,
        cycleMs: Long,
        brightness: Float
    ): Float {
        val safeBrightness = brightness.coerceIn(0.1f, 1f)
        val safeCycle = cycleMs.coerceAtLeast(300L)
        val phase = ((elapsedMs % safeCycle).toFloat() / safeCycle.toFloat()).coerceIn(0f, 1f)

        val rawWave = when (style) {
            BlinkStyle.SOLID_ON -> 1f
            BlinkStyle.SHARP_BLINK -> if (phase < 0.48f) 1f else 0f
            BlinkStyle.SMOOTH_PULSE -> {
                // Smooth raised-cosine breathing curve with slight low floor for unmistakable rec glow
                val cosine = (sin((phase * 2f * PI) - (PI / 2.0)).toFloat() + 1f) * 0.5f
                0.08f + (0.92f * cosine.pow(1.35f))
            }
        }
        return (rawWave * safeBrightness).coerceIn(0f, 1f)
    }

    /**
     * Maps current waveform intensity onto Zone B segments B1..B5 strictly.
     * Zones A and C are never included or addressed.
     */
    fun computeSegmentLevels(
        settings: RecDotSettings,
        intensity: Float
    ): List<Float> {
        val mask = settings.activeSegmentMask()
        return mask.map { isActive -> if (isActive) intensity.coerceIn(0f, 1f) else 0f }
    }
}
