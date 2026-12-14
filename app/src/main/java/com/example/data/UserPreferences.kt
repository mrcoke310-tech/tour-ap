package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.skDataStore: DataStore<Preferences> by preferencesDataStore(name = "sk_tournaments_prefs")

data class LocalAppPreferences(
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val matchRemindersEnabled: Boolean = true,
    val promoAlertsEnabled: Boolean = true,
    val lowMotionMode: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val MATCH_REMINDERS = booleanPreferencesKey("match_reminders_enabled")
        val PROMO_ALERTS = booleanPreferencesKey("promo_alerts_enabled")
        val LOW_MOTION = booleanPreferencesKey("low_motion_mode")
    }

    val preferencesFlow: Flow<LocalAppPreferences> = context.skDataStore.data.map { prefs ->
        LocalAppPreferences(
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            matchRemindersEnabled = prefs[Keys.MATCH_REMINDERS] ?: true,
            promoAlertsEnabled = prefs[Keys.PROMO_ALERTS] ?: true,
            lowMotionMode = prefs[Keys.LOW_MOTION] ?: false
        )
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setHaptics(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setMatchReminders(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.MATCH_REMINDERS] = enabled }
    }

    suspend fun setPromoAlerts(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.PROMO_ALERTS] = enabled }
    }

    suspend fun setLowMotionMode(enabled: Boolean) {
        context.skDataStore.edit { it[Keys.LOW_MOTION] = enabled }
    }
}
