package com.example.agroclima.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "seen_alerts")
data class SeenAlertEntity(
    @PrimaryKey val alertId: String,
    val seenAt: Long
)
