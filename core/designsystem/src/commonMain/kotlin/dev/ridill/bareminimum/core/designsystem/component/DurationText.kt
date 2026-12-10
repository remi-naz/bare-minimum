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
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours_minutes
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_hours_spoken
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_minutes
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_minutes_spoken
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_spoken_hours_minutes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration

/** Tabular figures, so ticking numbers do not shift sideways. */
val TabularFigures: TextStyle = TextStyle(fontFeatureSettings = "tnum")

/** Whole hours and minutes, rounded down. Negative durations count as zero. */
private fun Duration.hoursAndMinutes(): Pair<Long, Long> {
    val minutes = coerceAtLeast(Duration.ZERO).inWholeMinutes
    return minutes / 60 to minutes % 60
}

/** `5h 48m`, `8h` or `35m`. */
@Composable
fun formatDuration(duration: Duration): String {
    val (hours, minutes) = duration.hoursAndMinutes()
    return when {
        hours > 0 && minutes > 0 -> stringResource(Res.string.duration_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(Res.string.duration_hours, hours)
        else -> stringResource(Res.string.duration_minutes, minutes)
    }
}

/** The spoken form for screen readers: "5 hours 48 minutes", "8 hours", "35 minutes". */
@Composable
fun speakDuration(duration: Duration): String {
    val (hours, minutes) = duration.hoursAndMinutes()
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
fun DurationText(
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
