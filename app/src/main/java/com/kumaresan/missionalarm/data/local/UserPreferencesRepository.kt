package com.kumaresan.missionalarm.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mission_alarm_prefs")

data class UserPreferences(
    val use24HourFormat: Boolean = false,
    val permissionBannerDismissed: Boolean = false,
    val autostartAcknowledged: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val PERMISSION_BANNER_DISMISSED = booleanPreferencesKey("permission_banner_dismissed")
        val AUTOSTART_ACKNOWLEDGED = booleanPreferencesKey("autostart_acknowledged")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            use24HourFormat = prefs[Keys.USE_24_HOUR] ?: false,
            permissionBannerDismissed = prefs[Keys.PERMISSION_BANNER_DISMISSED] ?: false,
            autostartAcknowledged = prefs[Keys.AUTOSTART_ACKNOWLEDGED] ?: false
        )
    }

    suspend fun setUse24HourFormat(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.USE_24_HOUR] = enabled
        }
    }

    suspend fun setPermissionBannerDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PERMISSION_BANNER_DISMISSED] = dismissed
        }
    }
    
    suspend fun setAutostartAcknowledged(acknowledged: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTOSTART_ACKNOWLEDGED] = acknowledged
        }
    }
}
