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
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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

    // A landscape phone with the keyboard open at 200% text: the window is shorter than the actions.
    @Test
    fun `dialog owned scroll shows whole action labels at double font scale and a very small height`() {
        val roomy = actionHeights(LARGE_HEIGHT)
        val tight = actionHeights(VERY_TIGHT_HEIGHT)
        assertTrue(roomy.isNotEmpty() && roomy.keys == tight.keys, "actions missing: $roomy vs $tight")
        roomy.forEach { (label, full) ->
            val (button, text) = tight.getValue(label)
            assertTrue(button >= full.first, "$label button is $button px tall but needs ${full.first}")
            assertTrue(text >= full.second, "$label label is $text px tall but needs ${full.second}")
        }
    }

    private fun actionHeights(height: Int): Map<String, Pair<Float, Float>> {
        val heights = mutableMapOf<String, Pair<Float, Float>>()
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = height) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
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
            }
            listOf("Save", "Cancel").forEach { label ->
                val button = onNode(hasText(label) and hasClickAction())
                if (runCatching { button.assertIsDisplayed() }.isFailure) button.performScrollTo()
                button.assertIsDisplayed()
                val buttonHeight = button.fetchSemanticsNode().boundsInRoot.height
                val textHeight = onNode(hasText(label), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.height
                heights[label] = buttonHeight to textHeight
            }
        }
        return heights
    }

    @Test
    fun `actions stay pinned at normal heights tighten when short and move inline only when they cannot fit`() {
        assertEquals(ThemeDialogLayout.PINNED, themeDialogLayout(availableHeight = 320.dp, fontScale = 1f))
        assertEquals(ThemeDialogLayout.PINNED, themeDialogLayout(availableHeight = 320.dp, fontScale = 2f))
        assertEquals(ThemeDialogLayout.PINNED_TIGHT, themeDialogLayout(availableHeight = 150.dp, fontScale = 1f))
        assertEquals(ThemeDialogLayout.PINNED_TIGHT, themeDialogLayout(availableHeight = 126.dp, fontScale = 1f))
        assertEquals(ThemeDialogLayout.INLINE, themeDialogLayout(availableHeight = 80.dp, fontScale = 1f))
        assertEquals(ThemeDialogLayout.INLINE, themeDialogLayout(availableHeight = 126.dp, fontScale = 2f))
        assertEquals(ThemeDialogLayout.PINNED_TIGHT, themeDialogLayout(availableHeight = 160.dp, fontScale = 2f))
        assertEquals(ThemeDialogLayout.INLINE, themeDialogLayout(availableHeight = 100.dp, fontScale = 2f))
    }

    @Test
    fun `scrolling hides the keyboard only while it takes space and the gesture moves`() {
        assertTrue(themeDialogHidesKeyboardOnScroll(imeHeight = 400, scrollDelta = -12f))
        assertTrue(themeDialogHidesKeyboardOnScroll(imeHeight = 1, scrollDelta = 3f))
        assertFalse(themeDialogHidesKeyboardOnScroll(imeHeight = 0, scrollDelta = -12f))
        assertFalse(themeDialogHidesKeyboardOnScroll(imeHeight = 400, scrollDelta = 0f))
    }

    // The inline layout fills the window so every touch inside it scrolls the dialog, not a scrim.
    @Test
    fun `inline layout fills the window width and still reaches both actions by scrolling`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = VERY_TIGHT_HEIGHT) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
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
            }
            onNode(hasScrollAction()).performTouchInput { swipeUp() }
            val save = onNode(hasText("Save") and hasClickAction())
            save.performScrollTo().assertIsDisplayed()
            onNode(hasText("Cancel") and hasClickAction()).performScrollTo().assertIsDisplayed()
            val saveRight = save.fetchSemanticsNode().boundsInRoot.right
            assertTrue(
                saveRight > SMALL_WIDTH * FILLS_WIDTH_FRACTION,
                "inline dialog is narrow: Save ends at $saveRight",
            )
        }

    @Test
    fun `inline layout still routes taps to the actions`() {
        var saved = 0
        var cancelled = 0
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = VERY_TIGHT_HEIGHT) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                    KmpTheme {
                        ThemeDialog(
                            title = "Add endpoint",
                            onDismissRequest = {},
                            confirmAction = ThemeDialogAction("Save", { saved++ }),
                            dismissAction = ThemeDialogAction("Cancel", { cancelled++ }),
                        ) { FormTextField(value = "", onValueChange = {}, label = "Host") }
                    }
                }
            }
            onNode(hasText("Cancel") and hasClickAction()).performScrollTo().performClick()
            onNode(hasText("Save") and hasClickAction()).performScrollTo().performClick()
        }
        assertEquals(1, saved)
        assertEquals(1, cancelled)
    }

    // A landscape phone with the soft keyboard open at normal text leaves roughly this much height.
    @Test
    fun `dialog owned scroll keeps both actions fully inside a keyboard sized window at normal font scale`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = KEYBOARD_HEIGHT) {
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
            listOf("Save", "Cancel").forEach { label ->
                val button = onNode(hasText(label) and hasClickAction())
                button.assertIsDisplayed()
                val bounds = button.fetchSemanticsNode().boundsInRoot
                val inside = bounds.top >= 0f && bounds.bottom <= KEYBOARD_HEIGHT.toFloat()
                assertTrue(inside, "$label is outside the window: $bounds")
            }
            onNodeWithText("Host").performScrollTo().assertIsDisplayed()
            onNodeWithText("Save").assertIsDisplayed()
        }

    // The title and the action cannot both stay pinned here, so the dialog scrolls as a whole and
    // the list keeps a usable height. ThemeDialogCallerScrollDesktopTest covers the layout in detail.
    @Test
    fun `caller owned scroll reaches its list and action by scrolling at a very small height and double font scale`() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = VERY_TIGHT_HEIGHT) {
            setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                    KmpTheme {
                        ThemeDialog(
                            title = "Pick one",
                            onDismissRequest = {},
                            confirmAction = ThemeDialogAction("Choose", {}),
                            bodyScroll = ThemeDialogBodyScroll.CALLER,
                        ) { LazyColumn { items((0 until ROWS).toList()) { Text("Option $it") } } }
                    }
                }
            }
            val list = onNode(hasScrollToIndexAction())
            list.performScrollTo()
            onNodeWithText("Option 0").assertIsDisplayed()
            val listHeight = list.fetchSemanticsNode().size.height
            val minimum = with(density) { CALLER_MIN_BODY.toPx() }
            assertTrue(listHeight >= minimum, "the list is $listHeight px tall but needs $minimum")
            onNode(hasText("Choose") and hasClickAction()).performScrollTo().assertIsDisplayed()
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
        const val VERY_TIGHT_HEIGHT = 80
        const val KEYBOARD_HEIGHT = 126
        const val LARGE_WIDTH = 640
        const val LARGE_HEIGHT = 480
        const val ROWS = 60
        const val FILLS_WIDTH_FRACTION = 0.9f
        val CALLER_MIN_BODY = 96.dp
    }
}
