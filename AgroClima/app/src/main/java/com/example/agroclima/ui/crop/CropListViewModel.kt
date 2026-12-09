package com.example.agroclima.ui.crop

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.agroclima.core.result.AppResult
import com.example.agroclima.data.repository.CropRepository
import com.example.agroclima.domain.model.CropDraft
import com.example.agroclima.domain.model.CropFilter
import com.example.agroclima.domain.model.CropSort
import com.example.agroclima.domain.model.CropSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import com.example.agroclima.domain.model.Health

@OptIn(ExperimentalCoroutinesApi::class)
class CropListViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val repository: CropRepository
) : ViewModel() {
    private val initialHealth = savedStateHandle.get<String>(HEALTH_KEY)?.let { value ->
        Health.entries.firstOrNull { it.name == value }
    }
    private val initialQuery = savedStateHandle.get<String>(QUERY_KEY).orEmpty()
    private val initialSort = savedStateHandle[SORT_KEY] ?: CropSort.LAST_UPDATED
    private val filterFlow = MutableStateFlow(
        CropFilter(initialQuery.trim().takeIf(String::isNotEmpty), initialHealth, initialSort)
    )
    private val _state = MutableStateFlow(
        CropListUiState(
            query = initialQuery,
            health = initialHealth?.name,
            sort = initialSort,
            filter = filterFlow.value,
            draftsSelected = savedStateHandle[DRAFTS_KEY] ?: false
        )
    )
    val state = _state.asStateFlow()
    private val eventChannel = Channel<CropListEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()
    private var searchJob: Job? = null
    private var refreshJob: Job? = null
    private var loadMoreJob: Job? = null
    private var loadedPages = 0
    private var refreshRequestId = 0

    init {
        viewModelScope.launch {
            filterFlow.flatMapLatest(repository::observeCrops).collect { crops ->
                _state.update { it.copy(crops = crops) }
            }
        }
        viewModelScope.launch {
            repository.observeDrafts().collect { drafts ->
                _state.update { it.copy(drafts = drafts) }
            }
        }
        refresh()
    }

    fun onSearchChanged(value: String) {
        val query = value.take(MAX_QUERY_LENGTH)
        _state.update { it.copy(query = query) }
        savedStateHandle[QUERY_KEY] = query
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            updateFilter(query = query, resetPage = true)
        }
    }

    fun selectHealth(health: String?) {
        savedStateHandle[HEALTH_KEY] = health
        _state.update { it.copy(health = health, draftsSelected = false) }
        updateFilter(resetPage = true)
    }

    fun selectSort(sort: CropSort) {
        savedStateHandle[SORT_KEY] = sort
        _state.update { it.copy(sort = sort) }
        updateFilter(resetPage = true)
    }

    fun selectDrafts(selected: Boolean) {
        savedStateHandle[DRAFTS_KEY] = selected
        _state.update { it.copy(draftsSelected = selected) }
    }

    fun deleteDraft(id: String) {
        viewModelScope.launch {
            when (repository.deleteDraft(id)) {
                is AppResult.Success -> eventChannel.send(CropListEvent.DraftDeleted)
                is AppResult.Failure -> eventChannel.send(CropListEvent.DraftDeleteFailed)
            }
        }
    }

    fun refresh(force: Boolean = false) {
        if (!force && _state.value.isRefreshing) return
        val requestId = ++refreshRequestId
        refreshJob?.cancel()
        loadMoreJob?.cancel()
        loadedPages = 0
        refreshJob = viewModelScope.launch {
            _state.update {
                it.copy(isRefreshing = true, isLoadingMore = false, error = false)
            }
            val result = repository.refreshCrops(filterFlow.value, page = 1, limit = PAGE_SIZE)
            if (requestId != refreshRequestId) return@launch
            when (result) {
                is AppResult.Success -> {
                    loadedPages = 1
                    _state.update {
                        it.copy(isRefreshing = false, total = result.data.total, error = false)
                    }
                }
                is AppResult.Failure -> {
                    val hasContent = _state.value.crops.isNotEmpty()
                    _state.update { it.copy(isRefreshing = false, error = !hasContent) }
                    if (hasContent) eventChannel.send(CropListEvent.RefreshFailed)
                }
            }
        }
    }

    fun loadMore(lastVisiblePosition: Int) {
        val current = _state.value
        if (current.draftsSelected || current.isLoadingMore || current.isRefreshing ||
            current.crops.lastIndex - lastVisiblePosition > PREFETCH_DISTANCE ||
            current.crops.size >= current.total
        ) return
        _state.update { it.copy(isLoadingMore = true) }
        val nextPage = loadedPages + 1
        loadMoreJob = viewModelScope.launch {
            when (val result = repository.refreshCrops(
                current.filter,
                page = nextPage,
                limit = PAGE_SIZE
            )) {
                is AppResult.Success -> {
                    loadedPages++
                    _state.update { it.copy(total = result.data.total, isLoadingMore = false) }
                }
                is AppResult.Failure -> {
                    _state.update { it.copy(isLoadingMore = false) }
                    eventChannel.send(CropListEvent.RefreshFailed)
                }
            }
        }
    }

    private fun updateFilter(query: String? = null, resetPage: Boolean) {
        val current = _state.value
        val filter = CropFilter(
            query = (query ?: current.query).trim().takeIf(String::isNotEmpty),
            health = current.health?.let { value ->
                com.example.agroclima.domain.model.Health.entries
                    .firstOrNull { it.name == value }
            },
            sort = current.sort
        )
        _state.update { it.copy(filter = filter) }
        filterFlow.value = filter
        if (resetPage) refresh(force = true)
    }

    data class CropListUiState(
        val query: String = "",
        val health: String? = null,
        val sort: CropSort = CropSort.LAST_UPDATED,
        val draftsSelected: Boolean = false,
        val filter: CropFilter = CropFilter(),
        val crops: List<CropSummary> = emptyList(),
        val drafts: List<CropDraft> = emptyList(),
        val total: Int = 0,
        val isRefreshing: Boolean = false,
        val isLoadingMore: Boolean = false,
        val error: Boolean = false
    )

    sealed interface CropListEvent {
        data object RefreshFailed : CropListEvent
        data object DraftDeleted : CropListEvent
        data object DraftDeleteFailed : CropListEvent
    }

    private companion object {
        const val QUERY_KEY = "crop_list_query"
        const val HEALTH_KEY = "crop_list_health"
        const val SORT_KEY = "crop_list_sort"
        const val DRAFTS_KEY = "crop_list_drafts"
        const val SEARCH_DEBOUNCE_MILLIS = 400L
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
        const val MAX_QUERY_LENGTH = 100
    }
}
