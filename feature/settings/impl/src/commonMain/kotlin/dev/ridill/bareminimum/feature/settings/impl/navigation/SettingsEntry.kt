package dev.ridill.bareminimum.feature.settings.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.settings.api.SettingsRoute
import dev.ridill.bareminimum.feature.settings.impl.SettingsScreen

/** Adds the Settings feature's destinations to the app's entry provider. */
fun EntryProviderScope<NavKey>.settingsEntries() {
    entry<SettingsRoute> {
        SettingsScreen()
    }
}
