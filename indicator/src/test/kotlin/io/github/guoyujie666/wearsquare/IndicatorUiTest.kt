package io.github.guoyujie666.wearsquare

import androidx.compose.animation.core.snap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.pager.PagerState
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w220dp-h260dp-notround-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IndicatorUiTest {
    @get:Rule val ui = createComposeRule()

    private fun activePixels(): List<Pair<Int,Int>> {
        val map = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        return buildList {
            for (y in 0 until map.height) for (x in 0 until map.width) {
                val c = map[x,y]
                if (c.red > .85f && c.green < .15f && c.blue < .15f) add(x to y)
            }
        }
    }
    private fun meanX() = activePixels().map { it.first }.average()
    private fun meanY() = activePixels().map { it.second }.average()

    @Test fun scrollingUpdatesPixelsAndMirrorsInRtl() {
        lateinit var list: LazyListState
        lateinit var scope: CoroutineScope
        var rtl by mutableStateOf(false)
        ui.setContent {
            scope = rememberCoroutineScope()
            CompositionLocalProvider(LocalLayoutDirection provides if(rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.size(160.dp, 180.dp).background(Color.Black).testTag("surface")) {
                    list = rememberLazyListState()
                    LazyColumn(state = list) { items(500) { Spacer(Modifier.size(100.dp, 22.dp)) } }
                    AdaptiveScrollIndicator(list, colors = ScrollIndicatorColors(Color.Red, Color.Blue), positionAnimationSpec = snap())
                }
            }
        }
        val start = meanY()
        assertTrue(meanX() > 145)
        ui.runOnIdle { scope.launch { list.scrollToItem(499) } }
        ui.waitForIdle()
        assertTrue("thumb must move down", meanY() > start + 25)
        ui.runOnIdle { rtl = true }
        assertTrue(meanX() < 12)
    }

    @Test fun emptyOrShortScrollDoesNotPretendToHaveProgress() {
        ui.setContent {
            Box(Modifier.size(160.dp).background(Color.White).testTag("surface")) {
                val state = rememberScrollState()
                Column(Modifier.verticalScroll(state)) { Spacer(Modifier.height(12.dp)) }
                AdaptiveScrollIndicator(state, colors = ScrollIndicatorColors(Color.Red,Color.Blue))
            }
        }
        assertTrue(activePixels().isEmpty())
    }

    @Test fun partialSwipeStretchesThenSettlesAndSinglePageHasOneDot() {
        lateinit var pager: PagerState
        lateinit var scope: CoroutineScope
        var count by mutableIntStateOf(3)
        var rtl by mutableStateOf(false)
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.size(180.dp, 160.dp).background(Color.White).testTag("surface")) {
                    scope = rememberCoroutineScope()
                    pager = rememberPagerState { count }
                    // Use a real laid-out pager. Indicator must never absorb its touch events.
                    androidx.wear.compose.foundation.pager.HorizontalPager(state = pager) { Spacer(Modifier.fillMaxSize()) }
                    AdaptiveHorizontalPageIndicator(pager, selectedColor = Color.Red, unselectedColor = Color.Blue, backgroundColor = Color.Black)
                }
            }
        }
        val start = meanX()
        val restingPixels = activePixels().size
        ui.runOnIdle { scope.launch { pager.scrollToPage(0, .5f) } }
        ui.waitForIdle()
        assertTrue(activePixels().size > restingPixels * 1.4)
        ui.runOnIdle { scope.launch { pager.scrollToPage(2) } }
        ui.waitForIdle()
        assertTrue(meanX() > start + 15)
        ui.runOnIdle { rtl = true }
        assertEquals(start, meanX(), 1.0)
        ui.runOnIdle { count = 1 }
        ui.waitForIdle()
        assertEquals(89.5, meanX(), 1.0)
        ui.runOnIdle { count = 0 }
        assertTrue(activePixels().isEmpty())
    }

    @Test fun verticalIndicatorRemainsAtLogicalEnd() {
        ui.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.size(120.dp, 180.dp).background(Color.Black).testTag("surface")) {
                    AdaptiveVerticalPageIndicator(rememberPagerState { 4 }, selectedColor = Color.Red, backgroundColor = Color.Blue)
                }
            }
        }
        assertTrue(meanX() < 12)
        assertTrue(meanY() in 68.0..82.0)
        ui.onAllNodes(hasClickAction()).assertCountEquals(0)
    }

    @Test @Config(sdk = [35], qualifiers = "w220dp-h220dp-round-mdpi")
    fun autoRoundMatchesExplicitNative() {
        var native by mutableStateOf(false)
        ui.setContent {
            val state = rememberPagerState(2) { 8 }
            Box(Modifier.size(180.dp).background(Color.Black).testTag("surface")) {
                if (native) HorizontalPageIndicator(state, selectedColor = Color.Red)
                else AdaptiveHorizontalPageIndicator(state, selectedColor = Color.Red)
            }
        }
        val fromLibrary = activePixels()
        assertTrue(fromLibrary.isNotEmpty())
        ui.runOnIdle { native = true }
        assertEquals(fromLibrary, activePixels())
    }

    @Test fun wearListsUseRealVisibleItemsAndAllowTouchThroughOverlay() {
        var transform by mutableStateOf(false)
        ui.setContent {
            Box(Modifier.size(160.dp, 180.dp).background(Color.Black).testTag("surface")) {
                if (transform) {
                    val state = rememberTransformingLazyColumnState()
                    TransformingLazyColumn(Modifier.fillMaxSize(), state = state) {
                        items(50) { Spacer(Modifier.fillMaxWidth().height(25.dp)) }
                    }
                    AdaptiveScrollIndicator(state, colors = ScrollIndicatorColors(Color.Red, Color.Blue), positionAnimationSpec = snap())
                } else {
                    val state = rememberScalingLazyListState(initialCenterItemIndex = 0)
                    ScalingLazyColumn(Modifier.fillMaxSize(), state = state) {
                        items(50) { Spacer(Modifier.fillMaxWidth().height(25.dp)) }
                    }
                    AdaptiveScrollIndicator(state, colors = ScrollIndicatorColors(Color.Red, Color.Blue), positionAnimationSpec = snap())
                }
            }
        }
        repeat(2) {
            val before = meanY()
            ui.onNodeWithTag("surface").performTouchInput { swipeUp() }
            ui.waitForIdle()
            assertTrue("Wear list thumb did not follow swipe. transforming=$transform", meanY() > before)
            ui.runOnIdle { transform = true }
        }
    }

    @Test fun changingThemeRecolorsTheDefaultSelectedDot() {
        var dark by mutableStateOf(true)
        ui.setContent {
            val scheme = if (dark) ColorScheme(background = Color.Black, onBackground = Color.Red)
                         else ColorScheme(background = Color.White, onBackground = Color.Blue)
            MaterialTheme(colorScheme = scheme) {
                Box(Modifier.size(180.dp, 160.dp).background(scheme.background).testTag("surface")) {
                    AdaptiveHorizontalPageIndicator(rememberPagerState { 1 })
                }
            }
        }
        assertTrue(activePixels().isNotEmpty())
        ui.runOnIdle { dark = false }
        val img = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        assertEquals(Color.Blue.toArgb(), img[90, 152].toArgb())
    }

    @Test fun pixelScrollStateAcceptsReverseAndUpdatesMidList() {
        lateinit var scope: CoroutineScope
        lateinit var state: ScrollState
        ui.setContent {
            scope = rememberCoroutineScope()
            state = rememberScrollState()
            Box(Modifier.size(150.dp, 160.dp).background(Color.Black).testTag("surface")) {
                Column(Modifier.verticalScroll(state, reverseScrolling = true)) {
                    Spacer(Modifier.size(100.dp, 1200.dp))
                }
                AdaptiveScrollIndicator(state, colors = ScrollIndicatorColors(Color.Red, Color.Blue),
                    reverseDirection = true, positionAnimationSpec = snap())
            }
        }
        val atStart = meanY()
        ui.runOnIdle { scope.launch { state.scrollTo(state.maxValue / 2) } }
        ui.waitForIdle()
        assertTrue(meanY() < atStart - 10)
    }
}
