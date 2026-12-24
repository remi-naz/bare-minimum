package dev.ridill.bareminimum.core.data.repository

import androidx.room.Room
import androidx.sqlite.SQLiteException
import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.database.BareMinimumDatabase
import dev.ridill.bareminimum.core.database.build
import dev.ridill.bareminimum.core.database.dao.WorkScheduleDao
import dev.ridill.bareminimum.core.database.entity.WorkDayEntity
import dev.ridill.bareminimum.core.database.entity.WorkScheduleEntity
import dev.ridill.bareminimum.core.domain.calc.DEFAULT_9_TO_5
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** The schedule repository against an in-memory Room database (iOS simulator tests, DEV-64). */
internal class OfflineWorkScheduleRepositoryTest {

    private val database = Room.inMemoryDatabaseBuilder<BareMinimumDatabase>().build(Dispatchers.IO)
    private val schedules = OfflineWorkScheduleRepository(database.workScheduleDao())

    @AfterTest
    fun closeDatabase() = database.close()

    private suspend fun versions() = schedules.observeSchedules().first()

    private fun nineToFive(breakDuration: Duration? = 30.minutes) =
        DayTiming(LocalTime(9, 0), LocalTime(17, 0), breakDuration)

    /** T-SCHED-047 · REQ-SCHED-021 */
    @Test
    fun tSched047SavingUpdatesTheSameDateAddsANewOneDropsLaterVersionsAndKeepsEarlierOnes() = runTest {
        schedules.ensureDefaultSchedule()
        schedules.saveSchedule(Weekdays, DefaultTimings, LocalDate(2026, 12, 14))

        schedules.saveSchedule(Weekdays, DefaultTimings, LocalDate(2026, 12, 7))
        val friday15 = DefaultTimings + (DayOfWeek.FRIDAY to nineToFive(15.minutes))
        schedules.saveSchedule(Weekdays, friday15, LocalDate(2026, 12, 7))

        val versions = versions()
        assertEquals(listOf(ScheduleDefaults.EffectiveFrom, LocalDate(2026, 12, 7)), versions.map { it.effectiveFrom })
        assertEquals(ScheduleDefaults.days(), versions[0].days)
        assertEquals(15, versions[1].days.getValue(DayOfWeek.FRIDAY).breakMinutes)
        versions.forEach { assertEquals(DayOfWeek.entries.toSet(), it.days.keys, "${it.effectiveFrom}") }
    }

    /** T-SCHED-048 · REQ-SCHED-022, REQ-SCHED-036, REQ-SCHED-010, REQ-SCHED-043 */
    @Test
    fun tSched048DaysOffKeepTheirHoursAndInvalidDayOffHoursAreStoredAsTheDefault() = runTest {
        val monday = DayOfWeek.MONDAY
        val timings = mapOf(
            monday to nineToFive(breakDuration = Duration.ZERO),
            DayOfWeek.FRIDAY to DayTiming(LocalTime(10, 0), LocalTime(14, 0), breakDuration = 240.minutes),
            DayOfWeek.SATURDAY to DayTiming(LocalTime(10, 0), LocalTime(14, 0), breakDuration = Duration.ZERO),
            DayOfWeek.SUNDAY to DayTiming(LocalTime(17, 0), LocalTime(9, 0), breakDuration = 30.minutes),
        )

        schedules.saveSchedule(setOf(monday), timings, LocalDate(2026, 12, 7))

        val days = versions().single().days
        assertEquals(
            WorkDay(DayOfWeek.FRIDAY, isWorking = false, LocalTime(9, 0), LocalTime(17, 0), breakMinutes = 30),
            days[DayOfWeek.FRIDAY],
        )
        assertEquals(
            WorkDay(DayOfWeek.SATURDAY, isWorking = false, LocalTime(10, 0), LocalTime(14, 0), breakMinutes = 0),
            days[DayOfWeek.SATURDAY],
        )
        assertEquals(
            WorkDay(DayOfWeek.SUNDAY, isWorking = false, LocalTime(9, 0), LocalTime(17, 0), breakMinutes = 30),
            days[DayOfWeek.SUNDAY],
        )
        assertEquals(0, days.getValue(monday).breakMinutes)

        schedules.saveSchedule(setOf(monday), timings - DayOfWeek.SUNDAY, LocalDate(2026, 12, 7))

        assertEquals(
            WorkDay(DayOfWeek.SUNDAY, isWorking = false, LocalTime(9, 0), LocalTime(17, 0), breakMinutes = 30),
            versions().single().days[DayOfWeek.SUNDAY],
        )
    }

