package dev.ridill.bareminimum.core.data.repository

import dev.ridill.bareminimum.core.data.mapper.toEntity
import dev.ridill.bareminimum.core.data.mapper.toModel
import dev.ridill.bareminimum.core.database.dao.TimeEntryDao
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.core.domain.calc.canSave
import dev.ridill.bareminimum.core.domain.calc.validateEntry
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.InvalidEntryException
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

    override suspend fun clockIn(start: Instant, zone: TimeZone, note: String): Long {
        val entry = TimeEntry(
            id = 0,
            start = start,
            end = null,
            zoneId = zone.id,
            note = note,
            source = EntrySource.PUNCH,
            editedAt = null,
        )
        requireValid(entry, now = start)
        return dao.insertKeepingOneRunning(entry.toEntity()) ?: throw EntryAlreadyRunningException()
    }

    override suspend fun clockOut(end: Instant): TimeEntry? =
        dao.stopRunning(end.toEpochMilliseconds())?.toModel()

    override suspend fun updateRunningNote(note: String) {
        if (note.length > EntryRules.MAX_NOTE_LENGTH) {
            throw InvalidEntryException(listOf(EntryProblem.NoteTooLong))
        }
        dao.updateRunningNote(note)
    }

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

    /** Overlaps are warnings for the editor, so only the entry's own problems are checked here. */
    private fun requireValid(entry: TimeEntry, now: Instant) {
        val problems = validateEntry(start = entry.start, end = entry.end, note = entry.note, now = now)
        if (!canSave(problems)) throw InvalidEntryException(problems.filter { it.blocksSave })
    }
}
