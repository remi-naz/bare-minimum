package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import dev.ridill.bareminimum.core.model.WorkDay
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

@OptIn(ExperimentalCoroutinesApi::class)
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
        .mapLatest { schedule -> schedule.daysOrDefault().filter { it.isWorking }.toTimings() }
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

    // Paired because combineTuple takes nine flows at most.
    private val dialogsVisible = combineTuple(isCopyDialogVisible, isDiscardDialogVisible)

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
        dialogsVisible,
    ).mapLatest { [
                      week,
                      expectedWeeklyTotal,
                      workingDaySelection,
                      timings,
                      dayProblems,
                      timingRange,
                      dayTimingEditSelection,
                      hasChanges,
                      dialogsVisible,
                  ] ->
        val [isCopyDialogVisible, isDiscardDialogVisible] = dialogsVisible
        val editingDay = dayTimingEditSelection?.key
        ScheduleState(
            isLoading = false,
            effectiveFrom = week.effectiveFrom,
            weekDays = week.days,
            weekTotal = expectedWeeklyTotal,
            workingDaySelection = workingDaySelection,
            workingDaysInWeekOrder = week.days.filter { it in workingDaySelection },
            workingDayCount = workingDaySelection.size,
            dayTiming = timings,
            dayProblems = dayProblems,
            dayTimingRange = timingRange,
            editingDayTimingEntry = dayTimingEditSelection,
            editingDayProblem = editingDay?.let { dayProblems[it] },
            isCopyAllowed = editingDay != null && editingDay !in dayProblems,
            copyTargetDays = editingDay?.let { week.days - it }.orEmpty(),
            isCopyDialogVisible = isCopyDialogVisible && editingDay != null,
            hasChanges = hasChanges,
            isSaveEnabled = hasChanges && dayProblems.isEmpty(),
            isDiscardDialogVisible = isDiscardDialogVisible,
        )
    }
        .onStart { initState() }
        .toStateFlow(viewModelScope, ScheduleState())

    /**
     * Sets the selections from the saved schedule once, so that a later change to it can't overwrite
     * edits. Selections restored after process death are kept.
     */
    private suspend fun initState() {
        if (workingDaySelection.value != null) return
        val schedule = savedSchedule.first()
        val days = schedule.daysOrDefault()
        val workingDays = days.filter { it.isWorking }
        // The times of the default schedule's days off are only placeholders, so a day turned on gets
        // the hours of the other working days instead.
        val hasPlaceholderDaysOff = schedule == null || schedule.effectiveFrom == ScheduleDefaults.EffectiveFrom
        timingSelection.update { (if (hasPlaceholderDaysOff) workingDays else days).toTimings() }
        workingDaySelection.update { workingDays.map { it.dayOfWeek }.toSet() }
    }

    private fun today(): LocalDate = timeProvider.now().toLocalDateTime(timeProvider.timeZone()).date

    private val isSaving = MutableStateFlow(false)

    private val eventChannel = Channel<ScheduleEvent>()
    val events = eventChannel.receiveAsFlow()

    fun onIntent(intent: ScheduleIntent) {
        when (intent) {
            is ScheduleIntent.OnWorkingDayToggle -> {
                onWorkingDayToggle(intent.day, intent.checked)
            }

            is ScheduleIntent.OnDayTimingClick -> {
                if (intent.day !in workingDaySelection.value.orEmpty()) return
                dayTimingEditSelection.update { timingSelection.value?.entries?.find { it.key == intent.day } }
            }

            ScheduleIntent.OnDayTimingEditDismiss -> {
                dayTimingEditSelection.update { null }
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

            is ScheduleIntent.OnBreakChange -> {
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
                if (!hasProblem) savedStateHandle[IS_COPY_DIALOG_VISIBLE] = true
            }

            ScheduleIntent.OnCopyDialogDismiss -> {
                savedStateHandle[IS_COPY_DIALOG_VISIBLE] = false
            }

            is ScheduleIntent.OnCopyConfirm -> {
                onCopyConfirm(intent.targetDays)
            }

            ScheduleIntent.OnBackClick -> {
                onBackClick()
            }

            ScheduleIntent.OnDiscardConfirm -> {
                savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = false
                viewModelScope.launch { eventChannel.send(ScheduleEvent.Close) }
            }

            ScheduleIntent.OnDiscardDismiss -> {
                savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = false
            }

            ScheduleIntent.OnSaveClick -> {
                onSaveClick()
            }
        }
    }

    private fun onWorkingDayToggle(day: DayOfWeek, isWorking: Boolean) {
        val workingDays = workingDaySelection.value ?: return
        val timings = timingSelection.value ?: return
        if (isWorking && timings[day] == null) {
            timingSelection.update { it.orEmpty() + (day to mostSharedTiming(workingDays, timings)) }
        }
        workingDaySelection.update { if (isWorking) workingDays + day else workingDays - day }
    }

    /** The hours most of [workingDays] share. On a tie, those of the first such day in week order. */
    private fun mostSharedTiming(
        workingDays: Set<DayOfWeek>,
        timings: Map<DayOfWeek, DayTiming?>,
    ): DayTiming = state.value.weekDays
        .filter { it in workingDays }
        .mapNotNull { timings[it] }
        // Groups keep the order of the days, and maxByOrNull takes the first of equal counts.
        .groupingBy { it }
        .eachCount()
        .maxByOrNull { it.value }
        ?.key
        ?: DayTiming.DEFAULT_9_TO_5

    private fun onCopyConfirm(targetDays: Set<DayOfWeek>) {
        savedStateHandle[IS_COPY_DIALOG_VISIBLE] = false
        val sourceTiming = dayTimingEditSelection.value?.value ?: return
        timingSelection.update { current ->
            current?.plus(targetDays.associateWith { sourceTiming })
        }
        workingDaySelection.update { it.orEmpty() + targetDays }
        dayTimingEditSelection.update { null }
    }

    private fun onBackClick() {
        // The save closes the screen itself, or reports that it failed.
        if (isSaving.value) return
        if (state.value.hasChanges) {
            savedStateHandle[IS_DISCARD_DIALOG_VISIBLE] = true
        } else {
            viewModelScope.launch { eventChannel.send(ScheduleEvent.Close) }
        }
    }

    private fun onSaveClick() {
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

private fun WorkSchedule?.daysOrDefault(): Collection<WorkDay> = (this?.days ?: ScheduleDefaults.days()).values

private fun Collection<WorkDay>.toTimings(): Map<DayOfWeek, DayTiming> =
    associate { it.dayOfWeek to it.toDayTiming() }

private fun WorkDay.toDayTiming(): DayTiming = DayTiming(
    start = start,
    end = end,
    breakDuration = breakMinutes.takeIf { it > 0 }?.minutes,
)

private const val HOURS_PER_DAY = 24

private const val WORKING_DAY_SELECTION = "WORKING_DAY_SELECTION"
private const val DAY_TIMING_SELECTION = "DAY_TIMING_SELECTION"
private const val DAY_TIMING_EDIT_SELECTION = "DAY_TIMING_EDIT_SELECTION"
private const val IS_COPY_DIALOG_VISIBLE = "IS_COPY_DIALOG_VISIBLE"
private const val IS_DISCARD_DIALOG_VISIBLE = "IS_DISCARD_DIALOG_VISIBLE"
