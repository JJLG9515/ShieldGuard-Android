package com.shieldguard.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shieldguard.app.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "shieldguard_settings")

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = prefs[KEY_THEME] ?: "SYSTEM",
            languageTag = prefs[KEY_LANGUAGE] ?: "es",
            scheduledScanInterval = prefs[KEY_SCHEDULE] ?: "OFF",
            scanWifiOnly = prefs[KEY_WIFI_ONLY] ?: true,
            cloudLookupEnabled = prefs[KEY_CLOUD_ENABLED] ?: false,
            cloudConsentAccepted = prefs[KEY_CLOUD_CONSENT] ?: false,
            showSystemApps = prefs[KEY_SHOW_SYSTEM] ?: false
        )
    }

    suspend fun updateTheme(mode: String) {
        context.dataStore.edit { it[KEY_THEME] = mode }
    }

    suspend fun updateLanguage(tag: String) {
        context.dataStore.edit { it[KEY_LANGUAGE] = tag }
    }

    suspend fun updateSchedule(interval: String) {
        context.dataStore.edit { it[KEY_SCHEDULE] = interval }
    }

    suspend fun updateScanWifiOnly(wifiOnly: Boolean) {
        context.dataStore.edit { it[KEY_WIFI_ONLY] = wifiOnly }
    }

    suspend fun updateCloudConsent(accepted: Boolean, enabled: Boolean) {
        context.dataStore.edit {
            it[KEY_CLOUD_CONSENT] = accepted
            it[KEY_CLOUD_ENABLED] = accepted && enabled
        }
    }

    suspend fun updateShowSystemApps(show: Boolean) {
        context.dataStore.edit { it[KEY_SHOW_SYSTEM] = show }
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey("theme_mode")
        private val KEY_LANGUAGE = stringPreferencesKey("language_tag")
        private val KEY_SCHEDULE = stringPreferencesKey("scheduled_scan_interval")
        private val KEY_WIFI_ONLY = booleanPreferencesKey("scan_wifi_only")
        private val KEY_CLOUD_ENABLED = booleanPreferencesKey("cloud_lookup_enabled")
        private val KEY_CLOUD_CONSENT = booleanPreferencesKey("cloud_consent_accepted")
        private val KEY_SHOW_SYSTEM = booleanPreferencesKey("show_system_apps")
    }
}
