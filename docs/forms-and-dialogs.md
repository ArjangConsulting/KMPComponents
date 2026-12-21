# Forms and dialogs

A recipe for putting a form in a `ThemeDialog`: text fields, selectors, an error row, and a loading
state. The dialog owns layout and dismissal plumbing; your screen owns the state and the work.

```kotlin
if (showDialog) {
    ThemeDialog(
        title = "Add endpoint",
        onDismissRequest = onClose,
        confirmAction = ThemeDialogAction(label = "Save", enabled = !saving, onClick = onSave),
        dismissAction = ThemeDialogAction(label = "Cancel", enabled = !saving, onClick = onClose),
        dismissible = !saving,
    ) {
        FormTextField(
            value = host,
            onValueChange = onHostChange,
            label = "Host",
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
            errorText = hostError,
        )
        if (saving) InlineProgressIndicator(label = "Saving…")
        saveError?.let { StatusMessage(it, Modifier.fillMaxWidth(), tone = StatusTone.ERROR) }
    }
}
```

The catalog's "Form dialog" example (`FormDialogCatalog.kt` in `sample/`) runs this pattern.

## Visibility

There is no `visible` parameter. Compose the dialog while it should be on screen and leave it out
otherwise, as with `ConfirmDialog`. Keep form state in your own state holder (a view model or a
hoisted `remember`) so closing the dialog on success and reopening it starts from a state you chose.

## Scroll ownership

The dialog is laid out inside the safe-drawing insets (the soft keyboard and system bars), so it
shrinks to the space they leave and the actions stay reachable on a short window, with the keyboard
open in landscape too, and at 200% text. The actions are pinned below the body and the title scrolls
with the body in `DIALOG` mode. When the space cannot fit a usable body, the dialog tightens its
padding in both modes, and a `DIALOG` dialog keeps the actions pinned, so they stay in view above a
soft keyboard. Only when even the tightened, pinned action row does not fit (large font scales on a
very short window, the limit grows with the font scale) does it move the actions to the end of the
scrolling region, so the labels keep their full height and are reached by scrolling instead of being
clipped.

At that height the dialog, in both modes, also fills the whole safe-drawing area with no outer
margin, so every touch inside the visible area scrolls the dialog instead of landing on the scrim
(where a swipe would dismiss it). Scrolling it hides the soft keyboard, which gives the dialog back
the height the keyboard took, and it then pins its actions again. Typing never hides the keyboard.
`bodyScroll` says who owns that scroll:

| `bodyScroll` | Use for | Rule |
| --- | --- | --- |
| `ThemeDialogBodyScroll.DIALOG` (default) | Short forms: a few fields and messages. | The dialog wraps the body in one vertical scroll. Do not put a `LazyColumn`, or any other unbounded vertical scrollable, inside. |
| `ThemeDialogBodyScroll.CALLER` | A long or lazy body, such as a searchable list of options. | The body is bounded between the title and the actions, which stay pinned while they leave it enough height (see below). Put one scrollable (`LazyColumn`) in it. Add `Modifier.weight(1f, fill = false)` to let it shrink to its content. |

A `CALLER` dialog keeps its title and actions pinned only while they leave the body at least two
minimum touch targets of height (96 dp by default). Then nothing but your scrollable scrolls, and the
body gets all the height that is left. A short window, a large font scale, a soft keyboard, or a long
title or supporting text can leave less. The dialog then scrolls as a whole instead of squeezing your
list to nothing:

- the body gets the height the actions leave in the dialog, and never less than that minimum,
- the title and supporting text scroll away, and at the end of the scroll the list and the actions
  are in view together when the dialog is tall enough for both,
- an upward drag on your list scrolls the dialog first, so the actions come into view before the
  list moves; a downward drag scrolls the list back to its start and then brings the title back.

The body's height stays bounded in both cases, so a `LazyColumn` in it is always safe. Do not rely
on the title or the actions of a `CALLER` dialog being on screen at every height.

Never put a lazy list in a `DIALOG` body, or in any other vertically scrolling parent that does not
bound its height; Compose cannot measure the list with infinite height. Pick exactly one owner.

## Loading

Keep the dialog open while work runs and show progress in the body (`InlineProgressIndicator`
announces its label). While it runs:

- disable the fields so the submitted values cannot change (`enabled = false`),
- set `enabled = false` on the action that would start the work again,
- decide whether the user may cancel. If not, set `dismissible = false` and disable the dismiss
  action; if so, leave the dismiss action enabled and cancel the work in its handler.

