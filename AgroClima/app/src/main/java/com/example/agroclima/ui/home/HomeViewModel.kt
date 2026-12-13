package com.example.agroclima.ui.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.AlertRepository
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.ForecastRepository
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.domain.model.ClimateAlert
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropSort
import com.example.agroclima.domain.model.CropSummary
import com.example.agroclima.domain.model.ForecastScope
import com.example.agroclima.domain.model.UserProfile
import com.example.agroclima.domain.model.WeatherDisplayMode
import com.example.agroclima.domain.model.WeatherForecast
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

class HomeViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val userRepository: UserRepository,
    private val forecastRepository: ForecastRepository,
    private val alertRepository: AlertRepository,
    private val cropRepository: CropRepository,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis
) : ViewModel() {
    private val _state = MutableStateFlow(
        HomeUiState(mode = savedStateHandle[MODE_KEY] ?: WeatherDisplayMode.Week)
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<HomeEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var lastRefreshAt = 0L

    init {
        viewModelScope.launch {
            userRepository.observeProfile().collect { profile ->
                _state.update { it.copy(profile = profile) }
            }
        }
        viewModelScope.launch {
            forecastRepository.observeForecast(ForecastScope.User).collect { forecast ->
                _state.update { it.copy(forecast = forecast) }
            }
        }
        viewModelScope.launch {
            alertRepository.observeAlerts().collect { alerts ->
                _state.update {
                    it.copy(
                        alertsCachePresent = alerts.isNotEmpty(),
                        alerts = alerts.filterNot(ClimateAlert::seen).take(MAX_ITEMS),
                        alertsUpdatedAtMillis = alerts.maxOfOrNull(ClimateAlert::fetchedAtMillis)
                    )
                }
            }
        }
        viewModelScope.launch {
            cropRepository.observeRecentCrops(MAX_ITEMS).collect { crops ->
                _state.update { it.copy(crops = crops) }
            }
        }
        refresh()
    }

    fun selectWeatherMode(mode: WeatherDisplayMode) {
        _state.update { it.copy(mode = mode) }
        _state.value.let { current ->
            savedStateHandle[MODE_KEY] = current.mode
        }
    }

    fun refreshIfStale() {
        if (currentTimeMillis() - lastRefreshAt >= REFRESH_INTERVAL_MILLIS) refresh()
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update {
            it.copy(
                isRefreshing = true,
                profileError = false,
                forecastError = false,
                alertsError = false,
                cropsError = false,
                profileLoading = true,
                forecastLoading = true,
                alertsLoading = true,
                cropsLoading = true
            )
        }
        viewModelScope.launch {
            val outcomes = supervisorScope {
                listOf(
                    async { refreshProfile() },
                    async { refreshForecast() },
                    async { refreshAlerts() },
                    async { refreshCrops() }
                ).map { it.await() }
            }
            _state.update { it.copy(isRefreshing = false) }
            lastRefreshAt = currentTimeMillis()
            if (outcomes.any { it.failed && it.hasCachedData }) {
                eventChannel.send(HomeEvent.RefreshFailedWithCache)
            }
        }
    }

    fun openAlert(alert: ClimateAlert) {
        viewModelScope.launch {
            alertRepository.markSeen(alert.id)
            eventChannel.send(HomeEvent.OpenAlert(alert.id))
        }
    }

    private suspend fun refreshProfile(): RefreshOutcome =
        when (userRepository.refreshProfile()) {
            is AppResult.Success -> {
                _state.update { it.copy(profileLoading = false, profileError = false) }
                RefreshOutcome(false, false)
            }
            is AppResult.Failure -> {
                val cached = _state.value.profile != null
                _state.update {
                    it.copy(profileLoading = false, profileError = !cached)
                }
                RefreshOutcome(true, cached)
            }
        }

    private suspend fun refreshForecast(): RefreshOutcome =
        when (val result = forecastRepository.refresh(ForecastScope.User)) {
            is AppResult.Success -> {
                _state.update {
                    it.copy(
                        forecast = result.data,
                        forecastLoading = false,
                        forecastError = false
                    )
                }
                RefreshOutcome(false, false)
            }
            is AppResult.Failure -> {
                val cached = _state.value.forecast != null
                _state.update {
                    it.copy(forecastLoading = false, forecastError = !cached)
                }
                RefreshOutcome(true, cached)
            }
        }

    private suspend fun refreshAlerts(): RefreshOutcome =
        when (val result = alertRepository.refresh()) {
            is AppResult.Success -> {
                _state.update { it.copy(alertsLoading = false, alertsError = false) }
                RefreshOutcome(false, false)
            }
            is AppResult.Failure -> {
                val cached = _state.value.alertsCachePresent
                _state.update {
                    it.copy(alertsLoading = false, alertsError = !cached)
                }
                RefreshOutcome(true, cached)
            }
        }

    private suspend fun refreshCrops(): RefreshOutcome =
        when (
            val result = cropRepository.refreshCrops(
                CropFilter(sort = CropSort.LAST_UPDATED),
                page = 1,
                limit = MAX_ITEMS
            )
        ) {
            is AppResult.Success -> {
                _state.update { it.copy(cropsLoading = false, cropsError = false) }
                RefreshOutcome(false, false)
            }
            is AppResult.Failure -> {
                val cached = _state.value.crops.isNotEmpty()
                _state.update {
                    it.copy(cropsLoading = false, cropsError = !cached)
                }
                RefreshOutcome(true, cached)
            }
        }

    private data class RefreshOutcome(
        val failed: Boolean,
        val hasCachedData: Boolean
    )

    data class HomeUiState(
        val profile: UserProfile? = null,
        val forecast: WeatherForecast? = null,
        val alerts: List<ClimateAlert> = emptyList(),
        val alertsCachePresent: Boolean = false,
        val alertsUpdatedAtMillis: Long? = null,
        val crops: List<CropSummary> = emptyList(),
        val mode: WeatherDisplayMode = WeatherDisplayMode.Week,
        val isRefreshing: Boolean = false,
        val profileLoading: Boolean = true,
        val forecastLoading: Boolean = true,
        val alertsLoading: Boolean = true,
        val cropsLoading: Boolean = true,
        val profileError: Boolean = false,
        val forecastError: Boolean = false,
        val alertsError: Boolean = false,
        val cropsError: Boolean = false
    )

    sealed interface HomeEvent {
        data object RefreshFailedWithCache : HomeEvent
        data class OpenAlert(val alertId: String) : HomeEvent
    }

    private companion object {
        const val MODE_KEY = "home_weather_mode"
        const val MAX_ITEMS = 3
        const val REFRESH_INTERVAL_MILLIS = 5L * 60L * 1000L
    }
}
