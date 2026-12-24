package dev.ridill.bareminimum.core.designsystem.component.animation

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

internal class VerticalNumberSpinnerContentTest {

    @Test
    fun higherNumberComesInFromBelow() {
        assertEquals(1, spinDirection(from = 9, to = 10))
    }

    @Test
    fun lowerNumberComesInFromAbove() {
        assertEquals(-1, spinDirection(from = 10, to = 9))
    }

    @Test
    fun crossingZeroFollowsTheSign() {
        assertEquals(1, spinDirection(from = -1, to = 0))
        assertEquals(-1, spinDirection(from = 0, to = -1))
    }

    @Test
    fun durationsCompareByLengthNotByUnit() {
        assertEquals(1, spinDirection(from = 59.minutes, to = 1.hours))
        assertEquals(-1, spinDirection(from = 1.hours, to = 59.minutes))
    }
}
