package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserEntity(
    @PrimaryKey val id: String,
    val firstName: String,
    val lastName: String,
    val usernameEmail: String,
    val alerts: Boolean,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val city: String?,
    val country: String?,
    val createdAt: String,
    val fetchedAt: Long
)
