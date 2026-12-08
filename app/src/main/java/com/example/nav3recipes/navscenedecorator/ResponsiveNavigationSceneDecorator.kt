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

package com.example.nav3recipes.navscenedecorator

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.DeferredTransitionBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneDecoratorStrategy
import androidx.navigation3.scene.SceneDecoratorStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.window.core.layout.WindowSizeClass

data class ResponsiveNavigationScene<T : Any>(
    private val scene: Scene<T>,
    private val sharedTransitionScope: SharedTransitionScope,
    private val windowSizeClass: WindowSizeClass,
    private val navBarContent: @Composable (() -> Unit),
    private val navRailContent: @Composable (() -> Unit),
    private val navBarSizeCache: NavSlotSizeCache,
    private val navRailSizeCache: NavSlotSizeCache,
) : Scene<T> by scene {
    override val key = scene::class to scene.key

    override val content = @Composable {
        val animatedContentScope = LocalNavAnimatedContentScope.current
        val effectiveTargetState =
            animatedContentScope.transition.pendingTargetState
                ?: animatedContentScope.transition.targetState
        val isMovableContentCaller = effectiveTargetState == EnterExitState.Visible

        with(sharedTransitionScope) {
            val sharedContentConfig = remember(sharedTransitionScope) {
                SharedContentConfig(deferredTransitionBehavior = DeferredTransitionBehavior.Static)
            }
            val chromeWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            if (windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .cacheSize(
                                useCachedSize = !isMovableContentCaller,
                                sizeCache = navRailSizeCache,
                            )
                            .sharedElement(
                                sharedContentState = rememberSharedContentState(
                                    key = "nav-rail",
                                    config = sharedContentConfig,
                                ),
                                animatedVisibilityScope = animatedContentScope,
                                zIndexInOverlay = 1f,
                            )
                    ) {
                        if (isMovableContentCaller) {
                            navRailContent()
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .consumeWindowInsets(
                                chromeWindowInsets.only(WindowInsetsSides.Start)
                            )
                    ) {
                        scene.content()
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .consumeWindowInsets(
                                chromeWindowInsets.only(WindowInsetsSides.Bottom)
                            )
                    ) {
                        scene.content()
                    }
                    Box(
                        modifier = Modifier
                            .cacheSize(
                                useCachedSize = !isMovableContentCaller,
                                sizeCache = navBarSizeCache,
                            )
                            .sharedElement(
                                sharedContentState = rememberSharedContentState(
                                    key = "nav-bar",
                                    config = sharedContentConfig,
                                ),
                                animatedVisibilityScope = animatedContentScope,
                                zIndexInOverlay = 1f,
                            )
                    ) {
                        if (isMovableContentCaller) {
                            navBarContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun <T : Any> rememberResponsiveNavigationSceneDecoratorStrategy(
    navBar: @Composable () -> Unit,
    navRail: @Composable () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    windowSizeClass: WindowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
): ResponsiveNavigationSceneDecoratorStrategy<T> {
    val currentNavBar by rememberUpdatedState(navBar)
    val currentNavRail by rememberUpdatedState(navRail)

    val movableNavBar = remember { movableContentOf { currentNavBar() } }
    val movableNavRail = remember { movableContentOf { currentNavRail() } }
    val navBarSizeCache = remember { NavSlotSizeCache() }
    val navRailSizeCache = remember { NavSlotSizeCache() }

    return remember(windowSizeClass, sharedTransitionScope) {
        ResponsiveNavigationSceneDecoratorStrategy(
            windowSizeClass = windowSizeClass,
            sharedTransitionScope = sharedTransitionScope,
            navBarContent = movableNavBar,
            navRailContent = movableNavRail,
            navBarSizeCache = navBarSizeCache,
            navRailSizeCache = navRailSizeCache,
        )
    }
}

class ResponsiveNavigationSceneDecoratorStrategy<T : Any>(
    private val windowSizeClass: WindowSizeClass,
    private val sharedTransitionScope: SharedTransitionScope,
    private val navBarContent: @Composable () -> Unit,
    private val navRailContent: @Composable () -> Unit,
    private val navBarSizeCache: NavSlotSizeCache,
    private val navRailSizeCache: NavSlotSizeCache,
) : SceneDecoratorStrategy<T> {

    override fun SceneDecoratorStrategyScope<T>.decorateScene(scene: Scene<T>): Scene<T> {
        return ResponsiveNavigationScene(
            scene = scene,
            sharedTransitionScope = sharedTransitionScope,
            windowSizeClass = windowSizeClass,
            navBarContent = navBarContent,
            navRailContent = navRailContent,
            navBarSizeCache = navBarSizeCache,
            navRailSizeCache = navRailSizeCache,
        )
    }
}
