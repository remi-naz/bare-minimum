package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.Composable
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

/**
 * iOS has no direct setting to read. The `j` template gives the user's preferred hour format, which
 * has an `a` (AM/PM) only on a 12-hour clock.
 */
@Composable
internal actual fun is24HourClock(): Boolean {
    val hourFormat = NSDateFormatter.dateFormatFromTemplate(
        tmplate = "j",
        options = 0u,
        locale = NSLocale.currentLocale,
    )
    return hourFormat?.contains('a') != true
}
