package dev.ridill.bareminimum.core.data.repository

import dev.ridill.bareminimum.core.data.mapper.toEntity
import dev.ridill.bareminimum.core.data.mapper.toModel
import dev.ridill.bareminimum.core.database.dao.WorkScheduleDao
import dev.ridill.bareminimum.core.database.entity.ScheduleWithDays
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.repository.InvalidScheduleException
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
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

    override suspend fun saveSchedule(days: Map<DayOfWeek, WorkDay>, effectiveFrom: LocalDate) {
        val problems = DayOfWeek.entries.associateWith { day ->
            days[day]?.let(::validateWorkDay)
        }
        val invalid = problems.filterValues { it == null || it.isNotEmpty() }
        if (invalid.isNotEmpty()) {
            throw InvalidScheduleException(invalid.mapValues { (_, value) -> value.orEmpty() })
        }
        dao.saveVersion(
            effectiveFrom = effectiveFrom.toString(),
            days = DayOfWeek.entries.map { day ->
                days.getValue(day).copy(dayOfWeek = day).toEntity()
            },
        )
    }

    override suspend fun ensureDefaultSchedule() {
        dao.insertIfEmpty(
            effectiveFrom = ScheduleDefaults.EffectiveFrom.toString(),
            days = ScheduleDefaults.days().values.map { it.toEntity() },
        )
    }
}
