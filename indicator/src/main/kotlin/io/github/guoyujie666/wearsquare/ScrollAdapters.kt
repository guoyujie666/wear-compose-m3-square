/*
 * Copyright 2024 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
// Modified for wear-compose-m3-square: ported visible-fraction adapters; uses real ScrollState viewport and public list layouts.

package io.github.guoyujie666.wearsquare

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.wear.compose.foundation.lazy.*

private const val minSizeFraction = 0.3f
private const val maxSizeFraction = 0.7f
internal interface IndicatorState { val positionFraction: Float; val sizeFraction: Float }
internal class PixelScrollAdapter(private val state: ScrollState): IndicatorState {
    override val positionFraction get() = state.value.toFloat() / state.maxValue.coerceAtLeast(1)
    override val sizeFraction get() = state.viewportSize.toFloat() / (state.viewportSize.toFloat() + state.maxValue).coerceAtLeast(1f)
}

internal class ScalingLazyColumnStateAdapter(private val state: ScalingLazyListState) :
    IndicatorState {
    private var currentSizeFraction: Float = 0f
    private var previousItemsCount: Int = 0

    // TODO: b/368270238 - Fix calculation on a small content size.
    override val positionFraction: Float
        get() {
            val layoutInfo: ScalingLazyListLayoutInfo = state.layoutInfo
            return if (layoutInfo.visibleItemsInfo.isEmpty()) {
                0.0f
            } else {
                val decimalFirstItemIndex = decimalFirstItemIndex(layoutInfo)
                val decimalLastItemIndex = decimalLastItemIndex(layoutInfo)
                val decimalLastItemIndexDistanceFromEnd =
                    layoutInfo.totalItemsCount - decimalLastItemIndex

                if (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd == 0.0f) {
                    0.0f
                } else {
                    decimalFirstItemIndex /
                        (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd)
                }
            }
        }

    // Represents the fraction of total items currently visible within the ScalingLazyColumn.
    // Initially calculated based on the visible items and updated only when the total number
    // of items in the ScalingLazyColumn changes.
    override val sizeFraction: Float
        get() {
            val layoutInfo: ScalingLazyListLayoutInfo = state.layoutInfo

            // Workaround for b/315149417 with first iteration of SLC when visibleItemsInfo is empty
            if (layoutInfo.visibleItemsInfo.isEmpty()) return 0.0f

            if (previousItemsCount != layoutInfo.totalItemsCount) {
                previousItemsCount = layoutInfo.totalItemsCount
                val decimalFirstItemIndex = decimalFirstItemIndex(layoutInfo)
                val decimalLastItemIndex = decimalLastItemIndex(layoutInfo)

                currentSizeFraction =
                    ((decimalLastItemIndex - decimalFirstItemIndex) /
                            layoutInfo.totalItemsCount.toFloat())
                        .coerceIn(minSizeFraction, maxSizeFraction)
            }
            return currentSizeFraction
        }

    override fun hashCode(): Int {
        return state.hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return (other as? ScalingLazyColumnStateAdapter)?.state == state
    }

    /**
     * Provide a float value that represents the index of the last visible list item in a scaling
     * lazy column. The value should be in the range from [n,n+1] for a given index n, where n is
     * the index of the last visible item and a value of n represents that only the very start|top
     * of the item is visible, and n+1 means that whole of the item is visible in the viewport.
     *
     * Note that decimal index calculations ignore spacing between list items both for determining
     * the number and the number of visible items.
     */
    private fun decimalLastItemIndex(layoutInfo: ScalingLazyListLayoutInfo): Float {
        if (layoutInfo.visibleItemsInfo.isEmpty()) return 0f
        val lastVisibleItem = layoutInfo.visibleItemsInfo.last()
        val isLastItem = lastVisibleItem.index == layoutInfo.totalItemsCount - 1
        // If our visible item is last in the list, we add afterContentPadding to its size
        val lastVisibleItemSize =
            lastVisibleItem.size +
                (if (isLastItem)
                    layoutInfo.afterContentPadding + layoutInfo.afterAutoCenteringPadding
                else 0)
        // This is the offset of the last item w.r.t. the ScalingLazyColumn coordinate system where
        // 0 in the center of the visible viewport and +/-(state.viewportHeightPx / 2f) are the
        // start and end of the viewport.
        //
        // Note that [ScalingLazyListAnchorType] determines how the list items are anchored to the
        // center of the viewport, it does not change viewport coordinates. As a result this
        // calculation needs to take the anchorType into account to calculate the correct end
        // of list item offset.
        val lastItemEndOffset =
            lastVisibleItem.startOffset(layoutInfo.anchorType) + lastVisibleItemSize
        val viewportEndOffset = layoutInfo.viewportSize.height / 2f
        // Coerce item size to at least 1 to avoid divide by zero for zero height items
        val lastVisibleItemFraction =
            (1f - (lastItemEndOffset - viewportEndOffset) / lastVisibleItemSize.coerceAtLeast(1))
                .coerceAtMost(1f)

        return lastVisibleItem.index.toFloat() + lastVisibleItemFraction
    }

    /**
     * Provide a float value that represents the index of first visible list item in a scaling lazy
     * column. The value should be in the range from [n,n+1] for a given index n, where n is the
     * index of the first visible item and a value of n represents that all of the item is visible
     * in the viewport and a value of n+1 means that only the very end|bottom of the list item is
     * visible at the start|top of the viewport.
     *
     * Note that decimal index calculations ignore spacing between list items both for determining
     * the number and the number of visible items.
     */
    private fun decimalFirstItemIndex(layoutInfo: ScalingLazyListLayoutInfo): Float {
        if (layoutInfo.visibleItemsInfo.isEmpty()) return 0f
        val firstVisibleItem = layoutInfo.visibleItemsInfo.first()
        val isFirstItem = firstVisibleItem.index == 0
        // If our visible item is first in the list, we set beforeFirstItemPadding to the padding
        // before the first item. Then we add it to the size of the first item in our calculations.
        val beforeFirstItemPadding =
            if (isFirstItem) layoutInfo.beforeContentPadding + layoutInfo.beforeAutoCenteringPadding
            else 0

        val firstItemStartOffset =
            firstVisibleItem.startOffset(layoutInfo.anchorType) - beforeFirstItemPadding
        val viewportStartOffset = -(layoutInfo.viewportSize.height / 2f)
        // Coerce item size to at least 1 to avoid divide by zero for zero height items
        val firstItemInvisibleFraction =
            ((viewportStartOffset - firstItemStartOffset) /
                    (firstVisibleItem.size + beforeFirstItemPadding).coerceAtLeast(1))
                .coerceAtLeast(0f)
        return firstVisibleItem.index.toFloat() + firstItemInvisibleFraction
    }
}

