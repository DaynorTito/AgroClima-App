package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class PlantPhotoDto(
    val id: String,
    val url: String,
    val createdAt: String
)

@Serializable
data class CropPlantDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val type: String,
    val age: Int? = null,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: String,
    val cropId: String? = null,
    val speciesId: String? = null,
    val environmentRequirements: Map<String, Double>? = null,
    val createdAt: String,
    val lastUpdated: String
)

@Serializable
data class PlantListEnvelopeDto(
    val plants: List<CropPlantDto>,
    val pagination: PaginationDto
)

@Serializable
data class PlantDetailDto(
    val id: String,
    val name: String,
    val description: String? = null,
    val type: String,
    val age: Int? = null,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val photos: List<PlantPhotoDto> = emptyList(),
    val health: String,
    val cropId: String? = null,
    val speciesId: String? = null,
    val environmentRequirements: Map<String, Double>? = null,
    val createdAt: String,
    val lastUpdated: String
)

@Serializable
data class PlantDetailEnvelopeDto(
    val plant: PlantDetailDto
)

@Serializable
data class CreatePlantItemDto(
    val name: String,
    val type: String,
    val description: String? = null,
    val age: Int? = null,
    val speciesId: String? = null
)

@Serializable
data class CreatePlantsRequestDto(
    val plants: List<CreatePlantItemDto>
)

@Serializable
data class CreatedPlantDto(
    val id: String,
    val name: String,
    val type: String,
    val health: String,
    val cropId: String
)

@Serializable
data class CreatePlantsEnvelopeDto(
    val plants: List<CreatedPlantDto>
)
