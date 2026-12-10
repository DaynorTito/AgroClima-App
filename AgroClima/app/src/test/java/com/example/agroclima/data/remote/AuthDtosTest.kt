package com.example.agroclima.data.remote

import com.example.agroclima.data.local.db.entity.UserEntity
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.mapper.toEntity
import com.example.agroclima.data.remote.dto.LoginResponseDto
import com.example.agroclima.data.remote.dto.ProfileDto
import com.example.agroclima.data.remote.dto.ProfileEnvelopeDto
import kotlinx.serialization.decodeFromString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthDtosTest {
    @Test
    fun loginResponseDecodesIdentityAndToken() {
        val response = JsonProvider.json.decodeFromString<LoginResponseDto>(
            """{"user":{"id":"user-1","usernameEmail":"farmer01"},"token":"session-token"}"""
        )

        assertEquals("user-1", response.user.id)
        assertEquals("farmer01", response.user.usernameEmail)
        assertEquals("session-token", response.token)
    }

    @Test
    fun profileDecodesNullableCityAndCountryAndMapsWithoutLoss() {
        val envelope = JsonProvider.json.decodeFromString<ProfileEnvelopeDto>(
            """{"user":{"id":"user-1","firstName":"Ana","lastName":"Farmer","usernameEmail":"ana@example.com","alerts":true,"locationLatitude":-17.39,"locationLongitude":-66.16,"city":null,"country":null,"createdAt":"2026-01-01T00:00:00Z"}}"""
        )

        assertNull(envelope.user.city)
        assertNull(envelope.user.country)

        val entity = envelope.user.toEntity(fetchedAt = 123L)
        assertEquals(
            UserEntity(
                id = "user-1",
                firstName = "Ana",
                lastName = "Farmer",
                usernameEmail = "ana@example.com",
                alerts = true,
                locationLatitude = -17.39,
                locationLongitude = -66.16,
                city = null,
                country = null,
                createdAt = "2026-01-01T00:00:00Z",
                fetchedAt = 123L
            ),
            entity
        )
        assertEquals(entity.id, entity.toDomain().id)
        assertNull(entity.toDomain().city)
        assertNull(entity.toDomain().country)
    }

    @Test
    fun profileUsesNullableDefaultsWhenCityAndCountryAreAbsent() {
        val profile = JsonProvider.json.decodeFromString<ProfileDto>(
            """{"id":"user-1","firstName":"Ana","lastName":"Farmer","usernameEmail":"ana@example.com","alerts":true,"locationLatitude":-17.39,"locationLongitude":-66.16,"createdAt":"2026-01-01T00:00:00Z"}"""
        )

        assertNull(profile.city)
        assertNull(profile.country)
    }
}
