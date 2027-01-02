package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The days picked in the copy dialog (REQ-SCHED-012, REQ-SCHED-047, UI-SCHED-017). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelCopyPicksTest : ScheduleViewModelTestBase() {

    private val monday = DayOfWeek.MONDAY

    /** T-SCHED-061 · REQ-SCHED-012, UI-SCHED-017 */
    @Test
    fun tSched061PicksStartEmptyAndFormOneConnectedRunWithCopyEnabledOnlyWhenPicked() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), ScheduleIntent.OnCopyToClick)

        assertFalse(viewModel.state.value.isCopyConfirmEnabled)
        assertEquals(
            viewModel.state.value.copyTargetDays.associateWith { DayTogglePosition.Unchecked },
            viewModel.state.value.copyTogglePosition,
        )

        send(
            viewModel,
            ScheduleIntent.OnCopyDayToggle(DayOfWeek.TUESDAY, checked = true),
            ScheduleIntent.OnCopyDayToggle(DayOfWeek.WEDNESDAY, checked = true),
            ScheduleIntent.OnCopyDayToggle(DayOfWeek.THURSDAY, checked = true),
        )
        val picked = viewModel.state.value
        assertTrue(picked.isCopyConfirmEnabled)
        assertEquals(DayTogglePosition.Leading, picked.copyTogglePosition.getValue(DayOfWeek.TUESDAY))
        assertEquals(DayTogglePosition.Middle, picked.copyTogglePosition.getValue(DayOfWeek.WEDNESDAY))
        assertEquals(DayTogglePosition.Trailing, picked.copyTogglePosition.getValue(DayOfWeek.THURSDAY))

        send(viewModel, ScheduleIntent.OnCopyDayToggle(DayOfWeek.WEDNESDAY, checked = false))
        assertEquals(
            DayTogglePosition.Trailing,
            viewModel.state.value.copyTogglePosition.getValue(DayOfWeek.THURSDAY),
        )
        assertEquals(
            DayTogglePosition.Unchecked,
            viewModel.state.value.copyTogglePosition.getValue(DayOfWeek.WEDNESDAY),
        )
    }

    /** T-SCHED-062 · REQ-SCHED-012, REQ-SCHED-015 */
    @Test
    fun tSched062CopyWithNoPickDoesNothingAndACancelledDialogReopensEmpty() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(monday), ScheduleIntent.OnCopyToClick)

        send(viewModel, ScheduleIntent.OnCopyConfirm)
        assertTrue(viewModel.state.value.isCopyDialogVisible)
        assertFalse(viewModel.state.value.hasChanges)

        send(
            viewModel,
            ScheduleIntent.OnCopyDayToggle(DayOfWeek.FRIDAY, checked = true),
            ScheduleIntent.OnCopyDialogDismiss,
            ScheduleIntent.OnCopyToClick,
        )
        assertFalse(viewModel.state.value.isCopyConfirmEnabled)
        assertFalse(viewModel.state.value.hasChanges)
    }
}
