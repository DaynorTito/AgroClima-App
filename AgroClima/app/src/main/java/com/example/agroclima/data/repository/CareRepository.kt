package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.model.PlantCare
import kotlinx.coroutines.flow.Flow

interface CareRepository {
    fun observeCare(plantId: String): Flow<PlantCare?>
    suspend fun refreshCare(plantId: String): AppResult<Unit>
    suspend fun clearCare(plantId: String)
}
