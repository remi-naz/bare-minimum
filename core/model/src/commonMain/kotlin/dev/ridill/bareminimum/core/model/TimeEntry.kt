package dev.ridill.bareminimum.core.model

import kotlin.time.Instant

/** One stretch of work. [end] is null while the entry is running. */
public data class TimeEntry(
    val id: Long,
    val start: Instant,
    val end: Instant?,
    /** IANA zone where the entry started, for example "Asia/Kolkata". */
    val zoneId: String,
    val note: String,
    val source: EntrySource,
    /** Set when a punched entry is changed by hand. */
    val editedAt: Instant?,
    /** Recorded breaks, ordered by start. At most one is open, and only while the entry runs. */
    val breaks: List<EntryBreak> = emptyList(),
)

/** One recorded break of an entry. [end] is null while the break is open. */
public data class EntryBreak(
    val start: Instant,
    val end: Instant?,
)

public enum class EntrySource { PUNCH, MANUAL }
