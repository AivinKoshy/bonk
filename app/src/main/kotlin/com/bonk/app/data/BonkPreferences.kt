package com.bonk.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.bonkDataStore: DataStore<Preferences> by preferencesDataStore(name = "bonk_settings")

class BonkPreferences(private val context: Context) {

    companion object {
        val KEY_INTERVAL_MINUTES = intPreferencesKey("interval_minutes")
        val KEY_SNOOZE_MINUTES = intPreferencesKey("snooze_minutes")
        val KEY_SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val KEY_YOUTUBE_ENABLED = booleanPreferencesKey("youtube_enabled")
        val KEY_INSTAGRAM_ENABLED = booleanPreferencesKey("instagram_enabled")
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_DAY_START_HOUR = intPreferencesKey("day_start_hour")

        const val DEFAULT_INTERVAL_MINUTES = 5
        const val DEFAULT_SNOOZE_MINUTES = 5
        const val DEFAULT_DAY_START_HOUR = 0 // 12:00 AM (Midnight)
    }

    val intervalMinutes: Flow<Int> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_INTERVAL_MINUTES] ?: DEFAULT_INTERVAL_MINUTES
    }

    val snoozeMinutes: Flow<Int> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_SNOOZE_MINUTES] ?: DEFAULT_SNOOZE_MINUTES
    }

    val dayStartHour: Flow<Int> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_DAY_START_HOUR] ?: DEFAULT_DAY_START_HOUR
    }

    val soundEnabled: Flow<Boolean> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_SOUND_ENABLED] ?: true
    }

    val youtubeEnabled: Flow<Boolean> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_YOUTUBE_ENABLED] ?: true
    }

    val instagramEnabled: Flow<Boolean> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_INSTAGRAM_ENABLED] ?: true
    }

    val onboardingCompleted: Flow<Boolean> = context.bonkDataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_COMPLETED] ?: false
    }

    suspend fun setIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 120)
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_INTERVAL_MINUTES] = clamped
        }
    }

    suspend fun setSnoozeMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 60)
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_SNOOZE_MINUTES] = clamped
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_SOUND_ENABLED] = enabled
        }
    }

    suspend fun setYouTubeEnabled(enabled: Boolean) {
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_YOUTUBE_ENABLED] = enabled
        }
    }

    suspend fun setInstagramEnabled(enabled: Boolean) {
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_INSTAGRAM_ENABLED] = enabled
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun setDayStartHour(hour: Int) {
        val clamped = hour.coerceIn(0, 12)
        context.bonkDataStore.edit { prefs ->
            prefs[KEY_DAY_START_HOUR] = clamped
        }
    }
}
