package dev.ridill.bareminimum.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import dev.ridill.bareminimum.core.database.entity.ScheduleWithDays
import dev.ridill.bareminimum.core.database.entity.WorkDayEntity
import dev.ridill.bareminimum.core.database.entity.WorkScheduleEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

/** `work_schedule` and its `work_day` rows. There are few versions, so reads load them all. */
@Dao
public abstract class WorkScheduleDao {

    @Transaction
    @Query("SELECT * FROM work_schedule ORDER BY effective_from")
    public abstract fun observeAll(): Flow<List<ScheduleWithDays>>

    @Transaction
    @Query("SELECT * FROM work_schedule WHERE effective_from <= :date ORDER BY effective_from DESC LIMIT 1")
    public abstract fun observeScheduleOnDate(date: LocalDate): Flow<ScheduleWithDays?>

    @Query("SELECT COUNT(*) FROM work_schedule")
    public abstract suspend fun count(): Int

    @Query("SELECT * FROM work_schedule WHERE effective_from = :effectiveFrom")
    public abstract suspend fun getByEffectiveFrom(effectiveFrom: String): WorkScheduleEntity?

    /** Deletes versions effective after [effectiveFrom] (ISO date); their days cascade. */
    @Query("DELETE FROM work_schedule WHERE effective_from > :effectiveFrom")
    public abstract suspend fun deleteAfter(effectiveFrom: String)

    @Insert
    public abstract suspend fun insertSchedule(schedule: WorkScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract suspend fun upsertDays(days: List<WorkDayEntity>)

    /**
     * Saves [days] as the version effective [effectiveFrom] (ISO date): replaces that version's
     * days if it exists, otherwise inserts a new version. Versions effective after it are deleted,
     * since the saved version replaces them. The `scheduleId` of [days] is ignored.
     */
    @Transaction
    public open suspend fun saveVersion(effectiveFrom: String, days: List<WorkDayEntity>) {
        deleteAfter(effectiveFrom)
        val scheduleId = getByEffectiveFrom(effectiveFrom)?.id
            ?: insertSchedule(WorkScheduleEntity(effectiveFrom = effectiveFrom))
        upsertDays(days.map { it.copy(scheduleId = scheduleId) })
    }

    /** Inserts the version only when there are no versions at all. */
    @Transaction
    public open suspend fun insertIfEmpty(effectiveFrom: String, days: List<WorkDayEntity>) {
        if (count() == 0) saveVersion(effectiveFrom, days)
    }
}
