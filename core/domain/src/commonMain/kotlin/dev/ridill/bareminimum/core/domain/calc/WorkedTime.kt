package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.TimeEntry
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * Total worked time of [entries], counting overlapping time once: the intervals
 * `start..(end ?: now)` of each entry, without its breaks, are merged, then summed. Callers pass
 * the entries of one day (see [attributedDate]); an entry crossing midnight is counted whole.
 */
internal fun workedTime(entries: List<TimeEntry>, now: Instant): Duration {
    val intervals = entries
        .flatMap { it.workIntervals(now) }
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

/**
 * The stretches of [this] entry that count as work: its span without its breaks. A break outside
 * the span is ignored, and an open break lasts until [now].
 */
private fun TimeEntry.workIntervals(now: Instant): List<Pair<Instant, Instant>> {
    val entryEnd = effectiveEnd(now)
    val intervals = mutableListOf<Pair<Instant, Instant>>()
    var cursor = start
    for (entryBreak in breaks.sortedBy { it.start }) {
        val breakStart = minOf(maxOf(entryBreak.start, cursor), entryEnd)
        val breakEnd = minOf(maxOf(entryBreak.end ?: now, breakStart), entryEnd)
        if (breakStart > cursor) intervals += cursor to breakStart
        cursor = breakEnd
    }
    if (entryEnd > cursor) intervals += cursor to entryEnd
    return intervals
}
