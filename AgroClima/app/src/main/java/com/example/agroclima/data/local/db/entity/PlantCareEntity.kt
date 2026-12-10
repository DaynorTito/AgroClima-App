package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "plant_care")
data class PlantCareEntity(
    @PrimaryKey val plantId: String,
    val json: String,
    val fetchedAt: Long
)
