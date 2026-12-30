package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * Corner radii placed on the M3 shape scale so components pick them up by default. They start
 * from the prototype (docs/design/README.md, "Shape and spacing") and sit one small step (2 dp)
 * rounder, decided 2026-12-11:
 * - extraSmall 12: text inputs, the chart's day bars.
 * - small 14: chips and the segmented control (M3 chips use small).
 * - medium 20: stat cards and inner input groups (M3 cards use medium).
 * - large 24: list cards.
 * - extraLarge 30: hero and summary cards, dialogs, bottom sheet tops.
 * Buttons and pills stay fully round ([pill]), which M3 Expressive buttons already are.
 */
internal val BareMinimumShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    largeIncreased = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp),
    extraLargeIncreased = RoundedCornerShape(34.dp),
    extraExtraLarge = RoundedCornerShape(50.dp),
)

/** Fully round ends: status pills, dots and the progress meter. Read it as `MaterialTheme.shapes.pill`. */
@Suppress("UnusedReceiverParameter")
public val Shapes.pill: CornerBasedShape
    get() = CircleShape
