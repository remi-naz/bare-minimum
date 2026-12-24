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
    val workingDaySelection: Set<DayOfWeek> = emptySet(),
    val dayTiming: Map<DayOfWeek, DayTiming> = emptyMap(),
    val dayTimingRange: TimelineRange = TimelineRange.Default,
    val editingDayTimingEntry: Map.Entry<DayOfWeek, DayTiming?>? = null,
    val isCopyDialogVisible: Boolean = false,
    /** The working days or their hours differ from the saved schedule. */
    val hasChanges: Boolean = false,
    val isDiscardDialogVisible: Boolean = false,
    /** Every weekday, starting from the week start setting. */
    val weekDays: List<DayOfWeek> = emptyList(),
    /** Working days failing the day rules; a day with no problem is left out. */
    val dayProblems: Map<DayOfWeek, WorkDayProblem> = emptyMap(),
) {
    val workingDayCount: Int get() = workingDaySelection.size

    /** No working day has a problem. A week with no working days can be saved. */
    val canSave: Boolean get() = !isLoading && dayProblems.isEmpty()

    /** The days the open day sheet's hours can be copied to, in week order. */
    val copyTargetDays: List<DayOfWeek>
        get() = editingDayTimingEntry?.let { weekDays - it.key }.orEmpty()

    /** False while the open day sheet's day has a problem, so invalid hours are never copied. */
    val isCopyAllowed: Boolean
        get() = editingDayTimingEntry?.let { it.key !in dayProblems } ?: false
}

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
    data class OnBreakChange(val text: String) : ScheduleIntent

    data object OnCopyToClick : ScheduleIntent
    data object OnCopyDialogDismiss : ScheduleIntent
    data class OnCopyConfirm(val targetDays: Set<DayOfWeek>) : ScheduleIntent
}

internal sealed interface ScheduleEffect {
    /** Leave the editor (after saving or discarding). */
    data object Close : ScheduleEffect

    /** Saving failed; show a snackbar. */
    data object SaveFailed : ScheduleEffect
}
