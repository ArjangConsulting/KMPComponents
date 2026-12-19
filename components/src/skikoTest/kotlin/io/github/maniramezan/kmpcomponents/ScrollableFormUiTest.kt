package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.maniramezan.kommon.designsystem.KommonDesignTokens
import io.github.maniramezan.kommon.designsystem.SpacingTokens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Interaction tests for ScrollableForm: scrolling, focus reveal, token spacing, and caller-owned scroll state.
@OptIn(ExperimentalTestApi::class)
class ScrollableFormUiTest {
    @Composable
    private fun Rows(count: Int, rowHeight: Dp = 60.dp) {
        repeat(count) { index ->
            Box(Modifier.fillMaxWidth().height(rowHeight).testTag("row$index"))
        }
    }

    @Test
    fun `content taller than the form scrolls to the last row`() = runComposeUiTest {
        setContent {
            KmpTheme { ScrollableForm(Modifier.size(300.dp, 200.dp).testTag("form")) { Rows(10) } }
        }
        onNodeWithTag("row0").assertIsDisplayed()
        onNodeWithTag("row9").assertIsNotDisplayed()
        onNodeWithTag("form").performScrollToNode(hasTestTag("row9"))
        onNodeWithTag("row9").assertIsDisplayed()
        onNodeWithTag("row0").assertIsNotDisplayed()
    }

    @Test
    fun `content shorter than the form does not scroll`() = runComposeUiTest {
        lateinit var state: ScrollState
        setContent {
            state = rememberScrollState()
            KmpTheme { ScrollableForm(Modifier.size(300.dp, 400.dp), scrollState = state) { Rows(2) } }
        }
        waitForIdle()
        assertEquals(0, state.maxValue)
    }

    @Test
    fun `focusing a field below the fold scrolls it into view`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ScrollableForm(Modifier.size(300.dp, 160.dp)) {
                    Rows(4, rowHeight = 80.dp)
                    FormTextField(value = "", onValueChange = {}, label = "Last field")
                }
            }
        }
        onNodeWithText("Last field").assertIsNotDisplayed()
        onNode(hasSetTextAction()).requestFocus()
        waitForIdle()
        onNodeWithText("Last field").assertIsDisplayed()
    }

    @Test
    fun `focused field stays above a bottom inset standing in for the keyboard`() = runComposeUiTest {
        val inset = 120.dp
        setContent {
            KmpTheme {
                ScrollableForm(Modifier.size(300.dp, 300.dp).windowInsetsPadding(WindowInsets(bottom = inset))) {
                    FormTextField(value = "", onValueChange = {}, label = "First field")
                    Rows(2, rowHeight = 60.dp)
                    FormTextField(value = "", onValueChange = {}, label = "Second field")
                }
            }
        }
        onNode(hasSetTextAction() and hasText("Second field")).requestFocus()
        waitForIdle()
        val field = onNodeWithText("Second field").getUnclippedBoundsInRoot()
        assertTrue(field.bottom <= 300.dp - inset, "field bottom ${field.bottom} is under the inset")
    }

    @Test
    fun `children are spaced and inset by theme tokens`() = runComposeUiTest {
        lateinit var spacing: ComposeSpacing
        setContent {
            KmpTheme {
                spacing = MaterialTheme.kmpSpacing
                ScrollableForm(Modifier.size(300.dp, 400.dp)) { Rows(2, rowHeight = 40.dp) }
            }
        }
        val first = onNodeWithTag("row0").getUnclippedBoundsInRoot()
        val second = onNodeWithTag("row1").getUnclippedBoundsInRoot()
        assertEquals(spacing.medium, first.top)
        assertEquals(spacing.medium, first.left)
        assertEquals(spacing.medium, second.top - first.bottom)
        assertEquals(300.dp - spacing.medium, first.right)
    }

    @Test
    fun `spacing and padding follow custom tokens`() = runComposeUiTest {
        val tokens = KommonDesignTokens.default.copy(spacing = SpacingTokens(medium = 20f))
        setContent {
            KmpTheme(tokens = tokens) {
                ScrollableForm(Modifier.size(300.dp, 400.dp)) { Rows(2, rowHeight = 40.dp) }
            }
        }
        val first = onNodeWithTag("row0").getUnclippedBoundsInRoot()
        val second = onNodeWithTag("row1").getUnclippedBoundsInRoot()
        assertEquals(20.dp, first.top)
        assertEquals(20.dp, first.left)
        assertEquals(20.dp, second.top - first.bottom)
    }

    @Test
    fun `explicit padding and arrangement override the defaults`() = runComposeUiTest {
        setContent {
            KmpTheme {
                ScrollableForm(
                    Modifier.size(300.dp, 400.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) { Rows(2, rowHeight = 40.dp) }
            }
        }
        val first = onNodeWithTag("row0").getUnclippedBoundsInRoot()
        val second = onNodeWithTag("row1").getUnclippedBoundsInRoot()
        assertEquals(10.dp, first.top)
        assertEquals(4.dp, first.left)
        assertEquals(2.dp, second.top - first.bottom)
    }

    @Composable
    private fun EarlyReturnForm(showExtra: Boolean) {
        ScrollableForm(Modifier.size(300.dp, 400.dp)) {
            Rows(1)
            if (!showExtra) return
            Box(Modifier.fillMaxWidth().height(40.dp).testTag("extra"))
        }
    }

    @Test
    fun `content may return early from the enclosing composable`() = runComposeUiTest {
        setContent { KmpTheme { EarlyReturnForm(showExtra = false) } }
        onNodeWithTag("row0").assertIsDisplayed()
        onNodeWithTag("extra").assertDoesNotExist()
    }

    @Test
    fun `caller owned state reads and controls the scroll position`() = runComposeUiTest {
        lateinit var state: ScrollState
        setContent {
            state = rememberScrollState()
            LaunchedEffect(state) { state.scrollTo(Int.MAX_VALUE) }
            KmpTheme { ScrollableForm(Modifier.size(300.dp, 200.dp), scrollState = state) { Rows(10) } }
        }
        waitForIdle()
        assertTrue(state.maxValue > 0)
        assertEquals(state.maxValue, state.value)
        onNodeWithTag("row9").assertIsDisplayed()
        onNodeWithTag("row0").assertIsNotDisplayed()
    }
}
