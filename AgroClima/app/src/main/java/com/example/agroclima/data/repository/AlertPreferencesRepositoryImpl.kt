package com.example.agroclima.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.preferences.PreferenceKeys
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.data.remote.patchBody
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AlertPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val userApi: UserApi
) : AlertPreferencesRepository {
    override fun observeAlertsEnabled(): Flow<Boolean> =
        dataStore.data.map { preferences ->
            preferences[PreferenceKeys.alertsEnabled] ?: DEFAULT_ALERTS_ENABLED
        }

    override suspend fun isDirty(): Boolean =
        dataStore.data.first()[PreferenceKeys.preferencesDirty] ?: false

    override suspend fun setAlertsEnabled(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.alertsEnabled] = enabled
            preferences[PreferenceKeys.preferencesDirty] = true
        }
    }

    override suspend fun refreshFromServerIfClean(): AppResult<Boolean> =
        safeApiCall {
            val beforeRequest = dataStore.data.first()
            if (beforeRequest[PreferenceKeys.preferencesDirty] == true) {
                beforeRequest[PreferenceKeys.alertsEnabled] ?: DEFAULT_ALERTS_ENABLED
            } else {
                val remoteValue = userApi.getAlertPreferences().preferences.alerts
                dataStore.edit { preferences ->
                    if (preferences[PreferenceKeys.preferencesDirty] != true) {
                        preferences[PreferenceKeys.alertsEnabled] = remoteValue
                    }
                }
                dataStore.data.first()[PreferenceKeys.alertsEnabled] ?: DEFAULT_ALERTS_ENABLED
            }
        }

    override suspend fun syncAlertsEnabled(): AppResult<Unit> =
        safeApiCall {
            val requestedValue =
                dataStore.data.first()[PreferenceKeys.alertsEnabled] ?: DEFAULT_ALERTS_ENABLED
            userApi.updateAlertPreferences(
                patchBody { set("alerts", requestedValue) }
            )
            dataStore.edit { preferences ->
                val currentValue =
                    preferences[PreferenceKeys.alertsEnabled] ?: DEFAULT_ALERTS_ENABLED
                if (currentValue == requestedValue) {
                    preferences[PreferenceKeys.preferencesDirty] = false
                }
            }
        }

    override suspend fun clearDirtyAfterValidationError() {
        dataStore.edit { preferences ->
            preferences[PreferenceKeys.preferencesDirty] = false
        }
    }

    private companion object {
        const val DEFAULT_ALERTS_ENABLED = true
    }
}
