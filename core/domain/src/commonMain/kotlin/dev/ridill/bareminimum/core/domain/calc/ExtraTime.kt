package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.PeriodSummary
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.datetime.LocalDate
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** When the running entry can end early because of time banked earlier this week. */
sealed interface EarlyClockOut {
    /** Clocking out at [time] meets today's expected time, [early] before it would otherwise. */
    data class At(val time: Instant, val early: Duration) : EarlyClockOut

    /** The banked time already covers the rest of today. */
    data object Now : EarlyClockOut
}

/** Worked minus expected time on the days of [week] before [today]. */
fun bankedTime(week: PeriodSummary, today: LocalDate): Duration =
    week.days
        .filter { it.date < today }
        .fold(Duration.ZERO) { total, day -> total + day.difference }

/** [bankedTime] plus today's time over its expected time. */
fun extraTime(week: PeriodSummary, today: LocalDate): Duration {
    val todaySummary = week.days.firstOrNull { it.date == today }
    val overToday = todaySummary?.difference?.coerceAtLeast(Duration.ZERO) ?: Duration.ZERO
    return bankedTime(week, today) + overToday
}

/** When [running] can end so today's expected time is met with the banked time, or null when it can't. */
fun earlyClockOut(running: TimeEntry, week: PeriodSummary, today: LocalDate, now: Instant): EarlyClockOut? {
    // An entry from an earlier day adds nothing to today, so there is nothing to clock out early for.
    if (running.attributedDate() != today) return null
    val banked = bankedTime(week, today)
    if (banked < 1.minutes) return null
    val todaySummary = week.days.firstOrNull { it.date == today } ?: return null
    val left = todaySummary.expected - todaySummary.worked
    if (left <= Duration.ZERO) return null
    if (banked >= left) return EarlyClockOut.Now
    return EarlyClockOut.At(time = (now + (left - banked)).ceilToMinute(), early = banked)
}

private fun Instant.ceilToMinute(): Instant {
    val isWholeMinute = epochSeconds % SecondsPerMinute == 0L && nanosecondsOfSecond == 0
    if (isWholeMinute) return this
    return Instant.fromEpochSeconds((epochSeconds.floorDiv(SecondsPerMinute) + 1) * SecondsPerMinute)
}

private const val SecondsPerMinute = 60L
