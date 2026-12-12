package dev.ridill.bareminimum.feature.settings.impl

import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.repository.InvalidScheduleException
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.UserSettings
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

internal class FakeTimeProvider(var current: Instant, private val zone: TimeZone) : TimeProvider {
    override fun now(): Instant = current
    override fun timeZone(): TimeZone = zone
}

/** Behaves like the Room repository: validates, drops later versions, and updates or adds the version. */
internal class FakeWorkScheduleRepository : WorkScheduleRepository {
    val schedules = MutableStateFlow(
        listOf(WorkSchedule(id = 1, effectiveFrom = ScheduleDefaults.EffectiveFrom, days = ScheduleDefaults.days())),
    )
    var failNextSave = false

    override fun observeSchedules(): Flow<List<WorkSchedule>> = schedules

    override suspend fun saveSchedule(days: Map<DayOfWeek, WorkDay>, effectiveFrom: LocalDate) {
        if (failNextSave) {
            failNextSave = false
            error("Disk full")
        }
        val problems = DayOfWeek.entries.associateWith { day -> days[day]?.let(::validateWorkDay) }
            .filterValues { it == null || it.isNotEmpty() }
        if (problems.isNotEmpty()) throw InvalidScheduleException(problems.mapValues { it.value.orEmpty() })
        schedules.update { all ->
            val versions = all.filter { it.effectiveFrom <= effectiveFrom }
            val existing = versions.firstOrNull { it.effectiveFrom == effectiveFrom }
            if (existing != null) {
                versions.map { if (it.id == existing.id) it.copy(days = days) else it }
            } else {
                versions + WorkSchedule(id = all.maxOf { it.id } + 1L, effectiveFrom = effectiveFrom, days = days)
            }
        }
    }

    override suspend fun ensureDefaultSchedule() = Unit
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
