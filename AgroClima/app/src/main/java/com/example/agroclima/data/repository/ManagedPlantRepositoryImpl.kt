package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.PlantCacheDao
import com.example.agroclima.data.mapper.toDetail
import com.example.agroclima.data.mapper.toEntity
import com.example.agroclima.data.mapper.toSummary
import com.example.agroclima.data.remote.api.PlantApi
import com.example.agroclima.data.remote.dto.CreatePlantItemDto
import com.example.agroclima.data.remote.dto.CreatePlantsRequestDto
import com.example.agroclima.domain.model.ManagedPlantDetail
import com.example.agroclima.domain.model.ManagedPlantSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject

class ManagedPlantRepositoryImpl(
    private val plantApi: PlantApi,
    private val plantCacheDao: PlantCacheDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : ManagedPlantRepository {
    override fun observePlants(cropId: String): Flow<List<ManagedPlantSummary>> =
        plantCacheDao.observeByCrop(cropId).map { plants ->
            plants.map { it.toSummary() }
        }

    override fun observePlant(plantId: String): Flow<ManagedPlantDetail?> =
        plantCacheDao.observeById(plantId).map { entity ->
            entity?.toDetail()
        }

    override suspend fun refreshPlants(cropId: String): AppResult<Unit> =
        safeApiCall {
            val response = plantApi.listPlants(cropId, 1, 20, null, null)
            val fetchedAt = currentTimeMillis()
            plantCacheDao.deleteByCrop(cropId)
            plantCacheDao.upsertAll(
                response.plants.map { it.toEntity(fetchedAt) }
            )
        }

    override suspend fun refreshPlant(plantId: String): AppResult<Unit> =
        safeApiCall {
            val response = plantApi.getPlant(plantId)
            plantCacheDao.upsert(response.plant.toEntity(currentTimeMillis()))
        }

    override suspend fun createPlants(
        cropId: String,
        plants: List<PlantCreateItem>
    ): AppResult<List<String>> =
        safeApiCall {
            val response = plantApi.createPlants(
                cropId,
                CreatePlantsRequestDto(
                    plants.map { item ->
                        CreatePlantItemDto(
                            name = item.name,
                            type = item.type,
                            description = item.description,
                            age = item.age,
                            speciesId = item.speciesId
                        )
                    }
                )
            )
            response.plants.map { it.id }
        }

    override suspend fun updatePlant(
        plantId: String,
        changes: JsonObject
    ): AppResult<ManagedPlantDetail> =
        safeApiCall {
            val response = plantApi.updatePlant(plantId, changes)
            val entity = response.plant.toEntity(currentTimeMillis())
            plantCacheDao.upsert(entity)
            entity.toDetail()
        }

    override suspend fun deletePlant(plantId: String): AppResult<Unit> =
        safeApiCall {
            plantApi.deletePlant(plantId)
            plantCacheDao.deleteById(plantId)
        }
}
