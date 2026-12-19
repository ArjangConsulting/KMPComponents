# Using the components

Use [catalog.md](catalog.md) to discover names and source files. The examples here describe this
checkout's APIs; confirm compatibility with the application's resolved library version first.

## Dependencies and targets

Add `io.github.maniramezan.kmpcomponents:components` at the app's chosen version using its existing
Gradle/version-catalog conventions. The core targets Android (minSdk 26), JVM, iOS arm64/simulator
arm64, and browser Wasm. It exposes kommon design-system, Compose runtime, and Material 3 as API
dependencies; do not add a second design-token system to make the examples work.

`io.github.maniramezan.kmpcomponents:components-image` is optional and shares the core version.
It has the same targets as the core library; on Wasm there is no disk cache. `CachedAsyncImage` accepts a nullable description:
use `null` for decorative images and meaningful text otherwise. Android network images require
the host app's INTERNET permission. Coil types are implementation details, not its public API.

The checked-in manifest tracks releases, while an app resolves its own dependency version.
Use that resolved version; the repository's `0.0.0-SNAPSHOT` build default is not a Maven version
to recommend to consumers. Building or reading this checkout does not establish release availability.

## Component decisions

| Need | Choose | Important distinction |
| --- | --- | --- |
| Titled group, generic card, selectable option | `SectionCard`, `ThemeCard`, `SelectableCard` | Selection is app-owned; a generic clickable card does not provide selected semantics. |
| Form field, secret, filtering query | `FormTextField`, `SecretTextField`, `SearchField` | Search has search/clear behavior; secrets mask their value and disable keyboard autocorrect. |
| Full-screen form, long list with gaps | `ScrollableForm`, or `LazyColumn` directly | `ScrollableForm` is one vertical scroll with token spacing and a caller-owned `ScrollState`; lazy or lengthy content belongs in a `LazyColumn`, which is also the choice for item spacing (`LazyList` has no spacing parameter). All `ScrollableForm` parameters are optional and the first is `modifier`, so use named arguments; its default `contentPadding` is medium on all sides, so pass `PaddingValues()` when the host already insets. See [Forms and dialogs](../../../docs/forms-and-dialogs.md). |
| Settings toggle, multiple choices, single choice | `ThemeSwitch`, `ThemeCheckbox`, `RadioGroup` | Match the control's semantics to the decision. |
| Short one-of-many choice | `SegmentedControl` or `ThemeSingleChoiceSegmentedButtonRow` | Filled independent pills versus connected outlined segments; both take option labels and an index. |
| Segments that switch a content pane | `SegmentedContent` | Uses `SegmentedItem` models; inspect the controlled and initial-selection overloads. |
| Searchable grouped choices | `SelectionListContent` or `SelectionList` | Inline bounded content versus a modal sheet; the caller owns selected IDs and dismissal. |
| Clickable/selectable row, display-only row | `ContentRow` or `ThemeListItem` | Keep secondary actions independently focusable. |
| Section navigation, compact tabs, window-adaptive navigation | `SidebarNavigation`, `TabChipRow`, `AdaptiveNavScaffold` | These compose destinations; the app still owns routing and back-stack behavior. |
| Confirmation, custom dialog, sheet | `ConfirmDialog`, `ThemeDialog`, `BottomSheet` | The app owns visibility and confirmed work. For a form body, use the `ThemeDialog` overload with a content slot; it also takes `supportingText`, a fixed body `width` for content wider than 560 dp (`modifier` wraps the surface; use `width`, not `modifier`, to widen it), and `TEXT` or `DESTRUCTIVE` action emphasis. See [Forms and dialogs](../../../docs/forms-and-dialogs.md). |
| Inline status, notice with actions, transient feedback | `StatusMessage`, `NoticeCard`, `ToastHost`/`ThemeSnackbar` | Toasts use `ToastHostState`; standalone snackbars do not manage a queue. |
| Initial loading, pagination, blocked operation | `LoadingState`/`Skeleton`, `LoadMoreFooter`, `LoadingOverlay` | Do not use an interaction-blocking overlay for ordinary background work. |
| Resizable panes, width cap, wrapping controls | `HorizontalSplitPane`/`VerticalSplitPane`, `AdaptiveContentContainer`, `FlowLayout` | Pane fractions are controlled; width caps do not supply app navigation. |
| Conversation rendering | `ChatLog` | The input composer, message IDs, sending, retries, and backend integration belong to the app. |
| A custom lazy list that should keep its newest, growing item in view | `FollowLatestEffect` | Call it in the composition that emits the list, keyed on the total item count and a version of the last item; a hand-rolled check after layout never follows. |
| Informative image, image inspection | `CachedAsyncImage`, `ZoomableImage` | Loading/caching and zoom interaction are separate responsibilities. |

