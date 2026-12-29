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

// Modified for wear-compose-m3-square: rectangular adaptation of the Wear M3 1.7.2
// EdgeButton height protocol, progressive morph, independent content/container fades,
// and content placement. Round rendering remains delegated to AndroidX. See UPSTREAM.md.

package io.github.guoyujie666.wearsquare

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextMotion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.material3.*
import kotlin.math.roundToInt

/**
 * The bottom-edge primary action on rectangular and round Wear devices.
 *
 * Use directly in ScreenScaffold's edgeButton slot (do not wrap in a fixed-height
 * Box). The intrinsic height advertises the full button size plus 3dp vertical
 * padding per side; the actual height follows the space below the last list item.
 * On round displays this is the native Wear EdgeButton with unchanged arguments.
 * On rectangular displays, a shallow 4dp horizontal inset and asymmetric rounded
 * corners hug the edge. The container fades over 4–30dp of available height,
 * while the content fades over 30–38dp and retains a stable layout as it shrinks.
 */
@Composable
public fun AdaptiveEdgeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: ScreenShape = ScreenShape.Auto,
    buttonSize: EdgeButtonSize = EdgeButtonSize.Small,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    border: BorderStroke? = null,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    if (shape.isRound()) {
        EdgeButton(onClick, modifier, buttonSize, enabled, colors, border, interactionSource, content)
        return
    }

    val (preferredHeight, maxLines) = when (buttonSize) {
        EdgeButtonSize.ExtraSmall -> 46.dp to 1
        EdgeButtonSize.Small -> 56.dp to 2
        EdgeButtonSize.Medium -> 70.dp to 2
        else -> 96.dp to 3
    }
    val density = LocalDensity.current
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    var measuredHeight by remember { mutableIntStateOf(0) }
    val interactive = with(density) { measuredHeight > 30.dp.roundToPx() }
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
    val containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor
    val reduceMotion = LocalReduceMotion.current
    // Compose's corner shape resolves the specified Dp radii against actual
    // measured height; as the container collapses it becomes a rounded strip.
    val edgeShape = remember {
        RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    }
    val clickable = if (interactive) Modifier.clickable(
        enabled = enabled, onClick = onClick, role = Role.Button,
        indication = ripple(), interactionSource = interactionSource,
    ) else Modifier.clearAndSetSemantics {}

    Layout(
        modifier = modifier
            .widthIn(max = screenWidth)
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 3.dp)
            .height(preferredHeight)
            .onSizeChanged { measuredHeight = it.height }
            .graphicsLayer { alpha = edgeFade(size.height, 4.dp.toPx(), 30.dp.toPx()) }
            .clip(edgeShape)
            .background(containerColor)
            .then(if (border != null) Modifier.border(border, edgeShape) else Modifier)
            .then(clickable),
        content = {
            CompositionLocalProvider(
                LocalContentColor provides contentColor,
                LocalTextConfiguration provides TextConfiguration(TextAlign.Center, TextOverflow.Ellipsis, maxLines),
            ) {
                ProvideTextStyle(MaterialTheme.typography.labelMedium.copy(
                    textAlign = TextAlign.Center,
                    textMotion = if (reduceMotion) TextMotion.Static else TextMotion.Animated,
                )) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        content = content,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        // The content is laid out at the full requested height, never rewrapped
        // per scroll frame. Only its layer is scaled/faded as the bottom opens.
        val sidePadding = 12.dp.roundToPx().coerceAtMost(width / 4)
        val topPadding = 6.dp.roundToPx()
        val bottomPadding = 8.dp.roundToPx()
        val childWidth = (width - 2 * sidePadding).coerceAtLeast(0)
        val childHeight = (preferredHeight.roundToPx() - topPadding - bottomPadding).coerceAtLeast(0)
        val placeable = measurables.single().measure(Constraints(maxWidth = childWidth, maxHeight = childHeight))
        val available = (height - topPadding - bottomPadding).coerceAtLeast(0)
        val scale = (available.toFloat() / placeable.height.coerceAtLeast(1)).coerceIn(0f, 1f)
        val alpha = edgeFade(height.toFloat(), 30.dp.toPx(), 38.dp.toPx())
        layout(width, height) {
            val y = ((height - placeable.height * scale + topPadding - bottomPadding) / 2)
                .roundToInt().coerceAtLeast(0)
            placeable.placeWithLayer((width - placeable.width) / 2, y) {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
                transformOrigin = TransformOrigin(.5f, 0f)
            }
        }
    }
}

private val edgeEasing = CubicBezierEasing(.25f, 0f, .75f, 1f)
internal fun edgeFade(height: Float, end: Float, start: Float): Float =
    edgeEasing.transform(((height - end) / (start - end)).coerceIn(0f, 1f))
