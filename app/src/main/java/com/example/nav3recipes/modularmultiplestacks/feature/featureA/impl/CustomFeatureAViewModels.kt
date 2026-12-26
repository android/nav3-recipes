package com.example.nav3recipes.modularmultiplestacks.feature.featureA.impl

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import com.example.nav3recipes.modularmultiplestacks.feature.featureA.api.CustomFeatureADetail
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

private const val VISITED_IDS_KEY = "visited_ids"
private const val COUNT_KEY = "count"

/**
 * Scoped to tab A: shared by every entry that names the CustomTabA entry as its parent. Other
 * tabs never see this instance.
 *
 * State lives in [SavedStateHandle], so it survives process death as well as configuration
 * changes.
 */
@HiltViewModel
class CustomFeatureASharedViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** Ids of the CustomFeatureADetail entries that have been opened. */
    val visitedIds: StateFlow<List<Int>> =
        savedStateHandle.getStateFlow(VISITED_IDS_KEY, arrayListOf())

    fun markVisited(id: Int) {
        if (id !in visitedIds.value) {
            savedStateHandle[VISITED_IDS_KEY] = ArrayList(visitedIds.value + id)
        }
    }

    fun markNotVisited(id: Int) {
        savedStateHandle[VISITED_IDS_KEY] = ArrayList(visitedIds.value - id)
    }

    fun clearVisited() {
        savedStateHandle[VISITED_IDS_KEY] = arrayListOf<Int>()
    }
}

/** Scoped to a single CustomFeatureADetail entry and cleared when that entry is popped. */
@HiltViewModel(assistedFactory = CustomFeatureADetailViewModel.Factory::class)
class CustomFeatureADetailViewModel @AssistedInject constructor(
    @Assisted val navKey: CustomFeatureADetail,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val count: StateFlow<Int> = savedStateHandle.getStateFlow(COUNT_KEY, 0)

    fun increment() {
        savedStateHandle[COUNT_KEY] = count.value + 1
    }

    @AssistedFactory
    interface Factory {
        fun create(navKey: CustomFeatureADetail): CustomFeatureADetailViewModel
    }
}
