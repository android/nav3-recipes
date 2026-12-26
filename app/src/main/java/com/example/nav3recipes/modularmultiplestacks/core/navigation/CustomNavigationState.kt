package com.example.nav3recipes.modularmultiplestacks.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator

/**
 * Create a navigation state that persists config changes and process death.
 *
 * Every key must be `@Serializable`, as required by [rememberNavBackStack].
 *
 * @param startKey the top level key the user exits the app through.
 * @param topLevelKeys all top level keys. Must contain [startKey].
 */
@Composable
fun rememberCustomNavigationState(
    startKey: NavKey,
    topLevelKeys: Set<NavKey>,
): CustomNavigationState {
    val topLevelStack = rememberNavBackStack(startKey)
    val subStacks = topLevelKeys.associateWith { key -> rememberNavBackStack(key) }

    return remember(startKey, topLevelKeys) {
        CustomNavigationState(
            startKey = startKey,
            topLevelStack = topLevelStack,
            subStacks = subStacks,
        )
    }
}

/**
 * State holder for navigation state. This class does not modify its own state; use [CustomNavigator]
 * for that.
 *
 * @param startKey the starting navigation key. The user will exit the app through this key.
 * @param topLevelStack the top level back stack. It holds only top level keys.
 * @param subStacks the back stacks for each top level key.
 */
class CustomNavigationState(
    val startKey: NavKey,
    val topLevelStack: NavBackStack<NavKey>,
    val subStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    val currentTopLevelKey: NavKey by derivedStateOf { topLevelStack.last() }

    val topLevelKeys: Set<NavKey>
        get() = subStacks.keys

    internal val currentSubStack: NavBackStack<NavKey>
        get() = subStacks[currentTopLevelKey]
            ?: error("Sub stack for $currentTopLevelKey does not exist")

    internal val currentKey: NavKey by derivedStateOf { currentSubStack.last() }
}

/**
 * Convert CustomNavigationState into decorated NavEntries for a single `NavDisplay`.
 *
 * Every stack resolves its keys with the same [entryProvider], which is why any feature can push
 * any other feature's key onto the current tab.
 */
@Composable
fun CustomNavigationState.toEntries(
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): List<NavEntry<NavKey>> {
    val decoratedEntries = subStacks.mapValues { (topLevelKey, stack) ->
        // key() gives each stack its own ViewModelStores, so the same content key on two tabs
        // never shares ViewModels.
        key(topLevelKey) {
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                    // Like rememberViewModelStoreNavEntryDecorator(), plus parent sharing.
                    rememberCustomSharedViewModelStoreNavEntryDecorator<NavKey>(),
                ),
                entryProvider = entryProvider,
            )
        }
    }

    return topLevelStack.flatMap { decoratedEntries[it].orEmpty() }
}
