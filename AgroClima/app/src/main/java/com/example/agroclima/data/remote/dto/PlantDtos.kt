package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PlantListResponseDto(
    val plants: List<PlantDto> = emptyList(),
    val pagination: PaginationDto
)

@Serializable
data class PlantEnvelopeDto(
    val plant: PlantDto
)

@Serializable
data class PlantDto(
    val id: String,
    val cropId: String,
    val name: String,
    val description: String? = null,
    val type: String,
    val age: Int? = null,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String,
    val speciesId: String? = null,
    val species: PlantSpeciesDto? = null,
    val environmentRequirements: EnvironmentRequirementsDto? = null,
    val thumbnailUrl: String? = null,
    val photos: List<PlantPhotoDto> = emptyList(),
    val createdAt: String,
    val lastUpdated: String
)

@Serializable
data class EnvironmentRequirementsDto(
    val temperatureMinC: Double? = null,
    val temperatureMaxC: Double? = null,
    val humidityMinPercent: Double? = null,
    val humidityMaxPercent: Double? = null,
    val precipitationMinMm: Double? = null,
    val precipitationMaxMm: Double? = null
)

@Serializable
data class PlantSpeciesDto(
    val id: String? = null,
    val commonName: String,
    val scientificName: String
)

@Serializable
data class PlantPhotoDto(
    val id: String,
    val url: String,
    val createdAt: String? = null,
    val uploadedAt: String? = null
) {
    fun timestamp(): String = createdAt ?: uploadedAt
    ?: error("Plant photo response is missing its timestamp.")
}

@Serializable
data class AddPlantsRequestDto(
    val plants: List<AddPlantDto>
)

@Serializable
data class AddPlantDto(
    val name: String,
    val type: String,
    val description: String? = null,
    val age: Int? = null,
    val speciesId: String? = null
)

@Serializable
data class AddPlantsResponseDto(
    val plants: List<CreatedPlantDto>? = null
)

@Serializable
data class CreatedPlantDto(
    val id: String,
    val name: String,
    val type: String,
    val health: String,
    val cropId: String
)
