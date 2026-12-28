package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.calc.breakTime
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Breaks in [TodayViewModel] (test plan "Breaks"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelBreakTest : TodayViewModelTestBase() {

    /** T-TODAY-010 · REQ-TODAY-035, STATE-TODAY-019, UI-TODAY-003 */
    @Test
    fun tToday010BreakStartsABreakAtTheTap() = runTest {
        entries.add(at("2026-12-09", "13:10"), null, zone)
        time.current = at("2026-12-09", "15:12")
        val viewModel = viewModel()

        send(viewModel, TodayIntent.OnBreakClick)

        assertEquals(listOf<EntryCall>(EntryCall.StartBreak(at("2026-12-09", "15:12"))), entries.calls)
        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)
        assertEquals(localTime("15:12"), state(viewModel).breakSinceTime)
    }

    /** T-TODAY-011 · REQ-TODAY-036, STATE-TODAY-020 */
    @Test
    fun tToday011ResumeEndsTheBreakAndTheSameEntryKeepsRunning() = runTest {
        val id = entries.add(at("2026-12-09", "13:10"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "15:12"))))
        time.current = at("2026-12-09", "15:20")
        val viewModel = viewModel()

        send(viewModel, TodayIntent.OnResumeClick)

        assertEquals(listOf<EntryCall>(EntryCall.EndBreak(at("2026-12-09", "15:20"))), entries.calls)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
        assertNull(state(viewModel).breakSinceTime)
        val running = entries.entries.value.single()
        assertEquals(id, running.id)
        assertNull(running.end)
    }

    /** T-TODAY-012 · REQ-TODAY-037, STATE-TODAY-010 */
    @Test
    fun tToday012ClockOutOnBreakIsOneSave() = runTest {
        entries.add(at("2026-12-09", "13:10"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "15:12"))))
        time.current = at("2026-12-09", "15:30")
        val viewModel = viewModel()

        send(viewModel, TodayIntent.OnClockOutClick)

        assertEquals(1, entries.calls.size)
        assertEquals(at("2026-12-09", "15:30"), (entries.calls.single() as EntryCall.ClockOut).end)
        assertEquals(ClockStatus.OffTheClock, state(viewModel).clockStatus)
    }

    /** T-TODAY-013 · REQ-TODAY-061 */
    @Test
    fun tToday013ARepeatedBreakOrResumeTapStoresNothingAndShowsNothing() = runTest {
        entries.add(at("2026-12-09", "13:10"), null, zone)
        time.current = at("2026-12-09", "15:12")
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        send(viewModel, TodayIntent.OnBreakClick)
        entries.nextError[EntryWrite.StartBreak] = TimeEntryError.BreakAlreadyOpen

        send(viewModel, TodayIntent.OnBreakClick)

        assertEquals(emptyList(), events)
        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)
        assertEquals(localTime("15:12"), state(viewModel).breakSinceTime)

        send(viewModel, TodayIntent.OnResumeClick)
        entries.nextError[EntryWrite.EndBreak] = TimeEntryError.NoOpenBreak

        send(viewModel, TodayIntent.OnResumeClick)

        assertEquals(emptyList(), events)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)
    }

    /** T-TODAY-015 · REQ-TODAY-040, STATE-TODAY-017 */
    @Test
    fun tToday015WorkedTimeStandsStillOnBreak() = runTest {
        entries.add(at("2026-12-09", "13:10"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "15:12"))))
        time.current = at("2026-12-09", "15:12")
        val viewModel = viewModel()

        advance(10.minutes)

        val state = state(viewModel)
        assertEquals(2.hours + 2.minutes, state.workedClock)
        assertEquals(2.hours + 2.minutes, state.todayWorked)
        assertEquals(2.hours + 2.minutes, state.weekWorked)
    }

    /** T-TODAY-016 · REQ-TODAY-041 */
    @Test
    fun tToday016AnOpenBreakCountsFromItsStoredStart() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "15:00"))))
        time.current = at("2026-12-09", "15:10")

        val viewModel = viewModel()

        val state = state(viewModel)
        assertEquals(2.hours, state.workedClock)
        assertEquals(ClockStatus.OnBreak, state.clockStatus)
        assertEquals(localTime("15:00"), state.breakSinceTime)
        assertEquals(10.minutes, entries.entries.value.single().breakTime(at("2026-12-09", "15:10")))
    }

    /** T-TODAY-018 · REQ-TODAY-050 */
    @Test
    fun tToday018ABreakLongerThanTheScheduledOneChangesNothing() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "12:00"))))
        time.current = at("2026-12-09", "12:00")
        val viewModel = viewModel()
        val events = collectEvents(viewModel)

        advance(45.minutes)

        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)
        assertEquals(localTime("12:00"), state(viewModel).breakSinceTime)
        assertEquals(emptyList(), events)
    }

    /** T-TODAY-019 · REQ-TODAY-051 */
    @Test
    fun tToday019ABreakThatIsNotRecordedCountsAsWorked() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "13:00"), zone)

        val viewModel = viewModel()

        assertEquals(4.hours, state(viewModel).todayWorked)
        assertTrue(entries.calls.none { it is EntryCall.StartBreak })
    }
}
