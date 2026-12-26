package com.example.nav3recipes.modularmultiplestacks.feature.featureA.impl

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomBottomSheetSceneStrategy
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomEntryProviderInstaller
import com.example.nav3recipes.modularmultiplestacks.core.navigation.LocalCustomSharedViewModelStoreOwner
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomSharedViewModelStoreNavEntryDecorator
import com.example.nav3recipes.modularmultiplestacks.core.navigation.CustomTopLevelDestination
import com.example.nav3recipes.modularmultiplestacks.feature.featureA.api.CustomFeatureADetail
import com.example.nav3recipes.modularmultiplestacks.feature.featureA.api.CustomTabA
import com.example.nav3recipes.modularmultiplestacks.feature.featureB.api.CustomFeatureBDetail
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet
import kotlinx.serialization.Serializable

/**
 * Content key of the [CustomTabA] entry. Entries that name it as their parent share its
 * `ViewModelStore`, which lives as long as tab A's root.
 */
private const val FEATURE_A_SCOPE = "featureA"

/** Shown as a dialog. Only this feature navigates here, so the key lives in `impl`. */
@Serializable
internal data object CustomFeatureADialog : NavKey

/** Shown as a bottom sheet. Only this feature navigates here, so the key lives in `impl`. */
@Serializable
internal data class CustomFeatureABottomSheet(val id: Int) : NavKey

@Module
@InstallIn(ActivityRetainedComponent::class)
object CustomFeatureAModule {

    @IntoSet
    @Provides
    fun provideTopLevelDestination(): CustomTopLevelDestination = CustomTopLevelDestination(
        key = CustomTabA,
        label = "Tab A",
        icon = Icons.Default.Email,
        order = 0,
    )

    // CustomBottomSheetSceneStrategy.bottomSheet() takes Material 3's experimental sheet properties.
    @OptIn(ExperimentalMaterial3Api::class)
    @IntoSet
    @Provides
    fun provideEntryProviderInstaller(): CustomEntryProviderInstaller = { navigator ->
        entry<CustomTabA>(clazzContentKey = { FEATURE_A_SCOPE }) {
            // This entry's own ViewModelStore is the feature A scope.
            val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>()
            val visitedIds by sharedViewModel.visitedIds.collectAsStateWithLifecycle()

            CustomTabAScreen(
                visitedIds = visitedIds,
                onDetailClick = { id -> navigator.navigate(CustomFeatureADetail(id)) },
                onOpenDialog = { navigator.navigate(CustomFeatureADialog) },
            )
        }
        entry<CustomFeatureADetail>(
            metadata = CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE),
        ) { key ->
            // Same instance as CustomTabA's, taken from the parent entry's ViewModelStore.
            val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>(
                viewModelStoreOwner = LocalCustomSharedViewModelStoreOwner.current,
            )
            // Scoped to this entry only: every CustomFeatureADetail(id) gets its own instance.
            val detailViewModel =
                hiltViewModel<CustomFeatureADetailViewModel, CustomFeatureADetailViewModel.Factory>(
                    creationCallback = { factory -> factory.create(key) },
                )

            val visitedIds by sharedViewModel.visitedIds.collectAsStateWithLifecycle()
            val count by detailViewModel.count.collectAsStateWithLifecycle()

            LaunchedEffect(key.id) { sharedViewModel.markVisited(key.id) }

            CustomFeatureADetailScreen(
                id = key.id,
                visitedCount = visitedIds.size,
                count = count,
                onIncrement = detailViewModel::increment,
                // CustomFeatureBDetail comes from feature.featureB.api. It isn't a top level route,
                // so it is pushed onto tab A's back stack.
                onOpenFeatureBDetail = { navigator.navigate(CustomFeatureBDetail(id = key.id)) },
                onOpenBottomSheet = { navigator.navigate(CustomFeatureABottomSheet(key.id)) },
            )
        }
        // Scene metadata and decorator metadata are plain maps, so one entry can be both a
        // dialog (or bottom sheet) and a child of the feature A scope.
        entry<CustomFeatureADialog>(
            metadata = DialogSceneStrategy.dialog() +
                CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE),
        ) {
            val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>(
                viewModelStoreOwner = LocalCustomSharedViewModelStoreOwner.current,
            )
            val visitedIds by sharedViewModel.visitedIds.collectAsStateWithLifecycle()

            CustomFeatureADialogContent(
                visitedCount = visitedIds.size,
                onConfirm = {
                    sharedViewModel.clearVisited()
                    navigator.goBack()
                },
                onCancel = { navigator.goBack() },
            )
        }
        entry<CustomFeatureABottomSheet>(
            metadata = CustomBottomSheetSceneStrategy.bottomSheet() +
                CustomSharedViewModelStoreNavEntryDecorator.parent(FEATURE_A_SCOPE),
        ) { key ->
            val sharedViewModel = hiltViewModel<CustomFeatureASharedViewModel>(
                viewModelStoreOwner = LocalCustomSharedViewModelStoreOwner.current,
            )
            val visitedIds by sharedViewModel.visitedIds.collectAsStateWithLifecycle()

            CustomFeatureABottomSheetContent(
                id = key.id,
                isVisited = key.id in visitedIds,
                onToggleVisited = {
                    if (key.id in visitedIds) {
                        sharedViewModel.markNotVisited(key.id)
                    } else {
                        sharedViewModel.markVisited(key.id)
                    }
                    navigator.goBack()
                },
                // Close the sheet, then push another feature's screen onto tab A.
                onOpenFeatureBDetail = {
                    navigator.goBack()
                    navigator.navigate(CustomFeatureBDetail(id = key.id))
                },
            )
        }
    }
}
