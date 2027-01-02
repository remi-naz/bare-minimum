package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.datetime.DayOfWeek

/**
 * Where each of [days] sits in a connected toggle group whose checked days are [checked]: the checked
 * days form one connected run, so the first and last checked day get the outer shapes and the ones
 * between them the middle shape. [days] is in the order it is shown.
 */
internal fun togglePositions(
    days: List<DayOfWeek>,
    checked: Set<DayOfWeek>,
): Map<DayOfWeek, DayTogglePosition> {
    val checkedInOrder = days.filter { it in checked }
    return days.associateWith { day ->
        when (checkedInOrder.indexOf(day)) {
            -1 -> DayTogglePosition.Unchecked
            // A single checked day is both the first and the last; it takes the leading shape.
            0 -> DayTogglePosition.Leading
            checkedInOrder.lastIndex -> DayTogglePosition.Trailing
            else -> DayTogglePosition.Middle
        }
    }
}
