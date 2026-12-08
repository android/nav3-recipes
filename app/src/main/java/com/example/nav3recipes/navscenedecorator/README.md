# Nav UI with Scene Decorators Recipe

This recipe demonstrates how to add UI elements such as navigation bars or rails at the scene level rather than the nav entry level, using the scene decorator API.

## How it works

### The `ResponsiveNavigationScene` class

`ResponsiveNavigationScene` is the core of this recipe. It takes in a `Scene`, the current `WindowSizeClass`, a `SharedTransitionScope`, and `movableContentOf` composables and `NavSlotSizeCache` holders for the nav bar and nav rail. If the window width size class is medium or greater, it renders the nav rail on the start edge of the screen with the content on the end edge. Otherwise, it renders the nav bar on the bottom edge of the screen with the content above it.

#### Rendering shared UI elements only once

During transitions and predictive back gestures between scenes, both scenes are composed and rendered at the same time. For shared elements like a nav bar or rail that hold internal state (such as selection animations), it's desirable to invoke the composable from only one scene at any given time.

To accomplish this, the recipe combines Compose's [movable content](https://developer.android.com/reference/kotlin/androidx/compose/runtime/package-summary#movableContentOf(kotlin.Function0)) and [shared element](https://developer.android.com/develop/ui/compose/animation/shared-elements) APIs:

* **Single-caller ownership during deferred transitions:** `movableContentOf` retains the composable's state as it moves between scenes. Because `NavDisplay` uses `DeferredTransition`, `ResponsiveNavigationScene` checks `(transition.pendingTargetState ?: transition.targetState) == EnterExitState.Visible` to decide which scene invokes the movable content. During predictive back, `pendingTargetState` makes the incoming scene the caller right away, matching the slot that `SharedTransitionScope` renders in the overlay.
* **Anchoring chrome during predictive back:** The shared nav slot passes `SharedContentConfig(deferredTransitionBehavior = DeferredTransitionBehavior.Static)` to `rememberSharedContentState` and sets `zIndexInOverlay = 1f` on `Modifier.sharedElement`. This keeps the nav bar or rail pinned at the screen edge rather than scaling with the outgoing scene, while rendering it above shared scene entries in the overlay.
* **Placeholder size retention:** When a scene isn't invoking the movable content, `Modifier.cacheSize` measures its empty slot using fixed constraints from a strategy-scoped `NavSlotSizeCache` (which only records sizes from the caller during the lookahead pass). This prevents the non-caller slot from collapsing to `0x0` in lookahead or during mid-transition window size changes.

> **Note:** This recipe assumes every scene is decorated with `ResponsiveNavigationScene`. If your app hides navigation chrome on specific destinations, you also need to track whether the active target scene is decorated so chrome stays visible while exiting or swiping back between decorated and undecorated scenes.

#### Edge-to-edge window insets

`ResponsiveNavigationScene` applies `Modifier.consumeWindowInsets` to the `scene.content()` wrapper for the edge covered by the nav rail or nav bar, so destinations inside the scene don't add duplicate system bar padding on that edge. Destinations like `RouteA` use `Modifier.onConsumedWindowInsetsChanged` with `MutableWindowInsets` to update `LazyColumn` `contentPadding` during measurement rather than reading `boundsInWindow()`, which avoids padding jumps when a predictive back gesture scales the scene container.

### The `ResponsiveNavigationSceneDecoratorStrategy` class

`ResponsiveNavigationSceneDecoratorStrategy` wraps each input `Scene` in a `ResponsiveNavigationScene`. `rememberResponsiveNavigationSceneDecoratorStrategy` creates and remembers the `movableContentOf` wrappers and `NavSlotSizeCache` instances so they persist across scene changes and window size updates. Generally, `ResponsiveNavigationSceneDecoratorStrategy` should be one of the final items in `sceneDecoratorStrategies` so it wraps all other scene content.
