package dev.ridill.bareminimum.feature.settings.impl.home

import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.feature.settings.impl.FakeSettingsRepository
import dev.ridill.bareminimum.feature.settings.impl.FakeTimeProvider
import dev.ridill.bareminimum.feature.settings.impl.FakeWorkScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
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
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class SettingsViewModelTest {

    private val zone = TimeZone.of("Europe/Berlin")
    private val time = FakeTimeProvider(LocalDateTime(LocalDate(2026, 12, 10), LocalTime(10, 0)).toInstant(zone), zone)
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

    private fun TestScope.viewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(schedules, settings, time)
        backgroundScope.launch { viewModel.uiState.collect {} }
        runCurrent()
        return viewModel
    }

    @Test
    fun summarizesTheScheduleInForceToday() = runTest {
        val state = viewModel().uiState.value

        assertEquals(DayOfWeek.MONDAY, state.weekStart)
        assertEquals(DayOfWeek.entries.take(5), state.workingDays)
        assertEquals(37.hours + 30.minutes, state.weeklyExpected)
    }

    @Test
    fun followsSavedSchedules() = runTest {
        val viewModel = viewModel()
        val days = ScheduleDefaults.days().let { days ->
            days + (DayOfWeek.FRIDAY to days.getValue(DayOfWeek.FRIDAY).copy(isWorking = false))
        }

        schedules.saveSchedule(days, LocalDate(2026, 12, 10))
        runCurrent()

        assertEquals(DayOfWeek.entries.take(4), viewModel.uiState.value.workingDays)
        assertEquals(30.hours, viewModel.uiState.value.weeklyExpected)
    }

    @Test
    fun setsTheWeekStartAndReordersWorkingDays() = runTest {
        val viewModel = viewModel()
        settings.settings.value = settings.settings.value.copy(weekStart = DayOfWeek.MONDAY)
        val days = ScheduleDefaults.days().let { days ->
            days + (DayOfWeek.SUNDAY to days.getValue(DayOfWeek.SUNDAY).copy(isWorking = true))
        }
        schedules.saveSchedule(days, LocalDate(2026, 12, 10))

        viewModel.onEvent(SettingsEvent.SetWeekStart(DayOfWeek.SUNDAY))
        runCurrent()

        assertEquals(DayOfWeek.SUNDAY, settings.settings.value.weekStart)
        assertEquals(DayOfWeek.SUNDAY, viewModel.uiState.value.weekStart)
        assertEquals(DayOfWeek.SUNDAY, viewModel.uiState.value.workingDays.first())
    }

    @Test
    fun openScheduleSendsAnEffect() = runTest {
        val viewModel = viewModel()
        val effect = async { viewModel.effects.first() }

        viewModel.onEvent(SettingsEvent.OpenSchedule)
        runCurrent()

        assertEquals(SettingsEffect.OpenSchedule, effect.await())
    }
}
