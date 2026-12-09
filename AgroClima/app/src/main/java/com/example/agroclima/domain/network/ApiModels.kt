package com.example.agroclima.domain.network

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class LoginRequest(
    val usernameEmail: String,
    val password: String
)

@Serializable
data class Identity(
    val id: String,
    val usernameEmail: String
)

@Serializable
data class LoginResponse(
    val message: String? = null,
    val error: JsonElement? = null,
    val user: Identity? = null,
    val token: String? = null
)

@Serializable
data class RegistrationRequest(
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val password: String,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val alerts: Boolean = true,
    val city: String? = null,
    val country: String? = null
)

@Serializable
data class IdentityResponse(
    val message: String? = null,
    val error: JsonElement? = null,
    val user: Identity? = null
)