`confirmAction` and `dismissAction` carry independent `enabled` and `emphasis` values. By default
the confirm action is a filled `PrimaryButton` and the dismiss action an outlined `SecondaryButton`;
set `emphasis` to swap them, for example when the safe choice should be the prominent one.

| `ThemeDialogActionEmphasis` | Renders | Use for |
| --- | --- | --- |
| `PRIMARY` | Filled `PrimaryButton` | The main action. |
| `SECONDARY` | Outlined `SecondaryButton` | The alternative action. |
| `TEXT` | `ThemeTextButton` in the primary color | A low-emphasis action, such as Cancel in a dialog whose buttons are all text buttons. |
| `DESTRUCTIVE` | `ThemeTextButton` in the error color | Delete or discard; it looks like the string overload's `destructive = true` confirm. |

A `when` over `ThemeDialogActionEmphasis` with no `else` branch needs the `TEXT` and `DESTRUCTIVE`
branches too.

## Title, supporting text, and width

`title` is the dialog's heading. `supportingText` adds an optional line under it in the body style,
such as what the dialog changes; it is not a heading. It scrolls with the title in `DIALOG` mode and
stays pinned with the title in `CALLER` mode.

When one string is not enough (styled spans, a link, several lines), use the overload with a
`supportingContent` slot instead of `supportingText`. It sits in the same place with the same style
and color:

```kotlin
ThemeDialog(
    title = "Export",
    onDismissRequest = onDismiss,
    confirmAction = ThemeDialogAction("Export", onExport),
    supportingContent = {
        Text("Pick what the file includes.")
        Text("Attachments are exported separately.")
    },
) { ExportOptions() }
```

By default the body is as wide as its widest child, between Material's 280 dp and 560 dp, and never
wider than the platform's default dialog width, which keeps a margin inside the safe-drawing area.
For wide content (a table or a two-column form on a desktop window), pass `width`:

```kotlin
ThemeDialog(
    title = "Export settings",
    onDismissRequest = onClose,
    confirmAction = ThemeDialogAction(label = "Export", onClick = onExport),
    dismissAction = ThemeDialogAction(label = "Cancel", onClick = onClose, emphasis = ThemeDialogActionEmphasis.TEXT),
    supportingText = "Pick what the file includes.",
    width = 640.dp,
) { /* fields */ }
```

The body is then exactly that wide, past 560 dp too, and shrinks only to the safe-drawing width less
the 24 dp margins on a narrow window. The margin stays outside the dialog, so a tap there is still
an outside tap. `width` is ignored when the dialog fills the window because its actions moved into
the scrolling region.

`modifier` lands on the dialog's content box, which wraps the surface: its bounds are the surface's
bounds, inside the dialog layer and the safe-drawing padding and outside Material's 280 to 560 dp
limits. It never reaches the scrim or the dialog window. Use it for a test tag or semantics, or to
narrow the dialog with `Modifier.widthIn(max = ...)`; use `width`, not a size in `modifier`, to widen
it, because the platform's default dialog width still applies without `width`. When both are set, the
narrower one wins.

## Errors

