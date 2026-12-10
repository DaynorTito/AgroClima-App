package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.PlantCareDao
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.mapper.toCacheJson
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.remote.api.SpeciesApi
import com.example.agroclima.domain.model.CachedPlantCare
import com.example.agroclima.domain.model.SpeciesPage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SpeciesRepositoryImpl(
    private val speciesApi: SpeciesApi,
    private val plantCareDao: PlantCareDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : SpeciesRepository {
    override suspend fun searchSpecies(
        query: String,
        page: Int,
        limit: Int
    ): AppResult<SpeciesPage> = safeApiCall {
        val response = speciesApi.searchSpecies(query, page, limit)
        SpeciesPage(
            items = response.species.map { it.toDomain() },
            total = response.pagination.total
        )
    }

    override fun observeCare(plantId: String): Flow<CachedPlantCare?> =
        plantCareDao.observeCare(plantId).map { entity -> entity?.toDomain() }

    override suspend fun refreshCare(plantId: String): AppResult<Unit> = safeApiCall {
        val care = speciesApi.getPlantCare(plantId).care.toDomain()
        plantCareDao.upsert(
            PlantCareEntity(
                plantId = plantId,
                json = care.toCacheJson(),
                fetchedAt = currentTimeMillis()
            )
        )
    }

    override suspend fun clearCare(plantId: String) {
        plantCareDao.deleteByPlantId(plantId)
    }
}
