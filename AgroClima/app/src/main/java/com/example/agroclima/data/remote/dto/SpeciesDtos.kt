package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SpeciesSearchEnvelopeDto(
    val species: List<SpeciesSummaryDto>,
    val pagination: PaginationDto
)

@Serializable
data class SpeciesSummaryDto(
    val id: String,
    val commonName: String,
    val scientificName: String,
    val category: String? = null
)

@Serializable
data class PaginationDto(
    val page: Int,
    val limit: Int,
    val total: Int
)

@Serializable
data class PlantCareEnvelopeDto(
    val care: PlantCareDto
)

@Serializable
data class PlantCareDto(
    val temperatureMinC: Double? = null,
    val temperatureMaxC: Double? = null,
    val humidityMinPercent: Int? = null,
    val humidityMaxPercent: Int? = null,
    val wateringIntervalDays: Int? = null,
    val sunlight: String? = null,
    val notes: String? = null,
    val source: String,
    val sourceRef: String? = null
)
