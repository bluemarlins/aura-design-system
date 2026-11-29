---
id: "aura.component.list-item"
name: "AuraListItem"
category: "containment"
status: "ready"
version: "1.0.0"
layer: "content"
material_allowed: ["Solid"]
motion_track: "Standard"
platforms:
  android: "io.github.bluemarlins.aura.component.AuraListItem"
  ios: "AuraDS.AuraListItem (planned)"
  web: "@aura-ds/react.AuraListItem (planned)"
tokens:
  - "colors.content.primary"
  - "colors.content.secondary"
  - "colors.content.tertiary"
  - "colors.content.disabled"
  - "colors.interaction.pressedOverlay"
  - "colors.interaction.hoveredOverlay"
  - "colors.interaction.selectedContainer"
  - "colors.border.focus"
  - "colors.border.subtle"
  - "typography.labelSmall"
  - "typography.bodyLarge"
  - "typography.bodyMedium"
  - "motion.stateChangeDurationMillis"
  - "motion.minPressDurationMillis"
---

# AuraListItem

> Structured one-, two-, or three-line row with optional leading and trailing slots, for transaction lists, settings rows, and record lists.

---

## 1. Intent & Usage Principles

### Problem

Lists of records and settings need rows that read the same everywhere: aligned text, predictable heights, one clear tap target, and consistent leading/trailing content, instead of hand-built `Row`s with drifting padding.

### When to Use

- Transaction and holding rows (**My Finance**), bottle rows (**My Drink Diary**), task rows (**My Planner**).
- Settings rows with a trailing `AuraSwitch`, `AuraCheckbox`, value text, or chevron.
- Items inside `AuraCard`, `AuraBottomSheet`, or a `LazyColumn`.

### When NOT to Use & Alternatives

| Situation | Alternative | Reason |
|---|---|---|
| A rich summary with media, charts, or several actions | `AuraCard` | Cards hold free-form grouped content |
| A single labelled toggle in a form | `AuraSwitch` / `AuraCheckbox` with `label` | The control's own labelled row already owns the semantics |
| A grid of equal tiles | `AuraAdaptiveGrid` + `AuraCard` | Rows are for scanning one column |

### Context Rules

- **`LIST-RULE-001` (One Tap Target per Row):** A row is either clickable (`onClick`) or passive. When the trailing slot holds a toggle (`AuraSwitch`, `AuraCheckbox`), make the row the target: pass `onClick` that toggles the value and give the control `onCheckedChange = null` (display-only, still announced with its state).
- **`LIST-RULE-002` (Line Count by Content):** Use `headline` alone (one-line), add `supportingText` (two-line), and add `overline` or a wrapping `supportingText` (three-line). Do not fake lines with newlines.
- **`LIST-RULE-003` (Leading Slot Sizes):** Leading content is a `24dp` icon or a `40dp` avatar / thumbnail; trailing content is a control, a short value, or a `24dp` icon.

### Do / Don't

| Do | Don't |
|---|---|
| Keep `headline` to one line and let `supportingText` carry detail. | Put three sentences in the headline and let it wrap. |
| Use `showDivider = true` for dense lists on a flat surface. | Add dividers inside an `AuraCard` that already groups the rows. |
| Toggle a trailing switch from the row's `onClick`. | Give the row and its switch two separate tap targets. |

---

## 2. Anatomy & Canonical Part IDs

```text
  ┌───────────────────────────────────────────────────────────┐
  │ [leading]   OVERLINE (optional)                [trailing] │
  │  24 / 40dp  Headline                                      │
  │             Supporting text (optional, up to 2 lines)     │
  └───────────────────────────────────────────────────────────┘
   16dp start padding · 16dp slot gaps · 16dp end padding
  ─────────────────────────────────────────────── divider (optional)
```

| Part ID | Responsibility | Required | Semantics Owner |
|---|---|---|---|
| `root` | Row container: min height by line count, `16dp` horizontal padding, state layers; clickable when `onClick != null` | Yes | `Role.Button` (merged) when clickable |
| `leading` | Optional leading icon / avatar slot | No | Merged into `root` |
| `overline` | Optional small label above the headline | No | Merged into `root` |
| `headline` | Primary single-line text | Yes | Merged into `root` |
| `supportingText` | Optional secondary text below the headline | No | Merged into `root` |
| `trailing` | Optional trailing control, value, or icon | No | Merged into `root` |
| `divider` | Optional bottom `AuraDivider` (`16dp` start indent) | No | Decorative |

---

## 3. Variant, Size & Material Matrix

### Quick Spec

<!-- QUICK-SPEC:BEGIN -->
```yaml
sizes:
  OneLine:
    root.minHeight: 56
    root.paddingHorizontal: 16
    headline.fontSize: 16
  TwoLine:
    root.minHeight: 72
    supportingText.fontSize: 14
  ThreeLine:
    root.minHeight: 88
    overline.fontSize: 11
```
<!-- QUICK-SPEC:END -->

| Line Count | Content | Min Height | Vertical Padding | Slot Alignment |
|---|---|---|---|---|
| One-line | `headline` | `56dp` | `8dp` | Centered |
| Two-line | `headline` + `supportingText` | `72dp` | `8dp` | Centered |
| Three-line | `overline` + `headline` (+ `supportingText`) | `88dp` | `12dp` | Top-aligned |

