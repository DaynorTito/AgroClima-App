package com.example.agroclima.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlantFormValidatorTest {
    @Test
    fun validatesRequiredNameAndTypeLengths() {
        assertEquals("required", PlantFormValidator.validateName("  "))
        assertNull(PlantFormValidator.validateName("P".repeat(100)))
        assertEquals("too_long", PlantFormValidator.validateName("P".repeat(101)))
        assertEquals("required", PlantFormValidator.validateType(""))
        assertNull(PlantFormValidator.validateType("T".repeat(50)))
        assertEquals("too_long", PlantFormValidator.validateType("T".repeat(51)))
    }

    @Test
    fun acceptsZeroAgeButRejectsInvalidOrClearedExistingAge() {
        assertNull(PlantFormValidator.validateAge("0", isEditing = false, originalAge = null))
        assertNull(
            PlantFormValidator.validateAge(
                Int.MAX_VALUE.toString(),
                isEditing = true,
                originalAge = 12
            )
        )
        assertEquals(
            "age_invalid",
            PlantFormValidator.validateAge("1.5", isEditing = false, originalAge = null)
        )
        assertEquals(
            "age_invalid",
            PlantFormValidator.validateAge("-1", isEditing = false, originalAge = null)
        )
        assertEquals(
            "age_required",
            PlantFormValidator.validateAge("", isEditing = true, originalAge = 0)
        )
    }

    @Test
    fun limitsDescriptionLength() {
        assertNull(PlantFormValidator.validateDescription("D".repeat(500)))
        assertEquals("too_long", PlantFormValidator.validateDescription("D".repeat(501)))
    }
}
