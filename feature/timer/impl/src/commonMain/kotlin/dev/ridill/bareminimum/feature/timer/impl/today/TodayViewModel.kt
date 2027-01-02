package dev.ridill.bareminimum.feature.timer.impl.today

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dev.ridill.bareminimum.core.common.flow.combineTuple
import dev.ridill.bareminimum.core.common.flow.toSharedFlow
import dev.ridill.bareminimum.core.common.flow.toStateFlow
import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.time.ticker
import dev.ridill.bareminimum.core.domain.calc.EarlyClockOut
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.attributedDate
import dev.ridill.bareminimum.core.domain.calc.bankedTime
import dev.ridill.bareminimum.core.domain.calc.breakTime
import dev.ridill.bareminimum.core.domain.calc.earlyClockOut
import dev.ridill.bareminimum.core.domain.calc.exceedsMaxDuration
import dev.ridill.bareminimum.core.domain.calc.extraTime
import dev.ridill.bareminimum.core.domain.calc.isRunningTooLong
import dev.ridill.bareminimum.core.domain.calc.openBreak
import dev.ridill.bareminimum.core.domain.calc.summarizeDay
import dev.ridill.bareminimum.core.domain.calc.summarizePeriod
import dev.ridill.bareminimum.core.domain.calc.weekContaining
import dev.ridill.bareminimum.core.domain.calc.wholeMinuteDifference
import dev.ridill.bareminimum.core.domain.calc.workedDuration
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.TimeEntryError
import dev.ridill.bareminimum.core.domain.repository.TimeEntryRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateRange
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * The Today screen: clock in and out, breaks, the note of the running entry, and worked vs expected
 * time for today and this week (TECH-TODAY-001). Totals are recomputed from stored instants on every
 * tick (ARCH-68).
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, SavedStateHandleSaveableApi::class)
internal class TodayViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val entryRepository: TimeEntryRepository,
    scheduleRepository: WorkScheduleRepository,
    settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    // Not `by`: the delegate form takes no key, and the key is the one TECH-TODAY-018 names.
    val noteState: TextFieldState = savedStateHandle.saveable(
        key = NOTE_STATE,
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** The running entry the note field's text belongs to, or null off the clock (REQ-TODAY-013, 055). */
    private val noteEntryId = savedStateHandle.getStateFlow<Long?>(NOTE_ENTRY_ID, null)

    /**
     * The stored note the field's text started from. A field whose trimmed text differs from it holds
     * a change that is not saved yet, which tells it apart from a change made elsewhere (REQ-TODAY-054).
     */
    private val noteBase = savedStateHandle.getStateFlow<String?>(NOTE_BASE, null)

    /**
     * The trimmed text whose last save failed, kept so a stored note changed elsewhere afterwards
     * can tell that leftover apart from text the user typed later (REQ-TODAY-054).
     */
    private val noteFailedText = savedStateHandle.getStateFlow<String?>(NOTE_FAILED_TEXT, null)

    private val keptRunningEntryId = savedStateHandle.getStateFlow<Long?>(KEPT_RUNNING_ENTRY_ID, null)

    private val isBusy = MutableStateFlow(false)

    /**
     * Asks the autosave to run although the text did not change: text typed off the clock is saved
     * once an entry appears (REQ-TODAY-063).
     */
    private val noteSaveRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val eventChannel = Channel<TodayEvent>()
    val events = eventChannel.receiveAsFlow()

    private val running: Flow<TimeEntry?> = entryRepository.observeRunning()
        .toSharedFlow(viewModelScope)

    /**
     * Every second while an entry runs (live totals), every minute otherwise (to roll over at midnight).
     * It stops with no wait, because `state` already waits 5 seconds after the screen goes: a second
     * wait would stop the ticking after 10 seconds, not 5 (REQ-TODAY-048). Its replay is dropped on
     * stopping so a returning screen never starts from an old moment (REQ-TODAY-023).
     */
    private val now: Flow<Instant> = running
        .mapLatest { it != null }
        .distinctUntilChanged()
        .flatMapLatest { isRunning -> timeProvider.ticker(if (isRunning) RunningTick else IdleTick) }
        .toSharedFlow(viewModelScope, SharingStarted.WhileSubscribed(stopTimeoutMillis = 0, replayExpirationMillis = 0))

    /** Today's date, the week around it, and the entries of that week. */
    private val week: Flow<WeekEntries> = combine(
        now.mapLatest { it.toLocalDateTime(timeProvider.timeZone()).date }.distinctUntilChanged(),
        settingsRepository.observeSettings().mapLatest { it.weekStart }.distinctUntilChanged(),
    ) { today, weekStart -> today to weekContaining(today, weekStart) }
        .distinctUntilChanged()
        .flatMapLatest { [today, range] ->
            entryRepository.observeEntriesBetween(range.start, range.endInclusive)
                .mapLatest { entries -> WeekEntries(today, range, entries) }
        }

    private val isNoteCounterVisible: Flow<Boolean> =
        snapshotFlow { noteState.text.length >= NOTE_COUNTER_FROM }

    val state: StateFlow<TodayState> = combineTuple(
        now,
        running,
        scheduleRepository.observeSchedules(),
        week,
        isNoteCounterVisible,
        keptRunningEntryId,
        isBusy,
    ).mapLatest { [now, running, schedules, week, isNoteCounterVisible, keptRunningEntryId, isBusy] ->
        val zone = timeProvider.timeZone()
        val today = week.today
        val day = summarizeDay(today, week.entries, schedules, now)
        val period = summarizePeriod(week.range, week.entries, schedules, now)

        val clockStatus = when {
            running == null -> ClockStatus.OffTheClock
            running.openBreak != null -> ClockStatus.OnBreak
            else -> ClockStatus.OnTheClock
        }
        val isBannerVisible = running != null &&
            running.isRunningTooLong(now) &&
            running.id != keptRunningEntryId

        val runningStart = running?.start?.toLocalDateTime(TimeZone.of(running.zoneId))
        // Where a date lies against today, with the date itself only when it is earlier than yesterday (UI-TODAY-004).
        val runningSinceDay = when (runningStart?.date) {
            null, today -> SinceDay.Today to null
            today.minus(1, DateTimeUnit.DAY) -> SinceDay.Yesterday to null
            else -> SinceDay.Earlier to runningStart.date
        }
        val breakStart = running?.openBreak?.start?.toLocalDateTime(zone)
        val breakSinceDay = when (breakStart?.date) {
            null, today -> SinceDay.Today to null
            today.minus(1, DateTimeUnit.DAY) -> SinceDay.Yesterday to null
            else -> SinceDay.Earlier to breakStart.date
        }

        // The status and the whole-minute size of the gap between worked and expected (UI-TODAY-011, 012, 039).
        val todayGap = wholeMinuteDifference(day.worked, day.expected)
        val todayStatus = when {
            day.expected == Duration.ZERO -> MeterStatus.NotScheduled
            todayGap < Duration.ZERO -> MeterStatus.ToGo
            todayGap > Duration.ZERO -> MeterStatus.Over
            else -> MeterStatus.Met
        }
        val weekGap = wholeMinuteDifference(period.worked, period.expected)
        val weekStatus = when {
            period.expected == Duration.ZERO -> MeterStatus.NotScheduled
            weekGap < Duration.ZERO -> MeterStatus.ToGo
            weekGap > Duration.ZERO -> MeterStatus.Over
            else -> MeterStatus.Met
        }

        val early = if (running != null && !isBannerVisible) earlyClockOut(running, period, today, now) else null
        val extra = extraTime(period, today)

        TodayState(
            isLoading = false,
            clockStatus = clockStatus,
            runningSinceTime = runningStart?.time,
            runningSinceDay = runningSinceDay.first,
            runningSinceDate = runningSinceDay.second,
            breakSinceTime = breakStart?.time,
            breakSinceDay = breakSinceDay.first,
            breakSinceDate = breakSinceDay.second,
            // REQ-TODAY-053: an entry from an earlier day adds nothing to today, so it shows its own time.
            workedClock = if (running != null && running.attributedDate() != today) {
                running.workedDuration(now)
            } else {
                day.worked
            },
            todayWorked = day.worked,
            todayExpected = day.expected,
            todayDifference = todayGap.absoluteValue,
            todayMeterStatus = todayStatus,
            isTodayMeterWavy = clockStatus == ClockStatus.OnTheClock && todayStatus == MeterStatus.ToGo,
            weekWorked = period.worked,
            weekExpected = period.expected,
            weekDifference = weekGap.absoluteValue,
            weekMeterStatus = weekStatus,
            isWeekMeterWavy = clockStatus == ClockStatus.OnTheClock && weekStatus == MeterStatus.ToGo,
            // REQ-TODAY-043 and 047.
            extraTime = extra.takeIf { it >= 1.minutes && !isBannerVisible },
            earlyClockOut = when (early) {
                null -> EarlyClockOutDisplay.Hidden
                is EarlyClockOut.At -> EarlyClockOutDisplay.At
                EarlyClockOut.Now -> EarlyClockOutDisplay.Now
            },
            earlyClockOutTime = (early as? EarlyClockOut.At)?.time?.toLocalDateTime(zone)?.time,
            earlyClockOutBanked = when (early) {
                null -> Duration.ZERO
                is EarlyClockOut.At -> early.early
                EarlyClockOut.Now -> bankedTime(period, today)
            },
            entries = day.entries.map { entry ->
                val entryZone = TimeZone.of(entry.zoneId)
                val startLocal = entry.start.toLocalDateTime(entryZone)
                val endLocal = entry.end?.toLocalDateTime(entryZone)
                TodayEntryUi(
                    id = entry.id,
                    start = startLocal.time,
                    end = endLocal?.time,
                    endsNextDay = endLocal != null && endLocal.date > startLocal.date,
                    worked = entry.workedDuration(now),
                    note = entry.note,
                    breakCount = entry.breaks.size,
                    breakTime = entry.breakTime(now),
                    isEdited = entry.source == EntrySource.MANUAL || entry.editedAt != null,
                )
            },
            emptyListText = when {
                day.entries.isNotEmpty() -> null
                running != null -> TodayEmptyListText.NoneStartedToday
                else -> TodayEmptyListText.ClockInToStart
            },
            isNoteCounterVisible = isNoteCounterVisible,
            isLongRunningBannerVisible = isBannerVisible,
            isScheduleHintVisible = schedules.singleOrNull()?.effectiveFrom == ScheduleDefaults.EffectiveFrom,
            areClockButtonsEnabled = !isBusy,
        )
    }.toStateFlow(viewModelScope, TodayState())

    init {
        // Not tied to the screen being collected: the field and the stored note must stay in step
        // whenever the ViewModel lives. Nothing here ticks (REQ-TODAY-048).
        viewModelScope.launch {
            // Keeps the note field and the running entry's stored note in step: the field takes the
            // stored note when an entry starts running, takes later changes made elsewhere unless the
            // user has newer text (REQ-TODAY-054), and empties when its entry ends (REQ-TODAY-055).
            running.collect { entry ->
                savedStateHandle[KEPT_RUNNING_ENTRY_ID] = keptRunningEntryId.value.takeIf { it == entry?.id }

                val boundId = noteEntryId.value
                if (boundId != null && boundId != entry?.id) {
                    noteState.setTextAndPlaceCursorAtEnd("")
                    savedStateHandle[NOTE_ENTRY_ID] = null
                    savedStateHandle[NOTE_BASE] = null
                    savedStateHandle[NOTE_FAILED_TEXT] = null
                }
                if (entry == null) return@collect

                val text = noteState.text.toString().trim()
                if (noteEntryId.value == null) {
                    savedStateHandle[NOTE_ENTRY_ID] = entry.id
                    savedStateHandle[NOTE_BASE] = entry.note
                    // Text typed off the clock is kept: it was saved with the clock in, or is the user's newer text.
                    if (text.isEmpty()) {
                        noteState.setTextAndPlaceCursorAtEnd(entry.note)
                    } else {
                        // REQ-TODAY-063: the typed text replaces the stored note after the usual 500 ms.
                        noteSaveRequests.tryEmit(Unit)
                    }
                    return@collect
                }
                val base = noteBase.value
                when {
                    entry.note == base -> {}
                    text == entry.note -> {
                        savedStateHandle[NOTE_BASE] = entry.note
                    }
                    // A stored note changed elsewhere after the last save failed leaves the field holding only
                    // the failed text, which is older than that change, so the stored note wins. Clocking out
                    // would otherwise store the old text over it (REQ-TODAY-054).
                    text == base || text == noteFailedText.value -> {
                        noteState.setTextAndPlaceCursorAtEnd(entry.note)
                        savedStateHandle[NOTE_BASE] = entry.note
                        savedStateHandle[NOTE_FAILED_TEXT] = null
                    }
                    // Otherwise the user typed after the last save: the field keeps its text and the autosave stores it.
                }
            }
        }
        viewModelScope.launch {
            // An event stream of edits, not derived state: each one restarts the debounce, so `map`, not `mapLatest`.
            merge(snapshotFlow { noteState.text.toString() }.map { }, noteSaveRequests)
                .debounce(NoteSaveDelay)
                .collect {
                    // Saves the field's text 500 ms after the last keystroke (REQ-TODAY-010). Reports
                    // failure without the busy flag (see the tech spec's exception to ARCH-65).
                    if (noteEntryId.value == null) return@collect
                    val text = noteState.text.toString().trim()
                    if (text == noteBase.value) return@collect
                    // Sent apart so a screen that is not collecting events cannot hold up later saves.
                    if (!storeNote(text)) {
                        viewModelScope.launch { eventChannel.send(TodayEvent.SaveFailed(TodayAction.SaveNote)) }
                    }
                }
        }
    }

    fun onIntent(intent: TodayIntent) {
        when (intent) {
            TodayIntent.OnClockInClick -> {
                val tappedAt = timeProvider.now()
                val zone = timeProvider.timeZone()
                val note = noteState.text.toString().trim()
                save(TodayAction.ClockIn) { entryRepository.clockIn(start = tappedAt, zone = zone, note = note) }
            }

            TodayIntent.OnClockOutClick -> {
                val tappedAt = timeProvider.now()
                val note = noteState.text.toString().trim()
                if (!isBusy.compareAndSet(expect = false, update = true)) return
                viewModelScope.launch {
                    val entry = running.first()
                    if (entry == null) {
                        isBusy.update { false }
                        return@launch
                    }
                    if (entry.exceedsMaxDuration(tappedAt)) {
                        // REQ-TODAY-056: the end is not saved; the editor asks the user for it.
                        saveWaitingNote(entry.id)
                        isBusy.update { false }
                        eventChannel.send(TodayEvent.OpenEntry(entry.id))
                    } else {
                        finishSave(TodayAction.ClockOut) { entryRepository.clockOut(end = tappedAt, note = note) }
                    }
                }
            }

            TodayIntent.OnBreakClick -> {
                val tappedAt = timeProvider.now()
                save(TodayAction.StartBreak) { entryRepository.startBreak(tappedAt) }
            }

            TodayIntent.OnResumeClick -> {
                val tappedAt = timeProvider.now()
                save(TodayAction.Resume) { entryRepository.endBreak(tappedAt) }
            }

            // Opens the editor, saving the running entry's waiting note first (REQ-TODAY-060).
            is TodayIntent.OnEntryClick -> {
                viewModelScope.launch {
                    saveWaitingNote(intent.id)
                    eventChannel.send(TodayEvent.OpenEntry(intent.id))
                }
            }

            TodayIntent.OnAddManuallyClick -> {
                viewModelScope.launch { eventChannel.send(TodayEvent.AddEntry) }
            }

            TodayIntent.OnFixEndTimeClick -> {
                viewModelScope.launch {
                    val id = running.first()?.id ?: return@launch
                    saveWaitingNote(id)
                    eventChannel.send(TodayEvent.OpenEntry(id))
                }
            }

            TodayIntent.OnKeepRunningClick -> {
                viewModelScope.launch {
                    val id = running.first()?.id ?: return@launch
                    savedStateHandle[KEPT_RUNNING_ENTRY_ID] = id
                }
            }
        }
    }

    /** Runs [write] unless another clock or break save is running (REQ-TODAY-004). */
    private fun save(action: TodayAction, write: suspend () -> Result<*, TimeEntryError>) {
        if (!isBusy.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch { finishSave(action, write) }
    }

    /**
     * Kept although `save` and the clock-out branch are its only callers (DEV-95): inlined, the
     * error handling would be written twice. An approved exception under DEV-76.
     *
     * Runs [write], frees the busy flag, then reports a failure. The flag is freed first because
     * sending the event waits for the screen to take it.
     */
    private suspend fun finishSave(action: TodayAction, write: suspend () -> Result<*, TimeEntryError>) {
        val failed = try {
            when (val result = write()) {
                is Result.Success -> false
                // The screen already shows the state these errors describe (REQ-TODAY-061, ERR-TODAY-001).
                is Result.Error -> when (result.error) {
                    TimeEntryError.AlreadyRunning,
                    TimeEntryError.NotRunning,
                    TimeEntryError.BreakAlreadyOpen,
                    TimeEntryError.NoOpenBreak -> false

                    is TimeEntryError.InvalidEntry,
                    TimeEntryError.Storage -> true
                }
            }
        } catch (e: CancellationException) {
            isBusy.update { false }
            throw e
        } catch (_: Exception) {
            true
        }
        isBusy.update { false }
        if (failed) eventChannel.send(TodayEvent.SaveFailed(action))
    }

    /**
     * Saves the note field's text now when it belongs to [entryId] and is not stored yet. A failure
     * is reported, and the caller goes on (REQ-TODAY-060).
     */
    private suspend fun saveWaitingNote(entryId: Long) {
        if (noteEntryId.value != entryId) return
        val text = noteState.text.toString().trim()
        if (text == noteBase.value) return
        if (!storeNote(text)) eventChannel.send(TodayEvent.SaveFailed(TodayAction.SaveNote))
    }

    /**
     * Kept although `saveWaitingNote` and the autosave are its only callers (DEV-95): inlined, the
     * error handling would be written twice. An approved exception under DEV-76.
     */
    private suspend fun storeNote(text: String): Boolean {
        val saved = try {
            entryRepository.updateRunningNote(text) is Result.Success
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        if (saved) {
            savedStateHandle[NOTE_BASE] = text
            savedStateHandle[NOTE_FAILED_TEXT] = null
        } else {
            savedStateHandle[NOTE_FAILED_TEXT] = text
        }
        return saved
    }


    private data class WeekEntries(
        val today: LocalDate,
        val range: LocalDateRange,
        val entries: List<TimeEntry>,
    )
}

private val RunningTick = 1.seconds
private val IdleTick = 1.minutes
private val NoteSaveDelay = 500.milliseconds

/** The note counter shows from this many characters (UI-TODAY-009). */
private const val NOTE_COUNTER_FROM = 120

private const val NOTE_STATE = "NOTE_STATE"
private const val NOTE_ENTRY_ID = "NOTE_ENTRY_ID"
private const val NOTE_BASE = "NOTE_BASE"
private const val NOTE_FAILED_TEXT = "NOTE_FAILED_TEXT"
private const val KEPT_RUNNING_ENTRY_ID = "KEPT_RUNNING_ENTRY_ID"
