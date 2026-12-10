package com.example.agroclima.ui.species

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppError
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.SpeciesRepository
import com.example.agroclima.domain.model.SpeciesCatalogItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SpeciesSearchViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: SpeciesRepository
) : ViewModel() {
    private val initialQuery = savedStateHandle.get<String>(QUERY_KEY).orEmpty()
    private val _state = MutableStateFlow(
        SpeciesSearchUiState(
            query = initialQuery,
            showMinimumLengthHint = initialQuery.trim().length < MIN_QUERY_LENGTH
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<SpeciesSearchEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var searchJob: Job? = null
    private var loadMoreJob: Job? = null
    private var currentPage = 0

    init {
        if (initialQuery.trim().length >= MIN_QUERY_LENGTH) {
            searchJob = viewModelScope.launch {
                search(initialQuery.trim(), page = 1, append = false)
            }
        }
    }

    fun onQueryChanged(value: String) {
        val query = value.take(MAX_QUERY_LENGTH)
        savedStateHandle[QUERY_KEY] = query
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentPage = 0
        val normalized = query.trim()
        if (normalized.length < MIN_QUERY_LENGTH) {
            _state.value = SpeciesSearchUiState(
                query = query,
                showMinimumLengthHint = true
            )
            return
        }

        _state.value = SpeciesSearchUiState(query = query, isLoading = true)
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            search(normalized, page = 1, append = false)
        }
    }

    fun loadMore(lastVisiblePosition: Int) {
        val current = _state.value
        if (current.isLoading || current.isLoadingMore ||
            current.species.isEmpty() ||
            current.species.lastIndex - lastVisiblePosition > PREFETCH_DISTANCE ||
            current.species.size >= current.total
        ) return

        val query = current.query.trim()
        val page = currentPage + 1
        _state.update { it.copy(isLoadingMore = true) }
        loadMoreJob = viewModelScope.launch {
            search(query, page, append = true)
        }
    }

    fun retry() {
        val query = _state.value.query.trim()
        if (query.length < MIN_QUERY_LENGTH) return
        searchJob?.cancel()
        loadMoreJob?.cancel()
        currentPage = 0
        _state.update {
            it.copy(
                species = emptyList(),
                total = 0,
                isLoading = true,
                isLoadingMore = false,
                invalidQuery = false,
                error = false
            )
        }
        searchJob = viewModelScope.launch { search(query, page = 1, append = false) }
    }

    private suspend fun search(query: String, page: Int, append: Boolean) {
        if (append) {
            _state.update { it.copy(isLoadingMore = true) }
        } else {
            _state.update {
                it.copy(isLoading = true, isLoadingMore = false, error = false)
            }
        }
        when (val result = repository.searchSpecies(query, page, PAGE_SIZE)) {
            is AppResult.Success -> {
                currentPage = page
                _state.update { current ->
                    val results = if (append) {
                        (current.species + result.data.items).distinctBy(SpeciesCatalogItem::id)
                    } else {
                        result.data.items
                    }
                    current.copy(
                        species = results,
                        total = result.data.total,
                        isLoading = false,
                        isLoadingMore = false,
                        invalidQuery = false,
                        error = false
                    )
                }
            }
            is AppResult.Failure -> {
                val invalidQuery = (result.error as? AppError.Api)?.let {
                    it.status == 400 && it.code == VALIDATION_ERROR_CODE
                } == true
                _state.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        invalidQuery = invalidQuery,
                        error = !invalidQuery
                    )
                }
                if (!invalidQuery) eventChannel.send(SpeciesSearchEvent.GenericFailure)
            }
        }
    }

    data class SpeciesSearchUiState(
        val query: String = "",
        val species: List<SpeciesCatalogItem> = emptyList(),
        val total: Int = 0,
        val isLoading: Boolean = false,
        val isLoadingMore: Boolean = false,
        val showMinimumLengthHint: Boolean = false,
        val invalidQuery: Boolean = false,
        val error: Boolean = false
    ) {
        val isEmpty: Boolean
            get() = query.trim().length >= MIN_QUERY_LENGTH &&
                species.isEmpty() && !isLoading && !error && !invalidQuery
    }

    sealed interface SpeciesSearchEvent {
        data object GenericFailure : SpeciesSearchEvent
    }

    private companion object {
        const val QUERY_KEY = "species_search_query"
        const val SEARCH_DEBOUNCE_MILLIS = 400L
        const val MIN_QUERY_LENGTH = 2
        const val MAX_QUERY_LENGTH = 100
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
        const val VALIDATION_ERROR_CODE = "VALIDATION_ERROR"
    }
}
