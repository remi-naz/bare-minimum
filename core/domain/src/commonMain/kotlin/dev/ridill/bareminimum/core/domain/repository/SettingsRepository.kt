package dev.ridill.bareminimum.core.domain.repository

import dev.ridill.bareminimum.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek

/** User preferences. */
public interface SettingsRepository {

    public fun observeSettings(): Flow<UserSettings>

    public suspend fun setWeekStart(day: DayOfWeek)

    /** Minutes after the scheduled start; null turns the reminder off. Must not be negative. */
    public suspend fun setClockInReminder(afterMinutes: Int?)

    /** Minutes after the scheduled end; null turns the reminder off. Must not be negative. */
    public suspend fun setClockOutReminder(afterMinutes: Int?)
}
