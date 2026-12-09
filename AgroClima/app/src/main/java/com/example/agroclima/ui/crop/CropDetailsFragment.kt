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
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentCropDetailsBinding
import com.example.agroclima.databinding.ItemCropPhotoBinding
import com.example.agroclima.domain.location.PickedLocation
import com.example.agroclima.domain.model.CropDetail
import com.example.agroclima.domain.model.CropPhoto
import com.example.agroclima.domain.model.CropRole
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class CropDetailsFragment : Fragment(R.layout.fragment_crop_details) {
    private var _binding: FragmentCropDetailsBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CropDetailsViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            CropDetailsViewModel(savedState, container.cropRepository)
        }
    }
    private val photoAdapter = CropPhotoAdapter()
    private var photoPageCallback: ViewPager2.OnPageChangeCallback? = null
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCropDetailsBinding.bind(view)
        setupTabs()
        setupPhotoPager()
        binding.cropDetailsRefresh.setOnRefreshListener { viewModel.refresh() }
        requireActivity().addMenuProvider(menuProvider, viewLifecycleOwner, Lifecycle.State.RESUMED)
        observeEditResult()
        observeState()
    }

    override fun onDestroyView() {
        photoPageCallback?.let(binding.cropPhotoPager::unregisterOnPageChangeCallback)
        photoPageCallback = null
        tabsMediator?.detach()
        tabsMediator = null
        _binding = null
        super.onDestroyView()
    }

    private fun setupTabs() {
        binding.cropTabPager.adapter = CropDetailsPagerAdapter(this)
        tabsMediator = TabLayoutMediator(binding.cropTabs, binding.cropTabPager) { tab, position ->
            tab.setText(
                when (position) {
                    TAB_PLANTS -> R.string.tab_plants
                    TAB_FORECAST -> R.string.tab_forecast
                    else -> R.string.tab_advice
                }
            )
        }.also { it.attach() }
        binding.cropTabPager.registerOnPageChangeCallback(
            object : ViewPager2.OnPageChangeCallback() {
                override fun onPageSelected(position: Int) {
                    viewModel.selectTab(position)
                }
            }
        )
    }

    private fun setupPhotoPager() {
        binding.cropPhotoPager.adapter = photoAdapter
        photoPageCallback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updatePhotoDots(photoAdapter.itemCount, position)
            }
        }.also(binding.cropPhotoPager::registerOnPageChangeCallback)
    }

    private fun observeEditResult() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            handle.getStateFlow<String?>(CropFormResultKeys.RESULT, null).collect { result ->
                if (result == CropFormResultKeys.UPDATED) {
                    handle.remove<String>(CropFormResultKeys.RESULT)
                    viewModel.refresh()
                    Snackbar.make(
                        binding.root,
                        R.string.crop_updated,
                        Snackbar.LENGTH_LONG
                    ).show()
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

    private fun render(state: CropDetailsViewModel.CropDetailsUiState) = with(binding) {
        cropDetailsRefresh.isRefreshing = state.isRefreshing
        cropDetailsProgress.visibility =
            if (state.isLoading && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsError.visibility =
            if (state.error && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsContent.visibility = if (state.crop == null) View.GONE else View.VISIBLE
        cropDetailsRetry.visibility =
            if (state.error && state.crop == null) View.VISIBLE else View.GONE
        cropDetailsRetry.setOnClickListener { viewModel.refresh() }
        state.crop?.let(::renderCrop)
        if (cropTabPager.currentItem != state.selectedTab) {
            cropTabPager.setCurrentItem(state.selectedTab, false)
        }
        (requireActivity() as? MenuHost)?.invalidateMenu()
    }

    private fun renderCrop(crop: CropDetail) = with(binding) {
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
        cropPhotoPlaceholder.contentDescription =
            getString(R.string.crop_placeholder_description, crop.name)
        cropDescription.text = crop.description.orEmpty()
        cropDescription.visibility =
            if (crop.description.isNullOrBlank()) View.GONE else View.VISIBLE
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
        photoAdapter.submitList(crop.photos)
        cropPhotoPager.visibility = if (crop.photos.isEmpty()) View.GONE else View.VISIBLE
        cropPhotoPlaceholder.visibility = if (crop.photos.isEmpty()) View.VISIBLE else View.GONE
        cropPhotoDots.visibility = if (crop.photos.size > 1) View.VISIBLE else View.GONE
        updatePhotoDots(crop.photos.size, cropPhotoPager.currentItem)
    }

    private fun updatePhotoDots(count: Int, selectedPosition: Int) {
        with(binding) {
            cropPhotoDots.removeAllViews()
            if (count < 2) return
            val size = resources.getDimensionPixelSize(R.dimen.crop_photo_dot_size)
            val spacing = resources.getDimensionPixelSize(R.dimen.crop_photo_dot_spacing)
            repeat(count) { index ->
                val dot = ImageView(requireContext()).apply {
                    contentDescription = null
                    setBackgroundResource(
                        if (index == selectedPosition) {
                            R.drawable.bg_crop_photo_dot_selected
                        } else {
                            R.drawable.bg_crop_photo_dot
                        }
                    )
                }
                cropPhotoDots.addView(
                    dot,
                    LinearLayout.LayoutParams(size, size).apply {
                        marginStart = spacing
                        marginEnd = spacing
                    }
                )
            }
        }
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

    private fun showCreatedPrompt() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.crop_created_title)
            .setMessage(R.string.crop_created_body)
            .setNegativeButton(R.string.crop_created_later, null)
            .setPositiveButton(R.string.crop_created_add_plant) { _, _ ->
                findNavController().navigate(
                    CropDetailsFragmentDirections.actionCropDetailsToPlantManagementPlaceholder(
                        viewModel.cropId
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
    fragment: Fragment
) : FragmentStateAdapter(fragment) {
    override fun getItemCount(): Int = 3

    override fun createFragment(position: Int): Fragment =
        CropDetailsTabFragment.newInstance(
            when (position) {
                0 -> R.string.crop_tab_pending
                1 -> R.string.crop_tab_pending
                else -> R.string.crop_tab_pending
            }
        )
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

private class CropPhotoAdapter :
    ListAdapter<CropPhoto, CropPhotoAdapter.PhotoViewHolder>(PhotoDiffCallback) {
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PhotoViewHolder =
        PhotoViewHolder(
            ItemCropPhotoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )

    override fun onBindViewHolder(holder: PhotoViewHolder, position: Int) =
        holder.bind(getItem(position))

    class PhotoViewHolder(
        private val binding: ItemCropPhotoBinding
    ) : RecyclerView.ViewHolder(binding.root) {
        fun bind(photo: CropPhoto) {
            Glide.with(binding.cropPhoto)
                .load(photo.url)
                .placeholder(R.drawable.ic_crops_outline)
                .error(R.drawable.ic_crops_outline)
                .centerCrop()
                .into(binding.cropPhoto)
            binding.cropPhoto.contentDescription =
                binding.root.context.getString(R.string.crop_photo_description)
        }
    }

    private companion object {
        val PhotoDiffCallback = object : DiffUtil.ItemCallback<CropPhoto>() {
            override fun areItemsTheSame(oldItem: CropPhoto, newItem: CropPhoto): Boolean =
                oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: CropPhoto, newItem: CropPhoto): Boolean =
                oldItem == newItem
        }
    }
}
