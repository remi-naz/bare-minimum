package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.feature.settings.impl.FakeTimeProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Saving in [ScheduleViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelSaveTest : ScheduleViewModelTestBase() {

    private val monday = DayOfWeek.MONDAY
    private val friday = DayOfWeek.FRIDAY

    private fun savedDay(day: DayOfWeek) = schedules.schedules.value.last().days.getValue(day)

    /** T-SCHED-026 · REQ-SCHED-019, REQ-SCHED-023, STATE-SCHED-013, STATE-SCHED-014 */
    @Test
    fun tSched026SaveStoresTheDraftFromTheStartOfThisWeekAndCloses() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, DayOfWeek.TUESDAY, setEnd("15:00"))

        send(viewModel, ScheduleIntent.OnSaveClick)

        val versions = schedules.schedules.value
        assertEquals(listOf(ScheduleDefaults.EffectiveFrom, LocalDate(2026, 12, 7)), versions.map { it.effectiveFrom })
        assertEquals(ScheduleDefaults.days(), versions.first().days)
        assertEquals(LocalTime(15, 0), savedDay(DayOfWeek.TUESDAY).end)
        assertFalse(savedDay(DayOfWeek.SATURDAY).isWorking)
        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
    }

    // Existing test, kept: not in the plan, but it pins the week start setting to the saved date.
    @Test
    fun saveFollowsTheWeekStartSetting() = runTest {
        settings.setWeekStart(DayOfWeek.SUNDAY)

        send(viewModel(), ScheduleIntent.OnSaveClick)

        assertEquals(LocalDate(2026, 12, 6), schedules.schedules.value.last().effectiveFrom)
    }

    /** T-SCHED-028 · REQ-SCHED-020, UI-SCHED-004 */
    @Test
    fun tSched028TheEffectiveDateUsesTodayInTheDeviceZone() = runTest {
        val now = instantAt("2026-12-06", "20:00", TimeZone.UTC)
        val berlin = viewModel(timeProvider = FakeTimeProvider(now, BerlinZone))
        val kolkata = viewModel(timeProvider = FakeTimeProvider(now, KolkataZone))

        assertEquals(LocalDate(2026, 11, 30), berlin.state.value.effectiveFrom)
        assertEquals(LocalDate(2026, 12, 7), kolkata.state.value.effectiveFrom)
    }

    /** T-SCHED-029 · REQ-SCHED-037 */
    @Test
    fun tSched029SaveWorksTheDateOutAgainAtTheTap() = runTest {
        time.current = instantAt("2026-12-13", "23:50")
        val viewModel = viewModel()
        edit(viewModel, monday, setBreak(60))

        time.current = instantAt("2026-12-14", "00:10")
        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(LocalDate(2026, 12, 7), viewModel.state.value.effectiveFrom)
        assertEquals(LocalDate(2026, 12, 14), schedules.schedules.value.last().effectiveFrom)
    }

    /** T-SCHED-030 · REQ-SCHED-022 */
    @Test
    fun tSched030ADayOffIsSavedWithItsDayHours() = runTest {
        val viewModel = viewModel()
        edit(viewModel, friday, setEnd("13:00"))
        toggle(viewModel, friday, on = false)

        send(viewModel, ScheduleIntent.OnSaveClick)

        val saved = savedDay(friday)
        assertFalse(saved.isWorking)
        assertEquals(LocalTime(9, 0), saved.start)
        assertEquals(LocalTime(13, 0), saved.end)
        assertEquals(30, saved.breakMinutes)
    }

    /** T-SCHED-031 · REQ-SCHED-036, VAL-SCHED-006 */
    @Test
    fun tSched031ADayOffWithInvalidHoursDoesNotBlockSave() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, friday, setEnd("08:00"))
        toggle(viewModel, friday, on = false)

        val state = viewModel.state.value
        assertFalse(friday in state.dayProblems)
        assertTrue(state.canSave)

        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
        val saved = savedDay(friday)
        assertFalse(saved.isWorking)
        assertEquals(LocalTime(9, 0), saved.start)
        assertEquals(LocalTime(17, 0), saved.end)
        assertEquals(30, saved.breakMinutes)
    }

    /** T-SCHED-032 · REQ-SCHED-024, STATE-SCHED-007 */
    @Test
    fun tSched032ASecondSaveWhileSavingStartsNoSecondSave() = runTest {
        val gate = CompletableDeferred<Unit>()
        schedules.saveGate = gate
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, monday, setBreak(45))

        send(viewModel, ScheduleIntent.OnSaveClick, ScheduleIntent.OnSaveClick)
        gate.complete(Unit)
        runCurrent()

        assertEquals(1, schedules.saveCalls)
        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
    }

    /** T-SCHED-033 · REQ-SCHED-028 */
    @Test
    fun tSched033BackWhileSavingDoesNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        schedules.saveGate = gate
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, monday, setBreak(45))
        send(viewModel, ScheduleIntent.OnSaveClick)

        send(viewModel, ScheduleIntent.OnBackClick)

        assertEquals(emptyList(), effects)
        assertFalse(viewModel.state.value.isDiscardDialogVisible)

        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
    }

    /** T-SCHED-034 · STATE-SCHED-015, ERR-SCHED-002 */
    @Test
    fun tSched034AStorageErrorKeepsTheDraftReportsItAndSaveCanBeTriedAgain() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, monday, setBreak(60))
        schedules.nextSaveError = Result.Error(ScheduleError.Storage, "Disk full")

        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.SaveFailed), effects)
        val state = viewModel.state.value
        assertEquals(60, state.dayTiming.getValue(monday).breakDuration?.inWholeMinutes)
        assertTrue(state.hasChanges)

        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(listOf(ScheduleEffect.SaveFailed, ScheduleEffect.Close), effects)
        assertEquals(60, savedDay(monday).breakMinutes)
    }

    /** T-SCHED-035 · ERR-SCHED-001 */
    @Test
    fun tSched035ARejectedWorkingDayReportsTheSameFailure() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, monday, setBreak(60))
        schedules.nextSaveError = Result.Error(ScheduleError.InvalidSchedule(emptyMap()), "Invalid schedule")

        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.SaveFailed), effects)
        assertEquals(60, viewModel.state.value.dayTiming.getValue(monday).breakDuration?.inWholeMinutes)
    }

    /** T-SCHED-040 · VAL-SCHED-006 */
    @Test
    fun tSched040SaveWithAnInvalidWorkingDayStoresNothing() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        edit(viewModel, DayOfWeek.TUESDAY, setEnd("05:00"))

        send(viewModel, ScheduleIntent.OnSaveClick)

        assertEquals(0, schedules.saveCalls)
        assertEquals(emptyList(), effects)
    }

    /** T-SCHED-056 · REQ-SCHED-043 */
    @Test
    fun tSched056ADayOffWithNoDayHoursIsSavedWithNineToFive() = runTest {
        val viewModel = viewModel()
        edit(viewModel, monday, setBreak(45))

        send(viewModel, ScheduleIntent.OnSaveClick)

        listOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).forEach { day ->
            val saved = savedDay(day)
            assertFalse(saved.isWorking, "$day")
            assertEquals(LocalTime(9, 0), saved.start, "$day")
            assertEquals(LocalTime(17, 0), saved.end, "$day")
            assertEquals(30, saved.breakMinutes, "$day")
        }
    }
}
