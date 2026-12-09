package com.example.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object DateUtils {
    private val dateKeyFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE")
    private val monthDayFormatter = DateTimeFormatter.ofPattern("MMM d")
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a")
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a")

    fun todayKey(): String = LocalDate.now().format(dateKeyFormatter)

    fun dateKeyFor(epochMs: Long): String {
        return Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .format(dateKeyFormatter)
    }

    fun startOfTodayEpochMs(): Long {
        return LocalDate.now()
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }

    fun daysAgoKey(days: Long): String {
        return LocalDate.now().minusDays(days).format(dateKeyFormatter)
    }

    fun shortDayLabel(dateKey: String): String {
        return runCatching {
            LocalDate.parse(dateKey, dateKeyFormatter).format(shortDayFormatter)
        }.getOrDefault(dateKey)
    }

    fun monthDayLabel(dateKey: String): String {
        return runCatching {
            LocalDate.parse(dateKey, dateKeyFormatter).format(monthDayFormatter)
        }.getOrDefault(dateKey)
    }

    fun formatTime(epochMs: Long): String {
        return Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .format(timeFormatter)
    }

    fun formatDateTime(epochMs: Long): String {
        return Instant.ofEpochMilli(epochMs)
            .atZone(ZoneId.systemDefault())
            .format(dateTimeFormatter)
    }

    fun formatDurationMinutes(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun formatTimerClock(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "%02d:%02d".format(mins, secs)
    }
}
