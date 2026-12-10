package com.example.agroclima.data.mapper

import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.remote.dto.PlantCareDto
import com.example.agroclima.data.remote.dto.SpeciesDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpeciesMapperTest {
    @Test
    fun speciesMappingPreservesNullableCategoryAndCatalogIdentity() {
        val species = SpeciesDto(
            id = "solanum-tuberosum",
            commonName = "Potato",
            scientificName = "Solanum tuberosum"
        ).toDomain()

        assertEquals("solanum-tuberosum", species.id)
        assertEquals("Potato", species.commonName)
        assertEquals("Solanum tuberosum", species.scientificName)
        assertNull(species.category)
    }

    @Test
    fun careWithOnlyRequiredSourceKeepsAllUnverifiedValuesNullInCache() {
        val care = PlantCareDto(source = "FAO ECOCROP").toDomain()
        val cached = PlantCareEntity(
            plantId = "plant-1",
            json = care.toCacheJson(),
            fetchedAt = 123L
        ).toDomain()
        assertEquals("FAO ECOCROP", cached.care.source)
        assertNull(cached.care.temperatureMinC)
        assertNull(cached.care.temperatureMaxC)
        assertNull(cached.care.humidityMinPercent)
        assertNull(cached.care.humidityMaxPercent)
        assertNull(cached.care.wateringIntervalDays)
        assertNull(cached.care.sunlight)
        assertNull(cached.care.notes)
    }
}
