package com.example.nav3recipes.modularmultiplestacks.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/**
 * Each feature's `impl` package contributes one of these into a Hilt multibinding set. The
 * activity installs all of them into a single `entryProvider`, so a key from any feature can be
 * resolved on any tab's back stack.
 *
 * The [CustomNavigator] is passed in rather than injected because it is created in composition, next to
 * the back stacks it drives (see [rememberCustomNavigationState]).
 */
typealias CustomEntryProviderInstaller = EntryProviderScope<NavKey>.(navigator: CustomNavigator) -> Unit

/**
 * A navigation bar item, contributed by the feature that owns [key].
 *
 * @param order position in the navigation bar, lowest first.
 */
data class CustomTopLevelDestination(
    val key: NavKey,
    val label: String,
    val icon: ImageVector,
    val order: Int,
)
