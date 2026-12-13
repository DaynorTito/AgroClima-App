package com.example.agroclima.domain.model

import java.time.Instant

data class CropPlant(
    val id: String,
    val cropId: String,
    val name: String,
    val description: String?,
    val type: String,
    val age: Int?,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health,
    val speciesId: String?,
    val speciesCommonName: String?,
    val speciesScientificName: String?,
    val environmentRequirements: EnvironmentRequirements?,
    val photos: List<Photo>,
    val createdAt: Instant,
    val lastUpdated: Instant,
    val thumbnailUrl: String? = null
)

data class EnvironmentRequirements(
    val temperatureMinC: Double?,
    val temperatureMaxC: Double?,
    val humidityMinPercent: Double?,
    val humidityMaxPercent: Double?,
    val precipitationMinMm: Double?,
    val precipitationMaxMm: Double?
)

data class PlantPage(
    val page: Int,
    val limit: Int,
    val total: Int
)

data class PlantUpdate(
    val name: String? = null,
    val type: String? = null,
    val description: FieldUpdate<String> = FieldUpdate.Unchanged,
    val age: Int? = null,
    val speciesId: FieldUpdate<String> = FieldUpdate.Unchanged
)

data class PlantCreateResult(
    val createdPlantId: String?
)
