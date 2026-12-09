package com.example.agroclima.core.paging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PagingLoaderTest {
    @Test
    fun requestsNextPageAtPrefetchDistanceAndStopsAtTotal() {
        val loader = PagingLoader()

        assertEquals(1, loader.onFilterChanged("all"))
        loader.onPageLoaded(page = 1, receivedItemCount = 10, totalItemCount = 25)
        assertNull(loader.requestNextPage(lastVisibleItemPosition = 4, itemCount = 10))
        assertEquals(2, loader.requestNextPage(lastVisibleItemPosition = 5, itemCount = 10))
        assertNull(loader.requestNextPage(lastVisibleItemPosition = 9, itemCount = 10))
        loader.onPageLoaded(page = 2, receivedItemCount = 10, totalItemCount = 25)

        assertNull(loader.requestNextPage(lastVisibleItemPosition = 14, itemCount = 20))
        assertEquals(3, loader.requestNextPage(lastVisibleItemPosition = 15, itemCount = 20))
        assertNull(loader.requestNextPage(lastVisibleItemPosition = 19, itemCount = 20))

        loader.onPageLoaded(page = 3, receivedItemCount = 5, totalItemCount = 25)
        assertNull(loader.requestNextPage(lastVisibleItemPosition = 24, itemCount = 25))
    }

    @Test
    fun filterChangeRestartsAtPageOneAndFailedPageCanBeRetried() {
        val loader = PagingLoader()

        assertEquals(1, loader.onFilterChanged("crops"))
        loader.onPageLoaded(page = 1, receivedItemCount = 20, totalItemCount = 50)
        assertEquals(2, loader.requestNextPage(lastVisibleItemPosition = 15, itemCount = 20))
        loader.onPageFailed(page = 2)

        assertEquals(2, loader.requestNextPage(lastVisibleItemPosition = 15, itemCount = 20))
        loader.onPageFailed(page = 2)

        assertEquals(1, loader.onFilterChanged("plants"))
        assertNull(loader.onFilterChanged("plants"))
    }
}
