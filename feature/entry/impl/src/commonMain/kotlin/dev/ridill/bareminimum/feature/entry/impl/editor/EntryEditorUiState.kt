package dev.ridill.bareminimum.feature.entry.impl.editor

import dev.ridill.bareminimum.core.domain.calc.EntryProblem
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Everything the entry editor shows. Times are local to the entry's own zone. */
internal data class EntryEditorUiState(
    val isLoading: Boolean = true,
    /** Adding an entry by hand (no entry id) rather than editing one. */
    val isNew: Boolean = true,
    /** The entry to edit does not exist (or was deleted). */
    val notFound: Boolean = false,
    val date: LocalDate = LocalDate(2000, 1, 1),
    val start: LocalTime = LocalTime(9, 0),
    /** Null while the entry is still running. */
    val end: LocalTime? = null,
    val endsNextDay: Boolean = false,
    /** The entry being edited is the running one, so its end may stay empty. */
    val canBeRunning: Boolean = false,
    val note: String = "",
    /** `end - start`, or up to now while running. */
    val worked: Duration = Duration.ZERO,
    /** Added by hand or changed after punching. */
    val isEdited: Boolean = false,
    /** Problems that block saving, from `validateEntry`. */
    val problems: List<EntryProblem> = emptyList(),
    /** Entries this one overlaps: a warning, saving is still allowed. */
    val overlaps: List<OverlapUi> = emptyList(),
    val hasChanges: Boolean = false,
    val isSaving: Boolean = false,
    val showDiscardDialog: Boolean = false,
) {
    /** "Ends next day" is offered when the end is not after the start, and while it is on. */
    val showEndsNextDay: Boolean get() = end != null && (endsNextDay || end <= start)

    val canSave: Boolean
        get() = !isLoading && !notFound && !isSaving && (isNew || hasChanges) && problems.isEmpty() &&
            (end != null || canBeRunning)
}

/** Another entry this one overlaps, in that entry's zone. [date] is set when it is on another day. */
internal data class OverlapUi(
    val id: Long,
    val start: LocalTime,
    val end: LocalTime?,
    val date: LocalDate?,
)

internal sealed interface EntryEditorEvent {
    data class SetDate(val date: LocalDate) : EntryEditorEvent
    data class SetStart(val time: LocalTime) : EntryEditorEvent
    data class SetEnd(val time: LocalTime) : EntryEditorEvent

    /** "Keep running": clears the end of the running entry again. */
    data object ClearEnd : EntryEditorEvent
    data class SetEndsNextDay(val endsNextDay: Boolean) : EntryEditorEvent

    /** Capped at 140 characters. */
    data class NoteChanged(val text: String) : EntryEditorEvent
    data object Save : EntryEditorEvent
    data object Delete : EntryEditorEvent

    /** Cancel, the system back, or a tap outside the dialog. Asks first when there are unsaved changes. */
    data object Back : EntryEditorEvent
    data object ConfirmDiscard : EntryEditorEvent
    data object DismissDiscard : EntryEditorEvent
}

internal sealed interface EntryEditorEffect {
    /** Leave the editor (after saving, deleting or discarding). */
    data object Close : EntryEditorEffect

    /** Saving failed; show a snackbar and keep the edits. */
    data object SaveFailed : EntryEditorEffect

    /** Deleting failed; show a snackbar. */
    data object DeleteFailed : EntryEditorEffect
}
