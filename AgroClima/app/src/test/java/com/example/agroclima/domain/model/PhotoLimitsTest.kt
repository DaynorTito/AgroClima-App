package com.example.agroclima.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoLimitsTest {
    @Test
    fun selectableCountUsesRemainingOwnerSlotsAndSelectionLimit() {
        assertEquals(5, PhotoLimits.selectableCount(0))
        assertEquals(2, PhotoLimits.selectableCount(18))
        assertEquals(1, PhotoLimits.selectableCount(19))
        assertEquals(0, PhotoLimits.selectableCount(20))
    }

    @Test
    fun canAddRejectsNegativeAndOverLimitCounts() {
        assertTrue(PhotoLimits.canAdd(15, 5))
        assertFalse(PhotoLimits.canAdd(16, 5))
        assertFalse(PhotoLimits.canAdd(-1, 1))
    }
}
