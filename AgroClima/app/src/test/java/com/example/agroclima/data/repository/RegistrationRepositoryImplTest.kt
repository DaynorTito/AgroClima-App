package com.example.agroclima.data.repository

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.RegistrationData
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class RegistrationRepositoryImplTest {
    @Test
    fun registerSendsOnlyContractFieldsAndOmitsUnknownPlaceDetails() = runBlocking {
        MockWebServerHelper().use { helper ->
            val baseUrl = helper.start()
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody(
                        """{"message":"created","error":null,"user":{"id":"user-1","usernameEmail":"farmer01"}}"""
                    )
            )
            val userApi = Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(OkHttpClient())
                .addConverterFactory(
                    JsonProvider.json.asConverterFactory("application/json".toMediaType())
                )
                .build()
                .create(UserApi::class.java)
            val repository = RegistrationRepositoryImpl(userApi)

            val result = repository.register(
                RegistrationData(
                    firstName = "Ana",
                    lastName = "Farmer",
                    usernameEmail = "farmer01",
                    password = "Abcdef1!",
                    alerts = true
                ),
                PickedLocation(-17.39, -66.16, null, null)
            )

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertEquals(AppResult.Success("farmer01"), result)
            assertEquals("POST", request.method)
            assertEquals("/users", request.path)
            assertEquals("true", request.getHeader("X-Public"))
            assertEquals(
                setOf(
                    "firstName",
                    "lastName",
                    "usernameEmail",
                    "password",
                    "alerts",
                    "locationLatitude",
                    "locationLongitude"
                ),
                body.keys
            )
            assertFalse("confirmPassword" in body)
            assertTrue("city" !in body)
            assertTrue("country" !in body)
        }
    }
}
