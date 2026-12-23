package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.runtime.Composable

/**
 * Whether the user's system shows the time on a 24-hour clock.
 *
 * Material's default for its time pickers misses the 24-Hour Time setting on iOS: it builds a new
 * locale from the preferred language, which drops the user's own settings.
 */
@Composable
internal expect fun is24HourClock(): Boolean
