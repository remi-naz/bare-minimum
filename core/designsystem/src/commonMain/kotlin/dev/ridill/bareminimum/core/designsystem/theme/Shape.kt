package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * Corner radii from the prototype (docs/design/README.md, "Shape and spacing"), placed on the
 * M3 shape scale so components pick them up by default:
 * - extraSmall 10: text inputs.
 * - small 12: chips and the segmented control (M3 chips use small).
 * - medium 18: stat cards and inner input groups (M3 cards use medium).
 * - large 22: list cards.
 * - extraLarge 28: hero and summary cards, bottom sheet tops (the prototype's sheet is 30).
 * Buttons and pills stay fully round, which M3 Expressive buttons already are.
 */
internal val BareMinimumShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    largeIncreased = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
    extraLargeIncreased = RoundedCornerShape(32.dp),
    extraExtraLarge = RoundedCornerShape(48.dp),
)
