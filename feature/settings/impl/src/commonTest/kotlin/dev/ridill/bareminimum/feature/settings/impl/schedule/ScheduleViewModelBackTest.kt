package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Leaving the Schedule screen. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelBackTest : ScheduleViewModelTestBase() {

    /** T-SCHED-036 · REQ-SCHED-025 */
    @Test
    fun tSched036BackWithNoChangesCloses() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)

        send(viewModel, ScheduleIntent.OnBackClick)

        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
        assertFalse(viewModel.state.value.isDiscardDialogVisible)
    }

    /** T-SCHED-037 · REQ-SCHED-026, REQ-SCHED-027, STATE-SCHED-006 */
    @Test
    fun tSched037BackWithChangesAsksKeepEditingKeepsAndDiscardClosesWithoutSaving() = runTest {
        val viewModel = viewModel()
        val effects = collectEffects(viewModel)
        toggle(viewModel, DayOfWeek.SUNDAY, on = true)

        send(viewModel, ScheduleIntent.OnBackClick)
        assertTrue(viewModel.state.value.isDiscardDialogVisible)
        assertEquals(emptyList(), effects)

        send(viewModel, ScheduleIntent.OnDiscardDismiss)
        assertFalse(viewModel.state.value.isDiscardDialogVisible)
        assertTrue(DayOfWeek.SUNDAY in viewModel.state.value.workingDaySelection)

        send(viewModel, ScheduleIntent.OnBackClick, ScheduleIntent.OnDiscardConfirm)
        assertEquals(listOf<ScheduleEffect>(ScheduleEffect.Close), effects)
        assertEquals(0, schedules.saveCalls)
    }
}
