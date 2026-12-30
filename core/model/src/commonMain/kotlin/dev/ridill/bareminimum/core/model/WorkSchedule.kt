package dev.ridill.bareminimum.core.model

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/** Expected hours for one weekday. Expected time is computed in the domain layer. */
public data class WorkDay(
    val dayOfWeek: DayOfWeek,
    val isWorking: Boolean,
    val start: LocalTime,
    val end: LocalTime,
    val breakMinutes: Int,
)

/** A schedule version. It applies from [effectiveFrom] until the next version starts. */
public data class WorkSchedule(
    val id: Long,
    val effectiveFrom: LocalDate,
    val days: Map<DayOfWeek, WorkDay>,
)
