package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** Clocking in and out in [TodayViewModel] (test plan "Clocking in and out"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelClockTest : TodayViewModelTestBase() {

    /** T-TODAY-001 · REQ-TODAY-001, REQ-TODAY-009, STATE-TODAY-009, STATE-TODAY-011 */
    @Test
    fun tToday001ClockInStoresARunningEntryWithTheTrimmedNote() = runTest {
        val viewModel = viewModel()
        type(viewModel, "  Planning  ")

        send(viewModel, TodayIntent.OnClockInClick)

        val running = entries.entries.value.single()
        assertEquals(at("2026-12-09", "14:00"), running.start)
        assertNull(running.end)
        assertEquals("Europe/Berlin", running.zoneId)
        assertEquals("Planning", running.note)
        val state = state(viewModel)
        assertEquals(ClockStatus.OnTheClock, state.clockStatus)
        assertEquals(localTime("14:00"), state.runningSinceTime)
        assertEquals(SinceDay.Today, state.runningSinceDay)
    }

    /** T-TODAY-002 · REQ-TODAY-002, REQ-TODAY-013, STATE-TODAY-010, STATE-TODAY-012 */
    @Test
    fun tToday002ClockOutEndsTheRunningEntryAtTheTapAndEmptiesTheNoteField() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone, note = "Planning")
        val viewModel = viewModel()

        send(viewModel, TodayIntent.OnClockOutClick)

        assertEquals(at("2026-12-09", "14:00"), entries.calls.filterIsInstance<EntryCall.ClockOut>().single().end)
        assertEquals(at("2026-12-09", "14:00"), entries.entries.value.single().end)
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)
        assertEquals("", viewModel.noteState.text.toString())
    }

    /** T-TODAY-003 · REQ-TODAY-056, REQ-TODAY-060, STATE-TODAY-021 */
    @Test
    fun tToday003ClockOutAfter24HoursOpensTheEditorInsteadOfSaving() = runTest {
        // Started exactly 24 hours ago: saved as usual.
        val exactly = FakeTimeEntryRepository()
        exactly.add(at("2026-12-08", "14:00:00"), null, zone)
        val first = viewModel(entryRepository = exactly)
        send(first, TodayIntent.OnClockOutClick)
        assertEquals(at("2026-12-09", "14:00"), exactly.entries.value.single().end)
        assertEquals(1, exactly.calls.filterIsInstance<EntryCall.ClockOut>().size)

        // Started 24 hours and 1 second ago: the editor opens and nothing ends.
        val over = FakeTimeEntryRepository()
        val overId = over.add(at("2026-12-08", "13:59:59"), null, zone)
        val second = viewModel(entryRepository = over)
        val secondEvents = collectEvents(second)
        send(second, TodayIntent.OnClockOutClick)
        assertEquals(listOf<TodayEvent>(TodayEvent.OpenEntry(overId)), secondEvents)
        assertNull(over.entries.value.single().end)
        assertTrue(over.calls.none { it is EntryCall.ClockOut })

        // The same with "Draft" typed 200 ms before: the note is saved before the editor opens.
        val typed = FakeTimeEntryRepository()
        val typedId = typed.add(at("2026-12-08", "13:59:59"), null, zone)
        val third = viewModel(entryRepository = typed)
        val thirdEvents = collectEventsWithCalls(third, typed)
        type(third, "Draft")
        advance(200.milliseconds)
        send(third, TodayIntent.OnClockOutClick)
        val (event, callsBefore) = thirdEvents.single()
        assertEquals(TodayEvent.OpenEntry(typedId), event)
        assertTrue(EntryCall.UpdateRunningNote("Draft") in callsBefore)
    }

    /** T-TODAY-004 · REQ-TODAY-003, ERR-TODAY-001, STATE-TODAY-011 */
    @Test
    fun tToday004ClockInWhileAnotherEntryIsAlreadyRunningCreatesNothing() = runTest {
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        entries.holdRunning(true)
        entries.add(at("2026-12-09", "13:00"), null, zone)
        entries.nextError[EntryWrite.ClockIn] = TimeEntryError.AlreadyRunning

        send(viewModel, TodayIntent.OnClockInClick)
        entries.holdRunning(false)
        runCurrent()

        assertEquals(emptyList(), events)
        assertEquals(1, entries.entries.value.size)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        assertEquals(localTime("13:00"), state(viewModel).runningSinceTime)
    }

    /** T-TODAY-005 · REQ-TODAY-004, STATE-TODAY-005 */
    @Test
    fun tToday005TheClockAndBreakButtonsIgnoreTapsWhileSaving() = runTest {
        // Off the clock, with Clock in held.
        val clockIn = viewModel()
        entries.gate = CompletableDeferred()
        send(clockIn, TodayIntent.OnClockInClick)
        send(clockIn, TodayIntent.OnClockInClick, TodayIntent.OnBreakClick)
        assertFalse(state(clockIn).areClockButtonsEnabled)
        assertEquals(1, entries.calls.filterIsInstance<EntryCall.ClockIn>().size)
        assertTrue(entries.calls.none { it is EntryCall.StartBreak })
        releaseGate(entries)
        assertTrue(state(clockIn).areClockButtonsEnabled)
        assertEquals(ClockStatus.OnTheClock, state(clockIn).clockStatus)

        // On the clock, with Break held.
        val onBreak = FakeTimeEntryRepository()
        onBreak.add(at("2026-12-09", "13:00"), null, zone)
        val breakViewModel = viewModel(entryRepository = onBreak)
        onBreak.gate = CompletableDeferred()
        send(breakViewModel, TodayIntent.OnBreakClick)
        send(breakViewModel, TodayIntent.OnBreakClick, TodayIntent.OnClockOutClick)
        assertFalse(state(breakViewModel).areClockButtonsEnabled)
        assertEquals(1, onBreak.calls.filterIsInstance<EntryCall.StartBreak>().size)
        assertTrue(onBreak.calls.none { it is EntryCall.ClockOut })
        releaseGate(onBreak)
        assertTrue(state(breakViewModel).areClockButtonsEnabled)
        assertEquals(ClockStatus.OnBreak, state(breakViewModel).clockStatus)

        // On the clock, with Clock out held.
        val clockOut = FakeTimeEntryRepository()
        clockOut.add(at("2026-12-09", "13:00"), null, zone)
        val clockOutViewModel = viewModel(entryRepository = clockOut)
        clockOut.gate = CompletableDeferred()
        send(clockOutViewModel, TodayIntent.OnClockOutClick)
        send(clockOutViewModel, TodayIntent.OnClockOutClick, TodayIntent.OnBreakClick)
        assertFalse(state(clockOutViewModel).areClockButtonsEnabled)
        assertEquals(1, clockOut.calls.filterIsInstance<EntryCall.ClockOut>().size)
        assertTrue(clockOut.calls.none { it is EntryCall.StartBreak })
        releaseGate(clockOut)
        assertTrue(state(clockOutViewModel).areClockButtonsEnabled)
        assertEquals(ClockStatus.OffTheClock, state(clockOutViewModel).clockStatus)
    }

    private fun TestScope.releaseGate(repository: FakeTimeEntryRepository) {
        repository.gate?.complete(Unit)
        repository.gate = null
        runCurrent()
    }

    /** T-TODAY-006 · REQ-TODAY-005 */
    @Test
    fun tToday006ClockingInWorksOnADayOff() = runTest {
        time.current = at("2026-12-12", "10:00") // Saturday
        val viewModel = viewModel()

        send(viewModel, TodayIntent.OnClockInClick)

        assertEquals(at("2026-12-12", "10:00"), entries.entries.value.single().start)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        assertEquals(MeterStatus.NotScheduled, state(viewModel).todayMeterStatus)
    }

    /** T-TODAY-007 · REQ-TODAY-006 */
    @Test
    fun tToday007TheAppNeverEndsARunningEntryByItself() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()

        jumpTo(at("2026-12-10", "15:00"))

        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        assertTrue(state(viewModel).isLongRunningBannerVisible)
        assertEquals(emptyList(), entries.calls)
    }

    /** T-TODAY-008 · REQ-TODAY-007, REQ-TODAY-023 */
    @Test
    fun tToday008TheWorkedClockStartsFromTheStoredStart() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone)
        time.current = at("2026-12-09", "09:05")

        val viewModel = viewModel()

        assertEquals(5.minutes, state(viewModel).workedClock)
    }

    /** T-TODAY-009 · REQ-TODAY-008 */
    @Test
    fun tToday009AStartAfterTheDevicesClockCountsAsZero() = runTest {
        entries.add(at("2026-12-09", "15:00"), null, zone)

        val viewModel = viewModel()

        assertEquals(Duration.ZERO, state(viewModel).workedClock)
        assertEquals(Duration.ZERO, state(viewModel).todayWorked)
    }

    /** T-TODAY-086 · REQ-TODAY-061 */
    @Test
    fun tToday086AStaleClockOutDoesNothing() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone)
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        // The entry ends elsewhere, but the screen has not heard of it yet.
        entries.holdRunning(true)
        entries.change(id) { it.copy(end = at("2026-12-09", "13:00")) }
        entries.nextError[EntryWrite.ClockOut] = TimeEntryError.NotRunning

        send(viewModel, TodayIntent.OnClockOutClick)
        entries.holdRunning(false)
        runCurrent()

        assertEquals(emptyList(), events)
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)
    }
}
