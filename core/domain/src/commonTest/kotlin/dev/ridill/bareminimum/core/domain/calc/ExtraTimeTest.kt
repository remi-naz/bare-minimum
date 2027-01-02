package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.model.PeriodSummary
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/**
 * Banked time, extra time and the earlier clock-out time (Today test plan "Extra time"). The
 * schedule is the default week: Monday to Friday 7h 30m, weekend off.
 */
internal class ExtraTimeTest {

    private val schedules = listOf(schedule(1, "2000-01-01"))
    private val wednesday = LocalDate(2026, 12, 9)

    private fun week(today: LocalDate, entries: List<TimeEntry>, now: Instant, weekStart: DayOfWeek = DayOfWeek.MONDAY): PeriodSummary =
        summarizePeriod(weekContaining(today, weekStart), entries, schedules, now)

    /** Monday worked until [mondayEnd] from 09:00, Tuesday exactly 7h 30m, in [zoneId]. */
    private fun bankedWeek(mondayEnd: String, zoneId: String = BERLIN): List<TimeEntry> = listOf(
        entry(1, at("2026-12-07", "09:00", zoneId), at("2026-12-07", mondayEnd, zoneId), zoneId),
        entry(2, at("2026-12-08", "09:00", zoneId), at("2026-12-08", "16:30", zoneId), zoneId),
    )

    /** T-TODAY-020 · REQ-TODAY-042 */
    @Test
    fun tToday020ExtraTimeAddsBankedTimeAndTodaysTimeOver() {
        for (zoneId in listOf(BERLIN, KOLKATA)) {
            val now = at("2026-12-09", "20:00", zoneId)
            val entries = bankedWeek(mondayEnd = "16:25", zoneId) +
                entry(3, at("2026-12-09", "09:00", zoneId), at("2026-12-09", "17:05", zoneId), zoneId)
            val week = week(wednesday, entries, now)

            assertEquals(-5.minutes, bankedTime(week, wednesday), zoneId)
            assertEquals(30.minutes, extraTime(week, wednesday), zoneId)
        }
    }

    /** T-TODAY-022 · REQ-TODAY-044 */
    @Test
    fun tToday022TheEarlierClockOutTimeRoundsUpToAWholeMinute() {
        val now = at("2026-12-09", "15:30")
        val running = entry(3, at("2026-12-09", "09:42"), null) // 5h 48m of 7h 30m: 1h 42m left

        val whole = week(wednesday, bankedWeek(mondayEnd = "16:47") + running, now)
        assertEquals(EarlyClockOut.At(at("2026-12-09", "16:55"), 17.minutes), earlyClockOut(running, whole, wednesday, now))

        val withSeconds = week(wednesday, bankedWeek(mondayEnd = "16:46:40") + running, now)
        assertEquals(
            EarlyClockOut.At(at("2026-12-09", "16:56"), 16.minutes + 40.seconds),
            earlyClockOut(running, withSeconds, wednesday, now),
        )
    }

    @Test
    fun theEarlierClockOutTimeInAHalfHourZoneStillRoundsUpToAWholeMinute() {
        val now = at("2026-12-09", "15:30", KOLKATA)
        val running = entry(3, at("2026-12-09", "09:42", KOLKATA), null, KOLKATA) // 1h 42m left

        val whole = week(wednesday, bankedWeek(mondayEnd = "16:47", zoneId = KOLKATA) + running, now)
        assertEquals(
            EarlyClockOut.At(at("2026-12-09", "16:55", KOLKATA), 17.minutes),
            earlyClockOut(running, whole, wednesday, now),
        )

        val withSeconds = week(wednesday, bankedWeek(mondayEnd = "16:46:40", zoneId = KOLKATA) + running, now)
        assertEquals(
            EarlyClockOut.At(at("2026-12-09", "16:56", KOLKATA), 16.minutes + 40.seconds),
            earlyClockOut(running, withSeconds, wednesday, now),
        )
    }

    /** T-TODAY-025 · REQ-TODAY-057 */
    @Test
    fun tToday025YouCanClockOutNowWhenTheBankedTimeCoversTheRest() {
        val now = at("2026-12-09", "15:30")
        val running = entry(3, at("2026-12-09", "09:42"), null) // 1h 42m left

        val short = week(wednesday, bankedWeek(mondayEnd = "18:11") + running, now) // 1h 41m banked
        assertEquals(
            EarlyClockOut.At(at("2026-12-09", "15:31"), 1.hours + 41.minutes),
            earlyClockOut(running, short, wednesday, now),
        )

        val equal = week(wednesday, bankedWeek(mondayEnd = "18:12") + running, now) // 1h 42m banked
        assertEquals(EarlyClockOut.Now, earlyClockOut(running, equal, wednesday, now))

        val over = week(wednesday, bankedWeek(mondayEnd = "18:30") + running, now) // 2h banked
        assertEquals(EarlyClockOut.Now, earlyClockOut(running, over, wednesday, now))
    }

    /** T-TODAY-026 · REQ-TODAY-052 */
    @Test
    fun tToday026ExtraTimeCountsTheCurrentWeekOnly() {
        for (zoneId in listOf(BERLIN, KOLKATA)) {
            val monday = LocalDate(2026, 12, 7)
            val now = at("2026-12-07", "10:00", zoneId)
            // The previous Friday, 3 hours over.
            val entries = listOf(entry(1, at("2026-12-04", "09:00", zoneId), at("2026-12-04", "19:30", zoneId), zoneId))

            val mondayWeek = week(monday, entries, now)
            assertEquals(Duration.ZERO, bankedTime(mondayWeek, monday), zoneId)
            assertEquals(Duration.ZERO, extraTime(mondayWeek, monday), zoneId)

            val sundayWeek = week(monday, entries, now, weekStart = DayOfWeek.SUNDAY)
            assertEquals(Duration.ZERO, bankedTime(sundayWeek, monday), zoneId)
            assertEquals(Duration.ZERO, extraTime(sundayWeek, monday), zoneId)
        }
    }
}
