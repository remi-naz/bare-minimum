package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class DayTimingTest {

    @Test
    fun expectedDurationIsTheShiftWithoutTheBreak() {
        assertEquals(7.hours + 30.minutes, DayTiming.DEFAULT_9_TO_5.expectedDuration)
        assertEquals(8.hours, DayTiming.DEFAULT_9_TO_5.copy(breakDuration = null).expectedDuration)
    }

    @Test
    fun endBeforeStartExpectsNothing() {
        val timing = DayTiming.DEFAULT_9_TO_5.copy(end = LocalTime(8, 0))

        assertEquals(Duration.ZERO, timing.expectedDuration)
    }

    @Test
    fun breakLongerThanTheShiftExpectsNothing() {
        val timing = DayTiming.DEFAULT_9_TO_5.copy(breakDuration = 9.hours)

        assertEquals(Duration.ZERO, timing.expectedDuration)
    }

    /** T-SCHED-022 · REQ-SCHED-017 */
    @Test
    fun tSched022ExpectedTimeOfOneDayAtItsBoundaries() {
        val nineToFive = DayTiming(LocalTime(9, 0), LocalTime(17, 0), breakDuration = null)

        assertEquals(7.hours + 30.minutes, nineToFive.copy(breakDuration = 30.minutes).expectedDuration)
        assertEquals(1.minutes, nineToFive.copy(breakDuration = 479.minutes).expectedDuration, "break 479")
        assertEquals(Duration.ZERO, nineToFive.copy(breakDuration = 480.minutes).expectedDuration, "break 480")
        assertEquals(Duration.ZERO, nineToFive.copy(breakDuration = 500.minutes).expectedDuration, "break 500")
        assertEquals(Duration.ZERO, DayTiming(LocalTime(9, 0), LocalTime(9, 0), breakDuration = null).expectedDuration)
        assertEquals(Duration.ZERO, DayTiming(LocalTime(9, 0), LocalTime(8, 0), breakDuration = null).expectedDuration)
        assertEquals(8.hours, nineToFive.expectedDuration)
    }
}