Show a field's validation message with `FormTextField(errorText = ...)` and a request-level failure
with `StatusMessage(tone = StatusTone.ERROR)`. Both announce themselves politely when they appear.
Validate on submit or after the user leaves a field, not on every keystroke, and clear a field's
error when its value changes. `ProviderConfigurationForm` supports both timings; see
[When errors appear](#when-errors-appear).

## Focus

Compose does not move focus into a dialog's fields for you. To start typing immediately, attach a
`FocusRequester` to the first field and request focus once when the dialog enters the composition:

```kotlin
val first = remember { FocusRequester() }
LaunchedEffect(Unit) { first.requestFocus() }
FormTextField(value, onValueChange, label = "Host", modifier = Modifier.focusRequester(first))
```

Skip this for a dialog whose first control is not a text field; an on-screen keyboard that opens
unprompted is more disruptive there than a visible focus ring. The title is exposed as a heading so
screen readers announce what the dialog is for.

## Provider connection forms

`ProviderConfigurationForm` shows four fields by default. Pass a `ProviderConfigurationMode` when the
screen already knows the provider or the provider needs no key:

```kotlin
val mode = ProviderConfigurationMode(
    identity = ProviderIdentitySource.EXTERNAL,
    apiKey = ApiKeyRequirement.OPTIONAL,
)
ProviderConfigurationForm(
    state = state,
    onStateChange = { state = it },
    mode = mode,
    showValidationErrors = submitted,
    onDone = { submitted = true },
)
Button(enabled = state.isValid(mode), onClick = onTestConnection) { Text("Test connection") }
```

| Mode | Fields shown | Validated |
| --- | --- | --- |
| `identity = EDITABLE` (default) | Provider name, then the rest | Provider name is required |
| `identity = EXTERNAL` | No provider name field; set `state.providerName` to the chosen provider | Never |
| `apiKey = REQUIRED` (default) | Key labelled `apiKey` | Blank is an error |
| `apiKey = OPTIONAL` | Key labelled `apiKeyOptional` | Blank is valid |
| `apiKey = HIDDEN` | No key field | Never |

Rules for hidden fields:

- A hidden field never produces an error, so it cannot block `isValid(mode)` or hold errors back.
- Every edit reports a full copy of `state`, so a hidden provider name or key you supplied comes
  back unchanged. The form never clears a hidden credential; clear it yourself if the provider
  changes and the old key must not be reused.
- With an external identity, switching `state.providerName` hides a revealed key again. Editing a
  field does not.
- The IME moves through the visible fields and the last visible one runs `onDone`, so hiding the key
  makes Model the Done field.

Testing the connection, storing the key, and choosing the provider stay in your screen. The form
only edits and validates the values.

### When errors appear

`showValidationErrors = true` shows every visible field's error at once, which suits a submit
attempt. To show a field's error as soon as the user leaves it, keep a set of touched fields in your
screen and pass it as `showErrorsFor`; a field shows its error when `showValidationErrors` is true
or the field is in the set:

```kotlin
var touched by remember { mutableStateOf(emptySet<ProviderConfigurationField>()) }
var submitted by remember { mutableStateOf(false) }
ProviderConfigurationForm(
    state = state,
    onStateChange = { state = it },
    mode = mode,
    showValidationErrors = submitted,
    showErrorsFor = touched,
    onFieldFocusLost = { touched += it },
)
```

The form stays stateless: it never stores "touched". `onFieldFocusLost` fires when focus leaves a
field for somewhere else. Moving focus from the key field to its Show/Hide toggle is not leaving it,
and a hidden field never reports. A field removed while it has focus is not reported.

Set `ProviderConfigurationLabels(baseUrlPlaceholder = null)` for no placeholder at all; an empty
string still creates an empty placeholder slot.

The `Boolean` `apiKeyRequired` overloads of the form, `validate`, and `isValid` are shorthand for the
`ProviderConfigurationMode` overloads with an editable identity, and both are supported. Use the
mode overloads for an external identity, a hidden key, or `showErrorsFor`.

## Form screens

For a full screen of fields (not a dialog), `ScrollableForm` is a full-size vertical scroll whose
children are spaced, and whose content is inset, by spacing tokens. You own the scroll position and
the fields; the form owns the layout.

All parameters are optional and the first is `modifier`, so pass arguments by name. The default
`contentPadding` is the medium spacing on all sides, so a host that already insets its content (a
scaffold with content padding, a card, a dialog body) would inset twice.

```kotlin
val scroll = rememberScrollState()
ScrollableForm(scrollState = scroll, modifier = Modifier.imePadding()) {
    FormTextField(value = host, onValueChange = onHostChange, label = "Host", modifier = Modifier.fillMaxWidth())
    SecretTextField(value = key, onValueChange = onKeyChange, label = "API key", modifier = Modifier.fillMaxWidth())
    if (error != null) StatusMessage(error, Modifier.fillMaxWidth(), tone = StatusTone.ERROR)
}
```

- A focused field scrolls into view. Keep it above the on-screen keyboard by applying
  `Modifier.imePadding()` (or your host's inset handling) to the form or an ancestor; the form does
  not consume window insets itself.
- `contentPadding` and `verticalArrangement` default to the medium spacing token; pass your own to
  change them. The padding scrolls with the content.
- Hosted, no padding: when the host already insets its content, remove the form's own inset with
  `ScrollableForm(contentPadding = PaddingValues()) { ... }`. Keep the default when the form fills
  the screen edge to edge and nothing else insets it.
- `ScrollableForm` is `inline` like `Column`, so `content` may do a non-local `return` from the
  enclosing function.
- Never put a `LazyColumn` or another vertical scrollable inside it (see Scroll ownership above).
  A long or lazy form body should be a `LazyColumn` on its own.
- There is no footer slot. To keep actions pinned, put the form in a `Column` with
  `Modifier.weight(1f)` and place the buttons below it.

## Lists

`LazyList` is a full-width `LazyColumn` with vertical padding and nothing else, so it has no item
spacing parameter. When rows need gaps, use `LazyColumn` directly:

```kotlin
LazyColumn(
    modifier = Modifier.fillMaxWidth(),
    contentPadding = PaddingValues(vertical = MaterialTheme.kmpSpacing.small),
    verticalArrangement = Arrangement.spacedBy(MaterialTheme.kmpSpacing.small),
) { items(rows) { ThemeListItem(headline = it.title) } }
```

## Dismissal

Back, Esc, and an outside tap call `onDismissRequest` while `dismissible` is `true`. When it is
`false` the dialog ignores all three, so a blocked dialog still needs a visible way out once the work
ends (success closes it, failure re-enables the actions). Dismissing never calls a confirm handler.
`dismissAction` is an ordinary button and is not tied to `onDismissRequest`; usually point both at
the same close handler.

For a plain yes/no question use `ConfirmDialog`; for a message with a string body use the string
overload of `ThemeDialog`. Both are unchanged.

## On desktop

Compose Multiplatform reports no soft keyboard and no system-bar insets for a desktop window, so the
keyboard handling above has nothing to react to there:

- `WindowInsets.ime` and `WindowInsets.safeDrawing` are zero on every side, so `Modifier.imePadding()`
  and `windowInsetsPadding(WindowInsets.safeDrawing)` add no space.
- A `ThemeDialog` never shrinks for a keyboard, and scrolling it never hides one: that only happens
  while the IME inset is above zero.
- In `DIALOG` mode, whether the dialog tightens its padding or moves its actions into the scrolling
  region depends only on the window height and the font scale. In `CALLER` mode the actions are
  always pinned.
- Esc dismisses a dismissible dialog, like Back elsewhere. Test it with the recipe below; a key event
  sent to a node does not reach it.

## Keyboard traversal

Keyboard users move through a form with Tab and Shift+Tab. A multi-line field
(`FormTextField(singleLine = false)`), or any other control that consumes Tab, inserts the key instead
and traps them there; add `Modifier.focusNextOnTab()` to it so Tab and Shift+Tab move focus:

```kotlin
FormTextField(
    value = notes,
    onValueChange = onNotesChange,
    label = "Notes",
    singleLine = false,
    modifier = Modifier.fillMaxWidth().focusNextOnTab(),
)
```

## Testing short windows and large text

On desktop, `runDesktopComposeUiTest` takes a window size, and a `LocalDensity` with a larger
`fontScale` stands in for the system text size. Together they reproduce a short window at 200% text:

```kotlin
import androidx.compose.ui.test.v2.runDesktopComposeUiTest

@Test
fun `actions stay reachable on a short window at double text size`() =
    runDesktopComposeUiTest(width = 360, height = 240) {
        setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                KmpTheme { EditEndpointDialog() }
            }
        }
        onNodeWithText("Save").performScrollTo().assertIsDisplayed()
    }
```

Run the same test at a few sizes and scales (for example 360x240, 480x720, and 1280x800 at 1x and 2x)
rather than one default window.

### Dismissal

The dialog receives Esc as a back event from the desktop window, which a Compose UI test does not
create, so `performKeyInput { pressKey(Key.Escape) }` never reaches it. Deliver the back event
yourself with a `DirectNavigationEventInput` on the window's navigation dispatcher. Add the
`org.jetbrains.androidx.navigationevent:navigationevent-compose` version that your Compose
Multiplatform release already resolves as a test dependency:

```kotlin
val back = DirectNavigationEventInput()
setContent {
    val dispatcher = checkNotNull(LocalNavigationEventDispatcherOwner.current).navigationEventDispatcher
    DisposableEffect(dispatcher) {
        dispatcher.addInput(back)
        onDispose { dispatcher.removeInput(back) }
    }
    KmpTheme { EditEndpointDialog(onDismissRequest = { dismissed++ }) }
}
runOnIdle { back.backCompleted() }
```

For an outside click, click the dialog layer's root, which covers the window, at a point outside the
dialog: `onAllNodes(isRoot())[1].performTouchInput { click(Offset(1f, 1f)) }`. Assert both the
dismissible case and `dismissible = false`. `ThemeDialogDismissalUiTest` in this repository runs both on desktop, the iOS simulator, and the
browser.

### Capturing a dialog image

A dialog draws in its own layer, which is the second root (`onAllNodes(isRoot())[1]`). When the test
content is only the dialog, the main root has no size and capturing it fails with
"Can't wrap nullptr". Either capture the dialog's root, or give the host a filled surface and capture
the main root, which then shows the window with the dialog over it:

```kotlin
setContent { KmpTheme { Surface(Modifier.fillMaxSize()) { EditEndpointDialog() } } }
val window = onAllNodes(isRoot())[0].captureToImage()
```

`ThemeDialogCaptureDesktopTest` covers both ways and the failure.
