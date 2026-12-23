package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import dev.ridill.bareminimum.core.designsystem.preview.LoremIpsum
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme

@Composable
internal fun AppSnackbar(
    data: SnackbarData,
    modifier: Modifier = Modifier,
) {
    // Visuals that did not come from a SnackbarController have no type.
    val type = (data.visuals as? MessageSnackbarVisuals)?.type ?: SnackbarType.Default
    when (type) {
        SnackbarType.Default -> {
            Snackbar(
                snackbarData = data,
                modifier = modifier
            )
        }

        SnackbarType.Error -> {
            val contentColor = MaterialTheme.colorScheme.onErrorContainer
            Snackbar(
                snackbarData = data,
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = contentColor,
                actionColor = contentColor,
                actionContentColor = contentColor,
                dismissActionContentColor = contentColor,
            )
        }
    }
}

@Preview
@Composable
private fun AppSnackbarPreview(
    @PreviewParameter(SnackbarTypePreviewParameterProvider::class) type: SnackbarType,
) {
    BareMinimumTheme {
        AppSnackbar(data = previewData(type))
    }
}

@Preview
@Composable
private fun AppSnackbarDarkPreview(
    @PreviewParameter(SnackbarTypePreviewParameterProvider::class) type: SnackbarType,
) {
    BareMinimumTheme(darkTheme = true) {
        AppSnackbar(data = previewData(type))
    }
}

private class SnackbarTypePreviewParameterProvider : PreviewParameterProvider<SnackbarType> {
    override val values: Sequence<SnackbarType> = SnackbarType.entries.asSequence()
}

private fun previewData(type: SnackbarType): SnackbarData = object : SnackbarData {
    override val visuals = MessageSnackbarVisuals(
        message = LoremIpsum.words(),
        type = type,
        actionLabel = LoremIpsum.words(1),
        withDismissAction = true,
        duration = SnackbarDuration.Long,
    )

    override fun performAction() = Unit

    override fun dismiss() = Unit
}
