package io.github.bluemarlins.aura.preview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WineBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.component.AuraBottomSheet
import io.github.bluemarlins.aura.component.AuraButton
import io.github.bluemarlins.aura.component.AuraButtonSize
import io.github.bluemarlins.aura.component.AuraButtonVariant
import io.github.bluemarlins.aura.component.AuraCheckbox
import io.github.bluemarlins.aura.component.AuraDropdownMenu
import io.github.bluemarlins.aura.component.AuraFloatingActionBar
import io.github.bluemarlins.aura.component.AuraFloatingActionBarDefaults
import io.github.bluemarlins.aura.component.AuraIcon
import io.github.bluemarlins.aura.component.AuraIconButton
import io.github.bluemarlins.aura.component.AuraIconButtonVariant
import io.github.bluemarlins.aura.component.AuraListItem
import io.github.bluemarlins.aura.component.AuraMenuItem
import io.github.bluemarlins.aura.component.AuraMenuSection
import io.github.bluemarlins.aura.component.AuraSegmentedButton
import io.github.bluemarlins.aura.component.AuraSegmentedSize
import io.github.bluemarlins.aura.component.AuraSkeleton
import io.github.bluemarlins.aura.component.AuraSkeletonText
import io.github.bluemarlins.aura.component.AuraStandardBottomSheet
import io.github.bluemarlins.aura.component.AuraSwitch
import io.github.bluemarlins.aura.component.AuraText
import io.github.bluemarlins.aura.component.AuraTopAppBar
import io.github.bluemarlins.aura.component.AuraTopAppBarScrollBehavior
import io.github.bluemarlins.aura.component.AuraTopAppBarSurface
import io.github.bluemarlins.aura.component.FloatingGlassScaffold
import io.github.bluemarlins.aura.foundation.theme.AuraMaterial
import io.github.bluemarlins.aura.foundation.theme.AuraTheme

private val MaterialOptions = listOf(AuraMaterial.Solid, AuraMaterial.Glass, AuraMaterial.LiquidGlass)

@Composable
private fun MaterialPicker(selected: AuraMaterial, onSelect: (AuraMaterial) -> Unit) {
    AuraSegmentedButton(
        options = MaterialOptions.map { it.name },
        selectedIndex = MaterialOptions.indexOf(selected),
        onOptionSelected = { onSelect(MaterialOptions[it]) },
        size = AuraSegmentedSize.Small,
    )
}

/** Colorful backdrop so Glass / LiquidGlass specimens have something to blur. */
@Composable
private fun GradientBackdropRows(count: Int = 14) {
    val c = AuraTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) { index ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(AuraTheme.shapes.large)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                if (index % 2 == 0) c.brand.primary else c.status.success.solid,
                                if (index % 3 == 0) c.status.warning.solid else c.status.info.solid,
                            ),
                        ),
                    ),
            )
        }
    }
}

// --- AuraListItem ----------------------------------------------------------------------------------

@Composable
fun ListItemPreviewScreen(onBack: () -> Unit) {
    var notifications by remember { mutableStateOf(true) }
    var autoSync by remember { mutableStateOf(false) }
    var selectedAccount by remember { mutableIntStateOf(0) }
    PreviewScreenScaffold(title = "AuraListItem", onBack = onBack) {
        PreviewSection(title = "Line counts", caption = "One-line 56dp · two-line 72dp · three-line 88dp (LIST-RULE-002).") {
            Column {
                AuraListItem(headline = "Account settings", onClick = {}, showDivider = true)
                AuraListItem(headline = "Dividend", supportingText = "Paid on Nov 15 · ₩12,400", onClick = {}, showDivider = true)
                AuraListItem(
                    overline = "CELLAR",
                    headline = "Château Margaux 2015",
                    supportingText = "Bordeaux · 2 bottles · drink 2026–2040",
                    onClick = {},
                )
            }
        }
        PreviewSection(title = "Leading & trailing slots", caption = "24dp icon or 40dp avatar · trailing value, chevron, or icon.") {
            Column {
                AuraListItem(
                    headline = "Checking account",
                    supportingText = "•••• 4821",
                    leading = { AuraIcon(imageVector = Icons.Filled.AccountBalance, contentDescription = null) },
                    trailing = { AuraText(text = "₩1,240,000", style = AuraTheme.typography.monoMedium) },
                    onClick = {},
                    showDivider = true,
                )
                AuraListItem(
                    headline = "Tasting notes",
                    leading = {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AuraTheme.colors.brand.subtle),
                            contentAlignment = Alignment.Center,
                        ) {
                            AuraIcon(imageVector = Icons.Filled.WineBar, contentDescription = null, tint = AuraTheme.colors.brand.onSubtle)
                        }
                    },
                    trailing = { AuraIcon(imageVector = Icons.Filled.ChevronRight, contentDescription = null) },
                    onClick = {},
                )
            }
        }
        PreviewSection(title = "Toggle rows (LIST-RULE-001)", caption = "The row is the tap target; the switch is display-only and still announces its state.") {
            Column {
                AuraListItem(
                    headline = "Notifications",
                    supportingText = "Dividend and price alerts",
                    leading = { AuraIcon(imageVector = Icons.Filled.Notifications, contentDescription = null) },
                    trailing = { AuraSwitch(checked = notifications, onCheckedChange = null) },
                    onClick = { notifications = !notifications },
                    showDivider = true,
                )
                AuraListItem(
                    headline = "Auto sync",
                    trailing = { AuraCheckbox(checked = autoSync, onCheckedChange = null) },
                    onClick = { autoSync = !autoSync },
                )
            }
        }
        PreviewSection(title = "Selected & disabled") {
            Column {
                listOf("Main portfolio", "Pension").forEachIndexed { index, name ->
                    AuraListItem(
                        headline = name,
                        selected = selectedAccount == index,
                        onClick = { selectedAccount = index },
                    )
                }
                AuraListItem(headline = "Archived (disabled)", supportingText = "Read only", enabled = false, onClick = {})
                AuraListItem(headline = "Passive row (no onClick)", supportingText = "No state layers")
            }
        }
    }
}

