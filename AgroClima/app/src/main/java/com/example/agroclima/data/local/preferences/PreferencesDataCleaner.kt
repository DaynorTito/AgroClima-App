package com.example.agroclima.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.work.WorkManager
import com.example.agroclima.data.session.LocalDataCleaner
import com.example.agroclima.data.work.PreferenceSyncScheduler

class PreferencesDataCleaner(
    private val dataStore: DataStore<Preferences>,
    private val workManager: WorkManager
) : LocalDataCleaner {
    override suspend fun clear() {
        workManager.cancelUniqueWork(PreferenceSyncScheduler.UNIQUE_WORK_NAME)
        dataStore.edit { preferences ->
            val themeMode = preferences[PreferenceKeys.themeMode]
            preferences.clear()
            if (themeMode != null) {
                preferences[PreferenceKeys.themeMode] = themeMode
            }
        }
    }
}
