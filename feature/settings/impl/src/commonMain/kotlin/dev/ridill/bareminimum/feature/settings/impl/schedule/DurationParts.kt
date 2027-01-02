package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlin.time.Duration

internal enum class DurationUnit { Hours, Minutes }

/** One amount of a duration and its unit, such as the 5 and the hours of 5h 48m. */
internal data class DurationPart(val amount: Int, val unit: DurationUnit)

/**
 * The parts `formatDuration` shows for [total]: hours and minutes, rounded down, and only the
 * hours when the minutes are 0. A total that is not positive is `0` hours, so the rolling total
 * has something to roll from.
 */
internal fun durationParts(total: Duration): List<DurationPart> {
    if (!total.isPositive()) return listOf(DurationPart(0, DurationUnit.Hours))
    val minutes = total.inWholeMinutes
    val hours = (minutes / MINUTES_PER_HOUR).toInt()
    val restMinutes = (minutes % MINUTES_PER_HOUR).toInt()
    return buildList {
        if (hours > 0) add(DurationPart(hours, DurationUnit.Hours))
        // Under an hour the minutes show even at 0, as formatDuration does for a few seconds.
        if (restMinutes > 0 || hours == 0) add(DurationPart(restMinutes, DurationUnit.Minutes))
    }
}
