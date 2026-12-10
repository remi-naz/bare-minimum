package dev.ridill.bareminimum.feature.settings.impl.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ridill.bareminimum.core.common.time.TimeProvider
import dev.ridill.bareminimum.core.domain.calc.ScheduleDefaults
import dev.ridill.bareminimum.core.domain.calc.daysOfWeekFrom
import dev.ridill.bareminimum.core.domain.calc.scheduleOn
import dev.ridill.bareminimum.core.domain.calc.weeklyExpected
import dev.ridill.bareminimum.core.domain.repository.SettingsRepository
import dev.ridill.bareminimum.core.domain.repository.WorkScheduleRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.toLocalDateTime

/** The Settings tab: a summary of the work schedule (opens the editor) and the week start. */
internal class SettingsViewModel(
    scheduleRepository: WorkScheduleRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: TimeProvider,
) : ViewModel() {

    private val effectChannel = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects: Flow<SettingsEffect> = effectChannel.receiveAsFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        scheduleRepository.observeSchedules(),
        settingsRepository.observeSettings(),
    ) { schedules, settings ->
        val today = timeProvider.now().toLocalDateTime(timeProvider.timeZone()).date
        val days = scheduleOn(today, schedules)?.days ?: ScheduleDefaults.days()
        SettingsUiState(
            isLoading = false,
            weekStart = settings.weekStart,
            workingDays = daysOfWeekFrom(settings.weekStart).filter { days[it]?.isWorking == true },
            weeklyExpected = weeklyExpected(days),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetWeekStart -> viewModelScope.launch { settingsRepository.setWeekStart(event.day) }
            SettingsEvent.OpenSchedule -> effectChannel.trySend(SettingsEffect.OpenSchedule)
        }
    }
}
