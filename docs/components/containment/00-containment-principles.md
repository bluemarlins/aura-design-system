# 00 · Containment & Surface Principles

## 1. Purpose

Defines the **Containment Component Taxonomy** and the **Surface Separation Principles** governing how Aura groups related information, establishes visual hierarchy without clutter, and adapts content density across its four flagship applications:

- **My Planner:** Daily timeline blocks, checklist cards, and calm paper-like reflection sheets
- **My Finance:** Portfolio summary cards, holdings rows, and modal confirmation dialogs
- **My Drink Diary:** Bottle tasting note cards, sensory radar containers, and cellar filter sheets
- **Home Launcher:** Translucent `Glass` widget cards floating over custom wallpapers

---

## 2. Containment Component Taxonomy

| Component | Role | Representative Usage Across Target Apps |
|---|---|---|
| `AuraCard` | Grouped surface container (`Elevated`, `Filled`, `Outlined`, `Glass`) with optional interactive click | Holdings summary (**Finance**), Tasting log entry (**Drink Diary**), Agenda block (**Planner**), Glass widget (**Launcher**) |
| [`AuraListItem`](aura-list-item.md) | Structured one-, two-, or three-line row inside lists, cards, or sheets | Transaction rows (**Finance**), Preference toggles (**Settings**) |
| [`AuraBottomSheet`](aura-bottom-sheet.md) | Modal sheet over a scrim (`AuraBottomSheet`) or docked panel (`AuraStandardBottomSheet`) | Quick log entry (**Drink Diary**), Account filter sheet (**Finance**) |
| [`AuraDialog`](aura-dialog.md) | High-priority modal decision / alert container |
| [`AuraDropdownMenu`](aura-dropdown-menu.md) | Anchored overflow / filter menu with sections and single-choice checks | Sort menu (**Finance**), cellar filter (**Drink Diary**) | Destructive delete confirmation, Quick edit form |
| `AuraDivider` | Subtle `1dp` hairline separator (`border.subtle`, `default`, `strong`) | Section breaks inside dense cards, detail views, or lists |

---

## 3. Core Containment Rules

- **`CNT-RULE-001` (Tonal & Border Restraint Over Drop-Shadow Soup):** Aura prioritizes clean semantic surface stepping (`surface.default`, `surface.raised`, `surface.sunken`, `surface.floating`) paired with `1dp` semantic borders (`border.subtle`, `border.default`) over heavy blurry shadows that dirty light themes and vanish in dark themes. When elevation is applied (`Elevated`/`Glass` card, modal `AuraDialog`), read exclusively from `AuraTheme.elevation` (`VIS-RULE-005`).
- **`CNT-RULE-002` (No Nested Interactive Card Traps):** Avoid nesting clickable `AuraCard` elements inside another clickable `AuraCard`. When an internal action (e.g., an `AuraIconButton` bookmark) lives inside a clickable card, ensure independent hit bounds (`>= 48dp`) or use a passive card with explicit action buttons.
- **`CNT-RULE-003` (Surface Contrast Pairing & `VIS-RULE-001` Exception):**
  - Place `Outlined` (`surface.default` + `border.default`) or `Elevated` (`surface.raised`, `AuraElevation.level2`) cards on `background.primary`.
  - Use `Filled` (`surface.sunken`) cards on `surface.default` sheets or secondary callout blocks where softer grouping is desired.
  - Reserve `Glass` (`surface.floating`, `AuraElevation.level1`) exclusively for **Home Launcher** wallpaper-backed widgets (the scoped `AuraCardVariant.Glass` exception to `VIS-RULE-001`)—never inside scrollable inline lists or workspace forms.
- **`CNT-RULE-004` (Flat Canvas Protection for Writing):** Do not trap long-form `Paperless` diary writing (`My Planner`) inside small padded boxes; reserve cards for discrete summarized records and grouped controls.
- **`CNT-RULE-005` (Sheet Governance — `AuraBottomSheet`):** `AuraBottomSheet` belongs to the `spatial` layer (`AuraElevation.level4`, `24dp` / `scrimAlpha = 0.56f`), supports `Solid` and `Glass` (falling back to `Solid` under Reduced Transparency while maintaining `>= 4.5:1` contrast), and defaults to `Expressive` spatial entry/exit with interruptible gesture-driven drag continuity (`MOT-RULE-004`).
