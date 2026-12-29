package com.example

import com.example.data.BlinkStyle
import com.example.data.BlinkWaveEngine
import com.example.data.RecDotSettings
import com.example.data.SegmentMode
import com.example.data.SingleDotTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlinkWaveEngineTest {

    @Test
    fun fullZoneB_activatesAllFiveSegments() {
        val settings = RecDotSettings(segmentMode = SegmentMode.FULL_ZONE_B)
        val levels = BlinkWaveEngine.computeSegmentLevels(settings, intensity = 0.7f)
        assertEquals(5, levels.size)
        assertTrue(levels.all { kotlin.math.abs(it - 0.7f) < 0.0001f })
    }

    @Test
    fun singleDotB1_activatesOnlyFirstSegment() {
        val settings = RecDotSettings(
            segmentMode = SegmentMode.SINGLE_DOT,
            singleDotTarget = SingleDotTarget.B1
        )
        val levels = BlinkWaveEngine.computeSegmentLevels(settings, intensity = 0.9f)
        assertEquals(listOf(0.9f, 0f, 0f, 0f, 0f), levels)
    }

    @Test
    fun singleDotB3_activatesOnlyMiddleSegment() {
        val settings = RecDotSettings(
            segmentMode = SegmentMode.SINGLE_DOT,
            singleDotTarget = SingleDotTarget.B3
        )
        val levels = BlinkWaveEngine.computeSegmentLevels(settings, intensity = 0.8f)
        assertEquals(listOf(0f, 0f, 0.8f, 0f, 0f), levels)
    }

    @Test
    fun sharpBlink_togglesCleanlyBetweenBrightnessAndZero() {
        val onVal = BlinkWaveEngine.computeIntensity(
            elapsedMs = 100L,
            style = BlinkStyle.SHARP_BLINK,
            cycleMs = 1000L,
            brightness = 0.75f
        )
        val offVal = BlinkWaveEngine.computeIntensity(
            elapsedMs = 700L,
            style = BlinkStyle.SHARP_BLINK,
            cycleMs = 1000L,
            brightness = 0.75f
        )
        assertEquals(0.75f, onVal, 0.001f)
        assertEquals(0f, offVal, 0.001f)
    }

    @Test
    fun solidOn_staysConstantAtBrightnessCap() {
        val early = BlinkWaveEngine.computeIntensity(0L, BlinkStyle.SOLID_ON, 1000L, 0.6f)
        val late = BlinkWaveEngine.computeIntensity(750L, BlinkStyle.SOLID_ON, 1000L, 0.6f)
        assertEquals(0.6f, early, 0.001f)
        assertEquals(0.6f, late, 0.001f)
    }

    @Test
    fun speedSlider_mapsSlowToLongerCycleThanFast() {
        val slow = RecDotSettings(speedNormalized = 0f)
        val normal = RecDotSettings(speedNormalized = 0.5f)
        val fast = RecDotSettings(speedNormalized = 1f)
        assertTrue(slow.cycleDurationMs > normal.cycleDurationMs)
        assertTrue(normal.cycleDurationMs > fast.cycleDurationMs)
    }

    @Test
    fun sdkBrightnessLevel_staysWithinNothingRange() {
        val low = RecDotSettings(brightnessNormalized = 0.1f)
        val max = RecDotSettings(brightnessNormalized = 1.0f)
        assertTrue(low.sdkBrightnessLevel in 1..4095)
        assertEquals(4095, max.sdkBrightnessLevel)
    }
}
