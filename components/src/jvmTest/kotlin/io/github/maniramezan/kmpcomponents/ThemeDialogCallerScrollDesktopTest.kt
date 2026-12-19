package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Desktop-sized checks for the caller-scrolled ThemeDialog: the title and the actions stay pinned
// while the body keeps a usable height, and the whole dialog scrolls when they would leave it less.
@OptIn(ExperimentalTestApi::class)
class ThemeDialogCallerScrollDesktopTest {
    @Test
    fun `a very short window at double font scale keeps a usable list and reaches every row and the action`() {
        listOf(null, SUPPORTING).forEach { supportingText ->
            runDesktopComposeUiTest(width = WIDTH, height = VERY_TIGHT_HEIGHT) {
                setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = supportingText) } } }
                assertListIsUsable(VERY_TIGHT_HEIGHT, "supporting text: $supportingText")
            }
        }
    }

    // Taller than the fill-window tier: the dialog keeps its tightened padding and scrolls inside it.
    @Test
    fun `a tight window at double font scale keeps a usable list and reaches every row and the action`() {
        listOf(null, SUPPORTING).forEach { supportingText ->
            runDesktopComposeUiTest(width = WIDTH, height = TIGHT_HEIGHT) {
                setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = supportingText) } } }
                assertListIsUsable(TIGHT_HEIGHT, "supporting text: $supportingText")
            }
        }
    }

    // Standard padding: the supporting text takes the height that would otherwise pin the title and action.
    @Test
    fun `a short window at double font scale with supporting text keeps a usable list and reaches the action`() =
        runDesktopComposeUiTest(width = WIDTH, height = SHORT_HEIGHT) {
            setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = SUPPORTING) } } }
            assertListIsUsable(SHORT_HEIGHT, "supporting text")
        }

    @Test
    fun `scrolled to its end a short dialog shows the whole list above the whole action`() =
        runDesktopComposeUiTest(width = WIDTH, height = SHORT_HEIGHT) {
            setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = SUPPORTING) } } }
            onNode(hasScrollAction() and !hasScrollToIndexAction())
                .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, FAR_PX) }
            waitForIdle()
            val list = list().fetchSemanticsNode()
            val action = confirmButton().fetchSemanticsNode()
            assertFullyVisible(list, SHORT_HEIGHT, "list")
            assertFullyVisible(action, SHORT_HEIGHT, "action")
            assertTrue(list.boundsInRoot.bottom <= action.boundsInRoot.top, "the list overlaps the action")
            onNodeWithText("Option 0").assertIsDisplayed()
            onNodeWithText(TITLE).assertIsNotDisplayed()
        }

    @Test
    fun `an upward drag on the list scrolls the dialog before the list`() =
        runDesktopComposeUiTest(width = WIDTH, height = SHORT_HEIGHT) {
            setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = SUPPORTING) } } }
            val titleTop = onNodeWithText(TITLE).fetchSemanticsNode().positionInRoot.y
            dragList(with(density) { -SHORT_DRAG.toPx() })
            val movedTitleTop = onNodeWithText(TITLE).fetchSemanticsNode().positionInRoot.y
            assertTrue(movedTitleTop < titleTop, "the dialog did not scroll: title at $movedTitleTop from $titleTop")
            val listTop = list().fetchSemanticsNode().positionInRoot.y
            val firstRowTop = onNodeWithText("Option 0").fetchSemanticsNode().positionInRoot.y
            assertClose(listTop, firstRowTop, "the list moved before the dialog reached its end")
            repeat(MAX_DRAGS) { dragList(with(density) { -SHORT_DRAG.toPx() }) }
            assertFullyVisible(confirmButton().fetchSemanticsNode(), SHORT_HEIGHT, "action")
        }

    @Test
    fun `a downward drag on the list returns the list to its start and then brings the title back`() =
        runDesktopComposeUiTest(width = WIDTH, height = SHORT_HEIGHT) {
            setContent { DoubleFontScale { KmpTheme { PickerDialog(supportingText = SUPPORTING) } } }
            val titleTop = onNodeWithText(TITLE).fetchSemanticsNode().positionInRoot.y
            repeat(MAX_DRAGS) { dragList(with(density) { -SHORT_DRAG.toPx() }) }
            onNodeWithText(TITLE).assertIsNotDisplayed()
            repeat(MAX_DRAGS * 2) { dragList(with(density) { SHORT_DRAG.toPx() }) }
            onNodeWithText("Option 0").assertIsDisplayed()
            assertClose(
                titleTop,
                onNodeWithText(TITLE).assertIsDisplayed().fetchSemanticsNode().positionInRoot.y,
                "title",
            )
        }

    @Test
    fun `a roomy window pins the title and the action and scrolls only the list`() =
        runDesktopComposeUiTest(width = WIDTH, height = ROOMY_HEIGHT) {
            setContent { KmpTheme { PickerDialog(supportingText = null) } }
            onAllNodes(hasScrollAction()).assertCountEquals(1)
            list().assert(hasScrollAction())
            val dialog = onNodeWithTag(DIALOG_TAG).fetchSemanticsNode().boundsInRoot
            val title = onNodeWithText(TITLE).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val action = confirmButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            val listBounds = list().fetchSemanticsNode().boundsInRoot
            val headerGap = with(density) { (HEADER_PADDING + CONTENT_GAP).toPx() }
            val actionsGap = with(density) { ACTIONS_GAP.toPx() }
            val surfacePadding = with(density) { SURFACE_PADDING.toPx() }
            assertClose(dialog.top + surfacePadding, title.top, "title top")
            assertClose(dialog.left + surfacePadding, title.left, "title start")
            assertClose(title.bottom + headerGap, listBounds.top, "list top")
            assertClose(action.top - actionsGap, listBounds.bottom, "list bottom")
            assertClose(dialog.bottom - surfacePadding, action.bottom, "action bottom")
            assertClose(dialog.right - surfacePadding, action.right, "action end")
            list().performScrollToIndex(ROWS - 1)
            onNodeWithText("Option ${ROWS - 1}").assertIsDisplayed()
            assertEquals(title, onNodeWithText(TITLE).assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            assertEquals(action, confirmButton().assertIsDisplayed().fetchSemanticsNode().boundsInRoot)
            onAllNodes(hasScrollAction()).assertCountEquals(1)
        }

    private fun ComposeUiTest.assertListIsUsable(windowHeight: Int, case: String) {
        val minBody = with(density) { MIN_BODY.toPx() }
        list().performScrollTo()
        onNodeWithText("Option 0").assertIsDisplayed()
        val listHeight = list().fetchSemanticsNode().size.height
        assertTrue(listHeight >= minBody, "the list is $listHeight px tall but needs $minBody ($case)")
        list().performScrollToIndex(ROWS - 1)
        list().performScrollTo()
        onNodeWithText("Option ${ROWS - 1}").assertIsDisplayed()
        onNodeWithText("Option 0").assertDoesNotExist()
        val confirm = confirmButton().performScrollTo().assertIsDisplayed()
        waitForIdle()
        assertFullyVisible(confirm.fetchSemanticsNode(), windowHeight, "action ($case)")
    }

    // Drags from near the top of the list, which is on screen at every dialog scroll position; a
    // negative distance drags up.
    private fun ComposeUiTest.dragList(distance: Float) {
        list().performTouchInput {
            val start = Offset(center.x, DRAG_START_PX)
            swipe(start = start, end = start.copy(y = start.y + distance), durationMillis = DRAG_MILLIS)
        }
        waitForIdle()
    }

    private fun ComposeUiTest.list(): SemanticsNodeInteraction = onNode(hasScrollToIndexAction())

    private fun ComposeUiTest.confirmButton(): SemanticsNodeInteraction = onNode(hasText(CONFIRM) and hasClickAction())

    // The clipped bounds equal the laid out size only when no ancestor clips the node.
    private fun assertFullyVisible(node: SemanticsNode, windowHeight: Int, what: String) {
        val bounds: Rect = node.boundsInRoot
        assertClose(node.size.height.toFloat(), bounds.height, "$what visible height")
        assertTrue(bounds.top >= 0f && bounds.bottom <= windowHeight, "$what is outside the window: $bounds")
    }

    private fun assertClose(expected: Float, actual: Float, what: String) {
        assertTrue(abs(expected - actual) <= TOLERANCE_PX, "$what: expected $expected px but was $actual px")
    }

    private companion object {
        const val SUPPORTING = "The choice applies to every new item."
        const val WIDTH = 480
        const val VERY_TIGHT_HEIGHT = 80
        const val TIGHT_HEIGHT = 240
        const val SHORT_HEIGHT = 300
        const val ROOMY_HEIGHT = 320
        const val MAX_DRAGS = 6
        const val FAR_PX = 10_000f
        const val DRAG_START_PX = 12f
        const val DRAG_MILLIS = 400L
        const val TOLERANCE_PX = 1f
        val SHORT_DRAG = 48.dp
        val MIN_BODY = 96.dp
        val SURFACE_PADDING = 24.dp
        val ACTIONS_GAP = 24.dp
        val HEADER_PADDING = 8.dp
        val CONTENT_GAP = 8.dp
    }
}

@Composable
private fun DoubleFontScale(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f), content = content)
}

@Composable
private fun PickerDialog(supportingText: String?) {
    ThemeDialog(
        title = TITLE,
        onDismissRequest = {},
        confirmAction = ThemeDialogAction(CONFIRM, {}),
        modifier = Modifier.testTag(DIALOG_TAG),
        bodyScroll = ThemeDialogBodyScroll.CALLER,
        supportingText = supportingText,
    ) {
        LazyColumn {
            items(ROWS) { Text("Option $it") }
        }
    }
}

private const val DIALOG_TAG = "dialog"
private const val TITLE = "Pick one"
private const val CONFIRM = "Choose"
private const val ROWS = 60
