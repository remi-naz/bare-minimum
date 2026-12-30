package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Use instead of Material's [SnackbarHost], which ignores a message's [SnackbarType]. */
@Composable
public fun AppSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        hostState = hostState,
        modifier = modifier,
        snackbar = { data -> AppSnackbar(data) }
    )
}
