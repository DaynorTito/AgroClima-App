package com.example.agroclima.ui.species

import androidx.lifecycle.SavedStateHandle
import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.domain.model.CachedPlantCare
import com.example.agroclima.domain.model.PlantCare
import com.example.agroclima.domain.model.SpeciesCatalogItem
import com.example.agroclima.domain.model.SpeciesPage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SpeciesSearchViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun shortQueriesDoNotRequestAndValidQueriesWaitForDebounce() = runTest {
        val repository = FakeSpeciesRepository()
        val viewModel = SpeciesSearchViewModel(SavedStateHandle(), repository)

        viewModel.onQueryChanged("p")
        advanceTimeBy(500)
        assertTrue(repository.searchRequests.isEmpty())
        assertTrue(viewModel.state.value.showMinimumLengthHint)

        viewModel.onQueryChanged("pa")
        advanceTimeBy(399)
        assertTrue(repository.searchRequests.isEmpty())
        advanceTimeBy(1)
        advanceUntilIdle()

        assertEquals(listOf(SearchRequest("pa", 1, 20)), repository.searchRequests)
    }

    @Test
    fun reachesTheNextPageWhenTheListApproachesItsEnd() = runTest {
        val repository = FakeSpeciesRepository()
        val viewModel = SpeciesSearchViewModel(SavedStateHandle(), repository)
        viewModel.onQueryChanged("ma")
        advanceTimeBy(400)
        advanceUntilIdle()

        viewModel.loadMore(lastVisiblePosition = 14)
        advanceUntilIdle()

        assertEquals(listOf(1, 2), repository.searchRequests.map(SearchRequest::page))
        assertEquals(25, viewModel.state.value.species.size)
        assertFalse(viewModel.state.value.isLoadingMore)
    }

    @Test
    fun cachedCareRemainsAvailableAfterNetworkFailure() = runTest {
        val cached = CachedPlantCare(
            PlantCare(
                temperatureMinC = 4.0,
                source = "FAO ECOCROP",
                sourceRef = "https://example.invalid"
            ),
            fetchedAtMillis = 123L
        )
        val repository = FakeSpeciesRepository(cachedCare = cached).apply {
            careRefreshResult = AppResult.Failure(com.example.agroclima.core.result.AppError.Network)
        }
        val viewModel = PlantCareViewModel(
            SavedStateHandle(mapOf("plantId" to "plant-1")),
            repository
        )
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state is PlantCareViewModel.PlantCareUiState.Content)
        assertTrue((state as PlantCareViewModel.PlantCareUiState.Content).showUpdatedAt)
        assertEquals(cached, state.cachedCare)
    }

    @Test
    fun noSpeciesErrorUsesItsContractCode() = runTest {
        val repository = FakeSpeciesRepository().apply {
            careRefreshResult = AppResult.Failure(
                com.example.agroclima.core.result.AppError.Api(
                    kind = com.example.agroclima.core.result.ApiErrorKind.BUSINESS_RULE,
                    status = 422,
                    code = "SPECIES_NOT_LINKED",
                    message = "ignored",
                    details = emptyList()
                )
            )
        }
        val viewModel = PlantCareViewModel(
            SavedStateHandle(mapOf("plantId" to "plant-1")),
            repository
        )
        advanceUntilIdle()

        assertEquals(PlantCareViewModel.PlantCareUiState.NoSpecies, viewModel.state.value)
    }

    @Test
    fun sourceOnlyCachedCareShowsTheNoDataState() = runTest {
        val repository = FakeSpeciesRepository(
            cachedCare = CachedPlantCare(
                PlantCare(source = "FAO ECOCROP"),
                fetchedAtMillis = 123L
            )
        ).apply {
            careRefreshResult = AppResult.Failure(
                com.example.agroclima.core.result.AppError.Network
            )
        }
        val viewModel = PlantCareViewModel(
            SavedStateHandle(mapOf("plantId" to "plant-1")),
            repository
        )
        advanceUntilIdle()

        assertEquals(PlantCareViewModel.PlantCareUiState.NoCareData, viewModel.state.value)
    }

    private data class SearchRequest(
        val query: String,
        val page: Int,
        val limit: Int
    )

    private class FakeSpeciesRepository(
        cachedCare: CachedPlantCare? = null
    ) : SpeciesRepository {
        val searchRequests = mutableListOf<SearchRequest>()
        private val cachedCareFlow = MutableStateFlow(cachedCare)
        var careRefreshResult: AppResult<Unit> = AppResult.Success(Unit)

        override suspend fun searchSpecies(
            query: String,
            page: Int,
            limit: Int
        ): AppResult<SpeciesPage> {
            searchRequests += SearchRequest(query, page, limit)
            val pageItems = when (page) {
                1 -> (1..20).map { species(it) }
                else -> (21..25).map { species(it) }
            }
            return AppResult.Success(SpeciesPage(pageItems, total = 25))
        }

        override fun observeCare(plantId: String): Flow<CachedPlantCare?> = cachedCareFlow

        override suspend fun refreshCare(plantId: String): AppResult<Unit> =
            careRefreshResult

        override suspend fun clearCare(plantId: String) {
            cachedCareFlow.value = null
        }

        private fun species(index: Int) = SpeciesCatalogItem(
            id = "species-$index",
            commonName = "Species $index",
            scientificName = "Speciesium $index",
            category = null
        )
    }
}
