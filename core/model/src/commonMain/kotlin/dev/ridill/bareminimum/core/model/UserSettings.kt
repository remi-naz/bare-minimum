package dev.ridill.bareminimum.core.model

import kotlinx.datetime.DayOfWeek

/**
 * The user's preferences, stored in DataStore. Reminder delays are in minutes; null means the
 * reminder is off.
 */
public data class UserSettings(
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val remindClockInAfterMinutes: Int? = null,
    val remindClockOutAfterMinutes: Int? = null,
)
