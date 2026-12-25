package dev.ridill.bareminimum.feature.timesheet.impl.history

import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.attributedDate
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.UserSettings
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

internal class FakeTimeEntryRepository : TimeEntryRepository {
    val entries = MutableStateFlow<List<TimeEntry>>(emptyList())
    private val deleted = mutableMapOf<Long, TimeEntry>()
    private var nextId = 1L

    /** Makes [restore] fail as if another entry had started since the delete. */
    var failRestore = false

    fun add(start: Instant, end: Instant?, zone: TimeZone, note: String = ""): Long {
        val id = nextId++
        entries.update { it + TimeEntry(id, start, end, zone.id, note, EntrySource.PUNCH, null) }
        return id
    }

    override fun observeRunning(): Flow<TimeEntry?> =
        entries.map { list -> list.firstOrNull { it.end == null } }

    override fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>> =
        entries.map { list -> list.filter { it.attributedDate() in from..toInclusive }.sortedBy { it.start } }

    override fun observeEntry(id: Long): Flow<TimeEntry?> =
        entries.map { list -> list.firstOrNull { it.id == id } }

    override fun observeEarliestDate(): Flow<LocalDate?> =
        entries.map { list -> list.minOfOrNull { it.attributedDate() } }

    override suspend fun clockIn(start: Instant, zone: TimeZone, note: String): Result<Long, TimeEntryError> {
        if (entries.value.any { it.end == null }) return Result.Error(TimeEntryError.AlreadyRunning, "Already running")
        return Result.Success(add(start, null, zone, note))
    }

    override suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError> {
        val running = entries.value.firstOrNull { it.end == null }
            ?: return Result.Error(TimeEntryError.NotRunning, "Not running")
        val stopped = running.copy(end = end, note = note ?: running.note)
        entries.update { list -> list.map { if (it.id == running.id) stopped else it } }
        return Result.Success(stopped)
    }

    override suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError> {
        entries.update { list -> list.map { if (it.end == null) it.copy(note = note) else it } }
        return Result.Success(Unit)
    }

    override suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError> = error("Not used")

    override suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError> = error("Not used")

    override suspend fun addManual(start: Instant, end: Instant, zone: TimeZone, note: String, now: Instant): Long =
        add(start, end, zone, note)

    override suspend fun update(entry: TimeEntry, now: Instant) {
        entries.update { list -> list.map { if (it.id == entry.id) entry.copy(editedAt = now) else it } }
    }

    override suspend fun delete(id: Long, now: Instant) {
        entries.value.firstOrNull { it.id == id }?.let { deleted[id] = it }
        entries.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun restore(id: Long) {
        if (failRestore) throw EntryAlreadyRunningException()
        val entry = deleted.remove(id) ?: return
        entries.update { it + entry }
    }

    override suspend fun purgeDeleted() = Unit
}

internal class FakeWorkScheduleRepository : WorkScheduleRepository {
    val schedules = MutableStateFlow(
        listOf(WorkSchedule(id = 1, effectiveFrom = ScheduleDefaults.EffectiveFrom, days = ScheduleDefaults.days())),
    )

    override fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?> = schedules.map { scheduleOn(date, it) }

    override fun observeSchedules(): Flow<List<WorkSchedule>> = schedules

    override suspend fun saveSchedule(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming>,
        effectiveFrom: LocalDate,
    ): Result<Unit, ScheduleError> = error("Not needed here: set schedules instead")

    override suspend fun ensureDefaultSchedule(): Result<Unit, ScheduleError> = Result.Success(Unit)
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
