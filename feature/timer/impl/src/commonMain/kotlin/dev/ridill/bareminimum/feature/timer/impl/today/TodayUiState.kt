package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Everything the Today screen shows. Built by [TodayViewModel] from stored entries and "now". */
internal data class TodayUiState(
    val isLoading: Boolean = true,
    /** The running entry, or null when off the clock. */
    val running: RunningEntryUi? = null,
    val todayWorked: Duration = Duration.ZERO,
    val todayExpected: Duration = Duration.ZERO,
    val weekWorked: Duration = Duration.ZERO,
    val weekExpected: Duration = Duration.ZERO,
    /** Entries attributed to today, oldest first. */
    val todayEntries: List<TodayEntryUi> = emptyList(),
    /** The note field: the draft being typed, else the running entry's note. */
    val note: String = "",
    /** The running entry has run longer than 16 hours and the user has not chosen to keep it. */
    val showLongRunningPrompt: Boolean = false,
    /** Only the default schedule exists, so hint that work hours can be set. */
    val showScheduleHint: Boolean = false,
    /** A clock in or out is being saved; the button is disabled meanwhile. */
    val isBusy: Boolean = false,
)

/** The running entry: its id and when it started, in the zone it started in. */
internal data class RunningEntryUi(
    val id: Long,
    val since: LocalTime,
    val sinceDay: SinceDay,
)

/** The day a running entry started, relative to today. */
internal sealed interface SinceDay {
    data object Today : SinceDay
    data object Yesterday : SinceDay
    data class Earlier(val date: LocalDate) : SinceDay
}

/** One of today's entries. Times are local to the entry's own zone. */
internal data class TodayEntryUi(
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

internal sealed interface TodayEvent {
    data object ClockIn : TodayEvent
    data object ClockOut : TodayEvent
    data class NoteChanged(val text: String) : TodayEvent
    data class OpenEntry(val id: Long) : TodayEvent

    /** "Add manually" above today's entries. */
    data object AddEntry : TodayEvent

    /** "Fix end time" on the long-running banner. */
    data object FixLongRunning : TodayEvent

    /** "Keep running" on the long-running banner. */
    data object DismissLongRunning : TodayEvent
}

internal sealed interface TodayEffect {
    /** Open the entry editor for [id]. */
    data class OpenEntry(val id: Long) : TodayEffect

    /** Open the entry editor to add an entry by hand for today. */
    data object AddEntry : TodayEffect
}
