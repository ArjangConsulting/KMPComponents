package io.github.maniramezan.kmpcomponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerScope
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.roundToInt

/** One page of a [PaginatedContent], with the [title] shown in its title row. */
@Immutable
public data class PaginationPage(public val title: String)

/** Where the current page's title sits in a [PaginatedContent] title row. */
public enum class PageTitleAlignment {
    /** At the start edge. */
    LEADING,

    /** At the end edge. */
    TRAILING,

    /** Centered; an incoming title slides from the start edge to the center as it settles. */
    CENTER,
}

/** Whether a [PaginatedContent] can be swiped back as well as forward. */
public enum class PageDirection {
    BIDIRECTIONAL,

    /** Forward only, for step-by-step flows. */
    UNIDIRECTIONAL,
}

/** The position footer under a [PaginatedContent]. */
public enum class PageFooterStyle { DOTS, PROGRESS, NONE }

/**
 * Horizontally paged content whose title row scrolls in step with the pages: each title is a page
 * width from its neighbors, so the next title slides in as the user swipes. This overload owns its
 * [PagerState].
 *
 * @param showScrollHint briefly nudges the first page on first display to show it can be swiped.
 *   Skipped when the system reduces motion.
 * @param onPageChanged reports the settled page, once initially and then once per change; see the
 *   [PagerState] overload for the exact delivery rules.
 * @param pagePositionDescription builds the footer's spoken position, such as
 *   `{ index, count -> "Page ${index + 1} of $count" }`; `null` keeps the footer silent.
 */
@Composable
public fun PaginatedContent(
    pages: List<PaginationPage>,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    titleAlignment: PageTitleAlignment = PageTitleAlignment.LEADING,
    direction: PageDirection = PageDirection.BIDIRECTIONAL,
    footerStyle: PageFooterStyle = PageFooterStyle.DOTS,
    showScrollHint: Boolean = true,
    onPageChanged: ((Int) -> Unit)? = null,
    pagePositionDescription: ((pageIndex: Int, pageCount: Int) -> String)? = null,
    pageTitle: @Composable (pageIndex: Int, page: PaginationPage, progress: Float) -> Unit =
        { _, page, progress -> DefaultPageTitle(page.title, progress) },
    pageContent: @Composable PagerScope.(pageIndex: Int, page: PaginationPage) -> Unit,
) {
    if (pages.isEmpty()) return
    val pagerState = rememberPagerState(initialPage = initialPage.coerceIn(0, pages.lastIndex)) { pages.size }
    PaginatedPager(
        pages = pages,
        pagerState = pagerState,
        modifier = modifier,
        titleAlignment = titleAlignment,
        direction = direction,
        footerStyle = footerStyle,
        showScrollHint = showScrollHint,
        onPageChanged = onPageChanged,
        pagePositionDescription = pagePositionDescription,
        pageTitle = pageTitle,
        pageContent = pageContent,
    )
}

