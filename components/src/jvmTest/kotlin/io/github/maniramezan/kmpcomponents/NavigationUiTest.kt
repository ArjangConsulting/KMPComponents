package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Interaction tests for lists, paging, showcase rows, flip cards, and navigation bars.
@OptIn(ExperimentalTestApi::class)
class NavigationUiTest {
    private fun stateIs(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    private val destinations = listOf("Home", "Search", "Settings")

    @Test
    fun `list item reads as one node and load more footer is named and waits while loading`() = runComposeUiTest {
        var loads = 0
        setContent {
            KmpTheme {
                LazyColumn {
                    item { ThemeListItem(headline = "Device", supportingText = "iPhone 16") }
                    item { LoadMoreFooter(isLoadingMore = true, onLoadMore = { loads++ }) }
                }
            }
        }
        onNodeWithText("Device").assertTextEquals("Device", "iPhone 16")
        onNodeWithContentDescription("Loading more").assertExists()
        assertEquals(0, loads)
    }

    @Test
    fun `paginated content reports swipes and announces the position`() = runComposeUiTest {
        var page by mutableIntStateOf(0)
        setContent {
            KmpTheme {
                PaginatedContent(
                    pages = listOf(PaginationPage("Intro"), PaginationPage("Setup")),
                    showScrollHint = false,
                    onPageChanged = { page = it },
                    pagePositionDescription = { index, count -> "Page ${index + 1} of $count" },
                ) { _, item -> Box(Modifier.size(300.dp)) { Text("Body of ${item.title}") } }
            }
        }
        onNodeWithContentDescription("Page 1 of 2").assertExists()
        onNodeWithText("Body of Intro").performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(1, page)
        onNodeWithContentDescription("Page 2 of 2").assertExists()
    }

    @Test
    fun `replacing the page callback while settled delivers nothing and the next change once`() = runComposeUiTest {
        val first = mutableListOf<Int>()
        val second = mutableListOf<Int>()
        var callback by mutableStateOf<(Int) -> Unit>({ first += it })
        setContent {
            KmpTheme {
                PaginatedContent(
                    pages = listOf(PaginationPage("Intro"), PaginationPage("Setup"), PaginationPage("Done")),
                    showScrollHint = false,
                    onPageChanged = callback,
                ) { _, item -> Box(Modifier.size(300.dp)) { Text("Body of ${item.title}") } }
            }
        }
        waitForIdle()
        assertEquals(listOf(0), first)

        callback = { second += it }
        waitForIdle()
        callback = { second += it }
        waitForIdle()
        assertEquals(listOf(0), first)
        assertEquals(emptyList(), second)

        onNodeWithText("Body of Intro").performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(listOf(0), first)
        assertEquals(listOf(1), second)

        callback = { second += it }
        waitForIdle()
        assertEquals(listOf(1), second)
    }

    private fun pagesOf(count: Int) = List(count) { PaginationPage("Page title ${it + 1}") }

    @Test
    fun `caller owned pager with a zero count over empty pages renders nothing and reports nothing`() =
        runComposeUiTest {
            val reported = mutableListOf<Int>()
            setContent {
                KmpTheme {
                    val pagerState = rememberPagerState { 0 }
                    PaginatedContent(
                        pages = emptyList(),
                        pagerState = pagerState,
                        showScrollHint = false,
                        onPageChanged = { reported += it },
                    ) { _, _ -> Text("Body") }
                }
            }
            waitForIdle()
            onNodeWithText("Body").assertDoesNotExist()
            assertEquals(emptyList(), reported)
        }

    @Test
    fun `caller owned pager that reports pages over an empty list fails`() = runComposeUiTest {
        val failure = assertFailsWith<IllegalStateException> {
            setContent {
                KmpTheme {
                    val pagerState = rememberPagerState { 3 }
                    PaginatedContent(
                        pages = emptyList(),
                        pagerState = pagerState,
                        showScrollHint = false,
                    ) { _, _ -> Text("Body") }
                }
            }
            waitForIdle()
        }
        assertEquals(true, "0 pages" in failure.message.orEmpty(), failure.message)
        assertEquals(true, "pageCount is 3" in failure.message.orEmpty(), failure.message)
    }

    @Test
    fun `pager count above the page list that persists fails with both counts and the fix`() = runComposeUiTest {
        val failure = assertFailsWith<IllegalStateException> {
            setContent {
                KmpTheme {
                    val pagerState = rememberPagerState(initialPage = 3) { 4 }
                    PaginatedContent(
                        pages = pagesOf(2),
                        pagerState = pagerState,
                        showScrollHint = false,
                    ) { index, _ -> Text("Body $index") }
                }
            }
            waitForIdle()
        }
        val message = failure.message.orEmpty()
        assertEquals(true, "2 pages" in message && "pageCount is 4" in message, message)
        assertEquals(true, "pageCount = { pages.size }" in message, message)
    }

    @Test
    fun `pager count below the page list that persists fails`() = runComposeUiTest {
        val failure = assertFailsWith<IllegalStateException> {
            setContent {
                KmpTheme {
                    val pagerState = rememberPagerState { 2 }
                    PaginatedContent(
                        pages = pagesOf(4),
                        pagerState = pagerState,
                        showScrollHint = false,
                    ) { index, _ -> Text("Body $index") }
                }
            }
            waitForIdle()
        }
        assertEquals(true, "4 pages" in failure.message.orEmpty(), failure.message)
    }

    @Test
    fun `page count check passes for equal counts and names both counts when they differ`() {
        checkPageCountsMatch(pageListSize = 3, pagerPageCount = 3)
        checkPageCountsMatch(pageListSize = 0, pagerPageCount = 0)
        val failure = assertFailsWith<IllegalStateException> {
            checkPageCountsMatch(pageListSize = 2, pagerPageCount = 5)
        }
        val message = failure.message.orEmpty()
        assertEquals(true, "2 pages" in message && "pageCount is 5" in message, message)
        assertEquals(true, "pageCount = { pages.size }" in message, message)
    }

    @Test
    fun `library owned pager never fails when the page list changes size`() = runComposeUiTest {
        var total by mutableIntStateOf(3)
        setContent {
            KmpTheme {
                PaginatedContent(
                    pages = pagesOf(total),
                    showScrollHint = false,
                    initialPage = 2,
                    pagePositionDescription = { index, count -> "Position ${index + 1} of $count" },
                ) { index, _ -> Text("Body $index") }
            }
        }
        waitForIdle()
        total = 1
        waitForIdle()
        total = 4
        waitForIdle()
        onNodeWithContentDescription("Position 1 of 4").assertExists()
    }

    @Test
    fun `list shrinking a frame before the pager follows stays safe and then matches`() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        var pageTotal by mutableIntStateOf(3)
        var pagerTotal by mutableIntStateOf(3)
        mainClock.autoAdvance = false
        setContent {
            KmpTheme {
                val pagerState = rememberPagerState(initialPage = 2) { pagerTotal }
                PaginatedContent(
                    pages = pagesOf(pageTotal),
                    pagerState = pagerState,
                    showScrollHint = false,
                    onPageChanged = { reported += it },
                    pagePositionDescription = { index, count -> "Position ${index + 1} of $count" },
                ) { index, _ -> Text("Body $index") }
            }
        }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        onNodeWithText("Body 2").assertExists()
        onNodeWithContentDescription("Position 3 of 3").assertExists()

        pageTotal = 2
        mainClock.advanceTimeByFrame()
        onNodeWithText("Body 2").assertDoesNotExist()

        pagerTotal = 2
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithContentDescription("Position 2 of 2").assertExists()
        onNodeWithText("Body 1").assertExists()
        assertEquals(true, reported.all { it in 0..2 }, reported.toString())
        assertEquals(1, reported.last())
    }

