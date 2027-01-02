package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlin.time.Duration

/** The values the break wheels offer, and the position of the current break on each wheel. */
internal data class BreakWheelValues(
    val hours: List<Int>,
    val minutes: List<Int>,
    val hourIndex: Int,
    val minuteIndex: Int,
)

/** The typed break text: digits only, at most three of them. */
internal fun filterBreakInput(input: String): String =
    // Not isDigit: it also accepts digits of other scripts.
    input.filter { it in '0'..'9' }.take(MAX_BREAK_DIGITS)

/** The break in minutes for typed text; empty is 0. */
internal fun breakMinutesOf(text: String): Int = text.toIntOrNull() ?: 0

/**
 * Hours up to the last whole hour shorter than [shift] (2 for 3 h, 3 for 3 h 30 min) and minutes in
 * steps of 5. [currentBreakMinutes] can be off the wheels: typed between the steps, or set before the
 * shift got shorter. Its own values join them, so opening the dialog and confirming never changes it, and the indexes always find it.
 */
internal fun breakWheelValues(shift: Duration, currentBreakMinutes: Int): BreakWheelValues {
    // A shift that ends before it starts still needs 0.
    val maxHours = ((shift.inWholeMinutes.toInt() - 1) / MINUTES_PER_HOUR).coerceAtLeast(0)
    val hours = ((0..maxHours) + currentBreakMinutes / MINUTES_PER_HOUR).distinct().sorted()
    val minutes = ((0 until MINUTES_PER_HOUR step WHEEL_MINUTE_STEP) + currentBreakMinutes % MINUTES_PER_HOUR)
        .distinct()
        .sorted()
    return BreakWheelValues(
        hours = hours,
        minutes = minutes,
        hourIndex = hours.indexOf(currentBreakMinutes / MINUTES_PER_HOUR),
        minuteIndex = minutes.indexOf(currentBreakMinutes % MINUTES_PER_HOUR),
    )
}

private const val MAX_BREAK_DIGITS = 3
private const val WHEEL_MINUTE_STEP = 5
internal const val MINUTES_PER_HOUR = 60
