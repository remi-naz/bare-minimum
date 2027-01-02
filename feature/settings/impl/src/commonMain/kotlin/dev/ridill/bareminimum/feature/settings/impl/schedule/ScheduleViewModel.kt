package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import dev.ridill.bareminimum.core.common.flow.combineTuple
import dev.ridill.bareminimum.core.common.flow.toStateFlow
import dev.ridill.bareminimum.core.common.result.Result
import dev.ridill.bareminimum.core.common.savedstate.savedStateFlow
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.common.time.ceilHour
import dev.ridill.bareminimum.core.domain.calc.DEFAULT_9_TO_5
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.WorkDayProblem
import dev.ridill.bareminimum.core.domain.calc.daysOfWeekFrom
import dev.ridill.bareminimum.core.domain.calc.expectedDuration
import dev.ridill.bareminimum.core.domain.calc.scheduleEditEffectiveFrom
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.repository.ScheduleError
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class, SavedStateHandleSaveableApi::class)
internal class ScheduleViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val scheduleRepository: WorkScheduleRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val savedSchedule: Flow<WorkSchedule?> =
        scheduleRepository.getScheduleOnDate(today())

    /** Days off are left out: their hours don't count as changes. */
    private val savedWorkingTimings: Flow<Map<DayOfWeek, DayTiming>> = savedSchedule
        .mapLatest { schedule ->
            (schedule?.days ?: ScheduleDefaults.days()).values
                .filter { it.isWorking }
                .associate { day ->
                    day.dayOfWeek to DayTiming(
                        start = day.start,
                        end = day.end,
                        breakDuration = day.breakMinutes.takeIf { it > 0 }?.minutes,
                    )
                }
        }
        .distinctUntilChanged()

    private val workingDaySelection = savedStateHandle
        .savedStateFlow<Set<DayOfWeek>?>(WORKING_DAY_SELECTION) { null }

    private val timingSelection = savedStateHandle
        .savedStateFlow<Map<DayOfWeek, DayTiming?>?>(DAY_TIMING_SELECTION) { null }
    private val dayTimings: Flow<Map<DayOfWeek, DayTiming>> = combineTuple(
        workingDaySelection.filterNotNull(),
        timingSelection.filterNotNull(),
    ).mapLatest { [workingDays, timings] ->
        DayOfWeek.entries.associateWith { day ->
            val working = day in workingDays
            if (working) timings[day] ?: DayTiming.Zero else DayTiming.Zero
        }
    }

    private val dayProblems: Flow<Map<DayOfWeek, WorkDayProblem>> = combineTuple(
        workingDaySelection.filterNotNull(),
        timingSelection.filterNotNull(),
    ).mapLatest { [workingDays, timings] -> problemsOf(workingDays, timings) }
        .distinctUntilChanged()

    private val timingRange = combineTuple(
        timingSelection.filterNotNull(),
        workingDaySelection.filterNotNull(),
    ).mapLatest { [timing, workingDays] ->
        // A failing day has no bar to fit.
        val daysWithBar = workingDays - problemsOf(workingDays, timing).keys
        val workingDayTimings = daysWithBar.mapNotNull { timing[it] }
        val default = TimelineRange.Default
        val earliestWorkingStart = workingDayTimings
            .minOfOrNull { it.start.hour }
            ?: default.startHour
        val latestWorkingEnd = workingDayTimings
            .maxOfOrNull { it.end.ceilHour() }
            ?: default.endHour
        val rangeStart = minOf(default.startHour, earliestWorkingStart)
        val rangeEnd = maxOf(default.endHour, latestWorkingEnd)

        val gaps = TimelineRange.LABEL_COUNT - 1
        val span = (rangeEnd - rangeStart + gaps - 1) / gaps * gaps
        // The padding may run past midnight, so the range grows towards the morning instead.
        val start = minOf(rangeStart, HOURS_PER_DAY - span)
        TimelineRange(startHour = start, endHour = start + span)
    }.distinctUntilChanged()

    private val dayTimingEditSelection = savedStateHandle
        .savedStateFlow<Map.Entry<DayOfWeek, DayTiming?>?>(DAY_TIMING_EDIT_SELECTION) { null }

    private val isCopyDialogVisible = savedStateHandle
        .getStateFlow(IS_COPY_DIALOG_VISIBLE, false)

    private val isDiscardDialogVisible = savedStateHandle
        .getStateFlow(IS_DISCARD_DIALOG_VISIBLE, false)

    private val isBreakDialogVisible = savedStateHandle
        .getStateFlow(IS_BREAK_DIALOG_VISIBLE, false)

    private val isBreakTyping = savedStateHandle
        .getStateFlow(IS_BREAK_TYPING, false)

    // Not `by`: the delegate form takes no key. The text is the minutes typed in the break dialog,
    // kept as typed and not part of the draft until OK (REQ-SCHED-045, REQ-SCHED-046).
    val breakState: TextFieldState = savedStateHandle.saveable(
        key = BREAK_STATE,
        saver = TextFieldState.Saver,
    ) { TextFieldState() }

    /** The days picked in the copy dialog, empty when it opens (REQ-SCHED-012). */
    private val copyPickedDays = savedStateHandle.savedStateFlow<Set<DayOfWeek>>(COPY_PICKED_DAYS) { emptySet() }

    // Grouped because combineTuple takes nine flows at most.
    private val dialogsState = combineTuple(
        isCopyDialogVisible,
        isDiscardDialogVisible,
        isBreakDialogVisible,
        isBreakTyping,
        copyPickedDays,
    )

    private val hasChanges = combineTuple(
        savedWorkingTimings,
        workingDaySelection.filterNotNull(),
        timingSelection.filterNotNull(),
    ).mapLatest { [saved, workingDays, timings] ->
        // Only working days count: the hours of a day off can't be seen or edited.
        workingDays.associateWith { timings[it] } != saved
    }.distinctUntilChanged()

    private val expectedWeeklyTotal = dayTimings.mapLatest { timings ->
        timings.values
            .map { it.expectedDuration }
            .reduce(Duration::plus)
    }.distinctUntilChanged()

    /**
     * The week as the week start setting orders it. Its date is not kept in the [SavedStateHandle]: a
     * date from an earlier week would be out of date after process death.
     */
    private val week: Flow<ScheduleWeek> = settingsRepository.observeSettings()
        .mapLatest { settings ->
            ScheduleWeek(
                days = daysOfWeekFrom(settings.weekStart),
                effectiveFrom = scheduleEditEffectiveFrom(today(), settings.weekStart),
            )
        }
        .distinctUntilChanged()

    val state: StateFlow<ScheduleState> = combineTuple(
        week,
        expectedWeeklyTotal,
        workingDaySelection.filterNotNull(),
        dayTimings,
        dayProblems,
        timingRange,
        dayTimingEditSelection,
        hasChanges,
        dialogsState,
    ).mapLatest { [
                      week,
                      expectedWeeklyTotal,
                      workingDaySelection,
                      timings,
                      dayProblems,
                      timingRange,
                      dayTimingEditSelection,
                      hasChanges,
                      dialogsState,
                  ] ->
        val [isCopyDialogVisible, isDiscardDialogVisible, isBreakDialogVisible, isBreakTyping, copyPickedDays] =
            dialogsState
        val editingDay = dayTimingEditSelection?.key
        val copyTargetDays = editingDay?.let { week.days - it }.orEmpty()
        ScheduleState(
            isLoading = false,
            effectiveFrom = week.effectiveFrom,
            weekDays = week.days,
            weekTotal = expectedWeeklyTotal,
            weekTotalParts = durationParts(expectedWeeklyTotal),
            workingDayCount = workingDaySelection.size,
            dayTiming = timings,
            dayProblems = dayProblems,
            dayStatus = week.days.associateWith { day ->
                when {
                    day !in workingDaySelection -> DayStatus.Off
                    day in dayProblems -> DayStatus.Problem
                    else -> DayStatus.Working
                }
            },
            dayTogglePosition = togglePositions(week.days, workingDaySelection),
            dayTimingRange = timingRange,
            editingDayTimingEntry = dayTimingEditSelection,
            editingDayProblem = editingDay?.let { dayProblems[it] },
            isCopyAllowed = editingDay != null && editingDay !in dayProblems,
            copyTargetDays = copyTargetDays,
            copyTogglePosition = togglePositions(copyTargetDays, copyPickedDays),
            isCopyConfirmEnabled = copyPickedDays.isNotEmpty(),
            isCopyDialogVisible = isCopyDialogVisible && editingDay != null,
            isBreakDialogVisible = isBreakDialogVisible && editingDay != null,
            isBreakTyping = isBreakTyping,
            hasChanges = hasChanges,
            isSaveEnabled = hasChanges && dayProblems.isEmpty(),
            isDiscardDialogVisible = isDiscardDialogVisible,
        )
    }
        .onStart {
            // Sets the selections from the saved schedule once, so that a later change to it can't
            // overwrite edits. Selections restored after process death are kept.
            if (workingDaySelection.value != null) return@onStart
            val schedule = savedSchedule.first()
            val days = (schedule?.days ?: ScheduleDefaults.days()).values
            val workingDays = days.filter { it.isWorking }
            // The times of the default schedule's days off are only placeholders, so a day turned on gets
            // the hours of the other working days instead.
            val hasPlaceholderDaysOff = schedule == null || schedule.effectiveFrom == ScheduleDefaults.EffectiveFrom
            timingSelection.update {
                (if (hasPlaceholderDaysOff) workingDays else days).associate { day ->
                    day.dayOfWeek to DayTiming(
                        start = day.start,
                        end = day.end,
                        breakDuration = day.breakMinutes.takeIf { it > 0 }?.minutes,
                    )
                }
            }
            workingDaySelection.update { workingDays.map { it.dayOfWeek }.toSet() }
        }
        .toStateFlow(viewModelScope, ScheduleState())

    private fun today(): LocalDate = timeProvider.now().toLocalDateTime(timeProvider.timeZone()).date

    private val isSaving = MutableStateFlow(false)

    private val eventChannel = Channel<ScheduleEvent>()
    val events = eventChannel.receiveAsFlow()

    fun onIntent(intent: ScheduleIntent) {
        when (intent) {
            is ScheduleIntent.OnWorkingDayToggle -> {
                val workingDays = workingDaySelection.value ?: return
                val timings = timingSelection.value ?: return
                if (intent.checked && timings[intent.day] == null) {
                    // The hours most of the working days share. On a tie, those of the first such day
                    // in week order: groups keep the order of the days, and maxByOrNull takes the
                    // first of equal counts.
                    val mostSharedTiming = state.value.weekDays
                        .filter { it in workingDays }
                        .mapNotNull { timings[it] }
                        .groupingBy { it }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key
                        ?: DayTiming.DEFAULT_9_TO_5
                    timingSelection.update { it.orEmpty() + (intent.day to mostSharedTiming) }
                }
                workingDaySelection.update { if (intent.checked) workingDays + intent.day else workingDays - intent.day }
            }

            is ScheduleIntent.OnDayTimingClick -> {
                if (intent.day !in workingDaySelection.value.orEmpty()) return
                dayTimingEditSelection.update { timingSelection.value?.entries?.find { it.key == intent.day } }
            }

            ScheduleIntent.OnDayTimingEditDismiss -> {
                dayTimingEditSelection.update { null }
                savedStateHandle[IS_BREAK_DIALOG_VISIBLE] = false
                savedStateHandle[IS_BREAK_TYPING] = false
                breakState.setTextAndPlaceCursorAtEnd("")
            }

            is ScheduleIntent.OnTimeChange -> {
                val [day, timing] = dayTimingEditSelection.value ?: return
                val newTiming = when (intent.field) {
                    DayField.Start -> timing?.copy(start = intent.time)
                    DayField.End -> timing?.copy(end = intent.time)
                } ?: return

                val newTimings = timingSelection.value?.toMutableMap()
                    ?.apply { set(day, newTiming) }

                timingSelection.update { newTimings }
                dayTimingEditSelection.update { newTimings?.entries?.find { it.key == day } }
            }

            ScheduleIntent.OnBreakClick -> {
                if (dayTimingEditSelection.value == null) return
                savedStateHandle[IS_BREAK_DIALOG_VISIBLE] = true
            }

            ScheduleIntent.OnBreakDialogDismiss -> {
                savedStateHandle[IS_BREAK_DIALOG_VISIBLE] = false
                savedStateHandle[IS_BREAK_TYPING] = false
                breakState.setTextAndPlaceCursorAtEnd("")
            }

            is ScheduleIntent.OnBreakTypeClick -> {
                breakState.setTextAndPlaceCursorAtEnd(if (intent.minutes > 0) intent.minutes.toString() else "")
                savedStateHandle[IS_BREAK_TYPING] = true
            }

            ScheduleIntent.OnBreakPickClick -> {
                savedStateHandle[IS_BREAK_TYPING] = false
            }

            is ScheduleIntent.OnBreakChange -> {
                savedStateHandle[IS_BREAK_DIALOG_VISIBLE] = false
                savedStateHandle[IS_BREAK_TYPING] = false
                breakState.setTextAndPlaceCursorAtEnd("")
                val [day, timing] = dayTimingEditSelection.value ?: return
                val newTiming = timing
                    ?.copy(breakDuration = intent.minutes.takeIf { it > 0 }?.minutes)
                    ?: return

                val newTimings = timingSelection.value?.toMutableMap()
                    ?.apply { set(day, newTiming) }

                timingSelection.update { newTimings }
                dayTimingEditSelection.update { newTimings?.entries?.find { it.key == day } }
            }

            ScheduleIntent.OnCopyToClick -> {
                val day = dayTimingEditSelection.value?.key ?: return
                val hasProblem = problemsOf(setOf(day), timingSelection.value.orEmpty()).isNotEmpty()
                if (!hasProblem) {
                    copyPickedDays.update { emptySet() }
                    savedStateHandle[IS_COPY_DIALOG_VISIBLE] = true
                }
            }

            is ScheduleIntent.OnCopyDayToggle -> {
                copyPickedDays.update { picked -> if (intent.checked) picked + intent.day else picked - intent.day }
            }

            ScheduleIntent.OnCopyDialogDismiss -> {
                savedStateHandle[IS_COPY_DIALOG_VISIBLE] = false
                copyPickedDays.update { emptySet() }
            }

            ScheduleIntent.OnCopyConfirm -> {
                val targetDays = copyPickedDays.value
                // The button is disabled without a pick, but the intent can still arrive.
                if (targetDays.isEmpty()) return
                savedStateHandle[IS_COPY_DIALOG_VISIBLE] = false
                copyPickedDays.update { emptySet() }
                val sourceTiming = dayTimingEditSelection.value?.value ?: return
                timingSelection.update { current ->
                    current?.plus(targetDays.associateWith { sourceTiming })
                }
                workingDaySelection.update { it.orEmpty() + targetDays }
                dayTimingEditSelection.update { null }
            }

            ScheduleIntent.OnBackClick -> {
                // The save closes the screen itself, or reports that it failed.
                if (isSaving.value) return
                if (state.value.hasChanges) {
                    savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = true
                } else {
                    viewModelScope.launch { eventChannel.send(ScheduleEvent.Close) }
                }
            }

            ScheduleIntent.OnDiscardConfirm -> {
                savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = false
                viewModelScope.launch { eventChannel.send(ScheduleEvent.Close) }
            }

            ScheduleIntent.OnDiscardDismiss -> {
                savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = false
            }

            ScheduleIntent.OnSaveClick -> {
                val workingDays = workingDaySelection.value ?: return
                // Not dayTimings: that empties days off, and their hours are kept for when they are on again.
                val timings = buildMap {
                    timingSelection.value?.forEach { [day, timing] -> if (timing != null) put(day, timing) }
                }
                if (problemsOf(workingDays, timings).isNotEmpty()) return
                if (!isSaving.compareAndSet(expect = false, update = true)) return
                viewModelScope.launch {
                    try {
                        // Not the date on screen: a new week may have begun since it was worked out.
                        val weekStart = settingsRepository.observeSettings().first().weekStart
                        val result = scheduleRepository.saveSchedule(
                            workingDays = workingDays,
                            timings = timings,
                            effectiveFrom = scheduleEditEffectiveFrom(today(), weekStart),
                        )
                        val event = when (result) {
                            is Result.Success -> ScheduleEvent.Close
                            is Result.Error -> when (result.error) {
                                is ScheduleError.InvalidSchedule, ScheduleError.Storage -> ScheduleEvent.SaveFailed
                            }
                        }
                        eventChannel.send(event)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Reading the settings can still throw.
                        eventChannel.send(ScheduleEvent.SaveFailed)
                    } finally {
                        isSaving.update { false }
                    }
                }
            }
        }
    }
}

