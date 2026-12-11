package com.example.agroclima.domain.model

data class SpeciesSummary(
    val id: String,
    val commonName: String,
    val scientificName: String,
    val category: String?
)

data class PickedSpecies(
    val speciesId: String,
    val commonName: String,
    val scientificName: String
) : java.io.Serializable
