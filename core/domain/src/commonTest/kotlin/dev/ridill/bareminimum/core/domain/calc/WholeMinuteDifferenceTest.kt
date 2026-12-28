package dev.ridill.bareminimum.core.domain.calc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class WholeMinuteDifferenceTest {

    /** T-TODAY-043 · UI-TODAY-011, UI-TODAY-039 */
    @Test
    fun tToday043WholeMinuteDifferenceComparesWholeMinutes() {
        val expected = 7.hours + 30.minutes

        assertEquals(-1.minutes, wholeMinuteDifference(7.hours + 29.minutes + 40.seconds, expected))
        assertEquals(Duration.ZERO, wholeMinuteDifference(7.hours + 30.minutes + 20.seconds, expected))
        assertEquals(35.minutes, wholeMinuteDifference(8.hours + 5.minutes, expected))
        assertEquals(Duration.ZERO, wholeMinuteDifference(Duration.ZERO, Duration.ZERO))
    }
}
