/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.example.nav3recipes.scenestate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEventTransitionState.InProgress
import com.example.nav3recipes.content.ContentBlue
import com.example.nav3recipes.content.ContentGreen
import com.example.nav3recipes.content.ContentRed
import com.example.nav3recipes.content.ContentYellow
import com.example.nav3recipes.ui.setEdgeToEdgeConfig
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
private data object Home : NavKey

@Serializable
private data object ConversationList : NavKey

@Serializable
private data class ConversationDetail(val id: String) : NavKey

class SceneStateActivity : ComponentActivity() {

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        setEdgeToEdgeConfig()
        super.onCreate(savedInstanceState)
        setContent {
            val backStack = rememberNavBackStack(Home)

            val entries = rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                entryProvider = entryProvider {
                    entry<Home> {
                        ContentRed("Home") {
                            Button(
                                onClick = dropUnlessResumed { backStack.add(ConversationList) }
                            ) {
                                Text("View conversations")
                            }
                        }
                    }
                    entry<ConversationList>(
                        metadata = ListDetailSceneStrategy.listPane(
                            detailPlaceholder = {
                                ContentYellow("Choose a conversation")
                            }
                        )
                    ) {
                        ContentGreen("Conversations") {
                            Button(
                                onClick = dropUnlessResumed {
                                    backStack.add(ConversationDetail("1"))
                                }
                            ) {
                                Text("View conversation")
                            }
                        }
                    }
                    entry<ConversationDetail>(
                        metadata = ListDetailSceneStrategy.detailPane()
                    ) { detail ->
                        ContentBlue("Conversation ${detail.id}")
                    }
                }
            )

            val sceneState = rememberSceneState(
                entries = entries,
                sceneStrategies = listOf(rememberListDetailSceneStrategy()),
                onBack = backStack::removeLastOrNull
            )
            val navigationEventState = rememberNavigationEventState(sceneState)

            NavigationBackHandler(
                sceneState = sceneState,
                state = navigationEventState,
                onBackCompleted = backStack::removeLastOrNull
            )

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("Scene state") },
                        navigationIcon = {
                            val previousEntries = sceneState.currentScene.previousEntries
                            if (previousEntries.isNotEmpty()) {
                                IconButton(
                                    onClick = dropUnlessResumed {
                                        // Pop back to previousEntries to match system back on
                                        // multi-pane scenes. Read backStack.size so a same-frame
                                        // double-tap cannot use a stale sceneState.
                                        repeat(backStack.size - previousEntries.size) {
                                            backStack.removeLastOrNull()
                                        }
                                    },
                                    // Collapse, fade, and shrink as predictive back returns to
                                    // root so TopAppBar slides the title without recomposing.
                                    modifier = Modifier.layout { measurable, constraints ->
                                        val transitionState = navigationEventState.transitionState
                                        val remaining = if (
                                            sceneState.previousScenes.size == 1 &&
                                            transitionState is InProgress
                                        ) {
                                            1f - transitionState.latestEvent.progress
                                        } else {
                                            1f
                                        }
                                        val placeable = measurable.measure(constraints)
                                        val width = (placeable.width * remaining).roundToInt()
                                        layout(width, placeable.height) {
                                            placeable.placeRelativeWithLayer(
                                                x = (width - placeable.width) / 2,
                                                y = 0
                                            ) {
                                                alpha = remaining
                                                scaleX = remaining
                                                scaleY = remaining
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        }
                    )
                }
            ) { padding ->
                NavDisplay(
                    sceneState = sceneState,
                    navigationEventState = navigationEventState,
                    modifier = Modifier.padding(padding)
                )
            }
        }
    }
}
