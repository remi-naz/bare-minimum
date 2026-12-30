package dev.ridill.bareminimum.core.common.time

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The only source of "now" and the device time zone. Inject it instead of calling [Clock.System]
 * directly, so tests can use a fixed clock.
 */
public interface TimeProvider {
    public fun now(): Instant
    public fun timeZone(): TimeZone

    public fun dateTimeNow(
        timeZone: TimeZone = timeZone()
    ): LocalDateTime = now().toLocalDateTime(timeZone)
}

/** Reads the system clock and zone. Tests use a fake [TimeProvider] instead. */
internal class SystemTimeProvider : TimeProvider {
    override fun now(): Instant = Clock.System.now()
    override fun timeZone(): TimeZone = TimeZone.currentSystemDefault()
}
