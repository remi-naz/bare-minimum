package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.datetime.LocalTime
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

        cases.forEach { (typed, kept, minutes) ->
            assertEquals(kept, filterBreakInput(typed), "kept text for \"$typed\"")
            assertEquals(minutes, breakMinutesOf(kept), "minutes for \"$typed\"")
        }
    }

    /** T-SCHED-042 · VAL-SCHED-002, ERR-SCHED-003 */
    @Test
    fun tSched042OkNeedsAPositiveExpectedTime() {
        val nineToFive = LocalTime(9, 0) to LocalTime(17, 0)

        listOf(0, 479).forEach {
            assertEquals(BreakCheck(isOkEnabled = true, note = null), checkBreak(nineToFive.first, nineToFive.second, it), "break $it")
        }
        listOf(480, 481).forEach {
            assertEquals(
                BreakCheck(isOkEnabled = false, note = BreakNote.BreakTooLong),
                checkBreak(nineToFive.first, nineToFive.second, it),
                "break $it",
            )
        }
        val endBeforeStart = BreakCheck(isOkEnabled = false, note = BreakNote.EndBeforeStart)
        assertEquals(endBeforeStart, checkBreak(LocalTime(9, 0), LocalTime(9, 0), 0), "09:00-09:00")
        assertEquals(endBeforeStart, checkBreak(LocalTime(9, 0), LocalTime(8, 0), 0), "09:00-08:00")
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
    }
}
