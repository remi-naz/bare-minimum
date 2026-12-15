package dev.ridill.bareminimum.core.domain.calc

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class SummariesTest {

    private val schedules = listOf(schedule(1, "2000-01-01"))
    private val monday = LocalDate(2026, 12, 7)
    private val tuesday = LocalDate(2026, 12, 8)

    @Test
    fun daySummaryComparesWorkedWithExpected() {
        val entries = listOf(
            entry(2, at("2026-12-08", "13:00"), at("2026-12-08", "18:00")),
            entry(1, at("2026-12-08", "09:00"), at("2026-12-08", "12:00")),
            entry(3, at("2026-12-07", "09:00"), at("2026-12-07", "17:00")),
        )

        val summary = summarizeDay(tuesday, entries, schedules, now = at("2026-12-08", "20:00"))

        assertEquals(listOf(1L, 2L), summary.entries.map { it.id })
        assertEquals(8.hours, summary.worked)
        assertEquals(7.hours + 30.minutes, summary.expected)
        assertEquals(30.minutes, summary.difference)
    }

    @Test
    fun dayWithoutEntriesShowsTheGap() {
        val summary = summarizeDay(tuesday, emptyList(), schedules, now = at("2026-12-08", "20:00"))

        assertEquals(Duration.ZERO, summary.worked)
        assertEquals(-(7.hours + 30.minutes), summary.difference)
    }

    @Test
    fun entryCrossingMidnightCountsWholeOnItsStartDay() {
        val entries = listOf(entry(1, at("2026-12-07", "22:00"), at("2026-12-08", "02:00")))
        val now = at("2026-12-08", "20:00")

        assertEquals(4.hours, summarizeDay(monday, entries, schedules, now).worked)
        assertEquals(Duration.ZERO, summarizeDay(tuesday, entries, schedules, now).worked)
    }

    @Test
    fun runningEntryCountsLive() {
        val entries = listOf(entry(1, at("2026-12-08", "09:00"), end = null))

        val summary = summarizeDay(tuesday, entries, schedules, now = at("2026-12-08", "11:00"))

        assertEquals(2.hours, summary.worked)
    }

    @Test
    fun weekSummaryHasEveryDayAndTotals() {
        val week = weekContaining(tuesday, DayOfWeek.MONDAY)
        val entries = listOf(
            entry(1, at("2026-12-07", "09:00"), at("2026-12-07", "17:00")),
            entry(2, at("2026-12-08", "09:00"), at("2026-12-08", "13:00")),
            entry(3, at("2026-12-12", "10:00"), at("2026-12-12", "11:00")),
            // Outside the week.
            entry(4, at("2026-12-14", "09:00"), at("2026-12-14", "17:00")),
        )

        val summary = summarizePeriod(week, entries, schedules, now = at("2026-12-13", "20:00"))

        assertEquals(7, summary.days.size)
        assertEquals(monday, summary.start)
        assertEquals(LocalDate(2026, 12, 13), summary.endInclusive)
        assertEquals(13.hours, summary.worked)
        assertEquals(37.hours + 30.minutes, summary.expected)
        assertEquals(1.hours, summary.days[5].worked)
        assertEquals(Duration.ZERO, summary.days[5].expected)
    }

    @Test
    fun weekUsesTheScheduleVersionOfEachDay() {
        val noWednesdays = ScheduleDefaults.days() +
            (DayOfWeek.WEDNESDAY to workDay(DayOfWeek.WEDNESDAY, isWorking = false))
        val versions = schedules + schedule(2, "2026-12-10", noWednesdays)

        // The change on Thursday does not touch this Wednesday, only next week's.
        val thisWeek = summarizePeriod(weekContaining(tuesday, DayOfWeek.MONDAY), emptyList(), versions, at("2026-12-10", "09:00"))
        val nextWeek = summarizePeriod(weekContaining(LocalDate(2026, 12, 15), DayOfWeek.MONDAY), emptyList(), versions, at("2026-12-10", "09:00"))

        assertEquals(37.hours + 30.minutes, thisWeek.expected)
        assertEquals(30.hours, nextWeek.expected)
    }

    @Test
    fun entriesAreGroupedByTheirOwnZone() {
        // Starts 23:00 on 7 December in Berlin, which is 03:30 on 8 December in Kolkata.
        val entries = listOf(entry(1, at("2026-12-07", "23:00", BERLIN), at("2026-12-08", "00:00", BERLIN), zoneId = KOLKATA))
        val now = at("2026-12-08", "20:00")

        assertEquals(Duration.ZERO, summarizeDay(monday, entries, schedules, now).worked)
        assertEquals(1.hours, summarizeDay(tuesday, entries, schedules, now).worked)
    }
}
