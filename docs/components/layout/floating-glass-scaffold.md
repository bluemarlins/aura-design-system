---
id: "aura.component.floating-glass-scaffold"
name: "FloatingGlassScaffold"
category: "layout"
status: "ready"
version: "0.1.0"
layer: "canvas"
material_allowed: ["Solid"]
motion_track: "none"
platforms:
  android: "io.github.bluemarlins.aura.component.FloatingGlassScaffold"
  ios: "AuraDS.FloatingGlassScaffold (planned)"
  web: "@aura-ds/react.FloatingGlassScaffold (planned)"
tokens:
  - "colors.background.primary"
  - "colors.content.primary"
  - "colors.interaction.scrim"
  - "elevation.level1"
  - "elevation.level3"
  - "typography.bodyMedium"
  - "window.heightClass"
---

# FloatingGlassScaffold

> Cross-platform specification for Aura's edge-to-edge spatial scaffold. Content scrolls full-bleed under floating glass chrome, which samples it through a shared backdrop. Counterpart of [`AuraScaffold`](aura-scaffold.md) for floating navigation. See [06-materiality-and-depth.md](../../foundation/06-materiality-and-depth.md).

---

## 1. Intent & Usage Principles

### Problem

Floating top pills and bottom islands only look like glass when real content passes behind them. That requires (a) a full-bleed scrolling canvas recorded as a backdrop, (b) contrast scrims at the edges, (c) content padding that clears the floating chrome, and (d) one owner for synchronized show/hide. `AuraScaffold` stacks bars beside content and cannot provide any of these.

### When to Use

- Feed, gallery, journal, and dashboard screens using floating `AuraTopAppBar` (`FloatingCapsule` / `FloatingSplit`) and/or `AuraBottomIsland`.
- Screens using `AuraTopAppBarScrollBehavior.AdaptiveFloating` (pass `adaptiveBarState`).
- Screens with a morphing overlay (e.g., `MorphingMorePopover`) that needs tap-to-dismiss.

### When NOT to Use & Alternatives

| Situation | Alternative | Reason |
|---|---|---|
| Dense forms, settings, spreadsheets with docked bars | `AuraScaffold` | `NAV-RULE-001`: docked chrome for structured rows; no blur cost |
| Two-pane tablet layout with pane-scoped chrome | `AuraScaffold` + `AuraAdaptiveTwoPane` | `NAV-RULE-004` |
| Modal flows | `AuraDialog` | Spatial layer, not a screen root |

### Context Rules

- **`FGS-RULE-001` (Single Backdrop Owner):** One `FloatingGlassScaffold` per screen. It records Layer 0 via `glassBackdropSource` and provides `LocalGlassBackdropState`; nested scaffolds would record competing backdrops.
- **`FGS-RULE-002` (Apply `contentPadding`):** Scrollable content must apply the `PaddingValues` passed to `content` (top clearance + bottom island clearance) so the first and last items are never hidden behind chrome.
- **`FGS-RULE-003` (Synchronized Chrome):** When `adaptiveBarState` is provided, the scaffold installs its `nestedScrollConnection`, provides `LocalAuraAdaptiveBarState`, and moves the bottom bar with `hideFraction` in the same frame as the top bar.
- **`FGS-RULE-004` (Overlay Pins Chrome):** `overlayVisible = true` pins the adaptive bars (`updatePinnedFlags(menuOpen = true)`) and shows a scrim that calls `onDismissOverlay` on tap.

### Do / Don't

| Do | Don't |
|---|---|
| `LazyColumn(contentPadding = padding)` with the `padding` passed to `content`. | Wrap content in `Modifier.padding(top = 64.dp)`, which cuts the canvas and leaves nothing behind the glass. |
| Use `rememberFloatingScrollProgress(listState)` to drive custom chrome and keep the backdrop fresh. | Use `FloatingGlassScaffold` for a settings form where nothing scrolls under the bars. |
| Pass `hasBottomIsland = false` on screens without an island so bottom padding falls back to nav-bar inset + `16dp`. | Place a second `FloatingGlassScaffold` inside a pane or dialog. |

---

## 2. Anatomy & Canonical Part IDs

