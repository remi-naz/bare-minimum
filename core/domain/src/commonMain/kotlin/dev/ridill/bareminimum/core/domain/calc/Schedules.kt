package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** `(end - start) - break` on a working day, zero on a day off. Never negative. */
fun WorkDay.expected(): Duration {
    if (!isWorking) return Duration.ZERO
    val span = (end.toSecondOfDay() - start.toSecondOfDay()).seconds
    return (span - breakMinutes.minutes).coerceAtLeast(Duration.ZERO)
}

/**
 * The schedule version in force on [date]: the one with the latest `effectiveFrom` on or before
 * it. Null if every version starts later (or there are none).
 */
fun scheduleOn(date: LocalDate, schedules: List<WorkSchedule>): WorkSchedule? =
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
fun scheduleEditEffectiveFrom(today: LocalDate, weekStart: DayOfWeek): LocalDate =
    weekContaining(today, weekStart).start

/** Expected time for a whole week of [days]: the sum of each day's [expected]. */
fun weeklyExpected(days: Map<DayOfWeek, WorkDay>): Duration =
    days.values.fold(Duration.ZERO) { total, day -> total + day.expected() }
