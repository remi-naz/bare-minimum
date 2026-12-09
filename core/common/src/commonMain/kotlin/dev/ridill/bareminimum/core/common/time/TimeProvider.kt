package dev.ridill.bareminimum.core.common.time

import kotlinx.datetime.TimeZone
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The only source of "now" and the device time zone. Inject it instead of calling [Clock.System]
 * directly, so tests can use a fixed clock.
 */
interface TimeProvider {
    fun now(): Instant
    fun timeZone(): TimeZone
}

class SystemTimeProvider(
    private val clock: Clock = Clock.System,
) : TimeProvider {
    override fun now(): Instant = clock.now()
    override fun timeZone(): TimeZone = TimeZone.currentSystemDefault()
}
