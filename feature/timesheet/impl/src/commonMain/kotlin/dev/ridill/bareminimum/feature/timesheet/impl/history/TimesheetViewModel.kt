package dev.ridill.bareminimum.feature.timesheet.impl.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.time.ticker
import dev.ridill.bareminimum.core.domain.calc.duration
import dev.ridill.bareminimum.core.domain.calc.monthContaining
import dev.ridill.bareminimum.core.domain.calc.summarizePeriod
import dev.ridill.bareminimum.core.domain.calc.weekContaining
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The Timesheet tab (spec "History"): a week or month with its totals and per-day bars, then a
 * day-grouped list of entries, newest first, that loads older days as it scrolls. Totals come
 * from `summarizeDay` / `summarizePeriod` and are recomputed from stored instants on every tick.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TimesheetViewModel(
    private val entryRepository: TimeEntryRepository,
    scheduleRepository: WorkScheduleRepository,
    settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    /** Every second while an entry runs (live totals), every minute otherwise (to roll over at midnight). */
    private val now: Flow<Instant> = entryRepository.observeRunning()
        .map { it != null }
        .distinctUntilChanged()
        .flatMapLatest { isRunning -> timeProvider.ticker(if (isRunning) RunningTick else IdleTick) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    private val today: Flow<LocalDate> = now
        .map { it.toLocalDateTime(timeProvider.timeZone()).date }
        .distinctUntilChanged()

    private val selection = MutableStateFlow(Selection())

    /** The selected period and the dates whose entries are needed (older loaded days plus the period). */
    private val window: Flow<Window> = combine(
        today,
        settingsRepository.observeSettings().map { it.weekStart }.distinctUntilChanged(),
        selection,
    ) { today, weekStart, selection ->
        val period = periodOf(selection.type, selection.reference ?: today, weekStart)
        Window(today, period, selection)
    }.distinctUntilChanged()

    private val windowEntries: Flow<WindowEntries> = window.flatMapLatest { window ->
        val loadFrom = window.loadedFrom
        entryRepository.observeEntriesBetween(loadFrom, window.period.endInclusive)
            .map { WindowEntries(window, it) }
    }

    private val effectChannel = Channel<TimesheetEffect>(Channel.BUFFERED)
    val effects: Flow<TimesheetEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<TimesheetUiState> = combine(
        now,
        scheduleRepository.observeSchedules(),
        entryRepository.observeEarliestDate(),
        windowEntries,
        ::buildState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TimesheetUiState())

    fun onEvent(event: TimesheetEvent) {
        when (event) {
            is TimesheetEvent.SelectPeriodType -> selection.update {
                if (it.type == event.type) it else Selection(type = event.type, reference = it.reference)
            }
            TimesheetEvent.PreviousPeriod -> if (uiState.value.canGoBack) shiftPeriod(-1)
            TimesheetEvent.NextPeriod -> if (uiState.value.canGoForward) shiftPeriod(1)
            is TimesheetEvent.SelectDay -> {
                selection.update { it.copy(selectedDate = event.date) }
                effectChannel.trySend(TimesheetEffect.ScrollToDay(event.date))
            }
            TimesheetEvent.LoadMore -> loadMore()
            is TimesheetEvent.OpenEntry -> effectChannel.trySend(TimesheetEffect.OpenEntry(event.id))
            TimesheetEvent.AddEntry -> uiState.value.selectedDate?.let {
                effectChannel.trySend(TimesheetEffect.AddEntry(it))
            }
            is TimesheetEvent.DeleteEntry -> delete(event.id)
            is TimesheetEvent.UndoDelete -> restore(event.id)
        }
    }

    /** Moves to the previous or next week or month, from the start of the one shown. */
    private fun shiftPeriod(by: Int) {
        val start = uiState.value.periodStart ?: return
        val unit = when (selection.value.type) {
            PeriodType.WEEK -> DateTimeUnit.WEEK
            PeriodType.MONTH -> DateTimeUnit.MONTH
        }
        selection.update { Selection(type = it.type, reference = start.plus(by, unit)) }
    }

    private fun loadMore() {
        val state = uiState.value
        val start = state.periodStart ?: return
        if (!state.canLoadMore) return
        selection.update {
            val from = it.loadedFrom ?: start
            it.copy(loadedFrom = from.minus(PageDays, DateTimeUnit.DAY))
        }
    }

    private fun delete(id: Long) {
        viewModelScope.launch {
            try {
                entryRepository.delete(id, timeProvider.now())
                effectChannel.send(TimesheetEffect.EntryDeleted(id))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                effectChannel.send(TimesheetEffect.DeleteFailed)
            }
        }
    }

    private fun restore(id: Long) {
        viewModelScope.launch {
            try {
                entryRepository.restore(id)
            } catch (_: EntryAlreadyRunningException) {
                // The deleted entry was running and another one has started since.
                effectChannel.send(TimesheetEffect.RestoreFailed)
            }
        }
    }

    private fun buildState(
        now: Instant,
        schedules: List<WorkSchedule>,
        earliest: LocalDate?,
        windowEntries: WindowEntries,
    ): TimesheetUiState {
        val (window, entries) = windowEntries
        val today = window.today
        val period = window.period
        val summary = summarizePeriod(period, entries, schedules, now)

        // The list runs from the end of the period (never past today) back to the oldest loaded
        // day, but not before the first entry ever, so days before the user started stay hidden.
        val floor = earliest ?: today
        val listEnd = minOf(period.endInclusive, today)
        val listStart = maxOf(window.loadedFrom, floor)
        val days = if (listStart > listEnd) {
            emptyList()
        } else {
            summarizePeriod(listStart..listEnd, entries, schedules, now).days
                .asReversed()
                .filter { it.entries.isNotEmpty() || it.expected > Duration.ZERO }
                .map { day ->
                    HistoryDayUi(
                        date = day.date,
                        worked = day.worked,
                        expected = day.expected,
                        entries = day.entries.map { it.toHistoryEntryUi(now) },
                    )
                }
        }

        val bars = summary.days.map { day ->
            DayBarUi(
                date = day.date,
                worked = day.worked,
                expected = day.expected,
                isToday = day.date == today,
                isFuture = day.date > today,
            )
        }
        val barScale = bars.maxOfOrNull { maxOf(it.worked, it.expected) }
            ?.coerceAtLeast(MinBarScale) ?: MinBarScale

        return TimesheetUiState(
            isLoading = false,
            periodType = window.selection.type,
            periodStart = period.start,
            periodEnd = period.endInclusive,
            canGoBack = earliest != null && period.start > earliest,
            canGoForward = period.endInclusive < today,
            worked = summary.worked,
            expected = summary.expected,
            bars = bars,
            barScale = barScale,
            days = days,
            canLoadMore = window.loadedFrom > floor,
            hasNoEntries = earliest == null,
            selectedDate = window.selection.selectedDate?.takeIf { it in period }
                ?: if (today in period) today else period.endInclusive,
        )
    }

    /** What the user picked. A null [reference] follows today; a null [loadedFrom] is the period's start. */
    private data class Selection(
        val type: PeriodType = PeriodType.WEEK,
        val reference: LocalDate? = null,
        val loadedFrom: LocalDate? = null,
        val selectedDate: LocalDate? = null,
    )

    private data class Window(
        val today: LocalDate,
        val period: LocalDateRange,
        val selection: Selection,
    ) {
        /** The oldest day whose entries are loaded: the period's start, or earlier once more is loaded. */
        val loadedFrom: LocalDate
            get() = minOf(selection.loadedFrom ?: period.start, period.start)
    }

    private data class WindowEntries(
        val window: Window,
        val entries: List<TimeEntry>,
    )

    private companion object {
        val RunningTick = 1.seconds
        val IdleTick = 1.minutes

        /** Days added each time the list asks for more. */
        const val PageDays = 28

        /** Bars are never scaled to less than an hour, so a few minutes don't fill the chart. */
        val MinBarScale = 1.hours
    }
}

private fun periodOf(type: PeriodType, date: LocalDate, weekStart: DayOfWeek): LocalDateRange =
    when (type) {
        PeriodType.WEEK -> weekContaining(date, weekStart)
        PeriodType.MONTH -> monthContaining(date)
    }

private fun TimeEntry.toHistoryEntryUi(now: Instant): HistoryEntryUi {
    val zone = TimeZone.of(zoneId)
    val startLocal = start.toLocalDateTime(zone)
    val endLocal = end?.toLocalDateTime(zone)
    return HistoryEntryUi(
        id = id,
        start = startLocal.time,
        end = endLocal?.time,
        endsNextDay = endLocal != null && endLocal.date > startLocal.date,
        duration = duration(now),
        note = note,
        isEdited = source == EntrySource.MANUAL || editedAt != null,
    )
}
