package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.minutes

internal class ScheduleDefaultsTest {

    @Test
    fun weekdaysWorkAndTheWeekendIsOff() {
        val days = ScheduleDefaults.days()

        assertEquals(DayOfWeek.entries.toSet(), days.keys)
        assertEquals(
            setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
            days.filterValues { !it.isWorking }.keys,
        )
    }

    @Test
    fun everyDayHasTheDefaultHours() {
        ScheduleDefaults.days().forEach { [day, workDay] ->
            assertEquals(day, workDay.dayOfWeek)
            assertEquals(LocalTime(9, 0), workDay.start, "$day")
            assertEquals(LocalTime(17, 0), workDay.end, "$day")
            assertEquals(30, workDay.breakMinutes, "$day")
        }
    }

    @Test
    fun defaultTimingIsNineToFiveWithABreak() {
        assertEquals(DayTiming(LocalTime(9, 0), LocalTime(17, 0), 30.minutes), DayTiming.DEFAULT_9_TO_5)
    }

    /** DEV-47: this date is stored as the first schedule version on every install. */
    @Test
    fun firstVersionStartsInTheYear2000() {
        assertEquals(LocalDate(2000, 1, 1), ScheduleDefaults.EffectiveFrom)
    }
}
