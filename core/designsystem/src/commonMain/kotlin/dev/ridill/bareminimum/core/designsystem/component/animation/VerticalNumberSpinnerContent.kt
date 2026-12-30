package dev.ridill.bareminimum.core.designsystem.component.animation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import dev.ridill.bareminimum.core.designsystem.component.TabularFigures
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * Spins to a new [number] like a counter: a higher one pushes the old one up, a lower one pushes it
 * down. Takes any value with an order, such as an `Int` or a `Duration`. [content] must show the
 * value it is given, not [number], because the old and the new value are both on screen while they
 * move. [label] names the animation in Android Studio's animation preview.
 *
 * [slideSpec] moves the digits, [sizeSpec] changes the size when the new content is bigger or smaller,
 * and [fadeSpec] fades them. They default to the theme's motion scheme, which a caller overrides to
 * speed up or slow down one spinner, such as a counter that ticks every second.
 */
@Composable
public fun <T : Comparable<T>> VerticalNumberSpinnerContent(
    number: T,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    label: String = "VerticalNumberSpinnerContent",
    slideSpec: FiniteAnimationSpec<IntOffset> = MaterialTheme.motionScheme.defaultSpatialSpec(),
    sizeSpec: FiniteAnimationSpec<IntSize> = MaterialTheme.motionScheme.defaultSpatialSpec(),
    fadeSpec: FiniteAnimationSpec<Float> = MaterialTheme.motionScheme.defaultEffectsSpec(),
    content: @Composable AnimatedVisibilityScope.(targetState: T) -> Unit,
) {
    AnimatedContent(
        targetState = number,
        transitionSpec = {
            val direction = spinDirection(from = initialState, to = targetState)
            val enter = slideInVertically(slideSpec) { height -> direction * height } + fadeIn(fadeSpec)
            val exit = slideOutVertically(slideSpec) { height -> -direction * height } + fadeOut(fadeSpec)
            // Clipping would cut the numbers off at the edges while they slide past them.
            enter togetherWith exit using SizeTransform(clip = false) { _, _ -> sizeSpec }
        },
        modifier = modifier,
        contentAlignment = contentAlignment,
        label = label,
        content = content,
    )
}

/** `1` when the new value comes in from below (it is higher), `-1` when it comes in from above. */
internal fun <T : Comparable<T>> spinDirection(from: T, to: T): Int = if (to > from) 1 else -1

@Composable
private fun CountingSpinner() {
    var number by remember { mutableIntStateOf(8) }
    LaunchedEffect(Unit) {
        // Crosses 9 to 10 in both directions, so the preview also shows the width changing.
        while (true) {
            repeat(3) {
                delay(1.seconds)
                number++
            }
            repeat(3) {
                delay(1.seconds)
                number--
            }
        }
    }
    VerticalNumberSpinnerContent(number = number) { value ->
        Text(
            text = value.toString(),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.displayLarge.merge(TabularFigures),
        )
    }
}

@PreviewLightDark
@Composable
private fun VerticalNumberSpinnerContentPreview() {
    BareMinimumTheme { CountingSpinner() }
}
