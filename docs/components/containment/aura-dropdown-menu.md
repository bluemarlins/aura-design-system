---
id: "aura.component.dropdown-menu"
name: "AuraDropdownMenu"
category: "containment"
status: "ready"
version: "2.2.2"
layer: "spatial"
material_allowed: ["Solid", "Glass", "LiquidGlass"]
motion_track: "Expressive"
platforms:
  android: "io.github.bluemarlins.aura.component.AuraDropdownMenu"
  ios: "AuraDS.AuraDropdownMenu (planned)"
  web: "@aura-ds/react.AuraDropdownMenu (planned)"
tokens:
  - "colors.surface.floating"
  - "colors.border.subtle"
  - "colors.content.primary"
  - "colors.content.secondary"
  - "colors.content.disabled"
  - "colors.brand.primary"
  - "colors.interaction.selectedContainer"
  - "elevation.level3"
  - "typography.bodyMedium"
  - "typography.labelSmall"
  - "motion.spatialSpring"
  - "motion.enterSpec"
---

# AuraDropdownMenu

> Anchored overflow and filter menu that opens from a trigger (usually an `AuraIconButton` in a top app bar), with optional titled sections and single-choice check marks.

---

## 1. Intent & Usage Principles

### Problem

Overflow actions and filter/sort options need to be reachable from a single trigger without taking permanent space on the screen.

### When to Use

- Filtering or sorting a long list from the top app bar so the controls stay reachable while the list scrolls (e.g. type, status, and sort order of a drink journal).
- Grouping secondary screen commands that do not deserve their own button (overflow `More`).
- Offering a short single-choice list tied to one trigger, where a full sheet or screen would be heavier than the choice.

### When NOT to Use & Alternatives

- **Form values the user commits with a Save button:** Use `AuraRadio`, `AuraSegmentedButton`, or a picker inside the form.
- **Two to five always-visible options that change the view immediately:** Use `AuraSegmentedButton` or `AuraChipButton` (`BTN-RULE-007`).
- **Long, searchable, or multi-step choices:** Use a dedicated screen or a future `AuraBottomSheet`.
- **Destructive confirmation:** Use `AuraDialog(Destructive)`.

### Context Rules

- **`MENU-001` (Section per decision):** Put each independent decision in its own `AuraMenuSection` with a short `title`. Items inside one section are mutually exclusive; mark exactly one `selected = true` per filter section.
- **`MENU-002` (Show the result outside the menu):** When a filter is active, reflect it outside the menu (e.g. the top app bar `expandedSubtitle` or a `Dot` badge on the trigger) so the current state is visible without opening the menu.
- **`MENU-003` (Short labels):** Keep labels to one line. The menu is `180–236dp` wide and truncates with an ellipsis.

### Do / Don't

| Do | Don't |
|---|---|
| Use sections "Type", "Status", "Sort" with one selected item each. | Mix unrelated commands and filter options in one unlabeled list. |
| Anchor the menu to the trigger by placing it in the trigger's parent `Box`. | Position the menu with hard-coded screen offsets. |
| Close the menu after a choice (`dismissOnItemClick = true`) for single-choice filters. | Leave the menu open after every tap so the user cannot see the list change. |

---

## 2. Anatomy & Canonical Part IDs

```text
                                   [ ⚙ ]   <- trigger (AuraIconButton)
                  ╭──────────────────────╮
                  │ Type                 │  <- section title (labelMedium, content.secondary)
                  │  All               ✓ │  <- selected item (brand.primary + check, selectedContainer)
                  │  Wine                │
                  │ ──────────────────── │  <- AuraDivider between sections
                  │ Sort                 │
                  │  Highest rated       │
                  ╰──────────────────────╯
```

| Part ID | Responsibility | Required | Semantics Owner |
|---|---|---|---|
| `root` | `GlassSurface` (`Solid` / `Glass` / `LiquidGlass`), `18dp` corner radius, `elevation.level3`, `6dp` vertical padding, scrolls when taller than the window. | Yes | Focusable overlay / popup (back / outside tap dismiss) |
| `sectionTitle` | Optional heading per section (`labelSmall`). | No | `heading()` |
| `item` | `>= 48dp` tall row (`bodyMedium`): label + trailing `16dp` check mark + subtle highlight when selected. | Yes | `Role.Button` |
| `divider` | `AuraDivider` between sections. | Conditional | Decorative |

---

## 3. Variant, Size & Material Matrix

- **Variant / Size:** Single compact iOS-proportioned variant (`180–236dp` width, `18dp` outer / `12dp` concentric inner radius, `48dp` min item height); content is shaped by `sections` (`AuraMenuSection` with optional `title`) and `items` (`AuraMenuItem` with `selected` / `enabled`).
### Quick Spec

<!-- QUICK-SPEC:BEGIN -->
```yaml
sizes:
  Default:
    root.minWidth: 180
    item.minHeight: 48
    sectionTitle.fontSize: 11
```
<!-- QUICK-SPEC:END -->

- **Material:** Supports `Solid`, `Glass`, and `LiquidGlass` via `material: AuraMaterial = AuraTheme.material`, resolved through `AuraTheme.effectiveMaterial(...)`. Inside `FloatingGlassScaffold`, the menu renders in the scaffold's Layer 3 same-window overlay so `GlassSurface` samples the live Layer 0 backdrop; outside `FloatingGlassScaffold`, it falls back to a `Popup`.

---

