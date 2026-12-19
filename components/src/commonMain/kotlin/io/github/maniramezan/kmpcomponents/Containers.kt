package io.github.maniramezan.kmpcomponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.window.DialogProperties
import kotlin.math.max
import androidx.compose.material3.Card as MaterialCard
import androidx.compose.material3.Snackbar as MaterialSnackbar
import androidx.compose.material3.Surface as MaterialSurface
import androidx.compose.material3.TextButton as MaterialTextButton

/**
 * An elevated, full-width card that stacks [content] with the standard gap. With [onClick] the
 * whole card is one click target at least the Material minimum height; buttons inside [content]
 * stay separately focusable. For a selectable card use [SelectableCard]; for a titled group use
 * [SectionCard].
 */
@Composable
public fun ThemeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.kmpSpacing.medium),
    content: @Composable ColumnScope.() -> Unit,
) {
    val column: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small),
            content = content,
        )
    }
    if (onClick != null) {
        MaterialCard(
            onClick = onClick,
            modifier = modifier.keyboardFocusOutline(
                CardDefaults.shape,
            ).fillMaxWidth().heightIn(min = minimumTouchTargetSize()),
            content = column,
        )
    } else {
        MaterialCard(modifier = modifier.fillMaxWidth(), content = column)
    }
}

/** A flat, full-width surface-colored container that stacks [content] with the standard gap. */
@Composable
public fun ThemeSurface(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(MaterialTheme.kmpSpacing.medium),
    content: @Composable ColumnScope.() -> Unit,
) {
    MaterialSurface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small),
            content = content,
        )
    }
}

/**
 * A modal bottom sheet that always opens fully expanded and pads and stacks [content]. Show it
 * conditionally and hide it in [onDismissRequest] (scrim tap, drag down, back).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.padding(MaterialTheme.kmpSpacing.large),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small),
            content = content,
        )
    }
}

/**
 * An alert dialog with a confirm action and an optional dismiss action. Pass `null` [dismissText]
 * for an acknowledge-only dialog. Dismissing it (outside tap, back, Esc) calls [onDismissRequest].
 * For the common two-button case, [ConfirmDialog] has English defaults.
 *
 * @param destructive uses the error color for the confirm button.
 */
@Composable
public fun ThemeDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    dismissText: String? = null,
    destructive: Boolean = false,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        title = { Text(title, modifier = Modifier.semantics { heading() }) },
        text = { Text(text) },
        confirmButton = { ThemeTextButton(text = confirmText, onClick = onConfirm, destructive = destructive) },
        dismissButton = dismissText?.let { label -> { ThemeTextButton(text = label, onClick = onDismissRequest) } },
    )
}

