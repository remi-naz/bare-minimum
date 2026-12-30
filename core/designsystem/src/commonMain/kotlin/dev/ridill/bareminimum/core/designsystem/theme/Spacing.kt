package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing scale for padding, gaps and arrangements, read as `MaterialTheme.spacing`.
 *
 * Every step sits on a 4 dp grid. The names follow the M3 Expressive shape scale, so an
 * `Increased` step sits between two base steps.
 * - [extraSmall] 4: icon to its label, a value to its unit, the tightest gaps.
 * - [small] 8: items inside one group (chips in a row, a title and its subtitle).
 * - [smallIncreased] 12: list cards in a column, padding inside small cards and inputs.
 * - [medium] 16: the default content padding and the gap between sections (the design's
 *   "vertical gap between blocks").
 * - [mediumIncreased] 20: horizontal screen padding (the design's "screen padding").
 * - [large] 24: padding inside hero cards and dialogs, a gap between unrelated groups.
 * - [extraLarge] 32: space around a hero value such as the big timer.
 * - [extraExtraLarge] 48: space above and below empty and first-launch states.
 *
 * [screenPadding], [screenVerticalPadding] and [sectionGap] name the values the screens use
 * most, so a screen says what it means rather than which step it picked.
 */
@Immutable
public data class Spacing(
    val extraSmall: Dp,
    val small: Dp,
    val smallIncreased: Dp,
    val medium: Dp,
    val mediumIncreased: Dp,
    val large: Dp,
    val extraLarge: Dp,
    val extraExtraLarge: Dp,
) {
    /** Horizontal padding between a screen's edge and its content. */
    val screenPadding: Dp get() = mediumIncreased

    /** Vertical padding above and below a screen's content, inside its scroll container. */
    val screenVerticalPadding: Dp get() = small

    /** Vertical gap between the sections or blocks of a screen. */
    val sectionGap: Dp get() = medium
}

internal val BareMinimumSpacing = Spacing(
    extraSmall = 4.dp,
    small = 8.dp,
    smallIncreased = 12.dp,
    medium = 16.dp,
    mediumIncreased = 20.dp,
    large = 24.dp,
    extraLarge = 32.dp,
    extraExtraLarge = 48.dp,
)

internal val LocalSpacing = staticCompositionLocalOf { BareMinimumSpacing }
