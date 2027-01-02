package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/** The break dialog's rules, as plain functions so they need no UI. */
internal class BreakRulesTest {

    /** T-SCHED-041 · VAL-SCHED-001 */
    @Test
    fun tSched041TheTypedBreakKeepsDigitsOnlyThreeAtMostAndEmptyIsZero() {
        val cases = listOf(
            Triple("45", "45", 45),
            Triple("4a5-", "45", 45),
            Triple("1234", "123", 123),
            Triple("", "", 0),
            Triple("007", "007", 7),
        )

        cases.forEach { [typed, kept, minutes] ->
            assertEquals(kept, filterBreakInput(typed), "kept text for \"$typed\"")
            assertEquals(minutes, breakMinutesOf(kept), "minutes for \"$typed\"")
        }
    }

    /** T-SCHED-043 · VAL-SCHED-003 */
    @Test
    fun tSched043TheBreakWheelsFitTheShiftAndHoldTheCurrentBreak() {
        val steps = (0..55 step 5).toList()

        assertEquals((0..7).toList(), breakWheelValues(8.hours, 0).hours)
        assertEquals((0..7).toList(), breakWheelValues(7.hours + 30.minutes, 0).hours)
        assertEquals(listOf(0), breakWheelValues(1.hours, 0).hours)
        assertEquals(listOf(0, 1), breakWheelValues(1.hours + 5.minutes, 0).hours)
        assertEquals(steps, breakWheelValues(8.hours, 0).minutes)
        assertEquals((steps + 32).sorted(), breakWheelValues(8.hours, 32).minutes)
        assertEquals(steps, breakWheelValues(8.hours, 30).minutes)

        val offStep = breakWheelValues(8.hours, 32)
        assertEquals(0, offStep.hourIndex)
        assertEquals(offStep.minutes.indexOf(32), offStep.minuteIndex)
        val onStep = breakWheelValues(8.hours, 90)
        assertEquals(1, onStep.hourIndex)
        assertEquals(6, onStep.minuteIndex)
    }
}
