package dev.ridill.bareminimum.core.domain.calc

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class SchedulesTest {

    @Test
    fun expectedIsSpanMinusBreak() {
        assertEquals(7.hours + 30.minutes, workDay(DayOfWeek.MONDAY).expected())
        assertEquals(6.hours, workDay(DayOfWeek.MONDAY, "08:00", "14:00", breakMinutes = 0).expected())
    }

    @Test
    fun dayOffExpectsNothing() {
        assertEquals(Duration.ZERO, workDay(DayOfWeek.SUNDAY, isWorking = false).expected())
    }

    @Test
    fun expectedIsNeverNegative() {
        assertEquals(Duration.ZERO, workDay(DayOfWeek.MONDAY, "09:00", "10:00", breakMinutes = 90).expected())
    }

    @Test
    fun defaultScheduleIsWeekdaysNineToFiveWithHalfHourBreak() {
        val days = ScheduleDefaults.days()

        assertEquals(DayOfWeek.entries.toSet(), days.keys)
        DayOfWeek.entries.forEach { day ->
            val expected = if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) Duration.ZERO else 7.5.hours
            assertEquals(expected, days.getValue(day).expected(), "$day")
        }
    }

    @Test
    fun usesTheLatestVersionOnOrBeforeTheDate() {
        val shorterFridays = ScheduleDefaults.days() +
            (DayOfWeek.FRIDAY to workDay(DayOfWeek.FRIDAY, "09:00", "13:00", breakMinutes = 0))
        val schedules = listOf(
            schedule(1, "2000-01-01"),
            schedule(2, "2026-12-09", shorterFridays),
        )

        // Friday 4 December is before the change, Friday 11 December after it.
        assertEquals(1L, scheduleOn(LocalDate(2026, 12, 4), schedules)?.id)
        assertEquals(7.hours + 30.minutes, expectedOn(LocalDate(2026, 12, 4), schedules))
        assertEquals(2L, scheduleOn(LocalDate(2026, 12, 9), schedules)?.id)
        assertEquals(4.hours, expectedOn(LocalDate(2026, 12, 11), schedules))
    }

    @Test
    fun versionOrderInTheListDoesNotMatter() {
        val schedules = listOf(schedule(2, "2026-12-09"), schedule(1, "2000-01-01"))

        assertEquals(1L, scheduleOn(LocalDate(2026, 12, 8), schedules)?.id)
        assertEquals(2L, scheduleOn(LocalDate(2026, 12, 10), schedules)?.id)
    }

    @Test
    fun noVersionMeansNothingExpected() {
        val schedules = listOf(schedule(1, "2026-12-09"))

        assertNull(scheduleOn(LocalDate(2026, 12, 8), schedules))
        assertEquals(Duration.ZERO, expectedOn(LocalDate(2026, 12, 8), schedules))
        assertEquals(Duration.ZERO, expectedOn(LocalDate(2026, 12, 8), emptyList()))
    }

    @Test
    fun weeklyExpectedSumsTheDays() {
        assertEquals(37.hours + 30.minutes, weeklyExpected(ScheduleDefaults.days()))

        val shorterFridays = ScheduleDefaults.days() +
            (DayOfWeek.FRIDAY to workDay(DayOfWeek.FRIDAY, "09:00", "13:00", breakMinutes = 0))
        assertEquals(34.hours, weeklyExpected(shorterFridays))

        val allOff = DayOfWeek.entries.associateWith { workDay(it, isWorking = false) }
        assertEquals(Duration.ZERO, weeklyExpected(allOff))
    }
}
