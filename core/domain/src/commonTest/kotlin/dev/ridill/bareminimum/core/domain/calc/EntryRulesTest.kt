package dev.ridill.bareminimum.core.domain.calc

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours

internal class EntryRulesTest {

    @Test
    fun limitsMatchTheProductSpec() {
        assertEquals(24.hours, EntryRules.MaxDuration)
        assertEquals(16.hours, EntryRules.LongRunningThreshold)
        assertEquals(140, EntryRules.MAX_NOTE_LENGTH)
    }
}
