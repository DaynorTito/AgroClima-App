package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.PlantCareDao
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.SpeciesApi
import com.example.agroclima.data.remote.dto.PlantCareDto
import com.example.agroclima.domain.model.PlantCare
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class CareRepositoryImpl(
    private val speciesApi: SpeciesApi,
    private val plantCareDao: PlantCareDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : CareRepository {
    override fun observeCare(plantId: String): Flow<PlantCare?> =
        plantCareDao.observeCare(plantId).map { entity ->
            entity?.let {
                JsonProvider.json.decodeFromString<PlantCareDto>(it.json).toDomain()
            }
        }

    override suspend fun refreshCare(plantId: String): AppResult<Unit> =
        safeApiCall {
            val care = speciesApi.getPlantCare(plantId).care
            plantCareDao.upsert(
                PlantCareEntity(
                    plantId = plantId,
                    json = JsonProvider.json.encodeToString(care),
                    fetchedAt = currentTimeMillis()
                )
            )
        }

    override suspend fun clearCare(plantId: String) {
        plantCareDao.deleteByPlantId(plantId)
    }
}
