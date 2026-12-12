package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Everything the schedule editor shows. Built by [ScheduleViewModel]. */
internal data class ScheduleUiState(
    val isLoading: Boolean = true,
    /** Seven rows, ordered from the user's week start. */
    val days: List<ScheduleDayUi> = emptyList(),
    /** Sum of every row's expected time. */
    val weekTotal: Duration = Duration.ZERO,
    /** The rows differ from the schedule in force today. */
    val hasChanges: Boolean = false,
    val isSaving: Boolean = false,
    /** Back was pressed with unsaved changes. */
    val showDiscardDialog: Boolean = false,
    /**
     * The only day that offers "Copy to other days": the first working day from the week start,
     * and only while its hours are valid. Null hides the action.
     */
    val copySource: DayOfWeek? = null,
    /** The "Copy to other days" dialog, or null when it is closed. */
    val copyDialog: CopyDialogUi? = null,
) {
    /** Save is enabled when something changed, nothing is invalid and no save is running. */
    val canSave: Boolean
        get() = hasChanges && !isSaving && days.none { it.problems.isNotEmpty() }
}

/** One weekday row. */
internal data class ScheduleDayUi(
    val dayOfWeek: DayOfWeek,
    val isWorking: Boolean,
    val start: LocalTime,
    val end: LocalTime,
    /** The break field as typed: digits only, empty counts as 0. */
    val breakText: String,
    /** `(end - start) - break`, or zero on a day off. */
    val expected: Duration,
    /** From `validateWorkDay`. Empty when the row can be saved. */
    val problems: List<WorkDayProblem>,
) {
    /** Times are shown on working days, and on a day off whose times still need fixing. */
    val showTimes: Boolean get() = isWorking || problems.isNotEmpty()
}

/** Copy one day's switch, times and break to the days ticked in [selected]. */
internal data class CopyDialogUi(
    val source: DayOfWeek,
    /** Every other day, ordered from the user's week start. */
    val targets: List<DayOfWeek>,
    val selected: Set<DayOfWeek>,
) {
    val canCopy: Boolean get() = selected.isNotEmpty()
}

/** Shortcuts in the copy dialog. */
internal enum class CopyPreset {
    /** Monday to Friday, except the source day. */
    Weekdays,

    /** Every other day. */
    AllDays,
}

internal sealed interface ScheduleEvent {
    data class SetWorking(val day: DayOfWeek, val isWorking: Boolean) : ScheduleEvent
    data class SetStart(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent
    data class SetEnd(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent

    /** Non-digits are dropped and the text is capped at 3 digits. */
    data class SetBreak(val day: DayOfWeek, val text: String) : ScheduleEvent

    /** Opens the copy dialog for [day] (ignored unless it is the copy source), with the other working days ticked. */
    data class OpenCopy(val day: DayOfWeek) : ScheduleEvent
    data class SetCopyTarget(val day: DayOfWeek, val selected: Boolean) : ScheduleEvent

    /** Replaces the ticked days with a shortcut's days. */
    data class SelectCopyPreset(val preset: CopyPreset) : ScheduleEvent

    /** Copies the source day's row to every ticked day and closes the dialog. */
    data object ConfirmCopy : ScheduleEvent
    data object DismissCopy : ScheduleEvent
    data object Save : ScheduleEvent

    /** The back arrow or system back. Asks first when there are unsaved changes. */
    data object Back : ScheduleEvent
    data object ConfirmDiscard : ScheduleEvent
    data object DismissDiscard : ScheduleEvent
}

internal sealed interface ScheduleEffect {
    /** Leave the editor (after saving or discarding). */
    data object Close : ScheduleEffect

    /** Saving failed; show a snackbar. */
    data object SaveFailed : ScheduleEffect
}
