package com.example.agroclima.domain.model

import java.time.Instant
import java.time.LocalDate

data class ClimateAlert(
    val id: String,
    val cropId: String,
    val cropName: String,
    val plantId: String,
    val plantName: String,
    val date: LocalDate,
    val metric: String,
    val condition: String,
    val observed: Double,
    val limit: Double,
    val unit: String,
    val severity: AlertSeverity,
    val message: String,
    val seen: Boolean,
    val generatedAt: Instant,
    val fetchedAtMillis: Long
)
