package dev.ridill.bareminimum.core.common.time

import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.time.Clock

internal class SystemTimeProviderTest {

    @Test
    fun nowFollowsTheSystemClock() {
        val before = Clock.System.now()
        val now = SystemTimeProvider().now()
        val after = Clock.System.now()

        assertTrue(now in before..after)
    }
}
