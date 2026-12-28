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
// Modified for wear-compose-m3-square: a linear interpretation of the 1.7.2 curved
// segment renderer (ScrollIndicator.kt), with independent flat geometry. See UPSTREAM.md.

package io.github.guoyujie666.wearsquare

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.min
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.ScrollIndicator as NativeScrollIndicator
import androidx.wear.compose.material3.ScrollIndicatorColors
import androidx.wear.compose.material3.ScrollIndicatorDefaults

/** Expressive segmented indicator for ScrollState. Place after the scrollable inside a Box. */
@Composable
public fun ExpressiveScrollIndicator(
    state: ScrollState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    colors: ScrollIndicatorColors = ScrollIndicatorDefaults.colors(),
    reverseDirection: Boolean = false,
    positionAnimationSpec: AnimationSpec<Float> = ScrollIndicatorDefaults.PositionAnimationSpec,
) {
    if (shape.isRound()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            key(state) { NativeScrollIndicator(state, Modifier, colors, reverseDirection, positionAnimationSpec) }
        }
    } else {
        val adapter = remember(state) { PixelScrollAdapter(state) }
        ExpressiveFlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Expressive segmented indicator for LazyListState. Place after the scrollable inside a Box. */
@Composable
public fun ExpressiveScrollIndicator(
    state: LazyListState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    colors: ScrollIndicatorColors = ScrollIndicatorDefaults.colors(),
    reverseDirection: Boolean = state.layoutInfo.reverseLayout,
    positionAnimationSpec: AnimationSpec<Float> = ScrollIndicatorDefaults.PositionAnimationSpec,
) {
    if (shape.isRound()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            key(state) { NativeScrollIndicator(state, Modifier, colors, reverseDirection, positionAnimationSpec) }
        }
    } else {
        val adapter = remember(state) { LazyColumnStateAdapter(state) }
        ExpressiveFlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Expressive segmented indicator for ScalingLazyListState. Place after the scrollable inside a Box. */
@Composable
public fun ExpressiveScrollIndicator(
    state: ScalingLazyListState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    colors: ScrollIndicatorColors = ScrollIndicatorDefaults.colors(),
    reverseDirection: Boolean = state.layoutInfo.reverseLayout,
    positionAnimationSpec: AnimationSpec<Float> = ScrollIndicatorDefaults.PositionAnimationSpec,
) {
    if (shape.isRound()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            key(state) { NativeScrollIndicator(state, Modifier, colors, reverseDirection, positionAnimationSpec) }
        }
    } else {
        val adapter = remember(state) { ScalingLazyColumnStateAdapter(state) }
        ExpressiveFlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Expressive segmented indicator for TransformingLazyColumnState. Place after the scrollable inside a Box. */
@Composable
public fun ExpressiveScrollIndicator(
    state: TransformingLazyColumnState,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    colors: ScrollIndicatorColors = ScrollIndicatorDefaults.colors(),
    reverseDirection: Boolean = state.layoutInfo.reverseLayout,
    positionAnimationSpec: AnimationSpec<Float> = ScrollIndicatorDefaults.PositionAnimationSpec,
) {
    if (shape.isRound()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            key(state) { NativeScrollIndicator(state, Modifier, colors, reverseDirection, positionAnimationSpec) }
        }
    } else {
        val adapter = remember(state) { TransformingLazyColumnStateAdapter(state) }
        ExpressiveFlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

@Composable
private fun ExpressiveFlatScroll(
    state: IndicatorState, forward: Boolean, backward: Boolean, modifier: Modifier,
    colors: ScrollIndicatorColors, reverse: Boolean, spec: AnimationSpec<Float>,
) {
    if (!forward && !backward) return
    key(state) {
        val fraction by remember(state) { derivedStateOf { state.sizeFraction.coerceIn(0.3f, 0.7f) } }
        val progress by remember(state) { derivedStateOf { state.positionFraction.coerceIn(0f, 1f) } }
        val effectiveSpec = if (LocalReduceMotion.current) snap() else spec
        val thumb by animateFloatAsState(fraction, effectiveSpec, label = "Expressive indicator size")
        val pos by animateFloatAsState(
            if (!backward) 0f else if (!forward) 1f else progress,
            effectiveSpec, label = "Expressive indicator position",
        )
        val stroke = if (LocalConfiguration.current.screenWidthDp >= 225) 6.dp else 5.dp
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            // Virtual partition includes one cap width and the physical gap (like the
            // curved indicator's total sweep). Insetting both ends by half the gap
            // gives the same visible 50dp + stroke as the legacy straight indicator.
            Canvas(Modifier.padding(end = 2.dp).size(stroke, 50.dp + stroke + 3.dp)) {
                val width = min(size.width, size.height)
                if (width <= 0f) return@Canvas
                val gap = 3.dp.toPx().coerceAtMost(size.height)
                val proportion = thumb.coerceIn(0f, 1f)
                val position = (if (reverse) 1f - pos else pos).coerceIn(0f, 1f)
                val start = size.height * position * (1f - proportion)
                val end = (start + size.height * proportion).coerceAtMost(size.height)
                val x = size.width / 2f
                drawLinearSegment(x, 0f, start, width, gap, colors.trackColor)
                drawLinearSegment(x, start, end, width, gap, colors.indicatorColor)
                drawLinearSegment(x, end, size.height, width, gap, colors.trackColor)
            }
        }
    }
}

/** The physical segment geometry is derived from the old angular renderer:
 * at least one stroke plus gap is needed for a capsule; smaller segments
 * become proportional fading dots. No stroke is drawn on top of another.
 */
internal data class LinearSegment(
    val firstCenter: Float,
    val lastCenter: Float,
    val radius: Float,
    val alphaFraction: Float,
)

internal fun expressiveSegment(
    start: Float,
    end: Float,
    width: Float,
    gap: Float,
): LinearSegment? {
    val span = end - start
    if (span <= 0f || width <= 0f) return null
    val gapSweep = width + gap
    if (span <= gapSweep) {
        val fraction = (span / gapSweep).coerceIn(0f, 1f)
        val center = start + span / 2f
        return LinearSegment(center, center, width / 2f * fraction, fraction)
    }
    // End-caps consume a complete stroke width in total. Leave another gap
    // width so that two adjacent full-size capsules have a genuine empty gap.
    return LinearSegment(start + gapSweep / 2f, end - gapSweep / 2f, width / 2f, 1f)
}

private fun DrawScope.drawLinearSegment(
    x: Float, start: Float, end: Float, width: Float, gap: Float, color: Color,
) {
    val segment = expressiveSegment(start, end, width, gap) ?: return
    val tint = color.copy(alpha = color.alpha * segment.alphaFraction)
    val first = Offset(x, segment.firstCenter)
    if (segment.firstCenter == segment.lastCenter) {
        drawCircle(tint, segment.radius, first)
    } else {
        drawLine(tint, first, Offset(x, segment.lastCenter), segment.radius * 2f, StrokeCap.Round)
    }
}
