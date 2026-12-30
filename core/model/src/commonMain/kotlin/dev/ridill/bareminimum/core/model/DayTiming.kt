package dev.ridill.bareminimum.core.model

import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlin.time.Duration

/**
 * The hours of one working day. Expected time is computed in the domain layer. Serializable so an
 * edited schedule survives process death.
 */
@Serializable
public data class DayTiming(
    val start: LocalTime,
    val end: LocalTime,
    val breakDuration: Duration?,
) {
    public companion object {
        public val Zero: DayTiming
            get() = DayTiming(
                start = LocalTime(0, 0),
                end = LocalTime(0, 0),
                breakDuration = null,
            )
    }
}
