package dev.ridill.bareminimum.core.data.mapper

import dev.ridill.bareminimum.core.common.time.orZeroSeconds
import dev.ridill.bareminimum.core.database.entity.ScheduleWithDays
import dev.ridill.bareminimum.core.database.entity.WorkDayEntity
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber

internal fun ScheduleWithDays.toModel(): WorkSchedule = WorkSchedule(
    id = schedule.id,
    effectiveFrom = LocalDate.parse(schedule.effectiveFrom),
    days = days.map { it.toModel() }.associateBy { it.dayOfWeek },
)

internal fun WorkDayEntity.toModel(): WorkDay = WorkDay(
    dayOfWeek = DayOfWeek(dayOfWeek),
    isWorking = isWorking,
    start = minuteOfDayToTime(startMinute),
    end = minuteOfDayToTime(endMinute),
    breakMinutes = breakMinutes,
)

/** [scheduleId] is filled in by the DAO when the version is saved. */
internal fun WorkDay.toEntity(scheduleId: Long = 0): WorkDayEntity = WorkDayEntity(
    scheduleId = scheduleId,
    dayOfWeek = dayOfWeek.isoDayNumber,
    isWorking = isWorking,
    startMinute = start.hour * 60 + start.minute,
    endMinute = end.hour * 60 + end.minute,
    breakMinutes = breakMinutes,
)

/** The row of [dayOfWeek]. No break is stored as 0 minutes. */
internal fun DayTiming.toEntity(dayOfWeek: DayOfWeek, isWorking: Boolean): WorkDayEntity = WorkDay(
    dayOfWeek = dayOfWeek,
    isWorking = isWorking,
    start = start,
    end = end,
    breakMinutes = breakDuration.orZeroSeconds().inWholeMinutes.toInt(),
).toEntity()

private fun minuteOfDayToTime(minute: Int): LocalTime = LocalTime(minute / 60, minute % 60)
