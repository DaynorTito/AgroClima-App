package com.example.agroclima.ui.crop

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.PhotoRepository
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PhotoOwnerType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

class CropDetailsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: CropRepository,
    private val photoRepository: PhotoRepository
) : ViewModel() {
    val cropId: String = requireNotNull(savedStateHandle[ARG_CROP_ID]) {
        "Crop details require a crop id."
    }
    private val initialTab = savedStateHandle.get<String>(ARG_INITIAL_TAB)
        .toTabIndex()
    private val _state = MutableStateFlow(
        CropDetailsUiState(
            selectedTab = savedStateHandle[STATE_SELECTED_TAB] ?: initialTab,
            showCropCreated = savedStateHandle[ARG_SHOW_CROP_CREATED] ?: false
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<CropDetailsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            repository.observeCropDetail(cropId).collect { detail ->
                if (detail != null) {
                    _state.update { it.copy(crop = detail, isLoading = false, error = false) }
                }
            }
        }
        viewModelScope.launch {
            photoRepository.observePending(PhotoOwnerType.CROP, cropId).collect { uploads ->
                _state.update { it.copy(pendingUploads = uploads) }
            }
        }
        refresh()
        if (_state.value.showCropCreated &&
            !savedStateHandle.get<Boolean>(STATE_CREATED_PROMPT_SHOWN).orFalse()
        ) {
            savedStateHandle[STATE_CREATED_PROMPT_SHOWN] = true
            _state.update { it.copy(showCropCreated = false) }
            viewModelScope.launch { eventChannel.send(CropDetailsEvent.ShowCreatedPrompt) }
        }
    }

    fun selectTab(index: Int) {
        if (index !in TAB_PLANTS..TAB_ADVICE) return
        savedStateHandle[STATE_SELECTED_TAB] = index
        _state.update { it.copy(selectedTab = index) }
    }

    fun refresh() {
        if (_state.value.isRefreshing) return
        _state.update { it.copy(isRefreshing = true, error = false) }
        viewModelScope.launch {
            when (val result = repository.refreshCrop(cropId)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            crop = result.data,
                            isRefreshing = false,
                            isLoading = false,
                            error = false
                        )
                    }
                }
                is AppResult.Failure -> handleRefreshFailure(result.error)
            }
        }
    }

    fun deleteCrop() {
        val crop = _state.value.crop
        if (crop?.role != CropRole.OWNER || _state.value.isDeleting) return
        _state.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            when (val result = repository.deleteCrop(cropId)) {
                is AppResult.Success -> {
                    _state.update { it.copy(isDeleting = false) }
                    eventChannel.send(CropDetailsEvent.CropDeleted)
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isDeleting = false) }
                    when (val error = result.error) {
                        is AppError.Api -> when {
                            error.status == 403 && error.code == "FORBIDDEN" ->
                                eventChannel.send(CropDetailsEvent.Forbidden)
                            error.status == 404 && error.code == "NOT_FOUND" ->
                                eventChannel.send(CropDetailsEvent.NotFound)
                            else -> eventChannel.send(CropDetailsEvent.GenericFailure)
                        }
                        AppError.Network,
                        is AppError.Unexpected -> eventChannel.send(CropDetailsEvent.GenericFailure)
                    }
                }
            }
        }
    }

    fun addPhotos(files: List<File>) {
        viewModelScope.launch {
            val currentCount = (_state.value.crop?.photos?.size ?: 0) +
                photoRepository.countUnuploaded(PhotoOwnerType.CROP, cropId)
            if (_state.value.crop?.role != CropRole.OWNER ||
                !PhotoLimits.canAdd(currentCount, files.size)
            ) {
                discardPreparedFiles(files)
                eventChannel.send(CropDetailsEvent.PhotoLimitReached)
                return@launch
            }
            photoRepository.enqueueUploads(PhotoOwnerType.CROP, cropId, files)
        }
    }

    fun deleteUploadedPhoto(photoId: String) {
        if (_state.value.crop?.role != CropRole.OWNER) return
        viewModelScope.launch {
            when (
                val result = photoRepository.deleteUploadedPhoto(
                    PhotoOwnerType.CROP,
                    cropId,
                    photoId
                )
            ) {
                is AppResult.Success -> {
                    refresh()
                    eventChannel.send(CropDetailsEvent.PhotoDeleted)
                }
                is AppResult.Failure -> handleRefreshFailure(result.error)
            }
        }
    }

    fun removePendingPhoto(uploadId: String) {
        if (_state.value.crop?.role != CropRole.OWNER) return
        viewModelScope.launch {
            try {
                photoRepository.removePending(uploadId)
            } catch (_: IOException) {
                eventChannel.send(CropDetailsEvent.PhotoOperationFailed)
            }
        }
    }

    fun retryPhotoUploads() {
        if (_state.value.crop?.role != CropRole.OWNER) return
        viewModelScope.launch {
            photoRepository.retryFailed(PhotoOwnerType.CROP, cropId)
        }
    }

    private suspend fun discardPreparedFiles(files: List<File>) {
        files.forEach { file ->
            try {
                com.example.agroclima.data.work.PhotoFileStore.delete(file.absolutePath)
            } catch (_: IOException) {
                eventChannel.send(CropDetailsEvent.PhotoOperationFailed)
            }
        }
    }

    private suspend fun handleRefreshFailure(error: AppError) {
        val hasCachedCrop = _state.value.crop != null
        _state.update {
            it.copy(
                isRefreshing = false,
                isLoading = false,
                error = !hasCachedCrop
            )
        }
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(CropDetailsEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(CropDetailsEvent.NotFound)
                hasCachedCrop -> eventChannel.send(CropDetailsEvent.RefreshFailed)
                else -> eventChannel.send(CropDetailsEvent.GenericFailure)
            }
            AppError.Network -> if (hasCachedCrop) {
                eventChannel.send(CropDetailsEvent.RefreshFailed)
            } else {
                eventChannel.send(CropDetailsEvent.GenericFailure)
            }
            is AppError.Unexpected -> eventChannel.send(CropDetailsEvent.GenericFailure)
        }
    }

    data class CropDetailsUiState(
        val crop: CropDetail? = null,
        val selectedTab: Int = TAB_PLANTS,
        val showCropCreated: Boolean = false,
        val isLoading: Boolean = true,
        val isRefreshing: Boolean = false,
        val isDeleting: Boolean = false,
        val error: Boolean = false,
        val pendingUploads: List<PendingUpload> = emptyList()
    )

    sealed interface CropDetailsEvent {
        data object ShowCreatedPrompt : CropDetailsEvent
        data object CropDeleted : CropDetailsEvent
        data object RefreshFailed : CropDetailsEvent
        data object Forbidden : CropDetailsEvent
        data object NotFound : CropDetailsEvent
        data object GenericFailure : CropDetailsEvent
        data object PhotoDeleted : CropDetailsEvent
        data object PhotoLimitReached : CropDetailsEvent
        data object PhotoOperationFailed : CropDetailsEvent
    }

    private companion object {
        const val ARG_CROP_ID = "cropId"
        const val ARG_INITIAL_TAB = "initialTab"
        const val ARG_SHOW_CROP_CREATED = "showCropCreated"
        const val STATE_SELECTED_TAB = "crop_details_selected_tab"
        const val STATE_CREATED_PROMPT_SHOWN = "crop_created_prompt_shown"
        const val TAB_PLANTS = 0
        const val TAB_FORECAST = 1
        const val TAB_ADVICE = 2
    }
}

private fun String?.toTabIndex(): Int = when (this) {
    "FORECAST" -> 1
    "ADVICE" -> 2
    else -> 0
}

private fun Boolean?.orFalse(): Boolean = this ?: false
