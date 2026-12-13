package com.example.agroclima.ui.plant

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentPlantFormBinding
import com.example.agroclima.domain.model.PickedSpecies
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.photos.PhotoPickerController
import com.example.agroclima.ui.photos.PhotoPickerItem
import com.example.agroclima.ui.photos.PhotoPickerKind
import com.example.agroclima.ui.species.SpeciesSearchResultKeys
import com.example.agroclima.data.media.PhotoPreparationError
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PendingUpload
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class PlantFormFragment : Fragment(R.layout.fragment_plant_form) {
    private var _binding: FragmentPlantFormBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var lastFailedUploadIds = emptySet<String>()
    private val viewModel: PlantFormViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            PlantFormViewModel(
                savedState,
                container.plantManagementRepository,
                container.cropRepository,
                container.photoRepository
            )
        }
    }
    private var photoPickerController: PhotoPickerController? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        photoPickerController =
            PhotoPickerController(this, viewModel::addPhotos, ::showPhotoPreparationError)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlantFormBinding.bind(view)
        setupForm()
        observeSpeciesResult()
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun setupForm() = with(binding) {
        plantTypeDropdown.setAdapter(
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_list_item_1,
                listOf(
                    getString(R.string.plant_type_herbal),
                    getString(R.string.plant_type_tuber),
                    getString(R.string.plant_type_grain),
                    getString(R.string.plant_type_other)
                )
            )
        )
        plantTypeDropdown.setOnItemClickListener { _, _, position, _ ->
            val type = listOf("Herbal", "Tuber", "Grain", OTHER_TYPE)[position]
            viewModel.onTypeCategoryChanged(type)
        }
        plantNameInput.doAfterTextChanged { viewModel.onNameChanged(it?.toString().orEmpty()) }
        plantOtherTypeInput.doAfterTextChanged {
            viewModel.onOtherTypeChanged(it?.toString().orEmpty())
        }
        plantAgeInput.doAfterTextChanged { viewModel.onAgeChanged(it?.toString().orEmpty()) }
        plantDescriptionInput.doAfterTextChanged {
            viewModel.onDescriptionChanged(it?.toString().orEmpty())
        }
        photoPickerRow.onAddPhoto = {
            val state = viewModel.state.value
            photoPickerController?.showSourceDialog(
                PhotoLimits.MAX_PER_OWNER - photoCount(state)
            )
        }
        photoPickerRow.onRemovePhoto = ::removePhoto
        photoPickerRow.onRetryUploads = viewModel::retryPhotoUploads
        plantNameInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validate()
        }
        plantTypeDropdown.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validate()
        }
        plantOtherTypeInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validate()
        }
        plantAgeInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validate()
        }
        plantDescriptionInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validate()
        }
        plantSearchSpecies.setOnClickListener {
            findNavController().navigate(R.id.action_global_species_search)
        }
        plantClearSpecies.setOnClickListener { viewModel.clearSpecies() }
        plantSaveButton.setOnClickListener { viewModel.save() }
        plantSaveAnotherButton.setOnClickListener { viewModel.save(addAnother = true) }
    }

    private fun observeSpeciesResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<PickedSpecies?>(SpeciesSearchResultKeys.PICKED_SPECIES, null)
                .collect { species ->
                    if (species != null) {
                        viewModel.onSpeciesSelected(species)
                        handle.remove<PickedSpecies>(SpeciesSearchResultKeys.PICKED_SPECIES)
                    }
                }
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }
    }

    private fun render(state: PlantFormViewModel.PlantFormUiState) = with(binding) {
        requireActivity().findViewById<com.google.android.material.appbar.MaterialToolbar>(
            R.id.toolbar
        ).title = getString(
            if (viewModel.isEditing) R.string.plant_edit_title else R.string.plant_add_title
        )
        if (state.name != plantNameInput.text?.toString()) {
            plantNameInput.setText(state.name)
        }
        val typeLabel = when (state.typeCategory) {
            "Herbal" -> R.string.plant_type_herbal
            "Tuber" -> R.string.plant_type_tuber
            "Grain" -> R.string.plant_type_grain
            OTHER_TYPE -> R.string.plant_type_other
            else -> null
        }
        if (typeLabel != null && plantTypeDropdown.text.toString() != getString(typeLabel)) {
            plantTypeDropdown.setText(getString(typeLabel), false)
        }
        if (state.otherType != plantOtherTypeInput.text?.toString()) {
            plantOtherTypeInput.setText(state.otherType)
        }
        if (state.age != plantAgeInput.text?.toString()) plantAgeInput.setText(state.age)
        if (state.description != plantDescriptionInput.text?.toString()) {
            plantDescriptionInput.setText(state.description)
        }
        plantOtherTypeLayout.visibility =
            if (state.typeCategory == OTHER_TYPE) View.VISIBLE else View.GONE
        plantSelectedSpecies.visibility =
            if (state.selectedSpecies == null) View.GONE else View.VISIBLE
        plantSelectedSpecies.text = state.selectedSpecies?.let {
            getString(R.string.species_selected, it.commonName, it.scientificName)
        }
        plantClearSpecies.visibility =
            if (state.selectedSpecies == null) View.GONE else View.VISIBLE
        plantNameLayout.error = fieldError(state.nameError, FIELD_NAME)
        plantTypeLayout.error = fieldError(state.typeError, FIELD_TYPE)
        plantOtherTypeLayout.error = if (state.typeCategory == OTHER_TYPE) {
            fieldError(state.typeError, FIELD_TYPE)
        } else {
            null
        }
        plantAgeLayout.error = fieldError(state.ageError, FIELD_AGE)
        plantDescriptionLayout.error = fieldError(state.descriptionError, FIELD_DESCRIPTION)
        val photoItems = buildList {
            state.photos.forEach { photo ->
                add(PhotoPickerItem(photo.id, photo.url, false, PhotoPickerKind.REMOTE))
            }
            state.pendingUploads.forEach { upload ->
                add(
                    PhotoPickerItem(
                        upload.id,
                        upload.filePath,
                        true,
                        PhotoPickerKind.PENDING,
                        upload.status == PendingUploadStatus.FAILED
                    )
                )
            }
            state.selectedPhotoPaths.forEach { path ->
                add(PhotoPickerItem(path, path, true, PhotoPickerKind.SELECTED))
            }
        }
        photoPickerRow.placeholderResource = R.drawable.ic_plant
        photoPickerRow.render(
            photoItems,
            canAdd = state.isOwner && !state.isLoading &&
                photoCount(state) < PhotoLimits.MAX_PER_OWNER,
            hasFailedUploads = state.pendingUploads.any {
                it.status == PendingUploadStatus.FAILED
            }
        )
        plantSaveButton.isEnabled = state.canSave && state.isOwner && !state.isSaving
        plantSaveAnotherButton.isEnabled =
            state.canSave && state.isOwner && !state.isSaving && !viewModel.isEditing
        plantSaveAnotherButton.visibility =
            if (viewModel.isEditing) View.GONE else View.VISIBLE
        plantFormProgress.visibility =
            if (state.isLoading || state.isSaving) View.VISIBLE else View.GONE
        showUploadFailure(state.pendingUploads)
        if (!state.isOwner && !state.isLoading) {
            plantSaveButton.isEnabled = false
            plantSaveAnotherButton.isEnabled = false
        }
    }

    private fun fieldError(code: String?, field: String): String? = when {
        code == null -> null
        code == "server_invalid" && field == FIELD_AGE -> getString(R.string.plant_age_error)
        code == "server_invalid" -> getString(R.string.plant_form_error)
        code == "required" && field == FIELD_NAME -> getString(R.string.plant_name_required)
        code == "too_long" && field == FIELD_NAME -> getString(R.string.plant_name_too_long)
        code == "required" && field == FIELD_TYPE -> getString(R.string.plant_type_required)
        code == "too_long" && field == FIELD_TYPE -> getString(R.string.plant_type_too_long)
        code == "too_long" && field == FIELD_DESCRIPTION ->
            getString(R.string.plant_description_too_long)
        field == FIELD_AGE -> getString(R.string.plant_age_error)
        field == FIELD_TYPE -> getString(R.string.plant_type_error)
        else -> getString(R.string.plant_form_error)
    }

    private fun handleEvent(event: PlantFormViewModel.PlantFormEvent) {
        when (event) {
            is PlantFormViewModel.PlantFormEvent.Saved -> {
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    PlantResultKeys.RESULT,
                    event.result
                )
                findNavController().popBackStack()
            }
            PlantFormViewModel.PlantFormEvent.AddedAnother -> {
                Snackbar.make(binding.root, R.string.plant_added, Snackbar.LENGTH_LONG).show()
            }
            PlantFormViewModel.PlantFormEvent.RefreshFailed ->
                Snackbar.make(binding.root, R.string.msg_refresh_failed_cached, Snackbar.LENGTH_LONG)
                    .show()
            PlantFormViewModel.PlantFormEvent.ValidationFailed -> Unit
            PlantFormViewModel.PlantFormEvent.Forbidden ->
                showError(R.string.error_forbidden, close = true)
            PlantFormViewModel.PlantFormEvent.NotFound ->
                showError(R.string.error_not_found, close = true)
            PlantFormViewModel.PlantFormEvent.GenericFailure ->
                showError(R.string.plant_form_error, close = false)
            PlantFormViewModel.PlantFormEvent.PhotoLimitReached ->
                Snackbar.make(binding.root, R.string.photo_error_limit, Snackbar.LENGTH_LONG).show()
            PlantFormViewModel.PlantFormEvent.PhotoDeleted ->
                Snackbar.make(binding.root, R.string.photo_deleted, Snackbar.LENGTH_LONG).show()
            PlantFormViewModel.PlantFormEvent.PhotoOperationFailed ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun photoCount(state: PlantFormViewModel.PlantFormUiState): Int =
        state.photos.size + state.pendingUploads.size + state.selectedPhotoPaths.size

    private fun removePhoto(item: PhotoPickerItem) {
        when (item.kind) {
            PhotoPickerKind.REMOTE -> MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.photo_dialog_delete_title)
                .setMessage(R.string.photo_dialog_delete_body)
                .setNegativeButton(R.string.common_cancel, null)
                .setPositiveButton(R.string.common_delete) { _, _ ->
                    viewModel.deleteUploadedPhoto(item.id)
                }
                .show()
            PhotoPickerKind.PENDING -> viewModel.removePendingPhoto(item.id)
            PhotoPickerKind.SELECTED -> viewModel.removeSelectedPhoto(item.image)
        }
    }

    private fun showUploadFailure(uploads: List<PendingUpload>) {
        val failedIds = uploads.filter { it.status == PendingUploadStatus.FAILED }
            .mapTo(mutableSetOf()) { it.id }
        if (failedIds.any { it !in lastFailedUploadIds }) {
            Snackbar.make(binding.root, R.string.photo_upload_failed, Snackbar.LENGTH_INDEFINITE)
                .setAction(R.string.common_retry) { viewModel.retryPhotoUploads() }
                .show()
        }
        lastFailedUploadIds = failedIds
    }

    private fun showPhotoPreparationError(error: PhotoPreparationError?) {
        val message = when (error) {
            PhotoPreparationError.UNSUPPORTED_TYPE -> R.string.photo_error_type
            PhotoPreparationError.INVALID_IMAGE -> R.string.photo_error_invalid
            PhotoPreparationError.TOO_LARGE -> R.string.photo_error_too_large
            PhotoPreparationError.LIMIT_REACHED -> R.string.photo_error_limit
            null -> R.string.photo_error_prepare
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun showError(message: Int, close: Boolean) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(message)
            .setPositiveButton(R.string.common_accept) { _, _ ->
                if (close) findNavController().popBackStack()
            }
            .show()
    }

    private companion object {
        const val OTHER_TYPE = "Other"
        const val FIELD_NAME = "name"
        const val FIELD_TYPE = "type"
        const val FIELD_AGE = "age"
        const val FIELD_DESCRIPTION = "description"
    }
}
