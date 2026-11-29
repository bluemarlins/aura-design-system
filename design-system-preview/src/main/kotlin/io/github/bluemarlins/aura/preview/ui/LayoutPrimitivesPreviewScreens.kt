package io.github.bluemarlins.aura.preview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.component.AuraAdaptiveGrid
import io.github.bluemarlins.aura.component.AuraAdaptiveTwoPane
import io.github.bluemarlins.aura.component.AuraCard
import io.github.bluemarlins.aura.component.AuraCardVariant
import io.github.bluemarlins.aura.component.AuraFab
import io.github.bluemarlins.aura.component.AuraIcon
import io.github.bluemarlins.aura.component.AuraIconButton
import io.github.bluemarlins.aura.component.AuraIconButtonVariant
import io.github.bluemarlins.aura.component.AuraListItem
import io.github.bluemarlins.aura.component.AuraScaffold
import io.github.bluemarlins.aura.component.AuraSlider
import io.github.bluemarlins.aura.component.AuraSwitch
import io.github.bluemarlins.aura.component.AuraText
import io.github.bluemarlins.aura.component.GlassSurface
import io.github.bluemarlins.aura.component.LiquidMetaballBridge
import io.github.bluemarlins.aura.component.LocalAuraContentColor
import io.github.bluemarlins.aura.foundation.theme.AuraMaterial
import io.github.bluemarlins.aura.foundation.theme.AuraTheme

// --- Layout: AuraScaffold slots, AuraAdaptiveTwoPane, AuraAdaptiveGrid -------------------------------

