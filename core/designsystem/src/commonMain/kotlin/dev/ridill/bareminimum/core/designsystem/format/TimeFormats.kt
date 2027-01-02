package dev.ridill.bareminimum.core.designsystem.format

import kotlinx.datetime.LocalTime
import kotlinx.datetime.format.DateTimeFormat
import kotlinx.datetime.format.char

/** A time as 24-hour hours and minutes, two digits each, split by a colon: `09:05`, `17:30`. */
public val HourMinuteColonFormat: DateTimeFormat<LocalTime> = LocalTime.Format {
    hour()
    char(':')
    minute()
}
