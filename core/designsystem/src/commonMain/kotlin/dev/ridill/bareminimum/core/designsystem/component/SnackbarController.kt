package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString

/**
 * Never suspends the caller, so a snackbar cannot hold up an effect collector. A new message
 * replaces this controller's current one, but queues behind another controller's on the same
 * [snackbarHostState]. Main thread only.
 */
@Stable
public class SnackbarController internal constructor(
    public val snackbarHostState: SnackbarHostState,
    private val coroutineScope: CoroutineScope,
) {
    private var snackbarJob: Job? = null

    /** [onResult] is not called when a newer message replaces this one. */
    public fun showSnackbar(
        message: StringResource,
        type: SnackbarType = SnackbarType.Default,
        actionLabel: StringResource? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = defaultDuration(hasAction = actionLabel != null),
        onResult: (SnackbarResult) -> Unit = {},
    ) {
        replaceSnackbar(onResult) {
            MessageSnackbarVisuals(
                message = getString(message),
                type = type,
                actionLabel = actionLabel?.let { getString(it) },
                withDismissAction = withDismissAction,
                duration = duration,
            )
        }
    }

    internal fun showSnackbar(
        message: String,
        type: SnackbarType = SnackbarType.Default,
        actionLabel: String? = null,
        withDismissAction: Boolean = false,
        duration: SnackbarDuration = defaultDuration(hasAction = actionLabel != null),
        onResult: (SnackbarResult) -> Unit = {},
    ) {
        replaceSnackbar(onResult) {
            MessageSnackbarVisuals(
                message = message,
                type = type,
                actionLabel = actionLabel,
                withDismissAction = withDismissAction,
                duration = duration,
            )
        }
    }

    private fun replaceSnackbar(
        onResult: (SnackbarResult) -> Unit,
        visuals: suspend () -> SnackbarVisuals,
    ) {
        // SnackbarHostState queues calls, so the old one has to be cancelled to make way.
        snackbarJob?.cancel()
        snackbarJob = coroutineScope.launch {
            onResult(snackbarHostState.showSnackbar(visuals()))
        }
    }
}

/**
 * The controller's message goes away when the calling composable leaves the screen, even in a
 * [snackbarHostState] that belongs to the app shell.
 */
@Composable
public fun rememberSnackbarController(
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
): SnackbarController {
    val coroutineScope = rememberCoroutineScope()
    return remember(snackbarHostState, coroutineScope) {
        SnackbarController(snackbarHostState, coroutineScope)
    }
}

/** Decides the colours of a snackbar message. */
public enum class SnackbarType {
    Default,
    Error,
}

internal data class MessageSnackbarVisuals(
    override val message: String,
    val type: SnackbarType,
    override val actionLabel: String?,
    override val withDismissAction: Boolean,
    override val duration: SnackbarDuration,
) : SnackbarVisuals

// Never Indefinite: with no dismiss button, the message would stay until its action is tapped.
private fun defaultDuration(hasAction: Boolean): SnackbarDuration =
    if (hasAction) SnackbarDuration.Long else SnackbarDuration.Short
