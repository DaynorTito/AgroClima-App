package com.example.agroclima.data.remote

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.data.local.session.SessionStore
import com.example.agroclima.data.session.SessionManager
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthInterceptorTest {
    @Test
    fun addsBearerHeaderForAuthenticatedRequestsAndStripsPublicHeaders() = runBlocking {
        val server = MockWebServerHelper()
        server.server.enqueue(MockResponse())
        server.server.enqueue(MockResponse())
        val sessionManager = SessionManager(FakeSessionStore("session-token"))
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        try {
            client.newCall(
                Request.Builder()
                    .url(server.start())
                    .header("Authorization", "Bearer stale-token")
                    .build()
            ).execute().close()
            client.newCall(
                Request.Builder()
                    .url(server.server.url("/public"))
                    .header("X-Public", "true")
                    .header("Authorization", "Bearer stale-token")
                    .build()
            ).execute().close()

            val authenticatedRequest = server.server.takeRequest()
            val publicRequest = server.server.takeRequest()

            assertEquals("Bearer session-token", authenticatedRequest.getHeader("Authorization"))
            assertNull(authenticatedRequest.getHeader("X-Public"))
            assertNull(publicRequest.getHeader("Authorization"))
            assertNull(publicRequest.getHeader("X-Public"))
        } finally {
            server.close()
        }
    }

    @Test
    fun concurrentExpiredResponsesClearAndEmitOnce() = runBlocking {
        val server = MockWebServerHelper()
        val errorResponse = MockResponse()
            .setResponseCode(401)
            .setHeader("Content-Type", "application/json")
            .setBody("""{"message":"Expired","error":{"code":"SESSION_EXPIRED"}}""")
        server.server.enqueue(errorResponse)
        server.server.enqueue(errorResponse)
        val store = FakeSessionStore("session-token")
        val sessionManager = SessionManager(store)
        val emittedEvents = mutableListOf<Unit>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            sessionManager.expired.collect { emittedEvents += it }
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        try {
            server.start()
            (1..2).map {
                async(Dispatchers.IO) {
                    client.newCall(Request.Builder().url(server.server.url("/protected")).build())
                        .execute()
                        .close()
                }
            }.awaitAll()

            assertEquals(1, store.clearCount)
            assertEquals(1, emittedEvents.size)
        } finally {
            collector.cancelAndJoin()
            server.close()
        }
    }

    @Test
    fun invalidCredentialsDoNotInvalidateSession() = runBlocking {
        val server = MockWebServerHelper()
        server.server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"error":{"code":"INVALID_CREDENTIALS"}}""")
        )
        val store = FakeSessionStore("session-token")
        val sessionManager = SessionManager(store)
        val emittedEvents = mutableListOf<Unit>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) {
            sessionManager.expired.collect { emittedEvents += it }
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()

        try {
            client.newCall(
                Request.Builder().url(server.start()).build()
            ).execute().close()

            assertEquals(0, store.clearCount)
            assertEquals("session-token", store.readToken())
            assertEquals(0, emittedEvents.size)
        } finally {
            collector.cancelAndJoin()
            server.close()
        }
    }

    private class FakeSessionStore(
        private var token: String?
    ) : SessionStore {
        var clearCount = 0
            private set

        override suspend fun saveToken(token: String) {
            this.token = token
        }

        override suspend fun readToken(): String? = token

        override suspend fun clear() {
            token = null
            clearCount += 1
        }
    }
}
