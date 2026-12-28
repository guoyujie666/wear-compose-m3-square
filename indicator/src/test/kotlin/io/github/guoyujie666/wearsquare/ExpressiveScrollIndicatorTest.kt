package io.github.guoyujie666.wearsquare

import androidx.compose.animation.core.snap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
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

class SegmentGeometryTest {
    @Test fun adjacentSegmentsNeverOverlapAndHaveRequestedGap() {
        for (width in listOf(1f, 5f, 6f, 15f)) {
            for (height in listOf(1f, 10f, 58f, 100f)) {
                for (i in 0..100) {
                    val cut = height * i / 100f
                    val a = expressiveSegment(0f, cut, width, 3f)
                    val b = expressiveSegment(cut, height, width, 3f)
                    if (a != null) {
                        assertTrue(a.radius >= 0f && a.alphaFraction in 0f..1f)
                        assertTrue(a.firstCenter - a.radius >= -.0001f)
                        assertTrue(a.lastCenter + a.radius <= cut + .0001f)
                    }
                    if (b != null) {
                        assertTrue(b.radius >= 0f && b.alphaFraction in 0f..1f)
                        assertTrue(b.firstCenter - b.radius >= cut - .0001f)
                        assertTrue(b.lastCenter + b.radius <= height + .0001f)
                    }
                    if (a != null && b != null && a.alphaFraction == 1f && b.alphaFraction == 1f)
                        assertEquals(3f, (b.firstCenter - b.radius) - (a.lastCenter + a.radius), .0001f)
                }
            }
        }
        assertNull(expressiveSegment(4f,4f,5f,3f))
        assertNull(expressiveSegment(0f,1f,0f,3f))
    }
    @Test fun tinyTailTurnsIntoFadingDot() {
        val tiny = expressiveSegment(0f,2f,5f,3f)!!
        assertEquals(tiny.firstCenter, tiny.lastCenter)
        assertEquals(.25f, tiny.alphaFraction)
        assertEquals(.625f, tiny.radius)
        val limit = expressiveSegment(0f,8f,5f,3f)!!
        assertEquals(2.5f,limit.radius)
        assertEquals(1f,limit.alphaFraction)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w220dp-h260dp-notround-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ExpressiveScrollIndicatorTest {
    @get:Rule val ui = createComposeRule()
    private fun pixels(): PixelMap = ui.onNodeWithTag("surface").captureToImage().toPixelMap()
    // Indicator only: underlying scroll content is blank.
    private fun active(): List<Pair<Int,Int>> {
        val map=pixels()
        return buildList {
            for(y in 0 until map.height) for(x in 0 until map.width) {
                val c=map[x,y]
                if(c.red>.8f && c.green<.15f && c.blue<.15f) add(x to y)
            }
        }
    }
    private fun runs(c: PixelMap, x: Int): String = buildString {
        for(y in 0 until c.height) {
            val pixel=c[x,y]
            append(if(pixel.red>.65f && pixel.blue<.2f) 'R'
                else if(pixel.blue>.65f && pixel.red<.2f) 'B'
                else if(pixel.red>.1f || pixel.green>.1f || pixel.blue>.1f) '+' else '_')
        }
    }
    @Test fun middleHasThreeCapsulesLegacyHasContinuousTrackAndEdgesAreClean() {
        lateinit var scroll: ScrollState
        lateinit var scope: CoroutineScope
        var expressive by mutableStateOf(false)
        var rtl by mutableStateOf(false)
        ui.setContent {
            scroll=rememberScrollState()
            scope=rememberCoroutineScope()
            val colors = ScrollIndicatorColors(Color.Red, Color.Blue)
            CompositionLocalProvider(LocalLayoutDirection provides if(rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Box(Modifier.size(160.dp,180.dp).background(Color.Black).testTag("surface")) {
                    Column(Modifier.verticalScroll(scroll)) { Spacer(Modifier.size(100.dp,1200.dp)) }
                    if(expressive) ExpressiveScrollIndicator(scroll, colors=colors,positionAnimationSpec=snap())
                    else AdaptiveScrollIndicator(scroll, colors=colors,positionAnimationSpec=snap())
                }
            }
        }
        ui.runOnIdle { scope.launch { scroll.scrollTo(scroll.maxValue/2) } }
        ui.waitForIdle()
        val legacy = pixels()
        val x = active().map{it.first}.average().toInt()
        val old = runs(legacy,x).trim('_')
        assertTrue(old.contains("R"))
        assertFalse(old.contains("_"))
        ui.runOnIdle { expressive=true }
        val split = runs(pixels(),x).trim('_')
        assertTrue("Expected track-gap-thumb-gap-track, got $split", Regex("B+[+]*_+[+]*R+[+]*_+[+]*B+").containsMatchIn(split))
        val centerY = active().map{it.second}.average()
        ui.runOnIdle { rtl=true }
        assertTrue(active().map{it.first}.average()<12)
        assertEquals(centerY,active().map{it.second}.average(),1.0)
        ui.runOnIdle { rtl=false; scope.launch { scroll.scrollTo(0) } }
        ui.waitForIdle()
        val top=runs(pixels(),x).trim('_')
        assertTrue(top.startsWith("R") || top.startsWith("+R"))
        assertTrue(active().map{it.second}.average()<centerY)
        ui.runOnIdle { scope.launch { scroll.scrollTo(scroll.maxValue) } }
        ui.waitForIdle()
        val bottom=runs(pixels(),x).trim('_')
        assertTrue(bottom.endsWith("R") || bottom.endsWith("R+"))
        assertTrue(active().map{it.second}.average()>centerY)
        // No newly rendered legacy pixels when toggled back at the original position.
        ui.runOnIdle { expressive=false; scope.launch{ scroll.scrollTo(scroll.maxValue/2) } }
        ui.waitForIdle()
        assertEquals(old,runs(pixels(),x).trim('_'))
    }

    @Test @Config(sdk=[35],qualifiers="w220dp-h220dp-round-mdpi")
    fun roundExpressiveAndLegacyAreIdentical() {
        var expressive by mutableStateOf(false)
        lateinit var scroll: ScrollState
        lateinit var scope:CoroutineScope
        ui.setContent {
            scroll=rememberScrollState()
            scope=rememberCoroutineScope()
            Box(Modifier.size(180.dp).background(Color.Black).testTag("surface")) {
                Column(Modifier.verticalScroll(scroll)) { Spacer(Modifier.size(100.dp,1200.dp)) }
                if(expressive) ExpressiveScrollIndicator(scroll, colors=ScrollIndicatorColors(Color.Red,Color.Blue),positionAnimationSpec=snap())
                else AdaptiveScrollIndicator(scroll,colors=ScrollIndicatorColors(Color.Red,Color.Blue),positionAnimationSpec=snap())
            }
        }
        ui.runOnIdle{scope.launch{scroll.scrollTo(scroll.maxValue/2)}}
        ui.waitForIdle()
        val first=active()
        assertTrue(first.isNotEmpty())
        ui.runOnIdle { expressive=true }
        assertEquals(first,active())
    }
    @Test fun lazyAdaptersFollowRealSwipes() {
        var index by mutableIntStateOf(0)
        ui.setContent {
            Box(Modifier.size(160.dp,180.dp).background(Color.Black).testTag("surface")) {
                val colors=ScrollIndicatorColors(Color.Red,Color.Blue)
                when(index) {
                    0 -> {
                        val state=rememberLazyListState()
                        LazyColumn(state=state){items(80){Spacer(Modifier.size(100.dp,25.dp))}}
                        ExpressiveScrollIndicator(state,colors=colors,positionAnimationSpec=snap())
                    }
                    1 -> {
                        val state=rememberScalingLazyListState(initialCenterItemIndex=0)
                        ScalingLazyColumn(Modifier.fillMaxSize(),state=state){items(80){Spacer(Modifier.size(100.dp,25.dp))}}
                        ExpressiveScrollIndicator(state,colors=colors,positionAnimationSpec=snap())
                    }
                    else -> {
                        val state=rememberTransformingLazyColumnState()
                        TransformingLazyColumn(Modifier.fillMaxSize(),state=state){items(80){Spacer(Modifier.size(100.dp,25.dp))}}
                        ExpressiveScrollIndicator(state,colors=colors,positionAnimationSpec=snap())
                    }
                }
            }
        }
        repeat(3){i->
            ui.runOnIdle{index=i}
            val before=active().map{it.second}.average()
            ui.onNodeWithTag("surface").performTouchInput {swipeUp()}
            ui.waitForIdle()
            assertTrue("adapter $index failed",active().map{it.second}.average()>before)
        }
    }

    @Test fun themeUpdatesAndNonScrollableContentHidesIndicator() {
        var dark by mutableStateOf(true)
        var compact by mutableStateOf(false)
        var wanted = Color.Unspecified
        ui.setContent {
            val scheme = if(dark) ColorScheme(background=Color.Black,onBackground=Color.Red)
                         else ColorScheme(background=Color.White,onBackground=Color.Blue)
            MaterialTheme(colorScheme=scheme) {
                wanted = ScrollIndicatorDefaults.colors().indicatorColor
                val state=rememberScrollState()
                Box(Modifier.size(160.dp,180.dp).background(scheme.background).testTag("surface")) {
                    Column(Modifier.verticalScroll(state)) {
                        Spacer(Modifier.size(100.dp,if(compact) 6.dp else 1200.dp))
                    }
                    ExpressiveScrollIndicator(state,positionAnimationSpec=snap())
                }
            }
        }
        val darkPixel=pixels()[155,69]
        assertEquals(wanted.toArgb(), darkPixel.toArgb())
        ui.runOnIdle { dark=false }
        val lightPixel=pixels()[155,69]
        assertEquals(wanted.toArgb(), lightPixel.toArgb())
        assertNotEquals(darkPixel.toArgb(), lightPixel.toArgb())
        ui.runOnIdle { compact=true }
        assertEquals(Color.White.toArgb(),pixels()[155,69].toArgb())
    }
}
