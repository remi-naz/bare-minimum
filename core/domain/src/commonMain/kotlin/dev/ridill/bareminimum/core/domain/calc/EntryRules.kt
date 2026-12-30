package dev.ridill.bareminimum.core.domain.calc

import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** Limits from the product spec. */
public object EntryRules {
    /** An entry cannot be longer than this. */
    public val MaxDuration: Duration = 24.hours

    /** A running entry older than this asks the user to confirm or fix its end. */
    public val LongRunningThreshold: Duration = 16.hours

    /** Maximum note length in characters. */
    public const val MAX_NOTE_LENGTH: Int = 140
}