    @Test
    fun `pager growing a frame before the list follows stays safe and then matches`() = runComposeUiTest {
        var pageTotal by mutableIntStateOf(2)
        var pagerTotal by mutableIntStateOf(2)
        mainClock.autoAdvance = false
        setContent {
            KmpTheme {
                val pagerState = rememberPagerState { pagerTotal }
                PaginatedContent(
                    pages = pagesOf(pageTotal),
                    pagerState = pagerState,
                    showScrollHint = false,
                    footerStyle = PageFooterStyle.PROGRESS,
                    pagePositionDescription = { index, count -> "Position ${index + 1} of $count" },
                ) { index, _ -> Text("Body $index") }
            }
        }
        mainClock.advanceTimeByFrame()
        mainClock.advanceTimeByFrame()
        pagerTotal = 3
        mainClock.advanceTimeByFrame()
        onNodeWithContentDescription("Position 1 of 2").assertExists()

        pageTotal = 3
        mainClock.autoAdvance = true
        waitForIdle()
        onNodeWithContentDescription("Position 1 of 3").assertExists()
    }

    @Test
    fun `pager and page list shrinking together stay on a valid page`() = runComposeUiTest {
        val reported = mutableListOf<Int>()
        var total by mutableIntStateOf(3)
        setContent {
            KmpTheme {
                val pagerState = rememberPagerState(initialPage = 2) { total }
                PaginatedContent(
                    pages = pagesOf(total),
                    pagerState = pagerState,
                    showScrollHint = false,
                    onPageChanged = { reported += it },
                    pagePositionDescription = { index, count -> "Position ${index + 1} of $count" },
                ) { index, _ -> Text("Body $index") }
            }
        }
        waitForIdle()
        total = 2
        waitForIdle()
        onNodeWithContentDescription("Position 2 of 2").assertExists()
        onNodeWithText("Body 1").assertExists()
        assertEquals(true, reported.all { it in 0..2 }, reported.toString())
        assertEquals(1, reported.last())
    }

