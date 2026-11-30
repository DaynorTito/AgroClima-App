package com.example.agroclima.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crops")
data class CropEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String
)