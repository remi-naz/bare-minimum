package dev.ridill.bareminimum.navigation

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import dev.ridill.bareminimum.feature.calendar.api.calendarNavKeys
import dev.ridill.bareminimum.feature.entry.api.entryNavKeys
import dev.ridill.bareminimum.feature.settings.api.settingsNavKeys
import dev.ridill.bareminimum.feature.timer.api.timerNavKeys
import dev.ridill.bareminimum.feature.timesheet.api.timesheetNavKeys
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

/**
 * Saved-state configuration for the back stacks. iOS has no reflection, so every route key is
 * registered here through its feature api module. A new feature adds its `xxxNavKeys()` call.
 */
internal val navSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            timerNavKeys()
            timesheetNavKeys()
            calendarNavKeys()
            settingsNavKeys()
            entryNavKeys()
        }
    }
}
