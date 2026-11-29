package io.github.bluemarlins.aura.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import io.github.bluemarlins.aura.foundation.auraPart
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProfile
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProgressKey
import io.github.bluemarlins.aura.foundation.theme.AuraMaterial
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * One choice in an [AuraDropdownMenu].
 *
 * [selected] draws a check mark and exposes the selected state to accessibility services, so a
 * section of mutually exclusive items reads as a single-choice group (e.g. a filter or sort order).
 */
data class AuraMenuItem(
    val id: String,
    val label: String,
    val selected: Boolean = false,
    val enabled: Boolean = true,
)

/**
 * A titled group of [AuraMenuItem]s. Sections are separated by a divider; [title] is optional.
 */
data class AuraMenuSection(
    val title: String? = null,
    val items: List<AuraMenuItem>,
)

private val MenuCornerRadius = 18.dp
private val MenuItemCornerRadius = 12.dp
private val MenuItemHorizontalInset = 6.dp
/** Item rows keep the 48dp minimum touch target (§8). */
private val MenuItemMinHeight = 48.dp

/** Item press depth (§6.2); shallower than the Glass chrome default so a dense list stays calm. */
private const val MenuItemPressedScale = 0.97f

private const val PartSpecId = "aura.component.dropdown-menu"
private val MenuMinWidth = 180.dp
private val MenuMaxWidth = 236.dp
private val MenuWindowMargin = 12.dp

/**
 * Anchored overflow / filter menu implementing the `aura.component.dropdown-menu` specification.
 *
 * Place it in the same parent as its trigger (for example inside a `Box` with an [AuraIconButton]).
 * The menu opens directly over the trigger aligned to its top-end corner (covering the anchor),
 * and flips upward aligned to its bottom-end corner when there is not enough room below. Tapping
 * outside, pressing Back, or choosing an item (when [dismissOnItemClick]) calls [onDismissRequest].
 *
 * Inside a [FloatingGlassScaffold], the menu renders in the scaffold's Layer 3 spatial overlay so
 * [GlassSurface] samples the live Layer 0 backdrop for real [AuraMaterial.Glass] blur and
 * [AuraMaterial.LiquidGlass] refraction. Outside a [FloatingGlassScaffold], it falls back to a
 * focusable [Popup].
 */
