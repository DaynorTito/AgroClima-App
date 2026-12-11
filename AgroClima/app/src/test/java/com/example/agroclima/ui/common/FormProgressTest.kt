package com.example.agroclima.ui.common

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormProgressTest {
    @Test
    fun submitDisabledWhileInvalidOrLoading() {
        assertFalse(FormProgressState(isValid = false, isLoading = false).canSubmit)
        assertFalse(FormProgressState(isValid = true, isLoading = true).canSubmit)
        assertTrue(FormProgressState(isValid = true, isLoading = false).canSubmit)
    }
}
