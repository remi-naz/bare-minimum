package dev.ridill.bareminimum.feature.settings.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.settings.api.ScheduleRoute
import dev.ridill.bareminimum.feature.settings.api.SettingsRoute
import dev.ridill.bareminimum.feature.settings.impl.home.SettingsHomeRoute
import dev.ridill.bareminimum.feature.settings.impl.schedule.ScheduleEditorRoute
import org.koin.compose.viewmodel.koinViewModel

/**
 * Adds the Settings feature's destinations to the app's entry provider. [onOpenSchedule] pushes
 * [ScheduleRoute]; [onBack] pops it.
 */
public fun EntryProviderScope<NavKey>.settingsEntries(
    onOpenSchedule: () -> Unit,
    onBack: () -> Unit,
) {
    entry<SettingsRoute> {
        SettingsHomeRoute(onOpenSchedule = onOpenSchedule)
    }
    entry<ScheduleRoute> {
        ScheduleEditorRoute(
            viewModel = koinViewModel(),
            onClose = onBack,
        )
    }
}