    /** T-SCHED-049 · ERR-SCHED-001 */
    @Test
    fun tSched049AnInvalidWorkingDayIsRejectedWithAResultAndNothingIsStored() = runTest {
        schedules.ensureDefaultSchedule()
        val timings = mapOf(
            DayOfWeek.MONDAY to DayTiming(LocalTime(9, 0), LocalTime(9, 0), breakDuration = null),
            DayOfWeek.TUESDAY to nineToFive(breakDuration = 480.minutes),
        )

        val result = schedules.saveSchedule(
            setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY),
            timings,
            LocalDate(2026, 12, 7),
        )

        val error = assertIs<Result.Error<Unit, ScheduleError>>(result)
        assertEquals(
            ScheduleError.InvalidSchedule(
                mapOf(
                    DayOfWeek.MONDAY to listOf(WorkDayProblem.EndNotAfterStart),
                    DayOfWeek.TUESDAY to listOf(WorkDayProblem.BreakTooLong),
                ),
            ),
            error.error,
        )
        assertEquals(listOf(ScheduleDefaults.EffectiveFrom), versions().map { it.effectiveFrom })
    }

    /** T-SCHED-050 · ERR-SCHED-002 (optional) */
    @Test
    fun tSched050AStorageErrorWhileSavingReturnsAnErrorResult() = runTest {
        val schedules = OfflineWorkScheduleRepository(FailingWorkScheduleDao(database.workScheduleDao()))

        val result = schedules.saveSchedule(Weekdays, DefaultTimings, LocalDate(2026, 12, 7))

        val error = assertIs<Result.Error<Unit, ScheduleError>>(result)
        assertEquals(ScheduleError.Storage, error.error)
    }

    /** T-SCHED-051 · REQ-SCHED-039, REQ-SCHED-040 */
    @Test
    fun tSched051TheDefaultScheduleIsStoredOnceAndOnlyWhenNothingIsStored() = runTest {
        assertIs<Result.Success<Unit, ScheduleError>>(schedules.ensureDefaultSchedule())
        assertIs<Result.Success<Unit, ScheduleError>>(schedules.ensureDefaultSchedule())

        val defaultOnly = versions().single()
        assertEquals(ScheduleDefaults.EffectiveFrom, defaultOnly.effectiveFrom)
        assertEquals(ScheduleDefaults.days(), defaultOnly.days)
    }

    /** T-SCHED-051 · REQ-SCHED-039 (a version already stored) */
    @Test
    fun tSched051TheDefaultScheduleIsNotStoredWhenAVersionExists() = runTest {
        schedules.saveSchedule(Weekdays, DefaultTimings, LocalDate(2026, 12, 7))

        assertIs<Result.Success<Unit, ScheduleError>>(schedules.ensureDefaultSchedule())
        assertIs<Result.Success<Unit, ScheduleError>>(schedules.ensureDefaultSchedule())

        assertEquals(listOf(LocalDate(2026, 12, 7)), versions().map { it.effectiveFrom })
    }
}

private val Weekdays = DayOfWeek.entries.toSet() - setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
private val DefaultTimings = DayOfWeek.entries.associateWith { DayTiming.DEFAULT_9_TO_5 }

/**
 * Fails every save as a full disk would. A closed database can't stand in for that: Room then cancels
 * the call, and a cancellation is rethrown, not returned as an error (DEV-86, DEV-87).
 */
private class FailingWorkScheduleDao(private val dao: WorkScheduleDao) : WorkScheduleDao() {
    override suspend fun deleteAfter(effectiveFrom: String) = throw SQLiteException("Disk full")

    override fun observeAll() = dao.observeAll()
    override fun observeScheduleOnDate(date: LocalDate) = dao.observeScheduleOnDate(date)
    override suspend fun count() = dao.count()
    override suspend fun getByEffectiveFrom(effectiveFrom: String) = dao.getByEffectiveFrom(effectiveFrom)
    override suspend fun insertSchedule(schedule: WorkScheduleEntity) = dao.insertSchedule(schedule)
    override suspend fun upsertDays(days: List<WorkDayEntity>) = dao.upsertDays(days)
}
