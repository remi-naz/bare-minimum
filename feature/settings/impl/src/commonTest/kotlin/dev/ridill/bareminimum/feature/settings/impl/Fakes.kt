package dev.ridill.bareminimum.feature.settings.impl

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.time.orZeroSeconds
import dev.ridill.bareminimum.core.domain.calc.DEFAULT_9_TO_5
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.UserSettings
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

internal class FakeTimeProvider(var current: Instant, private val zone: TimeZone) : TimeProvider {
    override fun now(): Instant = current
    override fun timeZone(): TimeZone = zone
}

/**
 * Behaves like the Room repository: validates working days, stores the default hours for a day off
 * with no or invalid hours, drops later versions, and updates or adds the version.
 */
internal class FakeWorkScheduleRepository : WorkScheduleRepository {
    val schedules = MutableStateFlow(
        listOf(WorkSchedule(id = 1, effectiveFrom = ScheduleDefaults.EffectiveFrom, days = ScheduleDefaults.days())),
    )

    /** How many times `saveSchedule` was called, rejected or failed calls included. */
    var saveCalls = 0
        private set

    /** When true, `getScheduleOnDate` never emits. Set it before the flow is collected. */
    var holdLoad = false

    /** When set, a save waits for it before it does anything else. */
    var saveGate: CompletableDeferred<Unit>? = null

    /** The next save returns this error and stores nothing. */
    var nextSaveError: Result.Error<Unit, ScheduleError>? = null

    /** `ensureDefaultSchedule` returns this error instead of storing the default. */
    var ensureDefaultError: Result.Error<Unit, ScheduleError>? = null

    override fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?> =
        if (holdLoad) flow { awaitCancellation() } else schedules.map { scheduleOn(date, it) }

    override fun observeSchedules(): Flow<List<WorkSchedule>> = schedules

    override suspend fun saveSchedule(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming>,
        effectiveFrom: LocalDate,
    ): Result<Unit, ScheduleError> {
        saveCalls++
        saveGate?.await()
        nextSaveError?.let { error ->
            nextSaveError = null
            return error
        }
        val problems = workingDays.associateWith { day -> timings[day]?.let { validateWorkDay(it, isWorking = true) } }
            .filterValues { it == null || it.isNotEmpty() }
        if (problems.isNotEmpty()) {
            return Result.Error(
                error = ScheduleError.InvalidSchedule(problems.mapValues { it.value.orEmpty() }),
                message = "Invalid schedule",
            )
        }
        val days = DayOfWeek.entries.associateWith { day ->
            val isWorking = day in workingDays
            val timing = timings[day]
                ?.takeIf { validateWorkDay(it, isWorking = true).isEmpty() }
                ?: DayTiming.DEFAULT_9_TO_5
            WorkDay(
                dayOfWeek = day,
                isWorking = isWorking,
                start = timing.start,
                end = timing.end,
                breakMinutes = timing.breakDuration.orZeroSeconds().inWholeMinutes.toInt(),
            )
        }
        schedules.update { all ->
            val versions = all.filter { it.effectiveFrom <= effectiveFrom }
            val existing = versions.firstOrNull { it.effectiveFrom == effectiveFrom }
            if (existing != null) {
                versions.map { if (it.id == existing.id) it.copy(days = days) else it }
            } else {
                versions + WorkSchedule(
                    id = (all.maxOfOrNull { it.id } ?: 0L) + 1L,
                    effectiveFrom = effectiveFrom,
                    days = days,
                )
            }
        }
        return Result.Success(Unit)
    }

    override suspend fun ensureDefaultSchedule(): Result<Unit, ScheduleError> {
        ensureDefaultError?.let { return it }
        schedules.update { all ->
            all.ifEmpty {
                listOf(WorkSchedule(id = 1, effectiveFrom = ScheduleDefaults.EffectiveFrom, days = ScheduleDefaults.days()))
            }
        }
        return Result.Success(Unit)
    }
}

internal class FakeSettingsRepository : SettingsRepository {
    val settings = MutableStateFlow(UserSettings())

    override fun observeSettings(): Flow<UserSettings> = settings

    override suspend fun setWeekStart(day: DayOfWeek) = settings.update { it.copy(weekStart = day) }

    override suspend fun setClockInReminder(afterMinutes: Int?) =
        settings.update { it.copy(remindClockInAfterMinutes = afterMinutes) }

    override suspend fun setClockOutReminder(afterMinutes: Int?) =
        settings.update { it.copy(remindClockOutAfterMinutes = afterMinutes) }
}
