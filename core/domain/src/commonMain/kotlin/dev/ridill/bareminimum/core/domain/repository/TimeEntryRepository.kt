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
public interface TimeEntryRepository {

    /** The running entry, or null. */
    public fun observeRunning(): Flow<TimeEntry?>

    /** Entries attributed to dates from [from] to [toInclusive], sorted by start. */
    public fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>>

    /** One entry, or null if it does not exist or is deleted. */
    public fun observeEntry(id: Long): Flow<TimeEntry?>

    /** The date of the oldest entry, or null when there are none. History stops loading there. */
    public fun observeEarliestDate(): Flow<LocalDate?>

    /**
     * Starts a running entry at [start] in [zone] with [note]. Returns the new entry's id, or
     * [TimeEntryError.AlreadyRunning] when one is running.
     */
    public suspend fun clockIn(start: Instant, zone: TimeZone, note: String = ""): Result<Long, TimeEntryError>

    /**
     * Ends the running entry and its open break at [end], never before its start, and sets its note
     * to [note] unless that is null. All of it is saved, or none of it. Returns the stopped entry, or
     * [TimeEntryError.NotRunning].
     */
    public suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError>

    /**
     * Sets the note of the running entry without marking it edited (the note field on Today).
     * Does nothing when no entry is running.
     */
    public suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError>

    /** Opens a break of the running entry at [start]. */
    public suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError>

    /** Ends the open break of the running entry at [end]. */
    public suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError>

    /** Adds a finished entry by hand (`source = MANUAL`). Returns its id. */
    public suspend fun addManual(start: Instant, end: Instant, zone: TimeZone, note: String, now: Instant): Long

    /**
     * Saves changes to an existing entry and marks it edited at [now]. Its date follows the new
     * start in the entry's own zone. Throws [EntryAlreadyRunningException] if the change would
     * leave two entries running.
     */
    public suspend fun update(entry: TimeEntry, now: Instant)

    /** Soft-deletes an entry so it can be restored with [restore] (Undo). */
    public suspend fun delete(id: Long, now: Instant)

    /** Undoes [delete]. Throws [EntryAlreadyRunningException] if restoring would add a second running entry. */
    public suspend fun restore(id: Long)

    /** Removes soft-deleted entries for good. Run on launch. */
    public suspend fun purgeDeleted()
}

/** Why a write of [TimeEntryRepository] failed. */
public sealed interface TimeEntryError : RootError {
    /** Another entry is already running. */
    public data object AlreadyRunning : TimeEntryError

    /** No entry is running. */
    public data object NotRunning : TimeEntryError

    /** The running entry already has an open break. */
    public data object BreakAlreadyOpen : TimeEntryError

    /** The running entry has no open break. */
    public data object NoOpenBreak : TimeEntryError

    /** The entry has problems that block saving. */
    public data class InvalidEntry(val problems: List<EntryProblem>) : TimeEntryError

    /** The database could not be read or written. */
    public data object Storage : TimeEntryError
}

/** Another entry is already running. */
public class EntryAlreadyRunningException : IllegalStateException("An entry is already running")

/** The entry has problems that block saving. */
public class InvalidEntryException(public val problems: List<EntryProblem>) :
    IllegalArgumentException("Invalid entry: $problems")
