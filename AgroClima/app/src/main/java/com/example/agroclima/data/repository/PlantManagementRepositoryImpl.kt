package com.example.agroclima.data.repository

import androidx.room.withTransaction
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.local.db.dao.PlantCacheDao
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.mapper.toEntity
import com.example.agroclima.data.remote.api.PlantApi
import com.example.agroclima.data.remote.dto.AddPlantDto
import com.example.agroclima.data.remote.dto.AddPlantsRequestDto
import com.example.agroclima.data.remote.patchBody
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.PlantCreateResult
import com.example.agroclima.domain.model.PlantPage
import com.example.agroclima.domain.model.PlantUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PlantManagementRepositoryImpl(
    private val api: PlantApi,
    private val plantCacheDao: PlantCacheDao,
    private val database: AgroClimaDatabase,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : PlantManagementRepository {
    override fun observeCropPlants(cropId: String): Flow<List<CropPlant>> =
        plantCacheDao.observeByCrop(cropId).map { plants -> plants.map { it.toDomain() } }

    override fun observePlant(plantId: String): Flow<CropPlant?> =
        plantCacheDao.observeById(plantId).map { it?.toDomain() }

    override suspend fun refreshCropPlants(
        cropId: String,
        page: Int,
        limit: Int
    ): AppResult<PlantPage> = safeApiCall {
        require(page > 0 && limit in 1..100) { "Invalid plant page request." }
        val response = api.getCropPlants(cropId, page, limit)
        plantCacheDao.upsertAll(response.plants.map { it.toEntity(currentTimeMillis()) })
        PlantPage(
            page = response.pagination.page,
            limit = response.pagination.limit,
            total = response.pagination.total
        )
    }

    override suspend fun refreshPlant(plantId: String): AppResult<CropPlant> = safeApiCall {
        val plant = api.getPlant(plantId).plant
        plantCacheDao.upsert(plant.toEntity(currentTimeMillis()))
        plant.toDomain()
    }

    override suspend fun addPlant(
        cropId: String,
        plant: CropPlantInput
    ): AppResult<PlantCreateResult> = safeApiCall {
        val response = api.addCropPlants(
            cropId,
            AddPlantsRequestDto(
                plants = listOf(
                    AddPlantDto(
                        name = plant.name.trim(),
                        type = plant.type.trim(),
                        description = plant.description?.trim()?.takeIf(String::isNotEmpty),
                        age = plant.age,
                        speciesId = plant.speciesId
                    )
                )
            )
        )
        PlantCreateResult(response.plants?.firstOrNull()?.id)
    }

    override suspend fun updatePlant(
        plantId: String,
        update: PlantUpdate
    ): AppResult<CropPlant> = safeApiCall {
        val changes = patchBody {
            update.name?.let { set("name", it) }
            update.type?.let { set("type", it) }
            apply(update.description, "description")
            update.age?.let { set("age", it) }
            apply(update.speciesId, "speciesId")
        }
        require(changes.isNotEmpty()) { "Plant updates must contain a changed field." }
        val plant = api.updatePlant(plantId, changes).plant
        plantCacheDao.upsert(plant.toEntity(currentTimeMillis()))
        plant.toDomain()
    }

    override suspend fun deletePlant(plantId: String): AppResult<Unit> = safeApiCall {
        api.deletePlant(plantId)
        database.withTransaction {
            plantCacheDao.deleteById(plantId)
        }
    }

    private fun com.example.agroclima.data.remote.PatchBodyBuilder.apply(
        update: FieldUpdate<String>,
        field: String
    ) {
        when (update) {
            FieldUpdate.Unchanged -> Unit
            FieldUpdate.Clear -> setNull(field)
            is FieldUpdate.Set -> set(field, update.value)
        }
    }
}
