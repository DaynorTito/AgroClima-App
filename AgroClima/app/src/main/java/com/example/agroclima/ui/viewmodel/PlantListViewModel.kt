package com.example.agroclima.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.data.repository.PlantRepository
import com.example.agroclima.domain.model.Plant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PlantListUiState {
    data object Loading : PlantListUiState
    data class Success(val plants: List<Plant>) : PlantListUiState
    data class Error(val message: String) : PlantListUiState
}

class PlantListViewModel(
    private val repository: PlantRepository = PlantRepository()
) : ViewModel() {
    private val _uiState = MutableStateFlow<PlantListUiState>(PlantListUiState.Loading)
    val uiState: StateFlow<PlantListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            _uiState.value = runCatching { repository.getPlants() }
                .fold(
                    onSuccess = { PlantListUiState.Success(it) },
                    onFailure = { PlantListUiState.Error("Unable to load plants") }
                )
        }
    }
}