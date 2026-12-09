package com.example.agroclima.domain.model

data class RegistrationData(
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val password: String,
    val alerts: Boolean
)