/** The weekdays in the order of the week start setting, and the date a save takes effect. */
private data class ScheduleWeek(
    val days: List<DayOfWeek>,
    val effectiveFrom: LocalDate,
)

/** The first problem of each working day. The hours of days off can't be seen, so they never fail. */
private fun problemsOf(
    workingDays: Set<DayOfWeek>,
    timings: Map<DayOfWeek, DayTiming?>,
): Map<DayOfWeek, WorkDayProblem> = buildMap {
    workingDays.forEach { day ->
        timings[day]
            ?.let { validateWorkDay(it, isWorking = true).firstOrNull() }
            ?.let { put(day, it) }
    }
}

private const val HOURS_PER_DAY = 24

private const val WORKING_DAY_SELECTION = "WORKING_DAY_SELECTION"
private const val DAY_TIMING_SELECTION = "DAY_TIMING_SELECTION"
private const val DAY_TIMING_EDIT_SELECTION = "DAY_TIMING_EDIT_SELECTION"
private const val IS_COPY_DIALOG_VISIBLE = "IS_COPY_DIALOG_VISIBLE"
private const val IS_DISCARD_DIALOG_VISIBLE = "IS_DISCARD_DIALOG_VISIBLE"
private const val IS_BREAK_DIALOG_VISIBLE = "IS_BREAK_DIALOG_VISIBLE"
private const val IS_BREAK_TYPING = "IS_BREAK_TYPING"
private const val COPY_PICKED_DAYS = "COPY_PICKED_DAYS"
private const val BREAK_STATE = "BREAK_STATE"