    @Test
    fun `showcase feed renders headers and items`() = runComposeUiTest {
        var seeAll = 0
        setContent {
            KmpTheme {
                ShowcaseFeed {
                    section(title = "Recent", items = listOf("A", "B"), actionLabel = "See all", onAction = {
                        seeAll++
                    }) {
                        Text("Item $it")
                    }
                    customSection { Text("Banner") }
                }
            }
        }
        onNodeWithText("Item A").assertExists()
        onNodeWithText("Banner").assertExists()
        onNodeWithText("See all").performClick()
        assertEquals(1, seeAll)
    }

    @Test
    fun `flip card toggles between faces and announces the face`() = runComposeUiTest {
        setContent {
            KmpTheme {
                FlipCard(
                    front = { Text("Question") },
                    back = { Text("Answer") },
                    modifier = Modifier.size(200.dp),
                    frontLabel = "Front",
                    backLabel = "Back",
                )
            }
        }
        onNodeWithText("Answer").assertDoesNotExist()
        onNode(stateIs("Front")).performClick()
        waitForIdle()
        onNode(stateIs("Back")).assertExists()
        onNodeWithText("Answer").assertExists()
        onNodeWithText("Question").assertDoesNotExist()
    }

    @Test
    fun `hidden flip face cannot intercept the visible face action`() = runComposeUiTest {
        var frontClicks = 0
        var backClicks = 0
        setContent {
            KmpTheme {
                FlipCard(
                    front = { PrimaryButton("Front action", onClick = { frontClicks++ }) },
                    back = { PrimaryButton("Back action", onClick = { backClicks++ }) },
                    modifier = Modifier.size(200.dp),
                )
            }
        }
        onNodeWithText("Front action").performTouchInput { click() }
        runOnIdle {
            assertEquals(1, frontClicks)
            assertEquals(0, backClicks)
        }
    }

