package com.example.agroclima.data.repository

import com.example.agroclima.MockWebServerHelper
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.local.db.dao.PlantCareDao
import com.example.agroclima.data.local.db.entity.PlantCareEntity
import com.example.agroclima.data.remote.JsonProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class SpeciesRepositoryImplTest {
    @Test
    fun searchSendsQueryAndPagingAndMapsSpecies() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse().setBody(
                    """{"message":"ok","error":null,"species":[{"id":"solanum-tuberosum","commonName":"Potato","scientificName":"Solanum tuberosum","category":null}],"pagination":{"page":2,"limit":20,"total":21}}"""
                )
            )
            val repository = repository(helper)

            val result = repository.searchSpecies("papa", page = 2, limit = 20)
            val request = helper.server.takeRequest()

            assertEquals("papa", request.requestUrl?.queryParameter("q"))
            assertEquals("2", request.requestUrl?.queryParameter("page"))
            assertEquals("20", request.requestUrl?.queryParameter("limit"))
            assertEquals(
                AppResult.Success(
                    com.example.agroclima.domain.model.SpeciesPage(
                        listOf(
                            com.example.agroclima.domain.model.SpeciesCatalogItem(
                                "solanum-tuberosum",
                                "Potato",
                                "Solanum tuberosum",
                                null
                            )
                        ),
                        total = 21
                    )
                ),
                result
            )
        }
    }

    @Test
    fun careRefreshStoresTheResponseAndClearRemovesOnlyThatPlantsCache() = runBlocking {
        MockWebServerHelper().use { helper ->
            helper.server.enqueue(
                MockResponse().setBody(
                    """{"message":"ok","error":null,"care":{"temperatureMinC":null,"temperatureMaxC":null,"humidityMinPercent":null,"humidityMaxPercent":null,"wateringIntervalDays":null,"sunlight":null,"notes":null,"source":"FAO ECOCROP","sourceRef":null}}"""
                )
            )
            val cache = FakePlantCareDao()
            val repository = repository(helper, cache, currentTimeMillis = { 456L })

            assertEquals(AppResult.Success(Unit), repository.refreshCare("plant-1"))
            val stored = cache.observeCare("plant-1").first()
            assertEquals(456L, stored?.fetchedAt)
            assertTrue(stored?.json?.contains("FAO ECOCROP") == true)

            repository.clearCare("plant-1")

            assertEquals(null, cache.observeCare("plant-1").first())
            assertEquals("/plants/plant-1/care", helper.server.takeRequest().path)
        }
    }

    private fun repository(
        helper: MockWebServerHelper,
        cache: FakePlantCareDao = FakePlantCareDao(),
        currentTimeMillis: () -> Long = { 123L }
    ) = SpeciesRepositoryImpl(
        Retrofit.Builder()
            .baseUrl(helper.start())
            .client(OkHttpClient())
            .addConverterFactory(
                JsonProvider.json.asConverterFactory("application/json".toMediaType())
            )
            .build()
            .create(com.example.agroclima.data.remote.api.SpeciesApi::class.java),
        cache,
        currentTimeMillis
    )

    private class FakePlantCareDao : PlantCareDao {
        private val records = mutableMapOf<String, MutableStateFlow<PlantCareEntity?>>()

        override fun observeCare(plantId: String): Flow<PlantCareEntity?> =
            records.getOrPut(plantId) { MutableStateFlow(null) }

        override suspend fun upsert(care: PlantCareEntity) {
            records.getOrPut(care.plantId) { MutableStateFlow(null) }.value = care
        }

        override suspend fun deleteByPlantId(plantId: String) {
            records[plantId]?.value = null
        }
    }
}
