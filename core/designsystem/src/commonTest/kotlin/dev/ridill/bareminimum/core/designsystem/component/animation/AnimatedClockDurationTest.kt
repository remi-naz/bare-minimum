package dev.ridill.bareminimum.core.designsystem.component.animation

import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnimatedClockDurationTest {

    @Test
    fun englishFormatSplitsIntoPartsAndSeparators() {
        assertEquals(
            listOf(
                ClockPiece.Hours,
                ClockPiece.Literal("h:"),
                ClockPiece.Minutes,
                ClockPiece.Literal("m:"),
                ClockPiece.Seconds,
                ClockPiece.Literal("s"),
            ),
            clockPieces("\uE000h:\uE001m:\uE002s"),
        )
    }

    @Test
    fun translatedFormatKeepsItsOwnOrderAndText() {
        assertEquals(
            listOf(
                ClockPiece.Literal("("),
                ClockPiece.Seconds,
                ClockPiece.Literal(") "),
                ClockPiece.Hours,
                ClockPiece.Minutes,
            ),
            clockPieces("(\uE002) \uE000\uE001"),
        )
    }

    @Test
    fun formatWithoutPartsIsOneLiteral() {
        assertEquals(listOf(ClockPiece.Literal("--")), clockPieces("--"))
    }
}
