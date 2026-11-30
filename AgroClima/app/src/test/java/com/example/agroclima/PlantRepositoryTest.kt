package com.example.agroclima

import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.data.repository.PlantRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlantRepositoryTest {
    private val repository = PlantRepository()

    @Test
    fun getPlantByIdReturnsMatchingPlant() {
        assertEquals(PlantMockData.quinoaRowA, repository.getPlantById("plant-0001"))
    }

    @Test
    fun getPlantByIdReturnsNullWhenIdIsUnknown() {
        assertNull(repository.getPlantById("plant-9999"))
    }
}