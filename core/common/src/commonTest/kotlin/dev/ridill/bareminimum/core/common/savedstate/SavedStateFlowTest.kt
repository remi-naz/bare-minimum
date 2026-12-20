package dev.ridill.bareminimum.core.common.savedstate

import androidx.lifecycle.SavedStateHandle
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The cases that never encode a value. Restoring and saving are tested in `iosTest`
 * (`SavedStateFlowRestoreTest`), because on Android the saved state is a `Bundle`, which the
 * JVM host tests only have as an unmocked stub.
 */
internal class SavedStateFlowTest {

    @Test
    fun startsFromTheInitialValueWhenNothingIsSaved() {
        val handle = SavedStateHandle()

        val flow = handle.savedStateFlow(PERIOD) { Period.WEEK }

        assertEquals(Period.WEEK, flow.value)
    }

    @Test
    fun startsFromANullInitialValue() {
        val handle = SavedStateHandle()

        val flow = handle.savedStateFlow<LocalDate?>(SELECTED_DAY) { null }

        assertNull(flow.value)
    }
}