## 4. State Precedence & Behavior

`Hidden` (`!expanded`) > `Disabled` item > `Pressed` (`fluidPressScale`) > `Selected` > `Rest`.

---

## 5. Semantic Token Bindings

| Element | State | Light / Dark Semantic Token |
|---|---|---|
| Surface | All | `surface.floating` + `border.subtle`, `elevation.level3` shadow |
| Section title | All | `content.secondary` (`typography.labelSmall`) |
| Item label | Rest | `content.primary` (`typography.bodyMedium`) |
| Item label + check | Selected (`Solid`) | `brand.primary` on `interaction.selectedContainer` at `55%` |
| Item label + check | Selected (`Glass` / `LiquidGlass`) | `brand.primary` on a `brand.primary` wash (`10%` Light / `16%` Dark) so the backdrop stays visible |
| Item label | Disabled | `content.disabled` |

---

## 6. Interaction Motion Contract

Uses the `Expressive` track like other `spatial` surfaces:

1. **Entrance:** scales `0.92 -> 1.0` from the anchor's top-end corner (covering the trigger) via `AuraTheme.motion.spatialSpring()`, fades in via `AuraTheme.motion.enterSpec()`, and ramps shadow depth (`elevationAlphaMultiplier`) continuously with `CompositingStrategy.ModulateAlpha` so the shadow never clips or pops in.
2. **Exit:** scales back to `0.92` via `AuraTheme.motion.exitSpec()` while fading out on `exitSpec()`, from the same corner it opened from; the menu stays composed until the exit finishes.
3. **Transform origin:** top-end of the trigger, or bottom-end when the menu flips above it; start-side instead of end-side in RTL. Both the scaffold overlay and the `Popup` fallback use the same origin.
4. **Item press:** `fluidPressScale(pressedScale = 0.97f)`.
5. **Reduced Motion:** scale snaps and Show / Hide become an opacity-only `motion.reducedFadeSpec()` crossfade (`MOT-RULE-007`).

---

## 7. Responsive Layout Behavior (`Smallest Width × Display Ratio`)

| Width / Display Profile | Placement |
|---|---|
| `ExtraSmall` (`< 360dp`) | Same `180–236dp` width; clamped `12dp` inside the window edges. |
| `Compact` (`360–599dp`) | Opens over the trigger, aligned to its top-end corner (covering it); flips upward, aligned to the trigger's bottom-end, when there is no room below. |
| `Square` (foldable) | Same anchoring; never centred across the hinge because it follows the trigger. |
| `UltraWide` (short landscape) | Flips above or clamps to the window height and scrolls its content. |
| `Expanded` (`>= 840dp`) | Stays compact next to the trigger; never stretches with the window. |

---

## 8. Accessibility & Guardrails

- Inside `FloatingGlassScaffold` it opens in the scaffold's same-window overlay; elsewhere in a focusable `Popup`. In both, Back and taps outside call `onDismissRequest`.
- Each item is a `Role.Button` with `>= 48dp` height and exposes `selected` so screen readers announce the current choice in a section.
- Section titles are headings (`semantics { heading() }`).
- **Reduced Transparency & Contrast:** on `Glass` / `LiquidGlass`, item and title text keep `>= 4.5:1` contrast over the frosted tint, and `GlassSurface` falls back to the opaque `Solid` surface (`surface.floating` + `border.subtle`) under Reduced Transparency, Battery Saver, high-contrast text, or API 26–30.

---

## 9. Platform Bindings

### 9.1 Android (Jetpack Compose)

- **Source:** [`AuraDropdownMenu.kt`](../../../design-system/src/main/kotlin/io/github/bluemarlins/aura/component/AuraDropdownMenu.kt)

<!-- API:ANDROID:BEGIN -->
```kotlin
data class AuraMenuItem(
    val id: String,
    val label: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

data class AuraMenuSection(
    val title: String? = null,
    val items: List<AuraMenuItem>,
)

@Composable
fun AuraDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    sections: List<AuraMenuSection>,
    onItemClick: (AuraMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    dismissOnItemClick: Boolean = true,
    material: AuraMaterial = AuraTheme.material,
)
```
<!-- API:ANDROID:END -->

### 9.2 iOS (SwiftUI Reference)

<!-- API:IOS:BEGIN -->
```swift
public struct AuraMenuItem: Identifiable, Sendable {
    public let id: String
    public let label: String
    public var selected: Bool = false
    public var enabled: Bool = true
}

public struct AuraMenuSection: Sendable {
    public var title: String? = nil
    public let items: [AuraMenuItem]
}

public struct AuraDropdownMenu: View {
    public init(
        expanded: Binding<Bool>,
        sections: [AuraMenuSection],
        onItemClick: @escaping (AuraMenuItem) -> Void,
        dismissOnItemClick: Bool = true
    )
}
```
<!-- API:IOS:END -->

### 9.3 Web (React / TypeScript Reference)

<!-- API:WEB:BEGIN -->
```ts
export interface AuraMenuItem {
  id: string;
  label: string;
  selected?: boolean;
  enabled?: boolean;
}

export interface AuraMenuSection {
  title?: string;
  items: AuraMenuItem[];
}

export interface AuraDropdownMenuProps {
  expanded: boolean;
  onDismissRequest: () => void;
  sections: AuraMenuSection[];
  onItemClick: (item: AuraMenuItem) => void;
  dismissOnItemClick?: boolean;
}
```
<!-- API:WEB:END -->