/**
 * An alert dialog whose body is caller-supplied content, such as a form with text fields,
 * selectors, and error or progress rows. The string overload of [ThemeDialog] and [ConfirmDialog]
 * are unchanged.
 *
 * **Visibility.** The caller owns it: compose the dialog to show it and leave it out of the
 * composition to hide it. There is no visibility parameter.
 *
 * **Dismissal.** Back, Esc, and an outside tap call [onDismissRequest] while [dismissible] is
 * true. Pass `dismissible = false` (for example while a request is in flight) to ignore all
 * three; the dialog then does not ask to close. [dismissAction] is a separate, ordinary button.
 * Disable it with [ThemeDialogAction.enabled] when it should not be pressed either.
 *
 * **Height.** The dialog is laid out inside the window's safe-drawing insets, which include the
 * soft keyboard, so it shrinks to the space the keyboard and system bars leave, in landscape too.
 * Normally the actions are pinned below the body and the title scrolls away with the body when the
 * space is short. When the space cannot fit a usable body, a [ThemeDialogBodyScroll.DIALOG] dialog
 * tightens its padding and keeps the actions pinned, so Save and Cancel stay in view above a soft
 * keyboard. Only when even the tightened, pinned action row does not fit (large font scales on a very
 * short window) are the actions moved to the end of the scrolling region, so their labels keep their
 * full height. In that case the dialog also fills the whole safe-drawing area with no outer margin,
 * so every touch inside the visible area scrolls the dialog instead of landing on the scrim, and
 * scrolling it hides the soft keyboard. The dialog then regains the height the keyboard took and
 * pins its actions again. The keyboard is not hidden while the user is only typing.
 *
 * **Scrolling.** [bodyScroll] chooses who owns the vertical scroll of the region above the
 * actions, so the actions remain reachable at small window heights and at large font scales:
 * - [ThemeDialogBodyScroll.DIALOG] (default): the dialog wraps the title and [content] in a
 *   vertically scrolling column. Use it for short forms. Do not put a lazy list, or anything else
 *   that scrolls vertically without a bounded height, in this mode.
 * - [ThemeDialogBodyScroll.CALLER]: the title and [content] are placed in a bounded,
 *   non-scrolling column. Put a `LazyColumn` or another scrollable in it, and give it
 *   `Modifier.weight(1f, fill = false)` when it should shrink to its content. The title and the
 *   actions stay pinned at every height, so a window too small for them clips the scrollable first.
 *
 * **Width.** The body is as wide as its widest child, at least 280 dp and at most 560 dp (Material's
 * dialog limits), and never wider than the platform's default dialog width, which keeps a margin
 * inside the window's safe-drawing area. Pass [width] for a fixed body width instead, such as a wide
 * table or a two-column form on a desktop window: the body is then exactly that wide, even beyond
 * 560 dp, and shrinks only to the safe-drawing width less a 24 dp margin on each side (and its height
 * to the safe-drawing height less the same margins). The margin is not part of the dialog, so a tap
 * there is an outside tap. [width] is ignored while the dialog fills the window because its actions
 * moved into the scrolling region (see Height).
 *
 * **Modifier.** [modifier] lands on the dialog's content box: inside the dialog layer and its
 * safe-drawing padding, outside Material's 280 to 560 dp limits, and wrapping the dialog's surface,
 * so its bounds are the surface's bounds. It never reaches the scrim or the dialog window. Use it for
 * a test tag, semantics, or to narrow the dialog with `Modifier.widthIn(max = ...)`. To widen it, use
 * [width], not a size in [modifier]: without [width] the platform's default dialog width still
 * applies. When [width] and a `widthIn(max = ...)` in [modifier] are both set, the narrower one wins.
 *
 * The title is a heading. [supportingText], when set, is drawn under it in the body style; it is
 * not a heading. It scrolls with the title and the body in [ThemeDialogBodyScroll.DIALOG] mode and
 * stays pinned with the title in [ThemeDialogBodyScroll.CALLER] mode. [content] gets the standard
 * small gap between its children, which size to their content; give form fields and messages
 * `Modifier.fillMaxWidth()` to fill the dialog. For errors that appear after the dialog is shown, use
 * a component that announces itself, such as [StatusMessage] or [FormTextField] with `errorText`.
 *
 * @param title shown as the dialog's heading.
 * @param onDismissRequest called when the user asks to close and [dismissible] is true.
 * @param confirmAction the primary action; by default a filled [PrimaryButton].
 * @param modifier applied to the dialog's content box around the surface; see Modifier above.
 * @param dismissAction an optional second action; by default an outlined [SecondaryButton].
 * @param dismissible whether back, Esc, and an outside tap call [onDismissRequest].
 * @param bodyScroll who owns the body's vertical scrolling.
 * @param supportingText optional text under the title, such as a one-line explanation; `null` shows none.
 * @param width a fixed body width; [Dp.Unspecified] (the default) sizes the body to its content.
 * @param content the dialog body.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun ThemeDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmAction: ThemeDialogAction,
    modifier: Modifier = Modifier,
    dismissAction: ThemeDialogAction? = null,
    dismissible: Boolean = true,
    bodyScroll: ThemeDialogBodyScroll = ThemeDialogBodyScroll.DIALOG,
    supportingText: String? = null,
    width: Dp = Dp.Unspecified,
    content: @Composable ColumnScope.() -> Unit,
) {
    val insets = WindowInsets.safeDrawing
    val density = LocalDensity.current
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val availableHeight = with(density) {
        (windowHeight - insets.getTop(density) - insets.getBottom(density)).toDp()
    }
    val layout = if (bodyScroll == ThemeDialogBodyScroll.DIALOG) {
        themeDialogLayout(availableHeight, density.fontScale)
    } else {
        ThemeDialogLayout.PINNED
    }
    val actionsInline = layout == ThemeDialogLayout.INLINE
    val tight = layout != ThemeDialogLayout.PINNED
    val fixedWidth = !actionsInline && width.isSpecified
    val windowModifier = if (actionsInline) Modifier.fillMaxSize() else Modifier
    BasicAlertDialog(
        onDismissRequest = { if (dismissible) onDismissRequest() },
        modifier = windowModifier
            .windowInsetsPadding(insets)
            .then(if (fixedWidth) Modifier.themeDialogWindowMargin() else Modifier)
            .then(modifier)
            .then(if (fixedWidth) Modifier.width(width) else Modifier),
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible,
            usePlatformDefaultWidth = !actionsInline && !fixedWidth,
        ),
    ) {
        ThemeDialogSurface(compact = tight, fillWindow = actionsInline) {
            val inlineActions = if (actionsInline) ThemeDialogInlineActions(confirmAction, dismissAction) else null
            Box(Modifier.weight(1f, fill = false)) {
                ThemeDialogBody(
                    title = title,
                    supportingText = supportingText,
                    bodyScroll = bodyScroll,
                    inlineActions = inlineActions,
                    content = content,
                )
            }
            if (!actionsInline) {
                val gap = if (tight) MaterialTheme.kmpSpacing.small else THEME_DIALOG_BODY_ACTIONS_GAP
                FlowRow(
                    modifier = Modifier.align(Alignment.End).padding(top = gap),
                    horizontalArrangement = Arrangement.spacedBy(THEME_DIALOG_ACTION_SPACING, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(THEME_DIALOG_ACTION_ROW_SPACING),
                ) {
                    dismissAction?.let { ThemeDialogActionButton(it, ThemeDialogActionEmphasis.SECONDARY) }
                    ThemeDialogActionButton(confirmAction, ThemeDialogActionEmphasis.PRIMARY)
                }
            }
        }
    }
}

/** Retained for binary compatibility; use the overload with `supportingText` and `width`. */
@Deprecated("Retained for binary compatibility", level = DeprecationLevel.HIDDEN)
@Composable
public fun ThemeDialog(
    title: String,
    onDismissRequest: () -> Unit,
    confirmAction: ThemeDialogAction,
    modifier: Modifier = Modifier,
    dismissAction: ThemeDialogAction? = null,
    dismissible: Boolean = true,
    bodyScroll: ThemeDialogBodyScroll = ThemeDialogBodyScroll.DIALOG,
    content: @Composable ColumnScope.() -> Unit,
): Unit = ThemeDialog(
    title = title,
    onDismissRequest = onDismissRequest,
    confirmAction = confirmAction,
    modifier = modifier,
    dismissAction = dismissAction,
    dismissible = dismissible,
    bodyScroll = bodyScroll,
    supportingText = null,
    width = Dp.Unspecified,
    content = content,
)

