package dev.ridill.bareminimum.core.designsystem.format

import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_1
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_10
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_11
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_12
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_2
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_3
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_4
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_5
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_6
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_7
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_8
import dev.ridill.bareminimum.core.designsystem.generated.resources.month_short_9
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.StringResource

/** The short month name, for example "Dec". */
public fun Month.shortName(): StringResource = when (this) {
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
