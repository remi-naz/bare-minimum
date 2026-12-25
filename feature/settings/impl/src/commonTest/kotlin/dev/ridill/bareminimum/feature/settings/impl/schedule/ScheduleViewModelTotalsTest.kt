package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.domain.calc.expectedDuration
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** Totals, "has changes" and the day problems in [ScheduleViewModel]. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelTotalsTest : ScheduleViewModelTestBase() {

    /** T-SCHED-023 · REQ-SCHED-016, REQ-SCHED-017, UI-SCHED-008 */
    @Test
    fun tSched023TheWeeklyTotalSumsTheDraftWithInvalidDaysCountingZero() = runTest {
        val viewModel = viewModel()
        assertEquals(37.hours + 30.minutes, viewModel.state.value.weekTotal)

        edit(viewModel, DayOfWeek.FRIDAY, setEnd("13:00"))
        assertEquals(33.hours + 30.minutes, viewModel.state.value.weekTotal)

        edit(viewModel, DayOfWeek.MONDAY, setEnd("08:00"))
        val state = viewModel.state.value
        assertEquals(26.hours, state.weekTotal)
        assertEquals(Duration.ZERO, state.dayTiming.getValue(DayOfWeek.MONDAY).expectedDuration)
    }

    /** T-SCHED-024 · REQ-SCHED-018 */
    @Test
    fun tSched024TheWorkingDayCountFollowsTheDraft() = runTest {
        val viewModel = viewModel()
        assertEquals(5, viewModel.state.value.workingDayCount)

        toggle(viewModel, DayOfWeek.SATURDAY, on = true)
        assertEquals(6, viewModel.state.value.workingDayCount)

        toggle(viewModel, DayOfWeek.MONDAY, on = false)
        toggle(viewModel, DayOfWeek.TUESDAY, on = false)
        assertEquals(4, viewModel.state.value.workingDayCount)
    }

    /** T-SCHED-025 · REQ-SCHED-035 */
    @Test
    fun tSched025AWeekWithNoWorkingDaysTotalsZeroAndCanBeSaved() = runTest {
        val viewModel = viewModel()
        DayOfWeek.entries.forEach { toggle(viewModel, it, on = false) }

        val state = viewModel.state.value
        assertEquals(Duration.ZERO, state.weekTotal)
        assertEquals(0, state.workingDayCount)
        assertTrue(state.isSaveEnabled)

        send(viewModel, ScheduleIntent.OnSaveClick)

        val saved = schedules.schedules.value.last()
        assertEquals(7, saved.days.size)
        assertTrue(saved.days.values.none { it.isWorking })
    }

    /** T-SCHED-038 · REQ-SCHED-033, STATE-SCHED-002, STATE-SCHED-003, STATE-SCHED-009, STATE-SCHED-010, UI-SCHED-002 */
    @Test
    fun tSched038HasChangesFollowsWorkingDaysAndTheirDayHoursOnly() = runTest {
        schedules.schedules.update { it + shortWeek() }
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.hasChanges, "start")

        toggle(viewModel, DayOfWeek.SATURDAY, on = true)
        assertTrue(viewModel.state.value.hasChanges, "Saturday on")

        toggle(viewModel, DayOfWeek.SATURDAY, on = false)
        assertFalse(viewModel.state.value.hasChanges, "Saturday off")

        edit(viewModel, DayOfWeek.MONDAY, setBreak(30))
        assertTrue(viewModel.state.value.hasChanges, "Monday break 30")

        edit(viewModel, DayOfWeek.MONDAY, setBreak(15))
        assertFalse(viewModel.state.value.hasChanges, "Monday break back to 15")

        toggle(viewModel, DayOfWeek.FRIDAY, on = true)
        edit(viewModel, DayOfWeek.FRIDAY, setEnd("12:00"))
        toggle(viewModel, DayOfWeek.FRIDAY, on = false)
        assertFalse(viewModel.state.value.hasChanges, "Friday's day hours changed while off")
    }

    private fun TestScope.problemsAfter(vararg edits: Pair<DayOfWeek, ScheduleIntent>): ScheduleState {
        val viewModel = viewModel()
        edits.forEach { (day, intent) -> edit(viewModel, day, intent) }
        return viewModel.state.value
    }

    /** T-SCHED-039 · VAL-SCHED-004, VAL-SCHED-005, VAL-SCHED-006, UI-SCHED-026 */
    @Test
    fun tSched039InvalidWorkingDaysAreListedAsProblemsAndBlockSave() = runTest {
        val monday = DayOfWeek.MONDAY
        val tuesday = DayOfWeek.TUESDAY

        val endEqualsStart = problemsAfter(monday to setEnd("09:00"))
        assertEquals(mapOf(monday to WorkDayProblem.EndNotAfterStart), endEqualsStart.dayProblems)
        assertFalse(endEqualsStart.isSaveEnabled)

        assertEquals(
            mapOf(monday to WorkDayProblem.EndNotAfterStart),
            problemsAfter(monday to setEnd("08:59")).dayProblems,
        )

        // Without its 30 minute break: a break must be shorter than the shift (VAL-SCHED-005).
        val oneMinuteLong = problemsAfter(monday to setBreak(0), monday to setEnd("09:01"))
        assertEquals(emptyMap(), oneMinuteLong.dayProblems)
        assertTrue(oneMinuteLong.isSaveEnabled)

        val breakAsLongAsShift = problemsAfter(tuesday to setBreak(480))
        assertEquals(mapOf(tuesday to WorkDayProblem.BreakTooLong), breakAsLongAsShift.dayProblems)
        assertFalse(breakAsLongAsShift.isSaveEnabled)

        assertEquals(emptyMap(), problemsAfter(tuesday to setBreak(479)).dayProblems)

        val viewModel = viewModel()
        edit(viewModel, DayOfWeek.WEDNESDAY, setEnd("08:00"))
        toggle(viewModel, DayOfWeek.WEDNESDAY, on = false)
        assertEquals(emptyMap(), viewModel.state.value.dayProblems)
        assertTrue(viewModel.state.value.isSaveEnabled)

        // Fixing the day removes it from the map and enables Save again.
        val fixed = viewModel()
        edit(fixed, monday, setEnd("08:00"))
        assertFalse(fixed.state.value.isSaveEnabled)
        edit(fixed, monday, setEnd("16:00"))
        assertEquals(emptyMap(), fixed.state.value.dayProblems)
        assertTrue(fixed.state.value.isSaveEnabled)
    }

    // Not in the plan: Save needs changes as well as valid days.
    @Test
    fun saveIsDisabledWithoutChanges() = runTest {
        val viewModel = viewModel()
        assertFalse(viewModel.state.value.isSaveEnabled)

        toggle(viewModel, DayOfWeek.SATURDAY, on = true)
        assertTrue(viewModel.state.value.isSaveEnabled)

        toggle(viewModel, DayOfWeek.SATURDAY, on = false)
        assertFalse(viewModel.state.value.isSaveEnabled)
    }
}
