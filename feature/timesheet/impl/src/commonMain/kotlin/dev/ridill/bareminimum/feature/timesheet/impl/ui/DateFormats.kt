package dev.ridill.bareminimum.feature.timesheet.impl.ui

import androidx.compose.runtime.Composable
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_monday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_tuesday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_wednesday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_thursday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_friday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_saturday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_sunday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_monday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_tuesday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_wednesday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_thursday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_friday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_saturday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.day_narrow_sunday
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_1
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_2
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_3
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_4
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_5
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_6
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_7
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_8
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_9
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_10
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_11
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_short_12
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_1
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_2
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_3
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_4
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_5
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_6
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_7
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_8
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_9
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_10
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_11
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.month_12
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_day_header
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_day_header_year
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_month_year
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_range_across_years
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_range_same_month
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.timesheet_range_same_year
import dev.ridill.bareminimum.feature.timesheet.impl.generated.resources.Res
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

/** "Dec 1 to 7, 2026", "Nov 30 to Dec 6, 2026" or "Dec 29, 2025 to Jan 4, 2026". */
@Composable
internal fun formatWeekRange(start: LocalDate, end: LocalDate): String = when {
    start.year != end.year -> stringResource(
        Res.string.timesheet_range_across_years,
        stringResource(start.month.shortName()), start.day, start.year,
        stringResource(end.month.shortName()), end.day, end.year,
    )
    start.month != end.month -> stringResource(
        Res.string.timesheet_range_same_year,
        stringResource(start.month.shortName()), start.day,
        stringResource(end.month.shortName()), end.day, end.year,
    )
    else -> stringResource(
        Res.string.timesheet_range_same_month,
        stringResource(start.month.shortName()), start.day, end.day, end.year,
    )
}

/** "December 2026". */
@Composable
internal fun formatMonthYear(date: LocalDate): String =
    stringResource(Res.string.timesheet_month_year, stringResource(date.month.fullName()), date.year)

/** "Monday, Dec 8", with the year when it is not [currentYear]. */
@Composable
internal fun formatDayHeader(date: LocalDate, currentYear: Int): String =
    if (date.year == currentYear) {
        stringResource(
            Res.string.timesheet_day_header,
            stringResource(date.dayOfWeek.fullName()),
            stringResource(date.month.shortName()),
            date.day,
        )
    } else {
        stringResource(
            Res.string.timesheet_day_header_year,
            stringResource(date.dayOfWeek.fullName()),
            stringResource(date.month.shortName()),
            date.day,
            date.year,
        )
    }

/** "Mo", the label under a week's bar. */
@Composable
internal fun narrowDayName(day: DayOfWeek): String = stringResource(day.narrowName())

private fun DayOfWeek.fullName(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_monday
    DayOfWeek.TUESDAY -> Res.string.day_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_thursday
    DayOfWeek.FRIDAY -> Res.string.day_friday
    DayOfWeek.SATURDAY -> Res.string.day_saturday
    DayOfWeek.SUNDAY -> Res.string.day_sunday
}

private fun DayOfWeek.narrowName(): StringResource = when (this) {
    DayOfWeek.MONDAY -> Res.string.day_narrow_monday
    DayOfWeek.TUESDAY -> Res.string.day_narrow_tuesday
    DayOfWeek.WEDNESDAY -> Res.string.day_narrow_wednesday
    DayOfWeek.THURSDAY -> Res.string.day_narrow_thursday
    DayOfWeek.FRIDAY -> Res.string.day_narrow_friday
    DayOfWeek.SATURDAY -> Res.string.day_narrow_saturday
    DayOfWeek.SUNDAY -> Res.string.day_narrow_sunday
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

private fun Month.fullName(): StringResource = when (this) {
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
}
