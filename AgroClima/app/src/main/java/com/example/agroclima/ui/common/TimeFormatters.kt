package com.example.agroclima.ui.common

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatters {
    fun relativeTime(
        instant: Instant,
        now: Instant
    ): String {
        val seconds = Duration.between(instant, now).seconds.coerceAtLeast(0)
        return when {
            seconds < 60 -> "just now"
            seconds < 60 * 60 -> "${seconds / 60}m ago"
            seconds < 24 * 60 * 60 -> "${seconds / (60 * 60)}h ago"
            else -> "${seconds / (24 * 60 * 60)}d ago"
        }
    }

    fun updatedAt(
        instant: Instant,
        clock: Clock,
        locale: Locale
    ): String {
        val formatter = DateTimeFormatter
            .ofPattern("HH:mm", locale)
            .withZone(clock.zone)
        return "Updated ${formatter.format(instant)}"
    }

    fun updatedAt(
        instant: Instant,
        zoneId: ZoneId,
        locale: Locale
    ): String {
        val formatter = DateTimeFormatter
            .ofPattern("HH:mm", locale)
            .withZone(zoneId)
        return "Updated ${formatter.format(instant)}"
    }
}
