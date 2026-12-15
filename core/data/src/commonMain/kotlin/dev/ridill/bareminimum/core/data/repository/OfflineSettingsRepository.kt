package dev.ridill.bareminimum.core.data.repository

import dev.ridill.bareminimum.core.datastore.SettingsDataSource
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.DayOfWeek

/** [SettingsRepository] backed by the preferences DataStore. */
internal class OfflineSettingsRepository(
    private val dataSource: SettingsDataSource,
) : SettingsRepository {

    override fun observeSettings(): Flow<UserSettings> = dataSource.settings

    override suspend fun setWeekStart(day: DayOfWeek) = dataSource.setWeekStart(day)

    override suspend fun setClockInReminder(afterMinutes: Int?) {
        require(afterMinutes == null || afterMinutes >= 0) { "Reminder delay must not be negative" }
        dataSource.setClockInReminder(afterMinutes)
    }

    override suspend fun setClockOutReminder(afterMinutes: Int?) {
        require(afterMinutes == null || afterMinutes >= 0) { "Reminder delay must not be negative" }
        dataSource.setClockOutReminder(afterMinutes)
    }
}
