package dev.ridill.bareminimum.core.data.repository

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.data.mapper.toEntity
import dev.ridill.bareminimum.core.data.mapper.toModel
import dev.ridill.bareminimum.core.database.dao.TimeEntryDao
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.core.domain.calc.canSave
import dev.ridill.bareminimum.core.domain.calc.validateEntry
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.InvalidEntryException
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** [TimeEntryRepository] backed by Room. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class OfflineTimeEntryRepository(
    private val dao: TimeEntryDao,
) : TimeEntryRepository {

    override fun observeRunning(): Flow<TimeEntry?> =
        dao.observeRunning().mapLatest { it?.toModel() }

    override fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>> =
        dao.observeBetween(from.toString(), toInclusive.toString())
            .mapLatest { entities -> entities.map { it.toModel() } }

    override fun observeEntry(id: Long): Flow<TimeEntry?> =
        dao.observeById(id).mapLatest { it?.toModel() }

    override fun observeEarliestDate(): Flow<LocalDate?> =
        dao.observeEarliestDate().mapLatest { it?.let(LocalDate::parse) }

    override suspend fun clockIn(start: Instant, zone: TimeZone, note: String): Result<Long, TimeEntryError> {
        val entry = TimeEntry(
            id = 0,
            start = start,
            end = null,
            zoneId = zone.id,
            note = note,
            source = EntrySource.PUNCH,
            editedAt = null,
        )
        blockingProblems(entry, now = start)?.let { return it }
        return storing("Clocking in failed") {
            dao.insertKeepingOneRunning(entry.toEntity())
                ?.let { Result.Success(it) }
                ?: Result.Error(TimeEntryError.AlreadyRunning, "An entry is already running")
        }
    }

    override suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError> =
        storing("Clocking out failed") {
            val stopped = dao.stopRunningIfValid(end.toEpochMilliseconds(), note) { stopped ->
                clockOutProblems(stopped.toModel(), end).isEmpty()
            }
            if (stopped != null) return@storing Result.Success(stopped.toModel())
            // Refused or none running: read once more to tell which (REQ-TODAY-061).
            val running = dao.getRunning()?.toModel()
                ?: return@storing Result.Error(TimeEntryError.NotRunning, "No entry is running")
            val problems = clockOutProblems(running.copy(end = maxOf(end, running.start), note = note ?: running.note), end)
            Result.Error(TimeEntryError.InvalidEntry(problems), "Invalid entry: $problems")
        }

    override suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError> {
        if (note.length > EntryRules.MAX_NOTE_LENGTH) {
            return Result.Error(TimeEntryError.InvalidEntry(listOf(EntryProblem.NoteTooLong)), "The note is too long")
        }
        return storing("Saving the note failed") {
            dao.updateRunningNote(note)
            Result.Success(Unit)
        }
    }

    // Breaks have no table yet: the breaks tech spec (timer/breaks.md) designs their storage. Until
    // then a break cannot be saved, and Today shows its "Couldn't start the break" message.
    override suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError> =
        Result.Error(TimeEntryError.Storage, "Breaks are not stored yet")

    override suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError> =
        Result.Error(TimeEntryError.Storage, "Breaks are not stored yet")

    override suspend fun addManual(
        start: Instant,
        end: Instant,
        zone: TimeZone,
        note: String,
        now: Instant,
    ): Long {
        val entry = TimeEntry(
            id = 0,
            start = start,
            end = end,
            zoneId = zone.id,
            note = note,
            source = EntrySource.MANUAL,
            editedAt = null,
        )
        requireValid(entry, now)
        return requireNotNull(dao.insertKeepingOneRunning(entry.toEntity()))
    }

    override suspend fun update(entry: TimeEntry, now: Instant) {
        requireValid(entry, now)
        val updated = dao.updateKeepingOneRunning(entry.copy(editedAt = now).toEntity())
        if (!updated) throw EntryAlreadyRunningException()
    }

    override suspend fun delete(id: Long, now: Instant) {
        dao.markDeleted(id, now.toEpochMilliseconds())
    }

    override suspend fun restore(id: Long) {
        if (!dao.restoreKeepingOneRunning(id)) throw EntryAlreadyRunningException()
    }

    override suspend fun purgeDeleted() {
        dao.purgeDeleted()
    }

    private fun blockingProblems(entry: TimeEntry, now: Instant): Result.Error<Nothing, TimeEntryError>? {
        val problems = validateEntry(start = entry.start, end = entry.end, note = entry.note, now = now)
            .filter { it.blocksSave }
        return if (problems.isEmpty()) null else Result.Error(TimeEntryError.InvalidEntry(problems), "Invalid entry: $problems")
    }

    /**
     * The problems that stop a clock out. An end before the start is clamped to the start by the DAO,
     * so only the entry running over 24 hours and a note that is too long can block (ARCH-23).
     */
    private fun clockOutProblems(stopped: TimeEntry, now: Instant): List<EntryProblem> =
        validateEntry(start = stopped.start, end = stopped.end, note = stopped.note, now = now)
            .filter { it.blocksSave && it != EntryProblem.EndBeforeStart }

    private suspend inline fun <D> storing(
        failureMessage: String,
        write: () -> Result<D, TimeEntryError>,
    ): Result<D, TimeEntryError> =
        try {
            write()
        } catch (e: CancellationException) {
            // A closed database also throws a CancellationException; only the caller's own
            // cancellation may propagate, anything else is a storage failure (DEV-87).
            currentCoroutineContext().ensureActive()
            Result.Error(TimeEntryError.Storage, e.message ?: failureMessage)
        } catch (e: Exception) {
            Result.Error(TimeEntryError.Storage, e.message ?: failureMessage)
        }

    /** Overlaps are warnings for the editor, so only the entry's own problems are checked here. */
    private fun requireValid(entry: TimeEntry, now: Instant) {
        val problems = validateEntry(start = entry.start, end = entry.end, note = entry.note, now = now)
        if (!canSave(problems)) throw InvalidEntryException(problems.filter { it.blocksSave })
    }
}
