package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

/** Loading, the screen's states, errors and what is written (test plan "States", "Error cases", "Data"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelStateTest : TodayViewModelTestBase() {

    /** T-TODAY-060 · STATE-TODAY-001 */
    @Test
    fun tToday060TheScreenLoadsUntilTheDataIsRead() = runTest {
        entries.holdRunning.value = true
        val viewModel = viewModel()
        assertTrue(state(viewModel).isLoading)

        entries.holdRunning.value = false
        runCurrent()

        assertFalse(state(viewModel).isLoading)
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)
    }

    /**
     * T-TODAY-061 · STATE-TODAY-002, STATE-TODAY-003, STATE-TODAY-006, STATE-TODAY-007,
     * STATE-TODAY-017, STATE-TODAY-018, UI-TODAY-003
     */
    @Test
    fun tToday061TheScreenOpensInTheStateTheStoredDataSays() = runTest {
        val off = state(viewModel())
        assertFalse(off.isLoading)
        assertEquals(ClockStatus.OffTheClock, off.clockStatus)

        val working = FakeTimeEntryRepository().apply { add(at("2026-12-09", "09:02"), null, zone) }
        val on = state(viewModel(entryRepository = working))
        assertEquals(ClockStatus.OnTheClock, on.clockStatus)
        assertEquals(localTime("09:02"), on.runningSinceTime)

        val resting = FakeTimeEntryRepository().apply {
            add(at("2026-12-09", "09:02"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "12:00"))))
        }
        val onBreak = state(viewModel(entryRepository = resting))
        assertEquals(ClockStatus.OnBreak, onBreak.clockStatus)
        assertEquals(localTime("12:00"), onBreak.breakSinceTime)
    }

    /** T-TODAY-062 · STATE-TODAY-016 */
    @Test
    fun tToday062UndoOfADeletedRunningEntryPutsItBackOnTheClock() = runTest {
        val id = entries.add(at("2026-12-09", "09:02"), null, zone)
        val viewModel = viewModel()
        entries.delete(id, time.current)
        runCurrent()
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)

        entries.restore(id)
        runCurrent()

        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        assertEquals(localTime("09:02"), state(viewModel).runningSinceTime)
    }

    /** T-TODAY-063 · UI-TODAY-004, UI-TODAY-021, UI-TODAY-040 */
    @Test
    fun tToday063StartTimesSayTodayYesterdayOrTheDate() = runTest {
        val today = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-09", "09:02"), null, zone) }))
        assertEquals(SinceDay.Today, today.runningSinceDay)
        assertEquals(localTime("09:02"), today.runningSinceTime)

        val yesterday = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-08", "18:40"), null, zone) }))
        assertEquals(SinceDay.Yesterday, yesterday.runningSinceDay)
        assertEquals(localTime("18:40"), yesterday.runningSinceTime)

        val earlier = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-07", "18:40"), null, zone) }))
        assertEquals(SinceDay.Earlier, earlier.runningSinceDay)
        assertEquals(LocalDate(2026, 12, 7), earlier.runningSinceDate)
        assertEquals(localTime("18:40"), earlier.runningSinceTime)

        time.current = at("2026-12-09", "00:30")
        val lateBreak = FakeTimeEntryRepository().apply {
            add(at("2026-12-08", "22:00"), null, zone, breaks = listOf(openBreak(at("2026-12-08", "23:50"))))
        }
        val onBreak = state(viewModel(entryRepository = lateBreak))
        assertEquals(SinceDay.Yesterday, onBreak.breakSinceDay)
        assertEquals(localTime("23:50"), onBreak.breakSinceTime)
    }

    /** T-TODAY-064 · ERR-TODAY-002, STATE-TODAY-022 */
    @Test
    fun tToday064AFailedClockInKeepsEverythingAsItWas() = runTest {
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        type(viewModel, "Planning")
        entries.nextError[EntryWrite.ClockIn] = TimeEntryError.Storage

        send(viewModel, TodayIntent.OnClockInClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.SaveFailed(TodayAction.ClockIn)), events)
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)
        assertEquals("Planning", viewModel.noteState.text.toString())
        assertTrue(state(viewModel).areClockButtonsEnabled)

        send(viewModel, TodayIntent.OnClockInClick)

        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
    }

    /** T-TODAY-065 · ERR-TODAY-003, STATE-TODAY-022 */
    @Test
    fun tToday065AFailedClockOutKeepsTheEntryAndItsBreakRunning() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "13:00"))))
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        type(viewModel, "Wrap up")
        entries.nextError[EntryWrite.ClockOut] = TimeEntryError.Storage

        send(viewModel, TodayIntent.OnClockOutClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.SaveFailed(TodayAction.ClockOut)), events)
        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)
        assertEquals("Wrap up", viewModel.noteState.text.toString())
        assertTrue(state(viewModel).areClockButtonsEnabled)
    }

    /** T-TODAY-066 · ERR-TODAY-004, STATE-TODAY-022 */
    @Test
    fun tToday066AFailedBreakStaysOnTheClock() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        entries.nextError[EntryWrite.StartBreak] = TimeEntryError.Storage

        send(viewModel, TodayIntent.OnBreakClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.SaveFailed(TodayAction.StartBreak)), events)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
    }

    /** T-TODAY-067 · ERR-TODAY-005, STATE-TODAY-022 */
    @Test
    fun tToday067AFailedResumeStaysOnBreak() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "13:00"))))
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        entries.nextError[EntryWrite.EndBreak] = TimeEntryError.Storage

        send(viewModel, TodayIntent.OnResumeClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.SaveFailed(TodayAction.Resume)), events)
        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)
    }

    /** T-TODAY-068 · ERR-TODAY-006 */
    @Test
    fun tToday068AFailedNoteSaveKeepsTheTypedText() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        entries.nextError[EntryWrite.UpdateRunningNote] = TimeEntryError.Storage

        type(viewModel, "Draft")
        advance(500.milliseconds)

        assertEquals(listOf<TodayEvent>(TodayEvent.SaveFailed(TodayAction.SaveNote)), events)
        assertEquals("Draft", viewModel.noteState.text.toString())
        assertTrue(state(viewModel).areClockButtonsEnabled)
    }

    /** T-TODAY-069 · REQ-TODAY-034 */
    @Test
    fun tToday069NothingIsWrittenExceptByTheFiveActions() = runTest {
        val finished = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "10:00"), zone)
        entries.add(at("2026-12-08", "21:00"), null, zone)
        val viewModel = viewModel()

        jumpTo(time.current + 1.hours)
        assertTrue(state(viewModel).isLongRunningBannerVisible)
        send(
            viewModel,
            TodayIntent.OnKeepRunningClick,
            TodayIntent.OnEntryClick(finished),
            TodayIntent.OnAddManuallyClick,
        )

        assertFalse(state(viewModel).isLongRunningBannerVisible)
        assertEquals(emptyList(), entries.calls)
    }
}
