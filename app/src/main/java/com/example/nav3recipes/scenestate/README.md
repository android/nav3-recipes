# Scene State and Custom Back Button Recipe

This recipe shows when and how to use the `NavDisplay(sceneState, navigationEventState)` overload. It hoists `SceneState` and `NavigationEventState` outside `NavDisplay` so a shared `TopAppBar` back button stays in sync with multi-pane scenes.

## When to use this overload

Use `NavDisplay(sceneState, navigationEventState)` when UI outside `NavDisplay` needs to read the active scene or gesture state, or when you need custom back handling. For most apps, start with `NavDisplay(backStack, entryProvider)` (or `NavDisplay(entries, onBack)` for multiple back stacks). A `TopAppBar` can also be added with a `SceneDecoratorStrategy` (animating per scene, or pinned across transitions with `movableContentOf` and `Modifier.sharedElement` as in [`navscenedecorator`](../navscenedecorator)); hoisting `SceneState` is simpler when chrome always wraps `NavDisplay`, or when you need `overlayScenes`, `previousScenes`, `navigationEventState`, or `onBackCancelled`.

## How it works

Hoisting state out of `NavDisplay` requires four steps:

1. **Create decorated entries**: Call `rememberDecoratedNavEntries` with `rememberSaveableStateHolderNavEntryDecorator()`. Unlike `NavDisplay(backStack, ...)`, `rememberDecoratedNavEntries` defaults `entryDecorators` to an empty list, so omitting this decorator drops `rememberSaveable` state inside entries.
2. **Calculate scenes**: Call `rememberSceneState` with your `entries`, `sceneStrategies` (`rememberListDetailSceneStrategy()`), and `onBack` (used by scenes internally, one entry per call).
3. **Wire system back**: Call `rememberNavigationEventState(sceneState)` and `NavigationBackHandler(sceneState, navigationEventState, onBackCompleted = ...)`. Pass the same `navigationEventState` instance to both `NavigationBackHandler` and `NavDisplay` so predictive back animations work.
4. **Drive the custom back button from `SceneState`**:
   - Show the back icon when `sceneState.currentScene.previousEntries.isNotEmpty()`.
   - Pop `backStack.size - previousEntries.size` entries on click (reading `backStack.size` directly prevents a same-frame double-tap from using a stale `sceneState` and emptying the stack, since `dropUnlessResumed` outside `NavDisplay` tracks the `Activity` lifecycle).
   - Fade, shrink, and collapse the icon's width in `Modifier.layout` using `navigationEventState.transitionState` when a predictive back gesture returns to the root scene (`sceneState.previousScenes.size == 1`), so `TopAppBar` shifts the title alongside it.

### Why `SceneState` instead of `backStack`

In a multi-pane layout, back navigation is defined by the scene's `previousEntries`, not by always removing one entry from `backStack`:

- On a compact screen (`Home -> Conversations -> Conversation 1`), `ListDetailSceneStrategy` falls back to single pane, so each tap on the back button pops one entry.
- On a wide two-pane screen where `Conversations` and `Conversation 1` appear side by side, `ListDetailSceneStrategy` sets `previousEntries` to `[Home]`. One tap on the back button pops both entries back to `Home`, matching system back.

This recipe has no overlay scenes. `currentScene` is the scene under any overlay, so this formula would pop the overlay together with the scene below it.
