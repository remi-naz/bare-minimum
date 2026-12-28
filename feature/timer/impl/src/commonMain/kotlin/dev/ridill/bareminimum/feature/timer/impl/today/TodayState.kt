package dev.ridill.bareminimum.feature.timer.impl.today

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.time.Duration

/** Everything the Today screen shows, worked out by [TodayViewModel]. Flat, as ARCH-108 asks. */
internal data class TodayState(
    val isLoading: Boolean = true,
    val clockStatus: ClockStatus = ClockStatus.OffTheClock,
    /** Null off the clock. */
    val runningSinceTime: LocalTime? = null,
    val runningSinceDay: SinceDay = SinceDay.Today,
    /** Set only for [SinceDay.Earlier]. */
    val runningSinceDate: LocalDate? = null,
    /** Null when not on break. */
    val breakSinceTime: LocalTime? = null,
    val breakSinceDay: SinceDay = SinceDay.Today,
    /** Set only for [SinceDay.Earlier]. */
    val breakSinceDate: LocalDate? = null,
    val workedClock: Duration = Duration.ZERO,
    val todayWorked: Duration = Duration.ZERO,
    val todayExpected: Duration = Duration.ZERO,
    /** Whole minutes, never negative; [todayMeterStatus] says which way. */
    val todayDifference: Duration = Duration.ZERO,
    val todayMeterStatus: MeterStatus = MeterStatus.NotScheduled,
    val isTodayMeterWavy: Boolean = false,
    val weekWorked: Duration = Duration.ZERO,
    val weekExpected: Duration = Duration.ZERO,
    /** Whole minutes, never negative; [weekMeterStatus] says which way. */
    val weekDifference: Duration = Duration.ZERO,
    val weekMeterStatus: MeterStatus = MeterStatus.NotScheduled,
    val isWeekMeterWavy: Boolean = false,
    /** Null hides the extra time pill. */
    val extraTime: Duration? = null,
    val earlyClockOut: EarlyClockOutDisplay = EarlyClockOutDisplay.Hidden,
    /** Set only for [EarlyClockOutDisplay.At], in the phone's current zone. */
    val earlyClockOutTime: LocalTime? = null,
    val earlyClockOutBanked: Duration = Duration.ZERO,
    val entries: List<TodayEntryUi> = emptyList(),
    /** Null while there are entries. */
    val emptyListText: TodayEmptyListText? = null,
    val isNoteCounterVisible: Boolean = false,
    val isLongRunningBannerVisible: Boolean = false,
    val isScheduleHintVisible: Boolean = false,
    /** False while a clock in, clock out, break or resume is saved. */
    val areClockButtonsEnabled: Boolean = false,
)

internal enum class ClockStatus { OffTheClock, OnTheClock, OnBreak }

/** The day something started, relative to today. */
internal enum class SinceDay { Today, Yesterday, Earlier }

/** Which difference text a meter shows. */
internal enum class MeterStatus { ToGo, Over, Met, NotScheduled }

internal enum class EarlyClockOutDisplay { Hidden, At, Now }

internal enum class TodayEmptyListText { ClockInToStart, NoneStartedToday }

/** One of today's entries. Times are local to the entry's own zone. */
internal data class TodayEntryUi(
    val id: Long,
    val start: LocalTime,
    /** Null while running. */
    val end: LocalTime?,
    val endsNextDay: Boolean,
    val worked: Duration,
    val note: String,
    val breakCount: Int,
    val breakTime: Duration,
    /** Added by hand or changed after punching. */
    val isEdited: Boolean,
)

internal sealed interface TodayIntent {
    data object OnClockInClick : TodayIntent
    data object OnClockOutClick : TodayIntent
    data object OnBreakClick : TodayIntent
    data object OnResumeClick : TodayIntent
    data class OnEntryClick(val id: Long) : TodayIntent
    data object OnAddManuallyClick : TodayIntent
    data object OnFixEndTimeClick : TodayIntent
    data object OnKeepRunningClick : TodayIntent
}

internal sealed interface TodayEvent {
    /** Open the entry editor for [id]. */
    data class OpenEntry(val id: Long) : TodayEvent

    /** Open the entry editor to add an entry by hand for today. */
    data object AddEntry : TodayEvent

    /** [action] could not be saved. */
    data class SaveFailed(val action: TodayAction) : TodayEvent
}

/** The save that failed; the screen picks the message for it. */
internal enum class TodayAction { ClockIn, ClockOut, StartBreak, Resume, SaveNote }
