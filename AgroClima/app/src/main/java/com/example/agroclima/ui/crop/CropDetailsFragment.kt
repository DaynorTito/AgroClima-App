package com.example.agroclima.ui.crop

import android.os.Bundle
import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.content.DialogInterface
import androidx.core.content.ContextCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentCropDetailsBinding
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.photos.PhotoPickerController
import com.example.agroclima.ui.photos.PhotoPickerItem
import com.example.agroclima.ui.photos.PhotoPickerKind
import com.example.agroclima.data.media.PhotoPreparationError
import com.example.agroclima.domain.model.PhotoLimits
import com.example.agroclima.domain.model.PendingUploadStatus
import com.example.agroclima.domain.model.PendingUpload
import com.example.agroclima.ui.photos.PhotoCarousel
import com.example.agroclima.ui.photos.PhotoCarouselItem
import com.example.agroclima.ui.plant.PlantResultKeys
import com.example.agroclima.ui.plant.PlantsTabFragment
import com.example.agroclima.ui.alerts.AlertListFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class CropDetailsFragment : Fragment(R.layout.fragment_crop_details) {
    private var _binding: FragmentCropDetailsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var lastFailedUploadIds = emptySet<String>()
    private val viewModel: CropDetailsViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            CropDetailsViewModel(
                savedState,
                container.cropRepository,
                container.photoRepository
            )
        }
    }
    private var photoCarousel: PhotoCarousel? = null
    private var photoPickerController: PhotoPickerController? = null
    private var tabPageCallback: ViewPager2.OnPageChangeCallback? = null
    private var tabsMediator: TabLayoutMediator? = null

    private val menuProvider = object : MenuProvider {
        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menu.clear()
            if (viewModel.state.value.crop?.role == CropRole.OWNER) {
                menuInflater.inflate(R.menu.menu_crop_details, menu)
            }
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean =
            when (menuItem.itemId) {
                R.id.action_edit_crop -> {
                    val crop = viewModel.state.value.crop ?: return false
                    findNavController().navigate(
                        CropDetailsFragmentDirections.actionCropDetailsToCropForm(
                            crop.id,
                            null
                        )
                    )
                    true
                }
                R.id.action_delete_crop -> {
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
        _binding = FragmentCropDetailsBinding.bind(view)
        setupTabs()
        setupPhotoPager()
        binding.cropPhotoAdd.setOnClickListener {
            val state = viewModel.state.value
            photoPickerController?.showSourceDialog(
                PhotoLimits.MAX_PER_OWNER -
                    (state.crop?.photos.orEmpty().size + state.pendingUploads.size)
            )
        }
        binding.cropPhotoPendingRow.onRemovePhoto = ::removePendingPhoto
        binding.cropPhotoPendingRow.onRetryUploads = viewModel::retryPhotoUploads
        binding.cropDetailsRefresh.setOnRefreshListener {
            viewModel.refresh()
            refreshSelectedTab()
        }
        requireActivity().addMenuProvider(menuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)
        observeEditResult()
        observePlantResult()
        observeState()
    }

    override fun onDestroyView() {
        photoCarousel?.clear()
        photoCarousel = null
        tabPageCallback?.let(binding.cropTabPager::unregisterOnPageChangeCallback)
        tabPageCallback = null
        tabsMediator?.detach()
        tabsMediator = null
        _binding = null
        super.onDestroyView()
    }

    private fun setupTabs() {
        binding.cropTabPager.adapter = CropDetailsPagerAdapter(this, viewModel.cropId)
        tabsMediator = TabLayoutMediator(binding.cropTabs, binding.cropTabPager) { tab, position ->
            tab.setText(
                when (position) {
                    TAB_PLANTS -> R.string.tab_plants
                    TAB_FORECAST -> R.string.tab_forecast
                    else -> R.string.tab_advice
                }
            )
        }.also { it.attach() }
        tabPageCallback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                viewModel.selectTab(position)
            }
        }.also {
            binding.cropTabPager.registerOnPageChangeCallback(it)
        }
    }

    private fun setupPhotoPager() {
        photoCarousel = PhotoCarousel(
            binding.cropPhotoPager,
            binding.cropPhotoDots,
            binding.cropPhotoPlaceholder
        ).also { carousel ->
            carousel.setOnPhotoLongClick { photo ->
                if (!photo.isLocalFile &&
                    viewModel.state.value.crop?.role == CropRole.OWNER
                ) {
                    showPhotoDeleteConfirmation(photo.id)
                }
            }
        }
    }

    private fun observeEditResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<String?>(CropFormResultKeys.RESULT, null).collect { result ->
                if (result == CropFormResultKeys.UPDATED) {
                    handle.remove<String>(CropFormResultKeys.RESULT)
                    viewModel.refresh()
                    refreshSelectedTab()
                    Snackbar.make(
                        binding.root,
                        R.string.crop_updated,
                        Snackbar.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun observePlantResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<String?>(PlantResultKeys.RESULT, null).collect { result ->
                val message = when (result) {
                    PlantResultKeys.ADDED -> R.string.plant_added
                    PlantResultKeys.ADDED_MISSING_ID -> R.string.plant_added_missing_id
                    PlantResultKeys.DELETED -> R.string.plant_deleted
                    else -> return@collect
                }
                handle.remove<String>(PlantResultKeys.RESULT)
                viewModel.refresh()
                refreshSelectedTab()
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun refreshSelectedTab() {
        childFragmentManager.fragments
            .filterIsInstance<CropDetailsTabContent>()
            .forEach(CropDetailsTabContent::refreshTab)
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }
    }

    private fun render(state: CropDetailsViewModel.CropDetailsUiState) = with(binding) {
        showUploadFailure(state.pendingUploads)
        cropDetailsRefresh.isRefreshing = state.isRefreshing
        cropDetailsProgress.visibility =
            if (state.isLoading && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsError.visibility =
            if (state.error && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsContent.visibility = if (state.crop == null) View.GONE else View.VISIBLE
        cropDetailsRetry.visibility =
            if (state.error && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsRetry.setOnClickListener { viewModel.refresh() }
        state.crop?.let { renderCrop(it, state.pendingUploads) }
        if (cropTabPager.currentItem != state.selectedTab) {
            cropTabPager.setCurrentItem(state.selectedTab, false)
        }
        (requireActivity() as? MenuHost)?.invalidateMenu()
    }

    private fun renderCrop(crop: CropDetail, pendingUploads: List<PendingUpload>) = with(binding) {
        requireActivity().findViewById<com.google.android.material.appbar.MaterialToolbar>(
            R.id.toolbar
        ).title = crop.name
        cropHealth.text = getString(crop.health.labelResource)
        cropHealth.setChipIconResource(crop.health.iconResource)
        cropHealth.chipIconTint = ContextCompat.getColorStateList(
            requireContext(),
            crop.health.tintResource
        )
        cropRole.setText(
            if (crop.role == CropRole.OWNER) R.string.crop_role_owner
            else R.string.crop_role_member
        )
        cropLocation.text = getString(
            R.string.crop_coordinates,
            crop.locationLatitude,
            crop.locationLongitude
        )
        cropDetailUpdated.text = getString(
            R.string.crops_updated,
            DateUtils.getRelativeTimeSpanString(
                requireContext(),
                crop.lastUpdated.toEpochMilli()
            )
        )
        cropDescription.text = crop.description.orEmpty()
        cropDescription.visibility =
            if (crop.description.isNullOrBlank()) View.GONE else View.VISIBLE
        cropPhotoAdd.visibility =
            if (crop.role == CropRole.OWNER &&
                crop.photos.size + pendingUploads.size <
                PhotoLimits.MAX_PER_OWNER
            ) View.VISIBLE else View.GONE
        cropSummary.text = getString(
            R.string.crop_summary,
            crop.plantCount,
            crop.activeAlerts
        )
        cropMapPreview.render(
            PickedLocation(
                crop.locationLatitude,
                crop.locationLongitude,
                null,
                null
            )
        )
        val carouselItems = crop.photos.map { PhotoCarouselItem(it.id, it.url) } +
            pendingUploads.map { upload ->
                PhotoCarouselItem(upload.id, upload.filePath, isLocalFile = true)
            }
        photoCarousel?.render(
            carouselItems,
            R.drawable.ic_crops_outline,
            getString(R.string.crop_placeholder_description, crop.name)
        )
        val pendingItems = pendingUploads.map { upload ->
            PhotoPickerItem(
                upload.id,
                upload.filePath,
                true,
                PhotoPickerKind.PENDING,
                upload.status == PendingUploadStatus.FAILED
            )
        }
        cropPhotoPendingRow.render(
            pendingItems,
            canAdd = false,
            hasFailedUploads = pendingUploads.any {
                it.status == PendingUploadStatus.FAILED
            }
        )
        cropPhotoPendingRow.visibility =
            if (pendingItems.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun handleEvent(event: CropDetailsViewModel.CropDetailsEvent) {
        when (event) {
            CropDetailsViewModel.CropDetailsEvent.ShowCreatedPrompt -> showCreatedPrompt()
            CropDetailsViewModel.CropDetailsEvent.CropDeleted -> {
                findNavController().previousBackStackEntry?.savedStateHandle?.set(
                    CropResultKeys.RESULT,
                    CropResultKeys.DELETED
                )
                findNavController().popBackStack()
            }
            CropDetailsViewModel.CropDetailsEvent.RefreshFailed ->
                Snackbar.make(
                    binding.root,
                    R.string.crops_refresh_failed,
                    Snackbar.LENGTH_LONG
                ).show()
            CropDetailsViewModel.CropDetailsEvent.Forbidden ->
                showEntryError(R.string.crop_details_error_forbidden)
            CropDetailsViewModel.CropDetailsEvent.NotFound ->
                showEntryError(R.string.crop_details_error_not_found)
            CropDetailsViewModel.CropDetailsEvent.GenericFailure ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
            CropDetailsViewModel.CropDetailsEvent.PhotoDeleted ->
                Snackbar.make(binding.root, R.string.photo_deleted, Snackbar.LENGTH_LONG).show()
            CropDetailsViewModel.CropDetailsEvent.PhotoLimitReached ->
                Snackbar.make(binding.root, R.string.photo_error_limit, Snackbar.LENGTH_LONG).show()
            CropDetailsViewModel.CropDetailsEvent.PhotoOperationFailed ->
                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG).show()
        }
    }

    private fun showDeleteConfirmation() {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.crop_dialog_delete_title)
            .setMessage(R.string.crop_dialog_delete_body)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.crop_menu_delete) { _, _ -> viewModel.deleteCrop() }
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

    private fun showCreatedPrompt() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.crop_created_title)
            .setMessage(R.string.crop_created_body)
            .setNegativeButton(R.string.crop_created_later, null)
            .setPositiveButton(R.string.crop_created_add_plant) { _, _ ->
                findNavController().navigate(
                    CropDetailsFragmentDirections.actionCropDetailsToPlantForm(
                        viewModel.cropId,
                        null
                    )
                )
            }
            .show()
    }

    private fun showEntryError(message: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(message)
            .setPositiveButton(R.string.common_accept) { _, _ ->
                findNavController().popBackStack()
            }
            .show()
    }

    private companion object {
        const val TAB_PLANTS = 0
        const val TAB_FORECAST = 1
        const val TAB_ADVICE = 2
    }
}

private class CropDetailsPagerAdapter(
    fragment: Fragment,
    private val cropId: String
) : FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment = when (position) {
        0 -> PlantsTabFragment.newInstance(cropId)
        1 -> com.example.agroclima.ui.weather.ForecastTabFragment.newInstance(cropId)
        else -> AlertListFragment.newInstance(cropId)
    }
}

private class CropDetailsTabFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = android.widget.TextView(requireContext()).apply {
        setPadding(
            resources.getDimensionPixelSize(R.dimen.screen_horizontal_margin),
            resources.getDimensionPixelSize(R.dimen.field_spacing),
            resources.getDimensionPixelSize(R.dimen.screen_horizontal_margin),
            resources.getDimensionPixelSize(R.dimen.field_spacing)
        )
        setTextAppearance(R.style.TextAppearance_AgroClima_Body)
        text = getString(requireArguments().getInt(ARG_MESSAGE))
    }

    companion object {
        private const val ARG_MESSAGE = "message"

        fun newInstance(message: Int) = CropDetailsTabFragment().apply {
            arguments = Bundle().apply { putInt(ARG_MESSAGE, message) }
        }
    }
}
