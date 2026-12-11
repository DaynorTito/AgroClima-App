package com.example.agroclima.data.repository

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.ApiErrorKind
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.session.SessionStore
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.AuthApi
import com.example.agroclima.data.session.LocalDataCleaner
import com.example.agroclima.data.session.LogoutHook
import com.example.agroclima.data.session.PostLoginHook
import com.example.agroclima.data.session.SessionHooks
import com.example.agroclima.data.session.SessionManager
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AuthRepositoryImplTest {
    @Test
    fun successfulLoginStoresTokenAndRunsPostLoginHooks() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody("""{"user":{"id":"user-1","usernameEmail":"farmer01"},"token":"session-token"}""")
            )
            val store = FakeSessionStore()
            val hooks = SessionHooks { _, _, _ -> Unit }
            var postLoginRuns = 0
            hooks.postLogin.add(PostLoginHook {
                postLoginRuns++
                Unit
            })
            val repository = AuthRepositoryImpl(
                authApi(helper),
                SessionManager(store),
                hooks
            )

            val result = repository.login("farmer01", "Password1!")

            assertTrue(result is AppResult.Success)
            assertEquals("session-token", store.token)
            assertEquals(1, postLoginRuns)
        }
    }

    @Test
    fun invalidCredentialsDoNotStoreOrClearSession() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(401)
                    .setBody("""{"message":"unauthorized","error":{"code":"INVALID_CREDENTIALS"}}""")
            )
            val store = FakeSessionStore(existingToken = "existing-token")
            val hooks = SessionHooks { _, _, _ -> Unit }
            val repository = AuthRepositoryImpl(
                authApi(helper),
                SessionManager(store),
                hooks
            )

            val result = repository.login("wrong", "Wrong1!")

            assertTrue(result is AppResult.Failure)
            val failure = result as AppResult.Failure
            val apiError = failure.error as AppError.Api
            assertEquals(ApiErrorKind.INVALID_CREDENTIALS, apiError.kind)
            assertEquals("existing-token", store.token)
        }
    }

    @Test
    fun logoutRunsHooksAndCleanersThenClearsToken() = runBlocking {
        MockWebServerHelper().use { helper ->
            val store = FakeSessionStore(existingToken = "session-token")
            val hooks = SessionHooks { _, _, _ -> Unit }
            val executed = mutableListOf<String>()
            hooks.logout.add(LogoutHook {
                executed.add("logout")
                Unit
            })
            hooks.logout.add(LogoutHook {
                executed.add("failed-hook")
                throw IllegalStateException("expected failure")
            })
            hooks.localDataCleaners.add(LocalDataCleaner {
                executed.add("cleaner")
                Unit
            })
            hooks.localDataCleaners.add(LocalDataCleaner {
                executed.add("failed-cleaner")
                throw IllegalStateException("expected failure")
            })
            val repository = AuthRepositoryImpl(
                authApi(helper),
                SessionManager(store),
                hooks
            )

            repository.logout()

            assertNull(store.token)
            assertTrue(executed.containsAll(
                listOf("logout", "failed-hook", "cleaner", "failed-cleaner")
            ))
        }
    }

    private fun authApi(helper: MockWebServerHelper): AuthApi =
        Retrofit.Builder()
            .baseUrl(helper.start())
            .client(OkHttpClient())
            .addConverterFactory(
                JsonProvider.json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(AuthApi::class.java)

    private class FakeSessionStore(
        existingToken: String? = null
    ) : SessionStore {
        var token: String? = existingToken

        override suspend fun saveToken(token: String) {
            this.token = token
        }

        override suspend fun readToken(): String? = token

        override suspend fun clear() {
            token = null
        }
    }
}
