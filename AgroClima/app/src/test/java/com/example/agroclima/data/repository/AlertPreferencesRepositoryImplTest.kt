package com.example.agroclima.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.preferences.PreferenceKeys
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.UserApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AlertPreferencesRepositoryImplTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()
    private val dataStoreScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After
    fun cancelDataStoreScope() {
        dataStoreScope.cancel()
    }

    @Test
    fun alertChangeIsSavedDirtyThenOnlyAlertsIsPatched() = runBlocking {
        MockWebServerHelper().use { helper ->
            val repository = repository(helper)
            helper.server.enqueue(
                MockResponse().setResponseCode(200).setBody(preferencesBody(false))
            )

            repository.setAlertsEnabled(false)

            assertFalse(repository.observeAlertsEnabled().first())
            assertTrue(repository.isDirty())
            assertEquals(AppResult.Success(Unit), repository.syncAlertsEnabled())
            assertFalse(repository.isDirty())

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertEquals("PATCH", request.method)
            assertEquals("/users/me/alert-preferences", request.path)
            assertEquals(setOf("alerts"), body.keys)
            assertEquals(false, body["alerts"]?.toString()?.toBoolean())
        }
    }

    @Test
    fun cleanPreferenceRefreshUsesServerValueButDirtyLocalValueWins() = runBlocking {
        MockWebServerHelper().use { helper ->
            val store = newDataStore()
            val repository = AlertPreferencesRepositoryImpl(store, userApi(helper))
            helper.server.enqueue(
                MockResponse().setResponseCode(200).setBody(preferencesBody(false))
            )

            assertEquals(AppResult.Success(false), repository.refreshFromServerIfClean())
            assertFalse(repository.observeAlertsEnabled().first())
            assertFalse(repository.isDirty())

            repository.setAlertsEnabled(true)
            assertEquals(AppResult.Success(true), repository.refreshFromServerIfClean())
            assertEquals(1, helper.server.requestCount)
            assertTrue(repository.observeAlertsEnabled().first())
            assertTrue(repository.isDirty())
        }
    }

    @Test
    fun failedPatchKeepsLocalValueAndDirtyFlag() = runBlocking {
        MockWebServerHelper().use { helper ->
            val repository = repository(helper)
            repository.setAlertsEnabled(false)
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(503)
                    .setBody("""{"message":"unavailable","error":{"code":"SERVER_ERROR"}}""")
            )

            val result = repository.syncAlertsEnabled()

            assertTrue(result is AppResult.Failure)
            assertEquals(503, ((result as AppResult.Failure).error as AppError.Api).status)
            assertFalse(repository.observeAlertsEnabled().first())
            assertTrue(repository.isDirty())
        }
    }

    @Test
    fun validationRejectionCanClearDirtyFlagWithoutChangingSavedValue() = runBlocking {
        MockWebServerHelper().use { helper ->
            val repository = repository(helper)
            repository.setAlertsEnabled(false)

            repository.clearDirtyAfterValidationError()

            assertFalse(repository.isDirty())
            assertFalse(repository.observeAlertsEnabled().first())
        }
    }

    private fun repository(helper: MockWebServerHelper): AlertPreferencesRepositoryImpl =
        AlertPreferencesRepositoryImpl(newDataStore(), userApi(helper))

    private fun newDataStore() = PreferenceDataStoreFactory.create(
        scope = dataStoreScope,
        produceFile = { temporaryFolder.newFile("preferences-${System.nanoTime()}.preferences_pb") }
    )

    private fun userApi(helper: MockWebServerHelper): UserApi {
        val baseUrl = helper.start()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(OkHttpClient())
            .addConverterFactory(
                JsonProvider.json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(UserApi::class.java)
    }

    private fun preferencesBody(alerts: Boolean): String =
        """{"message":"ok","error":null,"preferences":{"alerts":$alerts,"notifyOnImprovement":false,"notifyOnWorsening":true,"minUrgency":"medium"}}"""
}
