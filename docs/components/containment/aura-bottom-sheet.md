---
id: "aura.component.bottom-sheet"
name: "AuraBottomSheet"
category: "containment"
status: "ready"
version: "1.0.0"
layer: "spatial"
material_allowed: ["Solid", "Glass", "LiquidGlass"]
motion_track: "Expressive"
platforms:
  android: "io.github.bluemarlins.aura.component.AuraBottomSheet"
  ios: "AuraDS.AuraBottomSheet (planned)"
  web: "@aura-ds/react.AuraBottomSheet (planned)"
tokens:
  - "colors.surface.floating"
  - "colors.border.subtle"
  - "colors.border.default"
  - "colors.content.tertiary"
  - "colors.interaction.scrim"
  - "shapes.extraLarge"
  - "elevation.level2"
  - "elevation.level4"
  - "motion.spatialSpring"
  - "motion.exitSpec"
  - "motion.reducedFadeSpec"
  - "motion.scrimFadeDurationMillis"
  - "glass.frostedTint"
---

# AuraBottomSheet

> Bottom-anchored sheet for short secondary tasks: a modal sheet over a scrim (`AuraBottomSheet`) that the user drags or taps away, and a docked panel inside the layout (`AuraStandardBottomSheet`).

---

## 1. Intent & Usage Principles

### Problem

Quick secondary tasks (log a tasting note, pick an account filter, share options) need more room than a menu but should keep the screen underneath in view and be dismissable with one thumb gesture, without the full stop of a centered dialog.

### When to Use

- Quick entry or editing that belongs to the current screen (**My Drink Diary** quick log, **My Planner** add-task sheet).
- Filter, sort, and option sets too rich for `AuraDropdownMenu` (**My Finance** account filter).
- A persistent tool panel docked below content (`AuraStandardBottomSheet`), such as a map or media control strip.

### When NOT to Use & Alternatives

| Situation | Alternative | Reason |
|---|---|---|
| Irreversible confirmation that must interrupt | `AuraDialog` (`Destructive`) | A centered modal is harder to dismiss by accident |
| 2–8 short choices anchored to a trigger | `AuraDropdownMenu` | Keeps the choice next to the control that opened it |
| Transient status message | `AuraSnackbar` | Feedback should not block the screen |
| A full multi-step flow | A new screen with `AuraFloatingActionBar` | Long flows need their own navigation and back stack |

### Context Rules

- **`SHEET-RULE-001` (One Sheet at a Time):** Never stack a modal sheet on top of another sheet or dialog; replace the content of the open sheet instead.
- **`SHEET-RULE-002` (Spatial Governance, `CNT-RULE-005`):** The modal sheet lives on the `spatial` layer: `elevation.level4` shadow, scrim at `elevation.level4.scrimAlpha` (`0.56`), `Expressive` entry, and gesture-continuous drag/dismiss.
- **`SHEET-RULE-003` (Always Dismissable):** Keep at least one dismiss path besides the drag gesture: the scrim tap, Back, or an explicit close/confirm action inside the sheet. Screen-reader users get a labelled dismiss action on the drag handle.
- **`SHEET-RULE-004` (Glass over Live Content Only):** `Glass` / `LiquidGlass` sheets blur the live backdrop only inside `FloatingGlassScaffold`; elsewhere they show the frosted tint without backdrop sampling.

### Do / Don't

| Do | Don't |
|---|---|
| Keep sheet content short and focused on one task; let long content scroll inside the sheet. | Put a whole settings screen with nested navigation inside a sheet. |
| Use `skipPartiallyExpanded = false` for long pickers so the sheet opens at half height first. | Open a tall sheet that covers the status bar and hides the screen it belongs to. |
| Place the primary action at the bottom of the sheet content, above the navigation bar inset. | Rely on drag-to-dismiss as the only way to cancel. |

---

## 2. Anatomy & Canonical Part IDs

```text
  ░░░░░░░░░░░░░ scrim (tap to dismiss) ░░░░░░░░░░░░░
  ╭────────────────────────────────────────────────╮  ← root: top corners shapes.extraLarge (24dp)
  │                    ━━━━━                       │  ← handle 32 × 4dp
  │  content (ColumnScope, scrolls when taller)    │
  │  …                                             │
  ╰──────────────── + navigation bar inset ────────╯
```

