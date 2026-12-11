package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.ManagedPlantDetail
import com.example.agroclima.domain.model.ManagedPlantSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.json.JsonObject

data class PlantCreateItem(
    val name: String,
    val type: String,
    val description: String? = null,
    val age: Int? = null,
    val speciesId: String? = null
)

interface ManagedPlantRepository {
    fun observePlants(cropId: String): Flow<List<ManagedPlantSummary>>
    fun observePlant(plantId: String): Flow<ManagedPlantDetail?>
    suspend fun refreshPlants(cropId: String): AppResult<Unit>
    suspend fun refreshPlant(plantId: String): AppResult<Unit>
    suspend fun createPlants(cropId: String, plants: List<PlantCreateItem>): AppResult<List<String>>
    suspend fun updatePlant(plantId: String, changes: JsonObject): AppResult<ManagedPlantDetail>
    suspend fun deletePlant(plantId: String): AppResult<Unit>
}
