package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.flow.toStateFlow
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime

/**
 * The work schedule editor. Starts from the schedule version in force today, keeps the user's
 * edits as a draft, validates each day with `validateWorkDay`, and saves the draft as the
 * version effective from the start of the current week (`scheduleEditEffectiveFrom`), so this
 * week's total matches it while earlier weeks keep their old hours.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val scheduleRepository: WorkScheduleRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val dateNow = MutableStateFlow(timeProvider.dateTimeNow().date)

    private val workingDaySelection = savedStateHandle
        .getStateFlow(WORKING_DAY_SELECTION, defaultWorkDays())

    private fun defaultWorkDays(): Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    /** The days of the version in force today, as stored. */
    private val activeSchedule = dateNow
        .flatMapLatest(scheduleRepository::getScheduleOnDate)

    val uiState: StateFlow<ScheduleUiState> = combine(
        workingDaySelection
    ) { [
            workingDaySelection
        ] ->
        ScheduleUiState(
            workingDaySelection = workingDaySelection,
        )
    }.toStateFlow(viewModelScope, ScheduleUiState())

//    private val saved: Flow<Map<DayOfWeek, DayDraft>> = scheduleRepository.observeSchedules()
//        .mapLatest { schedules ->
//            (scheduleOn(today(), schedules)?.days ?: ScheduleDefaults.days()).toDrafts()
//        }
//        .distinctUntilChanged()
//
//    /** The user's edits; null until the first edit, so the stored schedule shows as it changes. */
//    private val draft = MutableStateFlow<Map<DayOfWeek, DayDraft>?>(null)
//    private val isSaving = MutableStateFlow(false)
//    private val showDiscardDialog = MutableStateFlow(false)
//    private val selectedDay = MutableStateFlow<DayOfWeek?>(null)
//    private val copy = MutableStateFlow<CopySelection?>(null)
//
//    /** The stored days last seen, so the first edit starts from them. */
//    private var lastSaved: Map<DayOfWeek, DayDraft>? = null

    private val effectChannel = Channel<ScheduleEffect>(Channel.BUFFERED)
    val effects: Flow<ScheduleEffect> = effectChannel.receiveAsFlow()

//    val uiState: StateFlow<ScheduleUiState> = combine(
//        saved,
//        draft,
//        settingsRepository.observeSettings().mapLatest { it.weekStart }.distinctUntilChanged(),
//        combine(isSaving, showDiscardDialog, selectedDay, copy, ::Transient),
//    ) { saved, draft, weekStart, transient ->
////        lastSaved = saved
////        val days = draft ?: saved
////        val workDays = days.toWorkDays()
////        val order = daysOfWeekFrom(weekStart)
////        val rows = order.map { day ->
////            val row = days.getValue(day)
////            val workDay = workDays.getValue(day)
////            DayTiming(
////                dayOfWeek = day,
////                isWorking = row.isWorking,
////                start = row.start,
////                end = row.end,
////                breakText = row.breakText,
////                expected = workDay.expected(),
////                problems = validateWorkDay(workDay),
////            )
////        }
//        ScheduleUiState(
////            isLoading = false,
////            days = rows,
////            weekTotal = weeklyExpected(workDays),
////            effectiveFrom = scheduleEditEffectiveFrom(today(), weekStart),
////            timeline = timelineRangeFor(rows),
////            hasChanges = workDays != saved.toWorkDays(),
////            isSaving = transient.isSaving,
////            showDiscardDialog = transient.showDiscardDialog,
////            selectedDay = transient.selectedDay,
////            copyDialog = transient.copy
////                // The dialog closes if its day can no longer be copied.
////                ?.takeIf { selection -> rows.any { it.dayOfWeek == selection.source && it.canCopy } }
////                ?.let { selection ->
////                    val source = rows.first { it.dayOfWeek == selection.source }
////                    CopyDialogUi(
////                        source = selection.source,
////                        start = source.start,
////                        end = source.end,
////                        breakMinutes = source.breakMinutes,
////                        targets = order - selection.source,
////                        selected = selection.selected,
////                    )
////                },
//        )
//    }.toStateFlow(viewModelScope, ScheduleUiState())

    fun onEvent(event: ScheduleEvent) {
        when (event) {
            is ScheduleEvent.OnWorkingDayToggle -> {
                val currentSelection = workingDaySelection.value
                savedStateHandle[WORKING_DAY_SELECTION] =
                    if (event.checked) currentSelection - event.day
                    else currentSelection + event.day
            }

            is ScheduleEvent.SetStart -> {
//                edit(event.day) { it.copy(start = event.time) }
            }

            is ScheduleEvent.SetEnd -> {
//                edit(event.day) { it.copy(end = event.time) }
            }

            is ScheduleEvent.SetBreak -> {
//                edit(event.day) {
//                    it.copy(breakText = event.text.filter(Char::isDigit).take(MAX_BREAK_DIGITS))
//                }
            }

            is ScheduleEvent.SelectDay -> {
//                copy.value = null
//                selectedDay.value = event.day
            }

            ScheduleEvent.DismissDay -> {
//                copy.value = null
//                selectedDay.value = null
            }

            is ScheduleEvent.OpenCopy -> {
//                openCopy(event.day)
            }

            is ScheduleEvent.SetCopyTarget -> {
//                copy.update { selection ->
//                    selection?.takeIf { event.day != it.source }?.let {
//                        it.copy(selected = if (event.selected) it.selected + event.day else it.selected - event.day)
//                    } ?: selection
//                }
            }

            ScheduleEvent.ConfirmCopy -> {
//                confirmCopy()
            }

            ScheduleEvent.DismissCopy -> {
//                copy.value = null
            }

            ScheduleEvent.Save -> {
//                save()
            }

            ScheduleEvent.Back -> {
//                if (uiState.value.hasChanges) {
//                    showDiscardDialog.value = true
//                } else {
//                    effectChannel.trySend(ScheduleEffect.Close)
//                }
            }

            ScheduleEvent.ConfirmDiscard -> {
//                showDiscardDialog.value = false
//                draft.value = null
//                effectChannel.trySend(ScheduleEffect.Close)
            }

            ScheduleEvent.DismissDiscard -> {
//                showDiscardDialog.value = false
            }
        }
    }

