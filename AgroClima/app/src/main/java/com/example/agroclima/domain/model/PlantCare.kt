package com.example.agroclima.domain.model

data class PlantCare(
    val temperatureMinC: Double?,
    val temperatureMaxC: Double?,
    val humidityMinPercent: Int?,
    val humidityMaxPercent: Int?,
    val wateringIntervalDays: Int?,
    val sunlight: String?,
    val notes: String?,
    val source: String,
    val sourceRef: String?
)
