# KMPComponents Agent Instructions

`AGENTS.md` is the source of truth for agent guidance in this repo. `CLAUDE.md` only points here.
When this file and the checked-in build disagree, trust `settings.gradle.kts`,
`gradle/libs.versions.toml`, and the module build files, then fix this file.

## Purpose

Reusable, product-agnostic Compose Multiplatform components for Android, desktop (JVM), iOS, and web
(Wasm).
Visual values come from `io.github.maniramezan.kommon:design-system` (`ThemeTokens`); this repo
only *adapts* them to Compose/Material 3 and builds components on top.

- Do not add new design tokens here. If a component needs a value kommon lacks, derive it from
  existing tokens (see `TokenAdapters.kt`) or propose the token upstream in `maniramezan/kommon`.
- Product-specific screens, copy, persistence, networking, and DI stay in consuming apps.

## Consumer agent guidance

`skills/use-kmpcomponents/` is a portable skill for agents using this library in consuming apps.
`skills/kmp-library-conventions/` is its companion: library-wide API, build, release, and UI-verification
rules that are not specific to KMPComponents, written to be reusable in other KMP libraries. It is the
source for those rules; this file keeps this repo's concrete values. `.claude/skills/` and
`.agents/skills/` symlink it for Claude Code and Codex while working in this checkout.
`docs/using-with-agents.md` explains setup; `docs/forms-and-dialogs.md` is the recipe for forms inside dialogs; root `llms.txt` routes documentation readers. These
consumer resources do not replace this file or the contributor playbooks under `.claude/skills/`.
For app-integration tasks, read the consumer skill to avoid applying contributor rules to an app.
The skill's `references/catalog.md` is generated from the README catalog and public declaration
locations. Regenerate it with `python3 scripts/update_agent_catalog.py` after catalog/source moves;
CI runs `python3 scripts/update_agent_catalog.py --check`. Keep its usage examples aligned with APIs.

## Repository map

