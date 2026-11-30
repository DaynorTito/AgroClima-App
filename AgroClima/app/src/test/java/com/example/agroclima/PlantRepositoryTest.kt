package com.example.agroclima

import com.example.agroclima.data.local.toDomain
import com.example.agroclima.data.local.toEntity
import com.example.agroclima.data.mock.CropMockData
import com.example.agroclima.data.mock.PlantMockData
import org.junit.Assert.assertEquals
import org.junit.Test

class PlantRepositoryTest {
    @Test
    fun plantEntityMappingPreservesAllFieldsAndNullableCrop() {
        PlantMockData.allPlants.forEach { plant ->
            assertEquals(plant, plant.toEntity().toDomain())
        }
    }

    @Test
    fun cropEntityMappingPreservesAllFields() {
        CropMockData.allCrops.forEach { crop ->
            assertEquals(crop, crop.toEntity().toDomain())
        }
    }
}