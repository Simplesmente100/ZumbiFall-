package com.example.game.persistence

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.core.GraphicsQuality
import com.example.game.core.HudAccentTheme
import com.example.game.core.HudPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hudPrefsDataStore by preferencesDataStore(name = "afterfall_hud_prefs")

data class StoredPreferences(
    val hudPrefs: HudPreferences = HudPreferences(),
    val tutorialDismissed: Boolean = false,
)

class HudPrefsStore(private val context: Context) {
    private object Keys {
        val CONTROL_SCALE = floatPreferencesKey("control_scale")
        val HUD_OPACITY = floatPreferencesKey("hud_opacity")
        val CAMERA_SENS = floatPreferencesKey("camera_sensitivity")
        val INVERT_Y = booleanPreferencesKey("invert_camera_y")
        val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val GRAPHICS_QUALITY = stringPreferencesKey("graphics_quality")
        val ACCENT_THEME = stringPreferencesKey("hud_accent_theme")
        val TUTORIAL_DISMISSED = booleanPreferencesKey("tutorial_dismissed")
    }

    val storedFlow: Flow<StoredPreferences> = context.hudPrefsDataStore.data.map { prefs ->
        val qualityName = prefs[Keys.GRAPHICS_QUALITY] ?: GraphicsQuality.BALANCED.name
        val quality = runCatching { GraphicsQuality.valueOf(qualityName) }.getOrDefault(GraphicsQuality.BALANCED)
        val accentName = prefs[Keys.ACCENT_THEME] ?: HudAccentTheme.AMBER.name
        val accent = runCatching { HudAccentTheme.valueOf(accentName) }.getOrDefault(HudAccentTheme.AMBER)
        StoredPreferences(
            hudPrefs = HudPreferences(
                controlScale = (prefs[Keys.CONTROL_SCALE] ?: 1.0f).coerceIn(0.75f, 1.35f),
                hudOpacity = (prefs[Keys.HUD_OPACITY] ?: 0.88f).coerceIn(0.50f, 1.0f),
                cameraSensitivity = (prefs[Keys.CAMERA_SENS] ?: 1.0f).coerceIn(0.5f, 2.0f),
                invertCameraY = prefs[Keys.INVERT_Y] ?: false,
                audioEnabled = prefs[Keys.AUDIO_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                graphicsQuality = quality,
                accentTheme = accent,
            ),
            tutorialDismissed = prefs[Keys.TUTORIAL_DISMISSED] ?: false,
        )
    }

    suspend fun saveHudPrefs(hudPrefs: HudPreferences) {
        context.hudPrefsDataStore.edit { prefs ->
            prefs[Keys.CONTROL_SCALE] = hudPrefs.controlScale
            prefs[Keys.HUD_OPACITY] = hudPrefs.hudOpacity
            prefs[Keys.CAMERA_SENS] = hudPrefs.cameraSensitivity
            prefs[Keys.INVERT_Y] = hudPrefs.invertCameraY
            prefs[Keys.AUDIO_ENABLED] = hudPrefs.audioEnabled
            prefs[Keys.HAPTICS_ENABLED] = hudPrefs.hapticsEnabled
            prefs[Keys.GRAPHICS_QUALITY] = hudPrefs.graphicsQuality.name
            prefs[Keys.ACCENT_THEME] = hudPrefs.accentTheme.name
        }
    }

    suspend fun setTutorialDismissed(dismissed: Boolean) {
        context.hudPrefsDataStore.edit { prefs ->
            prefs[Keys.TUTORIAL_DISMISSED] = dismissed
        }
    }
}
