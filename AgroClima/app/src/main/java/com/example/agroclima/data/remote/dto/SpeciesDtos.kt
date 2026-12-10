package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SpeciesSearchResponseDto(
    val species: List<SpeciesDto>,
    val pagination: PaginationDto
)

@Serializable
data class SpeciesDto(
    val id: String,
    val commonName: String,
    val scientificName: String,
    val category: String? = null
)

@Serializable
data class PlantCareEnvelopeDto(
    val care: PlantCareDto
)

@Serializable
data class PlantCareDto(
    val temperatureMinC: Double? = null,
    val temperatureMaxC: Double? = null,
    val humidityMinPercent: Double? = null,
    val humidityMaxPercent: Double? = null,
    val wateringIntervalDays: Int? = null,
    val sunlight: String? = null,
    val notes: String? = null,
    val source: String,
    val sourceRef: String? = null
)
