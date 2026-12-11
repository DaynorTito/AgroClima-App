package com.example.agroclima.ui.species

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.domain.model.PickedSpecies
import com.example.agroclima.domain.model.SpeciesSummary
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
class SpeciesSearchViewModel(
    private val speciesRepository: SpeciesRepository
) : ViewModel() {
    private val _state = MutableStateFlow(SpeciesSearchUiState())
    val state = _state.asStateFlow()
    private val eventChannel = Channel<SpeciesSearchEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            _state.map { it.query.trim() }
                .distinctUntilChanged()
                .debounce(400)
                .collect { query ->
                    if (query.length >= MIN_QUERY_LENGTH) {
                        searchFirstPage(query)
                    } else {
                        _state.update {
                            it.copy(
                                species = emptyList(),
                                total = 0,
                                page = 1,
                                isLoading = false,
                                isLoadingMore = false,
                                error = false
                            )
                        }
                    }
                }
        }
    }

    fun onQueryChanged(query: String) {
        _state.update {
            it.copy(
                query = query,
                species = if (query.trim().length < MIN_QUERY_LENGTH) emptyList() else it.species,
                error = false
            )
        }
    }

    fun onSpeciesSelected(species: SpeciesSummary) {
        viewModelScope.launch {
            eventChannel.send(
                SpeciesSearchEvent.SpeciesSelected(
                    PickedSpecies(
                        speciesId = species.id,
                        commonName = species.commonName,
                        scientificName = species.scientificName
                    )
                )
            )
        }
    }

    fun loadMore() {
        val current = _state.value
        if (
            current.isLoading ||
            current.isLoadingMore ||
            current.query.trim().length < MIN_QUERY_LENGTH ||
            current.species.size >= current.total
        ) return

        val nextPage = current.page + 1
        viewModelScope.launch {
            _state.update { it.copy(isLoadingMore = true) }
            when (
                val result = speciesRepository.search(
                    current.query.trim(),
                    nextPage,
                    PAGE_LIMIT
                )
            ) {
                is AppResult.Success -> _state.update {
                    it.copy(
                        species = it.species + result.data.species,
                        page = nextPage,
                        total = result.data.total,
                        isLoadingMore = false,
                        error = false
                    )
                }
                is AppResult.Failure -> _state.update {
                    it.copy(isLoadingMore = false, error = true)
                }
            }
        }
    }

    private suspend fun searchFirstPage(query: String) {
        _state.update {
            it.copy(isLoading = true, isLoadingMore = false, error = false)
        }
        when (val result = speciesRepository.search(query, 1, PAGE_LIMIT)) {
            is AppResult.Success -> _state.update {
                it.copy(
                    species = result.data.species,
                    page = 1,
                    total = result.data.total,
                    isLoading = false,
                    error = false
                )
            }
            is AppResult.Failure -> _state.update {
                it.copy(
                    species = emptyList(),
                    total = 0,
                    page = 1,
                    isLoading = false,
                    error = true
                )
            }
        }
    }

    companion object {
        private const val MIN_QUERY_LENGTH = 2
        private const val PAGE_LIMIT = 20
    }
}

data class SpeciesSearchUiState(
    val query: String = "",
    val species: List<SpeciesSummary> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: Boolean = false
)

sealed interface SpeciesSearchEvent {
    data class SpeciesSelected(val species: PickedSpecies) : SpeciesSearchEvent
}
