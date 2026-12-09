package com.example.agroclima.ui.crop

import android.os.Bundle
import android.view.View
import android.widget.RadioGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.databinding.DialogCropSortBinding
import com.example.agroclima.databinding.FragmentCropListBinding
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropSort
import com.example.agroclima.domain.model.Health
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CropListFragment : Fragment(R.layout.fragment_crop_list) {
    private var _binding: FragmentCropListBinding? = null
    private val binding get() = requireNotNull(_binding)
    private var renderingState = false
    private val viewModel: CropListViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            CropListViewModel(savedState, container.cropRepository)
        }
    }
    private val adapter by lazy {
        CropListAdapter(
            onCropClick = { crop ->
                findNavController().navigate(
                    CropListFragmentDirections.actionCropsToCropDetails(
                        crop.id,
                        INITIAL_TAB_PLANTS,
                        false
                    )
                )
            },
            onContinueDraft = ::continueDraft,
            onDeleteDraft = ::confirmDeleteDraft
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCropListBinding.bind(view)
        setupList()
        setupSearch()
        setupFilters()
        setupActions()
        observeState()
        observeNavigationResults()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun setupList() = with(binding) {
        cropsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        cropsRecyclerView.adapter = adapter
        cropsRecyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val position = (recyclerView.layoutManager as LinearLayoutManager)
                    .findLastVisibleItemPosition()
                viewModel.loadMore(position)
            }
        })
    }

    private fun setupSearch() = with(binding) {
        cropsSearchInput.doAfterTextChanged { editable ->
            if (!renderingState) viewModel.onSearchChanged(editable?.toString().orEmpty())
        }
        cropsSwipeRefresh.setOnRefreshListener { viewModel.refresh() }
    }

    private fun setupFilters() = with(binding) {
        cropsFilterGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (renderingState) return@setOnCheckedStateChangeListener
            when (checkedIds.firstOrNull()) {
                R.id.crops_chip_all -> {
                    viewModel.selectDrafts(false)
                    viewModel.selectHealth(null)
                }
                R.id.crops_chip_healthy -> selectHealth(Health.Healthy)
                R.id.crops_chip_monitoring -> selectHealth(Health.Monitoring)
                R.id.crops_chip_warning -> selectHealth(Health.Warning)
                R.id.crops_chip_emergency -> selectHealth(Health.Emergency)
                R.id.crops_chip_drafts -> viewModel.selectDrafts(true)
                else -> Unit
            }
        }
    }

    private fun setupActions() = with(binding) {
        cropsSortButton.setOnClickListener { showSortOptions() }
        cropsFab.setOnClickListener {
            findNavController().navigate(
                CropListFragmentDirections.actionCropsToCropForm(null, null)
            )
        }
        cropsEmptyAction.setOnClickListener {
            findNavController().navigate(
                CropListFragmentDirections.actionCropsToCropForm(null, null)
            )
        }
        cropsRetryButton.setOnClickListener { viewModel.refresh() }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { viewModel.events.collect(::handleEvent) }
            }
        }
    }

    private fun observeNavigationResults() {
        val handle = findNavController().currentBackStackEntry?.savedStateHandle ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    handle.getStateFlow<String?>(CropFormResultKeys.RESULT, null)
                        .collect { result ->
                            val message = when (result) {
                                CropFormResultKeys.DRAFT_SAVED -> R.string.draft_saved
                                else -> null
                            }
                            if (message != null) {
                                handle.remove<String>(CropFormResultKeys.RESULT)
                                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
                            }
                        }
                }
                launch {
                    handle.getStateFlow<String?>(CropResultKeys.RESULT, null)
                        .collect { result ->
                            if (result == CropResultKeys.DELETED) {
                                handle.remove<String>(CropResultKeys.RESULT)
                                Snackbar.make(
                                    binding.root,
                                    R.string.crop_deleted,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            }
                        }
                }
            }
        }
    }

    private fun render(state: CropListViewModel.CropListUiState) = with(binding) {
        renderingState = true
        if (cropsSearchInput.text?.toString() != state.query) {
            cropsSearchInput.setText(state.query)
        }
        cropsChipDrafts.text = getString(R.string.crops_chip_drafts, state.drafts.size)
        cropsSwipeRefresh.isRefreshing = state.isRefreshing
        cropsLoadingMore.visibility = if (state.isLoadingMore) View.VISIBLE else View.GONE
        cropsFab.visibility = View.VISIBLE
        cropsFilterGroup.check(
            when {
                state.draftsSelected -> R.id.crops_chip_drafts
                state.health == Health.Healthy.name -> R.id.crops_chip_healthy
                state.health == Health.Monitoring.name -> R.id.crops_chip_monitoring
                state.health == Health.Warning.name -> R.id.crops_chip_warning
                state.health == Health.Emergency.name -> R.id.crops_chip_emergency
                else -> R.id.crops_chip_all
            }
        )
        val items = if (state.draftsSelected) {
            state.drafts.map(CropListItem::Draft)
        } else {
            state.crops.map(CropListItem::Crop)
        }
        adapter.submitList(items)

        val hasItems = items.isNotEmpty()
        cropsRecyclerView.visibility = if (hasItems) View.VISIBLE else View.GONE
        cropsEmptyGroup.visibility =
            if (hasItems || state.isRefreshing || state.error) View.GONE else View.VISIBLE
        cropsLoading.visibility =
            if (!hasItems && state.isRefreshing) View.VISIBLE else View.GONE
        cropsErrorGroup.visibility = if (!hasItems && state.error) View.VISIBLE else View.GONE

        if (!hasItems && !state.error && !state.isRefreshing) {
            val isDrafts = state.draftsSelected
            val hasQuery = state.query.isNotBlank()
            cropsEmptyMessage.setText(
                when {
                    isDrafts -> R.string.crops_no_drafts
                    hasQuery || state.health != null -> R.string.crops_no_results
                    else -> R.string.crops_empty
                }
            )
            cropsEmptyAction.visibility =
                if (!isDrafts && !hasQuery && state.health == null) View.VISIBLE else View.GONE
        }
        renderingState = false
    }

    private fun handleEvent(event: CropListViewModel.CropListEvent) {
        val message = when (event) {
            CropListViewModel.CropListEvent.RefreshFailed -> R.string.crops_refresh_failed
            CropListViewModel.CropListEvent.DraftDeleted -> R.string.draft_deleted
            CropListViewModel.CropListEvent.DraftDeleteFailed -> R.string.error_generic
        }
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    private fun selectHealth(health: Health) {
        viewModel.selectDrafts(false)
        viewModel.selectHealth(health.name)
    }

    private fun showSortOptions() {
        val sortBinding = DialogCropSortBinding.inflate(layoutInflater)
        val dialog = BottomSheetDialog(requireContext())
        val selected = when (viewModel.state.value.sort) {
            CropSort.LAST_UPDATED -> R.id.crop_sort_last_updated
            CropSort.NAME_A_TO_Z -> R.id.crop_sort_name_az
            CropSort.NAME_Z_TO_A -> R.id.crop_sort_name_za
            CropSort.NEWEST -> R.id.crop_sort_newest
            CropSort.OLDEST -> R.id.crop_sort_oldest
        }
        sortBinding.cropSortGroup.check(selected)
        sortBinding.cropSortGroup.setOnCheckedChangeListener { _: RadioGroup, checkedId: Int ->
            val sort = when (checkedId) {
                R.id.crop_sort_name_az -> CropSort.NAME_A_TO_Z
                R.id.crop_sort_name_za -> CropSort.NAME_Z_TO_A
                R.id.crop_sort_newest -> CropSort.NEWEST
                R.id.crop_sort_oldest -> CropSort.OLDEST
                else -> CropSort.LAST_UPDATED
            }
            viewModel.selectDrafts(false)
            viewModel.selectSort(sort)
            dialog.dismiss()
        }
        dialog.setContentView(sortBinding.root)
        dialog.show()
    }

    private fun continueDraft(draft: CropDraft) {
        findNavController().navigate(
            CropListFragmentDirections.actionCropsToCropForm(null, draft.id)
        )
    }

    private fun confirmDeleteDraft(draft: CropDraft) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.draft_delete_title)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_delete) { _, _ ->
                viewModel.deleteDraft(draft.id)
            }
            .show()
    }

    private companion object {
        const val INITIAL_TAB_PLANTS = "PLANTS"
    }
}
