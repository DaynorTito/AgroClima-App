package com.example.agroclima.ui.crop

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.example.agroclima.R
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.location.DeviceLocationProvider
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.ForecastRepository
import com.example.agroclima.data.repository.PhotoRepository
import com.example.agroclima.data.repository.UserRepository
import com.example.agroclima.domain.model.ForecastScope
import com.example.agroclima.domain.location.LocationValidator
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropPhoto
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropUpdate
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PhotoOwnerType
import com.example.agroclima.data.work.PhotoFileStore
import com.example.agroclima.domain.validation.CropFormValidationError
import com.example.agroclima.domain.validation.CropFormValidator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.io.File
import java.io.IOException
import java.util.UUID

class CropFormViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val cropRepository: CropRepository,
    private val userRepository: UserRepository,
    private val deviceLocationProvider: DeviceLocationProvider,
    private val forecastRepository: ForecastRepository? = null,
    private val photoRepository: PhotoRepository
) : ViewModel() {
    val cropId: String? = savedStateHandle[ARG_CROP_ID]
    val draftId: String? = savedStateHandle[ARG_DRAFT_ID]
    private val isEditing = cropId != null
    private val _state = MutableStateFlow(
        CropFormUiState(
            name = savedStateHandle[STATE_NAME] ?: "",
            description = savedStateHandle[STATE_DESCRIPTION] ?: "",
            location = savedStateHandle[STATE_LOCATION],
            originalName = savedStateHandle[STATE_ORIGINAL_NAME] ?: "",
            originalDescription = savedStateHandle[STATE_ORIGINAL_DESCRIPTION] ?: "",
            originalLocation = savedStateHandle[STATE_ORIGINAL_LOCATION],
            cropId = cropId,
            draftId = draftId,
            isEditing = isEditing,
            selectedPhotoPaths =
                savedStateHandle.get<ArrayList<String>>(STATE_PHOTO_PATHS).orEmpty()
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<CropFormEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        if (isEditing) {
            observeAndRefreshCrop(requireNotNull(cropId))
            viewModelScope.launch {
                photoRepository.observePending(PhotoOwnerType.CROP, requireNotNull(cropId))
                    .collect { uploads ->
                        _state.update { it.copy(pendingUploads = uploads) }
                    }
            }
        }
        else if (draftId != null) observeDraft(requireNotNull(draftId))
        else observeProfileLocation()
    }

    fun onNameChanged(value: String) {
        savedStateHandle[STATE_NAME] = value
        _state.update { it.copy(name = value, nameError = null) }
    }

    fun onDescriptionChanged(value: String) {
        savedStateHandle[STATE_DESCRIPTION] = value
        _state.update { it.copy(description = value, descriptionError = null) }
    }

    fun validateName() {
        val error = CropFormValidator.validateName(_state.value.name)?.asFieldError()
        _state.update { it.copy(nameError = error) }
    }

    fun validateDescription() {
        val error = CropFormValidator.validateDescription(_state.value.description)?.asFieldError()
        _state.update { it.copy(descriptionError = error) }
    }

    fun onLocationPicked(location: PickedLocation) {
        if (!LocationValidator.isValid(location.latitude, location.longitude)) {
            viewModelScope.launch { eventChannel.send(CropFormEvent.LocationInvalid) }
            return
        }
        savedStateHandle[STATE_LOCATION] = location
        _state.update { it.copy(location = location, locationError = null) }
    }

    fun addPhotos(files: List<File>) {
        viewModelScope.launch {
            val current = _state.value
            val currentCount = if (isEditing) {
                current.photos.size +
                    photoRepository.countUnuploaded(PhotoOwnerType.CROP, requireNotNull(cropId))
            } else {
                current.selectedPhotoPaths.size
            }
            if (draftId != null || !current.isOwner || (isEditing && current.isLoading) ||
                !PhotoLimits.canAdd(currentCount, files.size)
            ) {
                discardPreparedFiles(files)
                eventChannel.send(CropFormEvent.PhotoLimitReached)
                return@launch
            }
            if (isEditing) {
                photoRepository.enqueueUploads(PhotoOwnerType.CROP, requireNotNull(cropId), files)
            } else {
                val paths = (current.selectedPhotoPaths + files.map(File::getAbsolutePath)).distinct()
                savedStateHandle[STATE_PHOTO_PATHS] = ArrayList(paths)
                _state.update { it.copy(selectedPhotoPaths = paths) }
            }
        }
    }

    fun removeSelectedPhoto(path: String) {
        viewModelScope.launch {
            try {
                PhotoFileStore.delete(path)
            } catch (_: IOException) {
                eventChannel.send(CropFormEvent.PhotoOperationFailed)
                return@launch
            }
            val paths = _state.value.selectedPhotoPaths - path
            savedStateHandle[STATE_PHOTO_PATHS] = ArrayList(paths)
            _state.update { it.copy(selectedPhotoPaths = paths) }
        }
    }

    fun removePendingPhoto(uploadId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            try {
                photoRepository.removePending(uploadId)
            } catch (_: IOException) {
                eventChannel.send(CropFormEvent.PhotoOperationFailed)
            }
        }
    }

    fun deleteUploadedPhoto(photoId: String) {
        if (!_state.value.isOwner) return
        val id = cropId ?: return
        viewModelScope.launch {
            when (photoRepository.deleteUploadedPhoto(PhotoOwnerType.CROP, id, photoId)) {
                is AppResult.Success -> {
                    cropRepository.refreshCrop(id)
                    eventChannel.send(CropFormEvent.PhotoDeleted)
                }
                is AppResult.Failure -> eventChannel.send(CropFormEvent.PhotoOperationFailed)
            }
        }
    }

    fun retryPhotoUploads() {
        if (!_state.value.isOwner) return
        val id = cropId ?: return
        viewModelScope.launch {
            photoRepository.retryFailed(PhotoOwnerType.CROP, id)
        }
    }

    private suspend fun discardPreparedFiles(files: List<File>) {
        files.forEach { file ->
            try {
                PhotoFileStore.delete(file.absolutePath)
            } catch (_: IOException) {
                eventChannel.send(CropFormEvent.PhotoOperationFailed)
            }
        }
    }

    fun useCurrentLocation() {
        if (_state.value.isFindingLocation) return
        _state.update { it.copy(isFindingLocation = true) }
        viewModelScope.launch {
            val location = try {
                deviceLocationProvider.currentLocation()
            } catch (exception: CancellationException) {
                _state.update { it.copy(isFindingLocation = false) }
                throw exception
            } catch (_: SecurityException) {
                _state.update { it.copy(isFindingLocation = false) }
                eventChannel.send(CropFormEvent.LocationPermissionDenied)
                return@launch
            } catch (exception: Exception) {
                _state.update { it.copy(isFindingLocation = false) }
                eventChannel.send(CropFormEvent.GenericFailure)
                return@launch
            }
            _state.update { it.copy(isFindingLocation = false) }
            if (location == null ||
                !LocationValidator.isValid(location.latitude, location.longitude)
            ) {
                eventChannel.send(CropFormEvent.CurrentLocationUnavailable)
            } else {
                onLocationPicked(
                    PickedLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        city = null,
                        country = null
                    )
                )
            }
        }
    }

    fun save() {
        if (_state.value.isSaving) return
        val current = _state.value
        val errors = validate(current)
        if (errors.isNotEmpty()) {
            _state.update {
                it.copy(
                    nameError = errors[CropFormField.Name],
                    descriptionError = errors[CropFormField.Description],
                    locationError = errors[CropFormField.Location]
                )
            }
            return
        }
        _state.update { it.copy(isSaving = true, formError = false) }
        viewModelScope.launch {
            if (isEditing) updateCrop(current) else createCrop(current)
        }
    }

    fun saveDraft() {
        val current = _state.value
        if (!current.canSaveDraft || current.isSavingDraft) return
        _state.update { it.copy(isSavingDraft = true) }
        viewModelScope.launch {
            val draft = CropDraft(
                id = draftId ?: UUID.randomUUID().toString(),
                name = current.name.trim(),
                description = current.description.trim().takeIf(String::isNotEmpty),
                latitude = current.location?.latitude,
                longitude = current.location?.longitude,
                updatedAt = Instant.now()
            )
            when (cropRepository.saveDraft(draft)) {
                is AppResult.Success -> {
                    discardPreparedFiles(_state.value.selectedPhotoPaths.map(::File))
                    savedStateHandle[STATE_PHOTO_PATHS] = arrayListOf<String>()
                    _state.update {
                        it.copy(isSavingDraft = false, selectedPhotoPaths = emptyList())
                    }
                    eventChannel.send(CropFormEvent.DraftSaved)
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isSavingDraft = false) }
                    eventChannel.send(CropFormEvent.GenericFailure)
                }
            }
        }
    }

    private fun observeAndRefreshCrop(id: String) {
        viewModelScope.launch {
            cropRepository.observeCropDetail(id).collect { detail ->
                if (detail != null) {
                    _state.update {
                        it.copy(
                            photos = detail.photos,
                            isOwner = detail.role == CropRole.OWNER
                        )
                    }
                }
                if (detail != null && !savedStateHandle.get<Boolean>(STATE_INITIALIZED)
                        .orFalse()
                ) {
                    populateFromDetail(detail)
                }
            }
        }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            when (val result = cropRepository.refreshCrop(id)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            photos = result.data.photos,
                            isOwner = result.data.role == CropRole.OWNER
                        )
                    }
                    if (!savedStateHandle.get<Boolean>(STATE_INITIALIZED).orFalse()) {
                        populateFromDetail(result.data)
                    }
                    _state.update { it.copy(isLoading = false, formError = false) }
                }
                is AppResult.Failure -> {
                    val hasCachedDetail = _state.value.location != null
                    _state.update {
                        it.copy(isLoading = false, formError = !hasCachedDetail)
                    }
                    handleInitialRefreshFailure(result.error, hasCachedDetail)
                }
            }
        }
    }

    private suspend fun handleInitialRefreshFailure(error: AppError, hasCachedDetail: Boolean) {
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(CropFormEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(CropFormEvent.NotFound)
                hasCachedDetail -> eventChannel.send(CropFormEvent.RefreshFailed)
                else -> eventChannel.send(CropFormEvent.GenericFailure)
            }
            AppError.Network -> if (hasCachedDetail) {
                eventChannel.send(CropFormEvent.RefreshFailed)
            } else {
                eventChannel.send(CropFormEvent.GenericFailure)
            }
            is AppError.Unexpected -> eventChannel.send(CropFormEvent.GenericFailure)
        }
    }

    private fun observeDraft(id: String) {
        viewModelScope.launch {
            val draft = cropRepository.observeDrafts().first().firstOrNull { it.id == id }
            if (draft != null && !savedStateHandle.get<Boolean>(STATE_INITIALIZED).orFalse()) {
                savedStateHandle[STATE_INITIALIZED] = true
                val location = if (draft.latitude != null && draft.longitude != null) {
                    PickedLocation(draft.latitude, draft.longitude, null, null)
                } else {
                    null
                }
                _state.update {
                    it.copy(
                        name = draft.name,
                        description = draft.description.orEmpty(),
                        location = location,
                        originalName = draft.name,
                        originalDescription = draft.description.orEmpty(),
                        originalLocation = location,
                        isLoading = false,
                        isOwner = false
                    )
                }
                savedStateHandle[STATE_NAME] = draft.name
                savedStateHandle[STATE_DESCRIPTION] = draft.description.orEmpty()
                savedStateHandle[STATE_ORIGINAL_NAME] = draft.name
                savedStateHandle[STATE_ORIGINAL_DESCRIPTION] = draft.description.orEmpty()
                savedStateHandle[STATE_LOCATION] = location
                savedStateHandle[STATE_ORIGINAL_LOCATION] = location
            } else {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun observeProfileLocation() {
        viewModelScope.launch {
            userRepository.observeProfile().collect { profile ->
                if (profile != null &&
                    _state.value.location == null &&
                    !savedStateHandle.get<Boolean>(STATE_INITIALIZED).orFalse()
                ) {
                    val location = PickedLocation(
                        profile.locationLatitude,
                        profile.locationLongitude,
                        profile.city,
                        profile.country
                    )
                    savedStateHandle[STATE_LOCATION] = location
                    savedStateHandle[STATE_ORIGINAL_LOCATION] = location
                    _state.update {
                        it.copy(
                            location = location,
                            originalLocation = location
                        )
                    }
                }
            }
        }
    }

    private fun populateFromDetail(detail: CropDetail) {
        savedStateHandle[STATE_INITIALIZED] = true
        savedStateHandle[STATE_ORIGINAL_NAME] = detail.name
        savedStateHandle[STATE_ORIGINAL_DESCRIPTION] = detail.description
        savedStateHandle[STATE_ORIGINAL_LATITUDE] = detail.locationLatitude
        savedStateHandle[STATE_ORIGINAL_LONGITUDE] = detail.locationLongitude
        val location = PickedLocation(
            detail.locationLatitude,
            detail.locationLongitude,
            null,
            null
        )
        savedStateHandle[STATE_LOCATION] = location
        savedStateHandle[STATE_ORIGINAL_LOCATION] = location
        _state.update {
            it.copy(
                name = detail.name,
                description = detail.description.orEmpty(),
                location = location,
                originalName = detail.name,
                originalDescription = detail.description.orEmpty(),
                originalLocation = location,
                isLoading = false,
                photos = detail.photos,
                isOwner = detail.role == CropRole.OWNER
            )
        }
    }

    private suspend fun createCrop(current: CropFormUiState) {
        val location = requireNotNull(current.location)
        when (
            val result = cropRepository.createCrop(
                current.name.trim(),
                current.description.trim().takeIf(String::isNotEmpty),
                location
            )
        ) {
            is AppResult.Success -> {
                val photos = _state.value.selectedPhotoPaths
                if (photos.isNotEmpty()) {
                    photoRepository.enqueueUploads(
                        PhotoOwnerType.CROP,
                        result.data,
                        photos.map(::File)
                    )
                    savedStateHandle[STATE_PHOTO_PATHS] = arrayListOf<String>()
                    _state.update { it.copy(selectedPhotoPaths = emptyList()) }
                }
                val draftCleanupFailed = draftId?.let {
                    cropRepository.deleteDraft(it) is AppResult.Failure
                } ?: false
                _state.update { it.copy(isSaving = false) }
                if (draftCleanupFailed) {
                    eventChannel.send(CropFormEvent.DraftCleanupFailed)
                }
                eventChannel.send(CropFormEvent.Created(result.data))
            }
            is AppResult.Failure -> handleSaveFailure(result.error)
        }
    }

    private suspend fun updateCrop(current: CropFormUiState) {
        val id = requireNotNull(cropId)
        val originalName = savedStateHandle.get<String>(STATE_ORIGINAL_NAME) ?: current.name
        val originalDescription =
            savedStateHandle.get<String>(STATE_ORIGINAL_DESCRIPTION).orEmpty()
        val originalLatitude = savedStateHandle.get<Double>(STATE_ORIGINAL_LATITUDE)
        val originalLongitude = savedStateHandle.get<Double>(STATE_ORIGINAL_LONGITUDE)
        val descriptionUpdate = when {
            current.description.trim() == originalDescription -> FieldUpdate.Unchanged
            current.description.trim().isEmpty() -> FieldUpdate.Clear
            else -> FieldUpdate.Set(current.description.trim())
        }
        val cropUpdate = CropUpdate(
            name = current.name.trim().takeIf { it != originalName },
            description = descriptionUpdate
        )
        val hasTextChanges = cropUpdate.name != null ||
            cropUpdate.description != FieldUpdate.Unchanged
        if (hasTextChanges) {
            when (val result = cropRepository.updateCrop(id, cropUpdate)) {
                is AppResult.Success -> Unit
                is AppResult.Failure -> {
                    handleSaveFailure(result.error)
                    return
                }
            }
        }
        val location = requireNotNull(current.location)
        if (originalLatitude != location.latitude || originalLongitude != location.longitude) {
            when (val result = cropRepository.updateCropLocation(id, location)) {
                is AppResult.Success -> forecastRepository?.invalidate(ForecastScope.Crop(id))
                is AppResult.Failure -> {
                    handleSaveFailure(result.error)
                    return
                }
            }
        }
        _state.update { it.copy(isSaving = false) }
        eventChannel.send(CropFormEvent.Updated)
    }

    private suspend fun handleSaveFailure(error: AppError) {
        _state.update { it.copy(isSaving = false) }
        when (error) {
            is AppError.Api -> when {
                error.status == 409 && error.code == "ALREADY_EXISTS" -> {
                    _state.update { it.copy(nameError = CropFieldError.Resource(R.string.crop_error_duplicate)) }
                }
                error.status == 400 && error.code == "VALIDATION_ERROR" -> {
                    val fieldErrors = error.details.mapNotNull { issue ->
                        val field = when (issue.field) {
                            "name" -> CropFormField.Name
                            "description" -> CropFormField.Description
                            "locationLatitude", "locationLongitude" -> CropFormField.Location
                            else -> null
                        }
                        field?.let { it to CropFieldError.Server(issue.issue) }
                    }.toMap()
                    _state.update {
                        it.copy(
                            nameError = fieldErrors[CropFormField.Name],
                            descriptionError = fieldErrors[CropFormField.Description],
                            locationError = fieldErrors[CropFormField.Location],
                            formError = fieldErrors.isEmpty()
                        )
                    }
                }
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(CropFormEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(CropFormEvent.NotFound)
                error.status >= 500 -> eventChannel.send(CropFormEvent.GenericFailure)
                else -> eventChannel.send(CropFormEvent.GenericFailure)
            }
            AppError.Network -> eventChannel.send(CropFormEvent.GenericFailure)
            is AppError.Unexpected -> eventChannel.send(CropFormEvent.GenericFailure)
        }
    }

    private fun validate(current: CropFormUiState): Map<CropFormField, CropFieldError> =
        buildMap {
            CropFormValidator.validateName(current.name)?.let {
                put(CropFormField.Name, it.asFieldError())
            }
            CropFormValidator.validateDescription(current.description)?.let {
                put(CropFormField.Description, it.asFieldError())
            }
            CropFormValidator.validateLocation(current.location)?.let {
                put(CropFormField.Location, it.asFieldError())
            }
        }

    private fun CropFormValidationError.asFieldError(): CropFieldError.Resource =
        CropFieldError.Resource(
            when (this) {
                CropFormValidationError.NameRequired -> R.string.crop_name_required
                CropFormValidationError.NameTooLong -> R.string.crop_name_too_long
                CropFormValidationError.DescriptionTooLong -> R.string.crop_description_too_long
                CropFormValidationError.LocationRequired -> R.string.crop_location_required
                CropFormValidationError.LocationInvalid -> R.string.crop_location_invalid
            }
        )

    data class CropFormUiState(
        val name: String = "",
        val description: String = "",
        val location: PickedLocation? = null,
        val cropId: String? = null,
        val draftId: String? = null,
        val isEditing: Boolean = false,
        val originalName: String = "",
        val originalDescription: String = "",
        val originalLocation: PickedLocation? = null,
        val isLoading: Boolean = false,
        val isSaving: Boolean = false,
        val isSavingDraft: Boolean = false,
        val isFindingLocation: Boolean = false,
        val nameError: CropFieldError? = null,
        val descriptionError: CropFieldError? = null,
        val locationError: CropFieldError? = null,
        val formError: Boolean = false,
        val photos: List<CropPhoto> = emptyList(),
        val pendingUploads: List<PendingUpload> = emptyList(),
        val selectedPhotoPaths: List<String> = emptyList(),
        val isOwner: Boolean = true
    ) {
        val canSave: Boolean
            get() = CropFormValidator.validateName(name) == null &&
                CropFormValidator.validateDescription(description) == null &&
                CropFormValidator.validateLocation(location) == null &&
                !isSaving && !isLoading

        val canSaveDraft: Boolean
            get() = (name.isNotBlank() || description.isNotBlank() || location != null) &&
                !isSavingDraft && !isEditing

        val hasUnsavedChanges: Boolean
            get() = name != originalName ||
                description != originalDescription ||
                !locationMatches(location, originalLocation) ||
                selectedPhotoPaths.isNotEmpty()
    }

    sealed interface CropFieldError {
        data class Resource(@param:StringRes val resourceId: Int) : CropFieldError
        data class Server(val message: String) : CropFieldError
    }

    enum class CropFormField {
        Name,
        Description,
        Location
    }

    sealed interface CropFormEvent {
        data class Created(val cropId: String) : CropFormEvent
        data object Updated : CropFormEvent
        data object DraftSaved : CropFormEvent
        data object DraftCleanupFailed : CropFormEvent
        data object RefreshFailed : CropFormEvent
        data object LocationInvalid : CropFormEvent
        data object LocationPermissionDenied : CropFormEvent
        data object CurrentLocationUnavailable : CropFormEvent
        data object Forbidden : CropFormEvent
        data object NotFound : CropFormEvent
        data object GenericFailure : CropFormEvent
        data object PhotoLimitReached : CropFormEvent
        data object PhotoDeleted : CropFormEvent
        data object PhotoOperationFailed : CropFormEvent
    }

    private companion object {
        const val ARG_CROP_ID = "cropId"
        const val ARG_DRAFT_ID = "draftId"
        const val STATE_NAME = "crop_form_name"
        const val STATE_DESCRIPTION = "crop_form_description"
        const val STATE_LOCATION = "crop_form_location"
        const val STATE_ORIGINAL_NAME = "crop_form_original_name"
        const val STATE_ORIGINAL_DESCRIPTION = "crop_form_original_description"
        const val STATE_ORIGINAL_LOCATION = "crop_form_original_location"
        const val STATE_ORIGINAL_LATITUDE = "crop_form_original_latitude"
        const val STATE_ORIGINAL_LONGITUDE = "crop_form_original_longitude"
        const val STATE_INITIALIZED = "crop_form_initialized"
        const val STATE_PHOTO_PATHS = "crop_form_photo_paths"
        const val TAG = "CropFormViewModel"
    }

    override fun onCleared() {
        if (!isEditing) {
            _state.value.selectedPhotoPaths.forEach { path ->
                try {
                    PhotoFileStore.delete(path)
                } catch (exception: IOException) {
                    Log.e(TAG, "A staged photo could not be removed.", exception)
                }
            }
        }
        super.onCleared()
    }
}

private fun locationMatches(first: PickedLocation?, second: PickedLocation?): Boolean =
    first?.latitude == second?.latitude && first?.longitude == second?.longitude

private fun Boolean?.orFalse(): Boolean = this ?: false
