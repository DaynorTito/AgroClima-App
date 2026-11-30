package com.example.agroclima.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "plants",
    foreignKeys = [
        ForeignKey(
            entity = CropEntity::class,
            parentColumns = ["id"],
            childColumns = ["cropId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("cropId")]
)
data class PlantEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val type: String,
    val age: Int,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String,
    val cropId: String?,
    val speciesId: String?,
    val createdBy: String
)