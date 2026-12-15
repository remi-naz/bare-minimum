package dev.ridill.bareminimum.navigation

import androidx.navigation3.runtime.NavKey

/** Handles navigation events by changing the [NavigationState]. */
internal class Navigator(private val state: NavigationState) {

    /** Selects a tab when [route] is a tab, otherwise pushes [route] onto the selected tab's stack. */
    fun navigate(route: NavKey) {
        if (route in state.backStacks.keys) {
            state.topLevelRoute = route
        } else {
            state.backStacks.getValue(state.topLevelRoute).add(route)
        }
    }

    /**
     * Pops the selected tab's stack. At the root of a tab other than the start tab, goes back to
     * the start tab. At the root of the start tab, `NavDisplay` lets the system handle back.
     */
    fun goBack() {
        val stack = state.backStacks.getValue(state.topLevelRoute)
        if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        } else if (state.topLevelRoute != state.startRoute) {
            state.topLevelRoute = state.startRoute
        }
    }
}
