package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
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

/** Today's and the week's totals and meters in [TodayViewModel] (test plan "Totals"). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelTotalsTest : TodayViewModelTestBase() {

    /** T-TODAY-036 · REQ-TODAY-015 */
    @Test
    fun tToday036TodaysWorkedTimeIncludesTheRunningEntryUpToNow() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:30"), zone)
        entries.add(at("2026-12-09", "13:10"), null, zone)

        val viewModel = viewModel()

        assertEquals(4.hours + 20.minutes, state(viewModel).todayWorked)
    }

    /** T-TODAY-037 · REQ-TODAY-016, REQ-TODAY-053 */
    @Test
    fun tToday037AnEntryThatCrossesMidnightCountsOnItsStartDay() = runTest {
        time.current = at("2026-12-09", "03:00")
        val finished = FakeTimeEntryRepository().apply { add(at("2026-12-08", "22:00"), at("2026-12-09", "02:00"), zone) }
        val finishedState = state(viewModel(entryRepository = finished))
        assertEquals(Duration.ZERO, finishedState.todayWorked)
        assertEquals(4.hours, finishedState.weekWorked)

        time.current = at("2026-12-09", "01:00")
        val running = FakeTimeEntryRepository().apply { add(at("2026-12-08", "22:00"), null, zone) }
        val runningState = state(viewModel(entryRepository = running))
        assertEquals(3.hours, runningState.workedClock)
        assertEquals(Duration.ZERO, runningState.todayWorked)
    }

    /** T-TODAY-038 · REQ-TODAY-017 */
    @Test
    fun tToday038OverlappingEntriesCountTheirSharedTimeOnce() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone)
        entries.add(at("2026-12-09", "11:00"), at("2026-12-09", "13:00"), zone)

        val viewModel = viewModel()

        assertEquals(4.hours, state(viewModel).todayWorked)
    }

    /** T-TODAY-039 · REQ-TODAY-018 */
    @Test
    fun tToday039TheWeekAddsUpItsDays() = runTest {
        entries.add(at("2026-12-07", "09:00"), at("2026-12-07", "16:00"), zone)
        entries.add(at("2026-12-08", "09:00"), at("2026-12-08", "17:00"), zone)
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:30"), zone)
        entries.add(at("2026-12-09", "13:10"), null, zone)
        entries.add(at("2026-12-06", "10:00"), at("2026-12-06", "12:00"), zone) // last Sunday

        val viewModel = viewModel()

        assertEquals(19.hours + 20.minutes, state(viewModel).weekWorked)
    }

    /** T-TODAY-040 · REQ-TODAY-019 */
    @Test
    fun tToday040TheWeeksExpectedTimeIncludesTheDaysStillToCome() = runTest {
        assertEquals(37.hours + 30.minutes, state(viewModel()).weekExpected)

        schedules.schedules.update {
            it + version(
                id = 2,
                effectiveFrom = LocalDate(2026, 12, 10),
                days = mapOf(
                    DayOfWeek.THURSDAY to workDay(DayOfWeek.THURSDAY, "09:00", "13:00"),
                    DayOfWeek.FRIDAY to workDay(DayOfWeek.FRIDAY, "09:00", "13:00"),
                ),
            )
        }
        assertEquals(30.hours + 30.minutes, state(viewModel()).weekExpected)
    }

    /** T-TODAY-041 · REQ-TODAY-020, REQ-TODAY-033 */
    @Test
    fun tToday041ChangesToEntriesTheScheduleOrTheWeekStartUpdateTheTotals() = runTest {
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:30"), zone)
        entries.add(at("2026-12-09", "13:10"), null, zone)
        val viewModel = viewModel()
        assertEquals(4.hours + 20.minutes, state(viewModel).todayWorked)

        entries.add(at("2026-12-09", "07:00"), at("2026-12-09", "08:00"), zone)
        runCurrent()
        assertEquals(5.hours + 20.minutes, state(viewModel).todayWorked)

        schedules.schedules.update {
            it + version(2, LocalDate(2026, 12, 7), mapOf(DayOfWeek.WEDNESDAY to workDay(DayOfWeek.WEDNESDAY, "09:00", "15:00")))
        }
        runCurrent()
        assertEquals(6.hours, state(viewModel).todayExpected)

        val weekBefore = state(viewModel).weekWorked
        entries.add(at("2026-12-06", "10:00"), at("2026-12-06", "13:00"), zone) // Sunday
        settings.setWeekStart(DayOfWeek.SUNDAY)
        runCurrent()
        assertEquals(weekBefore + 3.hours, state(viewModel).weekWorked)
    }

    /** T-TODAY-042 · UI-TODAY-010, UI-TODAY-011, UI-TODAY-012, UI-TODAY-039 */
    @Test
    fun tToday042EachMetersStatusAndDifference() = runTest {
        time.current = at("2026-12-09", "23:00")

        val toGo = today("09:00", "14:48")
        assertEquals(MeterStatus.ToGo, toGo.todayMeterStatus)
        assertEquals(1.hours + 42.minutes, toGo.todayDifference)

        val over = today("08:00", "16:05")
        assertEquals(MeterStatus.Over, over.todayMeterStatus)
        assertEquals(35.minutes, over.todayDifference)

        assertEquals(MeterStatus.Met, today("09:00", "16:30:20").todayMeterStatus)

        val justShort = today("09:00", "16:29:40")
        assertEquals(MeterStatus.ToGo, justShort.todayMeterStatus)
        assertEquals(1.minutes, justShort.todayDifference)

        val longWeek = FakeTimeEntryRepository().apply {
            add(at("2026-12-07", "09:00"), at("2026-12-07", "23:00"), zone)
            add(at("2026-12-08", "09:00"), at("2026-12-08", "23:00"), zone)
            add(at("2026-12-09", "08:00"), at("2026-12-09", "18:00"), zone)
        }
        val week = state(viewModel(entryRepository = longWeek))
        assertEquals(MeterStatus.Over, week.weekMeterStatus)
        assertEquals(30.minutes, week.weekDifference)

        time.current = at("2026-12-12", "12:00") // Saturday
        val saturday = FakeTimeEntryRepository().apply { add(at("2026-12-12", "10:00"), at("2026-12-12", "11:00"), zone) }
        assertEquals(MeterStatus.NotScheduled, state(viewModel(entryRepository = saturday)).todayMeterStatus)

        schedules.schedules.update {
            listOf(
                version(1, ScheduleDefaults.EffectiveFrom, DayOfWeek.entries.associateWith { workDay(it, "09:00", "17:00", isWorking = false) }),
            )
        }
        val noHours = FakeTimeEntryRepository().apply { add(at("2026-12-12", "10:00"), at("2026-12-12", "11:00"), zone) }
        assertEquals(MeterStatus.NotScheduled, state(viewModel(entryRepository = noHours)).weekMeterStatus)
    }

    /** The state of a ViewModel whose only entry is today's, from [start] to [end]. */
    private fun TestScope.today(start: String, end: String): TodayState {
        val repository = FakeTimeEntryRepository().apply { add(at("2026-12-09", start), at("2026-12-09", end), zone) }
        return state(viewModel(entryRepository = repository))
    }

    /** T-TODAY-044 · UI-TODAY-029 */
    @Test
    fun tToday044ABarWavesOnlyWhileOnTheClockAndBelowTheExpectedTime() = runTest {
        val working = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-09", "08:12"), null, zone) }))
        assertTrue(working.isTodayMeterWavy)
        assertTrue(working.isWeekMeterWavy)

        val todayMet = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-09", "06:30"), null, zone) }))
        assertFalse(todayMet.isTodayMeterWavy)
        assertTrue(todayMet.isWeekMeterWavy)

        val onBreak = state(
            viewModel(
                entryRepository = FakeTimeEntryRepository().apply {
                    add(at("2026-12-09", "08:12"), null, zone, breaks = listOf(openBreak(at("2026-12-09", "13:00"))))
                },
            ),
        )
        assertFalse(onBreak.isTodayMeterWavy)
        assertFalse(onBreak.isWeekMeterWavy)

        val offTheClock = state(
            viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-09", "08:12"), at("2026-12-09", "12:00"), zone) }),
        )
        assertFalse(offTheClock.isTodayMeterWavy)
        assertFalse(offTheClock.isWeekMeterWavy)

        time.current = at("2026-12-12", "12:00") // Saturday
        val saturday = state(viewModel(entryRepository = FakeTimeEntryRepository().apply { add(at("2026-12-12", "10:00"), null, zone) }))
        assertFalse(saturday.isTodayMeterWavy)
    }
}
