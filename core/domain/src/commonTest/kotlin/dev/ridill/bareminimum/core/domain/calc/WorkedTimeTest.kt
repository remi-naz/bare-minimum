package dev.ridill.bareminimum.core.domain.calc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class WorkedTimeTest {

    private val now = at("2026-12-08", "20:00")

    @Test
    fun noEntriesIsZero() {
        assertEquals(Duration.ZERO, workedTime(emptyList(), now))
    }

    @Test
    fun separateEntriesAreSummed() {
        val entries = listOf(
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:00")),
            entry(2, at("2026-12-08", "13:00"), at("2026-12-08", "17:30")),
        )

        assertEquals(7.hours + 30.minutes, workedTime(entries, now))
    }

    @Test
    fun overlappingTimeCountsOnce() {
        val entries = listOf(
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:00")),
            entry(2, at("2026-12-08", "11:00"), at("2026-12-08", "13:00")),
        )

        assertEquals(4.hours, workedTime(entries, now))
    }

    @Test
    fun containedEntryAddsNothing() {
        val entries = listOf(
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "17:00")),
            entry(2, at("2026-12-08", "10:00"), at("2026-12-08", "11:00")),
        )

        assertEquals(8.hours, workedTime(entries, now))
    }

    @Test
    fun touchingEntriesAreNotDoubleCounted() {
        val entries = listOf(
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:00")),
            entry(2, at("2026-12-08", "12:00"), at("2026-12-08", "14:00")),
        )

        assertEquals(5.hours, workedTime(entries, now))
    }

    @Test
    fun orderOfEntriesDoesNotMatter() {
        val entries = listOf(
            entry(3, at("2026-12-08", "15:00"), at("2026-12-08", "16:00")),
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "10:00")),
            entry(2, at("2026-12-08", "09:30"), at("2026-12-08", "11:00")),
        )

        assertEquals(3.hours, workedTime(entries, now))
    }

    @Test
    fun runningEntryCountsUpToNow() {
        val entries = listOf(
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:00")),
            entry(2, at("2026-12-08", "19:00"), end = null),
        )

        assertEquals(4.hours, workedTime(entries, now))
    }

    @Test
    fun invalidEntriesAddNothing() {
        val entries = listOf(
            entry(1, at("2026-12-08", "12:00"), at("2026-12-08", "11:00")),
            entry(2, at("2026-12-08", "21:00"), end = null),
        )

        assertEquals(Duration.ZERO, workedTime(entries, now))
    }
}
