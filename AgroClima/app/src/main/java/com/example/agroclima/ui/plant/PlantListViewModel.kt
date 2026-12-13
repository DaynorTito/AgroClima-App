package com.example.agroclima.ui.plant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.PlantManagementRepository
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.CropRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlantListViewModel(
    savedStateHandle: SavedStateHandle,
    private val plantRepository: PlantManagementRepository,
    cropRepository: CropRepository
) : ViewModel() {
    val cropId: String = requireNotNull(savedStateHandle[ARG_CROP_ID]) {
        "Plant list requires a crop id."
    }

    private val _state = MutableStateFlow(PlantListUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<PlantListEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var loadedPages = 0
    private var loadMoreJob: Job? = null
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            plantRepository.observeCropPlants(cropId).collect { plants ->
                _state.update { it.copy(plants = plants) }
            }
        }
        viewModelScope.launch {
            cropRepository.observeCropDetail(cropId).collect { crop ->
                if (crop != null) _state.update { it.copy(role = crop.role) }
            }
        }
        refresh()
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        loadedPages = 0
        refreshJob = viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, isLoadingMore = false, error = false) }
            when (val result = plantRepository.refreshCropPlants(cropId, page = 1, limit = PAGE_SIZE)) {
                is AppResult.Success -> {
                    loadedPages = 1
                    _state.update {
                        it.copy(total = result.data.total, isRefreshing = false, error = false)
                    }
                }
                is AppResult.Failure -> {
                    val hasContent = _state.value.plants.isNotEmpty()
                    _state.update { it.copy(isRefreshing = false, error = !hasContent) }
                    if (hasContent) eventChannel.send(PlantListEvent.RefreshFailed)
                    else emitFailure(result.error)
                }
            }
        }
    }

    fun loadMore(lastVisiblePosition: Int) {
        val current = _state.value
        if (current.isRefreshing || current.isLoadingMore ||
            current.plants.lastIndex - lastVisiblePosition > PREFETCH_DISTANCE ||
            current.plants.size >= current.total
        ) return
        _state.update { it.copy(isLoadingMore = true) }
        val page = loadedPages + 1
        loadMoreJob = viewModelScope.launch {
            when (val result = plantRepository.refreshCropPlants(cropId, page, PAGE_SIZE)) {
                is AppResult.Success -> {
                    loadedPages = page
                    _state.update {
                        it.copy(total = result.data.total, isLoadingMore = false)
                    }
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoadingMore = false) }
                    emitFailure(result.error)
                }
            }
        }
    }

    private suspend fun emitFailure(error: AppError) {
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(PlantListEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(PlantListEvent.NotFound)
                else -> eventChannel.send(PlantListEvent.GenericFailure)
            }
            AppError.Network,
            is AppError.Unexpected -> eventChannel.send(PlantListEvent.GenericFailure)
        }
    }

    data class PlantListUiState(
        val plants: List<CropPlant> = emptyList(),
        val role: CropRole = CropRole.MEMBER,
        val total: Int = 0,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val error: Boolean = false
    ) {
        val isOwner: Boolean get() = role == CropRole.OWNER
        val isEmpty: Boolean get() = !isRefreshing && !error && plants.isEmpty()
    }

    sealed interface PlantListEvent {
        data object RefreshFailed : PlantListEvent
        data object Forbidden : PlantListEvent
        data object NotFound : PlantListEvent
        data object GenericFailure : PlantListEvent
    }

    private companion object {
        const val ARG_CROP_ID = "cropId"
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
    }
}
