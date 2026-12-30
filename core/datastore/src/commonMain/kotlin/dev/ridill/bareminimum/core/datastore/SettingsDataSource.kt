package dev.ridill.bareminimum.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import dev.ridill.bareminimum.core.model.UserSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapLatest
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.isoDayNumber

/**
 * Reads and writes [UserSettings] in the preferences DataStore. Missing or invalid values fall
 * back to the defaults in [UserSettings]. See docs/03-data-model.md for the keys.
 */
@OptIn(ExperimentalCoroutinesApi::class)
public class SettingsDataSource(private val dataStore: DataStore<Preferences>) {

    public val settings: Flow<UserSettings> = dataStore.data
        .mapLatest { preferences -> preferences.toUserSettings() }
        .distinctUntilChanged()

    public suspend fun setWeekStart(day: DayOfWeek) {
        dataStore.edit { it[Keys.WeekStart] = day.isoDayNumber }
    }

    public suspend fun setClockInReminder(afterMinutes: Int?) {
        dataStore.edit { it.setOrRemove(Keys.RemindClockInAfterMin, afterMinutes) }
    }

    public suspend fun setClockOutReminder(afterMinutes: Int?) {
        dataStore.edit { it.setOrRemove(Keys.RemindClockOutAfterMin, afterMinutes) }
    }

    private fun Preferences.toUserSettings(): UserSettings {
        val defaults = UserSettings()
        return UserSettings(
            weekStart = this[Keys.WeekStart]
                ?.takeIf { it in 1..7 }
                ?.let { DayOfWeek(it) }
                ?: defaults.weekStart,
            remindClockInAfterMinutes = this[Keys.RemindClockInAfterMin]?.takeIf { it >= 0 },
            remindClockOutAfterMinutes = this[Keys.RemindClockOutAfterMin]?.takeIf { it >= 0 },
        )
    }

    private fun MutablePreferences.setOrRemove(
        key: Preferences.Key<Int>,
        value: Int?,
    ) {
        if (value == null) remove(key) else this[key] = value
    }

    private object Keys {
        /** ISO day number, 1 = Monday ... 7 = Sunday. */
        val WeekStart = intPreferencesKey("week_start")
        val RemindClockInAfterMin = intPreferencesKey("remind_clock_in_after_min")
        val RemindClockOutAfterMin = intPreferencesKey("remind_clock_out_after_min")
    }
}
