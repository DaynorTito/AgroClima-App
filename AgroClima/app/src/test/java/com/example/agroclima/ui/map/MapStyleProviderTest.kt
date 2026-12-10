package com.example.agroclima.ui.map

import org.junit.Assert.assertEquals
import org.junit.Test

class MapStyleProviderTest {
    @Test
    fun usesDocumentedOpenFreeMapLibertyStyle() {
        assertEquals(
            "https://tiles.openfreemap.org/styles/liberty",
            MapStyleProvider.LIBERTY_STYLE_URL
        )
    }
}
