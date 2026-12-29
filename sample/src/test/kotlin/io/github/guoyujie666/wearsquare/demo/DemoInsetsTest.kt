package io.github.guoyujie666.wearsquare.demo

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.MaterialTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h760dp-notround-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DemoInsetsTest {
    @get:Rule val ui = createComposeRule()

    @Test fun controlsStayBelowStatusBarAndBothReceiveTouch() {
        ui.setContent {
            MaterialTheme {
                IndicatorDemo(WindowInsets(top=42.dp, bottom=24.dp))
            }
        }
        val controls = ui.onNodeWithTag("demoControls").getUnclippedBoundsInRoot()
        assertTrue(controls.top >= 42.dp)
        assertTrue(controls.bottom < 120.dp)
        ui.onNodeWithTag("shapeToggle").assertTextEquals("Auto").performTouchInput { click() }
        ui.onNodeWithTag("shapeToggle").assertTextEquals("Square")
        ui.onNodeWithTag("styleToggle").assertTextEquals("Expressive").performTouchInput { click() }
        ui.onNodeWithTag("styleToggle").assertTextEquals("Legacy")
    }
}
