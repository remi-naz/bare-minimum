package dev.ridill.bareminimum.feature.settings.impl.ui

import androidx.compose.runtime.Composable
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_friday
import dev.ridill.bareminimum.feature.settings.impl.generated.resources.day_monday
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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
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

/** `09:00`, 24-hour, as on the Today screen. */
internal val TimeFormat = LocalTime.Format {
    hour()
    char(':')
    minute()
}
