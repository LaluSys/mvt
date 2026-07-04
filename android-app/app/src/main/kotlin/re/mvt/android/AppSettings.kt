package re.mvt.android

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mvt_settings")

/**
 * User-controlled settings. [virusTotalEnabled] and [indicatorUpdateEnabled]
 * gate the only two network calls the vendored mvt package can make
 * (mvt.common.virustotal / mvt.common.updates) - both default to *off*,
 * since this app targets F-Droid/sideload distribution and MVT's at-risk
 * user base, where an unexpected network call is a real privacy concern,
 * not just a preference.
 */
object AppSettings {
    private val TIMEZONE = stringPreferencesKey("device_timezone")
    private val BACKUP_PASSWORD = stringPreferencesKey("backup_password")
    private val VT_ENABLED = booleanPreferencesKey("virustotal_enabled")
    private val VT_API_KEY = stringPreferencesKey("virustotal_api_key")
    private val INDICATOR_UPDATE_ENABLED = booleanPreferencesKey("indicator_update_enabled")

    data class Snapshot(
        val timezone: String?,
        val backupPassword: String?,
        val virusTotalEnabled: Boolean,
        val virusTotalApiKey: String?,
        val indicatorUpdateEnabled: Boolean,
    )

    fun flow(context: Context): Flow<Snapshot> = context.dataStore.data.map { prefs ->
        Snapshot(
            timezone = prefs[TIMEZONE],
            backupPassword = prefs[BACKUP_PASSWORD],
            virusTotalEnabled = prefs[VT_ENABLED] ?: false,
            virusTotalApiKey = prefs[VT_API_KEY],
            indicatorUpdateEnabled = prefs[INDICATOR_UPDATE_ENABLED] ?: false,
        )
    }

    suspend fun setTimezone(context: Context, value: String?) {
        context.dataStore.edit { prefs ->
            if (value.isNullOrBlank()) prefs.remove(TIMEZONE) else prefs[TIMEZONE] = value
        }
    }

    suspend fun setBackupPassword(context: Context, value: String?) {
        context.dataStore.edit { prefs ->
            if (value.isNullOrBlank()) prefs.remove(BACKUP_PASSWORD) else prefs[BACKUP_PASSWORD] = value
        }
    }

    suspend fun setVirusTotalEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[VT_ENABLED] = enabled }
    }

    suspend fun setVirusTotalApiKey(context: Context, value: String?) {
        context.dataStore.edit { prefs ->
            if (value.isNullOrBlank()) prefs.remove(VT_API_KEY) else prefs[VT_API_KEY] = value
        }
    }

    suspend fun setIndicatorUpdateEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[INDICATOR_UPDATE_ENABLED] = enabled }
    }
}
