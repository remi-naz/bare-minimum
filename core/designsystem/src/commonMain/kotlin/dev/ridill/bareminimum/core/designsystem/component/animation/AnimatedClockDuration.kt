package dev.ridill.bareminimum.core.designsystem.component.animation

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.component.speakClockDuration
import dev.ridill.bareminimum.core.designsystem.component.toClockParts
import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.duration_clock
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * A duration as `05h:48m:12s` where each digit spins as it changes ([AnimatedCounter]): the text of
 * `ClockDurationText`, for a clock that ticks. Hours, minutes and seconds always have two digits;
 * hours past 99 add a digit. Read out in words like `ClockDurationText`, once, not on every tick.
 * With [scalesToFit], a clock wider than the space it is given is drawn smaller to fit, so it stays
 * on one line.
 */
@Composable
public fun AnimatedClockDuration(
    duration: Duration,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    /** The letters between the digits (`h:`, `m:`, `s`); by default as the digits. */
    unitStyle: TextStyle = style,
    unitColor: Color = color,
    scalesToFit: Boolean = false,
) {
    val spoken = speakClockDuration(duration)
    val parts = duration.toClockParts()
    val pieces = clockPieces(stringResource(Res.string.duration_clock, HOURS_MARK, MINUTES_MARK, SECONDS_MARK))
    Row(
        modifier = modifier
            .clearAndSetSemantics { contentDescription = spoken }
            .then(if (scalesToFit) Modifier.scaleDownToFitWidth() else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        pieces.forEach { piece ->
            when (piece) {
                is ClockPiece.Literal -> {
                    Text(text = piece.text, style = unitStyle.merge(TabularFigures), color = unitColor, softWrap = false)
                }

                ClockPiece.Hours -> {
                    AnimatedCounter(parts.hours, style = style, color = color, minDigits = 2)
                }

                ClockPiece.Minutes -> {
                    AnimatedCounter(parts.minutes, style = style, color = color, minDigits = 2)
                }

                ClockPiece.Seconds -> {
                    AnimatedCounter(parts.seconds, style = style, color = color, minDigits = 2)
                }
            }
        }
    }
}

/**
 * Measures the content at full size, and when it is wider than the width it is given, draws it
 * scaled down to that width with its height following (A11Y-TODAY-010).
 */
private fun Modifier.scaleDownToFitWidth(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(maxWidth = Constraints.Infinity))
    val availableWidth = constraints.maxWidth
    // An unbounded width has nothing to fit into.
    val scale = if (availableWidth != Constraints.Infinity && placeable.width > availableWidth) {
        availableWidth.toFloat() / placeable.width
    } else {
        1f
    }
    layout(
        width = (placeable.width * scale).roundToInt(),
        height = (placeable.height * scale).roundToInt(),
    ) {
        placeable.placeWithLayer(0, 0) {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0f, 0f)
        }
    }
}

// Private-use characters that cannot appear in a translation, to find where each part goes in the
// translated format, so the separators ("h:", "m:", "s") stay in the string resource.
private const val HOURS_MARK = "\uE000"
private const val MINUTES_MARK = "\uE001"
private const val SECONDS_MARK = "\uE002"

/** One piece of the clock format, left to right: fixed text or the place of a part. */
internal sealed interface ClockPiece {
    data class Literal(val text: String) : ClockPiece
    data object Hours : ClockPiece
    data object Minutes : ClockPiece
    data object Seconds : ClockPiece
}

/** Splits a clock format filled with the part marks into text and parts, in the order it has them. */
internal fun clockPieces(formatted: String): List<ClockPiece> = buildList {
    val literal = StringBuilder()
    fun flushLiteral() {
        if (literal.isNotEmpty()) add(ClockPiece.Literal(literal.toString()))
        literal.clear()
    }
    formatted.forEach { char ->
        val part = when (char.toString()) {
            HOURS_MARK -> ClockPiece.Hours
            MINUTES_MARK -> ClockPiece.Minutes
            SECONDS_MARK -> ClockPiece.Seconds
            else -> null
        }
        if (part == null) {
            literal.append(char)
        } else {
            flushLiteral()
            add(part)
        }
    }
    flushLiteral()
}

@Composable
private fun TickingClock() {
    var duration by remember { mutableStateOf(5.hours + 59.minutes + 55.seconds) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1.seconds)
            duration += 1.seconds
        }
    }
    AnimatedClockDuration(
        duration = duration,
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@PreviewLightDark
@Composable
private fun AnimatedClockDurationPreview() {
    BareMinimumTheme { TickingClock() }
}

@PreviewLightDark
@Composable
private fun AnimatedClockDurationPaddedPreview() {
    BareMinimumTheme {
        AnimatedClockDuration(
            duration = 5.hours + 8.minutes + 2.seconds,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@PreviewLightDark
@Composable
private fun AnimatedClockDurationLongPreview() {
    BareMinimumTheme {
        AnimatedClockDuration(
            duration = 105.hours + 48.minutes + 12.seconds,
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
