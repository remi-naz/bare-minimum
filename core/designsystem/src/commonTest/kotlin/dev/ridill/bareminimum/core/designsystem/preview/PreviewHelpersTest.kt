package dev.ridill.bareminimum.core.designsystem.preview

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class PreviewHelpersTest {

    @Test
    fun defaultIsFiveWords() {
        assertEquals("Lorem ipsum dolor sit amet", LoremIpsum.words())
    }

    @Test
    fun countPicksTheFirstWords() {
        assertEquals("Lorem ipsum dolor", LoremIpsum.words(3))
    }

    @Test
    fun oneWordHasNoSpaces() {
        assertEquals("Lorem", LoremIpsum.words(1))
    }

    @Test
    fun longCountsStartAgainFromLorem() {
        val text = LoremIpsum.words(200)
        assertEquals(200, text.split(" ").size)
        assertTrue("laborum Lorem ipsum" in text)
    }

    @Test
    fun zeroOrLessIsEmpty() {
        assertEquals("", LoremIpsum.words(0))
        assertEquals("", LoremIpsum.words(-2))
    }

    @Test
    fun booleanProviderGivesFalseThenTrue() {
        assertEquals(listOf(false, true), BooleanPreviewParameterProvider().values.toList())
    }
}
