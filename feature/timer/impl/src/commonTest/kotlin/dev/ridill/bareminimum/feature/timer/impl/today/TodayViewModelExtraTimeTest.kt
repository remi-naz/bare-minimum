package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Extra time and the earlier clock-out time in [TodayViewModel] (test plan "Extra time"). Unless a
 * test says otherwise, Monday is worked [mondayEnd] past 09:00 and Tuesday exactly 7h 30m, so the
 * banked time is Monday's time over 7h 30m.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelExtraTimeTest : TodayViewModelTestBase() {

    private fun FakeTimeEntryRepository.bankWeek(mondayEnd: String) {
        add(at("2026-12-07", "09:00"), at("2026-12-07", mondayEnd), zone)
        add(at("2026-12-08", "09:00"), at("2026-12-08", "16:30"), zone)
    }

    /** T-TODAY-021 · REQ-TODAY-043, UI-TODAY-028 */
    @Test
    fun tToday021ExtraTimeShowsFrom1Minute() = runTest {
        val under = FakeTimeEntryRepository().apply { bankWeek(mondayEnd = "16:30:59") }
        assertNull(state(viewModel(entryRepository = under)).extraTime)

        val exactly = FakeTimeEntryRepository().apply { bankWeek(mondayEnd = "16:31") }
        assertEquals(1.minutes, state(viewModel(entryRepository = exactly)).extraTime)

        val negative = FakeTimeEntryRepository().apply { bankWeek(mondayEnd = "16:20") }
        assertNull(state(viewModel(entryRepository = negative)).extraTime)
    }

    /** T-TODAY-023 · REQ-TODAY-062 */
    @Test
    fun tToday023TheEarlierClockOutTimeUsesThePhonesCurrentZone() = runTest {
        entries.bankWeek(mondayEnd = "16:47")
        // Started 09:42 Berlin time, recorded while the phone was in Kolkata.
        entries.add(at("2026-12-09", "09:42"), null, KolkataZone)
        time.current = at("2026-12-09", "15:30")

        val viewModel = viewModel()

        assertEquals(localTime("16:55"), state(viewModel).earlyClockOutTime)
    }

    /** T-TODAY-024 · REQ-TODAY-045, UI-TODAY-027 */
    @Test
    fun tToday024WhenTheEarlierClockOutTimeShows() = runTest {
        time.current = at("2026-12-09", "15:30")

        // On the clock, 17m banked, today's time not met: shown.
        val shown = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "16:47")
            add(at("2026-12-09", "09:42"), null, zone)
        }
        val shownState = state(viewModel(entryRepository = shown))
        assertEquals(EarlyClockOutDisplay.At, shownState.earlyClockOut)
        assertEquals(localTime("16:55"), shownState.earlyClockOutTime)
        assertEquals(17.minutes, shownState.earlyClockOutBanked)

        // 1 minute banked: shown.
        val oneMinute = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "16:31")
            add(at("2026-12-09", "09:42"), null, zone)
        }
        val oneMinuteState = state(viewModel(entryRepository = oneMinute))
        assertEquals(EarlyClockOutDisplay.At, oneMinuteState.earlyClockOut)
        assertEquals(localTime("17:11"), oneMinuteState.earlyClockOutTime)
        assertEquals(1.minutes, oneMinuteState.earlyClockOutBanked)

        // Off the clock: hidden.
        val offTheClock = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "16:47")
            add(at("2026-12-09", "09:42"), at("2026-12-09", "15:30"), zone)
        }
        assertEquals(EarlyClockOutDisplay.Hidden, state(viewModel(entryRepository = offTheClock)).earlyClockOut)

        // 59 seconds banked: hidden.
        val underAMinute = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "16:30:59")
            add(at("2026-12-09", "09:42"), null, zone)
        }
        assertEquals(EarlyClockOutDisplay.Hidden, state(viewModel(entryRepository = underAMinute)).earlyClockOut)

        // Today's expected time already met: hidden.
        val met = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "16:47")
            add(at("2026-12-09", "07:00"), null, zone)
        }
        assertEquals(EarlyClockOutDisplay.Hidden, state(viewModel(entryRepository = met)).earlyClockOut)

        // The running entry started yesterday (14h 30m ago, so no long-running banner): hidden.
        time.current = at("2026-12-09", "14:00")
        val yesterday = FakeTimeEntryRepository().apply {
            add(at("2026-12-07", "09:00"), at("2026-12-07", "16:47"), zone)
            add(at("2026-12-08", "23:30"), null, zone)
        }
        assertEquals(EarlyClockOutDisplay.Hidden, state(viewModel(entryRepository = yesterday)).earlyClockOut)
    }

    /** T-TODAY-025 · REQ-TODAY-057 */
    @Test
    fun tToday025YouCanClockOutNowWhenTheBankedTimeCoversTheRest() = runTest {
        time.current = at("2026-12-09", "15:30") // 5h 48m of 7h 30m worked: 1h 42m left

        val short = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "18:11") // 1h 41m banked
            add(at("2026-12-09", "09:42"), null, zone)
        }
        val shortState = state(viewModel(entryRepository = short))
        assertEquals(EarlyClockOutDisplay.At, shortState.earlyClockOut)
        assertEquals(localTime("15:31"), shortState.earlyClockOutTime)

        val equal = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "18:12") // 1h 42m banked
            add(at("2026-12-09", "09:42"), null, zone)
        }
        assertEquals(EarlyClockOutDisplay.Now, state(viewModel(entryRepository = equal)).earlyClockOut)

        val over = FakeTimeEntryRepository().apply {
            bankWeek(mondayEnd = "18:30") // 2h banked
            add(at("2026-12-09", "09:42"), null, zone)
        }
        assertEquals(EarlyClockOutDisplay.Now, state(viewModel(entryRepository = over)).earlyClockOut)
    }

    /** T-TODAY-027 · REQ-TODAY-046 */
    @Test
    fun tToday027OnBreakTheEarlierTimeMovesLaterByAMinuteEachMinute() = runTest {
        entries.bankWeek(mondayEnd = "16:47")
        entries.add(at("2026-12-09", "09:42"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "15:30"))))
        time.current = at("2026-12-09", "15:30")
        val viewModel = viewModel()

        advance(1.minutes)
        assertEquals(localTime("16:56"), state(viewModel).earlyClockOutTime)

        advance(4.minutes)
        assertEquals(localTime("17:00"), state(viewModel).earlyClockOutTime)
    }

    /** T-TODAY-028 · REQ-TODAY-047 */
    @Test
    fun tToday028TheLongRunningBannerHidesExtraTimeAndTheEarlierTime() = runTest {
        // Wednesday is a 20 hour day, so 17 hours worked since 00:00 leave today unmet and
        // REQ-TODAY-045 alone would not hide the earlier clock-out time. Monday is 30m over.
        schedules.schedules.update {
            it + version(
                id = 2,
                effectiveFrom = LocalDate(2026, 12, 9),
                days = mapOf(DayOfWeek.WEDNESDAY to workDay(DayOfWeek.WEDNESDAY, "00:00", "20:00")),
            )
        }
        entries.bankWeek(mondayEnd = "17:00")
        entries.add(at("2026-12-09", "00:00"), null, zone)
        time.current = at("2026-12-09", "17:00")
        val viewModel = viewModel()
        assertTrue(state(viewModel).isLongRunningBannerVisible)

        assertNull(state(viewModel).extraTime)
        assertEquals(EarlyClockOutDisplay.Hidden, state(viewModel).earlyClockOut)

        send(viewModel, TodayIntent.OnKeepRunningClick)

        assertEquals(30.minutes, state(viewModel).extraTime)
        assertNotEquals(EarlyClockOutDisplay.Hidden, state(viewModel).earlyClockOut)
    }
}
