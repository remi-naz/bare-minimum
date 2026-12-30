package dev.ridill.bareminimum.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/** A schedule version (`work_schedule`). [effectiveFrom] is an ISO date. */
@Entity(
    tableName = "work_schedule",
    indices = [Index("effective_from", unique = true)],
)
public data class WorkScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "effective_from")
    val effectiveFrom: String,
)

/** One weekday of a schedule version (`work_day`). Every schedule has exactly 7 rows. */
@Entity(
    tableName = "work_day",
    primaryKeys = ["schedule_id", "day_of_week"],
    foreignKeys = [
        ForeignKey(
            entity = WorkScheduleEntity::class,
            parentColumns = ["id"],
            childColumns = ["schedule_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
public data class WorkDayEntity(
    @ColumnInfo(name = "schedule_id")
    val scheduleId: Long,
    /** ISO day number: 1 = Monday ... 7 = Sunday. */
    @ColumnInfo(name = "day_of_week")
    val dayOfWeek: Int,
    @ColumnInfo(name = "is_working")
    val isWorking: Boolean,
    @ColumnInfo(name = "start_minute")
    val startMinute: Int,
    @ColumnInfo(name = "end_minute")
    val endMinute: Int,
    @ColumnInfo(name = "break_minutes")
    val breakMinutes: Int,
)

/** A schedule version with its 7 weekdays. */
public data class ScheduleWithDays(
    @Embedded
    val schedule: WorkScheduleEntity,
    @Relation(parentColumn = "id", entityColumn = "schedule_id")
    val days: List<WorkDayEntity>,
)