| Part ID | Responsibility | Required | Semantics Owner |
|---|---|---|---|
| `scrim` | Full-screen dim behind the modal sheet; tap dismisses when `dismissOnClickOutside` | Modal only | `Role.Button` labelled by `dismissContentDescription` |
| `root` | Sheet surface (`Solid` or `GlassSurface`), top corners `shapes.extraLarge`, draggable vertically | Yes | Pane title / traversal group |
| `handle` | `32 × 4dp` pill centered at the top | Yes (modal), optional (standard) | `dragHandleContentDescription` with dismiss / expand actions |
| `content` | `ColumnScope` slot inside a vertically scrolling column (pass plain composables, not a lazy list); pads for the navigation bar and IME | Yes | Children keep their own semantics |

---

## 3. Variant, Size & Material Matrix

### Quick Spec

<!-- QUICK-SPEC:BEGIN -->
```yaml
sizes:
  Standard:
    handle.width: 32
    handle.height: 4
```
<!-- QUICK-SPEC:END -->

| Variant | Composable | Elevation | Scrim | Drag |
|---|---|---|---|---|
| Modal (default) | `AuraBottomSheet` | `elevation.level4` | `interaction.scrim` at `elevation.level4.scrimAlpha` | Drag down to dismiss; optional half-height detent |
| Standard (docked) | `AuraStandardBottomSheet` | `elevation.level2` | None | None (lives in the layout) |

| Dimension | Value |
|---|---|
| Top corner radius | `shapes.extraLarge` (`24dp`), bottom corners square |
| Handle | `32 × 4dp`, `content.tertiary`, `10dp` from the top, `24dp` handle zone |
| Max width | `640dp`, centered on wider windows |
| Max height (modal) | Window height minus the status bar inset and `48dp` top clearance |
| Half-height detent | `50%` of the window height, used when `skipPartiallyExpanded = false` and the sheet is taller than that |
| Content padding | Caller-owned horizontal padding; the sheet adds the navigation bar and IME insets at the bottom |

- **Material (`material`):** `Solid` (default) is `surface.floating` + `1dp` `border.subtle`. `Glass` / `LiquidGlass` render through `GlassSurface` with the same shape; inside `FloatingGlassScaffold` the modal sheet opens in the scaffold's same-window overlay host so the glass samples the live backdrop, elsewhere it opens in a dialog window with tint only.
- **Reduced Transparency:** `GlassSurface` falls back to the opaque `Solid` surface (`surface.floating` + border) under Reduced Transparency, Battery Saver, high-contrast text, or API 26–30, keeping `>= 4.5:1` text contrast.

---

## 4. State Precedence & Behavior

$$\text{Hidden} \succ \text{Dragging} \succ \text{Settling} \succ \text{PartiallyExpanded} \succ \text{Expanded}$$

- **Hidden (`visible = false`):** the sheet slides below the window and the scrim fades out, then the sheet leaves composition.
- **Dragging:** the sheet follows the finger 1:1. Dragging the handle or any non-scrolling area moves the sheet; scrolling content scrolls first and hands leftover downward drag to the sheet once it is at its top.
- **Settling (release):** the sheet settles to the nearest detent, biased by fling velocity. Settling at `Hidden` calls `onDismissRequest`; the caller then sets `visible = false`.
- **PartiallyExpanded:** only when `skipPartiallyExpanded = false` and the content is taller than the half-height detent; dragging up expands it.
- **Expanded:** full content height up to the max height.
- **Dismiss paths:** drag past the dismiss threshold (`25%` of the sheet height or a fast downward fling), scrim tap (`dismissOnClickOutside`), Back (`dismissOnBackPress`), and the handle's accessibility dismiss action.

---

## 5. Semantic Token Bindings

| Part | State | Token |
|---|---|---|
| `scrim` | Visible | `interaction.scrim` color at `elevation.level4.scrimAlpha` (`0.56`) |
| `root` (bg) | `Solid` | `surface.floating` + `1dp` `border.subtle` |
| `root` (bg) | `Glass` / `LiquidGlass` | `GlassSurface` (`glass.frostedTint` / liquid tint, specular rim) |
| `root` (shadow) | Modal / Standard | `elevation.level4` / `elevation.level2` |
| `root` (shape) | `*` | `shapes.extraLarge` top corners |
| `handle` | `*` | `content.tertiary` |

---

## 6. Interaction Motion Contract

Uses the `Expressive` track (`AuraTheme.motion.forTrack(AuraMotionProfile.Expressive)`) like other `spatial` surfaces:

