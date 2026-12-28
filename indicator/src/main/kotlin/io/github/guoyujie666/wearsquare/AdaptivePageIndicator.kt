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
// Modified for wear-compose-m3-square: linear geometry on a bounded canvas with native round delegation.

package io.github.guoyujie666.wearsquare

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.material3.HorizontalPageIndicator as NativeHorizontal
import androidx.wear.compose.material3.VerticalPageIndicator as NativeVertical
import androidx.wear.compose.material3.PageIndicatorDefaults
import kotlin.math.min

/** Full-parent overlay synchronized with the real Wear HorizontalPager, including partial swipes. */
@Composable
public fun AdaptiveHorizontalPageIndicator(
    state: PagerState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    selectedColor: Color = PageIndicatorDefaults.selectedColor,
    unselectedColor: Color = PageIndicatorDefaults.unselectedColor,
    backgroundColor: Color = PageIndicatorDefaults.backgroundColor,
) {
    if (state.pageCount <= 0) return
    if (shape.isRound()) NativeHorizontal(state, modifier, selectedColor, unselectedColor, backgroundColor)
    else LinearPages(state, modifier, true, selectedColor, unselectedColor, backgroundColor)
}

/** Full-parent overlay synchronized with the real Wear VerticalPager, including partial swipes. */
@Composable
public fun AdaptiveVerticalPageIndicator(
    state: PagerState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    selectedColor: Color = PageIndicatorDefaults.selectedColor,
    unselectedColor: Color = PageIndicatorDefaults.unselectedColor,
    backgroundColor: Color = PageIndicatorDefaults.backgroundColor,
) {
    if (state.pageCount <= 0) return
    if (shape.isRound()) NativeVertical(state, modifier, selectedColor, unselectedColor, backgroundColor)
    else LinearPages(state, modifier, false, selectedColor, unselectedColor, backgroundColor)
}

@Composable
private fun LinearPages(state: PagerState, modifier: Modifier, horizontal: Boolean,
    selected: Color, unselected: Color, background: Color) {
    val count = state.pageCount
    if (count < 1) return
    val slots = count.coerceAtMost(6)
    val model = remember(state, count) { PagesState(count, slots, .66f, .1f, .4f) }
    val span = (10 * slots + 2).dp
    Box(modifier.fillMaxSize(), contentAlignment = if (horizontal) Alignment.BottomCenter else Alignment.CenterEnd) {
        Canvas(if (horizontal) Modifier.padding(bottom = 2.dp).size(span, 12.dp)
               else Modifier.padding(end = 2.dp).size(12.dp, span)) {
            drawRoundRect(background, cornerRadius = CornerRadius(6.dp.toPx()))
            val step = 10.dp.toPx()
            val dot = 3.dp.toPx()
            val axis = if (horizontal) size.width else size.height
            val rtl = horizontal && layoutDirection == LayoutDirection.Rtl
            fun coord(x: Float): Offset {
                val s = if (rtl) axis - x else x
                return if (horizontal) Offset(s, center.y) else Offset(center.x, s)
            }
            if (count == 1) {
                drawCircle(selected, dot, center)
                return@Canvas
            }
            // Clamp the integer separately: a large virtual pager must not lose its fractional
            // swipe in float precision when starting near Int.MAX_VALUE / 2.
            val current = state.currentPage.coerceIn(0, count - 1)
            val offset = state.currentPageOffsetFraction.coerceIn(-.5f, .5f)
            val lower = (if (offset < 0) current - 1 else current).coerceIn(0, count-2)
            val fraction = (current - lower + offset).coerceIn(0f, 1f)
            model.recalculateState(lower, fraction)
            val left = 6.dp.toPx() - model.smoothProgress * step
            for (i in 0..slots) {
                val radius = dot * model.indicatorsSizeRatio[i]
                val alpha = model.indicatorsAlpha[i]
                if (radius > 0 && alpha > 0) drawCircle(unselected.copy(alpha = unselected.alpha * alpha), radius, coord(left + i*step))
            }
            val x = left + model.visibleDotIndex * step
            val a = coord(x + step * (2*fraction - 1).coerceAtLeast(0f))
            val b = coord(x + step * min(1f, 2*fraction))
            if (a == b) drawCircle(selected, dot, a) else drawLine(selected, a, b, 2*dot, StrokeCap.Round)
        }
    }
}
