package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accessibilityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "firstaid_accessibility_prefs"
)

data class AccessibilitySettings(
    val textScalePercent: Int = 100,
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    val highContrast: Boolean = false
)

class AccessibilityPreferencesRepository(private val context: Context) {

    private object Keys {
        val TEXT_SCALE_PERCENT = intPreferencesKey("text_scale_percent")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
    }

    val settingsFlow: Flow<AccessibilitySettings> = context.accessibilityDataStore.data.map { prefs ->
        val scale = prefs[Keys.TEXT_SCALE_PERCENT] ?: 100
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.FOLLOW_SYSTEM.name
        val mode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.FOLLOW_SYSTEM)
        val highContrast = prefs[Keys.HIGH_CONTRAST] ?: false
        AccessibilitySettings(
            textScalePercent = scale,
            themeMode = mode,
            highContrast = highContrast
        )
    }

    suspend fun setTextScalePercent(percent: Int) {
        val clamped = when (percent) {
            100, 125, 150 -> percent
            else -> 100
        }
        context.accessibilityDataStore.edit { prefs ->
            prefs[Keys.TEXT_SCALE_PERCENT] = clamped
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.accessibilityDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.accessibilityDataStore.edit { prefs ->
            prefs[Keys.HIGH_CONTRAST] = enabled
        }
    }
}
