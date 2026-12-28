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
// Modified for wear-compose-m3-square: forward-ported flat track, updated state and layout; see NOTICE.

package io.github.guoyujie666.wearsquare

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.material3.ScrollIndicator as NativeScrollIndicator
import androidx.wear.compose.material3.ScrollIndicatorColors
import androidx.wear.compose.material3.ScrollIndicatorDefaults

/** Full-parent overlay for ScrollState. Place after the scrollable inside a Box. */
@Composable
public fun AdaptiveScrollIndicator(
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
        FlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Full-parent overlay for LazyListState. Place after the scrollable inside a Box. */
@Composable
public fun AdaptiveScrollIndicator(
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
        FlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Full-parent overlay for ScalingLazyListState. Place after the scrollable inside a Box. */
@Composable
public fun AdaptiveScrollIndicator(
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
        FlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

/** Full-parent overlay for TransformingLazyColumnState. Place after the scrollable inside a Box. */
@Composable
public fun AdaptiveScrollIndicator(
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
        FlatScroll(adapter, state.canScrollForward, state.canScrollBackward, modifier, colors, reverseDirection, positionAnimationSpec)
    }
}

@Composable
private fun FlatScroll(
    state: IndicatorState, forward: Boolean, backward: Boolean, modifier: Modifier,
    colors: ScrollIndicatorColors, reverse: Boolean, spec: AnimationSpec<Float>,
) {
    if (!forward && !backward) return
    key(state) {
        val fraction by remember(state) { derivedStateOf { state.sizeFraction.coerceIn(0.3f, 0.7f) } }
        val progress by remember(state) { derivedStateOf { state.positionFraction.coerceIn(0f, 1f) } }
        val thumb by animateFloatAsState(fraction, spec, label = "Indicator size")
        val pos by animateFloatAsState(if (!backward) 0f else if (!forward) 1f else progress, spec, label = "Indicator position")
        val stroke = if (LocalConfiguration.current.screenWidthDp >= 225) 6.dp else 5.dp
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Canvas(Modifier.padding(end = 2.dp).size(stroke, 50.dp + stroke)) {
                val width = size.width
                val length = (size.height - width).coerceAtLeast(0f)
                val top = width / 2
                val proportion = thumb.coerceIn(0f, 1f)
                val start = (if (reverse) 1f - pos else pos).coerceIn(0f, 1f) * (1f - proportion)
                // The alpha33 rectangular design draws two overlapping round-capped strokes.
                // Its 3dp gap applies to arcs only, not to the straight track.
                drawLine(colors.trackColor, Offset(width/2, top), Offset(width/2, top + length), width, StrokeCap.Round)
                drawLine(colors.indicatorColor, Offset(width/2, top + length*start),
                    Offset(width/2, top + length*(start + proportion)), width, StrokeCap.Round)
            }
        }
    }
}
