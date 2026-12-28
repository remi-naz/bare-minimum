package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/** The long-running banner and the schedule hint in [TodayViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelLongRunningTest : TodayViewModelTestBase() {

    /** T-TODAY-056 · REQ-TODAY-028, STATE-TODAY-004, STATE-TODAY-008, STATE-TODAY-013 */
    @Test
    fun tToday056TheBannerShowsAfterMoreThan16Hours() = runTest {
        entries.add(at("2026-12-08", "22:00"), null, zone)
        val viewModel = viewModel() // exactly 16 hours
        assertFalse(state(viewModel).isLongRunningBannerVisible)

        advance(1.seconds)
        assertTrue(state(viewModel).isLongRunningBannerVisible)
        assertEquals(ClockStatus.OnTheClock, state(viewModel).clockStatus)

        // Opened at 16 hours and 1 second: the first state already shows it.
        time.current = at("2026-12-09", "14:00:01")
        val late = FakeTimeEntryRepository().apply { add(at("2026-12-08", "22:00"), null, zone) }
        assertTrue(state(viewModel(entryRepository = late)).isLongRunningBannerVisible)

        // The same with a break open.
        val onBreak = FakeTimeEntryRepository().apply {
            add(at("2026-12-08", "22:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "13:00"))))
        }
        val breakState = state(viewModel(entryRepository = onBreak))
        assertTrue(breakState.isLongRunningBannerVisible)
        assertEquals(ClockStatus.OnBreak, breakState.clockStatus)
    }

    /** T-TODAY-057 · REQ-TODAY-029, REQ-TODAY-060 */
    @Test
    fun tToday057FixEndTimeOpensTheEditorAndTheBannerStaysUntilTheEntryIsFixed() = runTest {
        val id = entries.add(at("2026-12-08", "21:00"), null, zone)
        val viewModel = viewModel()
        val events = collectEvents(viewModel)
        assertTrue(state(viewModel).isLongRunningBannerVisible)

        send(viewModel, TodayIntent.OnFixEndTimeClick)

        assertEquals(listOf<TodayEvent>(TodayEvent.OpenEntry(id)), events)
        assertTrue(state(viewModel).isLongRunningBannerVisible)

        entries.change(id) { it.copy(start = at("2026-12-09", "00:00")) } // 14 hours
        runCurrent()
        assertFalse(state(viewModel).isLongRunningBannerVisible)

        // With "Draft" typed 200 ms before the tap, the note is saved before the editor opens.
        val typed = FakeTimeEntryRepository()
        val typedId = typed.add(at("2026-12-08", "21:00"), null, zone)
        val second = viewModel(entryRepository = typed)
        val secondEvents = collectEventsWithCalls(second, typed)
        type(second, "Draft")
        advance(200.milliseconds)

        send(second, TodayIntent.OnFixEndTimeClick)

        val (event, callsBefore) = secondEvents.single()
        assertEquals(TodayEvent.OpenEntry(typedId), event)
        assertTrue(EntryCall.UpdateRunningNote("Draft") in callsBefore)
    }

    /** T-TODAY-058 · REQ-TODAY-030, STATE-TODAY-014 */
    @Test
    fun tToday058KeepRunningHidesTheBannerForThatEntryOnly() = runTest {
        val id = entries.add(at("2026-12-08", "21:00"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "13:00"))))
        val viewModel = viewModel()
        assertTrue(state(viewModel).isLongRunningBannerVisible)

        send(viewModel, TodayIntent.OnKeepRunningClick)

        assertFalse(state(viewModel).isLongRunningBannerVisible)
        assertEquals(ClockStatus.OnBreak, state(viewModel).clockStatus)

        entries.change(id) { it.copy(end = at("2026-12-09", "13:30"), breaks = emptyList()) }
        entries.add(at("2026-12-08", "21:00"), null, zone)
        runCurrent()

        assertTrue(state(viewModel).isLongRunningBannerVisible)
    }

    /** T-TODAY-059, T-SCHED-053 · REQ-TODAY-031, REQ-SCHED-040 */
    @Test
    fun tToday059TheHintShowsOnlyWhileTheDefaultScheduleIsTheOnlyVersion() = runTest {
        val viewModel = viewModel()
        assertTrue(state(viewModel).isScheduleHintVisible)

        schedules.schedules.update { it + version(id = 2, effectiveFrom = LocalDate(2026, 12, 7)) }
        runCurrent()

        assertFalse(state(viewModel).isScheduleHintVisible)
    }
}
