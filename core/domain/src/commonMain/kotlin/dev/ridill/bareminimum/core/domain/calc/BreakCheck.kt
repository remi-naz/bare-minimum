package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.common.time.minus
import kotlinx.datetime.LocalTime
import kotlin.time.Duration.Companion.minutes

/** Why a break does not fit its shift; the break dialog maps it to its text. */
public enum class BreakNote { EndBeforeStart, BreakTooLong }

/** What the break dialog shows for a shift and a break. [note] is null when nothing is wrong. */
public data class BreakCheck(val isOkEnabled: Boolean, val note: BreakNote?)

/** Checks that the break leaves some of the shift from [start] to [end] to work. */
public fun checkBreak(start: LocalTime, end: LocalTime, breakMinutes: Int): BreakCheck {
    val shift = end - start
    val note = when {
        !shift.isPositive() -> BreakNote.EndBeforeStart
        breakMinutes.minutes >= shift -> BreakNote.BreakTooLong
        else -> null
    }
    return BreakCheck(isOkEnabled = note == null, note = note)
}
