package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.runtime.Immutable
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.model.DayTiming
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

internal data class ScheduleState(
    val isLoading: Boolean = true,
    val effectiveFrom: LocalDate? = null,
    val weekTotal: Duration = Duration.ZERO,
    /** [weekTotal] as the amounts and units the rolling total shows. */
    val weekTotalParts: List<DurationPart> = emptyList(),
    val weekDays: List<DayOfWeek> = emptyList(),
    val workingDayCount: Int = 0,
    val dayTiming: Map<DayOfWeek, DayTiming> = emptyMap(),
    val dayProblems: Map<DayOfWeek, WorkDayProblem> = emptyMap(),
    /** What each timeline row shows for its day. */
    val dayStatus: Map<DayOfWeek, DayStatus> = emptyMap(),
    /** Where each weekday toggle sits in the connected group of working days. */
    val dayTogglePosition: Map<DayOfWeek, DayTogglePosition> = emptyMap(),
    val dayTimingRange: TimelineRange = TimelineRange.Default,
    val editingDayTimingEntry: Map.Entry<DayOfWeek, DayTiming?>? = null,
    val editingDayProblem: WorkDayProblem? = null,
    /** False while the day of [editingDayTimingEntry] has a problem, so invalid hours are never copied. */
    val isCopyAllowed: Boolean = false,
    val copyTargetDays: List<DayOfWeek> = emptyList(),
    /** Where each of [copyTargetDays] sits in the copy dialog's connected toggles. */
    val copyTogglePosition: Map<DayOfWeek, DayTogglePosition> = emptyMap(),
    /** Copy is enabled only while at least one day is picked. */
    val isCopyConfirmEnabled: Boolean = false,
    /** True only while the day sheet is open too. */
    val isCopyDialogVisible: Boolean = false,
    /** True only while the day sheet is open too. */
    val isBreakDialogVisible: Boolean = false,
    /** The break dialog shows its minutes field instead of the wheels. */
    val isBreakTyping: Boolean = false,
    val hasChanges: Boolean = false,
    /** A week with no working days can be saved. */
    val isSaveEnabled: Boolean = false,
    val isDiscardDialogVisible: Boolean = false,
)

// Kept as a class under ARCH-108: it keeps the timeline's hours and its maths together. Exception to
// ARCH-107, approved by the developer: its labels and fractionOf are small layout helpers.
/**
 * The span of the week timeline in whole hours, [startHour] to [endHour] (24 is midnight at the
 * end of the day). The span is a multiple of [LABEL_COUNT] - 1 hours so the hour labels are whole.
 */
@Immutable
internal data class TimelineRange(
    val startHour: Int,
    val endHour: Int,
) {
    val hours: Int get() = endHour - startHour

    /** The hours shown above the timeline, evenly spaced from [startHour] to [endHour]. */
    val labels: List<Int> =
        List(LABEL_COUNT) { index -> startHour + index * hours / (LABEL_COUNT - 1) }

    /** Where [time] sits on the timeline, from 0 at [startHour] to 1 at [endHour]. */
    fun fractionOf(time: LocalTime): Float =
        (((time.hour * 60) + time.minute - (startHour * 60)).toFloat() / (hours * 60))
            .coerceIn(0f, 1f)

    companion object {
        const val LABEL_COUNT = 5
        val Default = TimelineRange(startHour = 6, endHour = 22)
    }
}

internal enum class DayField { Start, End }

/** What a timeline row shows: hours, "Day off", or "Check hours" for a day that can't be saved. */
internal enum class DayStatus { Working, Off, Problem }

/** A day off is [Unchecked]; the working days form one connected group from [Leading] to [Trailing]. */
internal enum class DayTogglePosition { Unchecked, Leading, Middle, Trailing }

internal sealed interface ScheduleIntent {
    data object OnBackClick : ScheduleIntent
    data object OnDiscardConfirm : ScheduleIntent
    data object OnDiscardDismiss : ScheduleIntent
    data object OnSaveClick : ScheduleIntent

    data class OnWorkingDayToggle(
        val day: DayOfWeek,
        val checked: Boolean,
    ) : ScheduleIntent

    data class OnDayTimingClick(val day: DayOfWeek) : ScheduleIntent
    data object OnDayTimingEditDismiss : ScheduleIntent

    data class OnTimeChange(val field: DayField, val time: LocalTime) : ScheduleIntent
    /** Opens the break dialog. */
    data object OnBreakClick : ScheduleIntent

    /** Confirms the break dialog with [minutes]; 0 is no break. */
    data class OnBreakChange(val minutes: Int) : ScheduleIntent

    /** Cancels or dismisses the break dialog. */
    data object OnBreakDialogDismiss : ScheduleIntent

    /** Switches the break dialog to its minutes field, starting from the wheels' [minutes]. */
    data class OnBreakTypeClick(val minutes: Int) : ScheduleIntent

    /** Switches the break dialog back to the wheels. */
    data object OnBreakPickClick : ScheduleIntent

    data object OnCopyToClick : ScheduleIntent

    /** Picks or unpicks [day] in the copy dialog. */
    data class OnCopyDayToggle(val day: DayOfWeek, val checked: Boolean) : ScheduleIntent
    data object OnCopyDialogDismiss : ScheduleIntent

    /** Copies the sheet's day to every picked day. */
    data object OnCopyConfirm : ScheduleIntent
}

internal sealed interface ScheduleEvent {
    /** Leave the editor (after saving or discarding). */
    data object Close : ScheduleEvent

    /** Saving failed; show a snackbar. */
    data object SaveFailed : ScheduleEvent
}
