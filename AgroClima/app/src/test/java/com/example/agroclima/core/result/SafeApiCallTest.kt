package com.example.agroclima.core.result

import com.example.agroclima.MockWebServerHelper
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET
import java.io.IOException
import java.net.SocketTimeoutException

class SafeApiCallTest {
    @Test
    fun mapsIoFailuresToNetwork() = runBlocking {
        val result = safeApiCall<String> {
            throw IOException("offline")
        }

        assertEquals(AppResult.Failure(AppError.Network), result)
    }

    @Test
    fun mapsTimeoutsToNetwork() = runBlocking {
        val result = safeApiCall<String> {
            throw SocketTimeoutException("timed out")
        }

        assertEquals(AppResult.Failure(AppError.Network), result)
    }

    @Test
    fun mapsSerializationFailuresToUnexpected() = runBlocking {
        val exception = SerializationException("Malformed success response")
        val result = safeApiCall<String> {
            throw exception
        }

        assertEquals(AppResult.Failure(AppError.Unexpected(exception)), result)
    }

    @Test
    fun acceptsNoContentResponseWithoutParsingABody() = runBlocking {
        val server = MockWebServerHelper()
        server.server.enqueue(MockResponse().setResponseCode(204))

        try {
            val service = Retrofit.Builder()
                .baseUrl(server.start())
                .build()
                .create(NoContentService::class.java)
            val result = safeApiCall { service.noContent() }

            assertEquals(AppResult.Success(Unit), result)
        } finally {
            server.close()
        }
    }

    @Test
    fun mapsMalformedSuccessBodyToUnexpected() = runBlocking {
        val server = MockWebServerHelper()
        server.server.enqueue(MockResponse().setBody("{malformed"))

        try {
            val service = Retrofit.Builder()
                .baseUrl(server.start())
                .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(JsonService::class.java)
            val result = safeApiCall { service.getPayload() }

            assertTrue(result is AppResult.Failure && result.error is AppError.Unexpected)
        } finally {
            server.close()
        }
    }

    private interface NoContentService {
        @GET("/")
        suspend fun noContent(): Unit
    }

    private interface JsonService {
        @GET("/")
        suspend fun getPayload(): TestPayload
    }

    @Serializable
    private data class TestPayload(val value: String)
}
