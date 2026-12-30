package dev.ridill.bareminimum.core.model

import kotlinx.datetime.LocalDate
import kotlin.time.Duration

/** Worked and expected time for one local date. */
public data class DaySummary(
    val date: LocalDate,
    val entries: List<TimeEntry>,
    val worked: Duration,
    val expected: Duration,
) {
    /** Positive is overtime, negative is time remaining. */
    val difference: Duration get() = worked - expected
}

/** Worked and expected time for a week or a month. */
public data class PeriodSummary(
    val start: LocalDate,
    val endInclusive: LocalDate,
    val days: List<DaySummary>,
    val worked: Duration,
    val expected: Duration,
)
