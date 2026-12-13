package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class CropClimateAlertsDto(
    val generatedAt: String,
    val alerts: List<ClimateAlertDto> = emptyList()
)

@Serializable
data class ClimateAlertDto(
    val id: String,
    val plantId: String,
    val plantName: String,
    val date: String,
    val metric: String,
    val condition: String,
    val observed: Double,
    val limit: Double,
    val unit: String,
    val severity: String,
    val message: String? = null
)
