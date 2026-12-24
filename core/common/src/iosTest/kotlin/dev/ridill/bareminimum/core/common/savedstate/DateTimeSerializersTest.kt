package dev.ridill.bareminimum.core.common.savedstate

import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedState
import androidx.savedstate.read
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * In `iosTest` because Kotlin/Native is where an enum without `@Serializable` has no serializer
 * unless one is registered, and because the Android host tests cannot encode a saved state.
 */
internal class DateTimeSerializersTest {

    @Test
    fun aDayOfWeekSurvivesProcessDeath() {
        val handle = SavedStateHandle()
        handle.savedStateFlow(DAY) { DayOfWeek.MONDAY }.update { DayOfWeek.THURSDAY }

        val restored = handle.afterProcessDeath().savedStateFlow(DAY) { DayOfWeek.MONDAY }

        assertEquals(DayOfWeek.THURSDAY, restored.value)
    }

    @Test
    fun aMonthSurvivesProcessDeath() {
        val handle = SavedStateHandle()
        handle.savedStateFlow(MONTH) { Month.JANUARY }.update { Month.AUGUST }

        val restored = handle.afterProcessDeath().savedStateFlow(MONTH) { Month.JANUARY }

        assertEquals(Month.AUGUST, restored.value)
    }

    @Test
    fun aSavedNullDayOfWeekIsRestoredAsNull() {
        val handle = SavedStateHandle()
        handle.savedStateFlow<DayOfWeek?>(DAY) { DayOfWeek.FRIDAY }.update { null }

        val restored = handle.afterProcessDeath().savedStateFlow<DayOfWeek?>(DAY) { DayOfWeek.FRIDAY }

        assertNull(restored.value)
    }

    @Test
    fun aSetOfDaysSurvivesProcessDeath() {
        val days = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY)
        val handle = SavedStateHandle()
        handle.savedStateFlow<Set<DayOfWeek>>(DAYS) { emptySet() }.update { days }

        val restored = handle.afterProcessDeath().savedStateFlow<Set<DayOfWeek>>(DAYS) { emptySet() }

        assertEquals(days, restored.value)
    }
}

private const val DAY = "DAY"
private const val MONTH = "MONTH"
private const val DAYS = "DAYS"

// Same restricted-API use as SavedStateFlowRestoreTest: the only way to trigger a save without a
// SavedStateRegistryOwner.
@Suppress("RestrictedApi")
private fun SavedStateHandle.afterProcessDeath(): SavedStateHandle {
    val saved: SavedState = savedStateProvider().saveState()
    return SavedStateHandle(saved.read { toMap() })
}
