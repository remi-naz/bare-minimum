package dev.ridill.bareminimum.feature.entry.impl.ui

import dev.ridill.bareminimum.core.designsystem.format.shortName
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
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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

