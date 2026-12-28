package io.github.guoyujie666.wearsquare

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

/** Auto uses Android's screen-shape flag, not the window aspect ratio. */
public enum class ScreenShape { Auto, Rectangular, Round }

@Composable
internal fun ScreenShape.isRound(): Boolean = when (this) {
    ScreenShape.Auto -> LocalConfiguration.current.isScreenRound
    ScreenShape.Rectangular -> false
    ScreenShape.Round -> true
}
