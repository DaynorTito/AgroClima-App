package com.example.agroclima.domain.model

import java.time.Instant

data class CropDetail(
    val id: String,
    val name: String,
    val description: String?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health,
    val plantIds: List<String>,
    val userIds: List<String>,
    val activeAlerts: Int,
    val createdAt: Instant,
    val lastUpdated: Instant,
    val role: CropRole,
    val photos: List<CropPhoto> = emptyList(),
    val plantCount: Int = plantIds.size
)

data class CropPhoto(
    val id: String,
    val url: String,
    val createdAt: Instant
)

data class CropUpdate(
    val name: String? = null,
    val description: FieldUpdate<String> = FieldUpdate.Unchanged
)
