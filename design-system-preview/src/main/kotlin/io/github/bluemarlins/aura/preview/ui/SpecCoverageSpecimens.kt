package io.github.bluemarlins.aura.preview.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.component.AuraBadge
import io.github.bluemarlins.aura.component.AuraBadgeSize
import io.github.bluemarlins.aura.component.AuraBadgeVariant
import io.github.bluemarlins.aura.component.AuraButton
import io.github.bluemarlins.aura.component.AuraButtonSize
import io.github.bluemarlins.aura.component.AuraButtonVariant
import io.github.bluemarlins.aura.component.AuraChipButton
import io.github.bluemarlins.aura.component.AuraChipSize
import io.github.bluemarlins.aura.component.AuraDialog
import io.github.bluemarlins.aura.component.AuraDivider
import io.github.bluemarlins.aura.component.AuraDividerTone
import io.github.bluemarlins.aura.component.AuraIcon
import io.github.bluemarlins.aura.component.AuraIconButton
import io.github.bluemarlins.aura.component.AuraNumberField
import io.github.bluemarlins.aura.component.AuraRatingBar
import io.github.bluemarlins.aura.component.AuraRatingBarSize
import io.github.bluemarlins.aura.component.AuraSegmentedButton
import io.github.bluemarlins.aura.component.AuraSlider
import io.github.bluemarlins.aura.component.AuraSnackbarDuration
import io.github.bluemarlins.aura.component.AuraSnackbarHostState
import io.github.bluemarlins.aura.component.AuraSwitch
import io.github.bluemarlins.aura.component.AuraText
import io.github.bluemarlins.aura.component.AuraTextField
import io.github.bluemarlins.aura.component.AuraTextFieldVariant
import io.github.bluemarlins.aura.component.AuraTopAppBar
import io.github.bluemarlins.aura.component.AuraTopAppBarScrollBehavior
import io.github.bluemarlins.aura.component.AuraTopAppBarStyle
import io.github.bluemarlins.aura.component.AuraTopAppBarSurface
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import kotlinx.coroutines.launch

// Specimens for spec'd variants and states that the per-component screens did not show yet.

@Composable
internal fun SegmentedNoSelectionSpecimen() {
    var answer by remember { mutableIntStateOf(-1) }
    PreviewSection(title = "No selection yet (§4)", caption = "selectedIndex outside options.indices hides the thumb until the user picks one.") {
        AuraSegmentedButton(
            options = listOf("Dry", "Off-dry", "Sweet"),
            selectedIndex = answer,
            onOptionSelected = { answer = it },
        )
        AuraButton(text = "Reset", onClick = { answer = -1 }, variant = AuraButtonVariant.Ghost, size = AuraButtonSize.Small)
    }
}

