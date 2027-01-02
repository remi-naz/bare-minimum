package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.SavedStateHandle
import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Loading the saved schedule in [ScheduleViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelLoadTest : ScheduleViewModelTestBase() {

    /** T-SCHED-001 · REQ-SCHED-001, STATE-SCHED-008 */
    @Test
    fun tSched001OpensWithTheVersionInForceTodayDayOffHoursIncluded() = runTest {
        schedules.schedules.update {
            it + shortWeek(id = 2) + defaultWeek(id = 3, effectiveFrom = LocalDate(2027, 1, 4))
        }

        val viewModel = viewModel()

        val state = viewModel.state.value
        assertFalse(state.isLoading)
        assertEquals(DayOfWeek.entries.take(4).toSet(), state.workingDays)
        assertEquals(ShortHours, state.dayTiming[DayOfWeek.MONDAY])

        toggle(viewModel, DayOfWeek.FRIDAY, on = true)

        assertEquals(
            DayTiming(LocalTime(8, 0), LocalTime(11, 0), breakDuration = 15.minutes),
            viewModel.state.value.dayTiming[DayOfWeek.FRIDAY],
        )
    }

    /** T-SCHED-002 · REQ-SCHED-002 */
    @Test
    fun tSched002OpensWithTheDefaultScheduleWhenNothingIsStored() = runTest {
        schedules.schedules.update { emptyList() }

        val state = viewModel().state.value

        assertEquals(Weekdays.toSet(), state.workingDays)
        Weekdays.forEach { assertEquals(DefaultHours, state.dayTiming[it], "$it") }
        assertEquals(37.hours + 30.minutes, state.weekTotal)
    }

    /** T-SCHED-003 · REQ-SCHED-003 */
    @Test
    fun tSched003AChangeInStorageDoesNotReplaceTheDraft() = runTest {
        val viewModel = viewModel()
        toggle(viewModel, DayOfWeek.MONDAY, on = false)

        schedules.schedules.update { it + shortWeek(id = 2) }
        runCurrent()

        val state = viewModel.state.value
        assertEquals(DayOfWeek.entries.subList(1, 5).toSet(), state.workingDays)
        assertEquals(DefaultHours, state.dayTiming[DayOfWeek.TUESDAY])
        assertEquals(DefaultHours, state.dayTiming[DayOfWeek.FRIDAY])
    }

    /** T-SCHED-004 · STATE-SCHED-001 */
    @Test
    fun tSched004ShowsLoadingUntilTheScheduleIsReadAndBackStillCloses() = runTest {
        schedules.holdLoad = true
        val viewModel = viewModel()
        val events = collectEvents(viewModel)

        assertTrue(viewModel.state.value.isLoading)
        send(viewModel, ScheduleIntent.OnBackClick)

        assertEquals(listOf<ScheduleEvent>(ScheduleEvent.Close), events)
        assertFalse(viewModel.state.value.isDiscardDialogVisible)
    }

    /** T-SCHED-005 · REQ-SCHED-032 */
    @Test
    fun tSched005NothingIsWrittenBeforeSave() = runTest {
        val viewModel = viewModel()

        toggle(viewModel, DayOfWeek.SATURDAY, on = true)
        edit(viewModel, DayOfWeek.MONDAY, setEnd("16:00"))
        send(
            viewModel,
            ScheduleIntent.OnDayTimingClick(DayOfWeek.MONDAY),
            ScheduleIntent.OnCopyToClick,
            ScheduleIntent.OnCopyDayToggle(DayOfWeek.SUNDAY, checked = true),
            ScheduleIntent.OnCopyConfirm,
            ScheduleIntent.OnBackClick,
            ScheduleIntent.OnDiscardDismiss,
        )

        assertEquals(0, schedules.saveCalls)
        assertEquals(1, schedules.schedules.value.size)
        assertEquals(ScheduleDefaultsEffectiveFrom, schedules.schedules.value.single().effectiveFrom)
    }

    // Existing test, kept: not in the plan, but it guards the loading state.
    @Test
    fun saveDoesNothingBeforeTheScheduleHasLoaded() = runTest {
        // Loading starts with the first collector of the state, so without one nothing is loaded.
        val viewModel = ScheduleViewModel(SavedStateHandle(), schedules, settings, time)

        viewModel.onIntent(ScheduleIntent.OnSaveClick)
        runCurrent()

        assertTrue(viewModel.state.value.isLoading)
        assertEquals(1, schedules.schedules.value.size)
    }
}

private val ScheduleDefaultsEffectiveFrom = LocalDate(2000, 1, 1)
