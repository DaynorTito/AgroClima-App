package com.example.agroclima.domain.model

data class UserProfile(
    val id: String,
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val alerts: Boolean,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String?,
    val country: String?,
    val createdAt: String
)

sealed interface FieldUpdate<out T> {
    data object Unchanged : FieldUpdate<Nothing>
    data object Clear : FieldUpdate<Nothing>
    data class Set<T>(val value: T) : FieldUpdate<T>
}

data class ProfileUpdate(
    val firstName: String? = null,
    val lastName: String? = null,
    val city: FieldUpdate<String> = FieldUpdate.Unchanged,
    val country: FieldUpdate<String> = FieldUpdate.Unchanged
)
