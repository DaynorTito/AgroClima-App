package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.CachedPlantCare
import com.example.agroclima.domain.model.SpeciesPage
import kotlinx.coroutines.flow.Flow

interface SpeciesRepository {
    suspend fun searchSpecies(query: String, page: Int, limit: Int): AppResult<SpeciesPage>

    fun observeCare(plantId: String): Flow<CachedPlantCare?>

    suspend fun refreshCare(plantId: String): AppResult<Unit>

    suspend fun clearCare(plantId: String)
}
