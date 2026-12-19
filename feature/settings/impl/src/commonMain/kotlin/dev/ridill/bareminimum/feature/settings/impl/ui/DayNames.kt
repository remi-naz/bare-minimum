package dev.ridill.bareminimum.feature.settings.impl.ui

import androidx.compose.runtime.Composable
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_friday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_monday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_friday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_monday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_saturday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_sunday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_thursday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_tuesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_narrow_wednesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_saturday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_friday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_monday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_saturday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_sunday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_thursday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_tuesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_short_wednesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_sunday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_thursday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_tuesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_wednesday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_1
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_10
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_11
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_12
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_2
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_3
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_4
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_5
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_6
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_7
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_8
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_9
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_1
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_10
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_11
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_12
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_2
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_3
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_4
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_5
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_6
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_7
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_8
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.month_short_9
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.format.char
import org.jetbrains.compose.resources.stringResource

/** The full weekday name, for example "Monday". */
@Composable
internal fun dayName(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> Res.string.day_monday
        DayOfWeek.TUESDAY -> Res.string.day_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_thursday
        DayOfWeek.FRIDAY -> Res.string.day_friday
        DayOfWeek.SATURDAY -> Res.string.day_saturday
        DayOfWeek.SUNDAY -> Res.string.day_sunday
    },
)

/** The short weekday name, for example "Mon". */
@Composable
internal fun shortDayName(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> Res.string.day_short_monday
        DayOfWeek.TUESDAY -> Res.string.day_short_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_short_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_short_thursday
        DayOfWeek.FRIDAY -> Res.string.day_short_friday
        DayOfWeek.SATURDAY -> Res.string.day_short_saturday
        DayOfWeek.SUNDAY -> Res.string.day_short_sunday
    },
)

/** The one-letter weekday label on the working-day toggles, for example "M". */
@Composable
internal fun narrowDayName(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> Res.string.day_narrow_monday
        DayOfWeek.TUESDAY -> Res.string.day_narrow_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_narrow_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_narrow_thursday
        DayOfWeek.FRIDAY -> Res.string.day_narrow_friday
        DayOfWeek.SATURDAY -> Res.string.day_narrow_saturday
        DayOfWeek.SUNDAY -> Res.string.day_narrow_sunday
    },
)

/** The full month name, for example "December". */
@Composable
internal fun monthName(month: Month): String = stringResource(
    when (month) {
        Month.JANUARY -> Res.string.month_1
        Month.FEBRUARY -> Res.string.month_2
        Month.MARCH -> Res.string.month_3
        Month.APRIL -> Res.string.month_4
        Month.MAY -> Res.string.month_5
        Month.JUNE -> Res.string.month_6
        Month.JULY -> Res.string.month_7
        Month.AUGUST -> Res.string.month_8
        Month.SEPTEMBER -> Res.string.month_9
        Month.OCTOBER -> Res.string.month_10
        Month.NOVEMBER -> Res.string.month_11
        Month.DECEMBER -> Res.string.month_12
    },
)

/** The short month name, for example "Dec". */
@Composable
internal fun shortMonthName(month: Month): String = stringResource(
    when (month) {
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
    },
)

/** `09:00`, 24-hour, as on the Today screen. */
internal val TimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
}
