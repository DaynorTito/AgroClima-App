package com.example.agroclima.domain.model

import java.time.Instant

data class ManagedPlantPhoto(
    val id: String,
    val url: String,
    val createdAt: Instant
)

data class ManagedPlantSummary(
    val id: String,
    val cropId: String?,
    val name: String,
    val description: String?,
    val type: String,
    val age: Int?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health,
    val speciesId: String?,
    val environmentRequirements: Map<String, Double>?,
    val createdAt: Instant,
    val lastUpdated: Instant
)

data class ManagedPlantDetail(
    val id: String,
    val cropId: String?,
    val name: String,
    val description: String?,
    val type: String,
    val age: Int?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health,
    val speciesId: String?,
    val environmentRequirements: Map<String, Double>?,
    val photos: List<ManagedPlantPhoto>,
    val createdAt: Instant,
    val lastUpdated: Instant
)
