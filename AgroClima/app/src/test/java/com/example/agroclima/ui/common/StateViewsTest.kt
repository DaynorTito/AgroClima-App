package com.example.agroclima.ui.common

import com.example.agroclima.core.result.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StateViewsTest {
    @Test
    fun loadablePresentationShowsExactlyOneState() {
        val presentations = listOf(
            Loadable.Loading.toStatePresentation(),
            Loadable.Empty.toStatePresentation(),
            Loadable.Error(AppError.Network).toStatePresentation(),
            Loadable.Content("data").toStatePresentation()
        )

        assertEquals(4, presentations.size)
        assertTrue(presentations[0] is StatePresentation.Loading)
        assertTrue(presentations[1] is StatePresentation.Empty)
        assertTrue(presentations[2] is StatePresentation.Error)
        assertEquals(
            "data",
            (presentations[3] as StatePresentation.Content).data
        )
    }
}
