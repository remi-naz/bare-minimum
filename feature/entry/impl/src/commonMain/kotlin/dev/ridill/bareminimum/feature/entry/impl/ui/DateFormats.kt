package dev.ridill.bareminimum.feature.entry.impl.ui

import androidx.compose.runtime.Composable
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_monday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_tuesday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_wednesday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_thursday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_friday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_saturday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.day_short_sunday
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_date_format
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_date_short_format
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_1
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_10
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_11
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_12
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_2
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_3
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_4
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_5
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_6
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_7
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_8
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.month_short_9
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** `09:00`, 24-hour, as on the Today screen. */
internal val TimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
}

/** "Wed, Dec 9, 2026". */
@Composable
internal fun formatDate(date: LocalDate): String = stringResource(
    Res.string.entry_date_format,
    stringResource(date.dayOfWeek.shortName()),
    stringResource(date.month.shortName()),
    date.day,
    date.year,
)

/** "Dec 9". */
@Composable
internal fun formatShortDate(date: LocalDate): String = stringResource(
    Res.string.entry_date_short_format,
    stringResource(date.month.shortName()),
    date.day,
)

private fun DayOfWeek.shortName(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_short_monday
    DayOfWeek.TUESDAY -> Res.string.day_short_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_short_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_short_thursday
    DayOfWeek.FRIDAY -> Res.string.day_short_friday
    DayOfWeek.SATURDAY -> Res.string.day_short_saturday
    DayOfWeek.SUNDAY -> Res.string.day_short_sunday
}

private fun Month.shortName(): StringResource = when (this) {
    Month.JANUARY -> Res.string.month_short_1
    Month.FEBRUARY -> Res.string.month_short_2
    Month.MARCH -> Res.string.month_short_3
    Month.APRIL -> Res.string.month_short_4
    Month.MAY -> Res.string.month_short_5
    Month.JUNE -> Res.string.month_short_6
    Month.JULY -> Res.string.month_short_7
    Month.AUGUST -> Res.string.month_short_8
    Month.SEPTEMBER -> Res.string.month_short_9
    Month.OCTOBER -> Res.string.month_short_10
    Month.NOVEMBER -> Res.string.month_short_11
    Month.DECEMBER -> Res.string.month_short_12
}
