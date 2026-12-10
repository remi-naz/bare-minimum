package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.time.ticker
import dev.ridill.bareminimum.core.domain.calc.EntryRules
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.duration
import dev.ridill.bareminimum.core.domain.calc.isRunningTooLong
import dev.ridill.bareminimum.core.domain.calc.summarizeDay
import dev.ridill.bareminimum.core.domain.calc.summarizePeriod
import dev.ridill.bareminimum.core.domain.calc.weekContaining
import dev.ridill.bareminimum.core.domain.repository.EntryAlreadyRunningException
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The Today screen: clock in and out, the note of the running entry, and worked vs expected
 * time for today and this week. Totals are recomputed from stored instants on every tick.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class TodayViewModel(
    private val entryRepository: TimeEntryRepository,
    scheduleRepository: WorkScheduleRepository,
    settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val running: Flow<TimeEntry?> = entryRepository.observeRunning()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** Every second while an entry runs (live totals), every minute otherwise (to roll over at midnight). */
    private val now: Flow<Instant> = running
        .map { it != null }
        .distinctUntilChanged()
        .flatMapLatest { isRunning -> timeProvider.ticker(if (isRunning) RunningTick else IdleTick) }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)

    /** Today's date, the week around it, and the entries of that week. */
    private val week: Flow<WeekEntries> = combine(
        now.map { it.toLocalDateTime(timeProvider.timeZone()).date }.distinctUntilChanged(),
        settingsRepository.observeSettings().map { it.weekStart }.distinctUntilChanged(),
    ) { today, weekStart -> today to weekContaining(today, weekStart) }
        .distinctUntilChanged()
        .flatMapLatest { (today, range) ->
            entryRepository.observeEntriesBetween(range.start, range.endInclusive)
                .map { entries -> WeekEntries(today, range, entries) }
        }

    /** What the user typed in the note field; null shows the running entry's note. */
    private val noteDraft = MutableStateFlow<String?>(null)
    private val dismissedLongRunningId = MutableStateFlow<Long?>(null)
    private val isBusy = MutableStateFlow(false)
    private var noteSaveJob: Job? = null

    private val local: Flow<LocalState> =
        combine(noteDraft, dismissedLongRunningId, isBusy, ::LocalState)

    private val effectChannel = Channel<TodayEffect>(Channel.BUFFERED)
    val effects: Flow<TodayEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<TodayUiState> = combine(
        now,
        running,
        scheduleRepository.observeSchedules(),
        week,
        local,
        ::buildState,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayUiState())

    fun onEvent(event: TodayEvent) {
        when (event) {
            TodayEvent.ClockIn -> clockIn()
            TodayEvent.ClockOut -> clockOut()
            is TodayEvent.NoteChanged -> changeNote(event.text)
            is TodayEvent.OpenEntry -> effectChannel.trySend(TodayEffect.OpenEntry(event.id))
            TodayEvent.AddEntry -> effectChannel.trySend(TodayEffect.AddEntry)
            TodayEvent.FixLongRunning -> uiState.value.running?.let {
                effectChannel.trySend(TodayEffect.OpenEntry(it.id))
            }
            TodayEvent.DismissLongRunning -> dismissedLongRunningId.value = uiState.value.running?.id
        }
    }

    private fun clockIn() {
        if (!isBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                entryRepository.clockIn(
                    start = timeProvider.now(),
                    zone = timeProvider.timeZone(),
                    note = noteDraft.value.orEmpty().trim(),
                )
            } catch (_: EntryAlreadyRunningException) {
                // An entry is already running (another tap won the race); the state shows it.
            } finally {
                isBusy.value = false
            }
        }
    }

    private fun clockOut() {
        if (!isBusy.compareAndSet(expect = false, update = true)) return
        noteSaveJob?.cancel()
        viewModelScope.launch {
            try {
                noteDraft.value?.let { entryRepository.updateRunningNote(it.trim()) }
                entryRepository.clockOut(timeProvider.now())
                noteDraft.value = null
                dismissedLongRunningId.value = null
            } finally {
                isBusy.value = false
            }
        }
    }

    /** Keeps the draft; while running, saves it to the entry once typing pauses. */
    private fun changeNote(text: String) {
        val note = text.take(EntryRules.MAX_NOTE_LENGTH)
        noteDraft.value = note
        if (uiState.value.running == null) return
        noteSaveJob?.cancel()
        noteSaveJob = viewModelScope.launch {
            delay(NoteSaveDelay)
            entryRepository.updateRunningNote(note.trim())
        }
    }

    private fun buildState(
        now: Instant,
        running: TimeEntry?,
        schedules: List<WorkSchedule>,
        week: WeekEntries,
        local: LocalState,
    ): TodayUiState {
        val day = summarizeDay(week.today, week.entries, schedules, now)
        val period = summarizePeriod(week.range, week.entries, schedules, now)
        return TodayUiState(
            isLoading = false,
            running = running?.toRunningUi(week.today),
            todayWorked = day.worked,
            todayExpected = day.expected,
            weekWorked = period.worked,
            weekExpected = period.expected,
            todayEntries = day.entries.map { it.toTodayEntryUi(now) },
            note = local.noteDraft ?: running?.note.orEmpty(),
            showLongRunningPrompt = running != null &&
                running.isRunningTooLong(now) &&
                running.id != local.dismissedLongRunningId,
            showScheduleHint = schedules.singleOrNull()?.effectiveFrom == ScheduleDefaults.EffectiveFrom,
            isBusy = local.isBusy,
        )
    }

    private data class WeekEntries(
        val today: LocalDate,
        val range: LocalDateRange,
        val entries: List<TimeEntry>,
    )

    private data class LocalState(
        val noteDraft: String?,
        val dismissedLongRunningId: Long?,
        val isBusy: Boolean,
    )

    private companion object {
        val RunningTick = 1.seconds
        val IdleTick = 1.minutes
        val NoteSaveDelay = 500.milliseconds
    }
}

private fun TimeEntry.toRunningUi(today: LocalDate): RunningEntryUi {
    val start = start.toLocalDateTime(TimeZone.of(zoneId))
    val sinceDay = when (start.date) {
        today -> SinceDay.Today
        today.minus(1, DateTimeUnit.DAY) -> SinceDay.Yesterday
        else -> SinceDay.Earlier(start.date)
    }
    return RunningEntryUi(id = id, since = start.time, sinceDay = sinceDay)
}

private fun TimeEntry.toTodayEntryUi(now: Instant): TodayEntryUi {
    val zone = TimeZone.of(zoneId)
    val startLocal = start.toLocalDateTime(zone)
    val endLocal = end?.toLocalDateTime(zone)
    return TodayEntryUi(
        id = id,
        start = startLocal.time,
        end = endLocal?.time,
        endsNextDay = endLocal != null && endLocal.date > startLocal.date,
        duration = duration(now),
        note = note,
        isEdited = source == EntrySource.MANUAL || editedAt != null,
    )
}