@Composable
fun LayoutPreviewScreen(onBack: () -> Unit) {
    val c = AuraTheme.colors
    val t = AuraTheme.typography
    val layout = AuraTheme.layout
    var showBottomBar by remember { mutableStateOf(true) }
    var showFab by remember { mutableStateOf(true) }
    var forceSinglePane by remember { mutableStateOf(false) }

    AuraScaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(c.surface.raised)
                    .padding(top = 28.dp, start = 4.dp, end = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AuraIconButton(onClick = onBack, variant = AuraIconButtonVariant.Ghost, contentDescription = "Back") {
                    AuraIcon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                }
                AuraText(text = "Layout · Scaffold & Adaptive", style = t.titleLarge)
            }
        },
        bottomBar = {
            if (showBottomBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(c.surface.raised)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    listOf(Icons.Filled.Home, Icons.Filled.Favorite, Icons.Filled.Settings).forEach { icon ->
                        AuraIconButton(onClick = {}, contentDescription = icon.name) {
                            AuraIcon(imageVector = icon, contentDescription = null)
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            if (showFab) {
                AuraFab(onClick = {}, contentDescription = "Add") {
                    AuraIcon(imageVector = Icons.Filled.Add, contentDescription = null)
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = layout.screenMarginHorizontal, vertical = layout.screenMarginVertical),
            verticalArrangement = Arrangement.spacedBy(layout.sectionSpacing),
        ) {
            PreviewSection(
                title = "AuraScaffold slots",
                caption = "innerPadding reports the measured topBar / bottomBar heights (SCF-001); the FAB sits 16dp above the bottom bar.",
            ) {
                AuraSwitch(checked = showBottomBar, onCheckedChange = { showBottomBar = it }, label = "bottomBar")
                AuraSwitch(checked = showFab, onCheckedChange = { showFab = it }, label = "floatingActionButton")
            }
            PreviewSection(
                title = "AuraAdaptiveTwoPane",
                caption = "Profile ${layout.primaryPaneFraction.times(100).toInt()}% primary pane · supportsTwoPane = ${layout.supportsTwoPane}.",
            ) {
                AuraSwitch(checked = forceSinglePane, onCheckedChange = { forceSinglePane = it }, label = "forceSinglePane (PAN-002)")
                AuraAdaptiveTwoPane(
                    forceSinglePane = forceSinglePane,
                    primaryPane = {
                        AuraCard(variant = AuraCardVariant.Filled, modifier = Modifier.fillMaxWidth()) {
                            AuraListItem(headline = "Holdings", supportingText = "Primary pane")
                            AuraListItem(headline = "Dividends")
                        }
                    },
                    secondaryPane = {
                        AuraCard(variant = AuraCardVariant.Outlined, modifier = Modifier.fillMaxWidth()) {
                            AuraText(text = "Detail pane", style = t.titleMedium)
                            AuraText(text = "Stacks below the primary pane on phones.", style = t.bodySmall, color = c.content.secondary)
                        }
                    },
                )
            }
            PreviewSection(title = "AuraAdaptiveGrid", caption = "${layout.gridColumns} columns from AuraTheme.layout.gridColumns, 3 columns override below.") {
                AuraAdaptiveGrid(items = (1..6).toList()) { index ->
                    AuraCard(variant = AuraCardVariant.Filled, modifier = Modifier.fillMaxWidth()) {
                        AuraText(text = "Tile $index", style = t.labelLarge)
                    }
                }
                AuraAdaptiveGrid(items = (1..6).toList(), columns = 3) { index ->
                    AuraCard(variant = AuraCardVariant.Outlined, modifier = Modifier.fillMaxWidth()) {
                        AuraText(text = "$index", style = t.labelLarge)
                    }
                }
            }
        }
    }
}

// --- Primitives: AuraText, AuraIcon, GlassSurface, LiquidMetaballBridge ------------------------------

@Composable
fun PrimitivesPreviewScreen(onBack: () -> Unit) {
    val c = AuraTheme.colors
    val t = AuraTheme.typography
    var mergeProgress by remember { mutableFloatStateOf(0.6f) }
    PreviewScreenScaffold(title = "Primitives", onBack = onBack) {
        PreviewSection(title = "AuraText", caption = "Inherits LocalAuraContentColor / LocalAuraTextStyle unless a color or style is passed.") {
            AuraText(text = "Display title", style = t.headlineMedium)
            AuraText(text = "Body text inherits content.primary.", style = t.bodyMedium)
            AuraText(text = "Secondary override", style = t.bodySmall, color = c.content.secondary)
            AuraText(text = "1,250,000 · tabular", style = t.monoMedium)
        }
        PreviewSection(title = "AuraIcon", caption = "Tint resolves: explicit tint > LocalAuraContentColor > content.primary.") {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                AuraIcon(imageVector = Icons.Filled.Favorite, contentDescription = "Default tint")
                CompositionLocalProvider(LocalAuraContentColor provides c.brand.primary) {
                    AuraIcon(imageVector = Icons.Filled.Favorite, contentDescription = "Inherited brand tint")
                }
                AuraIcon(imageVector = Icons.Filled.Favorite, contentDescription = "Explicit error tint", tint = c.status.error.solid)
                AuraIcon(imageVector = Icons.Filled.Favorite, contentDescription = "Large", modifier = Modifier.size(36.dp))
            }
        }
        PreviewSection(title = "GlassSurface", caption = "Solid / Glass / LiquidGlass over a gradient; Reduced Transparency and API < 31 fall back to Solid.") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(AuraTheme.shapes.large)
                    .background(Brush.linearGradient(listOf(c.brand.primary, c.status.warning.solid, c.status.success.solid))),
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(AuraMaterial.Solid, AuraMaterial.Glass, AuraMaterial.LiquidGlass).forEach { material ->
                        GlassSurface(
                            modifier = Modifier.size(width = 96.dp, height = 56.dp),
                            material = material,
                            cornerRadiusHint = 28.dp,
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                AuraText(text = material.name, style = t.labelMedium)
                            }
                        }
                    }
                }
            }
        }
        PreviewSection(title = "LiquidMetaballBridge", caption = "Liquid neck between two pills; mergeProgress is caller-driven (no internal timeline).") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(AuraTheme.shapes.large)
                    .background(Brush.horizontalGradient(listOf(c.status.info.solid, c.brand.primary))),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GlassSurface(modifier = Modifier.size(56.dp), material = AuraMaterial.LiquidGlass, shape = CircleShape, cornerRadiusHint = 28.dp) {}
                    LiquidMetaballBridge(
                        gapWidthDp = 16.dp,
                        heightDp = 40.dp,
                        material = AuraMaterial.LiquidGlass,
                        mergeProgress = mergeProgress,
                        modifier = Modifier.size(width = 16.dp, height = 40.dp),
                    )
                    GlassSurface(modifier = Modifier.size(56.dp), material = AuraMaterial.LiquidGlass, shape = CircleShape, cornerRadiusHint = 28.dp) {}
                }
            }
            AuraSlider(
                value = mergeProgress,
                onValueChange = { mergeProgress = it },
                label = "mergeProgress",
                valueLabel = "%.2f".format(mergeProgress),
            )
        }
    }
}
