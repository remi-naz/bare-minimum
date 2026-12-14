package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.flow.toStateFlow
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.daysOfWeekFrom
import dev.ridill.bareminimum.core.domain.calc.expected
import dev.ridill.bareminimum.core.domain.calc.scheduleEditEffectiveFrom
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.calc.weeklyExpected
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

/**
 * The work schedule editor. Starts from the schedule version in force today, keeps the user's
 * edits as a draft, validates each day with `validateWorkDay`, and saves the draft as the
 * version effective from the start of the current week (`scheduleEditEffectiveFrom`), so this
 * week's total matches it while earlier weeks keep their old hours.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class ScheduleViewModel(
    private val scheduleRepository: WorkScheduleRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    /** The days of the version in force today, as stored. */
    private val saved: Flow<Map<DayOfWeek, DayDraft>> = scheduleRepository.observeSchedules()
        .mapLatest { schedules -> (scheduleOn(today(), schedules)?.days ?: ScheduleDefaults.days()).toDrafts() }
        .distinctUntilChanged()

    /** The user's edits; null until the first edit, so the stored schedule shows as it changes. */
    private val draft = MutableStateFlow<Map<DayOfWeek, DayDraft>?>(null)
    private val isSaving = MutableStateFlow(false)
    private val showDiscardDialog = MutableStateFlow(false)
    private val copy = MutableStateFlow<CopySelection?>(null)

    /** The stored days last seen, so the first edit starts from them. */
    private var lastSaved: Map<DayOfWeek, DayDraft>? = null

    private val effectChannel = Channel<ScheduleEffect>(Channel.BUFFERED)
    val effects: Flow<ScheduleEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<ScheduleUiState> = combine(
        saved,
        draft,
        settingsRepository.observeSettings().mapLatest { it.weekStart }.distinctUntilChanged(),
        combine(isSaving, showDiscardDialog, copy, ::Triple),
    ) { saved, draft, weekStart, (isSaving, showDiscardDialog, copy) ->
        lastSaved = saved
        val days = draft ?: saved
        val workDays = days.toWorkDays()
        val order = daysOfWeekFrom(weekStart)
        val rows = order.map { day ->
                val row = days.getValue(day)
                val workDay = workDays.getValue(day)
                ScheduleDayUi(
                    dayOfWeek = day,
                    isWorking = row.isWorking,
                    start = row.start,
                    end = row.end,
                    breakText = row.breakText,
                    expected = workDay.expected(),
                    problems = validateWorkDay(workDay),
                )
            }
        val copySource = copySourceOf(rows)
        ScheduleUiState(
            isLoading = false,
            days = rows,
            copySource = copySource,
            weekTotal = weeklyExpected(workDays),
            hasChanges = workDays != saved.toWorkDays(),
            isSaving = isSaving,
            showDiscardDialog = showDiscardDialog,
            copyDialog = copy?.takeIf { it.source == copySource }?.let { selection ->
                CopyDialogUi(
                    source = selection.source,
                    targets = order - selection.source,
                    selected = selection.selected,
                )
            },
        )
    }.toStateFlow(viewModelScope, ScheduleUiState())

    fun onEvent(event: ScheduleEvent) {
        when (event) {
            is ScheduleEvent.SetWorking -> edit(event.day) { it.copy(isWorking = event.isWorking) }
            is ScheduleEvent.SetStart -> edit(event.day) { it.copy(start = event.time) }
            is ScheduleEvent.SetEnd -> edit(event.day) { it.copy(end = event.time) }
            is ScheduleEvent.SetBreak -> edit(event.day) {
                it.copy(breakText = event.text.filter(Char::isDigit).take(MAX_BREAK_DIGITS))
            }
            is ScheduleEvent.OpenCopy -> openCopy(event.day)
            is ScheduleEvent.SetCopyTarget -> copy.update { selection ->
                selection?.takeIf { event.day != it.source }?.let {
                    it.copy(selected = if (event.selected) it.selected + event.day else it.selected - event.day)
                } ?: selection
            }
            is ScheduleEvent.SelectCopyPreset -> copy.update { selection ->
                selection?.copy(selected = event.preset.days() - selection.source)
            }
            ScheduleEvent.ConfirmCopy -> confirmCopy()
            ScheduleEvent.DismissCopy -> copy.value = null
            ScheduleEvent.Save -> save()
            ScheduleEvent.Back -> if (uiState.value.hasChanges) {
                showDiscardDialog.value = true
            } else {
                effectChannel.trySend(ScheduleEffect.Close)
            }
            ScheduleEvent.ConfirmDiscard -> {
                showDiscardDialog.value = false
                draft.value = null
                effectChannel.trySend(ScheduleEffect.Close)
            }
            ScheduleEvent.DismissDiscard -> showDiscardDialog.value = false
        }
    }

    private fun edit(day: DayOfWeek, transform: (DayDraft) -> DayDraft) {
        draft.update { current ->
            val days = current ?: lastSaved ?: return@update current
            days + (day to transform(days.getValue(day)))
        }
    }

    private fun openCopy(source: DayOfWeek) {
        if (source != uiState.value.copySource) return
        val days = draft.value ?: lastSaved ?: return
        // Start from the other working days: copying one day's hours to the rest is the common case.
        val selected = days.filter { (day, draft) -> day != source && draft.isWorking }.keys
        copy.value = CopySelection(source, selected)
    }

    private fun confirmCopy() {
        val selection = copy.value ?: return
        copy.value = null
        if (selection.selected.isEmpty()) return
        draft.update { current ->
            val days = current ?: lastSaved ?: return@update current
            val row = days.getValue(selection.source)
            days + selection.selected.associateWith { row }
        }
    }

    private fun save() {
        if (!uiState.value.canSave) return
        val days = draft.value ?: return
        if (!isSaving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                val weekStart = settingsRepository.observeSettings().first().weekStart
                scheduleRepository.saveSchedule(
                    days = days.toWorkDays(),
                    effectiveFrom = scheduleEditEffectiveFrom(today(), weekStart),
                )
                effectChannel.send(ScheduleEffect.Close)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // An invalid schedule cannot get here (Save is disabled), so this is a storage error.
                effectChannel.send(ScheduleEffect.SaveFailed)
            } finally {
                isSaving.value = false
            }
        }
    }

    private fun today(): LocalDate = timeProvider.now().toLocalDateTime(timeProvider.timeZone()).date

    private companion object {
        const val MAX_BREAK_DIGITS = 3

        val Weekdays = setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
        )

        fun CopyPreset.days(): Set<DayOfWeek> = when (this) {
            CopyPreset.Weekdays -> Weekdays
            CopyPreset.AllDays -> DayOfWeek.entries.toSet()
        }
    }
}

/** The first working day from the week start, if its hours are valid. Rows are in week order. */
private fun copySourceOf(rows: List<ScheduleDayUi>): DayOfWeek? =
    rows.firstOrNull { it.isWorking }?.takeIf { it.problems.isEmpty() }?.dayOfWeek

/** The open copy dialog: the day being copied and the days ticked to receive it. */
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
