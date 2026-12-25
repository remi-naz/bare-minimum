package dev.ridill.bareminimum.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import dev.ridill.bareminimum.core.designsystem.component.AppSnackbarHost
import dev.ridill.bareminimum.core.designsystem.component.rememberSnackbarController
import dev.ridill.bareminimum.feature.calendar.impl.navigation.calendarEntries
import dev.ridill.bareminimum.feature.entry.api.EntryEditorRoute
import dev.ridill.bareminimum.feature.entry.impl.navigation.entryEditorEntries
import dev.ridill.bareminimum.feature.entry.impl.undo.DeletedEntryUndo
import dev.ridill.bareminimum.feature.settings.api.ScheduleRoute
import dev.ridill.bareminimum.feature.settings.impl.navigation.settingsEntries
import dev.ridill.bareminimum.feature.timer.impl.navigation.timerEntries
import dev.ridill.bareminimum.feature.timesheet.impl.navigation.timesheetEntries
import dev.ridill.bareminimum.navigation.Navigator
import dev.ridill.bareminimum.navigation.TopLevelDestination
import dev.ridill.bareminimum.navigation.rememberNavigationState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The app shell: the M3 Expressive adaptive navigation (a short bottom bar on phones, a wide
 * navigation rail on wider windows, chosen from the window size class)
 * around a `NavDisplay` that shows the selected tab's back stack. The bar or rail shows only on the
 * four tab screens; it slides away while a screen pushed on a tab (the schedule editor, the entry
 * editor) is open, so that screen is full screen. The entry editor opens on top of the selected
 * tab, full screen on phones and as a dialog on wide windows, where the bar stays. App-wide snackbars
 * (Undo after deleting an entry in the editor or with a swipe on Timesheet) show at the bottom of
 * the content.
 */
@Composable
internal fun BareMinimumApp(modifier: Modifier = Modifier) {
    val navigationState = rememberNavigationState()
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val snackbarController = rememberSnackbarController()
    val isWide = currentWindowAdaptiveInfo().windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val showsNavigation = navigationState.showsNavigation(
        isDialog = { isWide && it is EntryEditorRoute },
    )
    val navigationSuiteState = rememberNavigationSuiteScaffoldState(
        initialValue = if (showsNavigation) {
            NavigationSuiteScaffoldValue.Visible
        } else {
            NavigationSuiteScaffoldValue.Hidden
        },
    )
    LaunchedEffect(showsNavigation) {
        if (showsNavigation) navigationSuiteState.show() else navigationSuiteState.hide()
    }

    val entryProvider = entryProvider {
        timerEntries(
            snackbarHostState = snackbarController.snackbarHostState,
            onOpenEntry = { navigator.navigate(EntryEditorRoute(entryId = it)) },
            onAddEntry = { navigator.navigate(EntryEditorRoute()) },
        )
        timesheetEntries(
            snackbarHostState = snackbarController.snackbarHostState,
            onOpenEntry = { navigator.navigate(EntryEditorRoute(entryId = it)) },
            onAddEntry = { navigator.navigate(EntryEditorRoute(date = it.toString())) },
        )
        calendarEntries()
        settingsEntries(
            onOpenSchedule = { navigator.navigate(ScheduleRoute) },
            onBack = navigator::goBack,
        )
        entryEditorEntries(showAsDialog = isWide, onClose = navigator::goBack)
    }

    DeletedEntryUndo(snackbarController)

    NavigationSuiteScaffold(
        modifier = modifier,
        state = navigationSuiteState,
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                NavigationSuiteItem(
                    selected = destination.route == navigationState.topLevelRoute,
                    onClick = { navigator.navigate(destination.route) },
                    icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                    label = { Text(stringResource(destination.label)) },
                )
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavDisplay(
                entries = navigationState.toDecoratedEntries(entryProvider),
                onBack = navigator::goBack,
                sceneStrategies = remember {
                    listOf(DialogSceneStrategy<NavKey>(), SinglePaneSceneStrategy())
                },
            )
            AppSnackbarHost(
                hostState = snackbarController.snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
