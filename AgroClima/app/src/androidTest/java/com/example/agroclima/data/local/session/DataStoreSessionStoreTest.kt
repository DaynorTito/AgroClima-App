package com.example.agroclima.data.local.session

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class DataStoreSessionStoreTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun roundTripsTokenWithoutPersistingPlaintext() = runBlocking {
        withSessionStore { dataStore, store ->
            val token = "test-session-token"

            store.saveToken(token)

            assertEquals(token, store.readToken())
            val persistedValues = dataStore.data.first().asMap().values
            assertFalse(persistedValues.contains(token))
        }
    }

    @Test
    fun clearsCorruptedCiphertextAndReturnsSignedOut() = runBlocking {
        withSessionStore { dataStore, store ->
            store.saveToken("test-session-token")
            val encryptedToken = dataStore.data.first()[encryptedSessionTokenKey].orEmpty()
            val bytes = Base64.decode(encryptedToken, Base64.NO_WRAP)
            bytes[bytes.lastIndex] = (bytes.last().toInt() xor 1).toByte()
            dataStore.edit { preferences ->
                preferences[encryptedSessionTokenKey] =
                    Base64.encodeToString(bytes, Base64.NO_WRAP)
            }

            assertNull(store.readToken())
            assertNull(dataStore.data.first()[encryptedSessionTokenKey])
        }
    }

    private suspend fun withSessionStore(
        block: suspend (DataStore<Preferences>, DataStoreSessionStore) -> Unit
    ) {
        val file = context.preferencesDataStoreFile("session-test-${UUID.randomUUID()}")
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { file }
        )

        try {
            block(dataStore, DataStoreSessionStore(dataStore, TokenCipher()))
        } finally {
            scope.cancel()
            file.delete()
        }
    }
}
