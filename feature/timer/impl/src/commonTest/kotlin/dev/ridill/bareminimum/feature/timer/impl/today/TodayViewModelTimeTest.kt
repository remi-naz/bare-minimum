package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Time passing in [TodayViewModel] (test plan "Time passing"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelTimeTest : TodayViewModelTestBase() {

    /** T-TODAY-045 · REQ-TODAY-021 */
    @Test
    fun tToday045TheScreenTicksEverySecondWhileOnTheClock() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        time.current = at("2026-12-09", "14:00:05")
        val viewModel = viewModel()

        advance(1.seconds)

        assertEquals(1.hours + 6.seconds, state(viewModel).workedClock)
    }

    /** T-TODAY-046 · REQ-TODAY-022 */
    @Test
    fun tToday046OffTheClockTheScreenMovesToTheNewDayAndWeekAtMidnight() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "17:00"), zone)
        time.current = at("2026-12-09", "23:59:30")
        val viewModel = viewModel()

        advance(29.seconds)
        assertEquals(8.hours, state(viewModel).todayWorked)

        advance(1.seconds)
        assertEquals(Duration.ZERO, state(viewModel).todayWorked)
        assertEquals(7.hours + 30.minutes, state(viewModel).todayExpected)

        // From Sunday to Monday the week starts again.
        val week = FakeTimeEntryRepository().apply { add(at("2026-12-07", "09:00"), at("2026-12-07", "17:00"), zone) }
        time.current = at("2026-12-13", "23:59:30")
        val sunday = viewModel(entryRepository = week)
        assertEquals(8.hours, state(sunday).weekWorked)

        advance(30.seconds)
        assertEquals(Duration.ZERO, state(sunday).weekWorked)
    }

    /** T-TODAY-047 · REQ-TODAY-048 */
    @Test
    fun tToday047TickingStopsAtMost5SecondsAfterTheScreenStopsCollecting() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        val viewModel = newViewModel()
        val collector = backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()

        collector.cancel()
        runCurrent()
        val atStop = time.nowCalls

        advance(4_900.milliseconds)
        val at4900 = time.nowCalls
        assertTrue(at4900 > atStop, "The ticker stopped before 5 seconds ($atStop calls, then $at4900)")

        advance(200.milliseconds)
        val at5100 = time.nowCalls
        advance(10.seconds)
        assertEquals(at5100, time.nowCalls)
    }

    /** T-TODAY-048 · REQ-TODAY-023 */
    @Test
    fun tToday048ComingBackRecalculatesFromTheStoredDataFirst() = runTest {
        entries.add(at("2026-12-09", "09:00"), null, zone)
        time.current = at("2026-12-09", "09:05")
        val viewModel = newViewModel()
        val first = backgroundScope.launch { viewModel.state.collect {} }
        runCurrent()
        first.cancel()
        runCurrent()

        advance(15.minutes)
        val received = mutableListOf<TodayState>()
        backgroundScope.launch { viewModel.state.collect { received += it } }
        runCurrent()

        assertEquals(20.minutes, received.first().workedClock)
        assertTrue(received.none { it.workedClock == 5.minutes }, "A stale 5m state arrived: ${received.map { it.workedClock }}")
    }

    /** T-TODAY-049 · REQ-TODAY-024, UI-TODAY-018 */
    @Test
    fun tToday049ATimeZoneChangeMovesTodayAtTheNextTickAndRowsKeepTheirTimes() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "17:00"), zone)
        time.current = at("2026-12-09", "23:30")
        val wednesday = viewModel()
        assertEquals(8.hours, state(wednesday).todayWorked)

        time.zone = KolkataZone // 04:00 on Thursday there
        advance(1.minutes)

        assertEquals(Duration.ZERO, state(wednesday).todayWorked)
        assertEquals(emptyList(), state(wednesday).entries)

        // Rows keep the times of the zone they were recorded in.
        time.zone = BerlinZone
        time.current = at("2026-12-10", "10:00")
        val morning = FakeTimeEntryRepository().apply { add(at("2026-12-10", "09:00"), at("2026-12-10", "09:30"), zone) }
        val thursday = viewModel(entryRepository = morning)

        time.zone = KolkataZone
        advance(1.minutes)

        val row = state(thursday).entries.single()
        assertEquals(localTime("09:00"), row.start)
        assertEquals(localTime("09:30"), row.end)
    }
}
