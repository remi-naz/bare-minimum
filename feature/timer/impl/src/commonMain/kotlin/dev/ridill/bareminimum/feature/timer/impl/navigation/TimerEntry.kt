package dev.ridill.bareminimum.feature.timer.impl.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timer.api.TimerRoute
import dev.ridill.bareminimum.feature.timer.impl.today.TodayRoute
import org.koin.compose.viewmodel.koinViewModel

/**
 * Adds the Timer feature's destinations to the app's entry provider. [onOpenEntry] opens the
 * entry editor for an entry id; [onAddEntry] opens it to add an entry for today. A failed save
 * shows in the app's [snackbarHostState].
 */
fun EntryProviderScope<NavKey>.timerEntries(
    snackbarHostState: SnackbarHostState,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
) {
    entry<TimerRoute> {
        TodayRoute(
            viewModel = koinViewModel(),
            snackbarHostState = snackbarHostState,
            onOpenEntry = onOpenEntry,
            onAddEntry = onAddEntry,
        )
    }
}
