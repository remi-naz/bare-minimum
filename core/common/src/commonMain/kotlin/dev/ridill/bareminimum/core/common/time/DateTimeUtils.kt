package dev.ridill.bareminimum.core.common.time

import kotlinx.datetime.LocalTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The hour of this time, rounded up when it is past the full hour. 24 for times after 23:00. */
public fun LocalTime.ceilHour(): Int = if (minute == 0 && second == 0) hour else hour + 1

/**
 * Difference between two [LocalTime] to the nearest second.
 * `infix` method can be used as `LocalTime - LocalTime`
 */
public infix operator fun LocalTime.minus(other: LocalTime): Duration = (
        ((this.hour * 60 * 60) + (this.minute * 60) + this.second) -
                ((other.hour * 60 * 60) + (other.minute * 60) + other.second)
        ).seconds

public fun Duration?.orZeroSeconds(): Duration = this ?: 0.seconds