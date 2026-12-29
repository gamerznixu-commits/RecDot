package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.recDotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "recdot_3a_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val IS_ARMED = booleanPreferencesKey("is_armed")
        val SEGMENT_MODE = stringPreferencesKey("segment_mode")
        val SINGLE_DOT_TARGET = stringPreferencesKey("single_dot_target")
        val BLINK_STYLE = stringPreferencesKey("blink_style")
        val SPEED_NORMALIZED = floatPreferencesKey("speed_normalized")
        val BRIGHTNESS_NORMALIZED = floatPreferencesKey("brightness_normalized")
    }

    val settingsFlow: Flow<RecDotSettings> = context.recDotDataStore.data.map { prefs ->
        RecDotSettings(
            isArmed = prefs[Keys.IS_ARMED] ?: false,
            segmentMode = SegmentMode.fromKey(prefs[Keys.SEGMENT_MODE]),
            singleDotTarget = SingleDotTarget.fromKey(prefs[Keys.SINGLE_DOT_TARGET]),
            blinkStyle = BlinkStyle.fromKey(prefs[Keys.BLINK_STYLE]),
            speedNormalized = (prefs[Keys.SPEED_NORMALIZED] ?: 0.5f).coerceIn(0f, 1f),
            brightnessNormalized = (prefs[Keys.BRIGHTNESS_NORMALIZED] ?: 0.85f).coerceIn(0.1f, 1f)
        )
    }

    suspend fun setArmed(armed: Boolean) {
        context.recDotDataStore.edit { it[Keys.IS_ARMED] = armed }
    }

    suspend fun setSegmentMode(mode: SegmentMode) {
        context.recDotDataStore.edit { it[Keys.SEGMENT_MODE] = mode.key }
    }

    suspend fun setSingleDotTarget(target: SingleDotTarget) {
        context.recDotDataStore.edit { it[Keys.SINGLE_DOT_TARGET] = target.key }
    }

    suspend fun setBlinkStyle(style: BlinkStyle) {
        context.recDotDataStore.edit { it[Keys.BLINK_STYLE] = style.key }
    }

    suspend fun setSpeed(speedNormalized: Float) {
        context.recDotDataStore.edit {
            it[Keys.SPEED_NORMALIZED] = speedNormalized.coerceIn(0f, 1f)
        }
    }

    suspend fun setBrightness(brightnessNormalized: Float) {
        context.recDotDataStore.edit {
            it[Keys.BRIGHTNESS_NORMALIZED] = brightnessNormalized.coerceIn(0.1f, 1f)
        }
    }
}
