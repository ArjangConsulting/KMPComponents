package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// Desktop-sized checks for the slot-based ThemeDialog: reachable actions at small heights and
// distinct button emphasis.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogContentDesktopTest {
    @Test
    fun `dialog owned scroll keeps actions reachable and the whole body scrollable at a small height`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = SMALL_HEIGHT) {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = "Long form",
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction("Done", {}),
                        dismissAction = ThemeDialogAction("Cancel", {}),
                    ) { repeat(ROWS) { Text("Row $it") } }
                }
            }
            onNodeWithText("Long form").assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
            onNodeWithText("Cancel").assertIsDisplayed()
            onNodeWithText("Row ${ROWS - 1}").performScrollTo().assertIsDisplayed()
            onNodeWithText("Done").assertIsDisplayed()
        }

    @Test
    fun `dialog owned scroll keeps actions reachable at double font scale and a small height`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = SMALL_HEIGHT) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                    KmpTheme {
                        ThemeDialog(
                            title = "Long form",
                            onDismissRequest = {},
                            confirmAction = ThemeDialogAction("Done", {}),
                            dismissAction = ThemeDialogAction("Cancel", {}),
                        ) { repeat(ROWS) { Text("Row $it") } }
                    }
                }
            }
            onNodeWithText("Done").assertIsDisplayed()
            onNodeWithText("Cancel").assertIsDisplayed()
            onNodeWithText("Row ${ROWS - 1}").performScrollTo().assertIsDisplayed()
        }

    // A landscape phone with the soft keyboard open leaves roughly this much height for the dialog.
    @Test
    fun `dialog owned scroll keeps actions reachable at a height too small for title body and actions`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = TIGHT_HEIGHT) {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = "Add endpoint",
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction("Save", {}),
                        dismissAction = ThemeDialogAction("Cancel", {}),
                    ) {
                        FormTextField(value = "", onValueChange = {}, label = "Host")
                        Text("Last row")
                    }
                }
            }
            onNodeWithText("Save").assertIsDisplayed()
            onNodeWithText("Cancel").assertIsDisplayed()
            onNodeWithText("Host").performScrollTo().assertIsDisplayed()
            onNodeWithText("Last row").performScrollTo().assertIsDisplayed()
            onNodeWithText("Save").assertIsDisplayed()
        }

    @Test
    fun `caller owned scroll keeps actions reachable and scrolls a lazy list at a small height`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = SMALL_HEIGHT) {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = "Pick one",
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction("Choose", {}),
                        bodyScroll = ThemeDialogBodyScroll.CALLER,
                    ) { LazyColumn { items((0 until ROWS).toList()) { Text("Option $it") } } }
                }
            }
            onNodeWithText("Choose").assertIsDisplayed()
            onNode(hasScrollAction()).performScrollToNode(hasText("Option ${ROWS - 1}"))
            onNodeWithText("Option ${ROWS - 1}").assertIsDisplayed()
            onNodeWithText("Choose").assertIsDisplayed()
        }

    @Test
    fun `primary and secondary emphasis render differently and defaults follow the action role`() =
        runDesktopComposeUiTest(width = LARGE_WIDTH, height = LARGE_HEIGHT) {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = "Emphasis",
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction("Confirm now", {}),
                        dismissAction = ThemeDialogAction("Dismiss now", {}),
                    ) { Text("Body") }
                }
            }
            val confirm = onNodeWithText("Confirm now").captureToImage().toPixelMap()
            val dismiss = onNodeWithText("Dismiss now").captureToImage().toPixelMap()
            val confirmFill = confirm[confirm.width / 2, confirm.height / 8]
            val dismissFill = dismiss[dismiss.width / 2, dismiss.height / 8]
            assertNotEquals(confirmFill, dismissFill)
        }

    @Test
    fun `swapping emphasis swaps the button styles`() {
        val fills = listOf(ThemeDialogActionEmphasis.PRIMARY, ThemeDialogActionEmphasis.SECONDARY).map { emphasis ->
            var fill = Color.Unspecified
            runDesktopComposeUiTest(width = LARGE_WIDTH, height = LARGE_HEIGHT) {
                setContent {
                    KmpTheme {
                        ThemeDialog(
                            title = "Emphasis",
                            onDismissRequest = {},
                            confirmAction = ThemeDialogAction("Go", {}, emphasis = emphasis),
                        ) { Text("Body") }
                    }
                }
                val pixels = onNodeWithText("Go").captureToImage().toPixelMap()
                fill = pixels[pixels.width / 2, pixels.height / 8]
            }
            fill
        }
        assertTrue(fills[0] != fills[1], "primary and secondary emphasis must differ: $fills")
    }

    private companion object {
        const val SMALL_WIDTH = 480
        const val SMALL_HEIGHT = 320
        const val TIGHT_HEIGHT = 150
        const val LARGE_WIDTH = 640
        const val LARGE_HEIGHT = 480
        const val ROWS = 60
    }
}
