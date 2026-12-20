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
    ): String = List(count.coerceAtLeast(0)) { index -> WORDS[index % WORDS.size] }
        .joinToString(separator = separator)
}

/**
 * The classic Lorem Ipsum passage, one word per item with its punctuation removed. Kept here
 * rather than reusing Compose's `LoremIpsum` provider because that one returns its words as one
 * string with commas and full stops, from a different passage, so neither the no-punctuation
 * rule nor [separator][LoremIpsum.words] could hold.
 */
private val WORDS: List<String> = (
    "Lorem ipsum dolor sit amet consectetur adipiscing elit sed do eiusmod tempor " +
        "incididunt ut labore et dolore magna aliqua Ut enim ad minim veniam quis nostrud " +
        "exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat Duis aute irure " +
        "dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur " +
        "Excepteur sint occaecat cupidatat non proident sunt in culpa qui officia deserunt " +
        "mollit anim id est laborum"
    ).split(" ")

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
