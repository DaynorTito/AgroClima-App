package com.example.agroclima.data.local.session

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.GeneralSecurityException

internal val Context.sessionDataStore by preferencesDataStore(name = "agroclima_session")
internal val encryptedSessionTokenKey = stringPreferencesKey("encrypted_access_token")

class DataStoreSessionStore(
    private val dataStore: DataStore<Preferences>,
    private val tokenCipher: TokenCipher
) : SessionStore {
    constructor(context: Context) : this(
        context.applicationContext.sessionDataStore,
        TokenCipher()
    )

    override suspend fun saveToken(token: String) {
        require(token.isNotEmpty()) { "Session token must not be empty." }
        val encryptedToken = tokenCipher.encrypt(token)
        dataStore.edit { preferences ->
            preferences[encryptedSessionTokenKey] = encryptedToken
        }
    }

    override suspend fun readToken(): String? {
        val encryptedToken = dataStore.data.first()[encryptedSessionTokenKey] ?: return null
        return try {
            tokenCipher.decrypt(encryptedToken)
        } catch (_: GeneralSecurityException) {
            clear()
            null
        } catch (_: IllegalArgumentException) {
            clear()
            null
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(encryptedSessionTokenKey)
        }
    }
}
