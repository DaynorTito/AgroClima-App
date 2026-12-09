package com.example.agroclima.core.paging

class PagingLoader(
    private val prefetchDistance: Int = DEFAULT_PREFETCH_DISTANCE
) {
    private var filter: Any? = UNINITIALIZED
    private var nextPage = FIRST_PAGE
    private var loadedItemCount = 0
    private var total: Int? = null
    private var loadingPage: Int? = null

    init {
        require(prefetchDistance > 0) { "Prefetch distance must be positive." }
    }

    fun onFilterChanged(newFilter: Any?): Int? {
        if (filter == newFilter) return null
        filter = newFilter
        nextPage = FIRST_PAGE
        loadedItemCount = 0
        total = null
        loadingPage = null
        return beginLoading()
    }

    fun requestNextPage(lastVisibleItemPosition: Int, itemCount: Int): Int? {
        if (lastVisibleItemPosition < 0 || itemCount <= 0) return null
        if (itemCount - lastVisibleItemPosition > prefetchDistance) return null
        return beginLoading()
    }

    fun onPageLoaded(page: Int, receivedItemCount: Int, totalItemCount: Int) {
        require(loadingPage == page) { "Page $page is not the active request." }
        require(receivedItemCount >= 0) { "Received item count must not be negative." }
        require(totalItemCount >= 0) { "Total item count must not be negative." }
        loadedItemCount += receivedItemCount
        total = totalItemCount
        nextPage = page + 1
        loadingPage = null
    }

    fun onPageFailed(page: Int) {
        require(loadingPage == page) { "Page $page is not the active request." }
        loadingPage = null
    }

    private fun beginLoading(): Int? {
        if (loadingPage != null) return null
        if (total?.let { loadedItemCount >= it } == true) return null
        return nextPage.also { loadingPage = it }
    }

    private companion object {
        const val FIRST_PAGE = 1
        const val DEFAULT_PREFETCH_DISTANCE = 5
        val UNINITIALIZED = Any()
    }
}
