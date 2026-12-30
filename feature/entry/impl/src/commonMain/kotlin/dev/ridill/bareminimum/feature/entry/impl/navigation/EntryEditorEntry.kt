package dev.ridill.bareminimum.feature.entry.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.scene.DialogSceneStrategy
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import dev.ridill.bareminimum.feature.entry.impl.editor.EntryEditorDestination

/**
 * Adds the entry editor to the app's entry provider. It is full screen on phones and a dialog on
 * wide windows ([showAsDialog]; the shell's `NavDisplay` needs a `DialogSceneStrategy`).
 * [onClose] pops it.
 */
public fun EntryProviderScope<NavKey>.entryEditorEntries(
    showAsDialog: Boolean,
    onClose: () -> Unit,
) {
    entry<EntryEditorRoute>(
        // A tap outside would drop unsaved edits without asking, so only Cancel and back close it.
        metadata = if (showAsDialog) {
            DialogSceneStrategy.dialog(DialogProperties(dismissOnClickOutside = false))
        } else {
            emptyMap()
        },
    ) { route ->
        EntryEditorDestination(route = route, isDialog = showAsDialog, onClose = onClose)
    }
}
