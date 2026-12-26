# Modular Hilt + Multiple Back Stacks + Shared ViewModel + Scenes Recipe

This recipe combines these other recipes:

- **[Hilt - Modularized navigation code](../modular/hilt)**: features contribute their entries through a Hilt multibinding set.
- **[Multiple back stacks](../multiplestacks)**: a navigation bar with one back stack per tab.
- **[Shared ViewModel](../sharedviewmodel)**: a `ViewModel` scoped to several entries of one feature.
- **[Dialog](../dialog)** and **[Bottom Sheet](../bottomsheet)**: entries shown as overlay scenes.

Each feature is split into an `api` and an `impl` package, which stand in for the Gradle modules of a real multi-module app. Navigation state is handled the same way as in [Now in Android](https://github.com/android/nowinandroid) (`core/navigation`): back stacks are created in composition with `rememberNavBackStack`, and a plain `CustomNavigator` is created next to them.

## Package structure

```
modularmultiplestacks              CustomModularMultipleStacksActivity: NavDisplay, navigation bar
  core.navigation                  rememberCustomNavigationState, CustomNavigator, CustomEntryProviderInstaller,
                                   CustomTopLevelDestination, CustomSharedViewModelStoreNavEntryDecorator,
                                   CustomBottomSheetSceneStrategy
  feature.featureA.api             CustomTabA (tab A), CustomFeatureADetail
  feature.featureA.impl            CustomFeatureADialog, CustomFeatureABottomSheet (internal keys),
                                   CustomFeatureASharedViewModel, CustomFeatureADetailViewModel
  feature.featureB.api             CustomTabB (tab B), CustomFeatureBDetail
  feature.featureB.impl
  feature.featureC.api             CustomTabC (tab C)
  feature.featureC.impl            CustomFeatureCDetail (internal key)
```

- An `api` package only contains `@Serializable` navigation keys.
- An `impl` package uses `core.navigation`, its own `api`, and the `api` of any feature it navigates to. It never uses another `impl`.
- Each feature owns one tab: `featureA` owns tab A, `featureB` tab B, `featureC` tab C. The top level keys are named after the tab (`CustomTabA`), every other key after the feature (`CustomFeatureADetail`).
- `featureA.impl` uses `featureB.api` so it can push `CustomFeatureBDetail`.
- `featureB.impl` uses `featureC.api` so it can switch to tab C.
- Only the activity sees every feature, through the Hilt sets the `impl` packages contribute to.

## How it works

### One NavDisplay, one entryProvider, many back stacks

Each `impl` package contributes two things into a Hilt set. The `CustomNavigator` is passed to the installer as a parameter, because it is created in composition rather than by Hilt:

```kotlin
typealias CustomEntryProviderInstaller = EntryProviderScope<NavKey>.(navigator: CustomNavigator) -> Unit

@IntoSet @Provides
fun provideTopLevelDestination(): CustomTopLevelDestination = CustomTopLevelDestination(CustomTabA, "Tab A", Icons.Default.Email, order = 0)

@IntoSet @Provides
fun provideEntryProviderInstaller(): CustomEntryProviderInstaller = { navigator -> entry<CustomTabA> { ... } }
```

`CustomModularMultipleStacksActivity` builds the navigation bar from the `CustomTopLevelDestination` set, creates the navigation state and `CustomNavigator`, and installs every `CustomEntryProviderInstaller` into a single `entryProvider`:

```kotlin
val navigationState = rememberCustomNavigationState(startKey = CustomTabA, topLevelKeys = topLevelKeys)
val navigator = remember(navigationState) { CustomNavigator(navigationState) }
val entryProvider = remember(navigator) {
    entryProvider<NavKey> { entryProviderInstallers.forEach { install -> install(navigator) } }
}
NavDisplay(entries = navigationState.toEntries(entryProvider), onBack = { navigator.goBack() })
```

`toEntries()` resolves every tab's back stack with that same `entryProvider`. This is why any feature can push any other feature's key onto the current tab:

- Tab A → Feature A detail 3 → **Open feature B detail** pushes `CustomFeatureBDetail(3)` from `featureB.api` onto **tab A's** stack.
- Tab B → **Open tab C** navigates to `CustomTabC`, a top level key, so it **switches** to tab C.
- Tapping the tab you are already on pops that tab back to its root.

### Surviving configuration changes and process death

Three pieces together bring everything back after the process is killed:

- **Back stacks:** `rememberCustomNavigationState()` creates one `rememberNavBackStack()` for the tab history and one per tab. These are saved with the activity's saved state, which requires every key, in `api` and `impl` packages alike, to be `@Serializable`. Nav3 records each key's class name, so no feature has to register its keys anywhere central. With minification on, the key classes need keep rules, because they are looked up by name.
- **Per-entry UI state:** `rememberSaveableStateHolderNavEntryDecorator()` restores `rememberSaveable` state inside each entry (the feature C detail's switch, the feature B detail's Select button).
- **ViewModel state:** `ViewModel`s themselves never survive process death. Both feature A `ViewModel`s keep their state in `SavedStateHandle`, so the visited list and the counter come back. `CustomSharedViewModelStoreNavEntryDecorator` saves that state per `ViewModelStore`, next to the back stacks, so it is restored whichever entry is shown first.

The decorators alone are not enough: they restore state for entries that are on the back stack, so the back stack itself has to be saved as well.

### Dialog and bottom sheet scenes

The activity gives its `NavDisplay` two overlay scene strategies. A feature turns one of its entries into a dialog or a bottom sheet through the entry's metadata, without knowing how the `NavDisplay` is set up:

```kotlin
// Activity
val sceneStrategies = remember {
    listOf(DialogSceneStrategy<NavKey>(), CustomBottomSheetSceneStrategy<NavKey>())
}
NavDisplay(entries = ..., sceneStrategies = sceneStrategies, onBack = { navigator.goBack() })

// featureA.impl
entry<CustomFeatureADialog>(
    metadata = DialogSceneStrategy.dialog() +
        CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE),
) { ... }
entry<CustomFeatureABottomSheet>(
    metadata = CustomBottomSheetSceneStrategy.bottomSheet() +
        CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE),
) { key -> ... }
```

- `DialogSceneStrategy` comes from Navigation 3. `CustomBottomSheetSceneStrategy` is the [Bottom Sheet](../bottomsheet) recipe's strategy, placed in `core.navigation` so every feature can use it.
- Metadata is a plain map, so scene metadata and the shared `ViewModel` parent are combined with `+`. Both overlays read and change the same `CustomFeatureASharedViewModel` as the tab A and detail screens.
- An overlay is an ordinary key on the current tab's back stack. **Tab A → Open dialog** pushes the dialog; **Feature A detail → Open bottom sheet** pushes the sheet. Back, a tap outside, or `navigator.goBack()` pops it.
- The sheet's **Open feature B detail** pops the sheet and then pushes `CustomFeatureBDetail` from `featureB.api`.
- Because the overlay keys are `@Serializable` keys on a saved back stack, an open dialog or sheet comes back after process death, with the shared `ViewModel`'s state.

### Scoping a ViewModel to a feature

With a single `NavDisplay`, the unit of scope is the `NavEntry`, not the feature. To give feature A its own `ViewModel`, `featureA.impl` gives its root entry a fixed content key and names that key as the parent of its other entries:

```kotlin
private const val FEATURE_A_SCOPE = "featureA"

entry<CustomTabA>(clazzContentKey = { FEATURE_A_SCOPE }) {
    val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>()
}
entry<CustomFeatureADetail>(
    metadata = CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE)
) { key ->
    // Same instance as CustomTabA's
    val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>(
        viewModelStoreOwner = LocalCustomSharedViewModelStoreOwner.current
    )
    // Own instance per CustomFeatureADetail(id)
    val detailViewModel = hiltViewModel<CustomFeatureADetailViewModel, CustomFeatureADetailViewModel.Factory>(
        creationCallback = { it.create(key) }
    )
}
```

Open a few feature A details and tab A's list marks them as visited. Both screens read `CustomFeatureASharedViewModel` from the `CustomTabA` entry's `ViewModelStore`. `CustomFeatureADetailViewModel`, which holds the counter, is separate for each detail.

Keep in mind:

- **Lifetime:** a shared `ViewModel` lives as long as its parent entry. Here the parent is tab A's root, which is never popped, so it lives as long as the tab. For a shorter-lived flow, pick a pushed entry as the parent, and its `ViewModel`s are cleared when that entry is popped.
- **One decorator per tab:** each tab's back stack gets its own `CustomSharedViewModelStoreNavEntryDecorator` and `SaveableStateHolder` decorator, created inside `key(topLevelKey)`. Identical content keys on different tabs therefore never share state.
- **Parent on the same stack:** the parent entry has to be on the same tab's stack as its children. If a child is pushed onto another tab without its parent, it gets a fresh parent store, which is only cleared when the activity finishes.
- **Hilt and recomposition:** `rememberViewModelStoreProvider()` uses the owner's default factory and creation extras as `remember` keys. A Hilt activity returns a new factory on every call. Here the decorators are created in the same scope that reads the back stacks, so every push would create a new provider, and disposing the old one clears the `ViewModelStore` of every entry that isn't on screen. `rememberCustomSharedViewModelStoreNavEntryDecorator()` avoids this by remembering the factory and extras once per owner. Keep this in mind if you swap in `rememberViewModelStoreNavEntryDecorator()`, which goes through the same `rememberViewModelStoreProvider()` in lifecycle 2.11.
- **SavedStateHandle and shared stores:** `SavedStateHandle` support saves the handles of one `ViewModelStore` per `SavedStateRegistry`. If a child entry handed its own registry to the parent's store, as the [Shared ViewModel](../sharedviewmodel) recipe does, a shared `ViewModel` first requested by the child after process death would come back empty. That happens when the app is restored with a child on top of the stack. The decorator here keeps one registry per store outside the entries, so the parent and its children all read the same saved state.
