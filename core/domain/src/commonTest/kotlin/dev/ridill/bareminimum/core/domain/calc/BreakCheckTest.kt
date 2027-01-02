package dev.ridill.bareminimum.core.domain.calc

import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

/** Whether a break fits its shift, as the break dialog needs to know. */
internal class BreakCheckTest {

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
}
