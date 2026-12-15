package dev.ridill.bareminimum.core.data.repository

import androidx.room.Room
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.InvalidEntryException
import dev.ridill.bareminimum.core.domain.repository.InvalidScheduleException
import dev.ridill.bareminimum.core.model.EntrySource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Instant

/** Repositories against an in-memory Room database (iOS simulator tests). */
internal class RoomRepositoriesTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val database = Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)
    private val entries = OfflineTimeEntryRepository(database.timeEntryDao())
    private val schedules = OfflineWorkScheduleRepository(database.workScheduleDao())

    @AfterTest
    fun closeDatabase() = database.close()

    private fun at(date: String, hour: Int, minute: Int = 0): Instant =
        LocalDateTime(LocalDate.parse(date), kotlinx.datetime.LocalTime(hour, minute)).toInstant(zone)

    @Test
    fun clockInAndOut() = runTest {
        val id = entries.clockIn(at("2026-12-08", 9), zone, "Planning")

        val running = assertNotNull(entries.observeRunning().first())
        assertEquals(id, running.id)
        assertEquals(EntrySource.PUNCH, running.source)

        val stopped = assertNotNull(entries.clockOut(at("2026-12-08", 12)))
        assertEquals(at("2026-12-08", 12), stopped.end)
        assertNull(entries.observeRunning().first())
        assertNull(entries.clockOut(at("2026-12-08", 13)))
    }

    @Test
    fun runningNoteChangesWithoutMarkingTheEntryEdited() = runTest {
        entries.clockIn(at("2026-12-08", 9), zone, "Planning")

        entries.updateRunningNote("Review")

        val running = assertNotNull(entries.observeRunning().first())
        assertEquals("Review", running.note)
        assertNull(running.editedAt)
        assertFailsWith<InvalidEntryException> { entries.updateRunningNote("x".repeat(141)) }
    }

    @Test
    fun onlyOneEntryRuns() = runTest {
        entries.clockIn(at("2026-12-08", 9), zone)

        assertFailsWith<EntryAlreadyRunningException> { entries.clockIn(at("2026-12-08", 10), zone) }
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

    @Test
    fun defaultScheduleIsInsertedOnce() = runTest {
        schedules.ensureDefaultSchedule()
        schedules.ensureDefaultSchedule()

        val versions = schedules.observeSchedules().first()
        assertEquals(1, versions.size)
        assertEquals(ScheduleDefaults.EffectiveFrom, versions.single().effectiveFrom)
        assertEquals(ScheduleDefaults.days(), versions.single().days)
    }

    @Test
    fun savingTwiceOnOneDayUpdatesThatVersionOnly() = runTest {
        schedules.ensureDefaultSchedule()
        val today = LocalDate(2026, 12, 10)
        val days = ScheduleDefaults.days()
        val shorterFriday = days.getValue(DayOfWeek.FRIDAY).copy(breakMinutes = 0)

        schedules.saveSchedule(days + (DayOfWeek.FRIDAY to shorterFriday), today)
        schedules.saveSchedule(days + (DayOfWeek.FRIDAY to shorterFriday.copy(breakMinutes = 15)), today)

        val versions = schedules.observeSchedules().first()
        assertEquals(listOf(ScheduleDefaults.EffectiveFrom, today), versions.map { it.effectiveFrom })
        assertEquals(30, versions[0].days.getValue(DayOfWeek.FRIDAY).breakMinutes)
        assertEquals(15, versions[1].days.getValue(DayOfWeek.FRIDAY).breakMinutes)
    }

    @Test
    fun savingReplacesLaterVersionsButKeepsEarlierOnes() = runTest {
        schedules.ensureDefaultSchedule()
        val days = ScheduleDefaults.days()
        val noBreak = days.mapValues { (_, day) -> day.copy(breakMinutes = 0) }
        schedules.saveSchedule(noBreak, LocalDate(2026, 12, 10))

        schedules.saveSchedule(noBreak.mapValues { (_, day) -> day.copy(breakMinutes = 15) }, LocalDate(2026, 12, 7))

        val versions = schedules.observeSchedules().first()
        assertEquals(listOf(ScheduleDefaults.EffectiveFrom, LocalDate(2026, 12, 7)), versions.map { it.effectiveFrom })
        assertEquals(days, versions[0].days)
        assertEquals(15, versions[1].days.getValue(DayOfWeek.MONDAY).breakMinutes)
    }

    @Test
    fun scheduleNeedsAllSevenValidDays() = runTest {
        val days = ScheduleDefaults.days()

        assertFailsWith<InvalidScheduleException> {
            schedules.saveSchedule(days - DayOfWeek.SUNDAY, LocalDate(2026, 12, 10))
        }
        assertFailsWith<InvalidScheduleException> {
            val broken = days.getValue(DayOfWeek.MONDAY).copy(end = days.getValue(DayOfWeek.MONDAY).start)
            schedules.saveSchedule(days + (DayOfWeek.MONDAY to broken), LocalDate(2026, 12, 10))
        }
    }
}
