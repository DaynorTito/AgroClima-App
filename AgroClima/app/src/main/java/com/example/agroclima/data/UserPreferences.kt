package com.example.agroclima.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

val Context.dataStore by preferencesDataStore(name = "agroclima_user_prefs")

private val USERNAME_KEY        = stringPreferencesKey("username")
private val LANGUAGE_KEY        = stringPreferencesKey("language")
private val NOTIFY_WORSENS_KEY  = booleanPreferencesKey("notify_worsens")
private val NOTIFY_IMPROVES_KEY = booleanPreferencesKey("notify_improves")

enum class AppLanguage(val code: String) {
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: SPANISH
    }
}

data class UserSettings(
    val language: AppLanguage,
    val notifyWorsens: Boolean,
    val notifyImproves: Boolean,
)

class UserPreferences(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.dataStore)

    private val safeData: Flow<Preferences> = dataStore.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val usernameFlow: Flow<String> = safeData.map { it[USERNAME_KEY] ?: "" }

    val settingsFlow: Flow<UserSettings> = safeData.map { p ->
        UserSettings(
            language        = AppLanguage.fromCode(p[LANGUAGE_KEY] ?: AppLanguage.SPANISH.code),
            notifyWorsens   = p[NOTIFY_WORSENS_KEY]  ?: false,
            notifyImproves  = p[NOTIFY_IMPROVES_KEY] ?: false,
        )
    }

    suspend fun saveUsername(username: String) {
        dataStore.edit { it[USERNAME_KEY] = username }
    }

    suspend fun clearUsername() {
        dataStore.edit { it.remove(USERNAME_KEY) }
    }

    suspend fun saveLanguage(language: AppLanguage) {
        dataStore.edit { it[LANGUAGE_KEY] = language.code }
    }

    suspend fun saveNotifyWorsens(enabled: Boolean) {
        dataStore.edit { it[NOTIFY_WORSENS_KEY] = enabled }
    }

    suspend fun saveNotifyImproves(enabled: Boolean) {
        dataStore.edit { it[NOTIFY_IMPROVES_KEY] = enabled }
    }
}