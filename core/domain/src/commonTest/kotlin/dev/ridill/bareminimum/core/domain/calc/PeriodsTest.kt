package dev.ridill.bareminimum.core.domain.calc

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PeriodsTest {

    // Thursday.
    private val date = LocalDate(2026, 12, 10)

    @Test
    fun weekStartingMonday() {
        val week = weekContaining(date, DayOfWeek.MONDAY)

        assertEquals(LocalDate(2026, 12, 7), week.start)
        assertEquals(LocalDate(2026, 12, 13), week.endInclusive)
        assertEquals(7, week.count())
    }

    @Test
    fun weekStartingSunday() {
        val week = weekContaining(date, DayOfWeek.SUNDAY)

        assertEquals(LocalDate(2026, 12, 6), week.start)
        assertEquals(LocalDate(2026, 12, 12), week.endInclusive)
    }

    @Test
    fun weekStartsOnTheDateItselfWhenItIsTheStartDay() {
        val week = weekContaining(date, DayOfWeek.THURSDAY)

        assertEquals(date, week.start)
    }

    @Test
    fun weekCanSpanTwoYears() {
        val week = weekContaining(LocalDate(2027, 1, 1), DayOfWeek.MONDAY)

        assertEquals(LocalDate(2026, 12, 28), week.start)
        assertEquals(LocalDate(2027, 1, 3), week.endInclusive)
    }

    @Test
    fun monthRange() {
        assertEquals(LocalDate(2026, 12, 1), monthContaining(date).start)
        assertEquals(LocalDate(2026, 12, 31), monthContaining(date).endInclusive)
        assertEquals(LocalDate(2028, 2, 29), monthContaining(LocalDate(2028, 2, 10)).endInclusive)
    }

    @Test
    fun daysOfWeekStartWithTheWeekStart() {
        assertEquals(DayOfWeek.entries, daysOfWeekFrom(DayOfWeek.MONDAY))
        assertEquals(
            listOf(
                DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
            ),
            daysOfWeekFrom(DayOfWeek.SUNDAY),
        )
        assertEquals(DayOfWeek.SATURDAY, daysOfWeekFrom(DayOfWeek.SATURDAY).first())
        assertEquals(DayOfWeek.FRIDAY, daysOfWeekFrom(DayOfWeek.SATURDAY).last())
    }
}