- `components/` — the main published module (`io.github.maniramezan.kmpcomponents:components`).
  - `commonMain/.../KmpTheme.kt` — `KmpTheme`, composition locals, `MaterialTheme.kmp*` accessors
    and their data classes (`ComposeSpacing`, `KmpColors`, `KmpTypography`, `KmpMotion`).
  - `TokenAdapters.kt` — pure, non-composable token -> Compose conversions. All mapping decisions
    (derived color roles, typography expansion, shapes) live here and are unit tested.
  - Forms and settings: `ThemeMode.kt` (`ThemeMode`, `isDark`, `toggled`), `ThemeModeSelector.kt`
    (`ThemeModeSelector`, `ThemeModeDropdown`), `SectionCard.kt`, `FormTextField.kt`
    (`FormTextField`, `SecretTextField`), `ProviderConfiguration.kt` (state, validation, labels,
    `ProviderConfigurationMode`, form), `CheckStatus.kt` (`CheckStatus`, `CheckStatusRow`), `ScrollableForm.kt` (`ScrollableForm`).
  - Feedback: `StatusMessage.kt` (also the shared tone accent), `Badges.kt` (`TonalBadge`,
    `CountBadge`), `EmptyState.kt`, `ConfirmDialog.kt`, `InfoTooltip.kt`.
  - Navigation and layout: `SidebarNavigation.kt` (`SidebarNavigation`, `SidebarItem`),
    `TabChip.kt` (`TabChipRow`, `TabChip`), `SelectableCard.kt`, `SplitPane.kt`
    (`HorizontalSplitPane`; both split panes share the internal `SplitPaneLayout`, which sizes the
    panes in the measure pass so a drag does not recompose them), `SectionHeader.kt`, `ContentRow.kt`, `KeyValueRow.kt`.
  - Inputs: `MenuPicker.kt`, `SearchField.kt`, `ToggleRows.kt` (`ThemeSwitch`, `ThemeCheckbox`,
    `ThemeTriStateCheckbox`), `InputControls.kt` (`RadioGroup`, `ThemeSlider`),
    `SelectionList.kt` (`SelectionList`, `SelectionListContent`, `SelectionListLabels`) with its
    model and filtering logic in `SelectionListNode.kt`. `Questionnaire.kt` (`QuestionnaireView`)
    with its public model in `QuestionnaireModels.kt`, the internal inputs in `QuestionnaireInputs.kt`,
    paging/validation/normalization in the internal `QuestionnaireFlow` object, and locale-aware number
    text in `QuestionnaireNumbers.kt`. Its `platformDecimalSeparator` and `formatQuestionnaireDate`
    actuals live in each platform's `QuestionnairePlatform.*.kt`. Dates are kotlinx-datetime
    `LocalDate`s; the calendar is Material's `DatePicker` in a `DatePickerDialog`, because its inline
    form needs 360 dp and clips on phones.
  - More feedback: `NoticeCard.kt`, `ProgressIndicator.kt` (`ProgressIndicator`,
    `InlineProgressIndicator`, internal `InlineSpinner`).
  - Actions: `Buttons.kt` (`PrimaryButton`, `SecondaryButton`, `ThemeTextButton`,
    `ThemeIconButton`, `LoadingIconButton`, `FAB`, `ThemeExtendedFloatingActionButton`), `ExpandableFAB.kt`
    (`ExpandableFAB`, `FABAction`, `FABExpansionDirection`; a custom measure policy keeps the trigger anchored),
    `SegmentedControl.kt` (`SegmentedControl`, `ThemeSingleChoiceSegmentedButtonRow`,
    `SegmentDensity`, `SegmentWidthMode`), `SegmentedContent.kt` (layout choice in
    `segmentLayout`), `PillChip.kt`, `ActionPill.kt`. Icons are
    caller-supplied `Painter`s sized with `glyphSize()`.
  - Containers and feedback: `Containers.kt` (`ThemeCard`, `ThemeSurface`, `BottomSheet`,
    `ThemeDialog` with a string overload and a content-slot overload plus `ThemeDialogAction`, `ThemeDialogActionEmphasis`, and `ThemeDialogBodyScroll`, `ThemeSnackbar`), `Toast.kt` (`Toast`, `ToastHost`, `ToastHostState`),
    `StateViews.kt` (`LoadingState`, `ErrorState`), `AsyncContent.kt` (`AsyncContent`,
    `AsyncContentState`; picks among the state views), `Skeleton.kt` (`Skeleton`, `SkeletonBlock`,
    `Modifier.skeletonShimmer`), `Layout.kt` (`AdaptiveContentContainer`, `OverlayCard`,
    `DisclosureCard`, dividers, `FlowLayout`). `ConfirmDialog` delegates to `ThemeDialog`.
  - Lists and navigation: `Lists.kt` (`ThemeListItem`, `LazyList`, `LoadMoreFooter`, which asks
    again each time loading finishes while it is still on screen),
    `Navigation.kt` (top app bars, `TabBar`, `TabBarItem`, `ThemeTabRow`, `NavRail`,
    `AdaptiveNavScaffold`, `TabBarDefaults`), `TabBarScrollBehavior.kt`, `PaginatedContent.kt`
    (title layout math in `titleProgress` / `titleOffset`; its dots footer is `PageIndicator.kt`),
    `Avatar.kt` (`Avatar`, `AvatarSize`, initials in `avatarInitials`), `Showcase.kt` (`ShowcaseRow`,
    `ShowcaseFeed`), `FlipCard.kt`, `AppText.kt`.
  - Chat and assistant: `ChatLog.kt` (follows through `FollowLatestEffect` in `FollowLatest.kt`, which any lazy
    list can use), `ChatComposer.kt` (`ChatComposer`, voice input types; the
    button choice is the pure `resolveChatComposerAction`), `AssistantComponents.kt`, `ThumbsFeedbackRow.kt`
    (`ThumbsFeedbackRow`, `ThumbsRating`; tap rules in `resolveThumbsRatingTap`), `TypingIndicator.kt`
    (`typingDotAlpha` is the pure wave function), `TypewriterReveal.kt` (`rememberTypewriterReveal`
    reveals by elapsed frame time and is not restarted by text growth; `nextRevealLength` keeps
    surrogate pairs whole), `LoadingOverlay.kt`.
  - Desktop extras: `VerticalSplitPane.kt`, `StatusBar.kt`, `ZoomableImage.kt` (`zoomForScroll`),
    `CopyButton.kt`, `FocusTraversal.kt` (`Modifier.focusNextOnTab`, a `Modifier.Node`).
  - Accessibility: `KeyboardFocus.kt` adds token-derived focus outlines; `ReduceMotion.kt` exposes
    `LocalReduceMotionEnabled` for host overrides, `rememberReduceMotionEnabled()` for the effective value, and observes Android/iOS setting changes.
    `AccessibilityRegressionTest.kt` covers rendered focus across themes and font scales;
    `FocusScreenshotTest.kt` records focused controls.
  - Internal helpers: `ComponentMetrics.kt` (`minimumTouchTargetSize`, `CompactWindowMaxWidth`), `TooltipIconButton.kt`
    (`TooltipIconButton`, `GlyphIconButton`: icon-only buttons with a tooltip).
    `TooltipTriggers.kt` shows tooltips on mouse hover, keyboard focus, and touch long-press; tooltip
    anchors pass `enableUserInput = false` because Material's own handling adds an unnamed merging
    node that iOS exposes as an element without a description. `skikoTest/.../AnonymousNodeTest.kt`
    guards against unnamed merging, actionable, or progress nodes.
  - `Glyphs.kt` — internal Canvas glyphs (eye, close, info, search, check, chevron, copy, send, mic, stop, thumbs up and down, plus and minus) so the library needs no icon font.
  - `jvmMain`/`androidMain`/`iosMain`/`wasmJsMain` — only the questionnaire's locale helpers, `resizeHorizontalPointerIcon`, and
    `isReduceMotionEnabled` (`ReduceMotion.kt`; desktop always returns `false`). Decorative,
    looping animations check `decorativeAnimationsEnabled()`, which also turns them off in previews.
    Also `resizeVerticalPointerIcon` and `plainTextClipEntry` (`Clipboard.kt`), since each platform
    builds clipboard entries differently. The browser reduced-motion adapter subscribes to
    `prefers-reduced-motion` changes, and browser clipboard entries use Compose's plain-text helper.
    Web resize cursors fall back to the hand cursor because CSS resize cursors are internal.
  - `commonTest/` — pure logic tests, run on every target.
  - `skikoTest/` — Compose UI tests (`runComposeUiTest`) on every Skiko target: desktop, the iOS
    simulator, and headless Chrome (a hierarchy-template group; Android host tests lack Skiko). Test
    names must avoid commas, which Wasm rejects, and should drag slowly instead of relying on fling
    distance, which differs by platform.
  - `nonWebTest/` — desktop and iOS only, for tests whose synthetic hover or fling input the browser
    harness does not deliver (`InfoTooltipUiTest`, `ShowcaseSnappingUiTest`); real-browser checks
    cover those behaviors on the web.
  - `jvmTest/` — Roborazzi goldens and tests that need desktop APIs: fixed window sizes
    (`runDesktopComposeUiTest`), the AWT clipboard, and the desktop reduce-motion default.
    `AccessibilityAuditTest.kt` (in `skikoTest`) checks selection cues, keyboard actions, accessible names, and minimum targets.
    `SelectionAccessibilityScreenshotTest.kt` records selection and focus across themes, text sizes, and RTL.
    `ScreenshotTest.kt` renders a gallery of the original components into golden images in
    `jvmTest/snapshots/`; newer families get their own gallery file (`EssentialsScreenshotTest.kt`,
    `ActionsScreenshotTest.kt`, `SelectionScreenshotTest.kt`,
    `ContainersScreenshotTest.kt`, `NavigationScreenshotTest.kt`,
    `AssistantScreenshotTest.kt`, `DesktopExtrasScreenshotTest.kt`; `SegmentedControlsScreenshotTest.kt`
    covers live layout-direction changes, and `SegmentedContentTest.kt` holds both its interaction test and goldens)
    so each set of goldens stays reviewable.
  - `api/` — the checked-in public ABI dump (`checkKotlinAbi` compares against it).
