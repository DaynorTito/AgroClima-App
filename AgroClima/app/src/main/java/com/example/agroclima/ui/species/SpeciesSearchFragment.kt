package com.example.agroclima.ui.species

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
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
import com.example.agroclima.databinding.FragmentSpeciesSearchBinding
import com.example.agroclima.domain.model.PickedSpecies
import com.example.agroclima.ui.common.appViewModelFactory
import kotlinx.coroutines.launch

class SpeciesSearchFragment : Fragment(R.layout.fragment_species_search) {
    private val viewModel: SpeciesSearchViewModel by viewModels {
        appViewModelFactory {
            SpeciesSearchViewModel(it.speciesRepository)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentSpeciesSearchBinding.bind(view)
        val adapter = SpeciesSearchAdapter(viewModel::onSpeciesSelected)
        binding.speciesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.speciesRecycler.adapter = adapter
        binding.speciesSearchInput.requestFocus()
        binding.speciesSearchInput.doAfterTextChanged {
            viewModel.onQueryChanged(it?.toString().orEmpty())
        }
        binding.speciesRecycler.addOnScrollListener(
            object : RecyclerView.OnScrollListener() {
                override fun onScrolled(
                    recyclerView: RecyclerView,
                    dx: Int,
                    dy: Int
                ) {
                    val layoutManager =
                        recyclerView.layoutManager as LinearLayoutManager
                    val last = layoutManager.findLastVisibleItemPosition()
                    if (dy > 0 && last >= adapter.itemCount - 3) {
                        viewModel.loadMore()
                    }
                }
            }
        )

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        binding.speciesSearchProgress.isVisible =
                            state.isLoading
                        binding.speciesSearchHelper.isVisible =
                            state.query.trim().length < 2
                        if (state.query.trim().length < 2) {
                            binding.speciesSearchHelper.setText(R.string.species_min_chars)
                        }
                        binding.speciesEmpty.isVisible =
                            state.query.trim().length >= 2 &&
                            !state.isLoading &&
                            state.species.isEmpty() &&
                            !state.error
                        binding.speciesError.isVisible = state.error
                        adapter.submitList(state.species)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        if (event is SpeciesSearchEvent.SpeciesSelected) {
                            val previousEntry =
                                findNavController().previousBackStackEntry
                                    ?: return@collect
                            previousEntry.savedStateHandle[PICKED_SPECIES_KEY] =
                                event.species
                            findNavController().popBackStack()
                        }
                    }
                }
            }
        }
    }

    companion object {
        const val PICKED_SPECIES_KEY = "picked_species"
    }
}
