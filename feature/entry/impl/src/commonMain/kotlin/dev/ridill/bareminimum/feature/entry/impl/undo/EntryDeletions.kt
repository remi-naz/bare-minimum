package dev.ridill.bareminimum.feature.entry.impl.undo

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Entries the editor has just soft-deleted. The editor closes right after deleting, so the Undo
 * snackbar is shown by the app shell (`DeletedEntryUndo`), which listens here. A Koin single.
 */
internal class EntryDeletions {
    private val _deleted = MutableSharedFlow<Long>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val deleted: SharedFlow<Long> = _deleted.asSharedFlow()

    fun notifyDeleted(id: Long) {
        _deleted.tryEmit(id)
    }
}
