package dev.ridill.bareminimum.core.designsystem.preview

import androidx.compose.ui.tooling.preview.PreviewParameterProvider

/**
 * Placeholder text for Compose previews, shorter to write than Compose's `LoremIpsum`
 * preview parameter provider.
 *
 * ```
 * Text(LoremIpsum.words())  // "Lorem ipsum dolor sit amet"
 * Text(LoremIpsum.words(3)) // "Lorem ipsum dolor"
 * ```
 *
 * For previews only: screens show text from string resources (DEV-32).
 */
public object LoremIpsum {

    /**
     * The first [count] words of the Lorem Ipsum text, without punctuation, separated by
     * single spaces. Five words by default. The text starts again from "Lorem" when [count]
     * is longer than it; zero or fewer gives an empty string.
     */
    public fun words(
        count: Int = 5,
        separator: CharSequence = " "
    ): String =
        if (count <= 0) "" else androidx.compose.ui.tooling.preview.datasource.LoremIpsum(count)
            .values
            .joinToString(separator = separator)
}

/**
 * Runs a preview once with `false` and once with `true`:
 *
 * ```
 * @Preview
 * @Composable
 * private fun XPreview(@PreviewParameter(BooleanPreviewParameterProvider::class) checked: Boolean) { ... }
 * ```
 */
public class BooleanPreviewParameterProvider : PreviewParameterProvider<Boolean> {
    override val values: Sequence<Boolean> = sequenceOf(false, true)
}
