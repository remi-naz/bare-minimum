package dev.ridill.bareminimum.core.data.repository

import androidx.room.Room
import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import dev.ridill.bareminimum.core.domain.repository.InvalidEntryException
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.model.EntrySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

/** Repositories against an in-memory Room database (iOS simulator tests). */
internal class RoomRepositoriesTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val database = Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)
    private val entries = OfflineTimeEntryRepository(database.timeEntryDao())

    @AfterTest
    fun closeDatabase() = database.close()

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), kotlinx.datetime.LocalTime(hour, minute)).toInstant(zone)

    private fun <D> Result<D, TimeEntryError>.data(): D =
        assertIs<Result.Success<D, TimeEntryError>>(this, "Expected success, got $this").data

    private fun Result<*, TimeEntryError>.error(): TimeEntryError =
        assertIs<Result.Error<*, TimeEntryError>>(this, "Expected an error, got $this").error

    /** T-TODAY-073 · REQ-TODAY-001, REQ-TODAY-003 */
    @Test
    fun tToday073ClockInStoresAPunchEntryAndOnlyOneCanRun() = runTest {
        val id = entries.clockIn(at("2026-12-09", 14), zone, "Planning").data()

        val running = assertNotNull(entries.observeRunning().first())
        assertEquals(id, running.id)
        assertNull(running.end)
        assertEquals(EntrySource.PUNCH, running.source)
        assertEquals("Europe/Berlin", running.zoneId)
        assertEquals("Planning", running.note)
        val wednesday = LocalDate(2026, 12, 9)
        assertEquals(listOf(id), entries.observeEntriesBetween(wednesday, wednesday).first().map { it.id })

        assertEquals(TimeEntryError.AlreadyRunning, entries.clockIn(at("2026-12-09", 15), zone).error())
        assertEquals(1, entries.observeEntriesBetween(wednesday, wednesday).first().size)
    }

    /** T-TODAY-074 · REQ-TODAY-002, REQ-TODAY-011 */
    @Test
    fun tToday074ClockOutStoresTheEndAndTheNoteTogether() = runTest {
        entries.clockIn(at("2026-12-09", 9), zone, "Planning").data()

        val stopped = entries.clockOut(at("2026-12-09", 14), "Wrap up").data()

        assertEquals(at("2026-12-09", 14), stopped.end)
        assertEquals("Wrap up", stopped.note)
        assertNull(entries.observeRunning().first())

        entries.clockIn(at("2026-12-09", 15), zone, "Planning").data()
        assertEquals("Planning", entries.clockOut(at("2026-12-09", 16), null).data().note)

        assertEquals(TimeEntryError.NotRunning, entries.clockOut(at("2026-12-09", 17), null).error())
    }

    /** T-TODAY-075 · REQ-TODAY-008 */
    @Test
    fun tToday075AClockOutBeforeTheStartStoresAnEndEqualToTheStart() = runTest {
        entries.clockIn(at("2026-12-09", 15), zone).data()

        val stopped = entries.clockOut(at("2026-12-09", 14), null).data()

        assertEquals(at("2026-12-09", 15), stopped.end)
    }

    /** T-TODAY-076 · REQ-TODAY-012 */
    @Test
    fun tToday076SavingTheNoteDoesNotMarkTheEntryAsEdited() = runTest {
        entries.clockIn(at("2026-12-09", 9), zone).data()

        entries.updateRunningNote("Fix bug").data()

        val running = assertNotNull(entries.observeRunning().first())
        assertEquals("Fix bug", running.note)
        assertNull(running.editedAt)
    }

    // Existing test, kept: a note longer than 140 characters is not saved.
    @Test
    fun aRunningNoteLongerThan140CharactersIsRejected() = runTest {
        entries.clockIn(at("2026-12-09", 9), zone).data()

        assertIs<TimeEntryError.InvalidEntry>(entries.updateRunningNote("x".repeat(141)).error())
    }

    /** T-TODAY-087 · REQ-TODAY-056 */
    @Test
    fun tToday087ClockOutIsRefusedForAnEntryOver24HoursInOneStep() = runTest {
        val end = at("2026-12-09", 14)
        entries.clockIn(end - 25.hours, zone).data()

        val error = entries.clockOut(end, null).error()

        assertEquals(TimeEntryError.InvalidEntry(listOf(EntryProblem.TooLong)), error)
        assertNull(assertNotNull(entries.observeRunning().first()).end)

        // The DAO checks and writes in one transaction: a refusal writes nothing.
        assertNull(database.timeEntryDao().stopRunningIfValid(end.toEpochMilliseconds(), null) { false })
        assertNull(assertNotNull(entries.observeRunning().first()).end)

        // 23 hours is fine and returns the ended entry.
        val running = assertNotNull(entries.observeRunning().first())
        entries.update(running.copy(start = end - 23.hours), now = end)
        assertEquals(end, entries.clockOut(end, null).data().end)
    }

    /** T-TODAY-088 · VAL-TODAY-001 */
    @Test
    fun tToday088ClockInRefusesANoteOver140Characters() = runTest {
        assertEquals(
            TimeEntryError.InvalidEntry(listOf(EntryProblem.NoteTooLong)),
            entries.clockIn(at("2026-12-09", 9), zone, "x".repeat(141)).error(),
        )
        assertNull(entries.observeRunning().first())

        entries.clockIn(at("2026-12-09", 9), zone, "x".repeat(140)).data()

        assertEquals("x".repeat(140), assertNotNull(entries.observeRunning().first()).note)
    }

    /** T-TODAY-089 · ERR-TODAY-002, ERR-TODAY-003, ERR-TODAY-006 */
    @Test
    fun tToday089ADatabaseFailureComesBackAsAStorageError() = runTest {
        database.close()

        assertEquals(TimeEntryError.Storage, entries.clockIn(at("2026-12-09", 9), zone, "Planning").error())
        assertEquals(TimeEntryError.Storage, entries.clockOut(at("2026-12-09", 14), null).error())
        assertEquals(TimeEntryError.Storage, entries.updateRunningNote("Draft").error())
    }

    /** T-TODAY-051 · REQ-TODAY-025 */
    @Test
    fun tToday051EntriesWithTheSameStartKeepTheOrderTheyWereAdded() = runTest {
        val now = at("2026-12-09", 20)
        entries.addManual(at("2026-12-09", 10), at("2026-12-09", 11), zone, "first", now)
        entries.addManual(at("2026-12-09", 10), at("2026-12-09", 10, 30), zone, "second", now)

        val wednesday = LocalDate(2026, 12, 9)
        val today = entries.observeEntriesBetween(wednesday, wednesday).first()

        assertEquals(listOf("first", "second"), today.map { it.note })
    }

    @Test
    fun entriesAreGroupedByTheirStartDate() = runTest {
        entries.addManual(at("2026-12-07", 22), at("2026-12-08", 2), zone, "", now = at("2026-12-09", 9))
        entries.addManual(at("2026-12-08", 9), at("2026-12-08", 17), zone, "", now = at("2026-12-09", 9))

        val monday = entries.observeEntriesBetween(LocalDate(2026, 12, 7), LocalDate(2026, 12, 7)).first()
        val both = entries.observeEntriesBetween(LocalDate(2026, 12, 7), LocalDate(2026, 12, 8)).first()

        assertEquals(1, monday.size)
        assertEquals(EntrySource.MANUAL, monday.single().source)
        assertEquals(2, both.size)
        assertEquals(LocalDate(2026, 12, 7), entries.observeEarliestDate().first())
    }

    @Test
    fun invalidEntriesAreRejected() = runTest {
        assertFailsWith<InvalidEntryException> {
            entries.addManual(at("2026-12-08", 12), at("2026-12-08", 11), zone, "", now = at("2026-12-09", 9))
        }
    }

    @Test
    fun updateMarksTheEntryEdited() = runTest {
        val id = entries.addManual(at("2026-12-08", 9), at("2026-12-08", 17), zone, "", now = at("2026-12-09", 9))
        val entry = assertNotNull(entries.observeEntry(id).first())

        entries.update(entry.copy(note = "Fixed"), now = at("2026-12-09", 10))

        val updated = assertNotNull(entries.observeEntry(id).first())
        assertEquals("Fixed", updated.note)
        assertEquals(at("2026-12-09", 10), updated.editedAt)
    }

    @Test
    fun deleteRestoreAndPurge() = runTest {
        val id = entries.addManual(at("2026-12-08", 9), at("2026-12-08", 17), zone, "", now = at("2026-12-09", 9))

        entries.delete(id, now = at("2026-12-09", 10))
        assertNull(entries.observeEntry(id).first())

        entries.restore(id)
        assertNotNull(entries.observeEntry(id).first())

        entries.delete(id, now = at("2026-12-09", 11))
        entries.purgeDeleted()
        entries.restore(id)
        assertNull(entries.observeEntry(id).first())
    }
}