/**
 * An implementation of [IndicatorState] to display the amount and position of a
 * [TransformingLazyColumn] component via its [TransformingLazyColumnState].
 *
 * @param state the [TransformingLazyColumnState] to adapt.
 * @VisibleForTesting
 */
internal class TransformingLazyColumnStateAdapter(private val state: TransformingLazyColumnState) :
    IndicatorState {
    private var latestSizeFraction: Float = 0f
    private var previousItemsCount: Int = 0

    // TODO: b/368270238 - Fix calculation on a small content size.
    override val positionFraction: Float
        get() =
            with(state.layoutInfo) {
                if (visibleItems.isEmpty()) {
                    0f
                } else {
                    val decimalFirstItemIndex = decimalFirstItemIndex()
                    val decimalLastItemIndex = decimalLastItemIndex()

                    val decimalLastItemIndexDistanceFromEnd = totalItemsCount - decimalLastItemIndex

                    if (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd == 0.0f) {
                        0.0f
                    } else {
                        decimalFirstItemIndex /
                            (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd)
                    }
                }
            }

    // Represents the fraction of total items currently visible within the LazyColumn.
    // Initially calculated based on the visible items and updated only when the total number
    // of items in the LazyColumn changes.
    override val sizeFraction: Float
        get() =
            with(state.layoutInfo) {
                if (totalItemsCount == 0) return@with 0.0f

                if (previousItemsCount != totalItemsCount) {
                    previousItemsCount = totalItemsCount
                    val decimalFirstItemIndex = decimalFirstItemIndex()
                    val decimalLastItemIndex = decimalLastItemIndex()

                    latestSizeFraction =
                        ((decimalLastItemIndex - decimalFirstItemIndex) / totalItemsCount.toFloat())
                            .coerceIn(minSizeFraction, maxSizeFraction)
                }
                return@with latestSizeFraction
            }

    override fun hashCode(): Int {
        return state.hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return (other as? TransformingLazyColumnStateAdapter)?.state == state
    }

    private fun TransformingLazyColumnLayoutInfo.decimalLastItemIndex(): Float =
        visibleItems.lastOrNull()?.let { lastVisibleItem ->
            val isLastItem = lastVisibleItem.index == state.layoutInfo.totalItemsCount - 1
            val extraPadding = if (isLastItem) state.layoutInfo.afterContentPadding else 0

            // If our visible item is last in the list, we add afterContentPadding to its size
            val lastVisibleItemSize =
                (viewportSize.height - lastVisibleItem.offset).coerceIn(
                    0,
                    lastVisibleItem.transformedHeight + extraPadding
                )

            // Coerce item size to at least 1 to avoid divide by zero for zero height items
            val lastVisibleItemFraction =
                lastVisibleItemSize.toFloat() /
                    (lastVisibleItem.transformedHeight + extraPadding).coerceAtLeast(1).toFloat()

            return lastVisibleItem.index.toFloat() + lastVisibleItemFraction
        } ?: 0f

    private fun TransformingLazyColumnLayoutInfo.decimalFirstItemIndex(): Float =
        visibleItems.firstOrNull()?.let { firstVisibleItem ->
            val isFirstItem = firstVisibleItem.index == 0
            val extraPadding = if (isFirstItem) state.layoutInfo.beforeContentPadding else 0

            // If our visible item is first in the list, we subtract beforeFirstItemPadding from its
            // offset.
            val firstVisibleItemSize =
                (firstVisibleItem.offset - extraPadding).coerceAtMost(0).toFloat()

            // Coerce item size to at least 1 to avoid divide by zero for zero height items
            val firstVisibleItemFraction =
                firstVisibleItemSize /
                    (firstVisibleItem.transformedHeight + extraPadding).coerceAtLeast(1).toFloat()
            return firstVisibleItem.index.toFloat() - firstVisibleItemFraction
        } ?: 0f
}

