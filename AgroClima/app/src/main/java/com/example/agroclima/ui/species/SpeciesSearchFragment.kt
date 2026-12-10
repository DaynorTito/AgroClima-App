package com.example.agroclima.ui.species

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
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
import com.example.agroclima.domain.model.SpeciesCatalogItem
import com.example.agroclima.ui.common.appSavedStateViewModelFactory
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class SpeciesSearchFragment : Fragment(R.layout.fragment_species_search) {
    private var _binding: FragmentSpeciesSearchBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: SpeciesSearchViewModel by viewModels {
        appSavedStateViewModelFactory { container, savedState ->
            SpeciesSearchViewModel(savedState, container.speciesRepository)
        }
    }
    private val adapter = SpeciesSearchAdapter(::returnSpecies)

    private val searchMenuProvider = object : MenuProvider {
        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menuInflater.inflate(R.menu.menu_species_search, menu)
            val searchView = menu.findItem(R.id.action_species_search).actionView as SearchView
            searchView.setIconifiedByDefault(false)
            searchView.queryHint = getString(R.string.species_search_hint)
            searchView.setQuery(viewModel.state.value.query, false)
            searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                override fun onQueryTextSubmit(query: String?): Boolean {
                    viewModel.onQueryChanged(query.orEmpty())
                    return true
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    viewModel.onQueryChanged(newText.orEmpty())
                    return true
                }
            })
            searchView.post {
                val searchInput = requireNotNull(
                    searchView.findViewById<View>(androidx.appcompat.R.id.search_src_text)
                )
                searchInput.requestFocus()
                WindowInsetsControllerCompat(requireActivity().window, searchInput)
                    .show(WindowInsetsCompat.Type.ime())
            }
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean = false
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSpeciesSearchBinding.bind(view)
        binding.speciesResults.layoutManager = LinearLayoutManager(requireContext())
        binding.speciesResults.adapter = adapter
        binding.speciesResults.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                val lastVisible = (recyclerView.layoutManager as LinearLayoutManager)
                    .findLastVisibleItemPosition()
                viewModel.loadMore(lastVisible)
            }
        })
        binding.speciesRetry.setOnClickListener { viewModel.retry() }
        requireActivity().addMenuProvider(
            searchMenuProvider,
            viewLifecycleOwner,
            Lifecycle.State.RESUMED
        )
        observeState()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    viewModel.events.collect { event ->
                        when (event) {
                            SpeciesSearchViewModel.SpeciesSearchEvent.GenericFailure ->
                                showGenericError()
                        }
                    }
                }
            }
        }
    }

    private fun render(state: SpeciesSearchViewModel.SpeciesSearchUiState) = with(binding) {
        adapter.submitList(state.species)
        speciesProgress.visibility = if (state.isLoading) View.VISIBLE else View.GONE
        speciesLoadingMore.visibility = if (state.isLoadingMore) View.VISIBLE else View.GONE
        speciesMinimumHint.visibility =
            if (state.showMinimumLengthHint) View.VISIBLE else View.GONE
        speciesInvalidQuery.visibility = if (state.invalidQuery) View.VISIBLE else View.GONE
        speciesEmpty.visibility = if (state.isEmpty) View.VISIBLE else View.GONE
        speciesError.visibility =
            if (state.error && state.species.isEmpty()) View.VISIBLE else View.GONE
        speciesRetry.visibility = if (state.error && state.species.isEmpty()) View.VISIBLE else View.GONE
        speciesResults.visibility =
            if (state.species.isNotEmpty()) View.VISIBLE else View.GONE
    }

    private fun returnSpecies(species: SpeciesCatalogItem) {
        val selected = PickedSpecies(
            speciesId = species.id,
            commonName = species.commonName,
            scientificName = species.scientificName
        )
        findNavController().previousBackStackEntry?.savedStateHandle?.set(
            SpeciesSearchResultKeys.PICKED_SPECIES,
            selected
        )
        findNavController().popBackStack()
    }

    private fun showGenericError() {
        MaterialAlertDialogBuilder(requireContext())
            .setMessage(R.string.error_generic)
            .setPositiveButton(R.string.common_accept, null)
            .show()
    }
}
