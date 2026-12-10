package dev.ridill.bareminimum.core.domain.calc

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Limits from the product spec. */
object EntryRules {
    /** An entry cannot be longer than this. */
    val MaxDuration: Duration = 24.hours

    /** A running entry older than this asks the user to confirm or fix its end. */
    val LongRunningThreshold: Duration = 16.hours

    /** Maximum note length in characters. */
    const val MAX_NOTE_LENGTH: Int = 140
}
