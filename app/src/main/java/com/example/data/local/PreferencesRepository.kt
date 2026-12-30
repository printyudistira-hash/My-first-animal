package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "my_first_animals_prefs")

data class AppPreferences(
    val volume: Float = 0.72f,
    val maxSafeVolume: Float = 0.85f,
    val ttsEnabled: Boolean = true,
    val starsEffectEnabled: Boolean = true
)

class PreferencesRepository(private val context: Context) {
    private val keyVolume = floatPreferencesKey("volume")
    private val keyMaxSafeVolume = floatPreferencesKey("max_safe_volume")
    private val keyTtsEnabled = booleanPreferencesKey("tts_enabled")
    private val keyStarsEnabled = booleanPreferencesKey("stars_enabled")

    val preferencesFlow: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        val maxVol = (prefs[keyMaxSafeVolume] ?: 0.85f).coerceIn(0.25f, 1.0f)
        val vol = (prefs[keyVolume] ?: 0.72f).coerceIn(0f, maxVol)
        AppPreferences(
            volume = vol,
            maxSafeVolume = maxVol,
            ttsEnabled = prefs[keyTtsEnabled] ?: true,
            starsEffectEnabled = prefs[keyStarsEnabled] ?: true
        )
    }

    suspend fun setVolume(volume: Float, maxSafeVolume: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyVolume] = volume.coerceIn(0f, maxSafeVolume)
        }
    }

    suspend fun setMaxSafeVolume(maxVol: Float) {
        val clamped = maxVol.coerceIn(0.25f, 1.0f)
        context.settingsDataStore.edit { prefs ->
            prefs[keyMaxSafeVolume] = clamped
            val current = prefs[keyVolume] ?: 0.72f
            if (current > clamped) {
                prefs[keyVolume] = clamped
            }
        }
    }

    suspend fun setTtsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyTtsEnabled] = enabled
        }
    }

    suspend fun setStarsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[keyStarsEnabled] = enabled
        }
    }
}
