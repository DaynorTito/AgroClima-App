package com.example.agroclima.ui.species

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.domain.model.CachedPlantCare
import com.example.agroclima.domain.model.PlantCare
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class PlantCareViewModel(
    savedStateHandle: SavedStateHandle,
    private val repository: SpeciesRepository
) : ViewModel() {
    private val plantId: String = checkNotNull(savedStateHandle[PLANT_ID_KEY])
    private val _state = MutableStateFlow<PlantCareUiState>(PlantCareUiState.Loading)
    val state = _state.asStateFlow()
    private var cachedCare: CachedPlantCare? = null
    private var refreshFinished = false
    private var refreshSucceeded = false
    private var forcedState: PlantCareUiState? = null
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeCare(plantId).collect { cached ->
                cachedCare = cached
                publishCacheOrLoading()
            }
        }
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        forcedState = null
        refreshFinished = false
        refreshSucceeded = false
        publishCacheOrLoading()
        refreshJob = viewModelScope.launch {
            when (val result = repository.refreshCare(plantId)) {
                is AppResult.Success -> {
                    refreshFinished = true
                    refreshSucceeded = true
                    forcedState = null
                    publishCacheOrLoading()
                }
                is AppResult.Failure -> {
                    refreshFinished = true
                    refreshSucceeded = false
                    forcedState = result.error.toCareErrorState()
                    publishCacheOrLoading()
                }
            }
        }
    }

    private fun publishCacheOrLoading() {
        val terminalState = forcedState
        if (terminalState != null && terminalState !is PlantCareUiState.Error) {
            _state.value = terminalState
            return
        }
        val cached = cachedCare
        if (cached == null) {
            _state.value = if (
                terminalState is PlantCareUiState.Error ||
                refreshFinished && !refreshSucceeded
            ) {
                PlantCareUiState.Error
            } else {
                PlantCareUiState.Loading
            }
            return
        }
        _state.value =
            if (cached.care.hasCareInformation()) {
                PlantCareUiState.Content(
                    cached,
                    showUpdatedAt = refreshFinished
                )
            } else {
                PlantCareUiState.NoCareData
            }
    }

    private fun AppError.toCareErrorState(): PlantCareUiState =
        when (this) {
            is AppError.Api -> when {
                status == 422 && code == SPECIES_NOT_LINKED_CODE ->
                    PlantCareUiState.NoSpecies
                status == 404 && code == CARE_NOT_FOUND_CODE ->
                    PlantCareUiState.NoCareData
                else -> if (cachedCare != null) {
                    cachedCare?.takeIf { it.care.hasCareInformation() }?.let {
                        PlantCareUiState.Content(it, showUpdatedAt = true)
                    } ?: PlantCareUiState.NoCareData
                } else {
                    PlantCareUiState.Error
                }
            }
            AppError.Network, is AppError.Unexpected ->
                if (cachedCare != null) {
                    cachedCare?.takeIf { it.care.hasCareInformation() }?.let {
                        PlantCareUiState.Content(it, showUpdatedAt = true)
                    } ?: PlantCareUiState.NoCareData
                } else {
                    PlantCareUiState.Error
                }
        }

    sealed interface PlantCareUiState {
        data object Loading : PlantCareUiState
        data object NoSpecies : PlantCareUiState
        data object NoCareData : PlantCareUiState
        data object Error : PlantCareUiState
        data class Content(
            val cachedCare: CachedPlantCare,
            val showUpdatedAt: Boolean
        ) : PlantCareUiState
    }

    private companion object {
        const val PLANT_ID_KEY = "plantId"
        const val SPECIES_NOT_LINKED_CODE = "SPECIES_NOT_LINKED"
        const val CARE_NOT_FOUND_CODE = "PLANT_CARE_NOT_FOUND"
    }
}

private fun PlantCare.hasCareInformation(): Boolean =
    temperatureMinC != null ||
        temperatureMaxC != null ||
        humidityMinPercent != null ||
        humidityMaxPercent != null ||
        wateringIntervalDays != null ||
        sunlight != null ||
        notes != null
