package dev.ridill.bareminimum.core.domain.repository

import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * Time entries. Reads are [Flow]s that skip soft-deleted entries; writes are validated with
 * `validateEntry` and throw [InvalidEntryException] for blocking problems.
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
     * Starts a running entry at [start] in [zone]. Throws [EntryAlreadyRunningException] when one
     * is running. Returns the new entry's id.
     */
    suspend fun clockIn(start: Instant, zone: TimeZone, note: String = ""): Long

    /** Ends the running entry at [end]. Returns the stopped entry, or null if none was running. */
    suspend fun clockOut(end: Instant): TimeEntry?

    /**
     * Sets the note of the running entry without marking it edited (the note field on Today).
     * Does nothing when no entry is running. Throws [InvalidEntryException] when the note is too long.
     */
    suspend fun updateRunningNote(note: String)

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

/** Another entry is already running. */
class EntryAlreadyRunningException : IllegalStateException("An entry is already running")

/** The entry has problems that block saving. */
class InvalidEntryException(val problems: List<EntryProblem>) :
    IllegalArgumentException("Invalid entry: $problems")