// --- AuraSkeleton ----------------------------------------------------------------------------------

@Composable
fun SkeletonPreviewScreen(onBack: () -> Unit) {
    var loaded by remember { mutableStateOf(false) }
    PreviewScreenScaffold(title = "AuraSkeleton", onBack = onBack) {
        PreviewSection(title = "Block & text", caption = "Pulses between surface.sunken and surface.raised; static under Reduced Motion.") {
            AuraSkeleton(modifier = Modifier.fillMaxWidth().height(120.dp), shape = AuraTheme.shapes.extraLarge, contentDescription = "Loading chart")
            AuraSkeletonText(lines = 3, contentDescription = "Loading summary")
            AuraSkeletonText(lines = 1, lineHeight = 20.dp)
        }
        PreviewSection(title = "Loading → content", caption = "Keep the skeleton's shape equal to the content it replaces.") {
            AuraSwitch(checked = loaded, onCheckedChange = { loaded = it }, label = "Data loaded")
            if (loaded) {
                AuraListItem(headline = "Château Margaux 2015", supportingText = "Bordeaux · 2 bottles")
                AuraListItem(headline = "Lagavulin 16", supportingText = "Islay · 1 bottle")
            } else {
                repeat(2) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        AuraSkeletonText(lines = 2, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// --- AuraDropdownMenu ------------------------------------------------------------------------------

@Composable
fun DropdownMenuPreviewScreen(onBack: () -> Unit) {
    var material by remember { mutableStateOf(AuraMaterial.Glass) }
    var expanded by remember { mutableStateOf(false) }
    var sortIndex by remember { mutableIntStateOf(0) }
    val sortOptions = listOf("Newest", "Rating", "Price")
    val sections = listOf(
        AuraMenuSection(
            title = "Sort by",
            items = sortOptions.mapIndexed { i, label -> AuraMenuItem(id = "sort-$i", label = label, selected = i == sortIndex) },
        ),
        AuraMenuSection(
            items = listOf(
                AuraMenuItem(id = "export", label = "Export CSV"),
                AuraMenuItem(id = "archive", label = "Archived (disabled)", enabled = false),
            ),
        ),
    )
    FloatingGlassScaffold(
        hasBottomIsland = false,
        topBar = {
            AuraTopAppBar(
                title = "AuraDropdownMenu",
                surface = AuraTopAppBarSurface.TranslucentGlass,
                navigationIcon = {
                    AuraIconButton(onClick = onBack, contentDescription = "Back") {
                        AuraIcon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    Box {
                        AuraIconButton(onClick = { expanded = true }, contentDescription = "Sort and options") {
                            AuraIcon(imageVector = Icons.Filled.MoreVert, contentDescription = null)
                        }
                        AuraDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            sections = sections,
                            onItemClick = { item ->
                                if (item.id.startsWith("sort-")) sortIndex = item.id.removePrefix("sort-").toInt()
                            },
                            material = material,
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = AuraTheme.layout.screenMarginHorizontal),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PreviewSection(
                title = "Overlay host (real glass)",
                caption = "Inside FloatingGlassScaffold the menu renders in the scaffold's same-window overlay and samples the live backdrop. Opens over the trigger, end-aligned; items are 48dp tall.",
            ) {
                MaterialPicker(selected = material, onSelect = { material = it })
                AuraText(text = "Sorted by ${sortOptions[sortIndex]}", style = AuraTheme.typography.bodyMedium)
            }
            GradientBackdropRows()
        }
    }
}

// --- AuraBottomSheet -------------------------------------------------------------------------------

@Composable
fun BottomSheetPreviewScreen(onBack: () -> Unit) {
    var material by remember { mutableStateOf(AuraMaterial.Solid) }
    var showSheet by remember { mutableStateOf(false) }
    var showTallSheet by remember { mutableStateOf(false) }
    var showGlassSheet by remember { mutableStateOf(false) }
    FloatingGlassScaffold(
        hasBottomIsland = false,
        topBar = {
            AuraTopAppBar(
                title = "AuraBottomSheet",
                surface = AuraTopAppBarSurface.TranslucentGlass,
                navigationIcon = {
                    AuraIconButton(onClick = onBack, contentDescription = "Back") {
                        AuraIcon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = AuraTheme.layout.screenMarginHorizontal),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                PreviewSection(title = "Modal sheet", caption = "Drag down, tap the scrim, or press Back to dismiss (SHEET-RULE-003).") {
                    MaterialPicker(selected = material, onSelect = { material = it })
                    AuraButton(text = "Open quick log", onClick = { showSheet = true }, fullWidth = true)
                    AuraButton(
                        text = "Open long picker (half detent)",
                        onClick = { showTallSheet = true },
                        variant = AuraButtonVariant.Secondary,
                        fullWidth = true,
                    )
                    AuraButton(
                        text = "Open with selected material over backdrop",
                        onClick = { showGlassSheet = true },
                        variant = AuraButtonVariant.Outline,
                        fullWidth = true,
                    )
                }
                GradientBackdropRows(count = 8)
                Spacer(modifier = Modifier.height(240.dp))
            }
            AuraStandardBottomSheet(
                modifier = Modifier.align(Alignment.BottomCenter),
                material = material,
            ) {
                AuraListItem(headline = "Standard sheet", supportingText = "Docked in the layout · no scrim, no drag")
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
        // Inside the scaffold: the modal sheets open in its same-window overlay host (real glass).
        AuraBottomSheet(visible = showSheet, onDismissRequest = { showSheet = false }, material = material) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AuraText(text = "Quick log", style = AuraTheme.typography.titleLarge)
                AuraText(text = "Log a tasting without leaving the cellar list.", style = AuraTheme.typography.bodyMedium, color = AuraTheme.colors.content.secondary)
                AuraButton(text = "Save", onClick = { showSheet = false }, size = AuraButtonSize.Large, fullWidth = true)
            }
        }
        AuraBottomSheet(
            visible = showTallSheet,
            onDismissRequest = { showTallSheet = false },
            material = material,
            skipPartiallyExpanded = false,
        ) {
            AuraText(
                text = "Accounts",
                style = AuraTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            repeat(18) { index ->
                AuraListItem(
                    headline = "Account ${index + 1}",
                    supportingText = "•••• ${1000 + index * 37}",
                    leading = { AuraIcon(imageVector = Icons.Filled.Tune, contentDescription = null) },
                    onClick = { showTallSheet = false },
                )
            }
        }
        AuraBottomSheet(visible = showGlassSheet, onDismissRequest = { showGlassSheet = false }, material = material) {
            AuraListItem(headline = "Share", onClick = { showGlassSheet = false })
            AuraListItem(headline = "Duplicate", onClick = { showGlassSheet = false })
            AuraListItem(headline = "Move to archive", onClick = { showGlassSheet = false })
        }
    }
}

// --- AuraFloatingActionBar -------------------------------------------------------------------------

@Composable
fun FloatingActionBarPreviewScreen(onBack: () -> Unit) {
    var material by remember { mutableStateOf(AuraMaterial.Glass) }
    var visible by remember { mutableStateOf(true) }
    var showSupporting by remember { mutableStateOf(true) }
    var canSave by remember { mutableStateOf(false) }
    val barHeight = AuraFloatingActionBarDefaults.Height +
        if (showSupporting) AuraFloatingActionBarDefaults.SupportingTextHeight else 0.dp
    FloatingGlassScaffold(
        bottomIslandHeight = barHeight,
        topBar = {
            AuraTopAppBar(
                title = "AuraFloatingActionBar",
                surface = AuraTopAppBarSurface.TranslucentGlass,
                scrollBehavior = AuraTopAppBarScrollBehavior.Pinned,
                navigationIcon = {
                    AuraIconButton(onClick = onBack, variant = AuraIconButtonVariant.Ghost, contentDescription = "Back") {
                        AuraIcon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
        bottomBar = {
            AuraFloatingActionBar(
                visible = visible,
                material = material,
                supportingText = if (showSupporting && !canSave) "Add a name and a rating to save" else null,
            ) {
                AuraButton(text = "Cancel", onClick = {}, variant = AuraButtonVariant.Ghost, size = AuraButtonSize.Large)
                AuraButton(
                    text = "Save",
                    onClick = {},
                    enabled = canSave,
                    size = AuraButtonSize.Large,
                    fullWidth = true,
                    modifier = Modifier.weight(1f),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = AuraTheme.layout.screenMarginHorizontal),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PreviewSection(title = "Dock controls", caption = "Rides above the navigation bar and IME; slides away when visible = false.") {
                MaterialPicker(selected = material, onSelect = { material = it })
                AuraSwitch(checked = visible, onCheckedChange = { visible = it }, label = "Visible")
                AuraSwitch(checked = showSupporting, onCheckedChange = { showSupporting = it }, label = "Supporting text when Save is disabled")
                AuraSwitch(checked = canSave, onCheckedChange = { canSave = it }, label = "Form is valid (enable Save)")
            }
            GradientBackdropRows()
        }
    }
}
