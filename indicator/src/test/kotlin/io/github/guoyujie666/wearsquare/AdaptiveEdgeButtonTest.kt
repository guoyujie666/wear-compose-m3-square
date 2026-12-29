package io.github.guoyujie666.wearsquare

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.LocalReduceMotion
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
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

class EdgeFadeTest {
    @Test fun fadePhasesAreBoundedSeparateAndMonotonic() {
        for ((end, start) in listOf(4f to 30f, 30f to 38f)) {
            assertEquals(0f, edgeFade(0f, end, start))
            assertEquals(0f, edgeFade(end, end, start))
            assertEquals(1f, edgeFade(start, end, start))
            assertEquals(.5f, edgeFade((end+start)/2, end, start), .001f)
            var previous = 0f
            for (height in 0..100) {
                val next = edgeFade(height.toFloat(), end, start)
                assertTrue(next in previous..1f)
                previous = next
            }
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w220dp-h260dp-notround-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AdaptiveEdgeButtonTest {
    @get:Rule val ui = createComposeRule()

    @Test fun sizesMatchNativeIntrinsicAndCornerTreatmentFollowsShortHeight() {
        val sizes = listOf(EdgeButtonSize.ExtraSmall, EdgeButtonSize.Small,
            EdgeButtonSize.Medium, EdgeButtonSize.Large)
        var index by mutableIntStateOf(0)
        var limit by mutableStateOf(120.dp)
        ui.setContent {
            MaterialTheme {
                Box(Modifier.size(200.dp, limit).background(Color.Black).testTag("surface")) {
                    Box(Modifier.testTag("buttonSlot")) {
                        AdaptiveEdgeButton({}, Modifier.testTag("edge"), ScreenShape.Rectangular,
                            sizes[index], colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                            Box(Modifier.size(14.dp).background(Color.Green))
                        }
                    }
                }
            }
        }
        for ((i,h) in listOf(52,62,76,102).withIndex()) {
            ui.runOnIdle { index=i }
            ui.onNodeWithTag("buttonSlot").assertHeightIsEqualTo(h.dp)
            ui.onNodeWithTag("edge").assertHeightIsEqualTo((h-6).dp)
        }
        ui.runOnIdle { index=1 }
        val full = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        assertTrue("broad square bottom", full[10,40].red > .8f)
        assertTrue("rounded top corner", full[4,3].red < .2f)
        assertTrue("inset prevents edge clipping", full[0,30].red < .2f)
        ui.runOnIdle { limit = 32.dp }
        ui.onNodeWithTag("buttonSlot").assertHeightIsEqualTo(32.dp)
        val partial = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        assertTrue(partial[100,16].red > .3f)
        assertTrue("hidden foreground", partial[100,16].green < .1f)
        ui.runOnIdle { limit = 9.dp }
        val tiny = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        assertTrue(tiny[100,4].red < .1f)
    }

    @Test fun narrowRtlLongTextDisabledAndInteractionSource() {
        var enabled by mutableStateOf(true)
        var clicks = 0
        lateinit var source: MutableInteractionSource
        val interactions = mutableListOf<Any>()
        ui.setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                    LocalReduceMotion provides true) {
                    source = remember { MutableInteractionSource() }
                    LaunchedEffect(source) { source.interactions.collect { interactions += it } }
                    Box(Modifier.width(88.dp)) {
                        AdaptiveEdgeButton({ clicks++ }, Modifier.testTag("click"),
                            ScreenShape.Rectangular, EdgeButtonSize.ExtraSmall, enabled,
                            border = BorderStroke(1.dp, Color.White), interactionSource = source) {
                            Text("عنوان طويل للغاية — a very long action label")
                        }
                    }
                }
            }
        }
        ui.onNodeWithTag("click").assertIsEnabled().performTouchInput { click() }
        ui.runOnIdle {
            assertEquals(1,clicks)
            assertTrue(interactions.any { it is PressInteraction.Press })
            assertTrue(interactions.any { it is PressInteraction.Release })
            enabled = false
        }
        ui.onNodeWithTag("click").assertIsNotEnabled().performTouchInput { click() }
        ui.runOnIdle { assertEquals(1,clicks) }
    }

    @Test fun realScaffoldListRevealsTheBottomActionAndScrollsItAway() {
        lateinit var state: TransformingLazyColumnState
        lateinit var scope: CoroutineScope
        var clicks=0
        ui.setContent {
            MaterialTheme {
                state = rememberTransformingLazyColumnState()
                scope = rememberCoroutineScope()
                ScreenScaffold(
                    scrollState = state,
                    modifier = Modifier.fillMaxSize().background(Color.Black).testTag("surface"),
                    edgeButton = {
                        AdaptiveEdgeButton({ clicks++ }, Modifier.testTag("action"),
                            ScreenShape.Rectangular, colors = ButtonDefaults.buttonColors(containerColor=Color.Red)) {
                            Text("Finish")
                        }
                    },
                    contentPadding = PaddingValues(8.dp),
                    scrollIndicator = null,
                ) { padding ->
                    TransformingLazyColumn(Modifier.fillMaxSize().testTag("list"),
                        state=state, contentPadding=padding) {
                        items(20) { Text("Item $it", Modifier.height(44.dp)) }
                    }
                }
            }
        }
        fun redBottomPixels(): Int {
            val map = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
            return (map.height-65 until map.height).sumOf { y ->
                (0 until map.width).count { x -> val c=map[x,y]; c.red>.8f && c.green<.1f && c.blue<.1f }
            }
        }
        assertEquals(0, redBottomPixels())
        ui.runOnIdle { scope.launch { state.scrollToItem(19) } }
        // Actual user scrolling supplies the final remainder of the list.
        repeat(2) { ui.onNodeWithTag("list").performTouchInput { swipeUp(durationMillis=400) } }
        ui.waitForIdle()
        assertTrue("end of real list exposes full red container", redBottomPixels() > 3000)
        ui.onNodeWithTag("action").assertHeightIsEqualTo(56.dp).performTouchInput { click() }
        ui.runOnIdle { assertEquals(1,clicks); scope.launch { state.scrollToItem(0) } }
        ui.waitForIdle()
        assertEquals(0, redBottomPixels())
    }

    @Test fun forcedRoundDelegatesIdenticalNativeGeometry() {
        var native by mutableStateOf(false)
        ui.setContent {
            MaterialTheme {
                Box(Modifier.size(200.dp,70.dp).background(Color.Black).testTag("surface")) {
                    val color=ButtonDefaults.buttonColors(containerColor=Color.Red)
                    if (native) EdgeButton({}, colors=color) { Spacer(Modifier.size(10.dp)) }
                    else AdaptiveEdgeButton({},shape=ScreenShape.Round, colors=color) { Spacer(Modifier.size(10.dp)) }
                }
            }
        }
        val a=ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        ui.runOnIdle { native=true }
        val b=ui.onNodeWithTag("surface").captureToImage().toPixelMap()
        for(y in 0 until a.height) for(x in 0 until a.width) assertEquals(a[x,y],b[x,y])
    }
}
