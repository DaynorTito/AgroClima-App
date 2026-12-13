package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plant_cache",
    indices = [Index("cropId"), Index("name"), Index("lastUpdated")]
)
data class PlantCacheEntity(
    @PrimaryKey val id: String,
    val cropId: String,
    val name: String,
    val description: String?,
    val type: String,
    val age: Int?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String,
    val speciesId: String?,
    val speciesCommonName: String?,
    val speciesScientificName: String?,
    val environmentRequirementsJson: String?,
    val photosJson: String?,
    val createdAt: String,
    val lastUpdated: String,
    val fetchedAt: Long,
    val thumbnailUrl: String? = null
)
