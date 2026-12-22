package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse

// A last item taller than the viewport, checked frame by frame on a paused clock.
@OptIn(ExperimentalTestApi::class)
class FollowLatestTallItemUiTest {
    private class Feed(initialHeight: Int) {
        var height by mutableIntStateOf(initialHeight)
        lateinit var listState: LazyListState
    }

    private fun ComposeUiTest.setFeed(feed: Feed, reduceMotion: Boolean = false) {
        setContent {
            CompositionLocalProvider(LocalReduceMotionEnabled provides reduceMotion) {
                KmpTheme {
                    val listState = rememberLazyListState()
                    feed.listState = listState
                    FollowLatestEffect(listState = listState, itemCount = 2, latestItemVersion = feed.height)
                    LazyColumn(state = listState, modifier = Modifier.height(300.dp)) {
                        item { Text("First", modifier = Modifier.height(100.dp)) }
                        item { Text("Last", modifier = Modifier.height(feed.height.dp)) }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.assertAtEnd(feed: Feed, moment: String) =
        assertFalse(runOnIdle { feed.listState.canScrollForward }, "the list is not at its end $moment")

    @Test
    fun `a first composition with a tall last item starts at its end`() = runComposeUiTest {
        val feed = Feed(initialHeight = 900)
        setFeed(feed)
        waitForIdle()
        assertAtEnd(feed, "after the first composition")
    }

    @Test
    fun `every frame of a growing tall item shows its end`() = runComposeUiTest {
        val feed = Feed(initialHeight = 100)
        setFeed(feed)
        waitForIdle()
        mainClock.autoAdvance = false
        for (step in 1..5) {
            feed.height = 400 + step * 100
            mainClock.advanceTimeByFrame()
            assertAtEnd(feed, "one frame after update $step")
        }
    }

    @Test
    fun `reduced motion follows a tall item without an intermediate position`() = runComposeUiTest {
        val feed = Feed(initialHeight = 100)
        setFeed(feed, reduceMotion = true)
        waitForIdle()
        mainClock.autoAdvance = false
        feed.height = 900
        mainClock.advanceTimeByFrame()
        assertAtEnd(feed, "one frame after the update")
    }

    @Test
    fun `updates one frame apart keep following to the end`() = runComposeUiTest {
        val feed = Feed(initialHeight = 100)
        setFeed(feed)
        waitForIdle()
        mainClock.autoAdvance = false
        for (step in 1..5) {
            feed.height = 400 + step * 100
            mainClock.advanceTimeByFrame()
        }
        mainClock.autoAdvance = true
        waitForIdle()
        assertAtEnd(feed, "once the updates stop")
    }

    @Test
    fun `a tall item arriving in an empty list is followed to its end`() = runComposeUiTest {
        var count by mutableIntStateOf(0)
        lateinit var state: LazyListState
        setContent {
            KmpTheme {
                state = rememberLazyListState()
                FollowLatestEffect(listState = state, itemCount = count)
                LazyColumn(state = state, modifier = Modifier.height(300.dp)) {
                    items(count) { Text("Item", modifier = Modifier.height(900.dp)) }
                }
            }
        }
        waitForIdle()
        count = 1
        waitForIdle()
        assertFalse(runOnIdle { state.canScrollForward }, "the list is not at its end")
    }

    @Test
    fun `a typewriter reveal keyed on the revealed length is followed`() = runComposeUiTest {
        val text = "word ".repeat(200)
        lateinit var state: LazyListState
        setContent {
            KmpTheme {
                state = rememberLazyListState()
                val revealed = rememberTypewriterReveal(text, charsPerSecond = 2_000).value
                FollowLatestEffect(listState = state, itemCount = 1, latestItemVersion = revealed.length)
                LazyColumn(state = state, modifier = Modifier.height(100.dp).width(100.dp)) {
                    item { Text(revealed) }
                }
            }
        }
        waitForIdle()
        assertFalse(runOnIdle { state.canScrollForward }, "the list is not at its end")
    }
}
