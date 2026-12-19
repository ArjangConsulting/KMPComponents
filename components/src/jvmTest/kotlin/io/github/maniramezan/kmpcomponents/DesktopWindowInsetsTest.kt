package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Pins the desktop behavior docs/forms-and-dialogs.md describes: desktop reports no soft keyboard or
// safe-drawing insets, so imePadding() and ThemeDialog's keyboard handling have nothing to react to.
@OptIn(ExperimentalTestApi::class)
class DesktopWindowInsetsTest {
    @Test
    fun `desktop reports zero ime and safe drawing insets`() = runDesktopComposeUiTest(width = 480, height = 320) {
        var sides = emptyList<Int>()
        setContent {
            val density = LocalDensity.current
            val direction = LocalLayoutDirection.current
            sides = listOf(WindowInsets.ime, WindowInsets.safeDrawing).flatMap {
                listOf(
                    it.getLeft(density, direction),
                    it.getTop(density),
                    it.getRight(density, direction),
                    it.getBottom(density),
                )
            }
        }
        waitForIdle()
        assertEquals(List(8) { 0 }, sides)
    }
}
