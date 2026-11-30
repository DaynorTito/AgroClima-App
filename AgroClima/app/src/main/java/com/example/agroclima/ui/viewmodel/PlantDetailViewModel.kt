package com.example.agroclima.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.data.repository.PlantRepository
import com.example.agroclima.domain.model.Plant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PlantDetailUiState {
    data object Loading : PlantDetailUiState
    data class Success(val plant: Plant) : PlantDetailUiState
    data class Error(val message: String) : PlantDetailUiState
}

class PlantDetailViewModel(
    private val repository: PlantRepository = PlantRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow<PlantDetailUiState>(PlantDetailUiState.Loading)
    val uiState: StateFlow<PlantDetailUiState> = _uiState.asStateFlow()

    private var loadedPlantId: String? = null

    fun loadPlant(plantId: String?) {
        if (loadedPlantId == plantId && _uiState.value !is PlantDetailUiState.Loading) return
        loadedPlantId = plantId
        _uiState.value = PlantDetailUiState.Loading
        viewModelScope.launch {
            _uiState.value = if (plantId == null) {
                PlantDetailUiState.Error("Plant identifier is missing")
            } else {
                runCatching { repository.getPlantById(plantId) }.fold(
                    onSuccess = { plant ->
                        plant?.let(PlantDetailUiState::Success)
                            ?: PlantDetailUiState.Error("Plant was not found")
                    },
                    onFailure = { PlantDetailUiState.Error("Unable to load plant") }
                )
            }
        }
    }
}