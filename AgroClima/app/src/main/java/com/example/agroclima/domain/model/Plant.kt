package com.example.agroclima.domain.model

/** An individual plant tracked inside a [Crop]. Mirrors the Plant entity of the AgroClima data model. */
data class Plant(
    val id: String,
    val name: String,
    val description: String,
    val type: String,
    val age: Int,               // age in months
    val locationLatitude: Double,
    val locationLongitude: Double,
    val health: Health,
    val cropId: String?,        // null when the plant has no crop
    val speciesId: String?,     // null when no species is linked
    val createdBy: String
)
