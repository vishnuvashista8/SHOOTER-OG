package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cameraShooterPrefs by preferencesDataStore(name = "camera_shooter_settings")

class SettingsStore(private val context: Context) {
    private val keyMusicVol = floatPreferencesKey("music_volume")
    private val keySfxVol = floatPreferencesKey("sfx_volume")
    private val keyQuality = stringPreferencesKey("graphics_quality")
    private val keySimArena = booleanPreferencesKey("prefer_simulated_arena")

    val settingsFlow: Flow<SettingsState> = context.applicationContext.cameraShooterPrefs.data.map { prefs ->
        SettingsState(
            musicVolume = (prefs[keyMusicVol] ?: 0.45f).coerceIn(0f, 1f),
            sfxVolume = (prefs[keySfxVol] ?: 0.8f).coerceIn(0f, 1f),
            graphicsQuality = GraphicsQuality.fromRaw(prefs[keyQuality]),
            preferSimulatedArena = prefs[keySimArena] ?: false
        )
    }

    suspend fun setMusicVolume(volume: Float) {
        context.applicationContext.cameraShooterPrefs.edit {
            it[keyMusicVol] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.applicationContext.cameraShooterPrefs.edit {
            it[keySfxVol] = volume.coerceIn(0f, 1f)
        }
    }

    suspend fun setGraphicsQuality(quality: GraphicsQuality) {
        context.applicationContext.cameraShooterPrefs.edit {
            it[keyQuality] = quality.name
        }
    }

    suspend fun setPreferSimulatedArena(prefer: Boolean) {
        context.applicationContext.cameraShooterPrefs.edit {
            it[keySimArena] = prefer
        }
    }
}
