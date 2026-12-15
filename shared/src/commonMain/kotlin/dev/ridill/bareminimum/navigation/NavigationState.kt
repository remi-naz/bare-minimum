package dev.ridill.bareminimum.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer
import kotlinx.serialization.PolymorphicSerializer

/**
 * Remembers the app's navigation state: one back stack per tab plus the selected tab. It survives
 * configuration changes and process death.
 */
@Composable
internal fun rememberNavigationState(
    startRoute: NavKey = TopLevelDestination.Start.route,
    topLevelRoutes: List<NavKey> = TopLevelDestination.entries.map { it.route },
): NavigationState {
    val topLevelRoute = rememberSerializable(
        startRoute, topLevelRoutes,
        configuration = navSavedStateConfiguration,
        serializer = MutableStateSerializer(PolymorphicSerializer(NavKey::class)),
    ) {
        mutableStateOf(startRoute)
    }
    val backStacks = topLevelRoutes.associateWith { route ->
        rememberNavBackStack(navSavedStateConfiguration, route)
    }
    return remember(startRoute, topLevelRoutes) {
        NavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks,
        )
    }
}

/**
 * Navigation state: a back stack per tab and the selected tab. It does not change itself; the
 * [Navigator] changes it.
 *
 * The user always exits through the start tab ("exit through home"): the visible entries are the
 * start tab's stack, then the selected tab's stack when it is another tab.
 */
internal class NavigationState(
    val startRoute: NavKey,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    /** The selected tab. */
    var topLevelRoute: NavKey by topLevelRoute

    /** The tabs whose entries are shown, start tab first. Other tabs keep their state. */
    val topLevelRoutesInUse: List<NavKey>
        get() = if (topLevelRoute == startRoute) listOf(startRoute) else listOf(startRoute, topLevelRoute)

    /**
     * Whether the app shows its navigation bar or rail: only while the selected tab's root is the
     * full-size screen on display. A pushed screen is full screen and hides it. A screen that
     * [isDialog] says opens as a dialog leaves the screen under it in place, so it does not count.
     */
    fun showsNavigation(isDialog: (NavKey) -> Boolean): Boolean =
        backStacks.getValue(topLevelRoute).lastOrNull { !isDialog(it) } == topLevelRoute

    /**
     * Turns the back stacks into decorated entries for `NavDisplay`. Each stack gets its own
     * saveable-state and ViewModel-store decorators, so a tab keeps its state while hidden.
     */
    @Composable
    fun toDecoratedEntries(
        entryProvider: (NavKey) -> NavEntry<NavKey>,
    ): List<NavEntry<NavKey>> {
        val decoratedEntries = backStacks.mapValues { (_, stack) ->
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider,
            )
        }
        return topLevelRoutesInUse.flatMap { decoratedEntries[it].orEmpty() }
    }
}