/**
 * Keeps a window margin around a fixed-width dialog, which turns off the platform's default dialog
 * width and its margin. It narrows the constraints instead of padding the content, so the margin
 * stays outside the dialog and a tap there still counts as an outside tap.
 */
private fun Modifier.themeDialogWindowMargin(): Modifier = layout { measurable, constraints ->
    val margin = THEME_DIALOG_WINDOW_MARGIN.roundToPx() * 2
    val maxWidth = if (constraints.hasBoundedWidth) {
        (constraints.maxWidth - margin).coerceAtLeast(0)
    } else {
        constraints.maxWidth
    }
    val maxHeight = if (constraints.hasBoundedHeight) {
        (constraints.maxHeight - margin).coerceAtLeast(0)
    } else {
        constraints.maxHeight
    }
    val placeable = measurable.measure(
        Constraints(
            minWidth = constraints.minWidth.coerceAtMost(maxWidth),
            maxWidth = maxWidth,
            minHeight = constraints.minHeight.coerceAtMost(maxHeight),
            maxHeight = maxHeight,
        ),
    )
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

@Composable
private fun ThemeDialogSurface(
    compact: Boolean,
    fillWindow: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padding = if (compact) MaterialTheme.kmpSpacing.small else THEME_DIALOG_PADDING
    MaterialSurface(
        modifier = if (fillWindow) Modifier.fillMaxSize() else Modifier,
        shape = AlertDialogDefaults.shape,
        color = AlertDialogDefaults.containerColor,
        tonalElevation = AlertDialogDefaults.TonalElevation,
    ) {
        CompositionLocalProvider(LocalContentColor provides AlertDialogDefaults.textContentColor) {
            ProvideTextStyle(MaterialTheme.typography.bodyMedium) {
                Column(modifier = Modifier.padding(padding), content = content)
            }
        }
    }
}

/** How a [ThemeDialog] with a dialog-owned scroll arranges its padding and actions for a given height. */
internal enum class ThemeDialogLayout {
    /** Standard padding, actions pinned below the scrolling body. */
    PINNED,

    /** Tightened padding, actions still pinned; used when the standard padding would crowd the body. */
    PINNED_TIGHT,

    /** Tightened padding, actions at the end of the scrolling region; used when pinned actions cannot fit. */
    INLINE,
}

/**
 * Picks the [ThemeDialogLayout] for a dialog-owned scroll from the height left by the safe-drawing
 * insets. [BasicAlertDialog] keeps a margin around its content, so that is taken off before sizing.
 * The standard layout needs room for a usable body; the tightened pinned layout needs only the
 * action row, which keeps Save and Cancel in view above a soft keyboard at normal font scales; below
 * that the actions scroll with the body so a large font scale cannot clip their labels. The action
 * row and body minimums grow with [fontScale] because the labels and the fields do.
 */
internal fun themeDialogLayout(availableHeight: Dp, fontScale: Float): ThemeDialogLayout {
    val scale = max(1f, fontScale)
    val room = availableHeight.value - THEME_DIALOG_WINDOW_MARGIN.value * 2
    val actionRow = max(THEME_DIALOG_ACTION_MIN_HEIGHT.value, THEME_DIALOG_ACTION_LINE_HEIGHT.value * scale)
    val body = THEME_DIALOG_BODY_MIN_HEIGHT.value * scale
    val standard = THEME_DIALOG_PADDING.value * 2 + THEME_DIALOG_BODY_ACTIONS_GAP.value + actionRow + body
    val tight = THEME_DIALOG_TIGHT_PADDING.value * 3 + actionRow
    return when {
        room >= standard -> ThemeDialogLayout.PINNED
        room >= tight -> ThemeDialogLayout.PINNED_TIGHT
        else -> ThemeDialogLayout.INLINE
    }
}

private val THEME_DIALOG_PADDING = 24.dp
private val THEME_DIALOG_TIGHT_PADDING = 8.dp
private val THEME_DIALOG_WINDOW_MARGIN = 24.dp
private val THEME_DIALOG_BODY_ACTIONS_GAP = 24.dp
private val THEME_DIALOG_ACTION_SPACING = 8.dp
private val THEME_DIALOG_ACTION_ROW_SPACING = 12.dp
private val THEME_DIALOG_ACTION_MIN_HEIGHT = 48.dp
private val THEME_DIALOG_ACTION_LINE_HEIGHT = 28.dp
private val THEME_DIALOG_BODY_MIN_HEIGHT = 40.dp

private class ThemeDialogInlineActions(val confirm: ThemeDialogAction, val dismiss: ThemeDialogAction?)

/** Who owns the vertical scrolling of a [ThemeDialog] body. */
public enum class ThemeDialogBodyScroll {
    /** The dialog scrolls its body. Use for short forms; do not place a vertical lazy list inside. */
    DIALOG,

    /** The caller scrolls inside a bounded body, for lazy lists and other scrollables. */
    CALLER,
}

/** The visual weight of a [ThemeDialogAction] button. */
public enum class ThemeDialogActionEmphasis {
    /** A filled [PrimaryButton]. */
    PRIMARY,

    /** An outlined [SecondaryButton]. */
    SECONDARY,

    /** A low-emphasis [ThemeTextButton] in the primary color, for tertiary or dismissive actions. */
    TEXT,

    /**
     * A [ThemeTextButton] in the error color, for actions such as "Delete". It looks like the
     * destructive confirm button of the string [ThemeDialog] overload.
     */
    DESTRUCTIVE,
}

/**
 * One button of the slot-based [ThemeDialog]. [label] is the visible and accessible text,
 * [enabled] is independent of the dialog's other action, and [emphasis] picks the button style.
 * A null [emphasis] uses [ThemeDialogActionEmphasis.PRIMARY] for the confirm action and
 * [ThemeDialogActionEmphasis.SECONDARY] for the dismiss action.
 */
@Immutable
public data class ThemeDialogAction(
    public val label: String,
    public val onClick: () -> Unit,
    public val enabled: Boolean = true,
    public val emphasis: ThemeDialogActionEmphasis? = null,
)

@Composable
private fun ThemeDialogBody(
    title: String,
    supportingText: String?,
    bodyScroll: ThemeDialogBodyScroll,
    inlineActions: ThemeDialogInlineActions?,
    content: @Composable ColumnScope.() -> Unit,
) {
    val gap = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small)
    val body: @Composable ColumnScope.() -> Unit = {
        val headerGap = Modifier.padding(bottom = MaterialTheme.kmpSpacing.small)
        Text(
            text = title,
            modifier = (if (supportingText == null) headerGap else Modifier).semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        if (supportingText != null) {
            Text(
                text = supportingText,
                modifier = headerGap,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        content()
        if (inlineActions != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(top = MaterialTheme.kmpSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small, Alignment.End),
                verticalArrangement = gap,
            ) {
                inlineActions.dismiss?.let { ThemeDialogActionButton(it, ThemeDialogActionEmphasis.SECONDARY) }
                ThemeDialogActionButton(inlineActions.confirm, ThemeDialogActionEmphasis.PRIMARY)
            }
        }
    }
    when (bodyScroll) {
        ThemeDialogBodyScroll.DIALOG -> Column(
            modifier = Modifier
                .then(if (inlineActions != null) Modifier.hideKeyboardOnScroll() else Modifier)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = gap,
            content = body,
        )

        ThemeDialogBodyScroll.CALLER -> Column(verticalArrangement = gap, content = body)
    }
}

/**
 * Whether a user scroll should hide the soft keyboard: only while the keyboard takes space
 * ([imeHeight] above zero) and the gesture actually moves ([scrollDelta] is not zero), so typing
 * and taps never hide it.
 */
internal fun themeDialogHidesKeyboardOnScroll(imeHeight: Int, scrollDelta: Float): Boolean =
    imeHeight > 0 && scrollDelta != 0f

/**
 * Hides the soft keyboard when the user scrolls the content below, in the pre-scroll phase so it
 * also fires when the content is too short to consume the gesture. The keyboard hiding gives the
 * dialog back the height it took, which makes it pin its actions again.
 */
@Composable
private fun Modifier.hideKeyboardOnScroll(): Modifier {
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val imeInsets = WindowInsets.ime
    val connection = remember(density, keyboard, imeInsets) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput &&
                    themeDialogHidesKeyboardOnScroll(imeInsets.getBottom(density), available.y)
                ) {
                    keyboard?.hide()
                }
                return Offset.Zero
            }
        }
    }
    return nestedScroll(connection)
}