@Composable
internal fun TextFieldIconSpecimen() {
    var query by remember { mutableStateOf("Margaux") }
    var email by remember { mutableStateOf("") }
    PreviewSection(title = "Leading & trailing icons", caption = "Icons inherit content.secondary (disabled: content.disabled).") {
        AuraTextField(
            value = email,
            onValueChange = { email = it },
            label = "Email",
            placeholder = "name@example.com",
            leadingIcon = { AuraIcon(imageVector = Icons.Filled.Email, contentDescription = null) },
        )
        AuraTextField(
            value = query,
            onValueChange = { query = it },
            label = "Bottle",
            variant = AuraTextFieldVariant.Filled,
            leadingIcon = { AuraIcon(imageVector = Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                AuraIconButton(onClick = { query = "" }, contentDescription = "Clear") {
                    AuraIcon(imageVector = Icons.Filled.Clear, contentDescription = null)
                }
            },
        )
        AuraTextField(
            value = "42",
            onValueChange = {},
            label = "Read-only with error (ReadOnly ≻ Error)",
            errorText = "Shown, but tints stay neutral",
            readOnly = true,
        )
    }
}

@Composable
internal fun NumberFieldReadOnlySpecimen() {
    PreviewSection(title = "Read-only & bounds", caption = "ReadOnly keeps the value legible; bound-reached steppers keep surface.sunken and dim the glyph.") {
        AuraNumberField(value = "1,250,000", onValueChange = {}, label = "Settled amount", prefixText = "₩", readOnly = true)
        var quantity by remember { mutableStateOf("1") }
        AuraNumberField(
            value = quantity,
            onValueChange = { quantity = it },
            label = "Bottles (1–3)",
            showSteppers = true,
            minValue = 1.0,
            maxValue = 3.0,
            allowDecimals = false,
            decreaseContentDescription = "한 병 줄이기",
            increaseContentDescription = "한 병 늘리기",
        )
    }
}

@Composable
internal fun RatingVariantsSpecimen() {
    var tenScale by remember { mutableFloatStateOf(7f) }
    PreviewSection(title = "maxStars & value text", caption = "Any star count; showValueText = false drops the readout pill.") {
        AuraRatingBar(rating = tenScale, onRatingChange = { tenScale = it }, maxStars = 10, size = AuraRatingBarSize.Small, allowHalfRating = false)
        AuraRatingBar(rating = 3.5f, onRatingChange = null, showValueText = false)
    }
}

@Composable
internal fun BadgeCoverageSpecimen() {
    PreviewSection(title = "Sizes, overflow & empty", caption = "Medium count · maxCount overflow · an empty badge renders as a Dot.") {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            AuraBadge(count = 7, size = AuraBadgeSize.Medium, contentDescription = "7 unread")
            AuraBadge(count = 142, size = AuraBadgeSize.Medium, variant = AuraBadgeVariant.Error, contentDescription = "142 alerts")
            AuraBadge(count = 12, maxCount = 9, size = AuraBadgeSize.Small, variant = AuraBadgeVariant.Info)
            AuraBadge(variant = AuraBadgeVariant.Success)
            AuraText(text = "← empty", style = AuraTheme.typography.bodySmall, color = AuraTheme.colors.content.secondary)
        }
    }
}

@Composable
internal fun DialogStatesSpecimen() {
    var mode by remember { mutableIntStateOf(-1) }
    var agreed by remember { mutableStateOf(false) }
    PreviewSection(title = "Dialog states", caption = "confirmEnabled = false · no dismiss button · content slot.") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuraButton(text = "Gated confirm", onClick = { agreed = false; mode = 0 }, size = AuraButtonSize.Small, variant = AuraButtonVariant.Outline)
            AuraButton(text = "Single action", onClick = { mode = 1 }, size = AuraButtonSize.Small, variant = AuraButtonVariant.Outline)
        }
    }
    AuraDialog(
        visible = mode == 0,
        title = "Enable price alerts?",
        message = "Alerts use your notification settings.",
        confirmText = "Enable",
        confirmEnabled = agreed,
        onConfirm = { mode = -1 },
        onDismissRequest = { mode = -1 },
        content = {
            AuraSwitch(checked = agreed, onCheckedChange = { agreed = it }, label = "I understand alerts may be delayed")
        },
    )
    AuraDialog(
        visible = mode == 1,
        title = "Backup complete",
        message = "Your cellar is saved to the cloud.",
        confirmText = "OK",
        dismissText = null,
        onConfirm = { mode = -1 },
        onDismissRequest = { mode = -1 },
    )
}

@Composable
internal fun DividerThicknessSpecimen() {
    PreviewSection(title = "Custom thickness", caption = "thickness overrides the 1dp hairline for structural breaks.") {
        AuraDivider(tone = AuraDividerTone.Default, thickness = 2.dp)
        AuraDivider(tone = AuraDividerTone.Strong, thickness = 4.dp, startIndent = 16.dp)
    }
}

