package com.example.agroclima.domain.model

data class SpeciesCatalogItem(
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

data class SpeciesPage(
    val items: List<SpeciesCatalogItem>,
    val total: Int
)
