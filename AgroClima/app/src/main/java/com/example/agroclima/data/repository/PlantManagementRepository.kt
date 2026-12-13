package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.PlantCreateResult
import com.example.agroclima.domain.model.PlantPage
import com.example.agroclima.domain.model.PlantUpdate
import kotlinx.coroutines.flow.Flow

interface PlantManagementRepository {
    fun observeCropPlants(cropId: String): Flow<List<CropPlant>>
    fun observePlant(plantId: String): Flow<CropPlant?>
    suspend fun refreshCropPlants(cropId: String, page: Int, limit: Int): AppResult<PlantPage>
    suspend fun refreshPlant(plantId: String): AppResult<CropPlant>
    suspend fun addPlant(cropId: String, plant: CropPlantInput): AppResult<PlantCreateResult>
    suspend fun updatePlant(plantId: String, update: PlantUpdate): AppResult<CropPlant>
    suspend fun deletePlant(plantId: String): AppResult<Unit>
}

data class CropPlantInput(
    val name: String,
    val type: String,
    val description: String?,
    val age: Int?,
    val speciesId: String?
)
