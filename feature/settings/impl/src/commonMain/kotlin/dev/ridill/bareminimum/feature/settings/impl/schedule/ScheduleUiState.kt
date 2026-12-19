package dev.ridill.bareminimum.feature.settings.impl.schedule

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

internal data class ScheduleUiState(
    val isLoading: Boolean = true,
    val effectiveFrom: LocalDate? = null,
    val weekTotal: Duration = Duration.ZERO,
    val workingDaySelection: Set<DayOfWeek> = emptySet(),
    val dayTiming: Map<DayOfWeek, DayTiming> = emptyMap(),
    val dayTimingRange: TimelineRange = TimelineRange.Default,
)

internal data class DayTiming(
    val start: LocalTime,
    val end: LocalTime,
    val breakDuration: Duration?,
)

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
