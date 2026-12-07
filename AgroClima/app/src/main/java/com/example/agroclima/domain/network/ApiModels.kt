package com.example.agroclima.domain.network

data class LoginRequest(
    val usernameEmail: String,
    val password: String
)

data class Identity(
    val id: String,
    val usernameEmail: String
)

data class LoginResponse(
    val message: String?,
    val error: Any?,
    val user: Identity?,
    val token: String?
)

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

data class IdentityResponse(
    val message: String?,
    val error: Any?,
    val user: Identity?
)