# BareMinimum UI standards

The rules for writing Compose UI in BareMinimum: the theme and its tokens, the shape of a composable's API, how screens are split up, top app bars, previews, messages and accessibility. Read [CLAUDE.md](CLAUDE.md) first. The presentation layer behind a screen (ViewModel, state, intents, events and text fields) is in [ARCHITECTURE.md](ARCHITECTURE.md) (ARCH-60 to ARCH-69, ARCH-102 to ARCH-109); strings, icons and formatting are in [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md) (DEV-32 to DEV-37). The look itself is in [docs/design/README.md](docs/design/README.md) and each screen is described in [docs/04-screens.md](docs/04-screens.md).

## How to read the rules

- Each rule starts on its own line with a bold ID, for example **UI-06**. `UI-` IDs are numbered in order through the document. An ID is the document's prefix, a hyphen and a number padded to at least two digits (`AGENT-03`, `ARCH-05`, `DEV-12`, `UI-06`).
- "Must" and "never" are hard rules. "Prefer" means follow it unless there is a clear reason, and state the reason in the change. A rule written as a plain instruction or fact ("Branch names are ...") is a hard rule too.
- IDs are never renumbered or reused. A new rule takes the next free number (the highest `UI-` ID plus one), even if it sits in an earlier section. A rule that no longer applies is marked *(retired)* and kept, with one line saying when and what replaced it; its old wording is in git history.
- Rules cite each other by ID where they overlap. `AGENT-` IDs are in [CLAUDE.md](CLAUDE.md), `ARCH-` IDs in [ARCHITECTURE.md](ARCHITECTURE.md) and `DEV-` IDs in [DEVELOPMENT_STANDARDS.md](DEVELOPMENT_STANDARDS.md).
- Several rules moved here from those documents on 2026-12-17. The old IDs are kept there as *(moved)* pointers, so older commits, decision records and handovers still resolve:

| Old ID | Now |
|---|---|
| ARCH-70 to ARCH-74 | UI-01 to UI-05 |
| DEV-23 | UI-15 until 2026-12-23, now UI-27 |
| DEV-24 | UI-18 |
| DEV-25 to DEV-30 | UI-19 to UI-24 |
| DEV-31 | UI-02 (colour and shape), UI-06 and UI-07 (spacing and sizes) |

## The theme today

`BareMinimumTheme(darkTheme = isSystemInDarkTheme())` in `core:designsystem` `theme` wraps `MaterialExpressiveTheme` with `LightColors` / `DarkColors`, `BareMinimumShapes` and `MotionScheme.expressive()`. Through `CompositionLocal`s it also provides `ExtendedColors` (day-off colour families, read as `MaterialTheme.extendedColors`) and `Spacing` (read as `MaterialTheme.spacing`). `MaterialTheme.spacing` and `Spacing` are public so features can use them; `MaterialTheme.extendedColors` and `ExtendedColors` stay `internal` until a feature uses them (DEV-16). `App()` in `shared` wraps `BareMinimumApp()` in the theme.

- Shapes: `extraSmall` 12 dp, `small` 14, `medium` 20, `large` 24, `extraLarge` 30, plus `MaterialTheme.shapes.pill` for fully round ends (table in [docs/design/README.md](docs/design/README.md)).
- Spacing, on a 4 dp grid (`theme/Spacing.kt`):

| Step | Value | Use it for |
|---|---|---|
| `extraSmall` | 4 dp | An icon to its label, a value to its unit, the tightest gaps |
| `small` | 8 dp | Items inside one group: chips in a row, a title and its subtitle |
| `smallIncreased` | 12 dp | List cards in a column, padding inside small cards and inputs |
| `medium` | 16 dp | Default content padding, the gap between sections |
| `mediumIncreased` | 20 dp | Horizontal screen padding |
| `large` | 24 dp | Padding inside hero cards and dialogs, a gap between unrelated groups |
| `extraLarge` | 32 dp | Space around a hero value such as the big timer |
| `extraExtraLarge` | 48 dp | Space above and below empty and first-launch states |
| `screenPadding` | = `mediumIncreased` (20 dp) | Named alias: a screen's horizontal edge padding |
| `screenVerticalPadding` | = `small` (8 dp) | Named alias: padding above and below a screen's content, inside its scroll container |
| `sectionGap` | = `medium` (16 dp) | Named alias: the vertical gap between a screen's blocks |

