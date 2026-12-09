package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlertSoundMode
import com.example.model.ReminderMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dayGridDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "daygrid_preferences"
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ALERT_LEAD_MINUTES = intPreferencesKey("alert_lead_minutes")
        val ALERT_SOUND_MODE = stringPreferencesKey("alert_sound_mode")
        val HAS_SEEDED_INITIAL_V2 = booleanPreferencesKey("has_seeded_initial_v2")
    }

    /** Defaults to Crisp Light Mode (false) as confirmed by the user. */
    val isDarkMode: Flow<Boolean> = context.dayGridDataStore.data.map { prefs ->
        prefs[Keys.IS_DARK_MODE] ?: false
    }

    val notificationsEnabled: Flow<Boolean> = context.dayGridDataStore.data.map { prefs ->
        prefs[Keys.NOTIFICATIONS_ENABLED] ?: false
    }

    /** Defaults to 5 minutes before scheduled Start Time. */
    val alertLeadMinutes: Flow<Int> = context.dayGridDataStore.data.map { prefs ->
        val raw = prefs[Keys.ALERT_LEAD_MINUTES] ?: ReminderMath.DEFAULT_LEAD_MINUTES
        if (raw in ALLOWED_LEAD_MINUTES) raw else ReminderMath.DEFAULT_LEAD_MINUTES
    }

    /** Defaults to Loud Digital Alarm. */
    val alertSoundMode: Flow<AlertSoundMode> = context.dayGridDataStore.data.map { prefs ->
        AlertSoundMode.fromName(prefs[Keys.ALERT_SOUND_MODE])
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dayGridDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_MODE] = enabled
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dayGridDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }

    suspend fun setAlertLeadMinutes(minutes: Int) {
        val safeMinutes = if (minutes in ALLOWED_LEAD_MINUTES) minutes else ReminderMath.DEFAULT_LEAD_MINUTES
        context.dayGridDataStore.edit { prefs ->
            prefs[Keys.ALERT_LEAD_MINUTES] = safeMinutes
        }
    }

    suspend fun setAlertSoundMode(mode: AlertSoundMode) {
        context.dayGridDataStore.edit { prefs ->
            prefs[Keys.ALERT_SOUND_MODE] = mode.name
        }
    }

    suspend fun hasSeededInitialRoutine(): Boolean {
        return context.dayGridDataStore.data.first()[Keys.HAS_SEEDED_INITIAL_V2] ?: false
    }

    suspend fun markInitialRoutineSeeded() {
        context.dayGridDataStore.edit { prefs ->
            prefs[Keys.HAS_SEEDED_INITIAL_V2] = true
        }
    }

    companion object {
        val ALLOWED_LEAD_MINUTES = listOf(1, 5, 10)
    }
}
