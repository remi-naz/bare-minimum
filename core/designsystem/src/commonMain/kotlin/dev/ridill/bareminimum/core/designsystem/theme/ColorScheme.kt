package dev.ridill.bareminimum.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Material 3 colour roles for BareMinimum.
 *
 * Light values come from the design prototype (docs/design/README.md, "Design tokens").
 * Dark values are derived from the same hues; no dark theme is designed yet.
 *
 * How the prototype maps onto roles:
 * - primary (green): accent, links, Save, Clocked in, target met. primaryContainer: Clocked-in
 *   pill, Resume, Export, selected working-day chips.
 * - secondary (ink): the prototype's main filled buttons (Clock in, Clock out) are near-black,
 *   so secondary carries ink and secondaryContainer the neutral segmented-control track.
 * - tertiary (amber): On break. tertiaryContainer: Pause button and On-break pill.
 * - background and surface: the warm off-white screen. Cards and sheets are white, so both
 *   surfaceContainerLowest and surfaceContainerLow are white (sheets and elevated cards use Low).
 *   surfaceContainer is the tab bar colour; High is the progress track; Highest the segmented track.
 * - outlineVariant: the prototype's hairline borders and dividers. outline is darkened from the
 *   prototype's chevron grey so field borders reach 3:1.
 * - scrim: ink; bottom sheets apply their own 32 % alpha, as in the prototype.
 *
 * Day-off colours live in [ExtendedColors].
 */

internal val LightColors: ColorScheme =
    lightColorScheme(
        primary = Color(0xFF1F7A55),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDCEFE5),
        onPrimaryContainer = Color(0xFF165C40),
        inversePrimary = Color(0xFF7FD3A8),
        secondary = Color(0xFF16181D),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFE8E6E0),
        onSecondaryContainer = Color(0xFF16181D),
        tertiary = Color(0xFFB4690E),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFF7EBDA),
        onTertiaryContainer = Color(0xFF8A4F06),
        background = Color(0xFFF4F3EF),
        onBackground = Color(0xFF16181D),
        surface = Color(0xFFF4F3EF),
        onSurface = Color(0xFF16181D),
        surfaceVariant = Color(0xFFE8E6E0),
        onSurfaceVariant = Color(0xFF6B6E76),
        surfaceTint = Color(0xFF1F7A55),
        inverseSurface = Color(0xFF2B2D33),
        inverseOnSurface = Color(0xFFF4F3EF),
        error = Color(0xFFB42318),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFCEBEA),
        onErrorContainer = Color(0xFFB42318),
        outline = Color(0xFF898C93),
        outlineVariant = Color(0xFFE6E4DE),
        scrim = Color(0xFF16181D),
        surfaceBright = Color(0xFFF7F6F2),
        surfaceContainer = Color(0xFFFAF9F6),
        surfaceContainerHigh = Color(0xFFEEEDE8),
        surfaceContainerHighest = Color(0xFFE8E6E0),
        surfaceContainerLow = Color(0xFFFFFFFF),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFE9E7E1),
        primaryFixed = Color(0xFFDCEFE5),
        primaryFixedDim = Color(0xFFB5DDC8),
        onPrimaryFixed = Color(0xFF0A3524),
        onPrimaryFixedVariant = Color(0xFF165C40),
        secondaryFixed = Color(0xFFE8E6E0),
        secondaryFixedDim = Color(0xFFD5D3CC),
        onSecondaryFixed = Color(0xFF16181D),
        onSecondaryFixedVariant = Color(0xFF4A4D55),
        tertiaryFixed = Color(0xFFF7EBDA),
        tertiaryFixedDim = Color(0xFFEDD2AC),
        onTertiaryFixed = Color(0xFF452700),
        onTertiaryFixedVariant = Color(0xFF8A4F06),
    )

internal val DarkColors: ColorScheme =
    darkColorScheme(
        primary = Color(0xFF7FD3A8),
        onPrimary = Color(0xFF003921),
        primaryContainer = Color(0xFF165C40),
        onPrimaryContainer = Color(0xFFDCEFE5),
        inversePrimary = Color(0xFF1A6F4D),
        secondary = Color(0xFFECEBE6),
        onSecondary = Color(0xFF16181D),
        secondaryContainer = Color(0xFF35363C),
        onSecondaryContainer = Color(0xFFECEBE6),
        tertiary = Color(0xFFF2B66E),
        onTertiary = Color(0xFF472700),
        tertiaryContainer = Color(0xFF6E3F05),
        onTertiaryContainer = Color(0xFFF7EBDA),
        background = Color(0xFF111215),
        onBackground = Color(0xFFECEBE6),
        surface = Color(0xFF111215),
        onSurface = Color(0xFFECEBE6),
        surfaceVariant = Color(0xFF35363C),
        onSurfaceVariant = Color(0xFFA8AAB1),
        surfaceTint = Color(0xFF7FD3A8),
        inverseSurface = Color(0xFFECEBE6),
        inverseOnSurface = Color(0xFF16181D),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF8C1D14),
        onErrorContainer = Color(0xFFFCEBEA),
        outline = Color(0xFF85878E),
        outlineVariant = Color(0xFF3A3B41),
        scrim = Color(0xFF000000),
        surfaceBright = Color(0xFF38393F),
        surfaceContainer = Color(0xFF202125),
        surfaceContainerHigh = Color(0xFF2A2B30),
        surfaceContainerHighest = Color(0xFF35363C),
        surfaceContainerLow = Color(0xFF1C1D21),
        surfaceContainerLowest = Color(0xFF0C0D10),
        surfaceDim = Color(0xFF111215),
        primaryFixed = Color(0xFFDCEFE5),
        primaryFixedDim = Color(0xFFB5DDC8),
        onPrimaryFixed = Color(0xFF0A3524),
        onPrimaryFixedVariant = Color(0xFF165C40),
        secondaryFixed = Color(0xFFE8E6E0),
        secondaryFixedDim = Color(0xFFD5D3CC),
        onSecondaryFixed = Color(0xFF16181D),
        onSecondaryFixedVariant = Color(0xFF4A4D55),
        tertiaryFixed = Color(0xFFF7EBDA),
        tertiaryFixedDim = Color(0xFFEDD2AC),
        onTertiaryFixed = Color(0xFF452700),
        onTertiaryFixedVariant = Color(0xFF8A4F06),
    )
