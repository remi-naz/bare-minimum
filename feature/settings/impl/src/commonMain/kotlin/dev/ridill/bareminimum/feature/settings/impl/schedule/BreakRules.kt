package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.common.time.minus
import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/** Why the break dialog's OK is disabled; the dialog maps it to its text. */
internal enum class BreakNote { EndBeforeStart, BreakTooLong }

/** What the break dialog shows for a shift and a break. [note] is null when nothing is wrong. */
internal data class BreakCheck(val isOkEnabled: Boolean, val note: BreakNote?)

/** The values the break wheels offer. */
internal data class BreakWheelValues(val hours: List<Int>, val minutes: List<Int>)

/** The typed break text: digits only, at most three of them. */
internal fun filterBreakInput(input: String): String =
    // Not isDigit: it also accepts digits of other scripts.
    input.filter { it in '0'..'9' }.take(MAX_BREAK_DIGITS)

/** The break in minutes for typed text; empty is 0. */
internal fun breakMinutesOf(text: String): Int = text.toIntOrNull() ?: 0

/** Checks that the break leaves some of the shift from [start] to [end] to work. */
internal fun checkBreak(start: LocalTime, end: LocalTime, breakMinutes: Int): BreakCheck {
    val shift = end - start
    val note = when {
        !shift.isPositive() -> BreakNote.EndBeforeStart
        breakMinutes.minutes >= shift -> BreakNote.BreakTooLong
        else -> null
    }
    return BreakCheck(isOkEnabled = note == null, note = note)
}

/**
 * Hours up to the last whole hour shorter than [shift] (2 for 3 h, 3 for 3 h 30 min) and minutes in
 * steps of 5. [currentBreakMinutes] can be off the wheels: typed between the steps, or set before the
 * shift got shorter. Its own values join them, so opening the dialog and confirming never changes it.
 */
internal fun breakWheelValues(shift: Duration, currentBreakMinutes: Int): BreakWheelValues {
    // A shift that ends before it starts still needs 0.
    val maxHours = ((shift.inWholeMinutes.toInt() - 1) / MINUTES_PER_HOUR).coerceAtLeast(0)
    return BreakWheelValues(
        hours = ((0..maxHours) + currentBreakMinutes / MINUTES_PER_HOUR).distinct().sorted(),
        minutes = ((0 until MINUTES_PER_HOUR step WHEEL_MINUTE_STEP) + currentBreakMinutes % MINUTES_PER_HOUR)
            .distinct()
            .sorted(),
    )
}

private const val MAX_BREAK_DIGITS = 3
private const val WHEEL_MINUTE_STEP = 5
internal const val MINUTES_PER_HOUR = 60
