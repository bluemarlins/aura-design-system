package io.github.bluemarlins.aura.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.foundation.auraPart
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProfile
import io.github.bluemarlins.aura.foundation.color.AuraColors
import io.github.bluemarlins.aura.foundation.elevation.AuraElevation
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProgressKey
import io.github.bluemarlins.aura.foundation.motion.AuraMotionScaleKey
import io.github.bluemarlins.aura.foundation.theme.AuraMaterial
import io.github.bluemarlins.aura.foundation.theme.AuraTheme

private const val PartSpecId = "aura.component.fab"

enum class AuraFabVariant {
    Primary,
    Secondary,
    Surface,
    Glass,

    /**
     * Brand-tinted glass for the screen's completing action (iOS `.glassProminent`). Follows the chrome
     * material: a solid brand pill on `Solid`, brand-tinted frosted or liquid glass otherwise.
     */
    GlassProminent,
}

/** Brand tint opacity of [AuraFabVariant.GlassProminent] over the glass backdrop. */
private const val ProminentGlassTintAlpha = 0.85f

enum class AuraFabSize {
    Small,
    Regular,
    Large,
}

private val MinFabTouchTargetSize = 48.dp

private data class AuraFabPalette(
    val containerColor: Color,
    val contentColor: Color,
    val iconColor: Color,
    val borderColor: Color,
    val elevation: Dp,
)

private data class AuraFabDimensions(
    val containerHeight: Dp,
    val iconSize: Dp,
    val spinnerStrokeWidth: Dp,
    val startPaddingExtended: Dp,
    val endPaddingExtended: Dp,
    val iconLabelGap: Dp,
    val labelStyle: TextStyle,
)

/**
 * Persistent floating action button supporting compact icon-only silhouettes and
 * scroll-collapsible Extended pills with tactile spring motion and accessibility semantics.
 */
