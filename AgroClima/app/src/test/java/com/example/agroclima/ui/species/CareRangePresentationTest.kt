package com.example.agroclima.ui.species

import org.junit.Assert.assertEquals
import org.junit.Test

class CareRangePresentationTest {
    @Test
    fun rangePresentationSupportsBothBoundsOrOneBoundAndHidesMissingValues() {
        assertEquals(
            CareRangePresentation.Between(4.0, 25.0),
            careRangePresentation(4.0, 25.0)
        )
        assertEquals(
            CareRangePresentation.Minimum(4.0),
            careRangePresentation(4.0, null)
        )
        assertEquals(
            CareRangePresentation.Maximum(25.0),
            careRangePresentation(null, 25.0)
        )
        assertEquals(CareRangePresentation.Hidden, careRangePresentation(null, null))
    }
}
