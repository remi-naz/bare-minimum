package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.EntryBreak
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class TimeEntriesTest {

    @Test
    fun durationOfAFinishedEntry() {
        val entry = entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:30"))

        assertEquals(3.hours + 30.minutes, entry.duration(now = at("2026-12-09", "10:00")))
    }

    @Test
    fun runningEntryCountsUpToNow() {
        val entry = entry(1, at("2026-12-08", "09:00"), end = null)

        assertEquals(1.hours + 15.minutes, entry.duration(now = at("2026-12-08", "10:15")))
    }

    @Test
    fun durationIsNeverNegative() {
        val endsBeforeStart = entry(1, at("2026-12-08", "12:00"), at("2026-12-08", "11:00"))
        val startsAfterNow = entry(2, at("2026-12-08", "12:00"), end = null)

        assertEquals(Duration.ZERO, endsBeforeStart.duration(now = at("2026-12-08", "13:00")))
        assertEquals(Duration.ZERO, startsAfterNow.duration(now = at("2026-12-08", "11:00")))
    }

    @Test
    fun entryBelongsToTheLocalDateItStartedOn() {
        // 23:30 in Berlin on 8 December is already 9 December in Kolkata.
        val start = at("2026-12-08", "23:30", BERLIN)

        assertEquals(LocalDate(2026, 12, 8), entry(1, start, null, zoneId = BERLIN).attributedDate())
        assertEquals(LocalDate(2026, 12, 9), entry(2, start, null, zoneId = KOLKATA).attributedDate())
    }

    @Test
    fun entryCrossingMidnightBelongsToItsStartDay() {
        val entry = entry(1, at("2026-12-08", "22:00"), at("2026-12-09", "02:00"))

        assertEquals(LocalDate(2026, 12, 8), entry.attributedDate())
        assertEquals(4.hours, entry.duration(now = at("2026-12-09", "09:00")))
    }

    @Test
    fun durationAcrossADaylightSavingChangeUsesRealElapsedTime() {
        // Berlin moves from 03:00 back to 02:00 on 25 October 2026.
        val entry = entry(1, at("2026-10-25", "00:00"), at("2026-10-25", "06:00"))

        assertEquals(7.hours, entry.duration(now = at("2026-10-26", "00:00")))
    }

    @Test
    fun longRunningOnlyForRunningEntriesOver16Hours() {
        val start = at("2026-12-08", "08:00")

        assertFalse(entry(1, start, null).isRunningTooLong(now = at("2026-12-09", "00:00")))
        assertTrue(entry(1, start, null).isRunningTooLong(now = at("2026-12-09", "00:01")))
        assertFalse(entry(1, start, at("2026-12-09", "02:00")).isRunningTooLong(now = at("2026-12-09", "03:00")))
    }

    @Test
    fun exceedsMaxDurationOnlyPastTwentyFourHours() {
        val start = at("2026-12-08", "09:00")

        assertFalse(entry(1, start, at("2026-12-09", "09:00")).exceedsMaxDuration(now = at("2026-12-10", "00:00")))
        assertTrue(entry(1, start, at("2026-12-09", "09:01")).exceedsMaxDuration(now = at("2026-12-10", "00:00")))
    }

    @Test
    fun aRunningEntryExceedsMaxDurationAgainstNow() {
        val running = entry(1, at("2026-12-08", "09:00"), end = null)

        assertFalse(running.exceedsMaxDuration(now = at("2026-12-09", "09:00")))
        assertTrue(running.exceedsMaxDuration(now = at("2026-12-09", "09:01")))
    }

    @Test
    fun openBreakIsTheBreakWithoutAnEnd() {
        val closed = EntryBreak(at("2026-12-08", "12:00"), at("2026-12-08", "12:30"))
        val open = EntryBreak(at("2026-12-08", "15:00"), end = null)
        val running = entry(1, at("2026-12-08", "09:00"), end = null)

        assertNull(running.openBreak)
        assertNull(running.copy(breaks = listOf(closed)).openBreak)
        assertEquals(open, running.copy(breaks = listOf(closed, open)).openBreak)
    }
}
