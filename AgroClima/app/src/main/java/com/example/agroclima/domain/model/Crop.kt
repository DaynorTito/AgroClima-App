package com.example.agroclima.domain.model

/** An agricultural plot or field. Mirrors the Crop entity of the AgroClima data model. */
data class Crop(
    val id: String,
    val name: String,
    val description: String,
    val ownerId: String,
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health
)