- Typography is the Material default (Geist and Geist Mono are not wired in yet).
- Shared components in `component/`: `DurationText`, `formatDuration`, `speakDuration`, `TabularFigures`, `ProgressMeter`, `EntryRow`, `DayBar`, `SnackbarController` with `rememberSnackbarController` and `SnackbarType`, `AppSnackbarHost`, `AppScaffold`, `AppTimePicker` (a time picker dialog built on `VibrantTimePickerDialog`, with a clock and a typing mode; it follows the system's 12- or 24-hour clock unless the caller sets `is24Hour`). Animation, in `component/animation/`: `VerticalNumberSpinnerContent` (spins to a new value of any ordered type) `AnimatedCounter` (each digit of an `Int` or `Long` spins on its own, padded with `minDigits`) and `AnimatedClockDuration` (the `ClockDurationText` format with spinning digits). Side effect, also in `component/`: `CollectFlowEffect`. Preview helpers in `preview/`: `LoremIpsum`, `BooleanPreviewParameterProvider`.

## 1. Theme and design

**UI-01** Every screen and preview must be wrapped in `BareMinimumTheme` (screens get it from `App()`). Light and dark themes follow the system setting; never force one in app code. *(was ARCH-70)*

**UI-02** Feature code must use theme roles only: `MaterialTheme.colorScheme`, `MaterialTheme.shapes` (including `pill`), `MaterialTheme.typography`, `MaterialTheme.extendedColors` and `MaterialTheme.spacing`. Never write a raw `Color(...)` or a corner radius in feature code. Colours, shapes and spacing change only in `core:designsystem` `theme`. *(was ARCH-71 and part of DEV-31)*

**UI-03** Do not redesign the visual design. The prototype in `docs/design/prototype/` is being revised in Claude Design; where they differ, the screen's spec in `docs/specs/` wins. For a screen without one, the product spec ([docs/01-product-spec.md](docs/01-product-spec.md)) wins until a conflict is resolved. A design linked from a screen's spec replaces the prototype for that screen. *(was ARCH-72)*

**UI-04** Reuse the shared components (`DurationText`, `ProgressMeter`, `EntryRow`, `DayBar`) for the things they show. A composable used by two or more features moves to `core:designsystem` `component`, with its strings in the design system's own `Res`. *(was ARCH-73)*

**UI-05** Layouts must adapt to phone and tablet widths with window size classes. App-wide wrappers are the shell's: `NavigationSuiteScaffold` (bar or rail) and the single app-wide `AppSnackbarHost`. A screen that needs its own snackbars (the entry editor and Today) hosts them in its own `AppScaffold` (UI-29). *(was ARCH-74)*

**UI-06** Padding, gaps, `Arrangement.spacedBy(...)` and `Spacer` sizes (how to choose between them: UI-25) must come from `MaterialTheme.spacing`: the named aliases first (`screenPadding`, `screenVerticalPadding`, `sectionGap`), otherwise the step that fits the table above. Never write a `dp` literal for spacing in feature code or shared components. Pick the nearest step rather than an off-grid value; a new step is added to `Spacing` only with the developer's approval (UI-03).

**UI-07** Any other size a screen needs (a content width, a component height, a chart height, a stroke, a touch target) must be a named property, never a literal inside the layout code: a `private val` (`private val MaxContentWidth = 600.dp`) placed below the composable that uses it or, when several composables in the file use it, below the screen composable (never gathered together at the very top of the file), an `internal val` in the feature's `ui/` package when several files of the module use it, or a design system value when several features use it (UI-04). Name it by what it is, in `PascalCase` like the existing `MaxContentWidth`, with a short comment when the number is not obvious. `0.dp` and `Dp.Hairline` may be written directly.

**UI-25** Space between the children of a `Row` or `Column` (and `LazyRow` / `LazyColumn` items) comes from the parent, not from padding on the children. When every gap is the same, use `Arrangement.spacedBy(MaterialTheme.spacing.xxx)` (`verticalArrangement` or `horizontalArrangement`). When the gaps differ, use `Spacer(Modifier.height(...))` or `Spacer(Modifier.width(...))` between the children. Never put top, bottom, start or end padding on a child (`Modifier.padding(top = ...)`) to push it away from its sibling. `Modifier.padding` is for space inside an element or between a container and its edge (screen padding, card content padding). Values come from `MaterialTheme.spacing` (UI-06).

**UI-30** When building or designing a screen, take every `dp` value from the theme or the component's own defaults before declaring one. Keep `val` properties for spacing and sizes to a minimum:

- **Spacing:** when the exact number is not in `MaterialTheme.spacing`, use the closest value that is (UI-06). When two values are equally close, use the smaller one: 14 dp becomes `smallIncreased` (12 dp). Never declare a property for a spacing value, such as `private val LegendGap = 15.dp`; use `MaterialTheme.spacing.medium` (16 dp).
- **Component sizes:** when a Material 3 Expressive component has its own defaults, use them, such as `SplitButtonDefaults.MediumContainerHeight` for a split button's height. Never declare a property that repeats such a default as a number.
- **Everything else:** a size that neither the theme nor a component's defaults provide, such as a card's height, may be a hard-coded value in a named property (UI-07).

## 2. Composable API

These follow the [Compose API guidelines](https://github.com/androidx/androidx/blob/androidx-main/compose/docs/compose-api-guidelines.md) and [component guidelines](https://github.com/androidx/androidx/blob/androidx-main/compose/docs/compose-component-api-guidelines.md), cut down to what this app needs.

**UI-08** Parameters go in this order: required parameters, then `modifier: Modifier = Modifier` as the first optional parameter, then the other optional parameters, then a trailing `@Composable` content lambda when the composable has a slot. Every `internal` or public composable that emits UI must take a `modifier`; prefer one on `private` composables too. The default is always `Modifier`, never a prebuilt chain.

**UI-09** A composable applies its `modifier` once, to its outermost element, at the start of that element's chain (`modifier.fillMaxWidth().padding(...)`). Never pass the same `modifier` to a child or to two elements, and never apply it in the middle of a chain.

**UI-10** Names: a composable that emits UI and returns `Unit` is a `PascalCase` noun (`EntryRow`, `ClockCard`); a composable that returns a value is `camelCase`, and one that remembers an object starts with `remember` (`rememberXxxState`). Callback parameters are `onXxx` in the present tense (`onClick`, `onNoteChange`, `onClockOutClick`), never `onClicked`. Name a component after what it shows or does (`EntryRow`, `DurationText`), without the app name. Use the `App` prefix only for a component that replaces a Material one across the whole app (`AppSnackbarHost`). The theme keeps its name, `BareMinimumTheme`.

**UI-11** Composables are stateless: they take values and report changes through lambdas (`value` with `onValueChange`). A text field is the exception: it takes the ViewModel's `TextFieldState` (ARCH-105). The navigation entry gets the ViewModel with `koinViewModel()` and passes it to the route composable (UI-27). No other composable takes a ViewModel, the `Navigator`, a repository or a `TimeProvider` (ARCH-42, DEV-22). UI-only state that nothing else needs (which picker is open) may live in the composable with `remember` (ARCH-69).

**UI-12** Parameters are immutable values: UI models are immutable `data class`es (`XxxUi`, ARCH-108), and callbacks are lambdas. Never pass a `MutableState`, a `MutableList` or a `Flow` into a composable; collect flows in the route composable (UI-27). The exceptions are `CollectFlowEffect`, called from the route composable, and a `TextFieldState` passed down to its text field (ARCH-105).

**UI-13** `LazyColumn` and `LazyRow` items must have a stable `key` from the data (entry id, `LocalDate`), and a `contentType` when one list mixes kinds of items (date headers and entry rows).

**UI-14** Prefer to read fast-changing values, such as the clock that ticks every second (ARCH-68), in the smallest composable that shows them, so the rest of the screen does not recompose on every tick. Pass the ticking value only to that composable, or pass a lambda (`elapsed: () -> Duration`) when it is read in layout or drawing.

## 3. Screens

**UI-15** *(retired 2026-12-23)* Replaced by UI-27.

**UI-27** A screen has exactly three levels, and no other composable sits between them:

1. The navigation entry (`entry<XxxRoute> { ... }` in `XxxEntry.kt`) gets the ViewModel with `koinViewModel()`, or `koinViewModel { parametersOf(route) }` when the ViewModel needs the route (ARCH-34). It passes the ViewModel and the navigation callbacks to the route composable.
2. The route composable, `internal fun XxxRoute(viewModel: XxxViewModel, ..., modifier: Modifier = Modifier)`, takes the navigation callbacks after the ViewModel. It is named `XxxDestination` when `XxxRoute` would clash with a route key (DEV-19). It collects `state` with `collectAsStateWithLifecycle()`, creates the screen's `SnackbarController` with `rememberSnackbarController()` (UI-28) when the screen shows messages, and handles events in `LaunchedEffect(viewModel)`, with `rememberUpdatedState` for callbacks. It passes navigation up through its callbacks (ARCH-42).
3. The content, `private fun XxxScreenContent(state, onIntent, ..., modifier)`, is called directly by the route composable with `state`, `viewModel::onIntent` and anything else it needs (UI-26). It holds the `AppScaffold` (UI-29), top app bar, dialogs and body.

The route composable's `viewModel` is a required parameter: never give it a default value such as `= koinViewModel()`. Never add a separate stateless `XxxScreen` composable. The route composable and the content live in `XxxScreen.kt`. State, intents and events follow ARCH-60 to ARCH-69 and ARCH-102 to ARCH-109. `ScheduleScreen.kt` is the reference in the code (ARCH-103).

```kotlin
// navigation/TimerEntry.kt
entry<TimerRoute> {
    TodayRoute(
        viewModel = koinViewModel(),
        onOpenEntry = onOpenEntry,
        onAddEntry = onAddEntry,
    )
}

// today/TodayScreen.kt
@Composable
internal fun TodayRoute(
    viewModel: TodayViewModel,
    onOpenEntry: (Long) -> Unit,
    onAddEntry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarController = rememberSnackbarController()
    val currentOnOpenEntry by rememberUpdatedState(onOpenEntry)
    val currentOnAddEntry by rememberUpdatedState(onAddEntry)
    LaunchedEffect(viewModel, snackbarController) {
        viewModel.events.collect { event ->
            when (event) {
                is TodayEvent.OpenEntry -> { currentOnOpenEntry(event.id) }
                TodayEvent.AddEntry -> { currentOnAddEntry() }
                is TodayEvent.SaveFailed -> { snackbarController.showSnackbar(/* ... */) }
            }
        }
    }
    TodayScreenContent(
        state = state,
        noteState = viewModel.noteState,
        snackbarController = snackbarController,
        onIntent = viewModel::onIntent,
        modifier = modifier,
    )
}

@Composable
private fun TodayScreenContent(
    state: TodayState,
    noteState: TextFieldState,
    snackbarController: SnackbarController,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        fullScreenLoading = state.isLoading,
        snackbarController = snackbarController,
    ) { padding -> ... }
}
```

**UI-16** A `private` composable that breaks up a long screen takes only the values and lambdas it uses, plus `modifier` (UI-08): `ClockCard(runningSince, workedToday, onClockInClick, onClockOutClick, modifier)`, not `ClockCard(state, onIntent)`. These sections must be `private` and live in the screen's file, below `XxxScreenContent`; only the route composable is `internal` (DEV-16). A section that another file needs moves out as a shared component (UI-04) instead of becoming `internal`. A section that shows one row of a list may take that row's UI model (`TodayEntryUi`, ARCH-108). It never works out a value from the state fields it is given; the ViewModel does that (ARCH-107). Never pass the whole `XxxState` or `onIntent` into a private composable. The one exception is `XxxScreenContent` (UI-26), which turns each intent into a lambda where it calls the section (`onClockOutClick = { onIntent(TodayIntent.OnClockOutClick) }`). This keeps each section's inputs visible, lets each one be previewed alone and lets Compose skip the sections whose inputs did not change.

**UI-17** A screen with a top app bar must attach a `TopAppBarScrollBehavior`. The default is `TopAppBarDefaults.pinnedScrollBehavior()`: the bar stays in place and its colour changes to `scrolledContainerColor` once content scrolls under it, so its actions (Save, Back) are always in reach and the user can see the content has moved. Create it in `XxxScreenContent` (`val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()`), pass it to the bar's `scrollBehavior`, and add `Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)` to the `Scaffold`. When the bar sets its own `colors`, set `scrolledContainerColor` too, or the change on scroll disappears. Use `exitUntilCollapsed` only with a medium or large (flexible) top app bar, and `enterAlways` only on a long feed whose bar has no primary action; say why in the change.

**UI-26** Every screen must have a `@Composable private fun XxxScreenContent(state: XxxState, onIntent: (XxxIntent) -> Unit, ..., modifier: Modifier = Modifier)` that lays out the screen. It lives in the screen's file, below the route composable, which calls it directly (UI-27). The scaffold goes in the content, not in the route: it holds `AppScaffold` (UI-29), never Material's `Scaffold`, with the top app bar and dialogs when the screen has them, and the body. It passes `fullScreenLoading = state.isLoading`, and a state that starts with `isLoading = true` shows the loading until the first data arrives, so the screen has no loading branch of its own. `fullScreenLoading` is part of `AppScaffold`. The content takes the screen's `SnackbarController` as a parameter, and the route creates it (UI-28). Prefer passing `state` whole instead of splitting it into separate parameters. The content may take other parameters it needs, in the order of UI-08. Examples are UI state holders that the route composable uses for events (`SnackbarController`, `LazyListState`) and a text field's `TextFieldState` (ARCH-105) and layout flags (`isDialog`). The composables that split it up never take the whole `state`, only the properties they need (UI-16).

```kotlin
@Composable
private fun TodayScreenContent(
    state: TodayState,
    noteState: TextFieldState,
    snackbarController: SnackbarController,
    onIntent: (TodayIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScaffold(
        modifier = modifier,
        fullScreenLoading = state.isLoading,
        snackbarController = snackbarController,
    ) { padding -> ... }
}

@Preview
@Composable
private fun TodayScreenContentPreview() {
    BareMinimumTheme { TodayScreenContent(
            state = PreviewState,
            noteState = rememberTextFieldState(),
            snackbarController = rememberSnackbarController(),
            onIntent = {},
        ) }
}
```

**UI-29** A screen that needs a scaffold must use `AppScaffold` from `core:designsystem` `component`, never Material's `Scaffold`. It takes the screen's `SnackbarController` (UI-28) and hosts its messages in an `AppSnackbarHost`. The shell's `NavigationSuiteScaffold` (UI-05) is not affected.

## 4. Previews

**UI-18** Every screen must have a preview named `XxxScreenContentPreview` that shows `XxxScreenContent` (UI-26) in its normal state. Every screen also has Compose `@Preview`s, wrapped in `BareMinimumTheme`, for each of its states: loading, empty or first launch, normal, dark (`BareMinimumTheme(darkTheme = true)`), and its error, warning or dialog states (see the previews in `EntryEditorScreen.kt` and `TodayScreen.kt`). Previews are `private` and live at the end of the screen's file; use `LoremIpsum` and `BooleanPreviewParameterProvider` from `core:designsystem` `preview` for placeholder text and on/off variants. *(was DEV-24)*

## 5. Messages and accessibility

**UI-19** Messages to the user: errors from a failed write show as a snackbar ("Couldn’t save the entry. Try again."), validation problems show inline next to the field in the error colour, warnings in the tertiary colour, and destructive or lossy actions ask first with an `AlertDialog` (discard changes) or offer Undo (delete). Never show raw exception text. *(was DEV-25)*

**UI-28** Show snackbars with a `SnackbarController` from `rememberSnackbarController()`, in an `AppSnackbarHost`; never call `SnackbarHostState.showSnackbar` or use Material's `SnackbarHost` in feature code. Pass `type = SnackbarType.Error` for a failure. The controller's newest message replaces the one showing, and a replaced message gets no result. A screen that shows its messages in the app's host creates its own controller with `rememberSnackbarController(snackbarHostState)` when `onResult` calls its ViewModel. The message then goes away with the screen, so an action never runs where nobody collects its events.

**UI-20** Touch targets must be at least 48 dp (`heightIn(min = 48.dp)` or larger; rows use 56 dp), declared as named properties (UI-07). *(was DEV-26)*

**UI-21** Durations must have a spoken description in words ("5 hours 48 minutes") through `speakDuration` or `DurationText`. *(was DEV-27)*

**UI-22** The live timer must not announce every tick. Only the status changes on clock in and clock out are a live region (`LiveRegionMode.Polite` on the status pill). *(was DEV-28)*

**UI-23** Colour is never the only signal: pair it with text or an icon ("over", "Target met", "Running"). *(was DEV-29)*

**UI-24** Decorative icons have `contentDescription = null`; icons that are the only label of a control have a description from string resources. Merge related text for screen readers with `semantics(mergeDescendants = true)` where a row reads as one item. *(was DEV-30)*
