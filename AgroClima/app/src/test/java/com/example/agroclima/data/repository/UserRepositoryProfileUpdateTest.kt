package com.example.agroclima.data.repository

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.db.dao.UserDao
import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.UserApi
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.ProfileUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class UserRepositoryProfileUpdateTest {
    @Test
    fun refreshProfileUpsertsAndObserveProfileMapsTheCachedDomainModel() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse().setResponseCode(200).setBody(profileBody(city = "Cochabamba"))
            )
            val dao = FakeUserDao()
            val repository = UserRepositoryImpl(userApi(helper), dao) { 123L }

            val result = repository.refreshProfile()

            assertTrue(result is AppResult.Success)
            assertEquals("Ana", dao.profile.value?.firstName)
            assertEquals("Cochabamba", repository.observeProfile().first()?.city)
            assertEquals(123L, dao.profile.value?.fetchedAt)
        }
    }

    @Test
    fun refreshProfileFailureKeepsExistingCachedProfile() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(503)
                    .setBody("""{"message":"unavailable","error":{"code":"SERVICE_UNAVAILABLE"}}""")
            )
            val dao = FakeUserDao().apply {
                profile.value = UserEntity(
                    id = "user-1",
                    firstName = "Ana",
                    lastName = "Farmer",
                    usernameEmail = "ana@example.com",
                    alerts = true,
                    locationLatitude = -17.39,
                    locationLongitude = -66.16,
                    city = "Cochabamba",
                    country = "Bolivia",
                    createdAt = "2026-01-01T00:00:00Z",
                    fetchedAt = 1L
                )
            }
            val repository = UserRepositoryImpl(userApi(helper), dao) { 123L }

            val result = repository.refreshProfile()

            assertTrue(result is AppResult.Failure)
            assertEquals("Cochabamba", dao.profile.value?.city)
            assertEquals(1L, dao.profile.value?.fetchedAt)
        }
    }

    @Test
    fun profilePatchIncludesOnlyChangedFieldsAndExplicitNullForClearedCity() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse().setResponseCode(200).setBody(profileBody(city = null))
            )
            val dao = FakeUserDao()
            val repository = UserRepositoryImpl(userApi(helper), dao) { 123L }

            val result = repository.updateProfile(
                ProfileUpdate(city = FieldUpdate.Clear)
            )

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertTrue(result is AppResult.Success)
            assertEquals("PATCH", request.method)
            assertEquals("/users/me", request.path)
            assertEquals(setOf("city"), body.keys)
            assertEquals(JsonNull, body["city"])
            assertEquals(null, dao.profile.value?.city)
        }
    }

    @Test
    fun locationUpdateSendsSelectedCoordinatesAndRefreshesCachedProfile() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setBody(
                        """{"message":"updated","error":null,"user":{"id":"user-1","usernameEmail":"ana@example.com","locationLatitude":-16.5,"locationLongitude":-64.5,"city":"La Paz","country":"Bolivia"}}"""
                    )
            )
            val dao = FakeUserDao().apply {
                profile.value = UserEntity(
                    id = "user-1",
                    firstName = "Ana",
                    lastName = "Farmer",
                    usernameEmail = "ana@example.com",
                    alerts = true,
                    locationLatitude = -17.39,
                    locationLongitude = -66.16,
                    city = "Cochabamba",
                    country = "Bolivia",
                    createdAt = "2026-01-01T00:00:00Z",
                    fetchedAt = 1L
                )
            }
            val repository = UserRepositoryImpl(userApi(helper), dao) { 123L }

            val result = repository.updateLocation(
                PickedLocation(-16.5, -64.5, "La Paz", "Bolivia")
            )

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertTrue(result is AppResult.Success)
            assertEquals("PUT", request.method)
            assertEquals("/users/me/location", request.path)
            assertEquals(-16.5, body["locationLatitude"].toString().toDouble(), 0.0)
            assertEquals(-64.5, body["locationLongitude"].toString().toDouble(), 0.0)
            assertEquals("La Paz", dao.profile.value?.city)
            assertEquals(-16.5, dao.profile.value?.locationLatitude ?: 0.0, 0.0)
            assertEquals(123L, dao.profile.value?.fetchedAt)
        }
    }

    private fun userApi(helper: MockWebServerHelper): UserApi =
        Retrofit.Builder()
            .baseUrl(helper.start())
            .client(OkHttpClient())
            .addConverterFactory(
                JsonProvider.json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(UserApi::class.java)

    private fun profileBody(city: String?): String =
        """{"message":"updated","error":null,"user":{"id":"user-1","firstName":"Ana","lastName":"Farmer","usernameEmail":"ana@example.com","alerts":true,"locationLatitude":-17.39,"locationLongitude":-66.16,"city":${city?.let { "\"$it\"" } ?: "null"},"country":"Bolivia","createdAt":"2026-01-01T00:00:00Z"}}"""

    private class FakeUserDao : UserDao {
        val profile = MutableStateFlow<UserEntity?>(null)

        override fun observeProfile(): Flow<UserEntity?> = profile
        override suspend fun getProfile(): UserEntity? = profile.value
        override suspend fun upsert(profile: UserEntity) {
            this.profile.value = profile
        }
        override suspend fun clear() {
            profile.value = null
        }
    }
}