@Composable
fun AuraDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    sections: List<AuraMenuSection>,
    onItemClick: (AuraMenuItem) -> Unit,
    modifier: Modifier = Modifier,
    dismissOnItemClick: Boolean = true,
    material: AuraMaterial = AuraTheme.material,
) {
    val motion = AuraTheme.motion.forTrack(AuraMotionProfile.Expressive)
    val reducedMotion = rememberAuraReducedMotion()
    val density = LocalDensity.current
    val overlayHost = LocalAuraOverlayHost.current

    // Tracks the trigger container bounds in root coordinates so same-window Layer 3 placement
    // aligns with the trigger immediately on the first frame.
    var anchorBoundsInRoot by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = Modifier
            .size(0.dp)
            .onGloballyPositioned { coords ->
                val bounds = (coords.parentLayoutCoordinates ?: coords).boundsInRoot()
                if (anchorBoundsInRoot != bounds) {
                    anchorBoundsInRoot = bounds
                }
            },
    )

    // Stays composed through the Hide animation (MOT-RULE-010).
    var mounted by remember { mutableStateOf(expanded) }
    val scale = remember { Animatable(if (reducedMotion) 1f else motion.popoverEnterScale) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(expanded, reducedMotion) {
        if (expanded) {
            mounted = true
            if (alpha.value == 0f) {
                scale.snapTo(if (reducedMotion) 1f else motion.popoverEnterScale)
            }
            coroutineScope {
                if (reducedMotion) {
                    launch { scale.snapTo(1f) }
                    launch { alpha.animateTo(1f, motion.reducedFadeSpec()) }
                } else {
                    launch { scale.animateTo(1f, motion.spatialSpring()) }
                    launch { alpha.animateTo(1f, motion.enterSpec()) }
                }
            }
        } else if (mounted) {
            coroutineScope {
                if (reducedMotion) {
                    launch { alpha.animateTo(0f, motion.reducedFadeSpec()) }
                } else {
                    launch { scale.animateTo(motion.popoverEnterScale, motion.exitSpec()) }
                    launch { alpha.animateTo(0f, motion.exitSpec()) }
                }
            }
            mounted = false
        }
    }

    val marginPx = remember(density) { with(density) { MenuWindowMargin.roundToPx() } }

    if (overlayHost != null) {
        val isMounted = mounted
        val entryId = remember { Any() }
        val latestOnDismiss by rememberUpdatedState(onDismissRequest)
        val latestSections by rememberUpdatedState(sections)
        val latestOnItemClick by rememberUpdatedState(onItemClick)
        val latestDismissOnClick by rememberUpdatedState(dismissOnItemClick)
        val latestMaterial by rememberUpdatedState(material)
        val latestModifier by rememberUpdatedState(modifier)

        LaunchedEffect(overlayHost, entryId, isMounted) {
            if (isMounted) {
                overlayHost.set(
                    AuraSpatialOverlayEntry(
                        id = entryId,
                        onDismissRequest = { latestOnDismiss() },
                        content = { hostOriginInRoot, hostSize ->
                            val layoutDirection = LocalLayoutDirection.current
                            var menuSize by remember(entryId) { mutableStateOf(IntSize.Zero) }
                            val anchorInHost = IntRect(
                                left = (anchorBoundsInRoot.left - hostOriginInRoot.x).roundToInt(),
                                top = (anchorBoundsInRoot.top - hostOriginInRoot.y).roundToInt(),
                                right = (anchorBoundsInRoot.right - hostOriginInRoot.x).roundToInt(),
                                bottom = (anchorBoundsInRoot.bottom - hostOriginInRoot.y).roundToInt(),
                            )
                            val offset = dropdownMenuOffset(
                                anchorBounds = anchorInHost,
                                windowSize = hostSize,
                                layoutDirection = layoutDirection,
                                popupContentSize = menuSize,
                                marginPx = marginPx,
                            )
                            val openedUpward = menuSize.height > 0 && offset.y < anchorInHost.top
                            val originX = if (layoutDirection == LayoutDirection.Ltr) 1f else 0f
                            val originY = if (openedUpward) 1f else 0f
                            val maxHeight = with(density) {
                                (hostSize.height - marginPx * 2).coerceAtLeast(0).toDp()
                            }
                            val readyAlpha = if (menuSize == IntSize.Zero) 0f else alpha.value

                            DropdownMenuSurface(
                                sections = latestSections,
                                onItemClick = { item ->
                                    latestOnItemClick(item)
                                    if (latestDismissOnClick) latestOnDismiss()
                                },
                                material = latestMaterial,
                                scale = scale.value,
                                alpha = readyAlpha,
                                transformOrigin = TransformOrigin(originX, originY),
                                modifier = latestModifier
                                    .offset { offset }
                                    .onSizeChanged { if (menuSize != it) menuSize = it }
                                    .then(if (maxHeight > 0.dp) Modifier.heightIn(max = maxHeight) else Modifier),
                            )
                        },
                    ),
                )
            } else {
                overlayHost.remove(entryId)
            }
        }
        DisposableEffect(overlayHost, entryId) {
            onDispose { overlayHost.remove(entryId) }
        }
        return
    }

    if (!mounted) return

    // The provider reports whether it flipped the menu above the trigger, so the Popup path scales
    // from the same corner as the overlay path (bottom-end when flipped, mirrored in RTL).
    var popupOpenedUpward by remember { mutableStateOf(false) }
    val popupLayoutDirection = LocalLayoutDirection.current
    val positionProvider = remember(marginPx) {
        DropdownMenuPositionProvider(marginPx = marginPx, onPlaced = { popupOpenedUpward = it })
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true, dismissOnBackPress = true, dismissOnClickOutside = true),
    ) {
        DropdownMenuSurface(
            sections = sections,
            onItemClick = { item ->
                onItemClick(item)
                if (dismissOnItemClick) onDismissRequest()
            },
            material = material,
            scale = scale.value,
            alpha = alpha.value,
            transformOrigin = TransformOrigin(
                pivotFractionX = if (popupLayoutDirection == LayoutDirection.Ltr) 1f else 0f,
                pivotFractionY = if (popupOpenedUpward) 1f else 0f,
            ),
            modifier = modifier,
        )
    }
}

