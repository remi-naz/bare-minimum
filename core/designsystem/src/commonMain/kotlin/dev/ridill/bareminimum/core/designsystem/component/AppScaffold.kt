package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FabPosition
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme

/**
 * Use instead of Material's [Scaffold]: [snackbarController]'s messages show in an
 * [AppSnackbarHost]. While [fullScreenLoading] is true, a loading indicator replaces [content], and
 * the [bottomBar] and [floatingActionButton] are hidden.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
public fun AppScaffold(
    modifier: Modifier = Modifier,
    fullScreenLoading: Boolean = false,
    snackbarController: SnackbarController = rememberSnackbarController(),
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = { AppSnackbarHost(snackbarController.snackbarHostState) },
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    containerColor: Color = MaterialTheme.colorScheme.background,
    contentColor: Color = contentColorFor(containerColor),
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = modifier,
        topBar = topBar,
        bottomBar = { if (!fullScreenLoading) bottomBar() },
        snackbarHost = snackbarHost,
        floatingActionButton = { if (!fullScreenLoading) floatingActionButton() },
        floatingActionButtonPosition = floatingActionButtonPosition,
        containerColor = containerColor,
        contentColor = contentColor,
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        Crossfade(
            targetState = fullScreenLoading,
            animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
            label = "FullScreenLoading",
        ) { isLoading ->
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator()
                }
            } else {
                content(padding)
            }
        }
    }
}

@Preview
@Composable
private fun AppScaffoldLoadingPreview() {
    BareMinimumTheme {
        AppScaffold(fullScreenLoading = true) {
            Box(modifier = Modifier.fillMaxSize())
        }
    }
}
