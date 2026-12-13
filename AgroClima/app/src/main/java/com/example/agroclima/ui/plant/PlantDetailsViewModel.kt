package com.example.agroclima.ui.plant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.PlantManagementRepository
import com.example.agroclima.data.repository.PhotoRepository
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PhotoOwnerType
import java.io.File
import java.io.IOException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PlantDetailsViewModel(
    savedStateHandle: SavedStateHandle,
    private val plantRepository: PlantManagementRepository,
    private val cropRepository: CropRepository,
    private val speciesRepository: SpeciesRepository,
    private val photoRepository: PhotoRepository
) : ViewModel() {
    val plantId: String = requireNotNull(savedStateHandle[PLANT_ID_KEY]) {
        "Plant details require a plant id."
    }
    val cropId: String = requireNotNull(savedStateHandle[CROP_ID_KEY]) {
        "Plant details require a crop id."
    }

    private val _state = MutableStateFlow(PlantDetailsUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<PlantDetailsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            plantRepository.observePlant(plantId).collect { plant ->
                _state.update {
                    it.copy(
                        plant = plant,
                        isLoading = if (plant != null) false else it.isLoading
                    )
                }
            }
        }
        viewModelScope.launch {
            cropRepository.observeCropDetail(cropId).collect { crop ->
                _state.update { it.copy(isOwner = crop?.role == CropRole.OWNER) }
            }
        }
        viewModelScope.launch {
            photoRepository.observePending(PhotoOwnerType.PLANT, plantId).collect { uploads ->
                _state.update { it.copy(pendingUploads = uploads) }
            }
        }
        refresh()
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, error = false) }
        viewModelScope.launch {
            when (val result = plantRepository.refreshPlant(plantId)) {
                is AppResult.Success ->
                    _state.update {
                        it.copy(plant = result.data, isLoading = false, isRefreshing = false)
                    }
                is AppResult.Failure -> {
                    val hasCache = _state.value.plant != null
                    _state.update {
                        it.copy(isLoading = false, isRefreshing = false, error = !hasCache)
                    }
                    if (hasCache) eventChannel.send(PlantDetailsEvent.RefreshFailed)
                    else emitFailure(result.error)
                }
            }
        }
    }

    fun linkSpecies(speciesId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            when (
                val result = plantRepository.updatePlant(
                    plantId,
                    com.example.agroclima.domain.model.PlantUpdate(
                        speciesId = FieldUpdate.Set(speciesId)
                    )
                )
            ) {
                is AppResult.Success -> {
                    speciesRepository.clearCare(plantId)
                    cropRepository.refreshCrop(cropId)
                    eventChannel.send(PlantDetailsEvent.SpeciesUpdated)
                }
                is AppResult.Failure -> emitFailure(result.error)
            }
        }
    }

    fun delete() {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            when (val result = plantRepository.deletePlant(plantId)) {
                is AppResult.Success -> {
                    cropRepository.refreshCrop(cropId)
                    eventChannel.send(PlantDetailsEvent.Deleted)
                }
                is AppResult.Failure -> emitFailure(result.error)
            }
        }
    }

    fun addPhotos(files: List<File>) {
        viewModelScope.launch {
            val currentCount = (_state.value.plant?.photos?.size ?: 0) +
                photoRepository.countUnuploaded(PhotoOwnerType.PLANT, plantId)
            if (!_state.value.isOwner || !PhotoLimits.canAdd(currentCount, files.size)) {
                discardPreparedFiles(files)
                eventChannel.send(PlantDetailsEvent.PhotoLimitReached)
                return@launch
            }
            photoRepository.enqueueUploads(PhotoOwnerType.PLANT, plantId, files)
        }
    }

    fun deleteUploadedPhoto(photoId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            when (
                val result = photoRepository.deleteUploadedPhoto(
                    PhotoOwnerType.PLANT,
                    plantId,
                    photoId
                )
            ) {
                is AppResult.Success -> {
                    refresh()
                    eventChannel.send(PlantDetailsEvent.PhotoDeleted)
                }
                is AppResult.Failure -> emitFailure(result.error)
            }
        }
    }

    fun removePendingPhoto(uploadId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            try {
                photoRepository.removePending(uploadId)
            } catch (_: IOException) {
                eventChannel.send(PlantDetailsEvent.PhotoOperationFailed)
            }
        }
    }

    fun retryPhotoUploads() {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            photoRepository.retryFailed(PhotoOwnerType.PLANT, plantId)
        }
    }

    private suspend fun discardPreparedFiles(files: List<File>) {
        files.forEach { file ->
            try {
                com.example.agroclima.data.work.PhotoFileStore.delete(file.absolutePath)
            } catch (_: IOException) {
                eventChannel.send(PlantDetailsEvent.PhotoOperationFailed)
            }
        }
    }

    private suspend fun emitFailure(error: AppError) {
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(PlantDetailsEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(PlantDetailsEvent.NotFound)
                else -> eventChannel.send(PlantDetailsEvent.GenericFailure)
            }
            AppError.Network, is AppError.Unexpected ->
                eventChannel.send(PlantDetailsEvent.GenericFailure)
        }
    }

    data class PlantDetailsUiState(
        val plant: CropPlant? = null,
        val isOwner: Boolean = false,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val error: Boolean = false,
        val pendingUploads: List<PendingUpload> = emptyList()
    )

    sealed interface PlantDetailsEvent {
        data object RefreshFailed : PlantDetailsEvent
        data object Forbidden : PlantDetailsEvent
        data object NotFound : PlantDetailsEvent
        data object GenericFailure : PlantDetailsEvent
        data object SpeciesUpdated : PlantDetailsEvent
        data object Deleted : PlantDetailsEvent
        data object PhotoDeleted : PlantDetailsEvent
        data object PhotoLimitReached : PlantDetailsEvent
        data object PhotoOperationFailed : PlantDetailsEvent
    }

    private companion object {
        const val PLANT_ID_KEY = "plantId"
        const val CROP_ID_KEY = "cropId"
    }
}
