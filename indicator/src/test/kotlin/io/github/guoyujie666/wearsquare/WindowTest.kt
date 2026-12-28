package io.github.guoyujie666.wearsquare

import org.junit.Assert.*
import org.junit.Test

class WindowTest {
    @Test fun denseListsAndExtremesStayWithinSixSlots() {
        for (n in listOf(2, 3, 6, 7, 1000, Int.MAX_VALUE)) {
            val slots = n.coerceAtMost(6)
            val model = PagesState(n, slots, .66f, .1f, .4f)
            for (page in listOf(0, (n-1)/2, n-2, 0)) {
                for (offset in listOf(0f, .2f, .5f, .75f, 1f)) {
                    model.recalculateState(page, offset)
                    assertTrue(model.visibleDotIndex in 0 until slots)
                    assertTrue(model.indicatorsAlpha.all { it in 0f..1f })
                    assertTrue(model.indicatorsSizeRatio.all { it in 0f..1f })
                    assertEquals(slots + 1, model.indicatorsAlpha.size)
                }
            }
        }
    }

    @Test fun windowSlidesAndShortensOuterDot() {
        val m = PagesState(25, 6, .66f, .1f, .4f)
        m.recalculateState(0, 0f)
        assertEquals(.66f, m.indicatorsSizeRatio[5], .001f)
        m.recalculateState(4, .4f)
        assertEquals(.4f, m.smoothProgress, .001f)
        m.recalculateState(23, 1f)
        assertEquals(.66f, m.indicatorsSizeRatio[0], .001f)
        assertEquals(4, m.visibleDotIndex)
    }
}