- **Typography:** `overline` `labelSmall` (`11sp`), `headline` `bodyLarge` (`16sp`), `supportingText` `bodyMedium` (`14sp`, up to `supportingMaxLines`, default `2`).
- **Material:** `Solid` only (`layer: content`); the row is transparent and takes the color of its container.

---

## 4. State Precedence & Behavior

$$\text{Disabled} \succ \text{Pressed} \succ \text{Focused} \succ \text{Hovered} \succ \text{Selected} \succ \text{Rest}$$

- **Disabled (`enabled = false`):** no click; all text in `content.disabled`, slots dimmed through `LocalAuraContentColor`.
- **Pressed:** `interaction.pressedOverlay` over the row.
- **Focused:** `2dp` inner `border.focus` outline.
- **Hovered:** `interaction.hoveredOverlay` over the row.
- **Selected (`selected = true`):** `interaction.selectedContainer` fill and `selected` semantics.
- **Passive (`onClick == null`):** no state layers and no click semantics.

---

## 5. Semantic Token Bindings

| Part | State | Token |
|---|---|---|
| `root` (bg) | Rest / Selected | `Transparent` / `interaction.selectedContainer` |
| `root` (overlay) | Pressed / Hovered | `interaction.pressedOverlay` / `interaction.hoveredOverlay` |
| `root` (outline) | Focused | `2dp` `border.focus` |
| `overline` | Enabled / Disabled | `content.tertiary` / `content.disabled` (`typography.labelSmall`) |
| `headline` | Enabled / Disabled | `content.primary` / `content.disabled` (`typography.bodyLarge`) |
| `supportingText` | Enabled / Disabled | `content.secondary` / `content.disabled` (`typography.bodyMedium`) |
| `leading` / `trailing` | Enabled / Disabled | `LocalAuraContentColor` = `content.secondary` / `content.disabled` |
| `divider` | `*` | `AuraDivider` (`border.subtle`) |

---

## 6. Interaction Motion Contract

- **State layers:** pressed, hovered, and selected colors interpolate over `motion.stateChangeDurationMillis`; the press layer holds for at least `motion.minPressDurationMillis` (`rememberAuraTactilePressed`) so quick taps in a scrolling list still show.
- **No scale:** rows do not compress; a list row is a large surface and scaling rows would make a scrolling list wobble.
- **Reduced Motion:** color changes `snap()`.

---

## 7. Responsive Layout Behavior (`Smallest Width × Display Ratio`)

| Profile | Behavior |
|---|---|
| `ExtraSmall` (`sw < 360dp`) | Same `16dp` padding; long headlines ellipsize, and trailing value text stays on one line. |
| `Compact` (`360–599dp`) | Full-width rows in a single column. |
| `Medium` / `Square` (`~1:1`) | Rows fill the pane of `AuraAdaptiveTwoPane` (list in the primary pane). |
| `UltraWide` (`> 21:9`) | Row heights stay fixed; the list scrolls in the short window. |
| `Expanded` (`>= 840dp`) | Rows are bounded by the pane or `maxContentWidth`, never stretched edge to edge on a tablet. |

---

## 8. Accessibility & Guardrails

- **Single node:** a clickable row merges its descendants, so TalkBack reads "overline, headline, supporting text, trailing state, button" once.
- **Selected:** `selected = true` sets `selected` semantics.
- **Touch target:** every row is at least `56dp` tall and full width.
- **Toggle rows:** follow `LIST-RULE-001` so the toggle state is announced on the row and there is one tap target.
- **Contrast:** `content.primary` / `content.secondary` keep `>= 4.5:1` on `background.primary`, `surface.default`, and `surface.floating`.

---

## 9. Platform Bindings

### 9.1 Android (Jetpack Compose)

- **Source:** [`AuraListItem.kt`](../../../design-system/src/main/kotlin/io/github/bluemarlins/aura/component/AuraListItem.kt)

<!-- API:ANDROID:BEGIN -->
```kotlin
@Composable
fun AuraListItem(
    headline: String,
    modifier: Modifier = Modifier,
    overline: String? = null,
    supportingText: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    selected: Boolean = false,
    showDivider: Boolean = false,
    supportingMaxLines: Int = 2,
)
```
<!-- API:ANDROID:END -->

### 9.2 iOS (SwiftUI Reference)

<!-- API:IOS:BEGIN -->
```swift
public struct AuraListItem<Leading: View, Trailing: View>: View {
    public init(
        headline: String,
        overline: String? = nil,
        supportingText: String? = nil,
        enabled: Bool = true,
        selected: Bool = false,
        showDivider: Bool = false,
        action: (() -> Void)? = nil,
        @ViewBuilder leading: () -> Leading,
        @ViewBuilder trailing: () -> Trailing
    )
}
```
<!-- API:IOS:END -->

### 9.3 Web (React / TypeScript Reference)

<!-- API:WEB:BEGIN -->
```ts
export interface AuraListItemProps {
  headline: string;
  overline?: string;
  supportingText?: string;
  leading?: React.ReactNode;
  trailing?: React.ReactNode;
  onClick?: () => void;
  enabled?: boolean;
  selected?: boolean;
  showDivider?: boolean;
  supportingMaxLines?: number;
}
```
<!-- API:WEB:END -->
