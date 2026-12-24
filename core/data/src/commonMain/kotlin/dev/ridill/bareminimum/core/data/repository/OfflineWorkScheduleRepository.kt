package dev.ridill.bareminimum.core.data.repository

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.data.mapper.toEntity
import dev.ridill.bareminimum.core.data.mapper.toModel
import dev.ridill.bareminimum.core.database.dao.WorkScheduleDao
import dev.ridill.bareminimum.core.database.entity.ScheduleWithDays
import dev.ridill.bareminimum.core.domain.calc.DEFAULT_9_TO_5
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate

/** [WorkScheduleRepository] backed by Room. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class OfflineWorkScheduleRepository(
    private val dao: WorkScheduleDao,
) : WorkScheduleRepository {

    override fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?> =
        dao.observeScheduleOnDate(date)
            .mapLatest { it?.let(ScheduleWithDays::toModel) }
            .distinctUntilChanged()

    override fun observeSchedules(): Flow<List<WorkSchedule>> =
        dao.observeAll()
            .mapLatest { versions ->
                versions.map(ScheduleWithDays::toModel)
            }

    override suspend fun saveSchedule(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming>,
        effectiveFrom: LocalDate
    ): Result<Unit, ScheduleError> {
        val invalidDays = workingDays
            .associateWith { day -> timings[day]?.let { validateWorkDay(it, isWorking = true) } }
            .filterValues { problems -> problems == null || problems.isNotEmpty() }
            .mapValues { [_, problems] -> problems.orEmpty() }
        if (invalidDays.isNotEmpty()) {
            return Result.Error(
                error = ScheduleError.InvalidSchedule(invalidDays),
                message = "Invalid schedule: $invalidDays",
            )
        }

        return storing {
            dao.saveVersion(
                effectiveFrom = effectiveFrom.toString(),
                days = DayOfWeek.entries.map { day ->
                    // A day off may come without usable hours. It still needs a valid row, so the day
                    // has sensible hours if it is turned on again, and is held to a working day's rules.
                    val timing = timings[day]
                        ?.takeIf { validateWorkDay(it, isWorking = true).isEmpty() }
                        ?: DayTiming.DEFAULT_9_TO_5
                    timing.toEntity(day, isWorking = day in workingDays)
                },
            )
        }
    }

    override suspend fun ensureDefaultSchedule(): Result<Unit, ScheduleError> = storing {
        dao.insertIfEmpty(
            effectiveFrom = ScheduleDefaults.EffectiveFrom.toString(),
            days = ScheduleDefaults.days().values.map { it.toEntity() },
        )
    }

    private inline fun storing(write: () -> Unit): Result<Unit, ScheduleError> =
        try {
            write()
            Result.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Error(ScheduleError.Storage, e.message ?: "Storing the schedule failed")
        }
}
