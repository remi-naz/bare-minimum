package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.common.time.minus
import dev.ridill.bareminimum.core.common.time.orZeroSeconds
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** `(end - start) - break` on a working day, zero on a day off. Never negative. */
public fun WorkDay.expected(): Duration {
    if (!isWorking) return Duration.ZERO
    val span = (end.toSecondOfDay() - start.toSecondOfDay()).seconds
    return (span - breakMinutes.minutes).coerceAtLeast(Duration.ZERO)
}

/**
 * `(end - start) - break`. Never negative: while a day is being edited its end can be before its
 * start, or its break longer than the shift, and that must not take hours off the rest of the week.
 */
public val DayTiming.expectedDuration: Duration
    get() = (end - start - breakDuration.orZeroSeconds()).coerceAtLeast(Duration.ZERO)

/**
 * The schedule version in force on [date]: the one with the latest `effectiveFrom` on or before
 * it. Null if every version starts later (or there are none).
 */
public fun scheduleOn(date: LocalDate, schedules: List<WorkSchedule>): WorkSchedule? =
    schedules
        .filter { it.effectiveFrom <= date }
        .maxByOrNull { it.effectiveFrom }

/** Expected time on [date] from the version in force then. Zero when no version applies. */
internal fun expectedOn(date: LocalDate, schedules: List<WorkSchedule>): Duration =
    scheduleOn(date, schedules)?.days?.get(date.dayOfWeek)?.expected() ?: Duration.ZERO

/**
 * The date a schedule saved on [today] takes effect: the first day of the week containing
 * [today]. Earlier days of the current week use the new hours too, so the week total matches
 * the schedule; earlier weeks keep the version that was in force then.
 */
public fun scheduleEditEffectiveFrom(today: LocalDate, weekStart: DayOfWeek): LocalDate =
    weekContaining(today, weekStart).start

/** Expected time for a whole week of [days]: the sum of each day's [expected]. */
public fun weeklyExpected(days: Map<DayOfWeek, WorkDay>): Duration =
    days.values.fold(Duration.ZERO) { total, day -> total + day.expected() }
