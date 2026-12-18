package com.bootcreator.studio.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.basSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "bas_settings")

class SettingsRepository(private val context: Context) {

    val settings: Flow<BasAppSettings> = context.basSettingsDataStore.data.map { prefs ->
        BasAppSettings(
            autoCheckUpdates = prefs[KEY_AUTO_CHECK_UPDATES] ?: false,
            preferRootApkInstall = prefs[KEY_PREFER_ROOT_APK_INSTALL] ?: false,
            languageTag = prefs[KEY_LANGUAGE_TAG] ?: "",
        )
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.basSettingsDataStore.edit { it[KEY_AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setPreferRootApkInstall(enabled: Boolean) {
        context.basSettingsDataStore.edit { it[KEY_PREFER_ROOT_APK_INSTALL] = enabled }
    }

    suspend fun setLanguageTag(tag: String) {
        context.basSettingsDataStore.edit { it[KEY_LANGUAGE_TAG] = tag }
    }

    companion object {
        private val KEY_AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        private val KEY_PREFER_ROOT_APK_INSTALL = booleanPreferencesKey("prefer_root_apk_install")
        private val KEY_LANGUAGE_TAG = stringPreferencesKey("language_tag")
    }
}