/**
 * [PaginatedContent] driven by a caller-owned [pagerState], for jumping to pages from outside.
 *
 * [onPageChanged] reports the settled page: once with the page that is settled when it is first
 * supplied, then once for each later change of the settled page. Recomposing with a different
 * lambda does not report again; the latest lambda receives the next change, so an inline lambda
 * is safe. It is not called while a swipe or an animated scroll is in progress. Passing `null`
 * stops reporting, and passing a lambda again reports the then-settled page once more. The index
 * is always a valid index into [pages]; see the count contract below.
 *
 * **Count contract.** [pages] and [PagerState.pageCount] describe the same pages, so they must stay
 * equal. When the list can change, make the pager's count follow it by reading the list in the count
 * lambda:
 * ```
 * val pages by viewModel.pages
 * val pagerState = rememberPagerState { pages.size }
 * PaginatedContent(pages = pages, pagerState = pagerState) { index, page -> /* ... */ }
 * ```
 * A count that stays different from [pages] is a programming error and fails loudly: when the two
 * still differ a couple of frames after the mismatch appeared, composition throws an
 * [IllegalStateException] that names both counts and the fix (`pageCount = { pages.size }`). An
 * empty [pages] list is checked the same way, so a pager that reports pages over an empty list
 * fails too; use a count of `0` while there is nothing to show.
 *
 * The two can legitimately disagree for a single frame while the list and the pager update in
 * separate frames, and this function stays safe then: it never indexes [pages] out of range. A pager
 * page past the end of [pages] shows no content, the footer counts only pages that exist in both
 * ([pages] and the pager), its position is clamped to the last of them, and [onPageChanged] reports
 * the settled page clamped to the last index of [pages]. A [pages] list that is empty renders
 * nothing.
 *
 * @throws IllegalStateException when [PagerState.pageCount] and [pages] still differ after the
 *   transient frame has passed.
 */
@Composable
public fun PaginatedContent(
    pages: List<PaginationPage>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    titleAlignment: PageTitleAlignment = PageTitleAlignment.LEADING,
    direction: PageDirection = PageDirection.BIDIRECTIONAL,
    footerStyle: PageFooterStyle = PageFooterStyle.DOTS,
    showScrollHint: Boolean = true,
    onPageChanged: ((Int) -> Unit)? = null,
    pagePositionDescription: ((pageIndex: Int, pageCount: Int) -> String)? = null,
    pageTitle: @Composable (pageIndex: Int, page: PaginationPage, progress: Float) -> Unit =
        { _, page, progress -> DefaultPageTitle(page.title, progress) },
    pageContent: @Composable PagerScope.(pageIndex: Int, page: PaginationPage) -> Unit,
) {
    VerifyPageCount(pageListSize = pages.size, pagerState = pagerState)
    PaginatedPager(
        pages = pages,
        pagerState = pagerState,
        modifier = modifier,
        titleAlignment = titleAlignment,
        direction = direction,
        footerStyle = footerStyle,
        showScrollHint = showScrollHint,
        onPageChanged = onPageChanged,
        pagePositionDescription = pagePositionDescription,
        pageTitle = pageTitle,
        pageContent = pageContent,
    )
}

/**
 * The shared layout. Out-of-range pages render nothing so a one-frame count mismatch cannot index
 * past [pages]; the persistent case is rejected by [VerifyPageCount] before this runs.
 */
@Composable
private fun PaginatedPager(
    pages: List<PaginationPage>,
    pagerState: PagerState,
    modifier: Modifier,
    titleAlignment: PageTitleAlignment,
    direction: PageDirection,
    footerStyle: PageFooterStyle,
    showScrollHint: Boolean,
    onPageChanged: ((Int) -> Unit)?,
    pagePositionDescription: ((pageIndex: Int, pageCount: Int) -> String)?,
    pageTitle: @Composable (pageIndex: Int, page: PaginationPage, progress: Float) -> Unit,
    pageContent: @Composable PagerScope.(pageIndex: Int, page: PaginationPage) -> Unit,
) {
    if (pages.isEmpty()) return
    val latestOnPageChanged by rememberUpdatedState(onPageChanged)
    val lastPageIndex = remember { mutableIntStateOf(pages.lastIndex) }
    SideEffect { lastPageIndex.intValue = pages.lastIndex }
    val reportsPages = onPageChanged != null
    if (reportsPages) {
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage.coerceAtMost(lastPageIndex.intValue) }
                .distinctUntilChanged()
                .collect { latestOnPageChanged?.invoke(it) }
        }
    }
    val reachableCount = minOf(pages.size, pagerState.pageCount)
    val hint = showScrollHint && pages.size > 1 && decorativeAnimationsEnabled()
    val motion = MaterialTheme.kmpMotion
    if (hint) {
        LaunchedEffect(pagerState) {
            delay(motion.deliberateMillis.toLong())
            if (pagerState.currentPage < pages.lastIndex) {
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage,
                    pageOffsetFraction = SCROLL_HINT_FRACTION,
                    animationSpec = tween(motion.deliberateMillis),
                )
                pagerState.animateScrollToPage(pagerState.currentPage, animationSpec = tween(motion.standardMillis))
            }
        }
    }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val forwardOnly = remember(direction, isRtl) {
        if (direction == PageDirection.UNIDIRECTIONAL) ForwardOnlyNestedScrollConnection(isRtl) else null
    }
    val spacing = MaterialTheme.kmpSpacing
    Column(modifier = modifier.fillMaxWidth()) {
        ScrollingTitleRow(pages, pagerState, titleAlignment, pageTitle, Modifier.fillMaxWidth())
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().then(forwardOnly?.let { Modifier.nestedScroll(it) } ?: Modifier),
        ) { pageIndex -> pages.getOrNull(pageIndex)?.let { page -> pageContent(pageIndex, page) } }
        if (reachableCount > 1) {
            when (footerStyle) {
                PageFooterStyle.DOTS -> ClampedPageIndicator(
                    pagerState = pagerState,
                    pageCount = reachableCount,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = spacing.small),
                    pagePositionDescription = pagePositionDescription,
                )

                PageFooterStyle.PROGRESS -> PageProgress(
                    pageCount = reachableCount,
                    pagerState = pagerState,
                    describe = pagePositionDescription,
                    modifier = Modifier.fillMaxWidth().padding(
                        top = spacing.small,
                        start = spacing.medium,
                        end = spacing.medium,
                    ),
                )

                PageFooterStyle.NONE -> Unit
            }
        }
    }
}

/** [PageIndicator] over [pageCount] pages that reads the pager's page itself, clamped into range. */
@Composable
private fun ClampedPageIndicator(
    pagerState: PagerState,
    pageCount: Int,
    modifier: Modifier,
    pagePositionDescription: ((pageIndex: Int, pageCount: Int) -> String)?,
) {
    PageIndicator(
        pageCount = pageCount,
        currentPage = pagerState.currentPage,
        modifier = modifier,
        pagePositionDescription = pagePositionDescription,
    )
}

/**
 * Fails when a caller-owned pager's count and the page list still differ after the frames in which a
 * list and a pager can legitimately update separately. The check runs in an effect, so the error is
 * thrown on the composition's coroutine and crashes it instead of being swallowed. The effect only
 * exists while the counts differ and is disposed as soon as they match, which skips a mismatch that
 * resolves within the grace frames. The library-owned overload never calls this: its pager count is
 * the list size by construction.
 */
@Composable
private fun VerifyPageCount(pageListSize: Int, pagerState: PagerState) {
    val pagerCount = pagerState.pageCount
    if (pagerCount != pageListSize) {
        LaunchedEffect(pagerState, pageListSize, pagerCount) {
            repeat(PAGE_COUNT_GRACE_FRAMES) { withFrameNanos { } }
            checkPageCountsMatch(pageListSize, pagerState.pageCount)
        }
    }
}

/**
 * Throws an [IllegalStateException] naming both counts when [pageListSize] and [pagerPageCount]
 * differ. The persistent-mismatch rule of [PaginatedContent]'s count contract.
 */
internal fun checkPageCountsMatch(pageListSize: Int, pagerPageCount: Int) {
    check(pageListSize == pagerPageCount) {
        "PaginatedContent was given $pageListSize pages but its PagerState.pageCount is $pagerPageCount. " +
            "The two must describe the same pages; pass pageCount = { pages.size } to rememberPagerState " +
            "so the pager's count follows the page list."
    }
}

/** Frames a list-versus-pager mismatch may last before it counts as a persistent caller bug. */
private const val PAGE_COUNT_GRACE_FRAMES = 2

private const val SCROLL_HINT_FRACTION = 0.25f

/** Swallows backward drags and flings so a unidirectional pager can only move forward. */
private class ForwardOnlyNestedScrollConnection(private val isRtl: Boolean) : NestedScrollConnection {
    private fun isBackward(deltaX: Float): Boolean = if (isRtl) deltaX < 0f else deltaX > 0f

    // The pager's own settle animation is not user input, so a cancelled swipe still snaps back.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (isBackward(available.x) && source == NestedScrollSource.UserInput) Offset(available.x, 0f) else Offset.Zero

    override suspend fun onPreFling(available: Velocity): Velocity =
        if (isBackward(available.x)) Velocity(available.x, 0f) else Velocity.Zero
}

/**
 * The title row. Each title occupies a page-wide slot that scrolls with the pager. In center
 * alignment the current title's anchor moves from the start edge to the center as it settles.
 */
@Composable
private fun ScrollingTitleRow(
    pages: List<PaginationPage>,
    pagerState: PagerState,
    titleAlignment: PageTitleAlignment,
    pageTitle: @Composable (pageIndex: Int, page: PaginationPage, progress: Float) -> Unit,
    modifier: Modifier,
) {
    // A stable state per page keeps scroll frames from recreating the title lambdas.
    val progressStates = remember { mutableMapOf<Int, MutableFloatState>() }
    val spacing = MaterialTheme.kmpSpacing
    SubcomposeLayout(
        modifier.clipToBounds().padding(horizontal = spacing.medium, vertical = spacing.small),
    ) { constraints ->
        val currentPage = pagerState.currentPage
        val continuousPage = currentPage + pagerState.currentPageOffsetFraction
        val width = constraints.maxWidth
        val visible = ((currentPage - 1)..(currentPage + 1)).filter { it in pages.indices }
        val measured = visible.associateWith { index ->
            val progress = titleProgress(index, continuousPage)
            val state = progressStates.getOrPut(index) { mutableFloatStateOf(progress) }
            state.floatValue = progress
            subcompose("title_$index") {
                val value by state
                Box { pageTitle(index, pages[index], value) }
            }.first().measure(constraints.copy(minWidth = 0))
        }
        val height = measured.values.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            measured.forEach { (index, placeable) ->
                val x = titleOffset(index - continuousPage, width, placeable.width, titleAlignment)
                // placeRelative mirrors in right-to-left layouts.
                placeable.placeRelative(x, (height - placeable.height) / 2)
            }
        }
    }
}

/** How selected a title is: `1f` on the current page, `0f` a page or more away. */
internal fun titleProgress(
    index: Int,
    continuousPage: Float,
): Float = (1f - abs(index - continuousPage)).coerceIn(0f, 1f)

/** The title's x position in a row [rowWidth] wide when it is [pageOffset] pages from current. */
internal fun titleOffset(pageOffset: Float, rowWidth: Int, titleWidth: Int, alignment: PageTitleAlignment): Int {
    val slot = pageOffset * rowWidth
    val anchor = when (alignment) {
        PageTitleAlignment.LEADING -> 0f
        PageTitleAlignment.TRAILING -> (rowWidth - titleWidth).toFloat()
        PageTitleAlignment.CENTER -> (rowWidth - titleWidth) / 2f * (1f - abs(pageOffset)).coerceIn(0f, 1f)
    }
    return (slot + anchor).roundToInt()
}

@Composable
private fun DefaultPageTitle(title: String, progress: Float) {
    val colors = MaterialTheme.colorScheme
    val selected = progress > HALF
    val container by animateColorAsState(if (selected) colors.primary else Color.Transparent, label = "titleContainer")
    val text by animateColorAsState(if (selected) colors.onPrimary else colors.onSurfaceVariant, label = "titleText")
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = MaterialTheme.kmpSpacing.medium, vertical = MaterialTheme.kmpSpacing.extraSmall),
        contentAlignment = Alignment.Center,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = text)
    }
}

@Composable
private fun PageProgress(
    pageCount: Int,
    pagerState: PagerState,
    describe: ((Int, Int) -> String)?,
    modifier: Modifier,
) {
    val current = pagerState.currentPage.coerceIn(0, pageCount - 1)
    val description = describe?.invoke(current, pageCount)
    // The footer replaces the progress bar's own unnamed semantics: silent without a description,
    // otherwise one named, announced element with the settled position and a full-size hit region.
    Box(
        modifier = modifier
            .then(if (description.isNullOrBlank()) Modifier else Modifier.heightIn(min = minimumTouchTargetSize()))
            .clearAndSetSemantics {
                if (!description.isNullOrBlank()) {
                    contentDescription = description
                    liveRegion = LiveRegionMode.Polite
                    progressBarRangeInfo = ProgressBarRangeInfo(current.toFloat() / (pageCount - 1), 0f..1f)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        LinearProgressIndicator(
            // The offset is read in the progress lambda, so scrolling redraws without recomposing.
            progress = {
                ((pagerState.currentPage + pagerState.currentPageOffsetFraction) / (pageCount - 1)).coerceIn(0f, 1f)
            },
            modifier = Modifier.fillMaxWidth().clip(CircleShape),
        )
    }
}

private const val HALF = 0.5f