    @Test
    fun `hidden flip face is excluded from keyboard traversal`() = runComposeUiTest {
        setContent {
            KmpTheme {
                Column {
                    FlipCard(
                        front = { PrimaryButton("Front action", onClick = {}) },
                        back = { PrimaryButton("Back action", onClick = {}) },
                        modifier = Modifier.size(200.dp),
                    )
                    PrimaryButton("After card", onClick = {})
                }
            }
        }
        onNodeWithText("Front action").requestFocus()
        onNodeWithText("Front action").performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("After card").assertIsFocused()
    }

    @Test
    fun `page title slot may emit no layout nodes`() = runComposeUiTest {
        setContent {
            KmpTheme {
                PaginatedContent(
                    pages = listOf(PaginationPage("Intro")),
                    showScrollHint = false,
                    pageTitle = { _, _, _ -> },
                ) { _, item -> Text("Body of ${item.title}") }
            }
        }
        onNodeWithText("Body of Intro").assertExists()
    }

    @Test
    fun `forward only pages advance and cannot go back in right to left layouts`() = runComposeUiTest {
        var page = 0
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                KmpTheme {
                    PaginatedContent(
                        pages = listOf(PaginationPage("Intro"), PaginationPage("Setup")),
                        direction = PageDirection.UNIDIRECTIONAL,
                        showScrollHint = false,
                        onPageChanged = { page = it },
                    ) { _, item -> Box(Modifier.size(300.dp)) { Text("Body of ${item.title}") } }
                }
            }
        }
        onNodeWithText("Body of Intro").performTouchInput { swipeRight() }
        waitForIdle()
        assertEquals(1, page)
        onNodeWithText("Body of Setup").performTouchInput { swipeLeft() }
        waitForIdle()
        assertEquals(1, page)
    }

    @Test
    fun `tab bar and tab row select the tapped destination`() = runComposeUiTest {
        var selected by mutableStateOf("Home")
        var tab by mutableIntStateOf(0)
        setContent {
            KmpTheme {
                val icon = rememberVectorPainter(TestPlusIcon)
                Column {
                    ThemeTopAppBar(title = "Inbox")
                    ThemeTabRow(tabs = listOf("All", "Unread"), selectedIndex = tab, onItemSelected = { tab = it })
                    TabBar(
                        items = destinations.map { name ->
                            TabBarItemData(name, icon = { Icon(icon, null) }, label = { Text(name) })
                        },
                        selection = selected,
                        onSelectionChange = { selected = it },
                    )
                }
            }
        }
        onNodeWithText("Inbox").assertExists()
        onNodeWithText("Settings").performClick()
        onNodeWithText("Unread").performClick()
        waitForIdle()
        assertEquals("Settings", selected)
        assertEquals(1, tab)
        onNodeWithText("Settings").assertIsSelected()
    }

    @Test
    fun `adaptive scaffold uses a rail in wide windows and a bar in compact ones`() {
        fun render(width: Int, expectRail: Boolean) = runDesktopComposeUiTest(width = width, height = 600) {
            setContent {
                KmpTheme {
                    val icon = rememberVectorPainter(TestPlusIcon)
                    AdaptiveNavScaffold(
                        items = destinations.map { name ->
                            TabBarItemData(name, icon = { Icon(icon, null) }, contentDescription = name)
                        },
                        selection = "Home",
                        onSelectionChange = {},
                    ) { Text("Content") }
                }
            }
            // The rail and the bar both name destinations; the rail is a vertical column on the start edge.
            val home = onNodeWithContentDescription("Home").fetchSemanticsNode().boundsInRoot
            val search = onNodeWithContentDescription("Search").fetchSemanticsNode().boundsInRoot
            assertEquals(expectRail, search.top > home.top)
        }
        render(width = 1_000, expectRail = true)
        render(width = 400, expectRail = false)
    }
}
