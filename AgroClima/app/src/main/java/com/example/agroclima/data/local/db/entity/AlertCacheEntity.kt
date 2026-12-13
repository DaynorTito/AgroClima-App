package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "alert_cache",
    indices = [Index("cropId"), Index("date")]
)
data class AlertCacheEntity(
    @PrimaryKey val id: String,
    val cropId: String,
    val cropName: String,
    val plantId: String,
    val plantName: String,
    val date: String,
    val metric: String,
    val condition: String,
    val observed: Double,
    val limitValue: Double,
    val unit: String,
    val severity: String,
    val message: String,
    val generatedAt: String,
    val fetchedAt: Long
)
