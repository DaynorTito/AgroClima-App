package com.example.agroclima.data.repository

import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.domain.model.Plant

class PlantRepository {
    fun getPlants(): List<Plant> = PlantMockData.allPlants

    fun getPlantById(plantId: String): Plant? =
        PlantMockData.allPlants.find { it.id == plantId }
}