package com.example.agroclima.data.location

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceSearchRepositoryTest {
    @Test
    fun fakeRepositoryMapsForwardSuggestions() = runBlocking {
        val repository = FakePlaceSearchRepository(
            suggestions = listOf(
                PlaceSuggestion(
                    name = "Cochabamba",
                    region = "Cochabamba",
                    country = "Bolivia",
                    latitude = -17.39,
                    longitude = -66.16
                )
            )
        )

        val results = repository.search("Cochabamba")

        assertEquals(1, results.size)
        assertEquals("Cochabamba, Bolivia", results.single().toString())
        assertEquals(-17.39, results.single().latitude, 0.0001)
        assertEquals(-66.16, results.single().longitude, 0.0001)
    }

    @Test
    fun unavailableRepositoryReturnsEmptyAndNull() = runBlocking {
        val repository = FakePlaceSearchRepository(isAvailable = false)

        assertTrue(repository.search("Cochabamba").isEmpty())
        assertNull(repository.reverse(-17.39, -66.16))
    }

    @Test
    fun reverseLookupMapsCityAndCountry() = runBlocking {
        val repository = FakePlaceSearchRepository(
            resolvedPlace = ResolvedPlace("Cochabamba", "Bolivia")
        )

        assertEquals(
            ResolvedPlace("Cochabamba", "Bolivia"),
            repository.reverse(-17.39, -66.16)
        )
    }

    private class FakePlaceSearchRepository(
        override val isAvailable: Boolean = true,
        private val suggestions: List<PlaceSuggestion> = emptyList(),
        private val resolvedPlace: ResolvedPlace? = null
    ) : PlaceSearchRepository {
        override suspend fun search(query: String): List<PlaceSuggestion> =
            if (isAvailable) suggestions else emptyList()

        override suspend fun reverse(
            latitude: Double,
            longitude: Double
        ): ResolvedPlace? =
            if (isAvailable) resolvedPlace else null
    }
}
