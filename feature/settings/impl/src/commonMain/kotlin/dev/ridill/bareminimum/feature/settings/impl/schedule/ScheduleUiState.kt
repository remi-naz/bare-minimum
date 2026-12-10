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

internal sealed interface ScheduleEvent {
    data class SetWorking(val day: DayOfWeek, val isWorking: Boolean) : ScheduleEvent
    data class SetStart(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent
    data class SetEnd(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent

    /** Non-digits are dropped and the text is capped at 3 digits. */
    data class SetBreak(val day: DayOfWeek, val text: String) : ScheduleEvent

    /** "Copy Monday to all weekdays": Monday's row is copied to Tuesday to Friday. */
    data object CopyMondayToWeekdays : ScheduleEvent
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
