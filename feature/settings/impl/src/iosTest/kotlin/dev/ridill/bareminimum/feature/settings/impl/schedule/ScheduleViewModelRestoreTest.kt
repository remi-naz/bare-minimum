package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedState
import androidx.savedstate.read
import dev.ridill.bareminimum.core.common.savedstate.savedStateFlow
import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The cases that decode saved state. They live in `iosTest` because on Android the saved state is a
 * `Bundle`, which `testAndroidHostTest` only has as a stub that throws "not mocked" (ARCH-69).
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModelRestoreTest : ScheduleViewModelTestBase() {

    private val saturdayHours = DayTiming(LocalTime(10, 0), LocalTime(14, 0), breakDuration = null)
    private val workingDays = DayOfWeek.entries.take(6).toSet()
    private val timings: Map<DayOfWeek, DayTiming?> =
        DayOfWeek.entries.take(5).associateWith { DefaultHours } + (DayOfWeek.SATURDAY to saturdayHours)

    /**
     * A handle as the system restores it after process death: the draft is written through
     * `savedStateFlow` with the ViewModel's keys and types, then saved and rebuilt, because the
     * encoding configuration is internal to `core:common`.
     */
    private fun handle(areDialogsOpen: Boolean): SavedStateHandle {
        val sheet: Map.Entry<DayOfWeek, DayTiming?>? =
            if (areDialogsOpen) timings.entries.first { it.key == DayOfWeek.SATURDAY } else null
        val before = SavedStateHandle()
        before.savedStateFlow<Set<DayOfWeek>?>("WORKING_DAY_SELECTION") { workingDays }
        before.savedStateFlow<Map<DayOfWeek, DayTiming?>?>("DAY_TIMING_SELECTION") { timings }
        before.savedStateFlow<Map.Entry<DayOfWeek, DayTiming?>?>("DAY_TIMING_EDIT_SELECTION") { sheet }
        before["IS_COPY_DIALOG_VISIBLE"] = areDialogsOpen
        before["IS_DISCARD_DIALOG_VISIBLE"] = areDialogsOpen
        return before.afterProcessDeath()
    }

    /** T-SCHED-045 · REQ-SCHED-029 */
    @Test
    fun tSched045TheDraftSheetAndDialogsComeBackAfterProcessDeath() = runTest {
        val open = viewModel(handle(areDialogsOpen = true)).state.value

        assertEquals(workingDays, open.workingDaySelection)
        assertEquals(saturdayHours, open.dayTiming[DayOfWeek.SATURDAY])
        assertEquals(DayOfWeek.SATURDAY, open.editingDayTimingEntry?.key)
        assertTrue(open.isCopyDialogVisible)
        assertTrue(open.isDiscardDialogVisible)

        val closed = viewModel(handle(areDialogsOpen = false)).state.value

        assertEquals(workingDays, closed.workingDaySelection)
        assertEquals(saturdayHours, closed.dayTiming[DayOfWeek.SATURDAY])
        assertNull(closed.editingDayTimingEntry)
        assertFalse(closed.isCopyDialogVisible)
        assertFalse(closed.isDiscardDialogVisible)
    }

    /** T-SCHED-046 · REQ-SCHED-030 */
    @Test
    fun tSched046TheEffectiveDateIsWorkedOutAgainAfterProcessDeath() = runTest {
        // The draft was saved on Thursday 2026-12-10; the screen is rebuilt on Tuesday 2026-12-15.
        time.current = instantAt("2026-12-15", "10:00")

        val state = viewModel(handle(areDialogsOpen = false)).state.value

        assertEquals(LocalDate(2026, 12, 14), state.effectiveFrom)
        assertEquals(workingDays, state.workingDaySelection)
    }
}

/** Saves the handle's state as the system would before killing the process, and rebuilds it. */
@Suppress("RestrictedApi")
private fun SavedStateHandle.afterProcessDeath(): SavedStateHandle =
    SavedStateHandle(savedStateProvider().saveState().read { toMap() })
