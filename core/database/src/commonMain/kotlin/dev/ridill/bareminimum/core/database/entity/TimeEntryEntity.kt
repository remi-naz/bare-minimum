package dev.ridill.bareminimum.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A `time_entry` row. Instants are UTC epoch milliseconds; [localDate] is the ISO date of the
 * start in [zoneId], denormalised for day grouping. See docs/03-data-model.md.
 */
@Entity(
    tableName = "time_entry",
    indices = [
        Index("start_epoch_ms"),
        Index("local_date"),
    ],
)
public data class TimeEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "start_epoch_ms")
    val startEpochMs: Long,
    @ColumnInfo(name = "end_epoch_ms")
    val endEpochMs: Long?,
    @ColumnInfo(name = "zone_id")
    val zoneId: String,
    @ColumnInfo(name = "local_date")
    val localDate: String,
    @ColumnInfo(name = "note", defaultValue = "")
    val note: String,
    @ColumnInfo(name = "source")
    val source: String,
    @ColumnInfo(name = "edited_at_epoch_ms")
    val editedAtEpochMs: Long?,
    @ColumnInfo(name = "deleted_at_epoch_ms")
    val deletedAtEpochMs: Long?,
)
