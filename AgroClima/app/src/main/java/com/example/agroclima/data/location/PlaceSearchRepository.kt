package com.example.agroclima.data.location

data class PlaceSuggestion(
    val name: String,
    val region: String?,
    val country: String?,
    val latitude: Double,
    val longitude: Double
) {
    override fun toString(): String =
        listOfNotNull(name, region, country).distinct().joinToString(", ")
}

data class ResolvedPlace(
    val city: String?,
    val country: String?
)

interface PlaceSearchRepository {
    val isAvailable: Boolean
    suspend fun search(query: String): List<PlaceSuggestion>
    suspend fun reverse(latitude: Double, longitude: Double): ResolvedPlace?
}
