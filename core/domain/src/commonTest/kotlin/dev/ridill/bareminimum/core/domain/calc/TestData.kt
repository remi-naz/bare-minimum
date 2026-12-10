package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.EntrySource
import dev.ridill.bareminimum.core.model.TimeEntry
import dev.ridill.bareminimum.core.model.WorkDay
import dev.ridill.bareminimum.core.model.WorkSchedule
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.time.Instant

internal const val BERLIN = "Europe/Berlin"
internal const val KOLKATA = "Asia/Kolkata"

/** The instant of a local date and time in [zoneId]. */
internal fun at(date: String, time: String, zoneId: String = BERLIN): Instant =
    LocalDateTime(LocalDate.parse(date), LocalTime.parse(time)).toInstant(TimeZone.of(zoneId))

internal fun entry(
    id: Long,
    start: Instant,
    end: Instant?,
    zoneId: String = BERLIN,
    note: String = "",
): TimeEntry = TimeEntry(
    id = id,
    start = start,
    end = end,
    zoneId = zoneId,
    note = note,
    source = EntrySource.PUNCH,
    editedAt = null,
)

internal fun workDay(
    day: DayOfWeek,
    start: String = "09:00",
    end: String = "17:00",
    breakMinutes: Int = 30,
    isWorking: Boolean = true,
): WorkDay = WorkDay(
    dayOfWeek = day,
    isWorking = isWorking,
    start = LocalTime.parse(start),
    end = LocalTime.parse(end),
    breakMinutes = breakMinutes,
)

internal fun schedule(
    id: Long,
    effectiveFrom: String,
    days: Map<DayOfWeek, WorkDay> = ScheduleDefaults.days(),
): WorkSchedule = WorkSchedule(id = id, effectiveFrom = LocalDate.parse(effectiveFrom), days = days)