- `components-image/` — the second published module (`...:components-image`, package
  `io.github.maniramezan.kmpcomponents.image`): `CachedAsyncImage` and `ImageCachePolicy`, backed by
  Coil 3 with Ktor (one engine per platform, including `ktor-client-js` for Wasm). It is separate so
  `components` stays free of an image loader; keep Coil types out of its public API (they are
  `implementation` dependencies). It has its own `api/` dump and shares the version with `components`.
  `commonTest` holds pure tests; `skikoTest` (a hierarchy-template group of the JVM, iOS, and Wasm
  targets) holds Compose UI tests that need a Skiko renderer, so they run on desktop, the iOS
  simulator, and headless Chrome. On Wasm, `waitUntil` busy-waits and starves Coil's decoding, so
  wait with `awaitIdle()` plus `withContext(Dispatchers.Default) { delay(...) }`. `jvmTest` keeps the
  network tests that need the JDK HTTP server. Coil has no disk cache on the web.
- Root `build.gradle.kts` aggregates Dokka for both modules: `./gradlew :dokkaGenerate` writes
  `build/dokka/html`. CI builds it to catch KDoc errors; `docs.yml` publishes it for each release tag,
  with the web catalog under `catalog/`. Each module's `Module.md` is its overview page (keep it in
  step with the module's purpose), and source links point at the release tag (`VERSION_NAME`) or `main`.
