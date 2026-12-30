package dev.ridill.bareminimum.core.domain.calc

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus

/** The 7-day week containing [date], starting on the most recent [weekStart] on or before it. */
public fun weekContaining(date: LocalDate, weekStart: DayOfWeek): LocalDateRange {
    val daysSinceStart = (date.dayOfWeek.isoDayNumber - weekStart.isoDayNumber + 7) % 7
    val start = date.minus(daysSinceStart, DateTimeUnit.DAY)
    return start..start.plus(6, DateTimeUnit.DAY)
}

/** The calendar month containing [date]. */
public fun monthContaining(date: LocalDate): LocalDateRange {
    val start = LocalDate(date.year, date.month, 1)
    val end = start.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY)
    return start..end
}

/** The seven weekdays in order, starting with [weekStart]. */
public fun daysOfWeekFrom(weekStart: DayOfWeek): List<DayOfWeek> =
    List(7) { offset -> DayOfWeek.entries[(weekStart.ordinal + offset) % 7] }
