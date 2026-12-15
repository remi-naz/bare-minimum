package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Instant

/** `(end ?: now) - start`, never negative. A running entry counts up to [now]. */
fun TimeEntry.duration(now: Instant): Duration =
    ((end ?: now) - start).coerceAtLeast(Duration.ZERO)

/** The end used for totals: the stored end, or [now] while running. Never before the start. */
internal fun TimeEntry.effectiveEnd(now: Instant): Instant = maxOf(end ?: now, start)

/**
 * The local date an entry belongs to: the date of its start in the zone where it started. An
 * entry crossing midnight counts whole on this day.
 */
fun TimeEntry.attributedDate(): LocalDate = localDateOf(start, zoneId)

/** The local date of [instant] in the IANA zone [zoneId]. */
fun localDateOf(instant: Instant, zoneId: String): LocalDate =
    instant.toLocalDateTime(TimeZone.of(zoneId)).date

/** True while the entry runs and has run longer than [EntryRules.LongRunningThreshold]. */
fun TimeEntry.isRunningTooLong(now: Instant): Boolean =
    end == null && duration(now) > EntryRules.LongRunningThreshold
