package com.example.agroclima.domain.model

/** Local catalog entry for a plant species. Mirrors the Species entity of the AgroClima data model. */
data class Species(
    val id: String,
    val commonName: String,
    val scientificName: String,
    val tempMinC: Double,
    val tempMaxC: Double,
    val humidityMin: Int,
    val humidityMax: Int,
    val wateringIntervalDays: Int,
    val sunlight: String,
    val dataSource: String
)
