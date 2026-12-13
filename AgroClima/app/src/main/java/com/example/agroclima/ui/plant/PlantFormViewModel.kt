package com.example.agroclima.ui.plant

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.data.repository.CropPlantInput
import com.example.agroclima.data.repository.PhotoRepository
import com.example.agroclima.data.repository.PlantManagementRepository
import com.example.agroclima.domain.model.CropPlant
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.domain.model.FieldUpdate
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.domain.model.Photo
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PhotoOwnerType
import com.example.agroclima.domain.model.PickedSpecies
import com.example.agroclima.domain.model.PlantUpdate
import com.example.agroclima.domain.validation.PlantFormValidator
import com.example.agroclima.data.work.PhotoFileStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.IOException

class PlantFormViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val plantRepository: PlantManagementRepository,
    private val cropRepository: CropRepository,
    private val photoRepository: PhotoRepository
) : ViewModel() {
    val cropId: String = requireNotNull(savedStateHandle[CROP_ID_KEY]) {
        "Plant form requires a crop id."
    }
    val plantId: String? = savedStateHandle[PLANT_ID_KEY]
    val isEditing: Boolean get() = plantId != null

    private var originalPlant: CropPlant? = null
    private var species: PickedSpecies? = null
    private val _state = MutableStateFlow(
        PlantFormUiState(
            isEditing = isEditing,
            isLoading = isEditing,
            selectedPhotoPaths = savedStateHandle.get<ArrayList<String>>(STATE_PHOTO_PATHS)
                .orEmpty()
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<PlantFormEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            cropRepository.observeCropDetail(cropId).collect { crop ->
                _state.update { it.copy(isOwner = crop?.role == CropRole.OWNER) }
            }
        }
        if (plantId != null) {
            viewModelScope.launch {
                photoRepository.observePending(PhotoOwnerType.PLANT, plantId).collect { uploads ->
                    _state.update { it.copy(pendingUploads = uploads) }
                }
            }
            viewModelScope.launch {
                plantRepository.observePlant(plantId).collect { plant ->
                    if (plant != null) applyPlant(plant)
                }
            }
            refreshPlant()
        }
    }

    fun onNameChanged(value: String) = _state.update {
        it.copy(name = value.take(100), nameError = null)
    }

    fun onTypeCategoryChanged(value: String) = _state.update {
        it.copy(typeCategory = value, typeError = null)
    }

    fun onOtherTypeChanged(value: String) = _state.update {
        it.copy(otherType = value.take(50), typeError = null)
    }

    fun onAgeChanged(value: String) = _state.update {
        it.copy(age = value.take(10), ageError = null)
    }

    fun onDescriptionChanged(value: String) = _state.update {
        it.copy(description = value.take(500), descriptionError = null)
    }

    fun onSpeciesSelected(value: PickedSpecies) {
        species = value
        _state.update { it.copy(selectedSpecies = value) }
    }

    fun clearSpecies() {
        species = null
        _state.update { it.copy(selectedSpecies = null) }
    }

    fun addPhotos(files: List<File>) {
        viewModelScope.launch {
            val currentCount = if (isEditing) {
                _state.value.photos.size +
                    photoRepository.countUnuploaded(PhotoOwnerType.PLANT, requireNotNull(plantId))
            } else {
                _state.value.selectedPhotoPaths.size
            }
            if (!_state.value.isOwner || (isEditing && _state.value.isLoading) ||
                !PhotoLimits.canAdd(currentCount, files.size)
            ) {
                discardPreparedFiles(files)
                eventChannel.send(PlantFormEvent.PhotoLimitReached)
                return@launch
            }
            if (isEditing) {
                photoRepository.enqueueUploads(PhotoOwnerType.PLANT, requireNotNull(plantId), files)
            } else {
                val paths = (_state.value.selectedPhotoPaths + files.map(File::getAbsolutePath))
                    .distinct()
                _state.update { it.copy(selectedPhotoPaths = paths) }
                savedStateHandle[STATE_PHOTO_PATHS] = ArrayList(paths)
            }
        }
    }

    fun removeSelectedPhoto(path: String) {
        viewModelScope.launch {
            try {
                PhotoFileStore.delete(path)
            } catch (_: IOException) {
                eventChannel.send(PlantFormEvent.PhotoOperationFailed)
                return@launch
            }
            val paths = _state.value.selectedPhotoPaths - path
            _state.update { it.copy(selectedPhotoPaths = paths) }
            savedStateHandle[STATE_PHOTO_PATHS] = ArrayList(paths)
        }
    }

    fun removePendingPhoto(uploadId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            try {
                photoRepository.removePending(uploadId)
            } catch (_: IOException) {
                eventChannel.send(PlantFormEvent.PhotoOperationFailed)
            }
        }
    }

    fun deleteUploadedPhoto(photoId: String) {
        if (!_state.value.isOwner) return
        viewModelScope.launch {
            when (
                photoRepository.deleteUploadedPhoto(
                    PhotoOwnerType.PLANT,
                    requireNotNull(plantId),
                    photoId
                )
            ) {
                is AppResult.Success -> {
                    refreshPlant()
                    eventChannel.send(PlantFormEvent.PhotoDeleted)
                }
                is AppResult.Failure -> eventChannel.send(PlantFormEvent.PhotoOperationFailed)
            }
        }
    }

    fun retryPhotoUploads() {
        if (!_state.value.isOwner) return
        val id = plantId ?: return
        viewModelScope.launch {
            photoRepository.retryFailed(PhotoOwnerType.PLANT, id)
        }
    }

    fun validate() {
        val current = _state.value
        val type = resolvedType(current)
        _state.update {
            it.copy(
                nameError = PlantFormValidator.validateName(current.name),
                typeError = PlantFormValidator.validateType(type),
                ageError = PlantFormValidator.validateAge(
                    current.age,
                    isEditing,
                    originalPlant?.age
                ),
                descriptionError = PlantFormValidator.validateDescription(current.description)
            )
        }
    }

    fun save(addAnother: Boolean = false) {
        validate()
        val current = _state.value
        if (!current.isOwner || !current.canSave) return
        if (current.isSaving) return

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, formError = false) }
            if (isEditing) {
                val update = buildUpdate(current)
                if (!update.hasChanges()) {
                    _state.update { it.copy(isSaving = false) }
                    eventChannel.send(PlantFormEvent.Saved(PlantResultKeys.UPDATED))
                    return@launch
                }
                when (val result = plantRepository.updatePlant(requireNotNull(plantId), update)) {
                    is AppResult.Success -> {
                        _state.update { it.copy(isSaving = false) }
                        cropRepository.refreshCrop(cropId)
                        eventChannel.send(PlantFormEvent.Saved(PlantResultKeys.UPDATED))
                    }
                    is AppResult.Failure -> {
                        _state.update { it.copy(isSaving = false) }
                        handleFailure(result.error)
                    }
                }
            } else {
                when (
                    val result = plantRepository.addPlant(
                        cropId,
                        CropPlantInput(
                            name = current.name.trim(),
                            type = resolvedType(current).trim(),
                            description = current.description.trim().takeIf(String::isNotEmpty),
                            age = current.age.toIntOrNull(),
                            speciesId = species?.speciesId
                        )
                    )
                ) {
                    is AppResult.Success -> {
                        val createdId = result.data.createdPlantId
                        if (createdId != null && current.selectedPhotoPaths.isNotEmpty()) {
                            photoRepository.enqueueUploads(
                                PhotoOwnerType.PLANT,
                                createdId,
                                current.selectedPhotoPaths.map(::File)
                            )
                            savedStateHandle[STATE_PHOTO_PATHS] = arrayListOf<String>()
                            _state.update { it.copy(selectedPhotoPaths = emptyList()) }
                        }
                        cropRepository.refreshCrop(cropId)
                        plantRepository.refreshCropPlants(cropId, page = 1, limit = PAGE_SIZE)
                        when {
                            createdId == null -> {
                                _state.update { it.copy(isSaving = false) }
                                eventChannel.send(
                                    PlantFormEvent.Saved(PlantResultKeys.ADDED_MISSING_ID)
                                )
                            }
                            addAnother -> {
                                originalPlant = null
                                species = null
                                _state.value = PlantFormUiState(isOwner = current.isOwner)
                                eventChannel.send(PlantFormEvent.AddedAnother)
                            }
                            else -> eventChannel.send(PlantFormEvent.Saved(PlantResultKeys.ADDED))
                        }
                    }
                    is AppResult.Failure -> {
                        _state.update { it.copy(isSaving = false) }
                        handleFailure(result.error)
                    }
                }
            }
        }
    }

    private fun buildUpdate(current: PlantFormUiState): PlantUpdate {
        val original = requireNotNull(originalPlant) {
            "Plant details must load before editing."
        }
        val type = resolvedType(current).trim()
        val normalizedDescription = current.description.trim()
        val originalDescription = original.description.orEmpty()
        val description = when {
            normalizedDescription == originalDescription -> FieldUpdate.Unchanged
            normalizedDescription.isEmpty() && originalDescription.isNotEmpty() ->
                FieldUpdate.Clear
            else -> FieldUpdate.Set(normalizedDescription)
        }
        val selectedSpeciesId = species?.speciesId
        val speciesUpdate = when {
            selectedSpeciesId == original.speciesId -> FieldUpdate.Unchanged
            selectedSpeciesId == null -> FieldUpdate.Clear
            else -> FieldUpdate.Set(selectedSpeciesId)
        }
        return PlantUpdate(
            name = current.name.trim().takeIf { it != original.name },
            type = type.takeIf { it != original.type },
            description = description,
            age = current.age.toIntOrNull().takeIf { it != original.age },
            speciesId = speciesUpdate
        )
    }

    private suspend fun handleFailure(error: AppError) {
        when (error) {
            is AppError.Api -> when {
                error.status == 403 && error.code == "FORBIDDEN" ->
                    eventChannel.send(PlantFormEvent.Forbidden)
                error.status == 404 && error.code == "NOT_FOUND" ->
                    eventChannel.send(PlantFormEvent.NotFound)
                error.status == 400 && error.code == "VALIDATION_ERROR" &&
                    error.details.isNotEmpty() -> {
                    val fields = error.details.map { it.field.substringAfterLast('.') }.toSet()
                    _state.update {
                        it.copy(
                            nameError = if ("name" in fields) "server_invalid" else it.nameError,
                            typeError = if ("type" in fields) "server_invalid" else it.typeError,
                            ageError = if ("age" in fields) "server_invalid" else it.ageError,
                            descriptionError = if ("description" in fields) {
                                "server_invalid"
                            } else {
                                it.descriptionError
                            }
                        )
                    }
                    eventChannel.send(PlantFormEvent.ValidationFailed)
                }
                else -> eventChannel.send(PlantFormEvent.GenericFailure)
            }
            AppError.Network, is AppError.Unexpected ->
                eventChannel.send(PlantFormEvent.GenericFailure)
        }
    }

    private fun refreshPlant() {
        val id = plantId ?: return
        viewModelScope.launch {
            when (val result = plantRepository.refreshPlant(id)) {
                is AppResult.Success -> applyPlant(result.data)
                is AppResult.Failure -> {
                    val hasCache = originalPlant != null
                    _state.update { it.copy(isLoading = false, formError = !hasCache) }
                    if (hasCache) eventChannel.send(PlantFormEvent.RefreshFailed)
                    else handleFailure(result.error)
                }
            }
        }
    }

    private fun applyPlant(plant: CropPlant) {
        _state.update { it.copy(photos = plant.photos) }
        val previous = originalPlant
        val current = _state.value
        val isPristine = if (previous == null) {
            current.name.isEmpty() && current.typeCategory.isEmpty() &&
                current.otherType.isEmpty() && current.age.isEmpty() &&
                current.description.isEmpty() && current.selectedSpecies == null
        } else {
            current.name == previous.name &&
                current.typeCategory == (previous.type.takeIf { it in SUPPORTED_TYPES } ?: OTHER_TYPE) &&
                current.otherType == (if (previous.type in SUPPORTED_TYPES) "" else previous.type) &&
                current.age == previous.age?.toString().orEmpty() &&
                current.description == previous.description.orEmpty() &&
                current.selectedSpecies?.speciesId == previous.speciesId &&
                current.selectedPhotoPaths.isEmpty()
        }
        if (!isPristine) return

        originalPlant = plant
        species = plant.speciesId?.let {
            PickedSpecies(
                it,
                plant.speciesCommonName.orEmpty(),
                plant.speciesScientificName.orEmpty()
            )
        }
        val category = plant.type.takeIf { it in SUPPORTED_TYPES } ?: OTHER_TYPE
        _state.update {
            it.copy(
                name = plant.name,
                typeCategory = category,
                otherType = if (category == OTHER_TYPE) plant.type else "",
                age = plant.age?.toString().orEmpty(),
                description = plant.description.orEmpty(),
                selectedSpecies = species,
                photos = plant.photos,
                originalAge = plant.age,
                isLoading = false
            )
        }
    }

    private fun resolvedType(current: PlantFormUiState): String =
        if (current.typeCategory == OTHER_TYPE) current.otherType else current.typeCategory

    private suspend fun discardPreparedFiles(files: List<File>) {
        files.forEach { file ->
            try {
                PhotoFileStore.delete(file.absolutePath)
            } catch (_: IOException) {
                eventChannel.send(PlantFormEvent.PhotoOperationFailed)
            }
        }
    }

    override fun onCleared() {
        if (!isEditing) {
            _state.value.selectedPhotoPaths.forEach { path ->
                try {
                    PhotoFileStore.delete(path)
                } catch (exception: java.io.IOException) {
                    Log.e(TAG, "A staged photo could not be removed.", exception)
                }
            }
        }
        super.onCleared()
    }

    private fun PlantUpdate.hasChanges(): Boolean =
        name != null || type != null || description !is FieldUpdate.Unchanged ||
            age != null || speciesId !is FieldUpdate.Unchanged

    data class PlantFormUiState(
        val name: String = "",
        val typeCategory: String = "",
        val otherType: String = "",
        val age: String = "",
        val description: String = "",
        val selectedSpecies: PickedSpecies? = null,
        val photos: List<Photo> = emptyList(),
        val pendingUploads: List<PendingUpload> = emptyList(),
        val selectedPhotoPaths: List<String> = emptyList(),
        val isEditing: Boolean = false,
        val originalAge: Int? = null,
        val isLoading: Boolean = false,
        val isSaving: Boolean = false,
        val isOwner: Boolean = false,
        val formError: Boolean = false,
        val nameError: String? = null,
        val typeError: String? = null,
        val ageError: String? = null,
        val descriptionError: String? = null
    ) {
        val canSave: Boolean
            get() = PlantFormValidator.validateName(name) == null &&
                PlantFormValidator.validateType(
                    if (typeCategory == OTHER_TYPE) otherType else typeCategory
                ) == null &&
                PlantFormValidator.validateAge(age, isEditing, originalAge) == null &&
                PlantFormValidator.validateDescription(description) == null
    }

    sealed interface PlantFormEvent {
        data class Saved(val result: String) : PlantFormEvent
        data object AddedAnother : PlantFormEvent
        data object RefreshFailed : PlantFormEvent
        data object Forbidden : PlantFormEvent
        data object NotFound : PlantFormEvent
        data object ValidationFailed : PlantFormEvent
        data object GenericFailure : PlantFormEvent
        data object PhotoLimitReached : PlantFormEvent
        data object PhotoDeleted : PlantFormEvent
        data object PhotoOperationFailed : PlantFormEvent
    }

    private companion object {
        const val CROP_ID_KEY = "cropId"
        const val PLANT_ID_KEY = "plantId"
        const val STATE_PHOTO_PATHS = "plant_form_photo_paths"
        const val TAG = "PlantFormViewModel"
        const val OTHER_TYPE = "Other"
        val SUPPORTED_TYPES = setOf("Herbal", "Tuber", "Grain")
        const val PAGE_SIZE = 20
    }
}
