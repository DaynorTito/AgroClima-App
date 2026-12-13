package com.example.agroclima.ui.plant

import android.content.DialogInterface
import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentPlantDetailsBinding
import com.example.agroclima.domain.model.PickedSpecies
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.photos.PhotoPickerController
import com.example.agroclima.ui.photos.PhotoPickerItem
import com.example.agroclima.ui.photos.PhotoPickerKind
import com.example.agroclima.ui.photos.PhotoCarousel
import com.example.agroclima.ui.photos.PhotoCarouselItem
import com.example.agroclima.ui.crop.iconResource
import com.example.agroclima.ui.crop.labelResource
import com.example.agroclima.ui.crop.tintResource
import com.example.agroclima.ui.species.PlantCareViewModel
import com.example.agroclima.ui.species.SpeciesSearchResultKeys
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.example.agroclima.data.media.PhotoPreparationError
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PendingUpload
import kotlinx.coroutines.launch

class PlantDetailsFragment : Fragment(R.layout.fragment_plant_details) {
    private var _binding: FragmentPlantDetailsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var lastFailedUploadIds = emptySet<String>()
    private val viewModel: PlantDetailsViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            PlantDetailsViewModel(
                savedState,
                container.plantManagementRepository,
                container.cropRepository,
                container.speciesRepository,
                container.photoRepository
            )
        }
    }
    private val careViewModel: PlantCareViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            PlantCareViewModel(savedState, container.speciesRepository)
        }
    }
    private var photoCarousel: PhotoCarousel? = null
    private var photoPickerController: PhotoPickerController? = null

    private val menuProvider = object : MenuProvider {
        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menu.clear()
            if (viewModel.state.value.isOwner) {
                menuInflater.inflate(R.menu.menu_plant_details, menu)
            }
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
            when (menuItem.itemId) {
                R.id.action_edit_plant -> {
                    findNavController().navigate(
                        PlantDetailsFragmentDirections.actionPlantDetailsToPlantForm(
                            viewModel.cropId,
                            viewModel.plantId
                        )
                    )
                    true
                }
                R.id.action_delete_plant -> {
                    showDeleteConfirmation()
                    true
                }
                else -> false
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        photoPickerController =
            PhotoPickerController(this, viewModel::addPhotos, ::showPhotoPreparationError)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlantDetailsBinding.bind(view)
        photoCarousel = PhotoCarousel(
            binding.plantPhotoPager,
            binding.plantPhotoDots,
            binding.plantPhotoPlaceholder
        ).also { carousel ->
            carousel.setOnPhotoLongClick { photo ->
            if (viewModel.state.value.isOwner) showPhotoDeleteConfirmation(photo.id)
            }
        }
        binding.plantDetailsRetry.setOnClickListener { viewModel.refresh() }
        binding.plantPhotoAdd.setOnClickListener {
            val state = viewModel.state.value
            photoPickerController?.showSourceDialog(
                PhotoLimits.MAX_PER_OWNER -
                    (state.plant?.photos.orEmpty().size + state.pendingUploads.size)
            )
        }
        binding.plantPhotoPendingRow.onRemovePhoto = ::removePendingPhoto
        binding.plantPhotoPendingRow.onRetryUploads = viewModel::retryPhotoUploads
        binding.plantDetailSearchSpecies.setOnClickListener { openSpeciesSearch() }
        binding.plantCare.onSearchSpeciesClick = ::openSpeciesSearch
        binding.plantCare.onRetryClick = careViewModel::refresh
        requireActivity().addMenuProvider(menuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)
        observeSpeciesResult()
        observeFormResult()
        observeState()
    }

    override fun onDestroyView() {
        photoCarousel?.clear()
        photoCarousel = null
        _binding = null
        super.onDestroyView()
    }

    private fun openSpeciesSearch() {
        if (viewModel.state.value.isOwner) {
            findNavController().navigate(R.id.action_global_species_search)
        }
    }

    private fun observeSpeciesResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<PickedSpecies?>(SpeciesSearchResultKeys.PICKED_SPECIES, null)
                .collect { species ->
                    if (species != null) {
                        viewModel.linkSpecies(species.speciesId)
                        handle.remove<PickedSpecies>(SpeciesSearchResultKeys.PICKED_SPECIES)
                    }
                }
        }
    }

    private fun observeFormResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<String?>(PlantResultKeys.RESULT, null).collect { result ->
                if (result == PlantResultKeys.UPDATED) {
                    handle.remove<String>(PlantResultKeys.RESULT)
                    viewModel.refresh()
                    Snackbar.make(binding.root, R.string.plant_updated, Snackbar.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { careViewModel.state.collect(binding.plantCare::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            PlantDetailsViewModel.PlantDetailsEvent.RefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_refresh_failed_cached,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            PlantDetailsViewModel.PlantDetailsEvent.SpeciesUpdated -> {
                                careViewModel.refresh()
                                viewModel.refresh()
                            }
                            PlantDetailsViewModel.PlantDetailsEvent.Deleted -> {
                                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                                    PlantResultKeys.RESULT,
                                    PlantResultKeys.DELETED
                                )
                                findNavController().popBackStack()
                            }
                            PlantDetailsViewModel.PlantDetailsEvent.PhotoDeleted ->
                                Snackbar.make(binding.root, R.string.photo_deleted, Snackbar.LENGTH_LONG)
                                    .show()
                            PlantDetailsViewModel.PlantDetailsEvent.PhotoLimitReached ->
                                Snackbar.make(binding.root, R.string.photo_error_limit, Snackbar.LENGTH_LONG)
                                    .show()
                            PlantDetailsViewModel.PlantDetailsEvent.PhotoOperationFailed ->
                                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG)
                                    .show()
                            PlantDetailsViewModel.PlantDetailsEvent.Forbidden ->
                                showError(R.string.error_forbidden, close = true)
                            PlantDetailsViewModel.PlantDetailsEvent.NotFound ->
                                showError(R.string.error_not_found, close = true)
                            PlantDetailsViewModel.PlantDetailsEvent.GenericFailure ->
                                showError(R.string.error_generic, close = false)
                        }
                    }
                }
            }
        }
    }

    private fun render(state: PlantDetailsViewModel.PlantDetailsUiState) = with(binding) {
        showUploadFailure(state.pendingUploads)
        plantDetailsProgress.visibility =
            if (state.isLoading && state.plant == null) View.VISIBLE else View.GONE
        plantDetailsContent.visibility = if (state.plant == null) View.GONE else View.VISIBLE
        plantDetailsError.visibility =
            if (state.error && state.plant == null) View.VISIBLE else View.GONE
        plantDetailsRetry.visibility =
            if (state.error && state.plant == null) View.VISIBLE else View.GONE
        plantDetailsRetry.setOnClickListener { viewModel.refresh() }
        plantCare.setCanLinkSpecies(state.isOwner)
        state.plant?.let { plant ->
            requireActivity().findViewById<com.google.android.material.appbar.MaterialToolbar>(
                R.id.toolbar
            ).title = plant.name
            plantHealth.text = getString(plant.health.labelResource)
            plantHealth.setChipIconResource(plant.health.iconResource)
            plantHealth.chipIconTint = ContextCompat.getColorStateList(
                requireContext(),
                plant.health.tintResource
            )
            plantSummary.text = if (plant.age == null) {
                plant.type
            } else {
                getString(R.string.plant_summary, plant.type, plant.age)
            }
            val hasSpecies = !plant.speciesCommonName.isNullOrBlank()
            plantSpecies.text = if (hasSpecies) {
                getString(
                    R.string.plant_species_value,
                    plant.speciesCommonName,
                    plant.speciesScientificName.orEmpty()
                )
            } else {
                getString(R.string.plant_no_species)
            }
            plantDetailSearchSpecies.visibility =
                if (!hasSpecies && state.isOwner) View.VISIBLE else View.GONE
            plantDescription.text = plant.description.orEmpty()
            plantDescription.visibility =
                if (plant.description.isNullOrBlank()) View.GONE else View.VISIBLE
            photoCarousel?.render(
                plant.photos.map { PhotoCarouselItem(it.id, it.url) },
                R.drawable.ic_plant,
                getString(R.string.plant_photo_placeholder, plant.name)
            )
            val photoCount = plant.photos.size + state.pendingUploads.size
            plantPhotoAdd.visibility =
                if (state.isOwner && photoCount < PhotoLimits.MAX_PER_OWNER) View.VISIBLE
                else View.GONE
            plantPhotoPager.visibility = if (plant.photos.isEmpty()) View.GONE else View.VISIBLE
            plantPhotoPlaceholder.visibility =
                if (plant.photos.isEmpty()) View.VISIBLE else View.GONE
            plantPhotoDots.visibility = if (plant.photos.size > 1) View.VISIBLE else View.GONE
            val pendingItems = state.pendingUploads.map { upload ->
                PhotoPickerItem(
                    upload.id,
                    upload.filePath,
                    true,
                    PhotoPickerKind.PENDING,
                    upload.status == PendingUploadStatus.FAILED
                )
            }
            plantPhotoPendingRow.render(
                pendingItems,
                canAdd = false,
                hasFailedUploads = state.pendingUploads.any {
                    it.status == PendingUploadStatus.FAILED
                }
            )
            plantPhotoPendingRow.visibility =
                if (pendingItems.isEmpty()) View.GONE else View.VISIBLE
        }
        (requireActivity() as? MenuHost)?.invalidateMenu()
    }

    private fun showDeleteConfirmation() {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.plant_dialog_delete_title)
            .setMessage(R.string.plant_dialog_delete_body)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.plant_menu_delete) { _, _ -> viewModel.delete() }
            .create()
        dialog.setOnShowListener {
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(
                ContextCompat.getColor(requireContext(), R.color.status_emergency)
            )
        }
        dialog.show()
    }

    private fun showPhotoDeleteConfirmation(photoId: String) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.photo_dialog_delete_title)
            .setMessage(R.string.photo_dialog_delete_body)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_delete) { _, _ ->
                viewModel.deleteUploadedPhoto(photoId)
            }
            .show()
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

    private fun removePendingPhoto(item: PhotoPickerItem) {
        if (item.kind == PhotoPickerKind.PENDING) viewModel.removePendingPhoto(item.id)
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
}
