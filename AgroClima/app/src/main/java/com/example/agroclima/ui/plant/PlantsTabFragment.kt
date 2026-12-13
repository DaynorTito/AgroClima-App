package com.example.agroclima.ui.plant

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.agroclima.R
import com.example.agroclima.databinding.FragmentPlantsTabBinding
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.example.agroclima.ui.crop.CropDetailsFragmentDirections
import com.example.agroclima.ui.crop.CropDetailsTabContent
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class PlantsTabFragment : Fragment(R.layout.fragment_plants_tab), CropDetailsTabContent {
    private var _binding: FragmentPlantsTabBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: PlantListViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            PlantListViewModel(
                savedState,
                container.plantManagementRepository,
                container.cropRepository
            )
        }
    }
    private val adapter by lazy {
        PlantListAdapter { plant ->
            findNavController().navigate(
                CropDetailsFragmentDirections.actionCropDetailsToPlantDetails(
                    viewModel.cropId,
                    plant.id
                )
            )
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentPlantsTabBinding.bind(view)
        binding.plantsList.layoutManager = LinearLayoutManager(requireContext())
        binding.plantsList.adapter = adapter
        binding.plantsList.isNestedScrollingEnabled = true
        binding.plantsList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val lastVisible = (recyclerView.layoutManager as LinearLayoutManager)
                    .findLastVisibleItemPosition()
                viewModel.loadMore(lastVisible)
            }
        })
        binding.plantsRefresh.setOnRefreshListener { viewModel.refresh() }
        binding.plantsAdd.setOnClickListener {
            findNavController().navigate(
                CropDetailsFragmentDirections.actionCropDetailsToPlantForm(viewModel.cropId, null)
            )
        }
        binding.plantsEmptyAdd.setOnClickListener {
            findNavController().navigate(
                CropDetailsFragmentDirections.actionCropDetailsToPlantForm(viewModel.cropId, null)
            )
        }
        binding.plantsRetry.setOnClickListener { viewModel.refresh() }
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    override fun refreshTab() = viewModel.refresh()

    companion object {
        fun newInstance(cropId: String) = PlantsTabFragment().apply {
            arguments = Bundle().apply { putString(ARG_CROP_ID, cropId) }
        }

        private const val ARG_CROP_ID = "cropId"
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            PlantListViewModel.PlantListEvent.RefreshFailed ->
                                Snackbar.make(
                                    binding.root,
                                    R.string.msg_refresh_failed_cached,
                                    Snackbar.LENGTH_LONG
                                ).show()
                            PlantListViewModel.PlantListEvent.Forbidden ->
                                showError(R.string.error_forbidden, close = true)
                            PlantListViewModel.PlantListEvent.NotFound ->
                                showError(R.string.error_not_found, close = true)
                            PlantListViewModel.PlantListEvent.GenericFailure ->
                                Snackbar.make(binding.root, R.string.error_generic, Snackbar.LENGTH_LONG)
                                    .show()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: PlantListViewModel.PlantListUiState) = with(binding) {
        adapter.submitList(state.plants)
        plantsRefresh.isRefreshing = state.isRefreshing
        plantsProgress.visibility =
            if (state.isRefreshing && state.plants.isEmpty()) View.VISIBLE else View.GONE
        plantsList.visibility =
            if (state.plants.isNotEmpty()) View.VISIBLE else View.GONE
        plantsEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        plantsError.visibility =
            if (state.error && state.plants.isEmpty()) View.VISIBLE else View.GONE
        plantsRetry.visibility =
            if (state.error && state.plants.isEmpty()) View.VISIBLE else View.GONE
        plantsAdd.visibility = if (state.isOwner) View.VISIBLE else View.GONE
        plantsEmptyAdd.visibility = if (state.isOwner && state.isEmpty) View.VISIBLE else View.GONE
        plantsLoadingMore.visibility = if (state.isLoadingMore) View.VISIBLE else View.GONE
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
