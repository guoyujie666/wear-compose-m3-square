/*
 * Copyright 2023 The Android Open Source Project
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
// Modified for wear-compose-m3-square: isolated alpha33 six-dot window; independent of internal Wear APIs.

package io.github.guoyujie666.wearsquare

import androidx.compose.ui.util.lerp

private fun inverseLerp(a: Float, b: Float, x: Float) = ((x - a) / (b - a)).coerceIn(0f, 1f)

internal class PagesState(
    val totalPages: Int,
    val pagesOnScreen: Int,
    val smallIndicatorSizeFraction: Float,
    val shrinkThresholdStart: Float,
    val shrinkThresholdEnd: Float
) {
    private val dotsCount = pagesOnScreen + 1
    private val spacersCount = pagesOnScreen + 2

    internal var smoothProgress = 0f
        private set
    // An offset in pages, basically meaning how many pages are hidden to the left.
    private var hiddenPagesToTheLeft = 0

    // Current visible position on the screen.
    var visibleDotIndex = 0
        private set

    // Sizes and alphas of all indicators on the screen. These parameters depend on the currently
    // selected page, and how many pages are at the front and at the back of the selected page.
    val indicatorsAlpha = FloatArray(dotsCount)
    val indicatorsSizeRatio = FloatArray(dotsCount)

    // Sizes of the spacers between dots
    val spacersSizeRatio = FloatArray(spacersCount)

    // Main function responsible for recalculation of all parameters based on [selectedPage] and
    // [offset] parameters
    fun recalculateState(selectedPage: Int, offset: Float) {
        val pageWithOffset = selectedPage.toDouble() + offset.toDouble()
        // Calculating offsetInPages relating to the [selectedPage].

        // For example, for [selectedPage] = 4 we will see this picture :
        // O O O O X o. [offsetInPages] will be 0.
        // But when [selectedPage] will be incremented to 5, it will be seen as
        // o O O O X o, with [offsetInPages] = 1
        if (selectedPage > hiddenPagesToTheLeft + pagesOnScreen - 2) {
            // Set an offset as a difference between current page and pages on the screen,
            // except if this is not the last page - then offsetInPages is not changed
            hiddenPagesToTheLeft =
                (selectedPage - (pagesOnScreen - 2)).coerceAtMost(totalPages - pagesOnScreen)
        } else if (pageWithOffset <= hiddenPagesToTheLeft) {
            hiddenPagesToTheLeft = (selectedPage - 1).coerceAtLeast(0)
        }

        // Condition for scrolling to the right. A smooth scroll to the right is only triggered
        // when we have more than 2 pages to the right, and currently we're on the right edge.
        // For example -> o O O O X o -> a small "o" shows that there're more pages to the right
        val scrolledToTheRight =
            pageWithOffset > hiddenPagesToTheLeft + pagesOnScreen - 2 &&
                pageWithOffset < totalPages - 2

        // Condition for scrolling to the left. A smooth scroll to the left is only triggered
        // when we have more than 2 pages to the left, and currently we're on the left edge.
        // For example -> o X O O O o -> a small "o" shows that there're more pages to the left
        val scrolledToTheLeft = pageWithOffset > 1 && pageWithOffset < hiddenPagesToTheLeft + 1

        smoothProgress = if (scrolledToTheLeft || scrolledToTheRight) offset else 0f

        // Calculating alphas of indicators
        for (i in indicatorsAlpha.indices) {
            indicatorsAlpha[i] =
                when (i) {
                    0 -> 1 - smoothProgress
                    dotsCount - 1 -> smoothProgress
                    else -> 1f
                }
        }

        // Calculating spacer sizes between indicators
        for (i in spacersSizeRatio.indices) {
            spacersSizeRatio[i] =
                when (i) {
                    0 -> 1 - smoothProgress
                    spacersCount - 1 -> smoothProgress
                    else -> 1f
                }
        }

        // Calculating indicator sizes
        for (i in indicatorsSizeRatio.indices) {
            indicatorsSizeRatio[i] =
                when (i) {
                    // Depending on offsetInPages we'll either show a shrinked first indicator, or
                    // full-size indicator
                    0 -> {
                        if (
                            hiddenPagesToTheLeft == 0 ||
                                hiddenPagesToTheLeft == 1 && scrolledToTheLeft
                        ) {
                            1 - smoothProgress
                        } else {
                            smallIndicatorSizeFraction * (1 - smoothProgress)
                        }
                    }
                    1 -> 1 - (1 - smallIndicatorSizeFraction) * smoothProgress
                    dotsCount - 2 -> {
                        if (scrolledToTheRight || scrolledToTheLeft) {
                            lerp(smallIndicatorSizeFraction, 1f, smoothProgress)
                        } else if (hiddenPagesToTheLeft < totalPages - pagesOnScreen)
                            smallIndicatorSizeFraction
                        else 1f
                    }
                    // Depending on offsetInPages and other parameters,the last indicator will be
                    // a fraction of a shrinked or full-size indicator.
                    dotsCount - 1 -> {
                        if (
                            hiddenPagesToTheLeft == totalPages - pagesOnScreen - 1 &&
                                scrolledToTheRight ||
                                hiddenPagesToTheLeft == totalPages - pagesOnScreen &&
                                    scrolledToTheLeft
                        ) {
                            smoothProgress
                        } else {
                            smallIndicatorSizeFraction * smoothProgress
                        }
                    }
                    else -> 1f
                }
        }

        // A visibleDot represents a currently selected page on the screen
        // As we scroll to the left, we add an invisible indicator to the left, shifting all other
        // indicators to the right. The shift is only possible when a visibleDot = 1,
        // thus we have to leave it at 1 as we always add a positive offset
        visibleDotIndex =
            (if (scrolledToTheLeft) 1 else selectedPage - hiddenPagesToTheLeft).coerceAtLeast(0)

        calculateAdjacentDotParameters(
            shrinkThresholdStart,
            shrinkThresholdEnd,
            visibleDotIndex,
            offset
        )
    }

    /**
     * This function calculates a size and alpha parameters of adjacent indicators to selected
     * indicator. It also modifies spacer sizes for properly placing adjacent indicators.
     */
    private fun calculateAdjacentDotParameters(
        shrinkThresholdStart: Float,
        shrinkThresholdEnd: Float,
        visibleDotIndex: Int,
        offset: Float
    ) {
        val shrinkFractionPrev =
            inverseLerp(1 - shrinkThresholdStart, 1 - shrinkThresholdEnd, offset)
        val shrinkFractionNext = inverseLerp(shrinkThresholdStart, shrinkThresholdEnd, offset)

        // We change the size of the current and next visible indicator.
        indicatorsSizeRatio[visibleDotIndex] *= (1 - shrinkFractionPrev)
        indicatorsSizeRatio[visibleDotIndex + 1] *= (1 - shrinkFractionNext)

        // We have one more spacer than indicators, so spacers[visibleDotIndex] represents a spacer
        // before selected indicator, and spacers[visibleDotIndex + 2] after selected indicator
        spacersSizeRatio[visibleDotIndex] = 1 - shrinkFractionPrev / 3
        spacersSizeRatio[visibleDotIndex + 1] = 1 + shrinkFractionNext / 3 + shrinkFractionPrev / 3
        spacersSizeRatio[visibleDotIndex + 2] = 1 - shrinkFractionNext / 3

        indicatorsAlpha[visibleDotIndex] *=
            inverseLerp(0f, 0.5f, indicatorsSizeRatio[visibleDotIndex])
        indicatorsAlpha[visibleDotIndex + 1] *=
            inverseLerp(0f, 0.5f, indicatorsSizeRatio[visibleDotIndex + 1])
    }
}