1. **Show:** the sheet rises from below the window on `spatialSpring()`; the scrim fades in over `scrimFadeDurationMillis` with `AuraEasing.Standard`.
2. **Hide:** the sheet drops on `exitSpec()` (accelerate) and the scrim fades out over `scrimFadeDurationMillis`; the sheet stays composed until both finish (`MOT-RULE-010`).
3. **Drag & release:** the offset tracks the finger 1:1; release settles on `spatialSpring()` seeded with the fling velocity, so a flick continues smoothly instead of restarting.
4. **Reduced Motion:** Show / Hide become an opacity-only `reducedFadeSpec()` crossfade with no slide (`MOT-RULE-007`); dragging still follows the finger, and release snaps to the chosen detent.

---

## 7. Responsive Layout Behavior (`Smallest Width × Display Ratio`)

| Profile | Behavior |
|---|---|
| `ExtraSmall` (`sw < 360dp`) | Full width; prefer `skipPartiallyExpanded = true` because the half-height detent leaves too little content visible. |
| `Compact` (`360–599dp`) | Full width, bottom-anchored; the half-height detent is available for long pickers. |
| `Medium` / `Square` (`~1:1`) | Capped at `640dp` and centered so the sheet does not cross the fold hinge edge to edge. |
| `UltraWide` (`> 21:9`) | Capped at `640dp`; the max height keeps the `48dp` top clearance, so content scrolls inside the short window. |
| `Expanded` (`>= 840dp`) | Capped at `640dp` and centered; for pane-local tasks prefer `AuraStandardBottomSheet` inside the pane or an `AuraDialog`. |

---

## 8. Accessibility & Guardrails

- **Pane semantics:** the modal sheet is a traversal group announced with `paneTitle` (`sheetContentDescription`), and its window or overlay takes focus while open.
- **Handle:** announced as `dragHandleContentDescription` with a click action that expands a partially expanded sheet and a custom dismiss action (`dismissContentDescription`), so the drag gesture is never the only path.
- **Scrim:** a `Role.Button` labelled `dismissContentDescription` when `dismissOnClickOutside` is `true`.
- **Touch target:** the whole sheet is the drag target; interactive content inside keeps its own `>= 48dp` targets.
- **Contrast:** content on `surface.floating` and on the glass tint keeps `>= 4.5:1` text / `>= 3:1` non-text contrast; Reduced Transparency falls back to `Solid`.

---

## 9. Platform Bindings

### 9.1 Android (Jetpack Compose)

- **Source:** [`AuraBottomSheet.kt`](../../../design-system/src/main/kotlin/io/github/bluemarlins/aura/component/AuraBottomSheet.kt)

<!-- API:ANDROID:BEGIN -->
```kotlin
@Composable
fun AuraBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    material: AuraMaterial = AuraMaterial.Solid,
    skipPartiallyExpanded: Boolean = true,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    sheetContentDescription: String = "Bottom sheet",
    dragHandleContentDescription: String = "Drag handle",
    dismissContentDescription: String = "Dismiss",
    content: @Composable ColumnScope.() -> Unit,
)

@Composable
fun AuraStandardBottomSheet(
    modifier: Modifier = Modifier,
    material: AuraMaterial = AuraMaterial.Solid,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
)
```
<!-- API:ANDROID:END -->

### 9.2 iOS (SwiftUI Reference)

<!-- API:IOS:BEGIN -->
```swift
public struct AuraBottomSheet<Content: View>: ViewModifier {
    public init(
        isPresented: Binding<Bool>,
        material: AuraMaterial = .solid,
        detents: Set<PresentationDetent> = [.large],
        @ViewBuilder content: () -> Content
    )
}

public struct AuraStandardBottomSheet<Content: View>: View {
    public init(material: AuraMaterial = .solid, showDragHandle: Bool = true, @ViewBuilder content: () -> Content)
}
```
<!-- API:IOS:END -->

### 9.3 Web (React / TypeScript Reference)

<!-- API:WEB:BEGIN -->
```ts
export interface AuraBottomSheetProps {
  visible: boolean;
  onDismissRequest: () => void;
  material?: 'Solid' | 'Glass' | 'LiquidGlass';
  skipPartiallyExpanded?: boolean;
  dismissOnBackPress?: boolean;
  dismissOnClickOutside?: boolean;
  children: React.ReactNode;
}

export interface AuraStandardBottomSheetProps {
  material?: 'Solid' | 'Glass' | 'LiquidGlass';
  showDragHandle?: boolean;
  children: React.ReactNode;
}
```
<!-- API:WEB:END -->
