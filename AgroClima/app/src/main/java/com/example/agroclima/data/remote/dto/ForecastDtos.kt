package com.example.agroclima.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ForecastEnvelopeDto(
    val forecast: ForecastDto
)

@Serializable
data class ForecastDto(
    val location: ForecastLocationDto,
    val source: String,
    val fetchedAt: String,
    val days: Int,
    val daily: List<ForecastDayDto>
)

@Serializable
data class ForecastLocationDto(
    val latitude: Double,
    val longitude: Double
)

@Serializable
data class ForecastDayDto(
    val date: String,
    val tempMin: Double? = null,
    val tempMax: Double? = null,
    val precipitationMm: Double? = null,
    val precipitationProbability: Double? = null,
    val humidity: Double? = null,
    val weatherCode: Int? = null
)
