package com.example.agroclima.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.data.local.AgroClimaDatabase
import com.example.agroclima.data.mock.CropMockData
import com.example.agroclima.data.mock.PlantMockData
import com.example.agroclima.data.repository.PlantRepository
import com.example.agroclima.domain.model.Crop
import com.example.agroclima.domain.model.Plant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

sealed interface PlantListUiState {
    data object Loading : PlantListUiState
    data class Success(val plants: List<Plant>) : PlantListUiState
    data class Error(val message: String) : PlantListUiState
}

class PlantListViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = PlantRepository(
        AgroClimaDatabase.getInstance(application),
        application
    )
    private val _uiState = MutableStateFlow<PlantListUiState>(PlantListUiState.Loading)
    val uiState: StateFlow<PlantListUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.seedDemoDataIfNeeded(CropMockData.allCrops, PlantMockData.allPlants)
                repository.observePlants()
                    .catch { _uiState.value = PlantListUiState.Error("Unable to load plants") }
                    .collect { plants -> _uiState.value = PlantListUiState.Success(plants) }
            } catch (error: Exception) {
                _uiState.value = PlantListUiState.Error("Unable to load plants")
            }
        }
    }

    fun savePlant(plant: Plant) {
        viewModelScope.launch {
            runCatching { repository.savePlant(plant) }
                .onFailure { _uiState.value = PlantListUiState.Error("Unable to save plant") }
        }
    }

    fun deletePlant(plantId: String) {
        viewModelScope.launch {
            runCatching { repository.deletePlant(plantId) }
                .onFailure { _uiState.value = PlantListUiState.Error("Unable to delete plant") }
        }
    }

    fun saveCrop(crop: Crop) {
        viewModelScope.launch { repository.saveCrop(crop) }
    }

    fun deleteCrop(cropId: String) {
        viewModelScope.launch { repository.deleteCrop(cropId) }
    }
}