## A stateless panel

This is a complete common-source example. The caller owns the values and save operation and places
the panel under its app-level `KmpTheme`. Strings are parameters so the app can localize them.

```kotlin
import androidx.compose.runtime.Composable
import io.github.maniramezan.kmpcomponents.FormTextField
import io.github.maniramezan.kmpcomponents.PrimaryButton
import io.github.maniramezan.kmpcomponents.SectionCard
import io.github.maniramezan.kmpcomponents.ThemeSwitch

@Composable
fun PreferencesPanel(
    title: String,
    name: String,
    onNameChange: (String) -> Unit,
    nameLabel: String,
    enabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    enabledLabel: String,
    saveLabel: String,
    onSave: () -> Unit,
) {
    SectionCard(title = title) {
        FormTextField(value = name, onValueChange = onNameChange, label = nameLabel)
        ThemeSwitch(checked = enabled, onCheckedChange = onEnabledChange, label = enabledLabel)
        PrimaryButton(text = saveLabel, onClick = onSave)
    }
}
```

## Theme and layout integration

`KmpTheme(mode = ..., tokens = ...)` adapts kommon tokens into Material roles and the `kmpSpacing`,
`kmpColors`, `kmpTypography`, and `kmpMotion` accessors. Import the accessors from the core package.
Use `rememberVectorPainter` for an `ImageVector` passed to a `Painter` parameter.

Avoid fixed widths for controls. Use spacing tokens between fields and neighboring actions,
including app-owned chat composers. Prefer `SegmentWidthMode.FIT` for naturally sized pill segments
that should scroll rather than split the available width. Reserve bounded space for `ChatLog` and
`SelectionListContent`, such as an appropriately weighted pane in a bounded `Column`.

A selection list with a confirm button reports choices without dismissing itself. In the
single-choice sheet overload, omitting the confirm button selects and dismisses on tap.
`SelectionListContent` expands matching search parents and reveals manually expanded groups;
the application still updates its selected-ID set.

## Accessibility and sensitive state

Components supply built-in semantics, selection cues, focus outlines, and minimum targets. Custom
slot content still needs meaningful text/descriptions and an appropriate focus order. Keep matching
foreground/background roles, and check customized themes on the actual surrounding surface.

For a provider chosen outside the form or a provider without a key, pass a `ProviderConfigurationMode` to
`ProviderConfigurationForm` and `validate`/`isValid`; hidden fields are kept in the state and never block
submission (see `docs/forms-and-dialogs.md`).

`ProviderConfigurationState.toString()` omits every field value (a base URL can carry a key in its
query, fragment, or user info) and prints only whether each is set; text an app copies out of the
fields into its own logs is not covered, and persistence and secure credential storage remain app
responsibilities. `SecretTextField`'s reveal state is ephemeral and is reset when cleared, but it
follows the field's composition position: a different non-empty secret at the same position stays
revealed. Wrap the field in `key(accountId) { ... }` (use whatever identifies whose secret it is) so
switching identity hides the new value again.
Do not display backend error payloads containing secrets in status messages or retry bubbles.

Decorative animations observe reduced-motion settings. A host can override them through
`LocalReduceMotionEnabled`; `rememberReduceMotionEnabled()` exposes the effective setting to app UI.
An automated desktop check is not evidence of VoiceOver, TalkBack, or browser screen-reader behavior.

## Finding exact APIs

With a source checkout, search the declaration file linked from the catalog and its family example
in `sample/src/commonMain/kotlin/io/github/maniramezan/kmpcomponents/sample/`. Public ABI dumps live
in `components/api/` and `components-image/api/`. The hosted API reference is at
https://arjangconsulting.github.io/KMPComponents/ and describes the latest release only.
For a published dependency, prefer matching source artifacts or a matching repository tag.

The root `AGENTS.md` and `.claude/skills/add-component` / `review-component` govern contributing to
KMPComponents itself. Do not copy those maintenance rules into an application just to consume it.
