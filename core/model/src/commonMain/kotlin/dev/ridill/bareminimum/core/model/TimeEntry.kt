package dev.ridill.bareminimum.core.model

import kotlin.time.Instant

/** One stretch of work. [end] is null while the entry is running. */
data class TimeEntry(
    val id: Long,
    val start: Instant,
    val end: Instant?,
    /** IANA zone where the entry started, for example "Asia/Kolkata". */
    val zoneId: String,
    val note: String,
    val source: EntrySource,
    /** Set when a punched entry is changed by hand. */
    val editedAt: Instant?,
)

enum class EntrySource { PUNCH, MANUAL }
