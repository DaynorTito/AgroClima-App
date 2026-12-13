package com.example.agroclima.ui.location

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.data.location.DeviceLocationProvider
import com.example.agroclima.data.location.PlaceSearchRepository
import com.example.agroclima.data.location.PlaceSuggestion
import com.example.agroclima.data.location.ResolvedPlace
import com.example.agroclima.data.repository.ForecastRepository
import com.example.agroclima.domain.location.CameraDefaults
import com.example.agroclima.domain.location.LocationConfirmHandler
import com.example.agroclima.domain.location.LocationConfirmResult
import com.example.agroclima.domain.location.LocationPickerMode
import com.example.agroclima.domain.location.LocationValidator
import com.example.agroclima.domain.location.MapCameraTarget
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.ForecastScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class LocationPickerViewModel(
    private val savedStateHandle: SavedStateHandle,
    val mode: LocationPickerMode,
    private val placeSearchRepository: PlaceSearchRepository,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val confirmHandler: LocationConfirmHandler,
    initialLatitude: Double?,
    initialLongitude: Double?,
    private val forecastRepository: ForecastRepository? = null
) : ViewModel() {
    private val initialLocation = savedLocation()
        ?: if (initialLatitude != null && initialLongitude != null &&
            LocationValidator.isValid(initialLatitude, initialLongitude)
        ) {
            PickedLocation(initialLatitude, initialLongitude, null, null)
        } else {
            null
        }
    private val defaultCamera = CameraDefaults.forLocation(initialLocation)
    private val _state = MutableStateFlow(
        LocationPickerUiState(
            searchText = savedStateHandle[KEY_SEARCH_TEXT] ?: "",
            selectedLocation = initialLocation,
            camera = MapCameraTarget(
                savedStateHandle[KEY_CAMERA_LATITUDE] ?: defaultCamera.latitude,
                savedStateHandle[KEY_CAMERA_LONGITUDE] ?: defaultCamera.longitude,
                savedStateHandle[KEY_CAMERA_ZOOM] ?: defaultCamera.zoom
            ),
            searchAvailable = placeSearchRepository.isAvailable
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<LocationPickerEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var reverseGeocodeJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            _state
                .map { it.searchText.trim() }
                .distinctUntilChanged()
                .debounce(SEARCH_DEBOUNCE_MILLIS)
                .collectLatest { query ->
                    if (query.length >= MIN_QUERY_LENGTH) {
                        searchPlaces(query)
                    } else {
                        _state.update {
                            it.copy(
                                suggestions = emptyList(),
                                isSearching = false,
                                searchError = false
                            )
                        }
                    }
                }
        }
    }

    fun onSearchTextChanged(value: String) {
        savedStateHandle[KEY_SEARCH_TEXT] = value
        _state.update {
            it.copy(
                searchText = value,
                suggestions = emptyList(),
                isSearching = false,
                searchError = false
            )
        }
    }

    fun onSuggestionSelected(suggestion: PlaceSuggestion) {
        reverseGeocodeJob?.cancel()
        val location = PickedLocation(
            latitude = suggestion.latitude,
            longitude = suggestion.longitude,
            city = suggestion.name,
            country = suggestion.country
        )
        val camera = CameraDefaults.forLocation(location)
        updateSelection(location, camera)
        _state.update { it.copy(suggestions = emptyList(), searchText = "") }
        savedStateHandle[KEY_SEARCH_TEXT] = ""
        viewModelScope.launch {
            eventChannel.send(LocationPickerEvent.CameraMoved(camera))
        }
    }

    fun onMapTapped(latitude: Double, longitude: Double) {
        if (!LocationValidator.isValid(latitude, longitude)) {
            viewModelScope.launch { eventChannel.send(LocationPickerEvent.InvalidLocation) }
            return
        }
        val camera = MapCameraTarget(latitude, longitude, DEFAULT_LOCATION_ZOOM)
        updateSelection(PickedLocation(latitude, longitude, null, null), camera)
        _state.update {
            it.copy(searchText = "", suggestions = emptyList(), searchError = false)
        }
        savedStateHandle[KEY_SEARCH_TEXT] = ""
        reverseGeocodeJob?.cancel()
        reverseGeocodeJob = viewModelScope.launch {
            val place = try {
                placeSearchRepository.reverse(latitude, longitude)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }
            if (place != null) updateResolvedPlace(latitude, longitude, place)
        }
    }

    fun onCameraChanged(camera: MapCameraTarget) {
        savedStateHandle[KEY_CAMERA_LATITUDE] = camera.latitude
        savedStateHandle[KEY_CAMERA_LONGITUDE] = camera.longitude
        savedStateHandle[KEY_CAMERA_ZOOM] = camera.zoom
        _state.update { it.copy(camera = camera) }
    }

    fun onUseCurrentLocation(hasPermission: Boolean) {
        if (!hasPermission) {
            viewModelScope.launch { eventChannel.send(LocationPickerEvent.RequestLocationPermission) }
        } else {
            findCurrentLocation()
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        if (granted) {
            findCurrentLocation()
        } else {
            viewModelScope.launch {
                eventChannel.send(LocationPickerEvent.LocationUnavailable)
            }
        }
    }

    fun confirm() {
        val location = _state.value.selectedLocation
        if (location == null || !LocationValidator.isValid(location.latitude, location.longitude)) {
            viewModelScope.launch { eventChannel.send(LocationPickerEvent.InvalidLocation) }
            return
        }
        if (_state.value.isConfirming) return

        _state.update { it.copy(isConfirming = true) }
        viewModelScope.launch {
            val result = try {
                confirmHandler.confirm(location)
            } catch (exception: CancellationException) {
                _state.update { it.copy(isConfirming = false) }
                throw exception
            } catch (exception: Exception) {
                LocationConfirmResult.Failed(AppError.Unexpected(exception))
            }
            _state.update { it.copy(isConfirming = false) }
            when (result) {
                LocationConfirmResult.Done -> {
                    if (mode == LocationPickerMode.PROFILE_CHANGE) {
                        forecastRepository?.invalidate(ForecastScope.User)
                    }
                    eventChannel.send(LocationPickerEvent.Confirmed(location))
                }
                is LocationConfirmResult.Failed -> {
                    eventChannel.send(LocationPickerEvent.ConfirmationFailed(result.error))
                }
            }
        }
    }

    private suspend fun searchPlaces(query: String) {
        if (!placeSearchRepository.isAvailable) return
        _state.update { it.copy(isSearching = true, searchError = false) }
        try {
            val suggestions = placeSearchRepository.search(query)
            _state.update { current ->
                if (current.searchText.trim() == query) {
                    current.copy(suggestions = suggestions, isSearching = false)
                } else {
                    current
                }
            }
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: java.io.IOException) {
            _state.update { it.copy(isSearching = false, searchError = true) }
        } catch (_: IllegalArgumentException) {
            _state.update { it.copy(isSearching = false, searchError = true) }
        } catch (exception: Exception) {
            _state.update { it.copy(isSearching = false) }
            eventChannel.send(LocationPickerEvent.ShowGenericError)
        }
    }

    private fun findCurrentLocation() {
        if (_state.value.isFindingLocation) return
        _state.update { it.copy(isFindingLocation = true) }
        viewModelScope.launch {
            val location = try {
                deviceLocationProvider.currentLocation()
            } catch (exception: CancellationException) {
                _state.update { it.copy(isFindingLocation = false) }
                throw exception
            } catch (_: SecurityException) {
                null
            } catch (_: java.io.IOException) {
                null
            } catch (exception: Exception) {
                _state.update { it.copy(isFindingLocation = false) }
                eventChannel.send(LocationPickerEvent.ShowGenericError)
                return@launch
            }
            _state.update { it.copy(isFindingLocation = false) }
            if (location == null ||
                !LocationValidator.isValid(location.latitude, location.longitude)
            ) {
                eventChannel.send(LocationPickerEvent.LocationUnavailable)
            } else {
                onMapTapped(location.latitude, location.longitude)
                val camera = MapCameraTarget(location.latitude, location.longitude, CURRENT_LOCATION_ZOOM)
                onCameraChanged(camera)
                eventChannel.send(LocationPickerEvent.CameraMoved(camera))
            }
        }
    }

    private fun updateSelection(location: PickedLocation, camera: MapCameraTarget) {
        savedStateHandle[KEY_SELECTED_LOCATION] = location
        onCameraChanged(camera)
        _state.update {
            it.copy(
                selectedLocation = location,
                camera = camera
            )
        }
    }

    private fun updateResolvedPlace(
        latitude: Double,
        longitude: Double,
        place: ResolvedPlace
    ) {
        _state.update { current ->
            val currentLocation = current.selectedLocation
            if (
                currentLocation != null &&
                currentLocation.latitude == latitude &&
                currentLocation.longitude == longitude
            ) {
                val updated = currentLocation.copy(city = place.city, country = place.country)
                savedStateHandle[KEY_SELECTED_LOCATION] = updated
                current.copy(selectedLocation = updated)
            } else {
                current
            }
        }
    }

    private fun savedLocation(): PickedLocation? =
        savedStateHandle[KEY_SELECTED_LOCATION]

    companion object {
        private const val KEY_SELECTED_LOCATION = "selectedLocation"
        private const val KEY_SEARCH_TEXT = "searchText"
        private const val KEY_CAMERA_LATITUDE = "cameraLatitude"
        private const val KEY_CAMERA_LONGITUDE = "cameraLongitude"
        private const val KEY_CAMERA_ZOOM = "cameraZoom"
        private const val SEARCH_DEBOUNCE_MILLIS = 400L
        private const val MIN_QUERY_LENGTH = 2
        private const val CURRENT_LOCATION_ZOOM = 15.0
        private const val DEFAULT_LOCATION_ZOOM = 15.0
    }
}

data class LocationPickerUiState(
    val searchText: String = "",
    val selectedLocation: PickedLocation? = null,
    val camera: MapCameraTarget,
    val suggestions: List<PlaceSuggestion> = emptyList(),
    val searchAvailable: Boolean,
    val searchError: Boolean = false,
    val isSearching: Boolean = false,
    val isFindingLocation: Boolean = false,
    val isConfirming: Boolean = false
) {
    val canConfirm: Boolean
        get() = selectedLocation?.let {
            LocationValidator.isValid(it.latitude, it.longitude)
        } == true && !isConfirming
}

sealed interface LocationPickerEvent {
    data object RequestLocationPermission : LocationPickerEvent
    data object LocationUnavailable : LocationPickerEvent
    data object InvalidLocation : LocationPickerEvent
    data object ShowGenericError : LocationPickerEvent
    data class CameraMoved(val camera: MapCameraTarget) : LocationPickerEvent
    data class Confirmed(val location: PickedLocation) : LocationPickerEvent
    data class ConfirmationFailed(val error: AppError) : LocationPickerEvent
}
