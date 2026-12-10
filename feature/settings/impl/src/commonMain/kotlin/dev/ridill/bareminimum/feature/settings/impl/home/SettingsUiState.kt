package dev.ridill.bareminimum.feature.settings.impl.home

import kotlinx.datetime.DayOfWeek
import kotlin.time.Duration

/** What the Settings tab shows. Built by [SettingsViewModel]. */
internal data class SettingsUiState(
    val isLoading: Boolean = true,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    /** Working days of the schedule in force today, ordered from [weekStart]. */
    val workingDays: List<DayOfWeek> = emptyList(),
    /** Expected time per week under the schedule in force today. */
    val weeklyExpected: Duration = Duration.ZERO,
)

internal sealed interface SettingsEvent {
    data class SetWeekStart(val day: DayOfWeek) : SettingsEvent
    data object OpenSchedule : SettingsEvent
}

internal sealed interface SettingsEffect {
    data object OpenSchedule : SettingsEffect
}
