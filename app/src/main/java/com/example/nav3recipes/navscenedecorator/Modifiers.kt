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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth

/**
 * Holds the last lookahead-measured dimensions of a shared navigation slot so scenes that are not
 * currently invoking the movable content can retain a matching placeholder size.
 */
class NavSlotSizeCache {
    var widthPx: Int by mutableIntStateOf(0)
        internal set
    var heightPx: Int by mutableIntStateOf(0)
        internal set
}

/**
 * A modifier that caches the lookahead-measured size of the component in [sizeCache] and optionally
 * reuses it as a fixed placeholder size. For example, this maintains the size of a shared element
 * slot when its `movableContentOf` content is temporarily moved to another scene.
 *
 * @param useCachedSize If true, the modifier measures using the cached size from [sizeCache] (if
 *   non-zero) instead of the child's intrinsic constraints. If false, it measures normally and
 *   updates [sizeCache] during the lookahead pass.
 * @param sizeCache Strategy-scoped cache storing the last lookahead dimensions of the slot.
 */
fun Modifier.cacheSize(
    useCachedSize: Boolean,
    sizeCache: NavSlotSizeCache,
): Modifier = this.then(CacheSizeElement(useCachedSize, sizeCache))

private data class CacheSizeElement(
    val useCachedSize: Boolean,
    val sizeCache: NavSlotSizeCache,
) : ModifierNodeElement<CacheSizeNode>() {

    override fun create() = CacheSizeNode(useCachedSize, sizeCache)

    override fun update(node: CacheSizeNode) {
        node.useCachedSize = useCachedSize
        node.sizeCache = sizeCache
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "cacheSize"
        properties["useCachedSize"] = useCachedSize
    }
}

private class CacheSizeNode(
    useCachedSize: Boolean,
    sizeCache: NavSlotSizeCache,
) : Modifier.Node(), LayoutModifierNode {

    var useCachedSize: Boolean = useCachedSize
        set(value) {
            if (field != value) {
                field = value
                invalidateMeasurement()
            }
        }

    var sizeCache: NavSlotSizeCache = sizeCache
        set(value) {
            if (field !== value) {
                field = value
                invalidateMeasurement()
            }
        }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = if (useCachedSize) {
            val cachedWidth = sizeCache.widthPx
            val cachedHeight = sizeCache.heightPx
            if (cachedWidth > 0 || cachedHeight > 0) {
                measurable.measure(
                    Constraints.fixed(
                        width = constraints.constrainWidth(cachedWidth),
                        height = constraints.constrainHeight(cachedHeight),
                    )
                )
            } else {
                measurable.measure(constraints)
            }
        } else {
            measurable.measure(constraints).also { measured ->
                if (isLookingAhead) {
                    sizeCache.widthPx = measured.width
                    sizeCache.heightPx = measured.height
                }
            }
        }

        return layout(placeable.width, placeable.height) {
            placeable.placeRelative(0, 0)
        }
    }
}