```text
root (Box: containerColor, nestedScroll(adaptiveBarState))
 ├── Layer 0  canvas       content(contentPadding) recorded by glassBackdropSource
 ├── Layer 1  edgeProtection  top fading edge (alpha mask on the canvas) + bottom gradient scrim
 ├── Layer 2  chrome       topBar(backdropState) · bottomBar(backdropState) · snackbarHost
 └── Layer 3  overlay      tap-to-dismiss scrim (overlayVisible) · overlay(backdropState)
                           · overlay-host entries (AuraDropdownMenu …), each above its own dismiss layer
```

| Part ID | Responsibility | Required |
|---|---|---|
| `canvas` | Full-bleed content, recorded as the glass backdrop | Yes |
| `edgeProtection` | Top: fading edge that dissolves content under the status bar and top chrome, driven by the content scroll offset (`0 → 1` over the first `24dp`; always on without `adaptiveBarState`). Bottom: gradient scrim that fades with `hideFraction` | Auto |
| `topBar` / `bottomBar` | Floating chrome slots receiving `GlassBackdropState` | No |
| `snackbarHost` | Bottom-aligned, offset above the visible island and nav bar | No |
| `overlay` | Popover / menu layer above a dismiss scrim | No |
| `overlayHost` | Same-window host (`LocalAuraOverlayHost`) for anchored spatial overlays such as `AuraDropdownMenu`; Back / Esc and outside taps dismiss each entry | Auto |

---

## 3. Variant, Size & Material Matrix

| Edge | Formula |
|---|---|
| Top | `statusBars + topBarClearance` (`topBarClearance` default: `64dp`; with `adaptiveBarState`: `112dp`, or `48dp` when `window.heightClass == Compact`) |
| Bottom (island) | `calculateBottomIslandContentPadding(navBar, bottomIslandHeight, bottomIslandMargin, 16dp)` = `navBar + islandHeight + margin + 16dp` |
| Bottom (no island) | `navBar + 16dp` |

---

## 4. State Precedence & Behavior

Passive container: no pointer states of its own. Layer visibility resolves as `overlayVisible` (dismiss scrim + `overlay` on top) > chrome driven by `adaptiveBarState` (`hideFraction` / `morphFraction`) > static chrome.

---

## 5. Semantic Token Bindings

| Part | Token Binding |
|---|---|
| `root` background | `AuraTheme.colors.background.primary` (`containerColor`) |
| Inherited content color / text style | `AuraTheme.colors.content.primary`, `AuraTheme.typography.bodyMedium` via `ProvideAuraContentColorTextStyle` |
| Top fading edge | Alpha mask (`BlendMode.DstIn`) over `statusBars + max(topBarClearance, 64dp) + 28dp`: `0` under the status bar → `0.55` at mid-ramp → `1`. Applied inside the recorded layer, so the glass copy fades with the content |
| Bottom scrim base | Light: `containerColor` (`background.primary`), a pure luminance veil with no gray cast; Dark: `lerp(containerColor, interaction.scrim, 0.22)` |
| Bottom scrim alpha ladder | transparent → mid stop at `35%` (`elevation.level1.scrimAlpha × 2.4` Light / `× 2.2` Dark, capped `0.45` / `0.42`) → peak (`elevation.level3.scrimAlpha × 2.2` Light / `× 2.1` Dark, capped `0.90` / `0.88`, drawn at `90%`) |
| `overlay` dismiss scrim | `interaction.scrim` × `elevation.level1.scrimAlpha` |
| Compact clearance switch | `AuraTheme.window.heightClass` |

---

## 6. Interaction Motion Contract

- **Passive container (`motion_track: "none"`):** The scaffold owns no timeline. Bottom chrome translation and bottom scrim alpha follow `AuraAdaptiveBarState.hideFraction`; the top fading edge follows `scrollOffsetPx`, never `morphFraction`: the bar settles back to docked after a short released scroll (`FAB-06`) while the content is still under the status bar, which are animated by the state with `AuraTheme.motion` tokens (see [aura-adaptive-bar-state.md](../navigation/aura-adaptive-bar-state.md)).
- **Reduced Motion:** Inherited from `AuraAdaptiveBarState` (snaps instead of animating).

---

## 7. Responsive Layout Behavior (`Smallest Width × Display Ratio`)

