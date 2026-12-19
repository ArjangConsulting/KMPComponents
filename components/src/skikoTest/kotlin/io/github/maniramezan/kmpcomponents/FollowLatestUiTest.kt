package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Follow-latest behavior on a list that is not a chat: timeline cards ending in one streaming item.
@OptIn(ExperimentalTestApi::class)
class FollowLatestUiTest {
    private class Timeline {
        val cards = mutableStateListOf<String>()
        var streamingLines by mutableStateOf(1)
    }

    private fun ComposeUiTest.setTimeline(timeline: Timeline) {
        setContent {
            KmpTheme {
                val listState = rememberLazyListState()
                FollowLatestEffect(
                    listState = listState,
                    itemCount = timeline.cards.size + 1,
                    latestItemVersion = timeline.streamingLines,
                )
                LazyColumn(state = listState, modifier = Modifier.height(300.dp).testTag("timeline")) {
                    items(timeline.cards, key = { it }) { card ->
                        Text(card, modifier = Modifier.height(100.dp))
                    }
                    item(key = "streaming") {
                        Text(
                            text = "Streaming ${timeline.streamingLines}",
                            modifier = Modifier.height((timeline.streamingLines * 60).dp),
                        )
                    }
                }
            }
        }
    }

    private fun timelineOf(count: Int) = Timeline().apply { for (number in 1..count) cards.add("Card $number") }

    private fun ComposeUiTest.assertOffScreen(text: String) {
        val list = onNodeWithTag("timeline").fetchSemanticsNode().boundsInRoot
        val onScreen = onAllNodesWithText(text).fetchSemanticsNodes().any { it.boundsInRoot.overlaps(list) }
        assertEquals(false, onScreen, "$text is on screen")
    }

    private fun ComposeUiTest.dragTimeline(dy: Float) {
        // A slow drag rather than a fling: fling distance differs by platform.
        onNodeWithTag("timeline").performTouchInput {
            down(center)
            repeat(TIMELINE_DRAG_STEPS) { moveBy(Offset(0f, dy.dp.toPx() / TIMELINE_DRAG_STEPS), delayMillis = 50) }
            up()
        }
        waitForIdle()
    }

    private fun ComposeUiTest.assertStreamingBottomVisible() {
        val list = onNodeWithTag("timeline").fetchSemanticsNode().boundsInRoot
        val item = onAllNodesWithText("Streaming", substring = true).fetchSemanticsNodes().single()
        // Position plus size is the unclipped end; bounds are clipped to the list.
        val itemBottom = item.positionInRoot.y + item.size.height
        assertTrue(itemBottom <= list.bottom + 1f, "the streaming item's end is below the list's end")
    }

    @Test
    fun `a list at its end follows cards inserted in place before the streaming item`() = runComposeUiTest {
        val timeline = timelineOf(2)
        setTimeline(timeline)
        waitForIdle()
        for (number in 3..8) {
            runOnIdle { timeline.cards.add("Card $number") }
            waitForIdle()
            onNodeWithText("Card $number").assertIsDisplayed()
            assertStreamingBottomVisible()
        }
    }

    @Test
    fun `a list at its end follows the streaming item as it grows past the viewport`() = runComposeUiTest {
        val timeline = timelineOf(4)
        setTimeline(timeline)
        waitForIdle()
        for (lines in 2..8) {
            runOnIdle { timeline.streamingLines = lines }
            waitForIdle()
            assertStreamingBottomVisible()
        }
    }

    @Test
    fun `a reader who scrolled up is not moved by new cards or a growing streaming item`() = runComposeUiTest {
        val timeline = timelineOf(8)
        setTimeline(timeline)
        waitForIdle()
        dragTimeline(dy = 250f)
        assertOffScreen("Streaming 1")
        val anchor = onNodeWithText("Card 5").fetchSemanticsNode().boundsInRoot
        runOnIdle { timeline.streamingLines = 3 }
        waitForIdle()
        runOnIdle { timeline.cards.add("Card 9") }
        waitForIdle()
        assertOffScreen("Card 9")
        assertEquals(anchor, onNodeWithText("Card 5").fetchSemanticsNode().boundsInRoot)
    }

    @Test
    fun `a reader who returns to the end is followed again`() = runComposeUiTest {
        val timeline = timelineOf(8)
        setTimeline(timeline)
        waitForIdle()
        dragTimeline(dy = 250f)
        runOnIdle { timeline.cards.add("Card 9") }
        waitForIdle()
        assertOffScreen("Card 9")
        dragTimeline(dy = -800f)
        runOnIdle { timeline.streamingLines = 6 }
        waitForIdle()
        assertStreamingBottomVisible()
    }
}

private const val TIMELINE_DRAG_STEPS = 10
