package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropPage
import com.example.agroclima.domain.model.CropSummary
import com.example.agroclima.domain.model.CropUpdate
import kotlinx.coroutines.flow.Flow

interface CropRepository {
    fun observeCrops(filter: CropFilter): Flow<List<CropSummary>>
    fun observeRecentCrops(limit: Int): Flow<List<CropSummary>>
    fun observeCrop(id: String): Flow<CropSummary?>
    fun observeCropDetail(id: String): Flow<CropDetail?>
    fun observeDrafts(): Flow<List<CropDraft>>
    suspend fun refreshCrops(filter: CropFilter, page: Int, limit: Int): AppResult<CropPage>
    suspend fun refreshCrop(id: String): AppResult<CropDetail>
    suspend fun createCrop(
        name: String,
        description: String?,
        location: PickedLocation
    ): AppResult<String>
    suspend fun updateCrop(id: String, update: CropUpdate): AppResult<CropDetail>
    suspend fun updateCropLocation(id: String, location: PickedLocation): AppResult<Unit>
    suspend fun deleteCrop(id: String): AppResult<Unit>
    suspend fun saveDraft(draft: CropDraft): AppResult<Unit>
    suspend fun deleteDraft(id: String): AppResult<Unit>
}
