package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** The break dialog's open state and typed minutes (REQ-SCHED-044 to REQ-SCHED-046). */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelBreakDialogTest : ScheduleViewModelTestBase() {

    private val thursday = DayOfWeek.THURSDAY

    /** T-SCHED-057 · REQ-SCHED-044, REQ-SCHED-046 */
    @Test
    fun tSched057TheBreakDialogOpensAndClosesWithTheDaySheet() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(thursday))
        assertFalse(viewModel.state.value.isBreakDialogVisible)

        send(viewModel, ScheduleIntent.OnBreakClick)
        assertTrue(viewModel.state.value.isBreakDialogVisible)

        send(viewModel, ScheduleIntent.OnBreakDialogDismiss)
        assertFalse(viewModel.state.value.isBreakDialogVisible)

        send(viewModel, ScheduleIntent.OnBreakClick, ScheduleIntent.OnDayTimingEditDismiss)
        assertFalse(viewModel.state.value.isBreakDialogVisible)
        assertFalse(viewModel.state.value.hasChanges)
    }

    /** T-SCHED-058 · REQ-SCHED-045, REQ-SCHED-046 */
    @Test
    fun tSched058TheTypedBreakIsKeptAsTypedUntilOk() = runTest {
        val viewModel = viewModel()
        send(viewModel, ScheduleIntent.OnDayTimingClick(thursday), ScheduleIntent.OnBreakClick)

        send(viewModel, ScheduleIntent.OnBreakTypeClick(minutes = 30))
        assertTrue(viewModel.state.value.isBreakTyping)
        assertEquals("30", viewModel.breakState.text.toString())

        viewModel.breakState.setTextAndPlaceCursorAtEnd("0")
        assertEquals("0", viewModel.breakState.text.toString())
        assertFalse(viewModel.state.value.hasChanges)

        send(viewModel, ScheduleIntent.OnBreakPickClick)
        assertFalse(viewModel.state.value.isBreakTyping)

        send(viewModel, ScheduleIntent.OnBreakTypeClick(minutes = 30))
        viewModel.breakState.setTextAndPlaceCursorAtEnd("45")
        send(viewModel, ScheduleIntent.OnBreakChange(45))
        assertEquals(45.minutes, viewModel.state.value.dayTiming.getValue(thursday).breakDuration)
        assertFalse(viewModel.state.value.isBreakDialogVisible)
        assertFalse(viewModel.state.value.isBreakTyping)
        assertEquals("", viewModel.breakState.text.toString())

        send(viewModel, ScheduleIntent.OnBreakClick, ScheduleIntent.OnBreakTypeClick(minutes = 45))
        viewModel.breakState.setTextAndPlaceCursorAtEnd("10")
        send(viewModel, ScheduleIntent.OnBreakDialogDismiss)
        assertEquals(45.minutes, viewModel.state.value.dayTiming.getValue(thursday).breakDuration)
        assertEquals("", viewModel.breakState.text.toString())
    }
}
