package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crop_drafts")
data class CropDraftEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    val latitude: Double?,
    val longitude: Double?,
    val updatedAt: Long
)
