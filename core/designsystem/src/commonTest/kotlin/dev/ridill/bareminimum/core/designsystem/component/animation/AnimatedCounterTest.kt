package dev.ridill.bareminimum.core.designsystem.component.animation

import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnimatedCounterTest {

    @Test
    fun numberUpToPlaceZeroIsTheWholeNumber() {
        assertEquals(1234L, 1234L.numberUpTo(0))
    }

    @Test
    fun numberUpToDropsTheDigitsRightOfThePlace() {
        assertEquals(123L, 1234L.numberUpTo(1))
        assertEquals(1L, 1234L.numberUpTo(3))
    }

    @Test
    fun rolloverStillRaisesEveryNumberUpToThePlace() {
        // 19 to 20: the ones digit goes 9 to 0, but the number up to it still rises, so it slides up.
        assertEquals(true, 20L.numberUpTo(0) > 19L.numberUpTo(0))
        assertEquals(true, 20L.numberUpTo(1) > 19L.numberUpTo(1))
    }

    @Test
    fun placeAboveTheLeadingDigitIsZero() {
        assertEquals(0L, 7L.numberUpTo(1))
    }

    @Test
    fun placeCountCountsDigits() {
        assertEquals(1, 0L.placeCount())
        assertEquals(1, 9L.placeCount())
        assertEquals(3, 100L.placeCount())
        assertEquals(10, 2_147_483_648L.placeCount())
    }


    @Test
    fun shortNumbersArePaddedUpToTheMinimum() {
        assertEquals(2, displayedPlaces(5L, minDigits = 2))
        assertEquals(2, displayedPlaces(0L, minDigits = 2))
    }

    @Test
    fun longNumbersKeepEveryDigit() {
        assertEquals(3, displayedPlaces(105L, minDigits = 2))
    }
}
