package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import androidx.savedstate.read
import dev.ridill.bareminimum.core.common.savedstate.savedStateFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * Restoring [TodayViewModel] after process death (TECH-TODAY-018). In `iosTest`, because on Android
 * the saved state is a `Bundle`, which `testAndroidHostTest` only has as a stub (ARCH-69).
 */
@OptIn(ExperimentalCoroutinesApi::class, SavedStateHandleSaveableApi::class)
internal class TodayViewModelRestoreTest : TodayViewModelTestBase() {

    /**
     * A handle as the system restores it after process death: the values are written with the
     * ViewModel's keys and types, then saved and rebuilt.
     */
    private fun handle(
        note: String? = null,
        noteEntryId: Long? = null,
        noteBase: String? = null,
        keptRunningEntryId: Long? = null,
    ): SavedStateHandle {
        val before = SavedStateHandle()
        if (note != null) before.saveable(key = "NOTE_STATE", saver = TextFieldState.Saver) { TextFieldState(note) }
        before.savedStateFlow<Long?>("NOTE_ENTRY_ID") { noteEntryId }
        before.savedStateFlow<String?>("NOTE_BASE") { noteBase }
        before.savedStateFlow<Long?>("KEPT_RUNNING_ENTRY_ID") { keptRunningEntryId }
        return before.afterProcessDeath()
    }

    /** T-TODAY-070 · REQ-TODAY-059 */
    @Test
    fun tToday070ANoteTypedOffTheClockSurvivesProcessDeath() = runTest {
        val viewModel = viewModel(handle(note = "Standup notes"))

        assertEquals("Standup notes", viewModel.noteState.text.toString())
    }

    /** T-TODAY-071 · REQ-TODAY-014, REQ-TODAY-055 */
    @Test
    fun tToday071ANoteTypedOnTheClockComesBackOnlyForTheSameEntry() = runTest {
        val id = entries.add(at("2026-12-09", "09:00"), null, zone, note = "Planning")
        val sameEntry = viewModel(handle(note = "Draft", noteEntryId = id, noteBase = "Planning"))

        assertEquals("Draft", sameEntry.noteState.text.toString())
        advance(500.milliseconds)
        assertEquals("Draft", entries.entries.value.single().note)

        // The entry ended while the app was gone, and nothing runs now.
        val ended = FakeTimeEntryRepository()
        val endedId = ended.add(at("2026-12-09", "09:00"), at("2026-12-09", "13:00"), zone, note = "Planning")
        val restored = viewModel(handle(note = "Draft", noteEntryId = endedId, noteBase = "Planning"), entryRepository = ended)

        assertEquals("", restored.noteState.text.toString())
    }

    /** T-TODAY-072 · REQ-TODAY-058, STATE-TODAY-008 */
    @Test
    fun tToday072KeepRunningSurvivesProcessDeathButNotAFreshStart() = runTest {
        val id = entries.add(at("2026-12-08", "21:00"), null, zone)

        assertFalse(state(viewModel(handle(keptRunningEntryId = id))).isLongRunningBannerVisible)
        assertTrue(state(viewModel(SavedStateHandle())).isLongRunningBannerVisible)
    }
}

/** Saves the handle's state as the system would before killing the process, and rebuilds it. */
@Suppress("RestrictedApi")
private fun SavedStateHandle.afterProcessDeath(): SavedStateHandle =
    SavedStateHandle(savedStateProvider().saveState().read { toMap() })
