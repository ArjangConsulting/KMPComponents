package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A full-size, vertically scrolling [Column] for a form screen: children are spaced by
 * [verticalArrangement] and inset by [contentPadding], both from the spacing tokens by default.
 * The padding scrolls with the content, so the last field is not stuck against the bottom edge.
 *
 * [contentPadding] defaults to the medium spacing on all sides. A host that already insets its
 * content (a scaffold with content padding, a card, a dialog body) would inset twice, so pass
 * `contentPadding = PaddingValues()` when hosted that way.
 *
 * Every parameter is optional and the first is [modifier], so pass arguments by name.
 *
 * Like [Column], this function is `inline`, so [content] may use a non-local `return` from the
 * enclosing function.
 *
 * [scrollState] is owned by the caller so a screen can read or restore the position; the default
 * is remembered and saved. A focused text field scrolls into view as it does in any scrolling
 * [Column]. To keep a field visible above the on-screen keyboard, give the form (or an ancestor)
 * `Modifier.imePadding()` or the host's equivalent inset handling; the form does not consume window
 * insets itself.
 *
 * The content scope is a [ColumnScope] inside an unbounded-height scroll, so do not put a
 * `LazyColumn` or any other vertically scrolling or `weight`-based child in it; use a `LazyColumn`
 * directly for long lists. For a footer that stays pinned, place the form with `Modifier.weight(1f)`
 * in a [Column] above the footer.
 */
@Composable
public inline fun ScrollableForm(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.kmpSpacing.medium),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(MaterialTheme.kmpSpacing.medium),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(scrollState).padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}
