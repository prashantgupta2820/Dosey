package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.doseyDataStore by preferencesDataStore(name = "dosey_preferences")

data class UserSettings(
    val isLoggedIn: Boolean = false,
    val activeMemberId: Long = -1L,
    val largeTextMode: Boolean = false,
    val highContrastMode: Boolean = false,
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val defaultAdvanceMinutes: Int = 5,
    val alarmSoundDurationSeconds: Int = 8
)

class DoseyPreferences(private val context: Context) {

    private object Keys {
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val ACTIVE_MEMBER_ID = longPreferencesKey("active_member_id")
        val LARGE_TEXT_MODE = booleanPreferencesKey("large_text_mode")
        val HIGH_CONTRAST_MODE = booleanPreferencesKey("high_contrast_mode")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val DEFAULT_ADVANCE_MINUTES = intPreferencesKey("default_advance_minutes")
        val ALARM_SOUND_DURATION_SECONDS = intPreferencesKey("alarm_sound_duration_seconds")
    }

    val settingsFlow: Flow<UserSettings> = context.doseyDataStore.data.map { prefs ->
        UserSettings(
            isLoggedIn = prefs[Keys.IS_LOGGED_IN] ?: false,
            activeMemberId = prefs[Keys.ACTIVE_MEMBER_ID] ?: -1L,
            largeTextMode = prefs[Keys.LARGE_TEXT_MODE] ?: false,
            highContrastMode = prefs[Keys.HIGH_CONTRAST_MODE] ?: false,
            darkMode = prefs[Keys.DARK_MODE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            defaultAdvanceMinutes = prefs[Keys.DEFAULT_ADVANCE_MINUTES] ?: 5,
            alarmSoundDurationSeconds = prefs[Keys.ALARM_SOUND_DURATION_SECONDS] ?: 8
        )
    }

    suspend fun setLoggedIn(loggedIn: Boolean, activeMemberId: Long? = null) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.IS_LOGGED_IN] = loggedIn
            if (activeMemberId != null) {
                prefs[Keys.ACTIVE_MEMBER_ID] = activeMemberId
            }
        }
    }

    suspend fun setActiveMemberId(memberId: Long) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_MEMBER_ID] = memberId
        }
    }

    suspend fun setLargeTextMode(enabled: Boolean) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.LARGE_TEXT_MODE] = enabled
        }
    }

    suspend fun setHighContrastMode(enabled: Boolean) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.HIGH_CONTRAST_MODE] = enabled
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setDefaultAdvanceMinutes(minutes: Int) {
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_ADVANCE_MINUTES] = minutes.coerceIn(1, 60)
        }
    }

    suspend fun setAlarmSoundDurationSeconds(seconds: Int) {
        val normalized = if (seconds <= 0) 0 else seconds.coerceIn(5, 10)
        context.doseyDataStore.edit { prefs ->
            prefs[Keys.ALARM_SOUND_DURATION_SECONDS] = normalized
        }
    }
}