- `sample/` — unpublished catalog showing every component. `commonMain` holds the catalog
  (`ComponentCatalog.kt`, with newer families in their own files such as `EssentialsCatalog.kt`,
  `ActionsCatalog.kt`, `ChoicesCatalog.kt`, `ContainersCatalog.kt`, `NavigationBarsCatalog.kt`, `AssistantCatalog.kt`, `QuestionnaireCatalog.kt`, `DesktopCatalog.kt`, and `ImageCatalog.kt`, plus the sample's own `SampleIcons.kt`);
  `jvmMain` the desktop window (`./gradlew :sample:run`) and its PNG app icon; `icons/` contains
  desktop packaging icons. `wasmJsMain` mounts the catalog with `ComposeViewport` on its
  `index.html` and reuses the desktop icon as the favicon (`./gradlew :sample:wasmJsBrowserDevelopmentRun`).
  `docs.yml` publishes `wasmJsBrowserDistribution` to Pages under `/catalog/` with each release. `iosMain` holds the view controller for `sample/ios` (XcodeGen spec,
  Swift host, and app icon asset catalog).
- The catalog's section picker opens each component family. `PickerAvailabilityControls.kt` lets
  testers disable a popup while it is open. `sample/src/jvmTest/.../CatalogUiTest.kt` renders all
  sections at 100%/200% text in LTR/RTL and checks section navigation. `CatalogContrastTest.kt`
  measures the generated image preview boundaries against their fill and background.
- Catalog examples use generic copy and temporary local UI state. Do not copy consuming apps'
  workflows, business rules, storage, credentials, or backend integrations into the sample.
  Simulations must be labeled; image examples default to embedded data and load a URL only after
  an explicit action.
- `sample-android/` — Android app hosting the catalog (`./gradlew :sample-android:installDebug`),
  with an adaptive launcher icon using the sample artwork.
- `consumer-check/` — a standalone build, not part of the root one, that compiles the published JVM
  artifact of `components` on the previous Kotlin minor (CI job `previous-kotlin-consumer`). Add a
  call to every new public `inline` function there; a Kotlin bump moves `consumerKotlin` in its
  `gradle.properties`, which `scripts/test_consumer_check.py` enforces.
- `.run/` — shared IDE run configurations (desktop, Android, and web sample catalogs, JVM tests, all-target tests, CI
  check). Keep them in sync with the CI task list.
- `.claude/skills/` — task playbooks (`add-component`, `review-component`) and a symlink to
  `skills/kmp-library-conventions`; `.agents/skills/` holds the same symlink for Codex.
- `.github/workflows/` — `ci.yml` (PRs, main, and dispatch), `release-please.yml` -> `release.yml`
  (Maven Central publish of both modules, then GitHub release notes) -> `docs.yml` (Dokka for the
  released tag to GitHub Pages; also dispatchable with a tag).
- `.github/` also holds issue forms, the PR template, and `CODEOWNERS`; `SECURITY.md` and
  `CONTRIBUTING.md` are at the root. `scripts/` holds the catalog generator and the release-note
  filter, with `unittest` tests that CI runs.

## Component API rules

Follow these for every public composable; reviewers check them. They are this repo's binding form of
the library-wide rules in
[`kmp-library-conventions`](skills/kmp-library-conventions/references/api-design.md), which also
explains the reasoning.

1. **Stateless first.** Take `value` + `onValueChange` (or `state` + `onStateChange`). Keep only
   ephemeral UI state internal (e.g. `SecretTextField`'s reveal toggle) and document it.
2. **Parameter order:** required parameters, then `modifier: Modifier = Modifier`, then optional
   parameters, then a trailing `content` lambda if any. Apply `modifier` to the root only.
3. **No hardcoded user-visible strings without a parameter.** Defaults in English are fine, but
   expose them as parameters or a `@Immutable data class XxxLabels` for multi-string components.
4. **Theme only via tokens.** Use `MaterialTheme.colorScheme/typography/shapes` and
   `MaterialTheme.kmpSpacing/kmpColors/kmpTypography/kmpMotion`. No literal colors, `dp` spacing,
   or `sp` sizes (a 1.dp border is the accepted exception).
5. **Accessibility.** Headings get `semantics { heading() }`; dynamic warnings/errors use a polite
   `liveRegion`; interactive elements have a text label or `contentDescription`.
6. **Compose-stable models.** Public state/label classes are `@Immutable data class`es with `val`s.
   Classes holding secrets override `toString()` to redact them.
7. **Composable decomposition.** Build larger components from smaller public ones
   (`ProviderConfigurationForm` = `FormTextField` x3 + `SecretTextField`) so apps can reuse parts.
8. **Pure logic out of composables.** Validation, mapping, and formatting are plain functions in
   `commonMain` with `commonTest` coverage.
9. **KDoc** on every public declaration that isn't self-explanatory, including non-obvious
   behavior (masking, when errors show, what is announced).
10. `explicitApi()` is on: every public declaration needs `public` and an explicit type.
11. **Names follow the sibling libraries.** If ComposeUIComponents or SwiftUIComponents already
    has the component, reuse its name. If that name collides with a Material 3 (or
    `androidx.compose.ui.window`) composable, prefix it with `Theme` (`ThemeSwitch`, not
    `Switch`) so apps never pick up the unthemed Material one by accident. List new name
    mappings in the README.

### Styling and visual accessibility

- Follow `docs/design-style-guide.md` for shared color roles, contrast requirements, and verification.
- Use `MaterialTheme.kmpSpacing` for padding and gaps. Let text and icons determine control size;
  avoid fixed control widths that clip translated labels or text at 200% font scale. Segmented
  labels should request their full intrinsic width while respecting the available space.
- Use matching foreground and background roles (`onSurfaceVariant` on `surfaceVariant`,
  `onSecondaryContainer` on `secondaryContainer`). Both `outline` and `outlineVariant` must retain
  at least 3:1 contrast for enabled controls; Material outlined buttons use `outlineVariant`.
  Interactive dividers need at least 3:1 contrast against adjacent surfaces in both
  normal and focused states. Check the default and alternate themes on `surface` and
  `surfaceVariant`; custom themes must preserve those contrast relationships.
- Derive glyph dimensions from `glyphSize(style)`, keep their drawing inside the canvas bounds,
  and use consistent optical insets. Geometry fractions describe the drawing, not new tokens.
  Reserve Material's minimum interactive size independently of the visible glyph size. Separate
  neighboring controls with a spacing token and retain the container's end padding.
- Keyboard focus must be visible through a border, thickness, or shape change as well as color.
  Use theme colors and shapes for the indicator, and preserve accessible names and tooltips.
- Catalog examples use generic copy. Preview frame dimensions may be fixed, but component
  padding, typography, colors, and shapes follow the same token rules as the library.
- Verify label fit and icon controls at 100% and 200% font scales. Contrast regressions should
  measure the rendered divider in light and dark modes, including focus and alternate themes.
  Review updated light, dark, and large-text screenshot goldens before accepting visual changes.


## Adding or changing a component

Load `.claude/skills/add-component/SKILL.md`. In short: one file per component family in
`components/src/commonMain/kotlin/io/github/maniramezan/kmpcomponents/`, logic tests in
`commonTest`, a UI test in `skikoTest`, a gallery entry in the family's screenshot test
(`ScreenshotTest.kt` or the family's own `*ScreenshotTest.kt`; then re-record), an updated ABI dump,
an entry in the family's sample catalog file (`ComponentCatalog.kt` or its own `*Catalog.kt`), and a
row in the README catalog table.

Glyphs need no icon dependency: add a case to `Glyphs.kt`. Size anything that is not spacing from
typography (`glyphSize(style)`) so it follows the user's font scale.

## Multiplatform UI contracts

When changing layout, input, accessibility, or native host integration, use
[UI verification](skills/kmp-library-conventions/references/ui-verification.md): platform ownership,
constraint contracts, and what each check does and does not establish. The audit report records
run-specific results. This repo adds only its own tooling choices on top:
[Multiplatform UI verification](skills/use-kmpcomponents/references/multiplatform-ui.md) covers the
sample catalog's conditions, and mobile verification here uses an Amoo subagent when available. Inspect
current audit capabilities and record missing or blocked coverage explicitly. Consumer projects choose
their own tools.

## Build and verification

```bash
./gradlew :components:jvmTest                       # fastest: common + desktop UI tests
./gradlew :sample:jvmTest
./gradlew :components:allTests                      # all targets (iOS needs macOS + Xcode; web needs Chrome)
./gradlew ktlintCheck                               # style; ktlintFormat fixes most findings
./gradlew :components:lint :components-image:lint :sample-android:lintDebug  # Android/JVM lint
./gradlew :components:verifyRoborazziJvm            # desktop tests + screenshot comparison
./gradlew :components:recordRoborazziJvm            # re-record goldens after an intended change
./gradlew :components:checkKotlinAbi                # public API vs components/api
./gradlew :components:updateKotlinAbi               # accept an intended API change
./gradlew :components:koverHtmlReport               # coverage (build/reports/kover)
./gradlew :components:koverVerify :components-image:koverVerify  # coverage floors
./gradlew :components-image:allTests :components-image:checkKotlinAbi  # the image module
./gradlew :dokkaGenerate                            # API docs for both modules (build/dokka/html)
./gradlew :components:assemble :sample:compileKotlinJvm :sample-android:assembleDebug
```

CI (`ci.yml`, macOS, JDK 21) runs `ktlintCheck`, Android lint, `allTests`, `checkKotlinAbi`, and
`koverVerify` for both modules, `verifyRoborazziJvm`, `assemble`, the root `dokkaGenerate`, and builds the
desktop, Android, and iOS samples. It also runs `:sample:jvmTest` and the `scripts/` tests. A screenshot failure uploads the diff images in the
`reports` artifact. Review a changed golden before committing it; an API dump change means a public API change (see Releases).
The Kotlin/Native cache is keyed on the Kotlin version alone, so other dependency bumps restore it.
`dependabot-auto-merge.yml` merges with `GITHUB_TOKEN`, which does not trigger push workflows, so it
dispatches `ci.yml` on `main` after a merge to verify `main` and rebuild the caches later PRs restore.
The build needs Google Maven (`dl.google.com`) for the Android Gradle plugin. Without it, report
which checks did not run instead of claiming verification.

The reasons behind the build rules below (version compatibility graph, wasm build workarounds,
sandbox reporting) live in
[`kmp-library-conventions`](skills/kmp-library-conventions/references/build-and-versions.md); this
section keeps only this repo's concrete values.

- `-PuseLocalKommon=true` substitutes a sibling `../kommon` checkout via composite build; add
  `-PkommonDir=<path>` to use another checkout, such as a git worktree.
- Both libraries use `karma.config.d/timeouts.js` to give each browser test 30 seconds. Mocha's
  default 2-second timeout is too short for Compose UI tests on CI; keep the limit bounded so stalled
  tests still fail.
- The `wasmJs` target runs `commonTest` in headless Chrome. Its Node.js, Yarn, and Binaryen wiring is in
  `settings.gradle.kts` and the root `build.gradle.kts`; keep both halves together.
- Versions live in `gradle/libs.versions.toml` only. Declare Compose libraries through `libs.compose.*`
  catalog entries and keep `composeMaterial3` on the release the Compose plugin pairs with. The ktlint
  engine version (`ktlint` in the catalog) is not tracked by Dependabot; bump it by hand.
- Keep AGP in the 9.1 series for the documented Android Studio baseline. SDK 37 requires AGP
  9.1.1 or later and Android Studio Panda 3 Patch 1 or later. Dependabot permits AGP patch updates;
  move to another minor series only when intentionally updating the README's IDE requirement.
  Compose Multiplatform 1.13 requires SDK 37.1, so Dependabot defers that series and later versions
  until the Android tooling baseline is raised.
- Android lint comes from the `com.android.lint` plugin, because the KMP Android library plugin only
  lints host tests. Each library lints its Android and JVM sources (`lint { }` at the target and the
  project level); version-freshness checks are off because Dependabot owns them.
- Each library has a Kover `minBound` set a few points under its measured line coverage. Raise it as
  coverage grows; lowering it needs a reason in the PR.
- Maven POM metadata is in the root `gradle.properties` (`POM_*`, `SONATYPE_HOST`,
  `RELEASE_SIGNING_ENABLED`); each published module's `gradle.properties` adds `POM_NAME` and
  `POM_DESCRIPTION`. Pass `-PRELEASE_SIGNING_ENABLED=false` to publish unsigned to `mavenLocal`.
- Keep Kotlin/JVM bytecode at `JvmTarget.JVM_17` to match kommon.
- `.editorconfig` holds the house style (ktlint `intellij_idea` style, 120 columns, expression bodies
  may stay on the signature line, `@Composable` functions are PascalCase).

## Releases

- Conventional Commits drive Release Please (`feat:` minor pre-1.0, `fix:` patch, `!` breaking).
  Call out breaking public API changes in the commit body; the library is pre-1.0, so they are
  allowed but must be explicit.
- Never hand-edit versions. `VERSION_NAME` is injected by `release.yml` from the tag, which must
  equal `.release-please-manifest.json`.
- Publishing needs `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_IN_MEMORY_KEY`,
  and `SIGNING_IN_MEMORY_KEY_PASSWORD` in the `secrets` environment, which only `main` may deploy to.
  `release-please.yml` passes `secrets: inherit`, and `release.yml` fails before building if one is
  empty.
- `RELEASE_PLEASE_APP_CLIENT_ID` and `RELEASE_PLEASE_APP_PRIVATE_KEY` also live in the `secrets`
  environment, so the `release-please` job names `environment: secrets`; a job that omits it sees
  them empty. They let Release Please push as a
  GitHub App, so the release PR triggers CI and can auto-merge. Without them it falls back to
  `GITHUB_TOKEN`, warns, and dispatches `ci.yml` on the release branch so the required check still runs.
- README install snippets sit between `x-release-please-start-version` / `x-release-please-end`
  markers; Release Please rewrites them in the release PR (`extra-files`). Keep any other version
  number outside those markers.
- Release Please lists a change twice when it reached `main` through stacked merge commits.
  `release.yml` runs `scripts/dedupe_release_notes.py` over the published notes to keep one entry per
  subject.
- Release Please creates the GitHub release as a draft and creates its tag at once (`draft` and
  `force-tag-creation` in `release-please-config.json`). `release.yml` publishes to Maven Central,
  then its `await-maven-central` job runs `scripts/wait_for_maven_central.py` until every published
  module's `.pom`, `.module`, and platform `.module` files resolve from `repo1.maven.org` (90-minute
  limit). Only then does `create-github-release` write the notes and publish the draft, so the
  announcement never precedes resolvable artifacts. If the wait times out, the release stays a
  draft: re-run the failed jobs, which does not publish to Maven Central again.
- Every release's notes open with a `## Compatibility` block from
  `scripts/release_compatibility_note.py`: the Kotlin and Compose Multiplatform versions in
  `gradle/libs.versions.toml` at the tag, the previous tag's versions, and the minimum consumer
  Kotlin version. A library built with a newer Kotlin forces that kotlin-stdlib on consumers, so a
  toolchain move must never reach a release silently. The block names the Kotlin version from
  `consumer-check/gradle.properties` at the tag. When you change `kotlin`, `compose`,
  `composeMaterial3`, or `agp`, update the README's Compatibility table in the same PR.
- The hosted API reference is published from release tags only, so it matches Maven Central.