| Profile | Behavior |
|---|---|
| **`ExtraSmall`** (Cover `sw < 360dp`) | Same 4-layer model; chrome components shrink, scrims keep contrast |
| **`Compact`** (Phone Portrait) | Default clearances (`64dp` / `112dp` top, island bottom padding) |
| **`Medium` / `Square`** (Foldable `~1:1`) | Canvas stays full-bleed; floating chrome caps its own width so content remains visible at the sides |
| **`UltraWide`** (Phone Landscape, short height) | `heightClass == Compact` → `48dp` top clearance; adaptive bars prefer `CompactDocked` |
| **`Expanded`** (Tablet / DeX) | Prefer pane-scoped chrome (`NAV-RULE-004`); use `AuraScaffold` + `AuraAdaptiveTwoPane` when panes need separate bars |

---

## 8. Accessibility & Guardrails

- Focus and TalkBack order follow draw order: content, then top chrome, bottom chrome, snackbar, overlay.
- The top fading edge keeps scrolled content from colliding with status-bar indicators, and with the bottom scrim protects `>= 4.5:1` text contrast on glass chrome over busy content (`VIS-RULE-003`).
- When `overlayVisible`, the dismiss scrim consumes taps outside the overlay and is itself a `Role.Button` labelled `dismissOverlayLabel` (default `"Dismiss"`), so screen-reader users can close the overlay too.
- **Same-window anchored overlays:** components such as `AuraDropdownMenu` register with the scaffold's overlay host (`LocalAuraOverlayHost`) instead of opening a `Popup`, so their `GlassSurface` samples the live Layer 0 backdrop. Each entry gets a full-screen tap-to-dismiss layer, takes focus, and dismisses on Back / Esc; while any entry is open the adaptive bars are pinned (`updatePinnedFlags(menuOpen = true)`).
- `contentPadding` keeps the last list item reachable above the bottom island and gesture navigation bar.

---

## 9. Platform Bindings

### 9.1 Android (Jetpack Compose)

- **Source:** [`FloatingGlassScaffold.kt`](../../../design-system/src/main/kotlin/io/github/bluemarlins/aura/component/FloatingGlassScaffold.kt)

<!-- API:ANDROID:BEGIN -->
```kotlin
@Composable
fun FloatingGlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    bottomBar: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    overlay: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    overlayVisible: Boolean = false,
    onDismissOverlay: () -> Unit = {},
    hasBottomIsland: Boolean = true,
    bottomIslandHeight: Dp = 60.dp,
    bottomIslandMargin: Dp = 16.dp,
    snackbarHost: @Composable () -> Unit = {},
    containerColor: Color = AuraTheme.colors.background.primary,
    contentColor: Color = AuraTheme.colors.content.primary,
    adaptiveBarState: AuraAdaptiveBarState? = null,
    topBarClearance: Dp = if (adaptiveBarState != null) {
        if (AuraTheme.window.heightClass == AuraHeightClass.Compact) 48.dp else 112.dp
    } else {
        64.dp
    },
    dismissOverlayLabel: String = "Dismiss",
    content: @Composable (PaddingValues) -> Unit,
)

fun calculateBottomIslandContentPadding(
    navBarBottomInset: Dp,
    islandHeight: Dp = 60.dp,
    bottomMargin: Dp = 16.dp,
    extraBreathing: Dp = 16.dp,
): Dp

@Composable
fun rememberFloatingScrollProgress(
    listState: LazyListState,
    threshold: Dp = 64.dp,
): Float

@Composable
fun rememberFloatingScrollProgress(
    scrollState: ScrollState,
    threshold: Dp = 64.dp,
): Float
```
<!-- API:ANDROID:END -->

### 9.2 iOS (SwiftUI Reference)

<!-- API:IOS:BEGIN -->
```swift
struct FloatingGlassScaffold<Content: View, Top: View, Bottom: View>: View {
    var hasBottomIsland: Bool = true
    var adaptiveBarState: AuraAdaptiveBarState? = nil
    @ViewBuilder var topBar: () -> Top
    @ViewBuilder var bottomBar: () -> Bottom
    @ViewBuilder var content: (EdgeInsets) -> Content
}
```
<!-- API:IOS:END -->

### 9.3 Web (React / TypeScript Reference)

<!-- API:WEB:BEGIN -->
```tsx
export interface FloatingGlassScaffoldProps {
  topBar?: React.ReactNode;
  bottomBar?: React.ReactNode;
  overlay?: React.ReactNode;
  overlayVisible?: boolean;
  onDismissOverlay?: () => void;
  hasBottomIsland?: boolean;
  children: (contentPadding: { top: number; bottom: number }) => React.ReactNode;
}
```
<!-- API:WEB:END -->
