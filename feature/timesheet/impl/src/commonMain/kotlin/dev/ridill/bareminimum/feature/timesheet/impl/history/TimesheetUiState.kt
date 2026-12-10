package dev.ridill.bareminimum.feature.timesheet.impl.history

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Week or month, chosen with the period switcher. */
internal enum class PeriodType { WEEK, MONTH }

/** Everything the Timesheet (history) screen shows. Built by [TimesheetViewModel]. */
internal data class TimesheetUiState(
    val isLoading: Boolean = true,
    val periodType: PeriodType = PeriodType.WEEK,
    /** First and last day of the selected week or month. */
    val periodStart: LocalDate? = null,
    val periodEnd: LocalDate? = null,
    /** Older periods exist (the oldest entry is before this one). */
    val canGoBack: Boolean = false,
    /** Newer periods exist (this one is before the current period). */
    val canGoForward: Boolean = false,
    /** Totals for the whole selected period. */
    val worked: Duration = Duration.ZERO,
    val expected: Duration = Duration.ZERO,
    /** One bar per day of the period, oldest first. */
    val bars: List<DayBarUi> = emptyList(),
    /** The tallest bar's value, so every bar shares one scale. */
    val barScale: Duration = Duration.ZERO,
    /**
     * Days from the end of the period (or today, if earlier) back to the oldest day loaded,
     * newest first. Days with no entries show only when hours were scheduled ("No time tracked").
     */
    val days: List<HistoryDayUi> = emptyList(),
    /** Older days can still be loaded as the list scrolls. */
    val canLoadMore: Boolean = false,
    /** No entries exist at all: shows the empty state. */
    val hasNoEntries: Boolean = false,
    /** The day the Add entry button prefills: a tapped bar, else today or the period's last day. */
    val selectedDate: LocalDate? = null,
)

/** One day's bar in the period chart. */
internal data class DayBarUi(
    val date: LocalDate,
    val worked: Duration,
    val expected: Duration,
    val isToday: Boolean,
    val isFuture: Boolean,
)

/** One day in the day list: its header and its entries, oldest first. */
internal data class HistoryDayUi(
    val date: LocalDate,
    val worked: Duration,
    val expected: Duration,
    val entries: List<HistoryEntryUi>,
)

/** One entry. Times are local to the entry's own zone. */
internal data class HistoryEntryUi(
    val id: Long,
    val start: LocalTime,
    /** Null while running. */
    val end: LocalTime?,
    val endsNextDay: Boolean,
    val duration: Duration,
    val note: String,
    /** Added by hand or changed after punching. */
    val isEdited: Boolean,
)

internal sealed interface TimesheetEvent {
    data class SelectPeriodType(val type: PeriodType) : TimesheetEvent
    data object PreviousPeriod : TimesheetEvent
    data object NextPeriod : TimesheetEvent

    /** A bar was tapped: select that day and scroll the list to it. */
    data class SelectDay(val date: LocalDate) : TimesheetEvent

    /** The list is near its end: load older days. */
    data object LoadMore : TimesheetEvent
    data class OpenEntry(val id: Long) : TimesheetEvent

    /** The Add entry button. */
    data object AddEntry : TimesheetEvent

    /** Swipe to delete (or the accessibility action). */
    data class DeleteEntry(val id: Long) : TimesheetEvent

    /** Undo on the "Entry deleted" snackbar. */
    data class UndoDelete(val id: Long) : TimesheetEvent
}

internal sealed interface TimesheetEffect {
    /** Open the entry editor for [id]. */
    data class OpenEntry(val id: Long) : TimesheetEffect

    /** Open the entry editor to add an entry on [date]. */
    data class AddEntry(val date: LocalDate) : TimesheetEffect

    /** Scroll the day list to [date]'s header. */
    data class ScrollToDay(val date: LocalDate) : TimesheetEffect

    /** "Entry deleted" with Undo for [id]. */
    data class EntryDeleted(val id: Long) : TimesheetEffect

    /** The delete failed; nothing changed. */
    data object DeleteFailed : TimesheetEffect

    /** Undo could not restore the entry because another one is running. */
    data object RestoreFailed : TimesheetEffect
}
