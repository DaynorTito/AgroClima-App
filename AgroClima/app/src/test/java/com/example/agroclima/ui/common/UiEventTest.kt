package com.example.agroclima.ui.common

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class UiEventTest {
    @Test
    fun deliversEventOnceToActiveCollector() = runBlocking {
        val event = UiEvent<String>()
        val received = async { event.events.first() }

        event.emit("navigate")

        assertEquals("navigate", received.await())
        event.close()
    }
}
