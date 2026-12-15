package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.TimeEntry
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Total worked time of [entries], counting overlapping time once: the intervals
 * `start..(end ?: now)` are merged, then summed. Callers pass the entries of one day (see
 * [attributedDate]); an entry crossing midnight is counted whole.
 */
internal fun workedTime(entries: List<TimeEntry>, now: Instant): Duration {
    val intervals = entries
        .map { it.start to it.effectiveEnd(now) }
        .filter { (start, end) -> end > start }
        .sortedBy { (start, _) -> start }

    var total = Duration.ZERO
    var currentStart: Instant? = null
    var currentEnd: Instant? = null
    for ((start, end) in intervals) {
        val openEnd = currentEnd
        if (openEnd == null || start > openEnd) {
            if (openEnd != null) total += openEnd - currentStart!!
            currentStart = start
            currentEnd = end
        } else if (end > openEnd) {
            currentEnd = end
        }
    }
    if (currentEnd != null) total += currentEnd - currentStart!!
    return total
}
