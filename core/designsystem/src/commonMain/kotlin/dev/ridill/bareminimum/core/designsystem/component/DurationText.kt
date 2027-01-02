package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_clock
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours_minutes
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours_spoken
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_minutes
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_minutes_spoken
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_seconds_spoken
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_spoken_hours_minutes_seconds
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_spoken_hours_minutes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** Tabular figures, so ticking numbers do not shift sideways. */
public val TabularFigures: TextStyle = TextStyle(fontFeatureSettings = "tnum")

/** Whole hours and minutes, rounded down. Negative durations count as zero. */
private fun Duration.hoursAndMinutes(): Pair<Long, Long> {
    val minutes = coerceAtLeast(Duration.ZERO).inWholeMinutes
    return minutes / 60 to minutes % 60
}

/** `5h 48m`, `8h` or `35m`. */
@Composable
public fun formatDuration(duration: Duration): String {
    val [hours, minutes] = duration.hoursAndMinutes()
    return when {
        hours > 0 && minutes > 0 -> stringResource(Res.string.duration_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(Res.string.duration_hours, hours)
        else -> stringResource(Res.string.duration_minutes, minutes)
    }
}

/** The spoken form for screen readers: "5 hours 48 minutes", "8 hours", "35 minutes". */
@Composable
public fun speakDuration(duration: Duration): String {
    val [hours, minutes] = duration.hoursAndMinutes()
    val spokenHours = pluralStringResource(Res.plurals.duration_hours_spoken, hours.toInt(), hours)
    val spokenMinutes = pluralStringResource(Res.plurals.duration_minutes_spoken, minutes.toInt(), minutes)
    return when {
        hours > 0 && minutes > 0 ->
            stringResource(Res.string.duration_spoken_hours_minutes, spokenHours, spokenMinutes)
        hours > 0 -> spokenHours
        else -> spokenMinutes
    }
}

/** A duration as `5h 48m` in tabular figures, read out in words ("5 hours 48 minutes"). */
@Composable
public fun DurationText(
    duration: Duration,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val spoken = speakDuration(duration)
    Text(
        text = formatDuration(duration),
        modifier = modifier.semantics { contentDescription = spoken },
        style = style.merge(TabularFigures),
        color = color,
    )
}

/** Whole hours, minutes and seconds of a duration, rounded down. */
internal data class ClockParts(val hours: Long, val minutes: Long, val seconds: Long) {
    /** Each part as at least two digits: `05`, `48`, `00`; hours past 99 keep every digit (`105`). */
    fun padded(): Triple<String, String, String> =
        Triple(hours.twoDigits(), minutes.twoDigits(), seconds.twoDigits())
}

/** Splits a duration for the clock format. Negative durations count as zero. */
internal fun Duration.toClockParts(): ClockParts {
    val seconds = coerceAtLeast(Duration.ZERO).inWholeSeconds
    return ClockParts(hours = seconds / 3600, minutes = seconds % 3600 / 60, seconds = seconds % 60)
}

private fun Long.twoDigits(): String = toString().padStart(2, '0')

/** `05h:48m:12s`, `00h:35m:00s` or `105h:00m:00s`. */
@Composable
public fun formatClockDuration(duration: Duration): String {
    val [hours, minutes, seconds] = duration.toClockParts().padded()
    return stringResource(Res.string.duration_clock, hours, minutes, seconds)
}

/** The spoken form of [formatClockDuration]: "5 hours 48 minutes 12 seconds", always all three parts. */
@Composable
public fun speakClockDuration(duration: Duration): String {
    val [hours, minutes, seconds] = duration.toClockParts()
    return stringResource(
        Res.string.duration_spoken_hours_minutes_seconds,
        pluralStringResource(Res.plurals.duration_hours_spoken, hours.toInt(), hours),
        pluralStringResource(Res.plurals.duration_minutes_spoken, minutes.toInt(), minutes),
        pluralStringResource(Res.plurals.duration_seconds_spoken, seconds.toInt(), seconds),
    )
}

/** A duration as `05h:48m:12s` in tabular figures, read out in words ("5 hours 48 minutes 12 seconds"). */
@Composable
internal fun ClockDurationText(
    duration: Duration,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
) {
    val spoken = speakClockDuration(duration)
    Text(
        text = formatClockDuration(duration),
        modifier = modifier.semantics { contentDescription = spoken },
        style = style.merge(TabularFigures),
        color = color,
    )
}
