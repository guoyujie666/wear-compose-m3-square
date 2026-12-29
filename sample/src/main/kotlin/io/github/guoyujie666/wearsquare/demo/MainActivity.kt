package io.github.guoyujie666.wearsquare.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.wear.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import io.github.guoyujie666.wearsquare.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { IndicatorDemo() } }
    }
}

@Composable
internal fun IndicatorDemo(safeInsets: WindowInsets = WindowInsets.safeDrawing) {
    val pager = rememberPagerState { 12 }
    var shapeIndex by rememberSaveable { mutableIntStateOf(0) }
    var expressive by rememberSaveable { mutableStateOf(true) }
    val shape = ScreenShape.entries[shapeIndex]
    val colors = MaterialTheme.colorScheme
    val edgeVisiblePages = remember { mutableStateMapOf<Int, Boolean>() }
    Box(Modifier.fillMaxSize().background(colors.background).windowInsetsPadding(safeInsets)) {
        HorizontalPager(state = pager) { p ->
            val list = rememberTransformingLazyColumnState()
            val lastItemVisible by remember(list) { derivedStateOf { list.layoutInfo.visibleItems.any { it.index == 36 } } }
            LaunchedEffect(p, lastItemVisible) { edgeVisiblePages[p] = lastItemVisible }
            var clicks by rememberSaveable { mutableIntStateOf(0) }
            ScreenScaffold(
                scrollState = list,
                edgeButton = {
                    AdaptiveEdgeButton(
                        onClick = { clicks++ },
                        shape = shape,
                        buttonSize = listOf(EdgeButtonSize.ExtraSmall, EdgeButtonSize.Small,
                            EdgeButtonSize.Medium, EdgeButtonSize.Large)[p % 4],
                    ) { Text(if (clicks == 0) "Finish" else "Finished ($clicks)") }
                },
                contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 64.dp),
                scrollIndicator = {
                    if (expressive) ExpressiveScrollIndicator(list, shape = shape)
                    else AdaptiveScrollIndicator(list, shape = shape)
                },
            ) { padding ->
                TransformingLazyColumn(
                    Modifier.fillMaxSize(), state = list,
                    contentPadding = padding,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    item { Text("Page ${p + 1} / 12", color = colors.onBackground) }
                    items(35) { i -> Text("Row ${i + 1}", Modifier.padding(6.dp), color = colors.onBackground) }
                    item { Text("Scroll to reveal the edge action", color = colors.onBackground) }
                }
            }
        }
        if (pager.isScrollInProgress || edgeVisiblePages[pager.currentPage] != true)
            AdaptiveHorizontalPageIndicator(pager, shape = shape)
        // Keep the comparison switch reachable while the list remains scrolled.
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 8.dp).testTag("demoControls")
                .background(colors.background, RoundedCornerShape(16.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(if (shape == ScreenShape.Rectangular) "Square" else shape.name, Modifier
                .background(colors.primaryContainer, RoundedCornerShape(12.dp))
                .testTag("shapeToggle").clickable(role = Role.Button) { shapeIndex = (shapeIndex + 1) % ScreenShape.entries.size }
                .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 9.dp, vertical = 6.dp),
                color = colors.onPrimaryContainer,
                style = MaterialTheme.typography.labelSmall)
            Text(if (expressive) "Expressive" else "Legacy", Modifier
                .background(colors.primaryContainer, RoundedCornerShape(12.dp))
                .testTag("styleToggle").clickable(role = Role.Button) { expressive = !expressive }
                .heightIn(min = 48.dp).wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 9.dp, vertical = 6.dp),
                color = colors.onPrimaryContainer,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}
