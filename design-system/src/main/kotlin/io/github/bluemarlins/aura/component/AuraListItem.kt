package io.github.bluemarlins.aura.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.foundation.auraPart
import io.github.bluemarlins.aura.foundation.theme.AuraColorMode
import io.github.bluemarlins.aura.foundation.theme.AuraTheme

private const val PartSpecId = "aura.component.list-item"
private val OneLineMinHeight = 56.dp
private val TwoLineMinHeight = 72.dp
private val ThreeLineMinHeight = 88.dp
private val RowHorizontalPadding = 16.dp
private val SlotGap = 16.dp
private val FocusOutlineWidth = 2.dp

/**
 * Structured one-, two-, or three-line row implementing the `aura.component.list-item` specification.
 *
 * The line count follows the content (`LIST-RULE-002`): [headline] alone is one-line, adding
 * [supportingText] makes it two-line, and adding [overline] makes it three-line. When [onClick] is
 * set the whole row is one merged `Role.Button`; put display-only controls in [trailing]
 * (`LIST-RULE-001`), for example an `AuraSwitch` with `onCheckedChange = null`.
 *
 * @param leading Optional `24dp` icon or `40dp` avatar slot.
 * @param trailing Optional trailing control, short value, or icon.
 * @param showDivider Draws a bottom `AuraDivider` with a `16dp` start indent.
 * @param supportingMaxLines Maximum lines of [supportingText] before it ellipsizes.
 */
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
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val motion = AuraTheme.motion
    val reducedMotion = rememberAuraReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isInteractive = onClick != null && enabled

    val isPressed by rememberAuraTactilePressed(interactionSource, motion.minPressDurationMillis)
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()

    val hasOverline = !overline.isNullOrBlank()
    val hasSupporting = !supportingText.isNullOrBlank()
    val isThreeLine = hasOverline
    val minHeight = when {
        isThreeLine -> ThreeLineMinHeight
        hasSupporting -> TwoLineMinHeight
        else -> OneLineMinHeight
    }

    val colorSpec = if (reducedMotion) snap<Color>() else tween(durationMillis = motion.stateChangeDurationMillis)
    val containerColor by animateColorAsState(
        targetValue = if (selected && enabled) colors.interaction.selectedContainer else Color.Transparent,
        animationSpec = colorSpec,
        label = "AuraListItemContainer",
    )
    val overlayColor by animateColorAsState(
        targetValue = when {
            !isInteractive -> Color.Transparent
            isPressed -> colors.interaction.pressedOverlay
            isHovered -> colors.interaction.hoveredOverlay
            else -> Color.Transparent
        },
        animationSpec = colorSpec,
        label = "AuraListItemOverlay",
    )
    val focusColor = if (isInteractive && isFocused) colors.border.focus else Color.Transparent

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
    } else {
        Modifier
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .auraPart(PartSpecId, "root")
                .then(clickModifier)
                .semantics(mergeDescendants = true) {
                    if (selected) this.selected = true
                }
                .background(containerColor)
                .background(overlayColor)
                .border(FocusOutlineWidth, focusColor, RectangleShape)
                .padding(horizontal = RowHorizontalPadding, vertical = if (isThreeLine) 12.dp else 8.dp),
            verticalAlignment = if (isThreeLine) Alignment.Top else Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SlotGap),
        ) {
            val slotColor = if (enabled) colors.content.secondary else colors.content.disabled
            if (leading != null) {
                CompositionLocalProvider(LocalAuraContentColor provides slotColor) {
                    Box(modifier = Modifier.auraPart(PartSpecId, "leading"), contentAlignment = Alignment.Center) {
                        leading()
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                if (hasOverline) {
                    AuraText(
                        text = overline.orEmpty(),
                        modifier = Modifier.auraPart(PartSpecId, "overline"),
                        style = typography.labelSmall,
                        color = if (enabled) colors.content.tertiary else colors.content.disabled,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AuraText(
                    text = headline,
                    modifier = Modifier.auraPart(PartSpecId, "headline"),
                    style = typography.bodyLarge,
                    color = if (enabled) colors.content.primary else colors.content.disabled,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (hasSupporting) {
                    AuraText(
                        text = supportingText.orEmpty(),
                        modifier = Modifier.auraPart(PartSpecId, "supportingText"),
                        style = typography.bodyMedium,
                        color = if (enabled) colors.content.secondary else colors.content.disabled,
                        maxLines = supportingMaxLines.coerceAtLeast(1),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                CompositionLocalProvider(LocalAuraContentColor provides slotColor) {
                    Box(modifier = Modifier.auraPart(PartSpecId, "trailing"), contentAlignment = Alignment.Center) {
                        trailing()
                    }
                }
            }
        }
        if (showDivider) {
            AuraDivider(
                modifier = Modifier.auraPart(PartSpecId, "divider"),
                startIndent = RowHorizontalPadding,
            )
        }
    }
}

@Preview(name = "AuraListItem", showBackground = true)
@Composable
private fun AuraListItemPreview() {
    AuraTheme(colorMode = AuraColorMode.Light) {
        Column(modifier = Modifier.background(AuraTheme.colors.background.primary)) {
            AuraListItem(headline = "Account", onClick = {}, showDivider = true)
            AuraListItem(headline = "Dividend", supportingText = "Paid on Nov 15", onClick = {}, showDivider = true)
            AuraListItem(overline = "CELLAR", headline = "Château Margaux 2015", supportingText = "Bordeaux · 2 bottles")
        }
    }
}
