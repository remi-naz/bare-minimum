package dev.ridill.bareminimum.core.designsystem.component

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.VibrantTimePickerDialog
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import dev.ridill.bareminimum.core.designsystem.generated.resources.Res
import dev.ridill.bareminimum.core.designsystem.generated.resources.time_picker_cancel
import dev.ridill.bareminimum.core.designsystem.generated.resources.time_picker_ok
import dev.ridill.bareminimum.core.designsystem.preview.BooleanPreviewParameterProvider
import dev.ridill.bareminimum.core.designsystem.theme.BareMinimumTheme
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * A time picker dialog that starts at [initialTime]. The user picks on a clock or switches to typing
 * the time. It follows the system's 12- or 24-hour clock unless the caller sets [is24Hour].
 * [onConfirm] gets the time in whole minutes; the caller closes the dialog.
 */
@Composable
public fun AppTimePicker(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    is24Hour: Boolean = is24HourClock(),
) {
    val state = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = is24Hour,
    )
    var isTyping by rememberSaveable { mutableStateOf(false) }
    // The clock doesn't fit a short window, such as a small phone in landscape, so only typing is
    // offered there.
    val isClockAvailable = LocalWindowInfo.current.containerDpSize.height > MinWindowHeightForClock
    val isClockShown = isClockAvailable && !isTyping

    VibrantTimePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { onConfirm(LocalTime(state.hour, state.minute)) },
                // A typed hour like 27 stays invalid in the state after switching to the clock, which
                // shows, and confirms, the last valid time.
                enabled = isClockShown || state.isInputValid,
            ) {
                Text(stringResource(Res.string.time_picker_ok))
            }
        },
        modifier = modifier,
        modeToggleButton = {
            if (isClockAvailable) {
                TimePickerDialogDefaults.DisplayModeToggle(
                    onDisplayModeChange = { isTyping = !isTyping },
                    displayMode = if (isTyping) TimePickerDisplayMode.Input else TimePickerDisplayMode.Picker,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.time_picker_cancel))
            }
        },
    ) {
        if (isClockShown) {
            TimePicker(
                state = state,
                shapes = TimePickerDefaults.shapes()
            )
        } else {
            TimeInput(
                state = state,
                shapes = TimePickerDefaults.shapes()
            )
        }
    }
}

private val MinWindowHeightForClock = 400.dp

@PreviewLightDark
@Composable
private fun AppTimePickerPreview(
    @PreviewParameter(BooleanPreviewParameterProvider::class) is24Hour: Boolean,
) {
    BareMinimumTheme {
        AppTimePicker(
            initialTime = LocalTime(17, 30),
            onConfirm = {},
            onDismiss = {},
            is24Hour = is24Hour,
        )
    }
}
