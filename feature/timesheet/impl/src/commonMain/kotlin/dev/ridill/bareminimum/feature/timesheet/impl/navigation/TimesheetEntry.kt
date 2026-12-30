package dev.ridill.bareminimum.feature.timesheet.impl.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import dev.ridill.bareminimum.feature.timesheet.api.TimesheetRoute
import dev.ridill.bareminimum.feature.timesheet.impl.history.TimesheetHistoryRoute
import kotlinx.datetime.LocalDate

/**
 * Adds the Timesheet feature's destinations to the app's entry provider. [onOpenEntry] opens the
 * entry editor for an entry id; [onAddEntry] opens it to add an entry on a date. Undo after a
 * swipe to delete shows in the app's [snackbarHostState].
 */
public fun EntryProviderScope<NavKey>.timesheetEntries(
    snackbarHostState: SnackbarHostState,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: (LocalDate) -> Unit,
) {
    entry<TimesheetRoute> {
        TimesheetHistoryRoute(
            snackbarHostState = snackbarHostState,
            onOpenEntry = onOpenEntry,
            onAddEntry = onAddEntry,
        )
    }
}
