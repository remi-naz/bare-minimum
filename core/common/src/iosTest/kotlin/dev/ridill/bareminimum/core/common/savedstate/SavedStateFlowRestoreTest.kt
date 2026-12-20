package dev.ridill.bareminimum.core.common.savedstate

import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedState
import androidx.savedstate.read
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.coroutines.flow.update
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The cases that encode or decode a value. They live in `iosTest` because on Android the saved
 * state is a `Bundle`, which `testAndroidHostTest` only has as a stub that throws "not mocked".
 */
internal class SavedStateFlowRestoreTest {

    @Test
    fun restoresTheSavedValueInsteadOfTheInitialValue() {
        val handle = SavedStateHandle(mapOf(PERIOD to encodeToSavedState(Period.MONTH)))

        val flow = handle.savedStateFlow(PERIOD) { Period.WEEK }

        assertEquals(Period.MONTH, flow.value)
    }

    @Test
    fun doesNotBuildTheInitialValueWhenAValueIsSaved() {
        val handle = SavedStateHandle(mapOf(PERIOD to encodeToSavedState(Period.MONTH)))

        handle.savedStateFlow<Period>(PERIOD) { error("The initial value must not be built") }
    }

    @Test
    fun restoresADate() {
        val day = LocalDate(2026, 12, 20)
        val handle = SavedStateHandle(mapOf(SELECTED_DAY to encodeToSavedState(day)))

        val flow = handle.savedStateFlow(SELECTED_DAY) { LocalDate(2026, 1, 1) }

        assertEquals(day, flow.value)
    }

    @Test
    fun restoresASavedNullInsteadOfANonNullInitialValue() {
        val handle = SavedStateHandle()
        handle.savedStateFlow<LocalDate?>(SELECTED_DAY) { null }
        val restoredHandle = handle.afterProcessDeath()

        val flow = restoredHandle.savedStateFlow<LocalDate?>(SELECTED_DAY) { LocalDate(2026, 1, 1) }

        assertNull(flow.value)
    }

    @Test
    fun savesTheCurrentValueWhenTheHandleSavesItsState() {
        val handle = SavedStateHandle()
        val flow = handle.savedStateFlow(PERIOD) { Period.WEEK }

        flow.update { Period.MONTH }

        val saved = handle.saveState().read { getSavedState(PERIOD) }
        assertEquals(Period.MONTH, decodeFromSavedState<Period>(saved))
    }

    @Test
    fun aValueWrittenBeforeProcessDeathIsRestoredAfterIt() {
        val handle = SavedStateHandle()
        val flow = handle.savedStateFlow(SELECTION) { Selection(day = null, period = Period.WEEK) }
        val edited = Selection(day = LocalDate(2026, 12, 20), period = Period.MONTH)
        flow.update { edited }
        val restoredHandle = handle.afterProcessDeath()

        val restored = restoredHandle.savedStateFlow(SELECTION) { Selection(day = null, period = Period.WEEK) }

        assertEquals(edited, restored.value)
    }
}

/**
 * Saves the handle's state as the system would before killing the process. `savedStateProvider()`
 * is restricted to the lifecycle library, but without a `SavedStateRegistryOwner` it is the only
 * way to trigger a save, and the restriction is a lint check that does not apply to these tests.
 */
@Suppress("RestrictedApi")
private fun SavedStateHandle.saveState(): SavedState = savedStateProvider().saveState()

private fun SavedStateHandle.afterProcessDeath(): SavedStateHandle =
    SavedStateHandle(saveState().read { toMap() })
