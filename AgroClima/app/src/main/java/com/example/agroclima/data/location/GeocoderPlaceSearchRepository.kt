package com.example.agroclima.data.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

class GeocoderPlaceSearchRepository(
    context: Context,
    private val geocoder: Geocoder = Geocoder(context.applicationContext, Locale.getDefault())
) : PlaceSearchRepository {
    override val isAvailable: Boolean = Geocoder.isPresent()

    @Suppress("DEPRECATION")
    override suspend fun search(query: String): List<PlaceSuggestion> =
        withContext(Dispatchers.IO) {
            if (!isAvailable) return@withContext emptyList()
            try {
                geocoder.getFromLocationName(query, MAX_RESULTS)
                    .orEmpty()
                    .mapNotNull { address -> address.toSuggestion() }
            } catch (_: Exception) {
                emptyList()
            }
        }

    @Suppress("DEPRECATION")
    override suspend fun reverse(latitude: Double, longitude: Double): ResolvedPlace? =
        withContext(Dispatchers.IO) {
            if (!isAvailable) return@withContext null
            try {
                geocoder.getFromLocation(latitude, longitude, 1)
                    ?.firstOrNull()
                    ?.let { address ->
                        ResolvedPlace(
                            city = address.locality ?: address.subAdminArea,
                            country = address.countryName
                        )
                    }
            } catch (_: Exception) {
                null
            }
        }

    private fun Address.toSuggestion(): PlaceSuggestion? {
        val placeName = locality ?: subAdminArea ?: featureName ?: return null
        return PlaceSuggestion(
            name = placeName,
            region = adminArea,
            country = countryName,
            latitude = latitude,
            longitude = longitude
        )
    }

    private companion object {
        const val MAX_RESULTS = 5
    }
}
