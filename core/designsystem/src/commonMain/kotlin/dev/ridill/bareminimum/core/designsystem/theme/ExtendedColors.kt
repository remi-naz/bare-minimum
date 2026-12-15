package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** A colour and its container, with the content colours to put on each. */
@Immutable
internal data class ColorFamily(
    val color: Color,
    val onColor: Color,
    val container: Color,
    val onContainer: Color,
)

/**
 * Colours that have no Material 3 role: the day-off types from the Calendar design.
 *
 * Status colours map to standard roles instead: Clocked in uses primary / primaryContainer,
 * On break uses tertiary / tertiaryContainer, Clocked out uses surfaceContainerHigh with
 * onSurfaceVariant.
 */
@Immutable
internal data class ExtendedColors(
    val publicHoliday: ColorFamily,
    val vacation: ColorFamily,
    val sickLeave: ColorFamily,
    val personalDay: ColorFamily,
)

internal val LightExtendedColors = ExtendedColors(
    publicHoliday = ColorFamily(
        color = Color(0xFF2F5BD3),
        onColor = Color(0xFFFFFFFF),
        container = Color(0xFFE3EAFB),
        onContainer = Color(0xFF2F5BD3),
    ),
    vacation = ColorFamily(
        color = Color(0xFF0B7A75),
        onColor = Color(0xFFFFFFFF),
        container = Color(0xFFDAF0EE),
        // Slightly darker than the prototype's 0B7A75 so text on the tint reaches 4.5:1.
        onContainer = Color(0xFF096A66),
    ),
    sickLeave = ColorFamily(
        color = Color(0xFFC2410C),
        onColor = Color(0xFFFFFFFF),
        container = Color(0xFFFBE6DA),
        // Slightly darker than the prototype's C2410C so text on the tint reaches 4.5:1.
        onContainer = Color(0xFFA9380A),
    ),
    personalDay = ColorFamily(
        color = Color(0xFF7C4DCC),
        onColor = Color(0xFFFFFFFF),
        container = Color(0xFFEDE5FA),
        onContainer = Color(0xFF7C4DCC),
    ),
)

internal val DarkExtendedColors = ExtendedColors(
    publicHoliday = ColorFamily(
        color = Color(0xFFA9BEFA),
        onColor = Color(0xFF0F2A78),
        container = Color(0xFF24418F),
        onContainer = Color(0xFFE3EAFB),
    ),
    vacation = ColorFamily(
        color = Color(0xFF6FD3CB),
        onColor = Color(0xFF00403D),
        container = Color(0xFF0B5552),
        onContainer = Color(0xFFDAF0EE),
    ),
    sickLeave = ColorFamily(
        color = Color(0xFFFFA67E),
        onColor = Color(0xFF5A1C00),
        container = Color(0xFF7E2E0A),
        onContainer = Color(0xFFFBE6DA),
    ),
    personalDay = ColorFamily(
        color = Color(0xFFCBB2F6),
        onColor = Color(0xFF3A1C70),
        container = Color(0xFF553394),
        onContainer = Color(0xFFEDE5FA),
    ),
)

internal val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }
