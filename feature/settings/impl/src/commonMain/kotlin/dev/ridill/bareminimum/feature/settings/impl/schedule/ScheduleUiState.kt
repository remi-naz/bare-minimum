package dev.ridill.bareminimum.feature.settings.impl.schedule

import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Everything the schedule editor shows. Built by [ScheduleViewModel]. */
internal data class ScheduleUiState(
    val isLoading: Boolean = true,
    /** The first day the edited schedule counts for (`scheduleEditEffectiveFrom`). */
    val effectiveFrom: LocalDate? = null,
    /** Sum of every row's expected time. */
    val weekTotal: Duration = Duration.ZERO,
    val workingDaysSelection: Set<DayOfWeek> = emptySet(),
    /** Seven rows, ordered from the user's week start. */
    val days: List<DayTiming> = emptyList(),
    /** The hours the week timeline spans. Always covers 06 to 22 and every working day. */
    val timeline: TimelineRange = TimelineRange.Default,
    /** The rows differ from the schedule in force today. */
    val hasChanges: Boolean = false,
    val isSaving: Boolean = false,
    /** Back was pressed with unsaved changes. */
    val showDiscardDialog: Boolean = false,
    /** The day whose sheet is open, or null when no day is selected. */
    val selectedDay: DayOfWeek? = null,
    /** The "Copy to" dialog, or null when it is closed. */
    val copyDialog: CopyDialogUi? = null,
) {
    /** Save is enabled when something changed, nothing is invalid and no save is running. */
    val canSave: Boolean
        get() = hasChanges && !isSaving && days.none { it.problems.isNotEmpty() }

    /** The row of [selectedDay], when the sheet is open. */
    val selected: DayTiming?
        get() = null
//            selectedDay?.let { day -> days.firstOrNull { it.dayOfWeek == day } }

    val workingDayCount: Int
        get() = workingDaysSelection.size
}

/** One weekday. */
internal data class DayTiming(
    val start: LocalTime,
    val end: LocalTime,
    val breakDuration: Duration?,
    /** The break as typed: digits only, empty counts as 0. */
    val breakText: String,
    /** `(end - start) - break`, or zero on a day off. */
    val expected: Duration,
    /** From `validateWorkDay`. Empty when the day can be saved. */
    val problems: List<WorkDayProblem>,
) {
    /** Times can be edited on working days, and on a day off whose times still need fixing. */
    val showTimes: Boolean get() = problems.isNotEmpty()

    /** A working day with valid hours can be copied to other days. */
    val canCopy: Boolean get() = problems.isEmpty()

    val breakMinutes: Int get() = breakText.toIntOrNull() ?: 0
}

/**
 * The span of the week timeline in whole hours, [startHour] to [endHour] (24 is midnight at the
 * end of the day). The span is a multiple of [LabelCount] - 1 hours so the hour labels are whole.
 */
internal data class TimelineRange(val startHour: Int, val endHour: Int) {
    val hours: Int get() = endHour - startHour

    /** The hours shown above the timeline, evenly spaced from [startHour] to [endHour]. */
    val labels: List<Int>
        get() = List(LabelCount) { index -> startHour + index * hours / (LabelCount - 1) }

    /** Where [time] sits on the timeline, from 0 at [startHour] to 1 at [endHour]. */
    fun fractionOf(time: LocalTime): Float = (
            ((time.hour * 60) + time.minute - (startHour * 60)).toFloat() / (hours * 60)
            ).coerceIn(0f, 1f)

    companion object {
        const val LabelCount = 5
        val Default = TimelineRange(startHour = 6, endHour = 22)
    }
}

/** Copy one working day's hours to the days picked in [selected]. */
internal data class CopyDialogUi(
    val source: DayOfWeek,
    val start: LocalTime,
    val end: LocalTime,
    val breakMinutes: Int,
    /** Every other day, ordered from the user's week start. */
    val targets: List<DayOfWeek>,
    val selected: Set<DayOfWeek>,
) {
    val canCopy: Boolean get() = selected.isNotEmpty()
}

internal sealed interface ScheduleEvent {
    /** The working-day toggles in the week card. */
    data class OnWorkingDayToggle(
        val day: DayOfWeek,
        val checked: Boolean
    ) : ScheduleEvent
    data class SetStart(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent
    data class SetEnd(val day: DayOfWeek, val time: LocalTime) : ScheduleEvent

    /** Non-digits are dropped and the text is capped at 3 digits. */
    data class SetBreak(val day: DayOfWeek, val text: String) : ScheduleEvent

    /** A tap on a day in the timeline opens its sheet. */
    data class SelectDay(val day: DayOfWeek) : ScheduleEvent

    /** The sheet was dragged down or its scrim tapped. */
    data object DismissDay : ScheduleEvent

    /** Opens the copy dialog for [day], with nothing picked. Ignored unless the day can be copied. */
    data class OpenCopy(val day: DayOfWeek) : ScheduleEvent
    data class SetCopyTarget(val day: DayOfWeek, val selected: Boolean) : ScheduleEvent

    /** Copies the source day's hours to every picked day, making them working days. */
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
