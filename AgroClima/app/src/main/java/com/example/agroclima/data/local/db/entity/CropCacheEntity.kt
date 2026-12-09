package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "crop_cache",
    indices = [Index("name"), Index("health"), Index("lastUpdated")]
)
data class CropCacheEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val locationLatitude: Double?,
    val locationLongitude: Double?,
    val health: String,
    val plantCount: Int,
    val role: String,
    val createdAt: String,
    val lastUpdated: String,
    val thumbnailUrl: String?,
    val activeAlerts: Int?,
    val photosJson: String?,
    val fetchedAt: Long
)
