package dev.ridill.bareminimum.core.domain.repository

import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** Versioned work schedules. Past versions are never changed. */
interface WorkScheduleRepository {

    fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?>

    /** Every version, oldest first. Resolve a date with `scheduleOn` / `expectedOn`. */
    fun observeSchedules(): Flow<List<WorkSchedule>>

    /**
     * Saves [days] as the schedule from [effectiveFrom] on (see `scheduleEditEffectiveFrom`):
     * updates the version effective [effectiveFrom] if there is one, otherwise inserts a new one,
     * and removes versions that start after it, which the new one replaces. Versions before
     * [effectiveFrom] are never changed. Needs all 7 days; throws [InvalidScheduleException] when
     * a day fails `validateWorkDay` or is missing.
     */
    suspend fun saveSchedule(days: Map<DayOfWeek, WorkDay>, effectiveFrom: LocalDate)

    /** Inserts the default schedule if there is no version yet. Run on launch. */
    suspend fun ensureDefaultSchedule()
}

/** Problems per weekday. A missing day is listed with no problems. */
class InvalidScheduleException(val problems: Map<DayOfWeek, List<WorkDayProblem>>) :
    IllegalArgumentException("Invalid schedule: $problems")
