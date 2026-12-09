package com.example.agroclima.data.repository

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.db.dao.CropCacheDao
import com.example.agroclima.data.local.db.dao.CropDraftDao
import com.example.agroclima.data.local.db.entity.CropCacheEntity
import com.example.agroclima.data.local.db.entity.CropDraftEntity
import com.example.agroclima.data.local.PlantDao
import com.example.agroclima.data.local.PlantEntity
import com.example.agroclima.data.local.PlantWithCrop
import com.example.agroclima.data.remote.JsonProvider
import com.example.agroclima.data.remote.api.CropApi
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropSort
import com.example.agroclima.domain.model.CropUpdate
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.Health
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class CropRepositoryImplTest {
    @Test
    fun listRequestUsesActiveFilterSortAndStoresServerSummary() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(MockResponse().setBody(listBody(1, 20, 1, cropJson("crop-1"))))
            val cache = FakeCropCacheDao()
            val repository = repository(helper, cache)

            val result = repository.refreshCrops(
                CropFilter(" maize ", Health.Warning, CropSort.NEWEST),
                page = 2,
                limit = 20
            )

            val request = helper.server.takeRequest()
            assertTrue(result is AppResult.Success)
            assertEquals(2, request.requestUrl?.queryParameter("page")?.toInt())
            assertEquals("20", request.requestUrl?.queryParameter("limit"))
            assertEquals("Warning", request.requestUrl?.queryParameter("health"))
            assertEquals("maize", request.requestUrl?.queryParameter("q"))
            assertEquals("-createdAt", request.requestUrl?.queryParameter("sort"))
            assertEquals("crop-1", cache.rows.value.single().id)
            assertEquals("2026-01-02T00:00:00Z", cache.rows.value.single().createdAt)
        }
    }

    @Test
    fun createOmitsBlankDescriptionAndSendsPickedLocation() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(201)
                    .setBody("""{"message":"created","error":null,"crop":{"id":"crop-1","name":"Maize","health":"Healthy"}}""")
            )
            val repository = repository(helper)

            val result = repository.createCrop(
                name = " Maize ",
                description = " ",
                location = PickedLocation(-17.4, -66.1, null, null)
            )

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertEquals(AppResult.Success("crop-1"), result)
            assertEquals("Maize", body["name"]?.toString()?.trim('"'))
            assertEquals("-17.4", body["locationLatitude"]?.toString())
            assertEquals("-66.1", body["locationLongitude"]?.toString())
            assertFalse("description" in body)
        }
    }

    @Test
    fun updateCropSendsExplicitNullWhenDescriptionIsCleared() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(MockResponse().setBody(detailBody(description = "null")))
            val repository = repository(helper)

            val result = repository.updateCrop(
                "crop-1",
                CropUpdate(description = FieldUpdate.Clear)
            )

            val request = helper.server.takeRequest()
            val body = Json.parseToJsonElement(request.body.readUtf8()).jsonObject
            assertTrue(result is AppResult.Success)
            assertEquals("PATCH", request.method)
            assertEquals(JsonNull, body["description"])
        }
    }

    @Test
    fun defaultQueryPrunesOnlyAfterEveryPageHasLoaded() = runBlocking {
        MockWebServerHelper().use { helper ->
            val cache = FakeCropCacheDao().apply { upsert(cropEntity("stale")) }
            helper.server.enqueue(
                MockResponse().setBody(
                    listBody(1, 2, 3, cropJson("crop-1"), cropJson("crop-2"))
                )
            )
            helper.server.enqueue(
                MockResponse().setBody(listBody(2, 2, 3, cropJson("crop-3")))
            )
            val repository = repository(helper, cache)

            assertTrue(
                repository.refreshCrops(CropFilter(), 1, 2) is AppResult.Success
            )
            assertTrue("stale" in cache.rows.value.map { it.id })

            assertTrue(
                repository.refreshCrops(CropFilter(), 2, 2) is AppResult.Success
            )
            assertEquals(setOf("crop-1", "crop-2", "crop-3"), cache.rows.value.map { it.id }.toSet())
        }
    }

    @Test
    fun deleteUsesDeletePlantsAndRemovesOnlyTheDeletedCropFromCache() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(MockResponse().setResponseCode(204))
            val cache = FakeCropCacheDao().apply {
                upsert(cropEntity("crop-1"))
                upsert(cropEntity("crop-2"))
            }
            val plants = FakePlantDao().apply {
                rows += listOf(
                    plantEntity("plant-1", "crop-1"),
                    plantEntity("plant-2", "crop-2")
                )
            }
            val repository = repository(helper, cache, plants)

            val result = repository.deleteCrop("crop-1")

            val request = helper.server.takeRequest()
            assertEquals(AppResult.Success(Unit), result)
            assertEquals("DELETE", request.method)
            assertEquals("/crops/crop-1?deletePlants=true", request.path)
            assertEquals(listOf("crop-2"), cache.rows.value.map { it.id })
            assertEquals(listOf("plant-2"), plants.rows.map { it.id })
        }
    }

    @Test
    fun failedRefreshKeepsCachedCrops() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse()
                    .setResponseCode(503)
                    .setBody("""{"message":"unavailable","error":{"code":"SERVER_ERROR"}}""")
            )
            val cache = FakeCropCacheDao().apply { upsert(cropEntity("cached")) }
            val repository = repository(helper, cache)

            val result = repository.refreshCrops(CropFilter(), 1, 20)

            assertTrue(result is AppResult.Failure)
            assertEquals(listOf("cached"), cache.rows.value.map { it.id })
        }
    }

    private fun repository(
        helper: MockWebServerHelper,
        cache: FakeCropCacheDao = FakeCropCacheDao(),
        plants: FakePlantDao = FakePlantDao()
    ) = CropRepositoryImpl(
        cropApi(helper),
        cache,
        FakeCropDraftDao(),
        plants,
        currentTimeMillis = { 123L }
    )

    private fun cropApi(helper: MockWebServerHelper): CropApi =
        Retrofit.Builder()
            .baseUrl(helper.start())
            .client(OkHttpClient())
            .addConverterFactory(
                JsonProvider.json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(CropApi::class.java)

    private fun cropJson(id: String) =
        """{"id":"$id","name":"Crop $id","health":"Healthy","plantCount":2,"role":"owner","createdAt":"2026-01-02T00:00:00Z","lastUpdated":"2026-01-03T00:00:00Z","thumbnailUrl":null}"""

    private fun listBody(page: Int, limit: Int, total: Int, vararg crops: String) =
        """{"message":"ok","error":null,"crops":[${crops.joinToString(",")}],"pagination":{"page":$page,"limit":$limit,"total":$total}}"""

    private fun detailBody(description: String) =
        """{"message":"ok","error":null,"crop":{"id":"crop-1","name":"Crop crop-1","description":$description,"locationLatitude":-17.4,"locationLongitude":-66.1,"health":"Healthy","plants":[],"users":["user-1"],"activeAlerts":0,"createdAt":"2026-01-02T00:00:00Z","lastUpdated":"2026-01-03T00:00:00Z","role":"owner","photos":[]}}"""

    private fun cropEntity(id: String) = CropCacheEntity(
        id = id,
        name = "Crop $id",
        description = null,
        locationLatitude = null,
        locationLongitude = null,
        health = "Healthy",
        plantCount = 0,
        role = "owner",
        createdAt = "2026-01-01T00:00:00Z",
        lastUpdated = "2026-01-01T00:00:00Z",
        thumbnailUrl = null,
        activeAlerts = null,
        photosJson = null,
        fetchedAt = 1L
    )

    private fun plantEntity(id: String, cropId: String) = PlantEntity(
        id = id,
        name = "Plant $id",
        description = "",
        type = "OTHER",
        age = 0,
        locationLatitude = 0.0,
        locationLongitude = 0.0,
        health = "Healthy",
        cropId = cropId,
        speciesId = null,
        createdBy = "user-1"
    )

    private class FakeCropCacheDao : CropCacheDao {
        val rows = MutableStateFlow<List<CropCacheEntity>>(emptyList())

        override fun observeCrops(
            query: String?,
            health: String?,
            sort: String
        ): Flow<List<CropCacheEntity>> = rows.map { list ->
            list.filter {
                (query.isNullOrBlank() || it.name.contains(query, ignoreCase = true)) &&
                    (health == null || it.health == health)
            }
        }

        override fun observeById(id: String): Flow<CropCacheEntity?> =
            rows.map { list -> list.firstOrNull { it.id == id } }

        override fun observeDetailById(id: String): Flow<CropCacheEntity?> =
            observeById(id)

        override suspend fun getById(id: String): CropCacheEntity? =
            rows.value.firstOrNull { it.id == id }

        override fun observeRecent(limit: Int): Flow<List<CropCacheEntity>> =
            rows.map { it.sortedByDescending(CropCacheEntity::lastUpdated).take(limit) }

        override suspend fun count(): Int = rows.value.size

        override suspend fun getAllIds(): List<String> = rows.value.map { it.id }

        override suspend fun updateLocation(
            id: String,
            latitude: Double,
            longitude: Double,
            fetchedAt: Long
        ) {
            rows.value = rows.value.map {
                if (it.id == id) it.copy(
                    locationLatitude = latitude,
                    locationLongitude = longitude,
                    fetchedAt = fetchedAt
                ) else it
            }
        }

        override suspend fun upsert(crop: CropCacheEntity) {
            rows.value = rows.value.filterNot { it.id == crop.id } + crop
        }

        override suspend fun upsertAll(crops: List<CropCacheEntity>) {
            crops.forEach { upsert(it) }
        }

        override suspend fun deleteAll() {
            rows.value = emptyList()
        }

        override suspend fun deleteById(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }

        override suspend fun deleteExcept(ids: List<String>) {
            rows.value = rows.value.filter { it.id in ids }
        }
    }

    private class FakeCropDraftDao : CropDraftDao {
        private val rows = MutableStateFlow<List<CropDraftEntity>>(emptyList())

        override fun observeAll(): Flow<List<CropDraftEntity>> = rows

        override suspend fun upsert(draft: CropDraftEntity) {
            rows.value = rows.value.filterNot { it.id == draft.id } + draft
        }

        override suspend fun deleteById(id: String) {
            rows.value = rows.value.filterNot { it.id == id }
        }

        override suspend fun deleteAll() {
            rows.value = emptyList()
        }
    }

    private class FakePlantDao : PlantDao {
        val rows = mutableListOf<PlantEntity>()

        override fun observeAllWithCrop(): Flow<List<PlantWithCrop>> =
            throw UnsupportedOperationException()

        override fun observeById(plantId: String): Flow<PlantEntity?> =
            throw UnsupportedOperationException()

        override suspend fun count(): Int = rows.size

        override suspend fun upsert(plant: PlantEntity) {
            rows.removeAll { it.id == plant.id }
            rows.add(plant)
        }

        override suspend fun upsertAll(plants: List<PlantEntity>) {
            plants.forEach { upsert(it) }
        }

        override suspend fun deleteById(plantId: String) {
            rows.removeAll { it.id == plantId }
        }

        override suspend fun deleteByCropId(cropId: String) {
            rows.removeAll { it.cropId == cropId }
        }
    }
}
