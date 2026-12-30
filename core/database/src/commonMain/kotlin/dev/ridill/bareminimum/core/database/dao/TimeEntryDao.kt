package dev.ridill.bareminimum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import dev.ridill.bareminimum.core.database.entity.TimeEntryEntity
import kotlinx.coroutines.flow.Flow

/** `time_entry`. Queries skip soft-deleted rows unless they say otherwise. */
@Dao
public abstract class TimeEntryDao {

    @Query("SELECT * FROM time_entry WHERE end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL LIMIT 1")
    public abstract fun observeRunning(): Flow<TimeEntryEntity?>

    @Query("SELECT * FROM time_entry WHERE end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL LIMIT 1")
    public abstract suspend fun getRunning(): TimeEntryEntity?

    /** [fromDate] and [toDate] are ISO dates, both inclusive. */
    @Query(
        """
        SELECT * FROM time_entry
        WHERE local_date BETWEEN :fromDate AND :toDate AND deleted_at_epoch_ms IS NULL
        ORDER BY start_epoch_ms, id
        """,
    )
    public abstract fun observeBetween(fromDate: String, toDate: String): Flow<List<TimeEntryEntity>>

    @Query("SELECT * FROM time_entry WHERE id = :id AND deleted_at_epoch_ms IS NULL")
    public abstract fun observeById(id: Long): Flow<TimeEntryEntity?>

    /** Includes soft-deleted rows. */
    @Query("SELECT * FROM time_entry WHERE id = :id")
    public abstract suspend fun getById(id: Long): TimeEntryEntity?

    @Query("SELECT MIN(local_date) FROM time_entry WHERE deleted_at_epoch_ms IS NULL")
    public abstract fun observeEarliestDate(): Flow<String?>

    @Insert
    public abstract suspend fun insert(entry: TimeEntryEntity): Long

    @Update
    public abstract suspend fun update(entry: TimeEntryEntity)

    /** Sets the note of the running entry, if there is one. */
    @Query("UPDATE time_entry SET note = :note WHERE end_epoch_ms IS NULL AND deleted_at_epoch_ms IS NULL")
    public abstract suspend fun updateRunningNote(note: String)

    @Query("UPDATE time_entry SET deleted_at_epoch_ms = :deletedAtEpochMs WHERE id = :id")
    public abstract suspend fun markDeleted(id: Long, deletedAtEpochMs: Long?)

    @Query("DELETE FROM time_entry WHERE deleted_at_epoch_ms IS NOT NULL")
    public abstract suspend fun purgeDeleted()

    /**
     * Inserts [entry] unless it is running and another entry is already running. Returns the new
     * id, or null when it was not inserted.
     */
    @Transaction
    public open suspend fun insertKeepingOneRunning(entry: TimeEntryEntity): Long? {
        if (entry.endEpochMs == null && getRunning() != null) return null
        return insert(entry)
    }

    /**
     * Updates [entry] unless that would leave two running entries. Returns false when it was not
     * updated.
     */
    @Transaction
    public open suspend fun updateKeepingOneRunning(entry: TimeEntryEntity): Boolean {
        if (entry.endEpochMs == null && entry.deletedAtEpochMs == null) {
            val running = getRunning()
            if (running != null && running.id != entry.id) return false
        }
        update(entry)
        return true
    }

    /**
     * Sets the end of the running entry, and its note unless [note] is null, but only when [isValid]
     * accepts the entry as it would be stored. The check and the write share one transaction, so the
     * entry cannot change between them (TECH-TODAY-017). Returns the updated row, or null when none
     * was running or [isValid] refused it.
     */
    @Transaction
    public open suspend fun stopRunningIfValid(
        endEpochMs: Long,
        note: String?,
        isValid: (TimeEntryEntity) -> Boolean,
    ): TimeEntryEntity? {
        val running = getRunning() ?: return null
        val stopped = running.copy(
            endEpochMs = maxOf(endEpochMs, running.startEpochMs),
            note = note ?: running.note,
        )
        if (!isValid(stopped)) return null
        update(stopped)
        return stopped
    }

    /** Clears the soft delete of [id] unless that would leave two running entries. */
    @Transaction
    public open suspend fun restoreKeepingOneRunning(id: Long): Boolean {
        val entry = getById(id) ?: return true
        return updateKeepingOneRunning(entry.copy(deletedAtEpochMs = null))
    }
}
