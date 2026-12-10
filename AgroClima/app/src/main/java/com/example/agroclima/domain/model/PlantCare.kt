package com.example.agroclima.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class PlantCare(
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

data class CachedPlantCare(
    val care: PlantCare,
    val fetchedAtMillis: Long
)
