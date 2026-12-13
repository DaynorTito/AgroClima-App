package com.example.agroclima.data.repository

import com.example.agroclima.core.result.AppResult
import com.example.agroclima.core.result.safeApiCall
import com.example.agroclima.data.local.db.dao.CropCacheDao
import com.example.agroclima.data.local.db.dao.CropDraftDao
import com.example.agroclima.data.local.db.dao.PlantCacheDao
import com.example.agroclima.data.local.PlantDao
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.mapper.toDomain
import com.example.agroclima.data.mapper.toDetailOrNull
import com.example.agroclima.data.mapper.toEntity
import com.example.agroclima.data.mapper.toSummary
import com.example.agroclima.data.remote.PatchBodyBuilder
import com.example.agroclima.data.remote.api.CropApi
import com.example.agroclima.data.remote.dto.CreateCropRequestDto
import com.example.agroclima.data.remote.dto.UpdateCropLocationRequestDto
import com.example.agroclima.data.remote.patchBody
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropPage
import com.example.agroclima.domain.model.CropSort
import com.example.agroclima.domain.model.CropSummary
import com.example.agroclima.domain.model.CropUpdate
import com.example.agroclima.domain.model.FieldUpdate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class CropRepositoryImpl(
    private val api: CropApi,
    private val cropCacheDao: CropCacheDao,
    private val cropDraftDao: CropDraftDao,
    private val plantDao: PlantDao,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
    private val plantCacheDao: PlantCacheDao? = null
) : CropRepository {
    private val pageLock = Mutex()
    private val loadedPages = mutableMapOf<String, MutableMap<Int, List<String>>>()

    override fun observeCrops(filter: CropFilter): Flow<List<CropSummary>> =
        cropCacheDao
            .observeCrops(filter.query, filter.health?.name, filter.sort.apiValue)
            .map { rows -> rows.map { it.toSummary() } }

    override fun observeRecentCrops(limit: Int): Flow<List<CropSummary>> {
        require(limit > 0) { "Recent crop limit must be positive." }
        return cropCacheDao.observeRecent(limit).map { rows ->
            rows.map { it.toSummary() }
        }
    }

    override fun observeCrop(id: String): Flow<CropSummary?> =
        cropCacheDao.observeById(id).map { it?.toSummary() }

    override fun observeCropDetail(id: String): Flow<CropDetail?> =
        cropCacheDao.observeDetailById(id).map { it?.toDetailOrNull() }

    override fun observeDrafts(): Flow<List<CropDraft>> =
        cropDraftDao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun refreshCrops(
        filter: CropFilter,
        page: Int,
        limit: Int
    ): AppResult<CropPage> = safeApiCall {
        require(page > 0 && limit in 1..100) { "Invalid crop page request." }
        val response = api.getCrops(
            page = page,
            limit = limit,
            health = filter.health?.name,
            query = filter.query?.trim()?.takeIf(String::isNotEmpty),
            sort = filter.sort.apiValue
        )
        val now = currentTimeMillis()
        val pageIds = response.crops.map { it.id }
        cropCacheDao.upsertAll(response.crops.map { it.toEntity(now) })

        if (isDefaultQuery(filter)) {
            pageLock.withLock {
                val queryKey = "$limit:${filter.sort.apiValue}"
                val pages = if (page == 1) {
                    mutableMapOf<Int, List<String>>().also { loadedPages[queryKey] = it }
                } else {
                    loadedPages.getOrPut(queryKey) { mutableMapOf() }
                }
                pages[page] = pageIds
                val lastPage = (response.pagination.total + limit - 1) / limit
                if ((1..lastPage).all(pages::containsKey)) {
                    val loadedIds = pages.values.flatten().distinct()
                    if (loadedIds.isEmpty()) cropCacheDao.deleteAll()
                    else cropCacheDao.deleteExcept(loadedIds)
                    loadedPages.remove(queryKey)
                }
            }
        }
        CropPage(
            page = response.pagination.page,
            limit = response.pagination.limit,
            total = response.pagination.total
        )
    }

    override suspend fun refreshCrop(id: String): AppResult<CropDetail> = safeApiCall {
        val detail = api.getCrop(id).crop
        cropCacheDao.upsert(detail.toEntity(currentTimeMillis()))
        detail.toDomain()
    }

    override suspend fun createCrop(
        name: String,
        description: String?,
        location: PickedLocation
    ): AppResult<String> = safeApiCall {
        api.createCrop(
            CreateCropRequestDto(
                name = name.trim(),
                locationLatitude = location.latitude,
                locationLongitude = location.longitude,
                description = description?.trim()?.takeIf(String::isNotEmpty)
            )
        ).crop.id
    }

    override suspend fun updateCrop(id: String, update: CropUpdate): AppResult<CropDetail> =
        safeApiCall {
            val changes = patchBody {
                update.name?.let { set("name", it) }
                apply(update.description, "description")
            }
            require(changes.isNotEmpty()) { "Crop updates must contain a changed field." }
            val detail = api.updateCrop(id, changes).crop
            cropCacheDao.upsert(detail.toEntity(currentTimeMillis()))
            detail.toDomain()
        }

    override suspend fun updateCropLocation(
        id: String,
        location: PickedLocation
    ): AppResult<Unit> = safeApiCall {
        val updated = api.updateCropLocation(
            id,
            UpdateCropLocationRequestDto(location.latitude, location.longitude)
        ).crop
        cropCacheDao.updateLocation(
            id = updated.id,
            latitude = updated.locationLatitude,
            longitude = updated.locationLongitude,
            fetchedAt = currentTimeMillis()
        )
    }

    override suspend fun deleteCrop(id: String): AppResult<Unit> = safeApiCall {
        api.deleteCrop(id, deletePlants = true)
        cropCacheDao.deleteById(id)
        plantDao.deleteByCropId(id)
        plantCacheDao?.deleteByCropId(id)
    }

    override suspend fun saveDraft(draft: CropDraft): AppResult<Unit> = safeApiCall {
        cropDraftDao.upsert(
            CropDraftEntity(
                id = draft.id,
                name = draft.name,
                description = draft.description,
                latitude = draft.latitude,
                longitude = draft.longitude,
                updatedAt = currentTimeMillis()
            )
        )
    }

    override suspend fun deleteDraft(id: String): AppResult<Unit> = safeApiCall {
        cropDraftDao.deleteById(id)
    }

    private fun isDefaultQuery(filter: CropFilter): Boolean =
        filter.query.isNullOrBlank() &&
            filter.health == null &&
            filter.sort == CropSort.LAST_UPDATED

    private fun PatchBodyBuilder.apply(update: FieldUpdate<String>, field: String) {
        when (update) {
            FieldUpdate.Unchanged -> Unit
            FieldUpdate.Clear -> setNull(field)
            is FieldUpdate.Set -> set(field, update.value)
        }
    }
}
