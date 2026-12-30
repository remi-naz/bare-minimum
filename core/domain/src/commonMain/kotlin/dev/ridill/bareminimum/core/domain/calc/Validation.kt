package dev.ridill.bareminimum.core.domain.calc

import dev.ridill.bareminimum.core.common.time.orZeroSeconds
import dev.ridill.bareminimum.core.model.DayTiming
import dev.ridill.bareminimum.core.model.TimeEntry
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A problem with an entry the user is saving. Only [Overlaps] still allows saving. */
public sealed interface EntryProblem {
    /** False for warnings that still allow saving. */
    public val blocksSave: Boolean get() = true

    /** The end is at or before the start. */
    public data object EndBeforeStart : EntryProblem

    /** Longer than [EntryRules.MaxDuration]. */
    public data object TooLong : EntryProblem

    /** A running entry (no end) that starts after now. */
    public data object StartsInFuture : EntryProblem

    /** Note longer than [EntryRules.MAX_NOTE_LENGTH] characters. */
    public data object NoteTooLong : EntryProblem

    /** Overlaps the entry [entryId]. A warning: totals count overlapping time once. */
    public data class Overlaps(val entryId: Long) : EntryProblem {
        override val blocksSave: Boolean get() = false
    }
}

/**
 * Checks an entry before it is saved. [end] is null for a running entry. [others] are the other
 * entries to check for overlaps; the entry itself ([entryId]) is skipped. Running entries in
 * [others] extend to [now].
 */
public fun validateEntry(
    start: Instant,
    end: Instant?,
    note: String,
    now: Instant,
    others: List<TimeEntry> = emptyList(),
    entryId: Long? = null,
): List<EntryProblem> = buildList {
    if (end != null && end <= start) add(EntryProblem.EndBeforeStart)
    if (end == null && start > now) add(EntryProblem.StartsInFuture)
    val effectiveEnd = end ?: now
    if (effectiveEnd - start > EntryRules.MaxDuration) add(EntryProblem.TooLong)
    if (note.length > EntryRules.MAX_NOTE_LENGTH) add(EntryProblem.NoteTooLong)

    if (effectiveEnd > start) {
        others
            .filter { it.id != entryId }
            .filter { other -> start < other.effectiveEnd(now) && other.start < effectiveEnd }
            .sortedBy { it.start }
            .forEach { add(EntryProblem.Overlaps(it.id)) }
    }
}

/** True when nothing in [problems] blocks saving. */
public fun canSave(problems: List<EntryProblem>): Boolean = problems.none { it.blocksSave }

/** A problem with one weekday of a schedule being saved. */
public sealed interface WorkDayProblem {
    /** End is at or before start. */
    public data object EndNotAfterStart : WorkDayProblem

    /** Break is below zero. */
    public data object NegativeBreak : WorkDayProblem

    /** On a working day, the break fills the whole span, leaving nothing to work. */
    public data object BreakTooLong : WorkDayProblem
}

/** Checks one weekday. Times of a day off are kept, so they must still be in order. */
public fun validateWorkDay(
    day: DayTiming,
    isWorking: Boolean,
): List<WorkDayProblem> = buildList {
    val spanMinutes = (day.end.toSecondOfDay() - day.start.toSecondOfDay()) / 60
    if (spanMinutes <= 0) add(WorkDayProblem.EndNotAfterStart)
    if (day.breakDuration.orZeroSeconds() < 0.minutes) add(WorkDayProblem.NegativeBreak)
    if (isWorking && spanMinutes > 0 && day.breakDuration.orZeroSeconds().inWholeMinutes >= spanMinutes) {
        add(WorkDayProblem.BreakTooLong)
    }
}
