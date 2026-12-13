package com.example.agroclima.ui.crop

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentCropFormBinding
import com.example.agroclima.domain.location.LocationPickerMode
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.photos.PhotoPickerController
import com.example.agroclima.ui.photos.PhotoPickerItem
import com.example.agroclima.ui.photos.PhotoPickerKind
import com.example.agroclima.data.media.PhotoPreparationError
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PendingUpload
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch

class CropFormFragment : Fragment(R.layout.fragment_crop_form) {
    private var _binding: FragmentCropFormBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var lastFailedUploadIds = emptySet<String>()
    private var renderingState = false
    private val viewModel: CropFormViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            CropFormViewModel(
                savedState,
                container.cropRepository,
                container.userRepository,
                container.deviceLocationProvider,
                container.forecastRepository,
                container.photoRepository
            )
        }
    }
    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions.values.any { it }) {
            viewModel.useCurrentLocation()
        } else {
            Snackbar.make(binding.root, R.string.crop_location_permission_denied, Snackbar.LENGTH_LONG)
                .show()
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
        _binding = FragmentCropFormBinding.bind(view)
        setupInputs()
        setupActions()
        observeLocationResult()
        observeState()
        installBackHandling()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun setupInputs() = with(binding) {
        cropNameInput.doAfterTextChanged {
            if (!renderingState) viewModel.onNameChanged(it?.toString().orEmpty())
        }
        cropDescriptionInput.doAfterTextChanged {
            if (!renderingState) viewModel.onDescriptionChanged(it?.toString().orEmpty())
        }
        cropNameInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validateName()
        }
        cropDescriptionInput.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) viewModel.validateDescription()
        }
    }

    private fun setupActions() = with(binding) {
        cropSaveButton.setOnClickListener { viewModel.save() }
        cropSaveDraftButton.setOnClickListener { viewModel.saveDraft() }
        cropPhotoPickerRow.onAddPhoto = {
            val state = viewModel.state.value
            photoPickerController?.showSourceDialog(
                PhotoLimits.MAX_PER_OWNER -
                    (state.photos.size + state.pendingUploads.size + state.selectedPhotoPaths.size)
            )
        }
        cropPhotoPickerRow.onRemovePhoto = ::removePhoto
        cropPhotoPickerRow.onRetryUploads = viewModel::retryPhotoUploads
        cropChooseOnMap.setOnClickListener { openLocationPicker() }
        cropMapPreview.render(null, editable = true, onEditLocation = ::openLocationPicker)
        cropUseCurrentLocation.setOnClickListener {
            if (hasLocationPermission()) {
                viewModel.useCurrentLocation()
            } else {
                locationPermissionRequest.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    private fun observeLocationResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<PickedLocation?>(PickedLocation.RESULT_KEY, null).collect { location ->
                if (location != null) {
                    viewModel.onLocationPicked(location)
                    handle.remove<PickedLocation>(PickedLocation.RESULT_KEY)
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

    private fun render(state: CropFormViewModel.CropFormUiState) = with(binding) {
        renderingState = true
        if (cropNameInput.text?.toString() != state.name) cropNameInput.setText(state.name)
        if (cropDescriptionInput.text?.toString() != state.description) {
            cropDescriptionInput.setText(state.description)
        }
        cropNameLayout.setError(state.nameError)
        cropDescriptionLayout.setError(state.descriptionError)
        cropLocationError.text = state.locationError?.let(::errorText).orEmpty()
        cropLocationError.visibility =
            if (state.locationError == null) View.GONE else View.VISIBLE
        cropLocationValue.text = state.location?.let {
            getString(R.string.location_coordinates, it.latitude, it.longitude)
        } ?: getString(R.string.location_not_selected)
        cropMapPreview.render(state.location, editable = true, onEditLocation = ::openLocationPicker)
        cropSaveButton.isEnabled = state.canSave
        cropSaveButton.setText(if (state.isEditing) R.string.common_save else R.string.crop_save)
        cropSaveDraftButton.visibility = if (state.isEditing) View.GONE else View.VISIBLE
        cropSaveDraftButton.isEnabled = state.canSaveDraft
        cropUseCurrentLocation.isEnabled = !state.isFindingLocation
        cropFormProgress.visibility =
            if (state.isLoading || state.isSaving || state.isSavingDraft) View.VISIBLE
            else View.GONE
        showUploadFailure(state.pendingUploads)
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
        cropPhotoPickerRow.placeholderResource = R.drawable.ic_crops_outline
        cropPhotoPickerRow.visibility = if (state.draftId != null) View.GONE else View.VISIBLE
        cropPhotoPickerRow.render(
            photoItems,
            canAdd = state.isOwner && !state.isLoading && state.draftId == null &&
                photoItems.size < PhotoLimits.MAX_PER_OWNER,
            hasFailedUploads = state.pendingUploads.any {
                it.status == PendingUploadStatus.FAILED
            }
        )
        requireActivity().findViewById<com.google.android.material.appbar.MaterialToolbar>(
            R.id.toolbar
        ).title = getString(if (state.isEditing) R.string.crop_edit_title else R.string.crop_new_title)
        renderingState = false
    }

    private fun handleEvent(event: CropFormViewModel.CropFormEvent) {
        when (event) {
            is CropFormViewModel.CropFormEvent.Created -> {
                findNavController().navigate(
                    CropFormFragmentDirections.actionCropFormToCropDetails(
                        event.cropId,
                        INITIAL_TAB_PLANTS,
                        true
                    )
                )
            }
            CropFormViewModel.CropFormEvent.Updated -> {
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    CropFormResultKeys.RESULT,
                    CropFormResultKeys.UPDATED
                )
                findNavController().popBackStack()
            }
            CropFormViewModel.CropFormEvent.DraftSaved -> {
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    CropFormResultKeys.RESULT,
                    CropFormResultKeys.DRAFT_SAVED
                )
                findNavController().popBackStack()
            }
            CropFormViewModel.CropFormEvent.DraftCleanupFailed ->
                Snackbar.make(binding.root, R.string.crop_draft_cleanup_failed, Snackbar.LENGTH_LONG)
                    .show()
            CropFormViewModel.CropFormEvent.RefreshFailed ->
                Snackbar.make(binding.root, R.string.crop_form_refresh_failed, Snackbar.LENGTH_LONG)
                    .show()
            CropFormViewModel.CropFormEvent.LocationInvalid ->
                Snackbar.make(binding.root, R.string.crop_location_invalid, Snackbar.LENGTH_LONG)
                    .show()
            CropFormViewModel.CropFormEvent.LocationPermissionDenied ->
                Snackbar.make(binding.root, R.string.crop_location_permission_denied, Snackbar.LENGTH_LONG)
                    .show()
            CropFormViewModel.CropFormEvent.CurrentLocationUnavailable ->
                Snackbar.make(binding.root, R.string.crop_current_location_unavailable, Snackbar.LENGTH_LONG)
                    .show()
            CropFormViewModel.CropFormEvent.Forbidden -> showBlockedError(R.string.crop_details_error_forbidden)
            CropFormViewModel.CropFormEvent.NotFound -> showBlockedError(R.string.crop_details_error_not_found)
            CropFormViewModel.CropFormEvent.GenericFailure ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
            CropFormViewModel.CropFormEvent.PhotoLimitReached ->
                Snackbar.make(binding.root, R.string.photo_error_limit, Snackbar.LENGTH_LONG).show()
            CropFormViewModel.CropFormEvent.PhotoDeleted ->
                Snackbar.make(binding.root, R.string.photo_deleted, Snackbar.LENGTH_LONG).show()
            CropFormViewModel.CropFormEvent.PhotoOperationFailed ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
        }
    }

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

    private fun openLocationPicker() {
        val location = viewModel.state.value.location
        findNavController().navigate(
            CropFormFragmentDirections.actionCropFormToLocation(
                LocationPickerMode.CROP_PICK.name,
                location?.latitude?.toString(),
                location?.longitude?.toString()
            )
        )
    }

    private fun installBackHandling() {
        requireActivity().onBackPressedDispatcher.addCallback(
            viewLifecycleOwner,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (viewModel.state.value.hasUnsavedChanges) showDiscardDialog()
                    else findNavController().navigateUp()
                }
            }
        )
    }

    private fun showDiscardDialog() {
        val builder = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.crop_draft_dialog_title)
            .setMessage(R.string.crop_draft_dialog_body)
            .setNegativeButton(R.string.crop_discard) { _, _ ->
                findNavController().navigateUp()
            }
            .setPositiveButton(R.string.crop_keep_editing, null)
        if (!viewModel.state.value.isEditing) {
            builder.setNeutralButton(R.string.crop_save_draft) { _, _ -> viewModel.saveDraft() }
        }
        builder.show()
    }

    private fun showBlockedError(message: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(message)
            .setPositiveButton(R.string.common_accept) { _, _ ->
                findNavController().navigateUp()
            }
            .show()
    }

    private fun errorText(error: CropFormViewModel.CropFieldError): String =
        when (error) {
            is CropFormViewModel.CropFieldError.Resource -> getString(error.resourceId)
            is CropFormViewModel.CropFieldError.Server -> error.message
        }

    private fun TextInputLayout.setError(error: CropFormViewModel.CropFieldError?) {
        isErrorEnabled = error != null
        this.error = error?.let(::errorText)
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    private companion object {
        const val INITIAL_TAB_PLANTS = "PLANTS"
    }
}
