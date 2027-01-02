package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.datetime.DayOfWeek
import kotlin.test.Test
import kotlin.test.assertEquals

internal class TogglePositionsTest {

    private val week = DayOfWeek.entries

    /** T-SCHED-060 · UI-SCHED-006, UI-SCHED-017 */
    @Test
    fun tSched060CheckedDaysFormOneRunWithOuterAndMiddleShapes() {
        val positions = togglePositions(week, DayOfWeek.entries.take(3).toSet())

        assertEquals(DayTogglePosition.Leading, positions.getValue(DayOfWeek.MONDAY))
        assertEquals(DayTogglePosition.Middle, positions.getValue(DayOfWeek.TUESDAY))
        assertEquals(DayTogglePosition.Trailing, positions.getValue(DayOfWeek.WEDNESDAY))
        assertEquals(DayTogglePosition.Unchecked, positions.getValue(DayOfWeek.THURSDAY))
    }

    @Test
    fun tSched060ASingleDayLeadsAndNoDayIsUnchecked() {
        assertEquals(
            DayTogglePosition.Leading,
            togglePositions(week, setOf(DayOfWeek.FRIDAY)).getValue(DayOfWeek.FRIDAY),
        )
        assertEquals(
            week.associateWith { DayTogglePosition.Unchecked },
            togglePositions(week, emptySet()),
        )
    }

    @Test
    fun tSched060TheOrderOfDaysIsTheOrderShown() {
        // A week starting on Sunday: Saturday is the last checked day, Sunday the first.
        val sundayFirst = listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
        val positions = togglePositions(sundayFirst, setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY))

        assertEquals(DayTogglePosition.Leading, positions.getValue(DayOfWeek.SUNDAY))
        assertEquals(DayTogglePosition.Middle, positions.getValue(DayOfWeek.MONDAY))
    }
}
