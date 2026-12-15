package dev.ridill.bareminimum.core.datastore

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import dev.ridill.bareminimum.core.model.UserSettings
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.DayOfWeek
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SettingsDataSourceTest {

    private fun TestScope.dataSource(): SettingsDataSource {
        val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY /
            "settings-test-${Random.nextLong().toULong()}.preferences_pb"
        val dataStore = PreferenceDataStoreFactory.createWithPath(
            scope = backgroundScope,
            produceFile = { file },
        )
        return SettingsDataSource(dataStore)
    }

    @Test
    fun defaultsWhenNothingIsStored() = runTest {
        assertEquals(UserSettings(), dataSource().settings.first())
    }

    @Test
    fun storesWeekStartAndReminders() = runTest {
        val source = dataSource()

        source.setWeekStart(DayOfWeek.SUNDAY)
        source.setClockInReminder(15)
        source.setClockOutReminder(30)

        assertEquals(
            UserSettings(
                weekStart = DayOfWeek.SUNDAY,
                remindClockInAfterMinutes = 15,
                remindClockOutAfterMinutes = 30,
            ),
            source.settings.first(),
        )
    }

    @Test
    fun nullTurnsAReminderOff() = runTest {
        val source = dataSource()
        source.setClockInReminder(15)

        source.setClockInReminder(null)

        assertEquals(null, source.settings.first().remindClockInAfterMinutes)
    }
}