/**
 * An implementation of [IndicatorState] to display the amount and position of a [LazyColumn]
 * component via its [LazyListState].
 *
 * @param state the [LazyListState] to adapt.
 * @VisibleForTesting
 */
internal class LazyColumnStateAdapter(private val state: LazyListState) : IndicatorState {
    private var latestSizeFraction: Float = 0f
    private var previousItemsCount: Int = 0

    // TODO: b/368270238 - Fix calculation on a small content size.
    override val positionFraction: Float
        get() {
            return if (state.layoutInfo.visibleItemsInfo.isEmpty()) {
                0.0f
            } else {
                val decimalFirstItemIndex = decimalFirstItemIndex()
                val decimalLastItemIndex = decimalLastItemIndex()

                val decimalLastItemIndexDistanceFromEnd =
                    state.layoutInfo.totalItemsCount - decimalLastItemIndex

                if (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd == 0.0f) {
                    0.0f
                } else {
                    decimalFirstItemIndex /
                        (decimalFirstItemIndex + decimalLastItemIndexDistanceFromEnd)
                }
            }
        }

    // Represents the fraction of total items currently visible within the LazyColumn.
    // Initially calculated based on the visible items and updated only when the total number
    // of items in the LazyColumn changes.
    override val sizeFraction: Float
        get() {
            val layoutInfo: LazyListLayoutInfo = state.layoutInfo

            if (layoutInfo.totalItemsCount == 0) return 0.0f

            if (previousItemsCount != layoutInfo.totalItemsCount) {
                previousItemsCount = layoutInfo.totalItemsCount
                val decimalFirstItemIndex = decimalFirstItemIndex()
                val decimalLastItemIndex = decimalLastItemIndex()

                latestSizeFraction =
                    ((decimalLastItemIndex - decimalFirstItemIndex) /
                            layoutInfo.totalItemsCount.toFloat())
                        .coerceIn(minSizeFraction, maxSizeFraction)
            }

            return latestSizeFraction
        }

    override fun hashCode(): Int {
        return state.hashCode()
    }

    override fun equals(other: Any?): Boolean {
        return (other as? LazyColumnStateAdapter)?.state == state
    }

    private fun decimalLastItemIndex(): Float {
        if (state.layoutInfo.visibleItemsInfo.isEmpty()) return 0f
        val lastVisibleItem = state.layoutInfo.visibleItemsInfo.last()
        val isLastItem = lastVisibleItem.index == state.layoutInfo.totalItemsCount - 1
        val lastVisibleItemSize =
            lastVisibleItem.size + (if (isLastItem) state.layoutInfo.afterContentPadding else 0)
        // Coerce item sizes to at least 1 to avoid divide by zero for zero height items
        val lastVisibleItemOffset =
            (state.layoutInfo.viewportEndOffset - lastVisibleItem.offset)
                .coerceAtMost(lastVisibleItemSize)
                .coerceAtLeast(1)
        return lastVisibleItem.index.toFloat() +
            lastVisibleItemOffset.toFloat() / lastVisibleItemSize.coerceAtLeast(1).toFloat()
    }

    private fun decimalFirstItemIndex(): Float {
        if (state.layoutInfo.visibleItemsInfo.isEmpty()) return 0f
        val firstVisibleItem = state.layoutInfo.visibleItemsInfo.first()
        val isFirstItem = firstVisibleItem.index == 0
        // If our visible item is first in the list, we set beforeFirstItemPadding to the padding
        // before the first item. Then we add it to the size of the first item in our calculations.
        val beforeFirstItemPadding = (if (isFirstItem) state.layoutInfo.beforeContentPadding else 0)
        val firstItemOffset =
            firstVisibleItem.offset - state.layoutInfo.viewportStartOffset - beforeFirstItemPadding

        // Coerce item size to at least 1 to avoid divide by zero for zero height items
        return firstVisibleItem.index.toFloat() -
            firstItemOffset.coerceAtMost(0).toFloat() /
                (firstVisibleItem.size + beforeFirstItemPadding).coerceAtLeast(1).toFloat()
    }
}
private fun ScalingLazyListItemInfo.startOffset(anchorType: ScalingLazyListAnchorType) =
    offset -
        if (anchorType == ScalingLazyListAnchorType.ItemCenter) {
            (size / 2f)
        } else {
            0f
        }
