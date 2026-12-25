package dev.ridill.bareminimum.core.domain.usecase

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

internal class InitializeAppDataUseCaseTest {

    private val schedules = RecordingScheduleRepository()
    private val entries = RecordingEntryRepository()
    private val useCase = InitializeAppDataUseCase(schedules, entries)

    /** T-SCHED-052 · REQ-SCHED-041 */
    @Test
    fun tSched052AFailedDefaultScheduleStoreDoesNotStopLaunchHousekeeping() = runTest {
        schedules.ensureDefaultError = Result.Error(ScheduleError.Storage, "Disk full")

        useCase()

        assertEquals(1, entries.purgeCalls)
        assertFalse(schedules.defaultStored)

        schedules.ensureDefaultError = null
        useCase()

        assertTrue(schedules.defaultStored)
        assertEquals(2, entries.purgeCalls)
    }
}

private class RecordingScheduleRepository : WorkScheduleRepository {
    var ensureDefaultError: Result.Error<Unit, ScheduleError>? = null
    var defaultStored = false
        private set

    override suspend fun ensureDefaultSchedule(): Result<Unit, ScheduleError> {
        ensureDefaultError?.let { return it }
        defaultStored = true
        return Result.Success(Unit)
    }

    override fun getScheduleOnDate(date: LocalDate): Flow<WorkSchedule?> = unused()

    override fun observeSchedules(): Flow<List<WorkSchedule>> = unused()

    override suspend fun saveSchedule(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming>,
        effectiveFrom: LocalDate,
    ): Result<Unit, ScheduleError> = unused()
}

private class RecordingEntryRepository : TimeEntryRepository {
    var purgeCalls = 0
        private set

    override suspend fun purgeDeleted() {
        purgeCalls++
    }

    override fun observeRunning(): Flow<TimeEntry?> = unused()
    override fun observeEntriesBetween(from: LocalDate, toInclusive: LocalDate): Flow<List<TimeEntry>> = unused()
    override fun observeEntry(id: Long): Flow<TimeEntry?> = unused()
    override fun observeEarliestDate(): Flow<LocalDate?> = unused()
    override suspend fun clockIn(start: Instant, zone: TimeZone, note: String): Result<Long, TimeEntryError> =
        unused()
    override suspend fun clockOut(end: Instant, note: String?): Result<TimeEntry, TimeEntryError> = unused()
    override suspend fun updateRunningNote(note: String): Result<Unit, TimeEntryError> = unused()
    override suspend fun startBreak(start: Instant): Result<Unit, TimeEntryError> = unused()
    override suspend fun endBreak(end: Instant): Result<Unit, TimeEntryError> = unused()
    override suspend fun addManual(start: Instant, end: Instant, zone: TimeZone, note: String, now: Instant): Long =
        unused()

    override suspend fun update(entry: TimeEntry, now: Instant) = unused()
    override suspend fun delete(id: Long, now: Instant) = unused()
    override suspend fun restore(id: Long) = unused()
}

private fun unused(): Nothing = error("Not used by this test")
