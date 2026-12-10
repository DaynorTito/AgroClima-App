package com.example.agroclima.ui.location

import androidx.lifecycle.SavedStateHandle
import com.example.agroclima.MainDispatcherRule
import com.example.agroclima.core.result.AppError
import com.example.agroclima.data.location.DeviceLocationProvider
import com.example.agroclima.data.location.PlaceSearchRepository
import com.example.agroclima.data.location.PlaceSuggestion
import com.example.agroclima.data.location.ResolvedPlace
import com.example.agroclima.domain.location.LocationConfirmHandler
import com.example.agroclima.domain.location.LocationConfirmResult
import com.example.agroclima.domain.location.LocationPickerMode
import com.example.agroclima.domain.location.PickedLocation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationPickerViewModelTest {
    @get:Rule
    val dispatcherRule = MainDispatcherRule()

    @Test
    fun mapTapSelectsLocationAndInvalidCoordinatesStayRejected() = runTest {
        val viewModel = newViewModel()

        viewModel.onMapTapped(-17.39, -66.16)
        advanceUntilIdle()

        assertEquals(-17.39, viewModel.state.value.selectedLocation?.latitude ?: 0.0, 0.0001)
        assertEquals(-66.16, viewModel.state.value.selectedLocation?.longitude ?: 0.0, 0.0001)
        assertTrue(viewModel.state.value.canConfirm)

        viewModel.onMapTapped(91.0, 0.0)
        advanceUntilIdle()

        assertEquals(LocationPickerEvent.InvalidLocation, viewModel.events.first())
        assertTrue(viewModel.state.value.canConfirm)
    }

    @Test
    fun searchDebouncesAtFourHundredMillisecondsAndIgnoresShortText() = runTest {
        val repository = FakePlaceSearchRepository(
            suggestions = listOf(
                PlaceSuggestion("Cochabamba", "Cochabamba", "Bolivia", -17.39, -66.16)
            )
        )
        val viewModel = newViewModel(placeSearchRepository = repository)

        viewModel.onSearchTextChanged("C")
        advanceTimeBy(500)
        assertEquals(0, repository.searchCalls)

        viewModel.onSearchTextChanged("Co")
        advanceTimeBy(399)
        assertEquals(0, repository.searchCalls)
        advanceTimeBy(1)
        advanceUntilIdle()

        assertEquals(1, repository.searchCalls)
        assertEquals("Cochabamba", viewModel.state.value.suggestions.single().name)
    }

    @Test
    fun unavailableGeocoderDisablesSearch() = runTest {
        val viewModel = newViewModel(
            placeSearchRepository = FakePlaceSearchRepository(isAvailable = false)
        )

        assertFalse(viewModel.state.value.searchAvailable)
        viewModel.onSearchTextChanged("Cochabamba")
        advanceUntilIdle()
        assertFalse(viewModel.state.value.isSearching)
        assertTrue(viewModel.state.value.suggestions.isEmpty())
    }

    @Test
    fun deniedPermissionOrMissingFixEmitsUnavailableEvent() = runTest {
        val viewModel = newViewModel(
            deviceLocationProvider = FakeDeviceLocationProvider(null)
        )

        viewModel.onLocationPermissionResult(false)
        advanceUntilIdle()
        assertEquals(LocationPickerEvent.LocationUnavailable, viewModel.events.first())

        viewModel.onLocationPermissionResult(true)
        advanceUntilIdle()
        assertEquals(LocationPickerEvent.LocationUnavailable, viewModel.events.first())
    }

    @Test
    fun failedConfirmationKeepsSelectionAndEmitsFailure() = runTest {
        val failure = AppError.Unexpected(IllegalStateException("failure"))
        val viewModel = newViewModel(
            confirmHandler = LocationConfirmHandler {
                LocationConfirmResult.Failed(failure)
            }
        )
        viewModel.onMapTapped(-17.39, -66.16)
        advanceUntilIdle()

        viewModel.confirm()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.canConfirm)
        assertEquals(
            LocationPickerEvent.ConfirmationFailed(failure),
            viewModel.events.first()
        )
    }

    private fun newViewModel(
        placeSearchRepository: PlaceSearchRepository = FakePlaceSearchRepository(),
        deviceLocationProvider: DeviceLocationProvider = FakeDeviceLocationProvider(
            PickedLocation(-17.39, -66.16, null, null)
        ),
        confirmHandler: LocationConfirmHandler = LocationConfirmHandler {
            LocationConfirmResult.Done
        }
    ): LocationPickerViewModel =
        LocationPickerViewModel(
            SavedStateHandle(),
            LocationPickerMode.REGISTER,
            placeSearchRepository,
            deviceLocationProvider,
            confirmHandler,
            null,
            null
        )

    private class FakePlaceSearchRepository(
        override val isAvailable: Boolean = true,
        private val suggestions: List<PlaceSuggestion> = emptyList()
    ) : PlaceSearchRepository {
        var searchCalls = 0

        override suspend fun search(query: String): List<PlaceSuggestion> {
            searchCalls++
            return suggestions
        }

        override suspend fun reverse(
            latitude: Double,
            longitude: Double
        ): ResolvedPlace? =
            ResolvedPlace("Cochabamba", "Bolivia")
    }

    private class FakeDeviceLocationProvider(
        private val location: PickedLocation?
    ) : DeviceLocationProvider {
        override suspend fun currentLocation(): PickedLocation? = location
    }
}
