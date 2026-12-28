package dev.ridill.bareminimum.core.domain.repository

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.result.RootError
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * Time entries. Reads are [Flow]s that skip soft-deleted entries; writes are validated with
 * `validateEntry`. The writes Today makes return a [Result]; the others still throw
 * [InvalidEntryException] for blocking problems.
 */
interface TimeEntryRepository {

    /** The running entry, or null. */
    fun observeRunning(): Flow<TimeEntry?>

    /** Entries attributed to dates from [from] to [toInclusive], sorted by start. */
    fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>>

    /** One entry, or null if it does not exist or is deleted. */
    fun observeEntry(id: Long): Flow<TimeEntry?>

    /** The date of the oldest entry, or null when there are none. History stops loading there. */
    fun observeEarliestDate(): Flow<LocalDate?>

    /**
     * Starts a running entry at [start] in [zone] with [note]. Returns the new entry's id, or
     * [TimeEntryError.AlreadyRunning] when one is running.
     */
    suspend fun clockIn(start: Instant, zone: TimeZone, note: String = ""): Result<Long, TimeEntryError>

    /**
     * Ends the running entry and its open break at [end], never before its start, and sets its note
     * to [note] unless that is null. All of it is saved, or none of it. Returns the stopped entry, or
     * [TimeEntryError.NotRunning].
     */
    suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError>

    /**
     * Sets the note of the running entry without marking it edited (the note field on Today).
     * Does nothing when no entry is running.
     */
    suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError>

    /** Opens a break of the running entry at [start]. */
    suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError>

    /** Ends the open break of the running entry at [end]. */
    suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError>

    /** Adds a finished entry by hand (`source = MANUAL`). Returns its id. */
    suspend fun addManual(start: Instant, end: Instant, zone: TimeZone, note: String, now: Instant): Long

    /**
     * Saves changes to an existing entry and marks it edited at [now]. Its date follows the new
     * start in the entry's own zone. Throws [EntryAlreadyRunningException] if the change would
     * leave two entries running.
     */
    suspend fun update(entry: TimeEntry, now: Instant)

    /** Soft-deletes an entry so it can be restored with [restore] (Undo). */
    suspend fun delete(id: Long, now: Instant)

    /** Undoes [delete]. Throws [EntryAlreadyRunningException] if restoring would add a second running entry. */
    suspend fun restore(id: Long)

    /** Removes soft-deleted entries for good. Run on launch. */
    suspend fun purgeDeleted()
}

/** Why a write of [TimeEntryRepository] failed. */
sealed interface TimeEntryError : RootError {
    /** Another entry is already running. */
    data object AlreadyRunning : TimeEntryError

    /** No entry is running. */
    data object NotRunning : TimeEntryError

    /** The running entry already has an open break. */
    data object BreakAlreadyOpen : TimeEntryError

    /** The running entry has no open break. */
    data object NoOpenBreak : TimeEntryError

    /** The entry has problems that block saving. */
    data class InvalidEntry(val problems: List<EntryProblem>) : TimeEntryError

    /** The database could not be read or written. */
    data object Storage : TimeEntryError
}

/** Another entry is already running. */
class EntryAlreadyRunningException : IllegalStateException("An entry is already running")

/** The entry has problems that block saving. */
class InvalidEntryException(val problems: List<EntryProblem>) :
    IllegalArgumentException("Invalid entry: $problems")