//    private fun edit(day: DayOfWeek, transform: (DayDraft) -> DayDraft) {
//        draft.update { current ->
//            val days = current ?: lastSaved ?: return@update current
//            days + (day to transform(days.getValue(day)))
//        }
//    }
//
//    private fun openCopy(source: DayOfWeek) {
////        val row = uiState.value.days.firstOrNull { it.dayOfWeek == source } ?: return
////        if (!row.canCopy) return
////        copy.value = CopySelection(source, selected = emptySet())
//    }
//
//    private fun confirmCopy() {
//        val selection = copy.value ?: return
//        copy.value = null
//        if (selection.selected.isEmpty()) return
//        draft.update { current ->
//            val days = current ?: lastSaved ?: return@update current
//            // The source is a working day, so every picked day becomes one with its hours.
//            val row = days.getValue(selection.source)
//            days + selection.selected.associateWith { row }
//        }
//    }
//
//    private fun save() {
//        if (!uiState.value.canSave) return
//        val days = draft.value ?: return
//        if (!isSaving.compareAndSet(expect = false, update = true)) return
//        viewModelScope.launch {
//            try {
//                val weekStart = settingsRepository.observeSettings().first().weekStart
//                scheduleRepository.saveSchedule(
//                    days = days.toWorkDays(),
//                    effectiveFrom = scheduleEditEffectiveFrom(today(), weekStart),
//                )
//                effectChannel.send(ScheduleEffect.Close)
//            } catch (e: CancellationException) {
//                throw e
//            } catch (_: Exception) {
//                // An invalid schedule cannot get here (Save is disabled), so this is a storage error.
//                effectChannel.send(ScheduleEffect.SaveFailed)
//            } finally {
//                isSaving.value = false
//            }
//        }
//    }
//
//    private fun today(): LocalDate =
//        timeProvider.now().toLocalDateTime(timeProvider.timeZone()).date

    private companion object {
        const val MAX_BREAK_DIGITS = 3
    }
}

private const val WORKING_DAY_SELECTION = "WORKING_DAY_SELECTION"

/**
 * The timeline's hours: at least [TimelineRange.Default], widened to whole hours around every
 * working day with valid times, and padded so the span divides evenly into the hour labels.
 */
internal fun timelineRangeFor(days: List<DayTiming>): TimelineRange {
//    val shown = days.filter { it.isWorking && it.problems.isEmpty() }
//    val earliest = shown.minOfOrNull { it.start.hour } ?: TimelineRange.Default.startHour
//    val latest = shown.maxOfOrNull { it.end.ceilHour() } ?: TimelineRange.Default.endHour
//    var start = minOf(TimelineRange.Default.startHour, earliest)
//    val end = maxOf(TimelineRange.Default.endHour, latest)
//    val step = TimelineRange.LabelCount - 1
//    val span = ((end - start + step - 1) / step * step).coerceAtMost(HOURS_PER_DAY)
//     Grow towards the morning when the padded span would run past midnight.
//    if (start + span > HOURS_PER_DAY) start = HOURS_PER_DAY - span
    return TimelineRange(startHour = 0, endHour = 24)
}

private const val HOURS_PER_DAY = 24

private fun LocalTime.ceilHour(): Int = if (minute == 0 && second == 0) hour else hour + 1

/** Sheet, dialog and save flags, combined so the main `combine` stays within four flows. */
private data class Transient(
    val isSaving: Boolean,
    val showDiscardDialog: Boolean,
    val selectedDay: DayOfWeek?,
    val copy: CopySelection?,
)

/** The open copy dialog: the day being copied and the days picked to receive it. */
private data class CopySelection(val source: DayOfWeek, val selected: Set<DayOfWeek>)

/** One weekday as edited. The break is kept as typed so the field can be cleared. */
internal data class DayDraft(
    val isWorking: Boolean,
    val start: LocalTime,
    val end: LocalTime,
    val breakText: String,
)

private fun Map<DayOfWeek, WorkDay>.toDrafts(): Map<DayOfWeek, DayDraft> =
    DayOfWeek.entries.associateWith { day ->
        val workDay = getValue(day)
        DayDraft(
            isWorking = workDay.isWorking,
            start = workDay.start,
            end = workDay.end,
            breakText = workDay.breakMinutes.toString(),
        )
    }

private fun Map<DayOfWeek, DayDraft>.toWorkDays(): Map<DayOfWeek, WorkDay> =
    mapValues { (day, draft) ->
        WorkDay(
            dayOfWeek = day,
            isWorking = draft.isWorking,
            start = draft.start,
            end = draft.end,
            breakMinutes = draft.breakText.toIntOrNull() ?: 0,
        )
    }
