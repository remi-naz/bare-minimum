package dev.ridill.bareminimum.feature.entry.impl.undo

import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.ridill.bareminimum.core.designsystem.component.SnackbarController
import dev.ridill.bareminimum.core.designsystem.component.SnackbarType
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_deleted
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_restore_failed
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_undo
import org.koin.compose.viewmodel.koinViewModel

/**
 * Shows "Entry deleted" with Undo through [snackbarController] after the editor deletes an entry, on
 * whatever screen the editor returned to. The app shell calls this once, next to its snackbar host.
 */
@Composable
public fun DeletedEntryUndo(snackbarController: SnackbarController) {
    DeletedEntryUndo(snackbarController = snackbarController, viewModel = koinViewModel())
}

@Composable
internal fun DeletedEntryUndo(
    snackbarController: SnackbarController,
    viewModel: EntryUndoViewModel,
) {
    LaunchedEffect(viewModel, snackbarController) {
        viewModel.messages.collect { message ->
            when (message) {
                is EntryUndoMessage.Deleted -> snackbarController.showSnackbar(
                    message = Res.string.entry_deleted,
                    actionLabel = Res.string.entry_undo,
                    onResult = { result ->
                        if (result == SnackbarResult.ActionPerformed) viewModel.undo(message.id)
                    },
                )
                EntryUndoMessage.RestoreFailed ->
                    snackbarController.showSnackbar(Res.string.entry_restore_failed, type = SnackbarType.Error)
            }
        }
    }
}
