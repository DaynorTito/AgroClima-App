package com.example.agroclima.data.remote

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.data.local.session.SessionStore
import com.example.agroclima.data.session.SessionManager
import okhttp3.Request
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiClientFactoryTest {
    @Test
    fun releaseClientHasNoLoggingInterceptor() {
        val client = ApiClientFactory.createOkHttpClient(
            SessionManager(FakeSessionStore()),
            isDebug = false
        )

        assertTrue(client.interceptors.none { it is HttpLoggingInterceptor })
        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(30_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
    }

    @Test
    fun debugLoggingUsesBasicLevel() {
        val client = ApiClientFactory.createOkHttpClient(
            SessionManager(FakeSessionStore()),
            isDebug = true
        )
        val logger = client.interceptors.filterIsInstance<HttpLoggingInterceptor>().single()

        assertEquals(HttpLoggingInterceptor.Level.BASIC, logger.level)
    }

    @Test
    fun setsJsonAcceptHeader() {
        val server = MockWebServerHelper()
        val client = ApiClientFactory.createOkHttpClient(
            SessionManager(FakeSessionStore()),
            isDebug = false
        )

        try {
            server.server.enqueue(MockResponse())
            val url = server.start()
            client.newCall(Request.Builder().url(url).build()).execute().close()

            assertEquals("application/json", server.server.takeRequest().getHeader("Accept"))
        } finally {
            server.close()
        }
    }

    private class FakeSessionStore : SessionStore {
        override suspend fun saveToken(token: String) = Unit
        override suspend fun readToken(): String? = null
        override suspend fun clear() = Unit
    }
}
