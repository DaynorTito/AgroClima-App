package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "forecast_cache")
data class ForecastCacheEntity(
    @PrimaryKey val scopeKey: String,
    val range: String,
    val json: String,
    val fetchedAt: Long
)
