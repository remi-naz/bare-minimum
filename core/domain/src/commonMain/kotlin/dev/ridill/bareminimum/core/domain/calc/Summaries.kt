package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.DaySummary
import dev.ridill.bareminimum.core.model.PeriodSummary
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/**
 * Worked and expected time on [date]. Only entries attributed to [date] count, so callers can
 * pass a wider list. Entries are sorted by start.
 */
public fun summarizeDay(
    date: LocalDate,
    entries: List<TimeEntry>,
    schedules: List<WorkSchedule>,
    now: Instant,
): DaySummary {
    val dayEntries = entries.filter { it.attributedDate() == date }.sortedBy { it.start }
    return DaySummary(
        date = date,
        entries = dayEntries,
        worked = workedTime(dayEntries, now),
        expected = expectedOn(date, schedules),
    )
}

/**
 * One [DaySummary] per date in [range] (days without entries included, so gaps show), plus the
 * totals. Entries outside [range] are ignored.
 */
public fun summarizePeriod(
    range: LocalDateRange,
    entries: List<TimeEntry>,
    schedules: List<WorkSchedule>,
    now: Instant,
): PeriodSummary {
    val byDate = entries.groupBy { it.attributedDate() }
    val days = range.map { date ->
        summarizeDay(date, byDate[date].orEmpty(), schedules, now)
    }
    return PeriodSummary(
        start = range.start,
        endInclusive = range.endInclusive,
        days = days,
        worked = days.fold(Duration.ZERO) { total, day -> total + day.worked },
        expected = days.fold(Duration.ZERO) { total, day -> total + day.expected },
    )
}

/**
 * [worked] minus [expected] in whole minutes: negative is the time still to go, positive the time
 * over. Seconds are left out of both before comparing.
 */
public fun wholeMinuteDifference(worked: Duration, expected: Duration): Duration =
    worked.inWholeMinutes.minutes - expected.inWholeMinutes.minutes
