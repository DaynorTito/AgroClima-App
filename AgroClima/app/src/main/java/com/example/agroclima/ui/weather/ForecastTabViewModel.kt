package com.example.agroclima.ui.weather

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.ForecastRepository
import com.example.agroclima.domain.model.ForecastScope
import com.example.agroclima.domain.model.WeatherDisplayMode
import com.example.agroclima.domain.model.WeatherForecast
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ForecastTabViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: ForecastRepository
) : ViewModel() {
    private val cropId: String = requireNotNull(savedStateHandle[ARG_CROP_ID]) {
        "Forecast tab requires a crop id."
    }
    private val scope = ForecastScope.Crop(cropId)
    private val _state = MutableStateFlow(
        ForecastTabUiState(
            mode = savedStateHandle[MODE_KEY] ?: WeatherDisplayMode.Week
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<ForecastTabEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observeForecast(scope).collect { forecast ->
                _state.update {
                    it.copy(
                        forecast = forecast,
                        isLoading = if (forecast != null) false else it.isLoading
                    )
                }
            }
        }
        refresh()
    }

    fun selectMode(mode: WeatherDisplayMode) {
        savedStateHandle[MODE_KEY] = mode
        _state.update { it.copy(mode = mode) }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, error = false) }
        viewModelScope.launch {
            when (val result = repository.refresh(scope)) {
                is AppResult.Success ->
                    _state.update {
                        it.copy(
                            forecast = result.data,
                            isLoading = false,
                            isRefreshing = false,
                            error = false
                        )
                    }
                is AppResult.Failure -> {
                    val hasCache = _state.value.forecast != null
                    _state.update {
                        it.copy(isLoading = false, isRefreshing = false, error = !hasCache)
                    }
                    if (hasCache) eventChannel.send(ForecastTabEvent.RefreshFailed)
                    else emitFailure(result.error)
                }
            }
        }
    }

    private suspend fun emitFailure(error: AppError) {
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(ForecastTabEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(ForecastTabEvent.NotFound)
                else -> eventChannel.send(ForecastTabEvent.GenericFailure)
            }
            AppError.Network,
            is AppError.Unexpected -> eventChannel.send(ForecastTabEvent.GenericFailure)
        }
    }

    data class ForecastTabUiState(
        val forecast: WeatherForecast? = null,
        val mode: WeatherDisplayMode = WeatherDisplayMode.Week,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: Boolean = false
    )

    sealed interface ForecastTabEvent {
        data object RefreshFailed : ForecastTabEvent
        data object Forbidden : ForecastTabEvent
        data object NotFound : ForecastTabEvent
        data object GenericFailure : ForecastTabEvent
    }

    private companion object {
        const val ARG_CROP_ID = "cropId"
        const val MODE_KEY = "forecast_tab_mode"
    }
}
