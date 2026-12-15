package dev.ridill.bareminimum.core.designsystem.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class ClockPartsTest {

    @Test
    fun splitsHoursMinutesAndSeconds() {
        assertEquals(ClockParts(5, 48, 12), (5.hours + 48.minutes + 12.seconds).toClockParts())
    }

    @Test
    fun zeroIsAllZeros() {
        assertEquals(ClockParts(0, 0, 0), Duration.ZERO.toClockParts())
    }

    @Test
    fun negativeCountsAsZero() {
        assertEquals(ClockParts(0, 0, 0), (-3).minutes.toClockParts())
    }

    @Test
    fun partialSecondsRoundDown() {
        assertEquals(ClockParts(0, 0, 59), 59_999.milliseconds.toClockParts())
    }

    @Test
    fun hoursPastADayKeepCounting() {
        assertEquals(ClockParts(37, 30, 0), (37.hours + 30.minutes).toClockParts())
    }

    @Test
    fun paddedPartsHaveAtLeastTwoDigits() {
        assertEquals(Triple("05", "08", "00"), ClockParts(5, 8, 0).padded())
        assertEquals(Triple("00", "00", "00"), ClockParts(0, 0, 0).padded())
        assertEquals(Triple("105", "48", "12"), ClockParts(105, 48, 12).padded())
    }
}
