package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.attributedDate
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.EntryBreak
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.UserSettings
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** A fixed clock whose time and zone a test moves. Counts the calls to [now] (T-TODAY-047). */
internal class FakeTimeProvider(var current: Instant, var zone: TimeZone) : TimeProvider {
    var nowCalls: Int = 0
        private set

    override fun now(): Instant {
        nowCalls++
        return current
    }

    override fun timeZone(): TimeZone = zone
}

/** The writes [FakeTimeEntryRepository] can be told to fail. */
internal enum class EntryWrite { ClockIn, ClockOut, UpdateRunningNote, StartBreak, EndBreak }

/** One write made to [FakeTimeEntryRepository], in the order it came. */
internal sealed interface EntryCall {
    data class ClockIn(val start: Instant, val zone: TimeZone, val note: String) : EntryCall
    data class ClockOut(val end: Instant, val note: String?) : EntryCall
    data class UpdateRunningNote(val note: String) : EntryCall
    data class StartBreak(val start: Instant) : EntryCall
    data class EndBreak(val end: Instant) : EntryCall
}

/**
 * In-memory entries with the real repository's rules (DEV-61): one running entry, one open break,
 * an end never before the start, and a clock out that ends the open break with the entry.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class FakeTimeEntryRepository : TimeEntryRepository {
    val entries = MutableStateFlow<List<TimeEntry>>(emptyList())

    /** Every write, in order. */
    val calls = mutableListOf<EntryCall>()

    /** The next call of a write returns this error instead of saving, once. */
    val nextError = mutableMapOf<EntryWrite, TimeEntryError>()

    /** When set, every write waits for it to complete before it saves. */
    var gate: CompletableDeferred<Unit>? = null

    /** While true, [observeRunning] sends nothing new; its collectors keep the last value. */
    private val holdRunning = MutableStateFlow(false)

    /** Starts or stops [holdRunning]. */
    fun holdRunning(held: Boolean) {
        holdRunning.update { held }
    }

    private val deleted = mutableMapOf<Long, TimeEntry>()
    private var nextId = 1L

    fun add(
        start: Instant,
        end: Instant?,
        zone: TimeZone,
        note: String = "",
        source: EntrySource = EntrySource.PUNCH,
        editedAt: Instant? = null,
        breaks: List<EntryBreak> = emptyList(),
    ): Long {
        val id = nextId++
        entries.update { it + TimeEntry(id, start, end, zone.id, note, source, editedAt, breaks) }
        return id
    }

    /** Changes an entry as the editor would, without marking it edited. */
    fun change(id: Long, transform: (TimeEntry) -> TimeEntry) {
        entries.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }

    private val running: TimeEntry? get() = entries.value.firstOrNull { it.end == null }

    override fun observeRunning(): Flow<TimeEntry?> =
        holdRunning.flatMapLatest { held ->
            if (held) emptyFlow() else entries.map { list -> list.firstOrNull { it.end == null } }
        }

    override fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>> =
        entries.map { list -> list.filter { it.attributedDate() in from..toInclusive }.sortedBy { it.start } }

    override fun observeEntry(id: Long): Flow<TimeEntry?> =
        entries.map { list -> list.firstOrNull { it.id == id } }

    override fun observeEarliestDate(): Flow<LocalDate?> =
        entries.map { list -> list.minOfOrNull { it.attributedDate() } }

    private suspend fun <T> write(call: EntryCall, kind: EntryWrite, save: () -> Result<T, TimeEntryError>): Result<T, TimeEntryError> {
        calls += call
        gate?.await()
        nextError.remove(kind)?.let { return Result.Error(it, "Fake error: $it") }
        return save()
    }

    override suspend fun clockIn(start: Instant, zone: TimeZone, note: String): Result<Long, TimeEntryError> =
        write(EntryCall.ClockIn(start, zone, note), EntryWrite.ClockIn) {
            if (running != null) Result.Error(TimeEntryError.AlreadyRunning, "Already running")
            else Result.Success(add(start, null, zone, note))
        }

    override suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError> =
        write(EntryCall.ClockOut(end, note), EntryWrite.ClockOut) {
            val entry = running ?: return@write Result.Error(TimeEntryError.NotRunning, "Not running")
            val stoppedAt = maxOf(end, entry.start)
            val stopped = entry.copy(
                end = stoppedAt,
                note = note ?: entry.note,
                breaks = entry.breaks.map { if (it.end == null) it.copy(end = stoppedAt) else it },
            )
            change(entry.id) { stopped }
            Result.Success(stopped)
        }

    override suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError> =
        write(EntryCall.UpdateRunningNote(note), EntryWrite.UpdateRunningNote) {
            running?.let { entry -> change(entry.id) { it.copy(note = note) } }
            Result.Success(Unit)
        }

    override suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError> =
        write(EntryCall.StartBreak(start), EntryWrite.StartBreak) {
            val entry = running ?: return@write Result.Error(TimeEntryError.NotRunning, "Not running")
            if (entry.breaks.any { it.end == null }) {
                return@write Result.Error(TimeEntryError.BreakAlreadyOpen, "Break already open")
            }
            change(entry.id) { it.copy(breaks = it.breaks + EntryBreak(start, null)) }
            Result.Success(Unit)
        }

    override suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError> =
        write(EntryCall.EndBreak(end), EntryWrite.EndBreak) {
            val entry = running ?: return@write Result.Error(TimeEntryError.NotRunning, "Not running")
            if (entry.breaks.none { it.end == null }) {
                return@write Result.Error(TimeEntryError.NoOpenBreak, "No open break")
            }
            change(entry.id) { current ->
                current.copy(breaks = current.breaks.map { if (it.end == null) it.copy(end = end) else it })
            }
            Result.Success(Unit)
        }

    override suspend fun addManual(start: Instant, end: Instant, zone: TimeZone, note: String, now: Instant): Long =
        add(start, end, zone, note, EntrySource.MANUAL)

    override suspend fun update(entry: TimeEntry, now: Instant) {
        change(entry.id) { entry.copy(editedAt = now) }
    }

    override suspend fun delete(id: Long, now: Instant) {
        entries.value.firstOrNull { it.id == id }?.let { deleted[id] = it }
        entries.update { list -> list.filterNot { it.id == id } }
    }

    override suspend fun restore(id: Long) {
        deleted.remove(id)?.let { entry -> entries.update { (it + entry).sortedBy(TimeEntry::id) } }
    }

    override suspend fun purgeDeleted() {
        deleted.clear()
    }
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
