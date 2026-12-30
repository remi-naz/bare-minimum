package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.EntryBreak
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/** `(end ?: now) - start`, never negative. A running entry counts up to [now]. */
public fun TimeEntry.duration(now: Instant): Duration =
    ((end ?: now) - start).coerceAtLeast(Duration.ZERO)

/** The end used for totals: the stored end, or [now] while running. Never before the start. */
internal fun TimeEntry.effectiveEnd(now: Instant): Instant = maxOf(end ?: now, start)

/**
 * The local date an entry belongs to: the date of its start in the zone where it started. An
 * entry crossing midnight counts whole on this day.
 */
public fun TimeEntry.attributedDate(): LocalDate = localDateOf(start, zoneId)

/** The local date of [instant] in the IANA zone [zoneId]. */
public fun localDateOf(instant: Instant, zoneId: String): LocalDate =
    instant.toLocalDateTime(TimeZone.of(zoneId)).date

/** True while the entry runs and has run longer than [EntryRules.LongRunningThreshold]. */
public fun TimeEntry.isRunningTooLong(now: Instant): Boolean =
    end == null && duration(now) > EntryRules.LongRunningThreshold

/** True when the entry, running up to [now] or finished, is longer than [EntryRules.MaxDuration]. */
public fun TimeEntry.exceedsMaxDuration(now: Instant): Boolean = duration(now) > EntryRules.MaxDuration

/** The break that has not ended yet, or null. */
public val TimeEntry.openBreak: EntryBreak?
    get() = breaks.firstOrNull { it.end == null }

/** The total of the entry's breaks, an open break counting up to [now]. */
public fun TimeEntry.breakTime(now: Instant): Duration =
    breaks.fold(Duration.ZERO) { total, entryBreak ->
        total + ((entryBreak.end ?: now) - entryBreak.start).coerceAtLeast(Duration.ZERO)
    }

/** [duration] without the entry's breaks, never negative. */
public fun TimeEntry.workedDuration(now: Instant): Duration =
    (duration(now) - breakTime(now)).coerceAtLeast(Duration.ZERO)
