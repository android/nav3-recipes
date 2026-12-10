# Nav UI with Scene Decorators Recipe

This recipe demonstrates how to add UI elements such as navigation bars or rails that you'd like to display at the scene level rather than the nav entry level. To do this, it uses the scene decorator API.

## How it works

### The `ResponsiveNavigationScene` class

The `ResponsiveNavigationScene` class is the core of this recipe. It takes in a `Scene`, the current window size class, a `SharedTransitionScope`, composables for a nav bar and nav rail, and a `NavSlotSizeCache` for each slot. If the window width size class is medium or greater, it renders the nav rail on the start edge of the screen with the content on the end edge. Otherwise, it renders the nav bar on the bottom edge of the screen with the content above it.

#### Rendering shared UI elements only once

During transitions and predictive back gestures between scenes, both scenes are composed and rendered at the same time. For elements that are shared between scenes, such as a nav bar or rail, it may not be desirable for them to be composed in both scenes.

For example, the nav bar and rail composables in this recipe have internal state that can't be hoisted (such as the selection animations after an item is tapped). As such, it's desirable to call each composable from only one scene at any given time.

To accomplish this, the recipe combines Compose's [movable content](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary#movableContentOf(kotlin.Function0)) and [shared element](https://developer.android.com/develop/ui/compose/animation/shared-elements) APIs:

* **Keeping state across scene changes:** By using `movableContentOf`, the recipe retains the nav bar or rail's state as it moves between scenes. Because `NavDisplay` uses deferred transitions for predictive back, `ResponsiveNavigationScene` determines which scene should invoke the movable content by checking the pending target state first:

  ```kotlin
  val effectiveTargetState =
      animatedContentScope.transition.pendingTargetState
          ?: animatedContentScope.transition.targetState
  val isMovableContentCaller = effectiveTargetState == EnterExitState.Visible
  ```

  During a predictive back gesture, `pendingTargetState` makes the incoming scene the caller right away so it matches the slot that `SharedTransitionScope` renders in the overlay.

* **Keeping the nav bar or rail in place:** By using `Modifier.sharedElement` with `DeferredTransitionBehavior.Static` and `zIndexInOverlay` set to 1f, the nav bar or rail stays pinned at the screen edge instead of scaling with the outgoing scene, while rendering above any shared scene entries in the overlay.

* **Holding placeholder space:** When a scene isn't invoking the movable content, the custom `Modifier.cacheSize` measures its empty slot at the last size recorded in `NavSlotSizeCache` (which only updates from the active scene during the lookahead pass). This keeps the empty slot from collapsing during transitions or window size changes.

> **Note:** This recipe assumes every scene is decorated with `ResponsiveNavigationScene`. If your app hides navigation UI on specific destinations, you'll also need to track whether the active target scene is decorated so the bar or rail doesn't disappear early while exiting or swiping back between decorated and undecorated scenes.

#### Edge-to-edge window insets

`ResponsiveNavigationScene` applies `Modifier.consumeWindowInsets` to the content wrapper for the system bar and display cutout insets on the edge covered by the nav rail or nav bar. This prevents destinations from adding duplicate padding on that edge while leaving IME insets available to screen content. For scrolling destinations like the list in `RouteA`, `Modifier.onConsumedWindowInsetsChanged` paired with `MutableWindowInsets` updates `LazyColumn` `contentPadding` during measurement so the padding stays stable while a predictive back gesture scales the scene.

### The `ResponsiveNavigationSceneDecoratorStrategy` class

The `ResponsiveNavigationSceneDecoratorStrategy` class is responsible for wrapping each input scene in a `ResponsiveNavigationScene`. The `rememberResponsiveNavigationSceneDecoratorStrategy` function simplifies creating the strategy by remembering the `movableContentOf` wrappers and `NavSlotSizeCache` instances so they persist across scene changes and window size updates. Generally, `ResponsiveNavigationSceneDecoratorStrategy` should be one of, if not the final, items in the `sceneDecoratorStrategies` parameter so that it contains all the other content of the app.
