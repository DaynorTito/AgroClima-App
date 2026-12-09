package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequestDto(
    val usernameEmail: String,
    val password: String
)

@Serializable
data class IdentityDto(
    val id: String,
    val usernameEmail: String
)

@Serializable
data class LoginResponseDto(
    val user: IdentityDto,
    val token: String
)

@Serializable
data class ProfileEnvelopeDto(
    val user: ProfileDto
)

@Serializable
data class ProfileDto(
    val id: String,
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val alerts: Boolean,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String? = null,
    val country: String? = null,
    val createdAt: String
)

@Serializable
data class RegisterRequestDto(
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val password: String,
    val alerts: Boolean,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String? = null,
    val country: String? = null
)

@Serializable
data class RegisterResponseDto(
    val user: IdentityDto
)

@Serializable
data class UpdatePasswordRequestDto(
    val currentPassword: String,
    val newPassword: String
)

@Serializable
data class UpdatePasswordResponseDto(
    val user: IdentityDto
)

@Serializable
data class UpdateLocationRequestDto(
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String? = null,
    val country: String? = null
)

@Serializable
data class UpdateLocationResponseDto(
    val user: UpdatedLocationUserDto
)

@Serializable
data class UpdatedLocationUserDto(
    val id: String,
    val usernameEmail: String,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String? = null,
    val country: String? = null
)

@Serializable
data class AlertPreferencesEnvelopeDto(
    val preferences: AlertPreferencesDto
)

@Serializable
data class AlertPreferencesDto(
    val alerts: Boolean,
    val notifyOnImprovement: Boolean,
    val notifyOnWorsening: Boolean,
    val minUrgency: String
)
