package com.example.nav3recipes.modularmultiplestacks.core.navigation

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.defaultViewModelCreationExtras
import androidx.lifecycle.defaultViewModelProviderFactory
import androidx.lifecycle.viewmodel.ViewModelStoreProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner

/**
 * Returns a [CustomSharedViewModelStoreNavEntryDecorator] that is remembered across recompositions.
 *
 * @param viewModelStoreOwner the [ViewModelStoreOwner] that holds the entries' `ViewModelStore`s.
 */
@Composable
fun <T : Any> rememberCustomSharedViewModelStoreNavEntryDecorator(
    viewModelStoreOwner: ViewModelStoreOwner =
        checkNotNull(LocalViewModelStoreOwner.current) {
            "No ViewModelStoreOwner was provided via LocalViewModelStoreOwner"
        },
): CustomSharedViewModelStoreNavEntryDecorator<T> {
    // rememberViewModelStoreProvider() is keyed on the owner's default factory and extras, but a
    // Hilt activity returns a new factory (and ComponentActivity new extras) on every call. This
    // function recomposes whenever a back stack changes, and a new provider would clear the
    // ViewModelStores of every entry that is not on screen, so remember them once per owner.
    val defaultFactory = remember(viewModelStoreOwner) {
        viewModelStoreOwner.defaultViewModelProviderFactory
    }
    val defaultCreationExtras = remember(viewModelStoreOwner) {
        viewModelStoreOwner.defaultViewModelCreationExtras
    }
    val viewModelStoreProvider = rememberViewModelStoreProvider(
        parent = viewModelStoreOwner,
        defaultCreationExtras = defaultCreationExtras,
        defaultFactory = defaultFactory,
    )
    // Saved with the activity's state, next to the back stacks, rather than inside any one entry.
    val savedStateOwners = rememberSaveable(saver = ViewModelSavedStateOwners.Saver) {
        ViewModelSavedStateOwners()
    }
    return remember(viewModelStoreProvider, savedStateOwners) {
        CustomSharedViewModelStoreNavEntryDecorator(viewModelStoreProvider, savedStateOwners)
    }
}

/**
 * Gives every [NavEntry] its own `ViewModelStore` via [LocalViewModelStoreOwner], like
 * `rememberViewModelStoreNavEntryDecorator()`.
 *
 * If the entry names a parent in its metadata (see [parent]), the parent entry's
 * `ViewModelStore` is also provided via [LocalCustomSharedViewModelStoreOwner]. This is how a feature
 * scopes a `ViewModel` to several of its entries while there is only one `NavDisplay`.
 *
 * The parent's `ViewModel`s are cleared when the parent entry is popped. If a child is on a back
 * stack without its parent, the parent's store is still created but is only cleared when the
 * activity finishes.
 *
 * `SavedStateHandle` state is kept per `ViewModelStore` rather than per entry (see
 * [ViewModelSavedStateOwners]). A shared `ViewModel` is therefore restored after process death
 * whichever entry asks for it first, parent or child.
 */
class CustomSharedViewModelStoreNavEntryDecorator<T : Any> internal constructor(
    viewModelStoreProvider: ViewModelStoreProvider,
    savedStateOwners: ViewModelSavedStateOwners,
) : NavEntryDecorator<T>(
    onPop = { contentKey ->
        viewModelStoreProvider.clearKey(contentKey)
        savedStateOwners.remove(contentKey)
    },
    decorate = { entry ->
        val localOwner = rememberViewModelStoreOwner(
            entry.contentKey,
            viewModelStoreProvider,
            savedStateRegistryOwner = remember(savedStateOwners, entry.contentKey) {
                savedStateOwners.getOrCreate(entry.contentKey)
            },
        )
        val localValues: MutableList<ProvidedValue<*>> =
            mutableListOf(LocalViewModelStoreOwner provides localOwner)

        val parentContentKey = entry.metadata[ParentKey]
        if (parentContentKey != null) {
            val parentOwner = rememberViewModelStoreOwner(
                parentContentKey,
                viewModelStoreProvider,
                // The parent store's own registry, not this entry's: the same one the parent
                // entry uses, so both see the same saved state.
                savedStateRegistryOwner = remember(savedStateOwners, parentContentKey) {
                    savedStateOwners.getOrCreate(parentContentKey)
                },
            )
            localValues.add(LocalCustomSharedViewModelStoreOwner provides parentOwner)
        }

        CompositionLocalProvider(values = localValues.toTypedArray()) { entry.Content() }
    },
) {
    companion object {
        /**
         * Metadata naming the entry whose `ViewModelStore` should be shared. [contentKey] must
         * equal the parent entry's `NavEntry.contentKey`.
         */
        fun parent(contentKey: Any) = metadata {
            put(ParentKey, contentKey)
        }

        object ParentKey : NavMetadataKey<Any>
    }
}

val LocalCustomSharedViewModelStoreOwner = staticCompositionLocalOf<ViewModelStoreOwner> {
    error("No LocalCustomSharedViewModelStoreOwner provided. Did you set a parent in the entry's metadata?")
}

/**
 * Holds one [SavedStateRegistryOwner] per `ViewModelStore`, keyed by content key.
 *
 * `SavedStateHandle` support allows a single owner per registry: only the `ViewModelStore` that
 * registered first has its handles saved and restored. If a child entry passed its own registry
 * for the parent's store, a shared `ViewModel` first created by the child after process death
 * would start empty. Keeping the registries here, outside the entries, also means the state is
 * saved from the live `ViewModel`s whenever the activity saves, even for entries that are not
 * composed.
 *
 * Content keys are saved by their `toString()`, which must be unique and stable. This is true
 * for the default content key and for `String` keys.
 */
internal class ViewModelSavedStateOwners(private val restoredState: Bundle = Bundle()) {

    private val owners = mutableMapOf<Any, StoreSavedStateRegistryOwner>()

    fun getOrCreate(contentKey: Any): SavedStateRegistryOwner = owners.getOrPut(contentKey) {
        val name = contentKey.toString()
        StoreSavedStateRegistryOwner(restoredState.getBundle(name)).also {
            restoredState.remove(name)
        }
    }

    fun remove(contentKey: Any) {
        owners.remove(contentKey)
        restoredState.remove(contentKey.toString())
    }

    private fun save(): Bundle = Bundle().apply {
        // Stores that nobody has asked for since the last restore keep their saved state.
        putAll(restoredState)
        owners.forEach { (contentKey, owner) -> putBundle(contentKey.toString(), owner.save()) }
    }

    companion object {
        val Saver: Saver<ViewModelSavedStateOwners, Bundle> = Saver(
            save = { it.save() },
            restore = { ViewModelSavedStateOwners(it) },
        )
    }
}

private class StoreSavedStateRegistryOwner(restoredState: Bundle?) : SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = controller.savedStateRegistry

    init {
        controller.performRestore(restoredState)
        // SavedStateHandle support has to be enabled before STARTED, and needs nothing beyond
        // CREATED, so the lifecycle stays here.
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun save(): Bundle = Bundle().also { controller.performSave(it) }
}