@Composable
fun AuraFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String? = null,
    expanded: Boolean = true,
    variant: AuraFabVariant = AuraFabVariant.Primary,
    size: AuraFabSize = AuraFabSize.Regular,
    enabled: Boolean = true,
    loading: Boolean = false,
    contentDescription: String? = null,
    debounceIntervalMs: Long = 400L,
    interactionSource: MutableInteractionSource? = null,
    icon: @Composable () -> Unit,
) {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val motion = AuraTheme.motion.forTrack(AuraMotionProfile.Expressive)
    val reducedMotion = rememberAuraReducedMotion()
    val isInteractive = enabled && !loading
    val showExtendedLabel = !text.isNullOrEmpty() && expanded && !loading

    val isPressed by rememberAuraTactilePressed(
        interactionSource = resolvedInteractionSource,
        minPressDurationMillis = motion.minPressDurationMillis,
    )
    val isFocused by resolvedInteractionSource.collectIsFocusedAsState()
    val isHovered by resolvedInteractionSource.collectIsHoveredAsState()

    val palette = resolveAuraFabPalette(
        variant = variant,
        enabled = enabled,
        colors = colors,
        elevationTokens = AuraTheme.elevation,
    )
    val dims = resolveAuraFabDimensions(
        size = size,
        typography = typography,
    )

    val colorAnimSpec = if (reducedMotion) {
        snap<Color>()
    } else {
        tween(durationMillis = motion.stateChangeDurationMillis)
    }

    val animatedContainerColor by animateColorAsState(
        targetValue = palette.containerColor,
        animationSpec = colorAnimSpec,
        label = "AuraFabContainerColor",
    )
    val animatedContentColor by animateColorAsState(
        targetValue = palette.contentColor,
        animationSpec = colorAnimSpec,
        label = "AuraFabContentColor",
    )
    val animatedIconColor by animateColorAsState(
        targetValue = palette.iconColor,
        animationSpec = colorAnimSpec,
        label = "AuraFabIconColor",
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = if (isFocused && enabled) colors.border.focus else palette.borderColor,
        animationSpec = colorAnimSpec,
        label = "AuraFabBorderColor",
    )

    val pressedScaleTarget = if (size == AuraFabSize.Large || showExtendedLabel) {
        motion.pressedScaleLarge
    } else {
        motion.pressedScaleDefault
    }
    val containerScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isInteractive && isPressed) pressedScaleTarget else 1f,
        animationSpec = when {
            reducedMotion -> snap()
            isPressed -> motion.pressInSpring()
            else -> motion.pressOutSpring()
        },
        label = "AuraFabScale",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (!reducedMotion && isInteractive && isPressed) motion.leadingIconPressedScale else 1f,
        animationSpec = if (reducedMotion) snap() else motion.iconSpring(),
        label = "AuraFabIconScale",
    )

    // §6: padding travels with the label container on the same spatial spring.
    val dpAnimSpec = if (reducedMotion) {
        snap<Dp>()
    } else {
        motion.spatialSpring()
    }
    val startPadding by animateDpAsState(
        targetValue = if (showExtendedLabel) dims.startPaddingExtended else 0.dp,
        animationSpec = dpAnimSpec,
        label = "AuraFabStartPadding",
    )
    val endPadding by animateDpAsState(
        targetValue = if (showExtendedLabel) dims.endPaddingExtended else 0.dp,
        animationSpec = dpAnimSpec,
        label = "AuraFabEndPadding",
    )

    val debouncedOnClick = rememberAuraDebouncedClick(
        onClick = onClick,
        debounceIntervalMs = debounceIntervalMs,
    )

    val overlayColor = when {
        !isInteractive -> Color.Transparent
        isPressed -> colors.interaction.pressedOverlay
        isHovered -> colors.interaction.hoveredOverlay
        else -> Color.Transparent
    }
    val borderWidth = if (isFocused && enabled) 2.dp else 1.dp

    Box(
        modifier = modifier
            .auraPart(PartSpecId, "touchTarget")
            .defaultMinSize(minWidth = MinFabTouchTargetSize, minHeight = MinFabTouchTargetSize)
            .semantics {
                this[AuraMotionScaleKey] = containerScale
                this[AuraMotionProgressKey] = if (showExtendedLabel) 1f else 0f
                if (contentDescription != null) {
                    this.contentDescription = contentDescription
                }
                if (loading) {
                    this.stateDescription = "In progress"
                }
            }
            .clickable(
                enabled = isInteractive,
                interactionSource = resolvedInteractionSource,
                indication = null,
                role = Role.Button,
                onClick = debouncedOnClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        val rootModifier = Modifier
            .auraPart(PartSpecId, "root")
            .defaultMinSize(minWidth = dims.containerHeight)
            .height(dims.containerHeight)
            .graphicsLayer {
                scaleX = containerScale
                scaleY = containerScale
            }
        val rowContent: @Composable RowScope.() -> Unit = {
            CompositionLocalProvider(LocalAuraContentColor provides animatedIconColor) {
                AnimatedContent(
                    targetState = loading,
                    transitionSpec = {
                        val anim = if (reducedMotion) {
                            snap<Float>()
                        } else {
                            tween(durationMillis = motion.loadingCrossfadeDurationMillis)
                        }
                        fadeIn(animationSpec = anim) togetherWith fadeOut(animationSpec = anim)
                    },
                    label = "AuraFabLoadingCrossfade",
                ) { isLoadingState ->
                    if (isLoadingState) {
                        Box(modifier = Modifier.auraPart(PartSpecId, "progressIndicator")) {
                            AuraFabSpinner(
                                color = animatedIconColor,
                                size = dims.iconSize,
                                strokeWidth = dims.spinnerStrokeWidth,
                                reducedMotion = reducedMotion,
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .auraPart(PartSpecId, "icon")
                                .size(dims.iconSize)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            icon()
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showExtendedLabel,
                    enter = if (reducedMotion) {
                        EnterTransition.None
                    } else {
                        expandHorizontally(
                            animationSpec = motion.spatialSpring(),
                            expandFrom = Alignment.Start,
                        ) + fadeIn(motion.enterSpec())
                    },
                    exit = if (reducedMotion) {
                        ExitTransition.None
                    } else {
                        shrinkHorizontally(
                            animationSpec = motion.spatialSpring(),
                            shrinkTowards = Alignment.Start,
                        ) + fadeOut(motion.exitSpec())
                    },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(dims.iconLabelGap))
                        AuraText(
                            text = text.orEmpty(),
                            modifier = Modifier.auraPart(PartSpecId, "label"),
                            color = animatedContentColor,
                            style = dims.labelStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // A prominent FAB on Solid is simply a solid brand pill; GlassSurface's Solid fallback would turn
        // it into a neutral floating surface and drop the brand emphasis.
        val isProminentGlass = variant == AuraFabVariant.GlassProminent &&
            AuraTheme.effectiveMaterial() != AuraMaterial.Solid
        if (variant == AuraFabVariant.Glass || isProminentGlass) {
            // Glass FABs are floating chrome: they share GlassSurface with the top bar and docks, so the
            // Solid / Glass / LiquidGlass setting (and its Reduced Transparency fallback) applies to them too.
            GlassSurface(
                modifier = rootModifier,
                shape = CircleShape,
                cornerRadiusHint = dims.containerHeight / 2,
                showShadow = enabled,
                // Disabled prominent glass drops the brand tint and reads as plain glass.
                tintColorOverride = if (isProminentGlass && enabled) {
                    animatedContainerColor.copy(alpha = ProminentGlassTintAlpha)
                } else {
                    null
                },
                borderColorOverride = if (isFocused && enabled) colors.border.focus else null,
                borderWidth = borderWidth,
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = dims.containerHeight)
                        .fillMaxHeight()
                        .background(overlayColor, CircleShape)
                        .padding(start = startPadding.coerceAtLeast(0.dp), end = endPadding.coerceAtLeast(0.dp)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    content = rowContent,
                )
            }
        } else {
            Row(
                modifier = rootModifier
                    .then(
                        if (palette.elevation > 0.dp) {
                            Modifier.shadow(
                                elevation = palette.elevation,
                                shape = CircleShape,
                                clip = false,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clip(CircleShape)
                    .background(animatedContainerColor, CircleShape)
                    .background(overlayColor, CircleShape)
                    .then(
                        if (animatedBorderColor.alpha > 0f) {
                            Modifier.border(
                                width = borderWidth,
                                color = animatedBorderColor,
                                shape = CircleShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .padding(start = startPadding.coerceAtLeast(0.dp), end = endPadding.coerceAtLeast(0.dp)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                content = rowContent,
            )
        }
    }
}

@Composable
private fun resolveAuraFabPalette(
    variant: AuraFabVariant,
    enabled: Boolean,
    colors: AuraColors,
    elevationTokens: AuraElevation,
): AuraFabPalette {
    if (!enabled) {
        return AuraFabPalette(
            containerColor = colors.interaction.disabledContainer,
            contentColor = colors.content.disabled,
            iconColor = colors.content.disabled,
            borderColor = Color.Transparent,
            elevation = 0.dp,
        )
    }

    return when (variant) {
        AuraFabVariant.Primary -> AuraFabPalette(
            containerColor = colors.brand.primary,
            contentColor = colors.brand.onPrimary,
            iconColor = colors.brand.onPrimary,
            borderColor = Color.Transparent,
            elevation = elevationTokens.level3.elevation,
        )
        AuraFabVariant.Secondary -> AuraFabPalette(
            containerColor = colors.brand.subtle,
            contentColor = colors.brand.onSubtle,
            iconColor = colors.brand.onSubtle,
            borderColor = Color.Transparent,
            elevation = elevationTokens.level2.elevation,
        )
        AuraFabVariant.Surface -> AuraFabPalette(
            containerColor = colors.surface.floating,
            contentColor = colors.content.primary,
            iconColor = colors.content.primary,
            borderColor = colors.border.subtle,
            elevation = elevationTokens.level3.elevation,
        )
        // Container, border and shadow come from GlassSurface; only the content colors apply.
        // The icon carries the brand accent, like AuraBottomIsland's split action.
        AuraFabVariant.Glass -> AuraFabPalette(
            containerColor = Color.Transparent,
            contentColor = colors.content.primary,
            iconColor = colors.brand.primary,
            borderColor = colors.border.subtle,
            elevation = elevationTokens.level2.elevation,
        )
        // On glass materials containerColor becomes GlassSurface's tint (at ProminentGlassTintAlpha);
        // on Solid it is the opaque fill, like Primary.
        AuraFabVariant.GlassProminent -> AuraFabPalette(
            containerColor = colors.brand.primary,
            contentColor = colors.brand.onPrimary,
            iconColor = colors.brand.onPrimary,
            borderColor = Color.Transparent,
            elevation = elevationTokens.level3.elevation,
        )
    }
}

private fun resolveAuraFabDimensions(
    size: AuraFabSize,
    typography: io.github.bluemarlins.aura.foundation.typography.AuraTypography,
): AuraFabDimensions = when (size) {
    AuraFabSize.Small -> AuraFabDimensions(
        containerHeight = 44.dp,
        iconSize = 20.dp,
        spinnerStrokeWidth = 2.dp,
        startPaddingExtended = 14.dp,
        endPaddingExtended = 18.dp,
        iconLabelGap = 8.dp,
        labelStyle = typography.labelMedium,
    )
    AuraFabSize.Regular -> AuraFabDimensions(
        containerHeight = 56.dp,
        iconSize = 24.dp,
        spinnerStrokeWidth = 2.25.dp,
        startPaddingExtended = 16.dp,
        endPaddingExtended = 20.dp,
        iconLabelGap = 10.dp,
        labelStyle = typography.labelLarge,
    )
    AuraFabSize.Large -> AuraFabDimensions(
        containerHeight = 64.dp,
        iconSize = 28.dp,
        spinnerStrokeWidth = 2.5.dp,
        startPaddingExtended = 20.dp,
        endPaddingExtended = 24.dp,
        iconLabelGap = 12.dp,
        labelStyle = typography.titleSmall,
    )
}

@Composable
private fun AuraFabSpinner(
    color: Color,
    size: Dp,
    strokeWidth: Dp,
    reducedMotion: Boolean,
) {
    val motion = AuraTheme.motion
    if (reducedMotion) {
        Canvas(modifier = Modifier.size(size)) {
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 270f,
                useCenter = false,
                style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
            )
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "AuraFabSpinner")
    val baseRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = motion.spinnerRotationDurationMillis,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "AuraFabSpinnerRotation",
    )
    val sweep by infiniteTransition.animateFloat(
        initialValue = 45f,
        targetValue = 260f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = motion.spinnerSweepDurationMillis,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "AuraFabSpinnerSweep",
    )

    Canvas(modifier = Modifier.size(size)) {
        drawArc(
            color = color,
            startAngle = baseRotation,
            sweepAngle = sweep,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AuraFabPreview() {
    AuraTheme {
        Row(
            modifier = Modifier
                .background(AuraTheme.colors.background.primary)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AuraFab(
                onClick = {},
                text = "New Entry",
                variant = AuraFabVariant.Primary,
                contentDescription = "New Entry",
            ) {
                val tint = LocalAuraContentColor.current
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawLine(
                        color = tint,
                        start = Offset(size.width / 2f, 2f),
                        end = Offset(size.width / 2f, size.height - 2f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = tint,
                        start = Offset(2f, size.height / 2f),
                        end = Offset(size.width - 2f, size.height / 2f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
            AuraFab(
                onClick = {},
                variant = AuraFabVariant.Surface,
                contentDescription = "Add",
            ) {
                val tint = LocalAuraContentColor.current
                Canvas(modifier = Modifier.size(20.dp)) {
                    drawCircle(color = tint, radius = size.minDimension / 4f)
                }
            }
        }
    }
}
