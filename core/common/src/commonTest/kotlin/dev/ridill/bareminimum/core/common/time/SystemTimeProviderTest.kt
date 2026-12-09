package dev.ridill.bareminimum.core.common.time

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Instant

class SystemTimeProviderTest {

    @Test
    fun nowComesFromTheGivenClock() {
        val fixed = Instant.parse("2026-12-09T09:00:00Z")
        val provider = SystemTimeProvider(clock = object : Clock {
            override fun now(): Instant = fixed
        })

        assertEquals(fixed, provider.now())
    }
}
