package dev.ridill.bareminimum.core.domain.repository

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.result.RootError
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Versioned work schedules. Past versions are never changed. */
public interface WorkScheduleRepository {

    public fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?>

    /** Every version, oldest first. Resolve a date with `scheduleOn` / `expectedOn`. */
    public fun observeSchedules(): Flow<List<WorkSchedule>>

    /**
     * Saves [timings] as the schedule from [effectiveFrom] on (see `scheduleEditEffectiveFrom`):
     * updates the version effective [effectiveFrom] if there is one, otherwise inserts a new one,
     * and removes versions that start after it, which the new one replaces. Versions before
     * [effectiveFrom] are never changed. Returns [ScheduleError.InvalidSchedule] and stores nothing
     * when one of [workingDays] fails `validateWorkDay` or has no timing. Every other day is a day off:
     * its hours are kept when they would be valid on a working day, otherwise the default hours are
     * stored.
     */
    public suspend fun saveSchedule(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming>,
        effectiveFrom: LocalDate
    ): Result<Unit, ScheduleError>

    /** Inserts the default schedule if there is no version yet. Run on launch. */
    public suspend fun ensureDefaultSchedule(): Result<Unit, ScheduleError>
}

/** The ways saving or storing a schedule can fail (DEV-86). */
public sealed interface ScheduleError : RootError {
    /** A working day failed `validateWorkDay` or had no timing. A day with no timing is listed with no problems. */
    public data class InvalidSchedule(val problems: Map<DayOfWeek, List<WorkDayProblem>>) : ScheduleError

    /** The database failed. */
    public data object Storage : ScheduleError
}