@Composable
internal fun DropdownMenuSurface(
    sections: List<AuraMenuSection>,
    onItemClick: (AuraMenuItem) -> Unit,
    material: AuraMaterial,
    scale: Float,
    alpha: Float,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
) {
    val effectiveMaterial = AuraTheme.effectiveMaterial(material)
    val isGlass = effectiveMaterial != AuraMaterial.Solid
    val shape = RoundedCornerShape(MenuCornerRadius)

    val clampedAlpha = alpha.coerceIn(0f, 1f)

    // ModulateAlpha avoids an offscreen clipping buffer while alpha < 1f so dualGlassShadow
    // never clips or pops in at the end of the entrance animation.
    GlassSurface(
        modifier = modifier
            .auraPart(PartSpecId, "root")
            .semantics { this[AuraMotionProgressKey] = clampedAlpha }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = clampedAlpha
                this.transformOrigin = transformOrigin
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .widthIn(min = MenuMinWidth, max = MenuMaxWidth),
        material = material,
        shape = shape,
        cornerRadiusHint = MenuCornerRadius,
        elevation = AuraTheme.elevation.level3,
        elevationAlphaMultiplier = clampedAlpha,
        dispersionBoost = 1f + (1f - clampedAlpha) * 0.6f,
    ) {
        Column(
            modifier = Modifier
                .width(IntrinsicSize.Max)
                .widthIn(min = MenuMinWidth, max = MenuMaxWidth)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            sections.forEachIndexed { index, section ->
                if (index > 0) {
                    AuraDivider(
                        modifier = Modifier
                            .auraPart(PartSpecId, "divider")
                            .padding(vertical = 4.dp, horizontal = 12.dp),
                    )
                }
                MenuSection(
                    section = section,
                    isGlass = isGlass,
                    onItemClick = onItemClick,
                )
            }
        }
    }
}

@Composable
private fun MenuSection(
    section: AuraMenuSection,
    isGlass: Boolean,
    onItemClick: (AuraMenuItem) -> Unit,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    section.title?.let { title ->
        AuraText(
            text = title,
            style = typography.labelSmall,
            color = colors.content.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .auraPart(PartSpecId, "sectionTitle")
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp)
                .semantics { heading() },
        )
    }
    section.items.forEach { item ->
        MenuItemRow(item = item, isGlass = isGlass, onClick = { onItemClick(item) })
    }
}

@Composable
private fun MenuItemRow(
    item: AuraMenuItem,
    isGlass: Boolean,
    onClick: () -> Unit,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val interaction = remember(item.id) { MutableInteractionSource() }
    val contentColor = when {
        !item.enabled -> colors.content.disabled
        item.selected -> colors.brand.primary
        else -> colors.content.primary
    }
    // Subtle selected highlight: light translucent tint on Glass/LiquidGlass so the backdrop stays
    // visible, and a softened selectedContainer on Solid.
    val selectedBackground = when {
        !item.selected -> Color.Transparent
        isGlass -> colors.brand.primary.copy(alpha = if (colors.isDark) 0.16f else 0.10f)
        else -> colors.interaction.selectedContainer.copy(alpha = 0.55f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MenuItemHorizontalInset)
            .auraPart(PartSpecId, "item")
            .heightIn(min = MenuItemMinHeight)
            .clip(RoundedCornerShape(MenuItemCornerRadius))
            .background(selectedBackground)
            .fluidPressScale(interaction, pressedScale = MenuItemPressedScale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = item.enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { selected = item.selected }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AuraText(
            text = item.label,
            style = typography.bodyMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (item.selected) {
            MenuCheckGlyph(color = contentColor, size = 16.dp)
        } else {
            Spacer(modifier = Modifier.width(16.dp))
        }
    }
}

@Composable
private fun MenuCheckGlyph(color: Color, size: Dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height
            val path = Path().apply {
                moveTo(w * 0.18f, h * 0.52f)
                lineTo(w * 0.42f, h * 0.76f)
                lineTo(w * 0.84f, h * 0.28f)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/**
 * Opens directly over the anchor aligned to its top-end corner (covering the trigger), flips
 * upward aligned to its bottom-end corner when the window has no room below, and keeps the menu
 * [marginPx] inside the window horizontally.
 */
internal class DropdownMenuPositionProvider(
    private val marginPx: Int,
    private val onPlaced: (openedUpward: Boolean) -> Unit = {},
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val offset = dropdownMenuOffset(anchorBounds, windowSize, layoutDirection, popupContentSize, marginPx)
        onPlaced(popupContentSize.height > 0 && offset.y < anchorBounds.top)
        return offset
    }
}

internal fun dropdownMenuOffset(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
    marginPx: Int,
): IntOffset {
    val preferredX = if (layoutDirection == LayoutDirection.Ltr) {
        anchorBounds.right - popupContentSize.width
    } else {
        anchorBounds.left
    }
    val maxX = (windowSize.width - popupContentSize.width - marginPx).coerceAtLeast(marginPx)
    val x = preferredX.coerceIn(marginPx, maxX)

    val downFromAnchor = anchorBounds.top
    val upFromAnchor = anchorBounds.bottom - popupContentSize.height
    val fitsDown = downFromAnchor + popupContentSize.height <= windowSize.height - marginPx
    val y = when {
        fitsDown -> downFromAnchor.coerceAtLeast(marginPx)
        upFromAnchor >= marginPx -> upFromAnchor
        else -> (windowSize.height - popupContentSize.height - marginPx).coerceAtLeast(marginPx)
    }
    return IntOffset(x, y)
}
