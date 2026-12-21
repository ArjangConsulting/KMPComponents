package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember

/**
 * Keeps a lazy list scrolled to its last item while the reader is already there, and leaves it alone
 * once they scroll back. [ChatLog] uses it; call it for any other list whose newest item is at the
 * end and grows or changes, such as a timeline of cards ending in a streaming item.
 *
 * Timing contract: whether to follow is decided during composition, when [itemCount] or
 * [latestItemVersion] changes, before that change is laid out. The list follows when, at that
 * moment, it could not scroll forward ([LazyListState.canScrollForward] is `false`), meaning the
 * reader was at the end. The layout pass for that change then already shows the end of the last
 * item, so a last item taller than the viewport is followed to its bottom. Following never
 * animates, so it needs no reduced-motion setting and updates on consecutive frames cannot
 * interrupt it. A reader who has scrolled back is never moved.
 *
 * Call it in the same composition that emits the list, with values read from the same state the
 * list renders, so the decision sees the old layout. Checking `canScrollForward` after the change
 * (in a `LaunchedEffect` or `snapshotFlow`) sees the new, longer content and never follows. The
 * keys are the count and version rather than the list instance, so a snapshot-state list mutated in
 * place follows as well as a replaced list does.
 *
 * ```
 * val listState = rememberLazyListState()
 * FollowLatestEffect(
 *     listState = listState,
 *     itemCount = cards.size + 1,
 *     latestItemVersion = streamingText.length,
 * )
 * LazyColumn(state = listState) {
 *     items(cards, key = { it.id }) { TimelineCard(it) }
 *     item(key = "streaming") { Text(streamingText) }
 * }
 * ```
 *
 * The first composition counts as a change, so a list that starts at its end follows from the start.
 *
 * @param listState the state of the list to follow.
 * @param itemCount the total number of items the list emits, headers and footers included; the
 *   last of them, at index `itemCount - 1`, is the one followed. Nothing happens while it is zero.
 * @param latestItemVersion any value that changes when the last item's content changes size, such
 *   as its text, text length, or state. `null` follows only additions and removals. It must track
 *   what the item renders: when the item shows something derived from the data, such as the prefix
 *   from [rememberTypewriterReveal], pass that (`revealed.value.length`), not the source text.
 *   Otherwise the item keeps growing after the last version change and its end is lost.
 */
@Composable
public fun FollowLatestEffect(
    listState: LazyListState,
    itemCount: Int,
    latestItemVersion: Any? = null,
) {
    // Keyed on what triggers a follow, not on a list instance: a mutable list keeps its identity as
    // it changes, and the decision must be made before the change is laid out.
    val followUpdate = remember(itemCount, latestItemVersion) { !listState.canScrollForward }
    // Requested while the change is applied, so the measure pass that lays it out already shows the
    // end. A coroutine would run later and leave frames, and the next decision, away from the end.
    DisposableEffect(listState, itemCount, latestItemVersion) {
        if (followUpdate && itemCount > 0) {
            listState.requestScrollToItem(itemCount - 1, scrollOffset = END_OF_ITEM)
        }
        onDispose {}
    }
}

// Past the end of any item; the list clamps it. Half of the range leaves room for layout arithmetic.
private const val END_OF_ITEM = Int.MAX_VALUE / 2
