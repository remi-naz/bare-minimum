package dev.ridill.bareminimum.feature.timer.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timer.impl.today.TodayRoute
import org.koin.compose.viewmodel.koinViewModel

/**
 * Adds the Timer feature's destinations to the app's entry provider. [onOpenEntry] opens the
 * entry editor for an entry id; [onAddEntry] opens it to add an entry for today. Today shows its own
 * messages.
 */
public fun EntryProviderScope<NavKey>.timerEntries(
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
) {
    entry<TimerRoute> {
        TodayRoute(
            viewModel = koinViewModel(),
            onOpenEntry = onOpenEntry,
            onAddEntry = onAddEntry,
        )
    }
}
