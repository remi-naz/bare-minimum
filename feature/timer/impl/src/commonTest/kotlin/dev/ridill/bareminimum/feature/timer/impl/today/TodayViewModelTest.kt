package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Existing tests of [TodayViewModel], kept and moved to the new state: they are not in the Today
 * test plan, but pin behaviour its tests only touch. The other existing tests became T-TODAY-001,
 * 029, 030, 045, 054, 055, 056 to 058 and 059.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelTest : TodayViewModelTestBase() {

    // Existing test, kept.
    @Test
    fun showsTodayAndWeekAgainstTheSchedule() = runTest {
        entries.add(at("2026-12-07", "09:00"), at("2026-12-07", "17:00"), zone)
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone, note = "Planning")

        val state = state(viewModel())

        assertFalse(state.isLoading)
        assertEquals(ClockStatus.OffTheClock, state.clockStatus)
        assertEquals(3.hours, state.todayWorked)
        assertEquals(7.hours + 30.minutes, state.todayExpected)
        assertEquals(11.hours, state.weekWorked)
        assertEquals(37.hours + 30.minutes, state.weekExpected)
        assertEquals(listOf("Planning"), state.entries.map { it.note })
        assertTrue(state.isScheduleHintVisible)
    }

    // Existing test, kept.
    @Test
    fun dayOffHasNoExpectedHours() = runTest {
        time.current = at("2026-12-12", "10:00") // Saturday

        val state = state(viewModel())

        assertEquals(Duration.ZERO, state.todayExpected)
        assertEquals(37.hours + 30.minutes, state.weekExpected)
    }

    // Existing test, kept.
    @Test
    fun weekFollowsTheWeekStartSetting() = runTest {
        settings.settings.update { it.copy(weekStart = DayOfWeek.SUNDAY) }
        entries.add(at("2026-12-06", "10:00"), at("2026-12-06", "12:00"), zone) // Sunday

        val state = state(viewModel())

        assertEquals(2.hours, state.weekWorked)
    }

    // Existing test, kept.
    @Test
    fun scheduleHintHidesOnceTheUserSavesHours() = runTest {
        schedules.schedules.update { it + version(id = 2, effectiveFrom = LocalDate(2026, 12, 1)) }

        assertFalse(state(viewModel()).isScheduleHintVisible)
    }
}
