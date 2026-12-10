package dev.ridill.bareminimum.feature.settings.impl.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.daysOfWeekFrom
import dev.ridill.bareminimum.core.domain.calc.expected
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.calc.validateWorkDay
import dev.ridill.bareminimum.core.domain.calc.weeklyExpected
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import dev.ridill.bareminimum.core.model.WorkDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toLocalDateTime

/**
 * The work schedule editor. Starts from the schedule version in force today, keeps the user's
 * edits as a draft, validates each day with `validateWorkDay`, and saves the draft as the
 * version effective today (past days keep their old hours).
 */
internal class ScheduleViewModel(
    private val scheduleRepository: WorkScheduleRepository,
    settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    /** The days of the version in force today, as stored. */
    private val saved: Flow<Map<DayOfWeek, DayDraft>> = scheduleRepository.observeSchedules()
        .map { schedules -> (scheduleOn(today(), schedules)?.days ?: ScheduleDefaults.days()).toDrafts() }
        .distinctUntilChanged()

    /** The user's edits; null until the first edit, so the stored schedule shows as it changes. */
    private val draft = MutableStateFlow<Map<DayOfWeek, DayDraft>?>(null)
    private val isSaving = MutableStateFlow(false)
    private val showDiscardDialog = MutableStateFlow(false)

    /** The stored days last seen, so the first edit starts from them. */
    private var lastSaved: Map<DayOfWeek, DayDraft>? = null

    private val effectChannel = Channel<ScheduleEffect>(Channel.BUFFERED)
    val effects: Flow<ScheduleEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<ScheduleUiState> = combine(
        saved,
        draft,
        settingsRepository.observeSettings().map { it.weekStart }.distinctUntilChanged(),
        isSaving,
        showDiscardDialog,
    ) { saved, draft, weekStart, isSaving, showDiscardDialog ->
        lastSaved = saved
        val days = draft ?: saved
        val workDays = days.toWorkDays()
        ScheduleUiState(
            isLoading = false,
            days = daysOfWeekFrom(weekStart).map { day ->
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
            },
            weekTotal = weeklyExpected(workDays),
            hasChanges = workDays != saved.toWorkDays(),
            isSaving = isSaving,
            showDiscardDialog = showDiscardDialog,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleUiState())

    fun onEvent(event: ScheduleEvent) {
        when (event) {
            is ScheduleEvent.SetWorking -> edit(event.day) { it.copy(isWorking = event.isWorking) }
            is ScheduleEvent.SetStart -> edit(event.day) { it.copy(start = event.time) }
            is ScheduleEvent.SetEnd -> edit(event.day) { it.copy(end = event.time) }
            is ScheduleEvent.SetBreak -> edit(event.day) {
                it.copy(breakText = event.text.filter(Char::isDigit).take(MAX_BREAK_DIGITS))
            }
            ScheduleEvent.CopyMondayToWeekdays -> copyMondayToWeekdays()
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

    private fun copyMondayToWeekdays() {
        draft.update { current ->
            val days = current ?: lastSaved ?: return@update current
            val monday = days.getValue(DayOfWeek.MONDAY)
            days + Weekdays.associateWith { monday }
        }
    }

    private fun save() {
        if (!uiState.value.canSave) return
        val days = draft.value ?: return
        if (!isSaving.compareAndSet(expect = false, update = true)) return
        viewModelScope.launch {
            try {
                scheduleRepository.saveSchedule(days.toWorkDays(), today())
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

        /** The days "Copy Monday to all weekdays" writes to. */
        val Weekdays = listOf(DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
    }
}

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
