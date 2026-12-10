package dev.ridill.bareminimum.feature.entry.impl.undo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Offers Undo after an entry is deleted, and restores it. Lives as long as the app shell. */
internal class EntryUndoViewModel(
    deletions: EntryDeletions,
    private val entryRepository: TimeEntryRepository,
) : ViewModel() {

    private val failures = Channel<EntryUndoMessage>(Channel.BUFFERED)

    val messages: Flow<EntryUndoMessage> = merge(
        deletions.deleted.map { EntryUndoMessage.Deleted(it) },
        failures.receiveAsFlow(),
    )

    fun undo(id: Long) {
        viewModelScope.launch {
            try {
                entryRepository.restore(id)
            } catch (_: EntryAlreadyRunningException) {
                // The deleted entry was running and another one has started since.
                failures.send(EntryUndoMessage.RestoreFailed)
            }
        }
    }
}

internal sealed interface EntryUndoMessage {
    /** "Entry deleted" with Undo. */
    data class Deleted(val id: Long) : EntryUndoMessage

    /** Undo could not restore the entry because another one is running. */
    data object RestoreFailed : EntryUndoMessage
}
