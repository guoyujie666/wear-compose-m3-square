package io.github.guoyujie666.wearsquare.demo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import io.github.guoyujie666.wearsquare.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { IndicatorDemo() } }
    }
}

@Composable
private fun IndicatorDemo() {
    val pager = rememberPagerState { 12 }
    var shapeIndex by rememberSaveable { mutableIntStateOf(0) }
    var expressive by rememberSaveable { mutableStateOf(true) }
    val shape = ScreenShape.entries[shapeIndex]
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.background)) {
        HorizontalPager(state = pager) { p ->
            val list = rememberLazyListState()
            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), state = list,
                    contentPadding = PaddingValues(start = 28.dp, end = 28.dp, top = 52.dp, bottom = 34.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { Text("Page ${p + 1} / 12", color = colors.onBackground) }
                    items(65) { i -> Text("Row ${i + 1}", Modifier.padding(6.dp), color = colors.onBackground) }
                }
                if (expressive) ExpressiveScrollIndicator(list, shape = shape)
                else AdaptiveScrollIndicator(list, shape = shape)
            }
        }
        AdaptiveHorizontalPageIndicator(pager, shape = shape)
        // Keep the comparison switch reachable while the list remains scrolled.
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 12.dp)
                .background(colors.background, RoundedCornerShape(16.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(if (shape == ScreenShape.Rectangular) "Square" else shape.name, Modifier
                .background(colors.primaryContainer, RoundedCornerShape(12.dp))
                .clickable { shapeIndex = (shapeIndex + 1) % ScreenShape.entries.size }
                .padding(horizontal = 9.dp, vertical = 6.dp),
                color = colors.onPrimaryContainer,
                style = MaterialTheme.typography.labelSmall)
            Text(if (expressive) "Expressive" else "Legacy", Modifier
                .background(colors.primaryContainer, RoundedCornerShape(12.dp))
                .clickable { expressive = !expressive }
                .padding(horizontal = 9.dp, vertical = 6.dp),
                color = colors.onPrimaryContainer,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}
