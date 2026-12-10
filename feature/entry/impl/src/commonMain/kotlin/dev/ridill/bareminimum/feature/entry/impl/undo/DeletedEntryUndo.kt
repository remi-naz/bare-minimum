package dev.ridill.bareminimum.feature.entry.impl.undo

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.Res
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_deleted
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_restore_failed
import dev.ridill.bareminimum.feature.entry.impl.generated.resources.entry_undo
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

/**
 * Shows "Entry deleted" with Undo in [snackbarHostState] after the editor deletes an entry, on
 * whatever screen the editor returned to. The app shell calls this once, next to its snackbar host.
 */
@Composable
fun DeletedEntryUndo(snackbarHostState: SnackbarHostState) {
    DeletedEntryUndo(snackbarHostState = snackbarHostState, viewModel = koinViewModel())
}

@Composable
internal fun DeletedEntryUndo(
    snackbarHostState: SnackbarHostState,
    viewModel: EntryUndoViewModel,
) {
    LaunchedEffect(viewModel, snackbarHostState) {
        // A newer message replaces the one showing.
        viewModel.messages.collectLatest { message ->
            when (message) {
                is EntryUndoMessage.Deleted -> {
                    val result = snackbarHostState.showSnackbar(
                        message = getString(Res.string.entry_deleted),
                        actionLabel = getString(Res.string.entry_undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undo(message.id)
                }
                EntryUndoMessage.RestoreFailed ->
                    snackbarHostState.showSnackbar(getString(Res.string.entry_restore_failed))
            }
        }
    }
}