@Composable
private fun ThemeDialogActionButton(action: ThemeDialogAction, defaultEmphasis: ThemeDialogActionEmphasis) {
    when (action.emphasis ?: defaultEmphasis) {
        ThemeDialogActionEmphasis.PRIMARY ->
            PrimaryButton(text = action.label, onClick = action.onClick, enabled = action.enabled)

        ThemeDialogActionEmphasis.SECONDARY ->
            SecondaryButton(text = action.label, onClick = action.onClick, enabled = action.enabled)

        ThemeDialogActionEmphasis.TEXT ->
            ThemeTextButton(text = action.label, onClick = action.onClick, enabled = action.enabled)

        ThemeDialogActionEmphasis.DESTRUCTIVE ->
            ThemeTextButton(
                text = action.label,
                onClick = action.onClick,
                enabled = action.enabled,
                destructive = true,
            )
    }
}

/**
 * A snackbar message with an optional action, usable on its own or as a `SnackbarHost`'s
 * `snackbar` slot. Standalone it announces itself politely. The action shows when both
 * [actionLabel] and [onAction] are set.
 */
@Composable
public fun ThemeSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    MaterialSnackbar(
        modifier = modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        action = if (actionLabel != null && onAction != null) {
            {
                MaterialTextButton(
                    onClick = onAction,
                    modifier = Modifier.keyboardFocusOutline(color = MaterialTheme.colorScheme.inverseOnSurface),
                ) {
                    Text(actionLabel, color = MaterialTheme.colorScheme.inversePrimary)
                }
            }
        } else {
            null
        },
    ) {
        Text(message)
    }
}
