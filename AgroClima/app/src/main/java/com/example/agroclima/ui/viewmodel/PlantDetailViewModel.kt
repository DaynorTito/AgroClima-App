package com.example.agroclima.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.repository.PlantRepository
import com.example.agroclima.domain.model.Plant
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface PlantDetailUiState {
    data object Loading : PlantDetailUiState
    data class Success(val plant: Plant) : PlantDetailUiState
    data class Error(val message: String) : PlantDetailUiState
}

class PlantDetailViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlantRepository(
        AgroClimaDatabase.getInstance(application),
        application
    )
    private val _uiState = MutableStateFlow<PlantDetailUiState>(PlantDetailUiState.Loading)
    val uiState: StateFlow<PlantDetailUiState> = _uiState.asStateFlow()

    private var loadedPlantId: String? = null
    private var observation: Job? = null

    fun loadPlant(plantId: String?) {
        if (loadedPlantId == plantId) return
        loadedPlantId = plantId
        observation?.cancel()
        _uiState.value = PlantDetailUiState.Loading
        if (plantId == null) {
            _uiState.value = PlantDetailUiState.Error("Plant identifier is missing")
            return
        }

        observation = viewModelScope.launch {
            repository.observePlantById(plantId)
                .catch { _uiState.value = PlantDetailUiState.Error("Unable to load plant") }
                .collect { plant ->
                    _uiState.value = plant?.let(PlantDetailUiState::Success)
                        ?: PlantDetailUiState.Error("Plant was not found")
                }
        }
    }
}