package dev.ridill.bareminimum.feature.timer.impl.today

import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val time = FakeTimeProvider(at("2026-12-09", "14:00"), zone) // Wednesday
    private val entries = FakeTimeEntryRepository()
    private val schedules = FakeWorkScheduleRepository()
    private val settings = FakeSettingsRepository()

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

    /** A ViewModel whose state is collected for the rest of the test. */
    private fun TestScope.viewModel(): TodayViewModel {
        val viewModel = TodayViewModel(entries, schedules, settings, time)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun showsTodayAndWeekAgainstTheSchedule() = runTest {
        entries.add(at("2026-12-07", "09:00"), at("2026-12-07", "17:00"), zone)
        entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone, "Planning")

        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertNull(state.running)
        assertEquals(3.hours, state.todayWorked)
        assertEquals(7.hours + 30.minutes, state.todayExpected)
        assertEquals(11.hours, state.weekWorked)
        assertEquals(37.hours + 30.minutes, state.weekExpected)
        assertEquals(listOf("Planning"), state.todayEntries.map { it.note })
        assertTrue(state.showScheduleHint)
    }

    @Test
    fun clockInSavesTheNoteAndTicksEverySecond() = runTest {
        val viewModel = viewModel()

        viewModel.onEvent(TodayEvent.NoteChanged("Planning"))
        viewModel.onEvent(TodayEvent.ClockIn)
        runCurrent()

        val running = entries.entries.value.single()
        assertNull(running.end)
        assertEquals("Planning", running.note)
        assertEquals(RunningEntryUi(running.id, LocalTime(14, 0), SinceDay.Today), viewModel.uiState.value.running)
        assertEquals("Planning", viewModel.uiState.value.note)

        time.current += 90.seconds
        advanceTimeBy(1_001)

        assertEquals(90.seconds, viewModel.uiState.value.todayWorked)
        assertEquals(1, viewModel.uiState.value.todayEntries.size)
    }

    @Test
    fun clockOutSavesTheEditedNoteAndStops() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        val viewModel = viewModel()

        viewModel.onEvent(TodayEvent.NoteChanged("Review"))
        viewModel.onEvent(TodayEvent.ClockOut)
        runCurrent()

        val stopped = entries.entries.value.single()
        assertEquals(time.current, stopped.end)
        assertEquals("Review", stopped.note)
        val state = viewModel.uiState.value
        assertNull(state.running)
        assertEquals("", state.note)
        assertEquals(1.hours, state.todayWorked)
    }

    @Test
    fun noteIsSavedToTheRunningEntryOnceTypingPauses() = runTest {
        entries.add(at("2026-12-09", "13:00"), null, zone)
        val viewModel = viewModel()

        viewModel.onEvent(TodayEvent.NoteChanged("Rev"))
        viewModel.onEvent(TodayEvent.NoteChanged("Review"))
        assertEquals("", entries.entries.value.single().note)

        advanceTimeBy(501)

        assertEquals("Review", entries.entries.value.single().note)
    }

    @Test
    fun longRunningEntryAsksToFixOrKeep() = runTest {
        val id = entries.add(at("2026-12-08", "18:40"), null, zone)
        val viewModel = viewModel()

        val state = viewModel.uiState.value
        assertTrue(state.showLongRunningPrompt)
        assertEquals(SinceDay.Yesterday, assertNotNull(state.running).sinceDay)
        // It counts on the day it started, not today.
        assertEquals(Duration.ZERO, state.todayWorked)

        val effect = async { viewModel.effects.first() }
        viewModel.onEvent(TodayEvent.FixLongRunning)
        runCurrent()
        assertEquals(TodayEffect.OpenEntry(id), effect.await())

        viewModel.onEvent(TodayEvent.DismissLongRunning)
        runCurrent()
        assertFalse(viewModel.uiState.value.showLongRunningPrompt)
    }

    @Test
    fun entryTapAndAddManuallyOpenTheEditor() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), at("2026-12-09", "12:00"), zone)
        val viewModel = viewModel()

        val opened = async { viewModel.effects.first() }
        viewModel.onEvent(TodayEvent.OpenEntry(id))
        runCurrent()
        assertEquals(TodayEffect.OpenEntry(id), opened.await())

        val added = async { viewModel.effects.first() }
        viewModel.onEvent(TodayEvent.AddEntry)
        runCurrent()
        assertEquals(TodayEffect.AddEntry, added.await())
    }

    @Test
    fun dayOffHasNoExpectedHours() = runTest {
        time.current = at("2026-12-12", "10:00") // Saturday

        val state = viewModel().uiState.value

        assertEquals(Duration.ZERO, state.todayExpected)
        assertEquals(37.hours + 30.minutes, state.weekExpected)
    }

    @Test
    fun weekFollowsTheWeekStartSetting() = runTest {
        settings.settings.update { it.copy(weekStart = DayOfWeek.SUNDAY) }
        entries.add(at("2026-12-06", "10:00"), at("2026-12-06", "12:00"), zone) // Sunday

        val state = viewModel().uiState.value

        assertEquals(2.hours, state.weekWorked)
    }

    @Test
    fun scheduleHintHidesOnceTheUserSavesHours() = runTest {
        schedules.schedules.update {
            it + WorkSchedule(id = 2, effectiveFrom = LocalDate(2026, 12, 1), days = ScheduleDefaults.days())
        }

        assertFalse(viewModel().uiState.value.showScheduleHint)
    }

    /** T-SCHED-053 · REQ-SCHED-040 */
    @Test
    fun tSched053TodayShowsTheScheduleHintOnlyWhileTheDefaultIsTheOnlyVersion() = runTest {
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.showScheduleHint)

        schedules.schedules.update {
            it + WorkSchedule(id = 2, effectiveFrom = LocalDate(2026, 12, 7), days = ScheduleDefaults.days())
        }
        runCurrent()

        assertFalse(viewModel.uiState.value.showScheduleHint)
    }
}
