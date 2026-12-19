package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Desktop-sized checks for the slot-based ThemeDialog's width, modifier placement, action
// emphasis styles, and supporting text.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogOptionsDesktopTest {
    @Test
    fun `fixed width sets the body width beyond the Material maximum in a wide window`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
            setContent { KmpTheme { WidthDialog(width = WIDE_BODY) } }
            val bounds = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            assertClose(with(density) { WIDE_BODY.toPx() }, bounds.width, "dialog width")
        }

    @Test
    fun `fixed width shrinks to the window less its margins in a narrow window`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = WIDE_HEIGHT) {
            setContent { KmpTheme { WidthDialog(width = WIDE_BODY) } }
            val bounds = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            val margins = with(density) { (WINDOW_MARGIN * 2).toPx() }
            assertClose(NARROW_WIDTH - margins, bounds.width, "dialog width")
            assertClose(NARROW_WIDTH / 2f, bounds.center.x, "dialog center")
        }

    @Test
    fun `unspecified width keeps the Material maximum for wide content`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
            setContent { KmpTheme { WidthDialog(width = Dp.Unspecified) } }
            val bounds = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            val max = with(density) { MATERIAL_MAX_WIDTH.toPx() }
            assertTrue(bounds.width <= max + 1f, "dialog is ${bounds.width} px wide; Material's maximum is $max")
        }

    @Test
    fun `unspecified width keeps a margin inside a narrow window`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = WIDE_HEIGHT) {
            setContent { KmpTheme { WidthDialog(width = Dp.Unspecified) } }
            val bounds = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            assertTrue(bounds.left > 0f && bounds.right < NARROW_WIDTH, "dialog touches the window edges: $bounds")
        }

    @Test
    fun `a narrowing modifier wins over a wider fixed width`() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
            setContent {
                KmpTheme {
                    WidthDialog(width = WIDE_BODY, modifier = Modifier.widthIn(max = NARROWED))
                }
            }
            val bounds = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            assertClose(with(density) { NARROWED.toPx() }, bounds.width, "dialog width")
        }

    @Test
    fun `modifier wraps the dialog surface with and without a fixed width`() {
        listOf(Dp.Unspecified, WIDE_BODY).forEach { width ->
            runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
                setContent { KmpTheme { WidthDialog(width = width) } }
                val dialog = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
                val title = onNodeWithText(TITLE).fetchSemanticsNode().boundsInRoot
                val confirm = onNode(hasText(CONFIRM) and hasClickAction()).fetchSemanticsNode().boundsInRoot
                val padding = with(density) { SURFACE_PADDING.toPx() }
                assertClose(dialog.left + padding, title.left, "title start for $width")
                assertClose(dialog.top + padding, title.top, "title top for $width")
                assertClose(dialog.right - padding, confirm.right, "confirm end for $width")
                assertClose(dialog.bottom - padding, confirm.bottom, "confirm bottom for $width")
                val pixels = onNodeWithTag(DIALOG_TAG).captureToImage().toPixelMap()
                val edge = pixels[1, pixels.height / 2]
                assertTrue(edge.alpha > 0.99f, "the tagged box's edge is not the opaque surface: $edge")
            }
        }
    }

    @Test
    fun `outside tap in the margin still dismisses a fixed width dialog`() {
        var requested = 0
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = WIDE_HEIGHT) {
            setContent { KmpTheme { WidthDialog(width = WIDE_BODY, onDismissRequest = { requested++ }) } }
            val dialog = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            assertTrue(dialog.left > 1f, "the dialog has no start margin: $dialog")
            onAllNodes(isRoot())[1].performTouchInput { click(Offset(dialog.left / 2f, dialog.center.y)) }
            waitForIdle()
        }
        assertEquals(1, requested)
    }

    @Test
    fun `fixed width is ignored when the actions move into the scrolling region`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = VERY_TIGHT_HEIGHT) {
            setContent {
                DoubleFontScale {
                    KmpTheme {
                        ThemeDialog(
                            title = TITLE,
                            onDismissRequest = {},
                            confirmAction = ThemeDialogAction(CONFIRM, {}),
                            width = WIDE_BODY,
                        ) { Text("Body") }
                    }
                }
            }
            val confirm = onNode(hasText(CONFIRM) and hasClickAction()).performScrollTo()
            confirm.assertIsDisplayed()
            val right = confirm.fetchSemanticsNode().boundsInRoot.right
            assertTrue(right > NARROW_WIDTH * FILLS_WIDTH_FRACTION, "inline dialog is narrow: $CONFIRM ends at $right")
        }

    @Test
    fun `the four emphasis styles look different and keep their color roles`() {
        val looks = ThemeDialogActionEmphasis.entries.associateWith { emphasis -> emphasisLook(emphasis) }
        val distinct = looks.values.map { it.pixels }.distinct()
        assertEquals(looks.size, distinct.size, "emphasis styles share a look: ${looks.keys}")
        val text = looks.getValue(ThemeDialogActionEmphasis.TEXT)
        val destructive = looks.getValue(ThemeDialogActionEmphasis.DESTRUCTIVE)
        assertEquals(text.background, text.fill, "a text action has no fill")
        assertEquals(destructive.background, destructive.fill, "a destructive action has no fill")
        assertTrue(distance(text.ink, text.primary) < distance(text.ink, text.error), "text ink ${text.ink}")
        assertTrue(
            distance(destructive.ink, destructive.error) < distance(destructive.ink, destructive.primary),
            "destructive ink ${destructive.ink}",
        )
    }

    @Test
    fun `destructive emphasis matches the string overload's destructive confirm`() {
        val slot = emphasisLook(ThemeDialogActionEmphasis.DESTRUCTIVE)
        var stringOverload: List<Color> = emptyList()
        runDesktopComposeUiTest(width = LARGE_WIDTH, height = LARGE_HEIGHT) {
            setContent {
                KmpTheme {
                    ThemeDialog(
                        title = TITLE,
                        text = "Body",
                        confirmText = EMPHASIS_LABEL,
                        onConfirm = {},
                        onDismissRequest = {},
                        destructive = true,
                    )
                }
            }
            stringOverload = onNodeWithText(EMPHASIS_LABEL).captureToImage().toPixelMap().colors()
        }
        assertEquals(slot.pixels.size, stringOverload.size, "the two buttons differ in size")
        val differing = slot.pixels.indices.count { distance(slot.pixels[it], stringOverload[it]) > PIXEL_NOISE }
        assertTrue(differing <= slot.pixels.size * MATCHING_NOISE_FRACTION, "$differing pixels differ")
    }

    @Test
    fun `supporting text sits under the title at double font scale`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = WIDE_HEIGHT) {
            setContent { DoubleFontScale { KmpTheme { SupportingDialog() } } }
            val title = onNodeWithText(TITLE).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val supporting = onNodeWithText(SUPPORTING).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val body = onNodeWithText("Body").fetchSemanticsNode().boundsInRoot
            assertTrue(supporting.top >= title.bottom, "supporting text overlaps the title: $title vs $supporting")
            assertTrue(body.top >= supporting.bottom, "body overlaps the supporting text: $supporting vs $body")
            onNode(hasText(CONFIRM) and hasClickAction()).assertIsDisplayed()
        }

    @Test
    fun `supporting text scrolls with the body and keeps actions reachable in a short window`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = SHORT_HEIGHT) {
            setContent { KmpTheme { SupportingDialog(rows = ROWS) } }
            onNode(hasText(CONFIRM) and hasClickAction()).assertIsDisplayed()
            onNodeWithText("Row ${ROWS - 1}").performScrollTo().assertIsDisplayed()
            onNodeWithText(SUPPORTING).performScrollTo().assertIsDisplayed()
            onNode(hasText(CONFIRM) and hasClickAction()).assertIsDisplayed()
        }

    // Tall enough for the body to keep its minimum height below the pinned title and supporting text.
    @Test
    fun `supporting text stays pinned with the title in caller scroll mode`() =
        runDesktopComposeUiTest(width = NARROW_WIDTH, height = CALLER_PINNED_HEIGHT) {
            setContent { KmpTheme { SupportingDialog(rows = ROWS, bodyScroll = ThemeDialogBodyScroll.CALLER) } }
            onNodeWithText(TITLE).assertIsDisplayed()
            onNodeWithText(SUPPORTING).assertIsDisplayed()
            onNodeWithText("Body").assertIsDisplayed()
            onNode(hasText(CONFIRM) and hasClickAction()).assertIsDisplayed()
            onAllNodes(hasScrollAction()).assertCountEquals(1)
        }

    private fun emphasisLook(emphasis: ThemeDialogActionEmphasis): EmphasisLook {
        var look: EmphasisLook? = null
        runDesktopComposeUiTest(width = LARGE_WIDTH, height = LARGE_HEIGHT) {
            var primary = Color.Unspecified
            var error = Color.Unspecified
            setContent {
                KmpTheme {
                    primary = MaterialTheme.colorScheme.primary
                    error = MaterialTheme.colorScheme.error
                    ThemeDialog(
                        title = TITLE,
                        onDismissRequest = {},
                        confirmAction = ThemeDialogAction(EMPHASIS_LABEL, {}, emphasis = emphasis),
                    ) { Text("Body") }
                }
            }
            val pixels = onNodeWithText(EMPHASIS_LABEL).captureToImage().toPixelMap()
            val background = onNodeWithText("Body").captureToImage().toPixelMap()[0, 0]
            val fill = pixels[pixels.width / 2, pixels.height / 8]
            val ink = pixels.colors().maxBy { distance(it, fill) }
            look = EmphasisLook(pixels.colors(), background, fill, ink, primary, error)
        }
        return checkNotNull(look)
    }

    private class EmphasisLook(
        val pixels: List<Color>,
        val background: Color,
        val fill: Color,
        val ink: Color,
        val primary: Color,
        val error: Color,
    )

    private fun PixelMap.colors(): List<Color> = (0 until height).flatMap { y ->
        (0 until width).map { x -> this[x, y] }
    }

    private fun distance(a: Color, b: Color): Float = abs(a.red - b.red) + abs(a.green - b.green) + abs(a.blue - b.blue)

    private fun assertClose(expected: Float, actual: Float, what: String) {
        assertTrue(abs(expected - actual) <= TOLERANCE_PX, "$what: expected $expected px but was $actual px")
    }

    private companion object {
        const val DIALOG_TAG = "dialog"
        const val TITLE = "Export settings"
        const val SUPPORTING = "Choose what to include in the file."
        const val CONFIRM = "Export"
        const val EMPHASIS_LABEL = "Go"
        const val WIDE_WIDTH = 1024
        const val WIDE_HEIGHT = 768
        const val NARROW_WIDTH = 480
        const val SHORT_HEIGHT = 240
        const val CALLER_PINNED_HEIGHT = 400
        const val VERY_TIGHT_HEIGHT = 80
        const val LARGE_WIDTH = 640
        const val LARGE_HEIGHT = 480
        const val ROWS = 40
        const val TOLERANCE_PX = 1f
        const val FILLS_WIDTH_FRACTION = 0.9f
        const val PIXEL_NOISE = 0.05f
        const val MATCHING_NOISE_FRACTION = 0.01f
        val WIDE_BODY = 720.dp
        val NARROWED = 400.dp
        val MATERIAL_MAX_WIDTH = 560.dp
        val WINDOW_MARGIN = 24.dp
        val SURFACE_PADDING = 24.dp
    }
}

@Composable
private fun DoubleFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f), content = content)
}

@Composable
private fun WidthDialog(width: Dp, modifier: Modifier = Modifier, onDismissRequest: () -> Unit = {}) {
    ThemeDialog(
        title = "Export settings",
        onDismissRequest = onDismissRequest,
        confirmAction = ThemeDialogAction("Export", {}),
        modifier = modifier.testTag("dialog"),
        width = width,
    ) { Text("Include ".repeat(LONG_TEXT_REPEATS)) }
}

@Composable
private fun SupportingDialog(rows: Int = 0, bodyScroll: ThemeDialogBodyScroll = ThemeDialogBodyScroll.DIALOG) {
    ThemeDialog(
        title = "Export settings",
        onDismissRequest = {},
        confirmAction = ThemeDialogAction("Export", {}),
        supportingText = "Choose what to include in the file.",
        bodyScroll = bodyScroll,
    ) {
        Text("Body")
        if (bodyScroll == ThemeDialogBodyScroll.CALLER) {
            LazyColumn {
                items(rows) { Text("Row $it") }
            }
        } else {
            repeat(rows) { Text("Row $it") }
        }
    }
}

private const val LONG_TEXT_REPEATS = 60
