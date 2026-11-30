package com.example.agroclima.data

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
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

private val USERNAME_KEY = stringPreferencesKey("username")

class UserPreferences(private val dataStore: DataStore<Preferences>) {

    val usernameFlow: Flow<String> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[USERNAME_KEY] ?: "" }

    suspend fun saveUsername(username: String) {
        dataStore.edit { it[USERNAME_KEY] = username }
    }

    suspend fun clearUsername() {
        dataStore.edit { it.remove(USERNAME_KEY) }
    }
}