package dev.ridill.bareminimum.core.data.mapper

import dev.ridill.bareminimum.core.database.entity.TimeEntryEntity
import dev.ridill.bareminimum.core.domain.calc.localDateOf
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlin.time.Instant

internal fun TimeEntryEntity.toModel(): TimeEntry = TimeEntry(
    id = id,
    start = Instant.fromEpochMilliseconds(startEpochMs),
    end = endEpochMs?.let(Instant::fromEpochMilliseconds),
    zoneId = zoneId,
    note = note,
    source = EntrySource.valueOf(source),
    editedAt = editedAtEpochMs?.let(Instant::fromEpochMilliseconds),
)

/** `local_date` is derived from the start in the entry's zone. */
internal fun TimeEntry.toEntity(deletedAtEpochMs: Long? = null): TimeEntryEntity = TimeEntryEntity(
    id = id,
    startEpochMs = start.toEpochMilliseconds(),
    endEpochMs = end?.toEpochMilliseconds(),
    zoneId = zoneId,
    localDate = localDateOf(start, zoneId).toString(),
    note = note,
    source = source.name,
    editedAtEpochMs = editedAt?.toEpochMilliseconds(),
    deletedAtEpochMs = deletedAtEpochMs,
)