@Composable
internal fun SnackbarCoverageSpecimen(hostState: AuraSnackbarHostState) {
    val scope = rememberCoroutineScope()
    PreviewSection(title = "Durations, dismiss & queue", caption = "Concurrent showSnackbar calls queue behind a mutex: one at a time.") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AuraChipButton(label = "Long", onClick = {
                scope.launch { hostState.showSnackbar(message = "Long duration (5s)", duration = AuraSnackbarDuration.Long) }
            }, size = AuraChipSize.Small)
            AuraChipButton(label = "Indefinite", onClick = {
                scope.launch {
                    hostState.showSnackbar(message = "Stays until dismissed", actionLabel = "OK", duration = AuraSnackbarDuration.Indefinite)
                }
            }, size = AuraChipSize.Small)
            AuraChipButton(label = "Dismiss", onClick = { hostState.dismissCurrent() }, size = AuraChipSize.Small)
        }
        AuraButton(
            text = "Queue 3 snackbars",
            onClick = {
                (1..3).forEach { index -> scope.launch { hostState.showSnackbar(message = "Queued message $index") } }
            },
            variant = AuraButtonVariant.Secondary,
            fullWidth = true,
        )
    }
}

/** Every AuraTopAppBar style × surface, plus the non-adaptive scroll behaviors driven by a slider. */
@Composable
fun TopAppBarMatrixPreviewScreen(onBack: () -> Unit) {
    var scrollFraction by remember { mutableFloatStateOf(0f) }
    var behaviorIndex by remember { mutableIntStateOf(0) }
    var menuOpen by remember { mutableStateOf(false) }
    val behaviors = listOf(
        AuraTopAppBarScrollBehavior.Pinned,
        AuraTopAppBarScrollBehavior.EnterAlways,
        AuraTopAppBarScrollBehavior.CompactOnScroll,
    )
    PreviewScreenScaffold(title = "AuraTopAppBar · Styles", onBack = onBack) {
        PreviewSection(
            title = "Scroll behavior",
            caption = "Pinned keeps the title; EnterAlways hides while scrollFraction rises and returns as it falls; CompactOnScroll condenses.",
        ) {
            AuraSegmentedButton(
                options = behaviors.map { it.name },
                selectedIndex = behaviorIndex,
                onOptionSelected = { behaviorIndex = it },
            )
            AuraSlider(value = scrollFraction, onValueChange = { scrollFraction = it }, label = "scrollFraction", valueLabel = "%.2f".format(scrollFraction))
            AuraSwitch(checked = menuOpen, onCheckedChange = { menuOpen = it }, label = "isMenuOpen (locks EnterAlways visible)")
        }
        AuraTopAppBarStyle.entries.forEach { style ->
            AuraTopAppBarSurface.entries.forEach { surface ->
                PreviewSection(title = "${style.name} · ${surface.name}") {
                    // Each specimen sits in a clipped, fixed-height stage so EnterAlways can slide out of view.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 150.dp)
                            .background(AuraTheme.colors.background.secondary, AuraTheme.shapes.medium),
                    ) {
                        AuraTopAppBar(
                            title = "Cellar",
                            subtitle = "42 bottles",
                            style = style,
                            surface = surface,
                            scrollBehavior = behaviors[behaviorIndex],
                            scrollFraction = scrollFraction,
                            isMenuOpen = menuOpen,
                            navigationIcon = {
                                AuraIconButton(onClick = onBack, contentDescription = "Back") {
                                    AuraIcon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                                }
                            },
                            actions = {
                                AuraIconButton(onClick = {}, contentDescription = "More") {
                                    AuraIcon(imageVector = Icons.Filled.MoreVert, contentDescription = null)
                                }
                            },
                            subContent = if (style == AuraTopAppBarStyle.FloatingCapsule) {
                                {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        AuraChipButton(label = "Red", selected = true, onClick = {}, size = AuraChipSize.Small)
                                        AuraChipButton(label = "White", selected = false, onClick = {}, size = AuraChipSize.Small)
                                    }
                                }
                            } else {
                                null
                            },
                        )
                    }
                }
            }
        }
    }
}
