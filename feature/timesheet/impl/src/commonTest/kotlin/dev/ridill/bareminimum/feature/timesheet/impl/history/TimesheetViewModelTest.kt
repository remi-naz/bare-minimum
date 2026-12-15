package dev.ridill.bareminimum.feature.timesheet.impl.history

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class TimesheetViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val time = FakeTimeProvider(at("2026-12-09", "14:00"), zone) // Wednesday
    private val entries = FakeTimeEntryRepository()
    private val schedules = FakeWorkScheduleRepository()
    private val settings = FakeSettingsRepository()

    private val workday = 7.hours + 30.minutes

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun at(date: String, time: String): Instant =
        LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(zone)

    private fun date(text: String) = LocalDate.parse(text)

    private fun addDay(date: String, from: String = "09:00", to: String = "17:00", note: String = ""): Long =
        entries.add(at(date, from), at(date, to), zone, note)

    /** A ViewModel whose state and effects are collected for the rest of the test. */
    private fun TestScope.viewModel(effects: MutableList<TimesheetEffect> = mutableListOf()): TimesheetViewModel {
        val viewModel = TimesheetViewModel(entries, schedules, settings, time)
        backgroundScope.launch { viewModel.uiState.collect {} }
        backgroundScope.launch { viewModel.effects.collect { effects += it } }
        runCurrent()
        return viewModel
    }

    @Test
    fun showsTheWeekAndItsDaysNewestFirst() = runTest {
        addDay("2026-12-07")
        addDay("2026-12-09", "09:00", "12:00", "Planning")

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(PeriodType.WEEK, state.periodType)
        assertEquals(date("2026-12-07"), state.periodStart)
        assertEquals(date("2026-12-13"), state.periodEnd)
        assertEquals(11.hours, state.worked)
        assertEquals(workday * 5, state.expected)
        assertEquals(7, state.bars.size)
        assertEquals(listOf(true), state.bars.filter { it.isToday }.map { it.date == date("2026-12-09") })
        assertEquals(4, state.bars.count { it.isFuture })
        assertEquals(8.hours, state.barScale)
        // Up to today only; Tuesday had hours scheduled, so it shows as "No time tracked".
        assertEquals(
            listOf(date("2026-12-09"), date("2026-12-08"), date("2026-12-07")),
            state.days.map { it.date },
        )
        assertEquals(listOf("Planning"), state.days[0].entries.map { it.note })
        assertEquals(3.hours, state.days[0].worked)
        assertTrue(state.days[1].entries.isEmpty())
        assertEquals(workday, state.days[1].expected)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
        assertFalse(state.canLoadMore)
        assertFalse(state.hasNoEntries)
        assertEquals(date("2026-12-09"), state.selectedDate)
    }

    @Test
    fun loadsOlderDaysUntilTheFirstEntryAndSkipsEmptyDaysOff() = runTest {
        addDay("2026-11-02")
        addDay("2026-12-09")
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.canLoadMore)

        viewModel.onEvent(TimesheetEvent.LoadMore)
        runCurrent()

        var days = viewModel.uiState.value.days.map { it.date }
        assertEquals(date("2026-11-09"), days.last())
        assertTrue(days.none { it.dayOfWeek == DayOfWeek.SATURDAY || it.dayOfWeek == DayOfWeek.SUNDAY })
        assertTrue(viewModel.uiState.value.canLoadMore)

        viewModel.onEvent(TimesheetEvent.LoadMore)
        runCurrent()

        days = viewModel.uiState.value.days.map { it.date }
        assertEquals(date("2026-11-02"), days.last())
        assertEquals(8.hours, viewModel.uiState.value.days.last().worked)
        assertFalse(viewModel.uiState.value.canLoadMore)
        // The summary still covers only the selected week.
        assertEquals(date("2026-12-07"), viewModel.uiState.value.periodStart)
    }

    @Test
    fun movesBetweenWeeksAndMonths() = runTest {
        addDay("2026-11-02")
        addDay("2026-12-03")
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.canGoBack)

        viewModel.onEvent(TimesheetEvent.PreviousPeriod)
        runCurrent()

        var state = viewModel.uiState.value
        assertEquals(date("2026-11-30"), state.periodStart)
        assertEquals(date("2026-12-06"), state.periodEnd)
        assertEquals(8.hours, state.worked)
        assertTrue(state.canGoForward)
        assertEquals(date("2026-12-04"), state.days.first().date)
        assertEquals(date("2026-12-06"), state.selectedDate)

        viewModel.onEvent(TimesheetEvent.SelectPeriodType(PeriodType.MONTH))
        runCurrent()

        state = viewModel.uiState.value
        assertEquals(date("2026-11-01"), state.periodStart)
        assertEquals(date("2026-11-30"), state.periodEnd)
        assertEquals(30, state.bars.size)
        assertEquals(workday * 21, state.expected)

        viewModel.onEvent(TimesheetEvent.NextPeriod)
        runCurrent()

        state = viewModel.uiState.value
        assertEquals(date("2026-12-01"), state.periodStart)
        assertEquals(date("2026-12-31"), state.periodEnd)
        assertEquals(workday * 23, state.expected)
        assertEquals(date("2026-12-09"), state.days.first().date)
        assertFalse(state.canGoForward)

        // Already at the current month: nothing changes.
        viewModel.onEvent(TimesheetEvent.NextPeriod)
        runCurrent()
        assertEquals(date("2026-12-01"), viewModel.uiState.value.periodStart)
    }

    @Test
    fun doesNotGoBackBeforeTheFirstEntry() = runTest {
        addDay("2026-12-08")
        val viewModel = viewModel()

        viewModel.onEvent(TimesheetEvent.PreviousPeriod)
        runCurrent()

        assertEquals(date("2026-12-07"), viewModel.uiState.value.periodStart)
    }

    @Test
    fun weekFollowsTheWeekStartSetting() = runTest {
        settings.settings.update { it.copy(weekStart = DayOfWeek.SUNDAY) }

        val state = viewModel().uiState.value

        assertEquals(date("2026-12-06"), state.periodStart)
        assertEquals(date("2026-12-12"), state.periodEnd)
    }

    @Test
    fun addEntryUsesTheSelectedDay() = runTest {
        addDay("2026-11-02")
        val effects = mutableListOf<TimesheetEffect>()
        val viewModel = viewModel(effects)

        viewModel.onEvent(TimesheetEvent.AddEntry)
        viewModel.onEvent(TimesheetEvent.SelectDay(date("2026-12-08")))
        viewModel.onEvent(TimesheetEvent.AddEntry)
        viewModel.onEvent(TimesheetEvent.PreviousPeriod)
        runCurrent()
        viewModel.onEvent(TimesheetEvent.AddEntry)
        runCurrent()

        assertEquals(
            listOf(
                TimesheetEffect.AddEntry(date("2026-12-09")),
                TimesheetEffect.ScrollToDay(date("2026-12-08")),
                TimesheetEffect.AddEntry(date("2026-12-08")),
                // A past week without a tapped day uses its last day.
                TimesheetEffect.AddEntry(date("2026-12-06")),
            ),
            effects,
        )
    }

    @Test
    fun openEntrySendsItsId() = runTest {
        val id = addDay("2026-12-09")
        val effects = mutableListOf<TimesheetEffect>()
        val viewModel = viewModel(effects)

        viewModel.onEvent(TimesheetEvent.OpenEntry(id))
        runCurrent()

        assertEquals(listOf<TimesheetEffect>(TimesheetEffect.OpenEntry(id)), effects)
    }

    @Test
    fun runningEntryCountsLive() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        val viewModel = viewModel()

        val today = viewModel.uiState.value.days.first()
        assertEquals(1.hours, today.worked)
        assertEquals(null, today.entries.single().end)

        time.current += 60.seconds
        advanceTimeBy(1_001)

        assertEquals(1.hours + 1.minutes, viewModel.uiState.value.days.first().worked)
        assertEquals(1.hours + 1.minutes, viewModel.uiState.value.worked)
    }

    @Test
    fun deleteOffersUndoThatRestores() = runTest {
        addDay("2026-12-07")
        val id = addDay("2026-12-09")
        val effects = mutableListOf<TimesheetEffect>()
        val viewModel = viewModel(effects)

        viewModel.onEvent(TimesheetEvent.DeleteEntry(id))
        runCurrent()

        assertEquals(listOf<TimesheetEffect>(TimesheetEffect.EntryDeleted(id)), effects)
        assertEquals(Duration.ZERO, viewModel.uiState.value.days.first().worked)

        viewModel.onEvent(TimesheetEvent.UndoDelete(id))
        runCurrent()

        assertEquals(8.hours, viewModel.uiState.value.days.first().worked)
    }

    @Test
    fun undoThatCannotRestoreSaysSo() = runTest {
        val id = addDay("2026-12-09")
        val effects = mutableListOf<TimesheetEffect>()
        val viewModel = viewModel(effects)
        entries.failRestore = true

        viewModel.onEvent(TimesheetEvent.DeleteEntry(id))
        runCurrent()
        viewModel.onEvent(TimesheetEvent.UndoDelete(id))
        runCurrent()

        assertEquals(TimesheetEffect.RestoreFailed, effects.last())
    }

    @Test
    fun noEntriesShowsTheEmptyState() = runTest {
        val state = viewModel().uiState.value

        assertTrue(state.hasNoEntries)
        assertFalse(state.canGoBack)
        assertFalse(state.canLoadMore)
        assertEquals(workday * 5, state.expected)
    }
}
