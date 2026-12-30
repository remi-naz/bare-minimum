package dev.ridill.bareminimum.core.common.time

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Emits "now" at once, then on every whole [period] of the clock (for example on each second).
 * Screens recompute live totals from stored instants on each tick; nothing counts in memory.
 */
public fun TimeProvider.ticker(period: Duration): Flow<Instant> = flow {
    val periodMs = period.inWholeMilliseconds
    require(periodMs > 0) { "period must be positive" }
    while (true) {
        val now = now()
        emit(now)
        delay(periodMs - now.toEpochMilliseconds().mod(periodMs))
    }
}
