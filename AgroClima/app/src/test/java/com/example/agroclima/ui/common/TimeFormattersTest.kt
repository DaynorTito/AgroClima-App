package com.example.agroclima.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

class TimeFormattersTest {
    private val now = Instant.parse("2026-12-09T12:00:00Z")

    @Test
    fun formatsRelativeTimeThresholds() {
        assertEquals("just now", TimeFormatters.relativeTime(now, now))
        assertEquals("5m ago", TimeFormatters.relativeTime(now.minusSeconds(5 * 60), now))
        assertEquals("2h ago", TimeFormatters.relativeTime(now.minusSeconds(2 * 60 * 60), now))
        assertEquals("3d ago", TimeFormatters.relativeTime(now.minusSeconds(3 * 24 * 60 * 60), now))
    }

    @Test
    fun formatsUpdatedTimeWithDeviceLocaleAndZone() {
        val clock = Clock.fixed(now, ZoneOffset.UTC)
        val instant = Instant.parse("2026-12-09T09:05:00Z")

        assertEquals(
            "Updated 09:05",
            TimeFormatters.updatedAt(instant, clock, Locale.ENGLISH)
        )
        assertEquals(
            "Updated 05:05",
            TimeFormatters.updatedAt(instant, ZoneId.of("America/La_Paz"), Locale.ENGLISH)
        )
    }
}
