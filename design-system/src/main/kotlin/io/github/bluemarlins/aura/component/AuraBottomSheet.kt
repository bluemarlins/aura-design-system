package io.github.bluemarlins.aura.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import io.github.bluemarlins.aura.foundation.auraPart
import io.github.bluemarlins.aura.foundation.motion.AuraEasing
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProfile
import io.github.bluemarlins.aura.foundation.motion.AuraMotionProgressKey
import io.github.bluemarlins.aura.foundation.theme.AuraColorMode
import io.github.bluemarlins.aura.foundation.theme.AuraMaterial
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private const val PartSpecId = "aura.component.bottom-sheet"
private val SheetMaxWidth = 640.dp
private val SheetTopClearance = 48.dp
private val HandleZoneHeight = 24.dp
private val HandleWidth = 32.dp
private val HandleHeight = 4.dp
private val HandleTopInset = 10.dp

/** Release below this fraction of the sheet height dismisses (§4). */
private const val DismissThresholdFraction = 0.25f

/** Height of the half-height detent as a fraction of the window (§3). */
private const val PartialDetentFraction = 0.5f

/** Downward fling speed (dp/s) that dismisses or steps down a detent regardless of position. */
private const val FlingVelocityThresholdDp = 1_000f

/** Seconds of fling travel projected ahead when picking the detent to settle on. */
private const val FlingProjectionSeconds = 0.15f

/**
 * Modal bottom sheet implementing the `aura.component.bottom-sheet` specification (`spatial` layer).
 *
 * Shows [content] above a scrim while [visible]. The user dismisses it by dragging down, tapping the
 * scrim ([dismissOnClickOutside]), pressing Back ([dismissOnBackPress]), or the handle's accessibility
 * action; each path calls [onDismissRequest], and the caller sets [visible] to `false`, which plays
 * the exit animation.
 *
 * Inside a [FloatingGlassScaffold] the sheet opens in the scaffold's same-window overlay host, so a
 * `Glass` / `LiquidGlass` [material] samples the live backdrop. Elsewhere it opens in a dialog window
 * and glass shows its tint without backdrop sampling.
 *
 * [content] is placed in a vertically scrolling column; pass plain composables rather than a lazy list.
 *
 * @param skipPartiallyExpanded When `false` and the content is taller than half the window, the sheet
 * opens at a half-height detent first and can be dragged up to full height.
 */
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
) {
    // Stays composed through the Hide animation (MOT-RULE-010).
    var mounted by remember { mutableStateOf(visible) }
    if (visible && !mounted) mounted = true
    if (!mounted) return

    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestContent by rememberUpdatedState(content)
    val latestVisible by rememberUpdatedState(visible)
    val latestModifier by rememberUpdatedState(modifier)
    val latestMaterial by rememberUpdatedState(material)

    val layer: @Composable (sampleBackdrop: Boolean) -> Unit = { sampleBackdrop ->
        SheetLayer(
            visible = latestVisible,
            onDismissRequest = { latestOnDismiss() },
            onHidden = { mounted = false },
            modifier = latestModifier,
            material = latestMaterial,
            sampleBackdrop = sampleBackdrop,
            skipPartiallyExpanded = skipPartiallyExpanded,
            dismissOnClickOutside = dismissOnClickOutside,
            sheetContentDescription = sheetContentDescription,
            dragHandleContentDescription = dragHandleContentDescription,
            dismissContentDescription = dismissContentDescription,
            content = latestContent,
        )
    }

    val overlayHost = LocalAuraOverlayHost.current
    if (overlayHost != null) {
        val entryId = remember { Any() }
        LaunchedEffect(overlayHost, entryId) {
            overlayHost.set(
                AuraSpatialOverlayEntry(
                    id = entryId,
                    // The host calls this for Back / Esc; outside taps land on the sheet's own scrim first.
                    onDismissRequest = { if (dismissOnBackPress) latestOnDismiss() },
                    content = { _, _ -> layer(true) },
                ),
            )
        }
        DisposableEffect(overlayHost, entryId) {
            onDispose { overlayHost.remove(entryId) }
        }
        return
    }

    Dialog(
        onDismissRequest = { latestOnDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissOnBackPress,
            // The window is full-screen, so "outside" is the sheet's own scrim.
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // The sheet draws its own animated scrim; clear the platform window dim.
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { dialogWindow?.setDimAmount(0f) }
        layer(false)
    }
}

/**
 * Docked bottom sheet panel (`AuraStandardBottomSheet`) that lives inside the layout: no scrim, no
 * drag, `elevation.level2`, top corners `shapes.extraLarge`.
 */
@Composable
fun AuraStandardBottomSheet(
    modifier: Modifier = Modifier,
    material: AuraMaterial = AuraMaterial.Solid,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    SheetSurface(
        modifier = modifier
            .widthIn(max = SheetMaxWidth)
            .fillMaxWidth(),
        material = material,
        sampleBackdrop = true,
        elevationLevel = AuraTheme.elevation.level2,
    ) {
        Column {
            if (showDragHandle) SheetHandle(semanticsModifier = Modifier)
            content()
        }
    }
}

@Composable
private fun SheetLayer(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onHidden: () -> Unit,
    modifier: Modifier,
    material: AuraMaterial,
    sampleBackdrop: Boolean,
    skipPartiallyExpanded: Boolean,
    dismissOnClickOutside: Boolean,
    sheetContentDescription: String,
    dragHandleContentDescription: String,
    dismissContentDescription: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AuraTheme.colors
    val motion = AuraTheme.motion.forTrack(AuraMotionProfile.Expressive)
    val reducedMotion = rememberAuraReducedMotion()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val level4 = AuraTheme.elevation.level4
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val windowHeightPx = with(density) { maxHeight.toPx() }
        val maxSheetHeight = (maxHeight - statusTop - SheetTopClearance).coerceAtLeast(0.dp)

        var sheetHeightPx by remember { mutableFloatStateOf(0f) }
        // offsetPx = distance the sheet is pushed down from its fully expanded position.
        var offsetPx by remember { mutableFloatStateOf(windowHeightPx) }
        var settleJob by remember { mutableStateOf<Job?>(null) }
        val scrimProgress = remember { Animatable(0f) }
        val sheetAlpha = remember { Animatable(if (reducedMotion) 0f else 1f) }

        val hiddenOffset by rememberUpdatedState(if (sheetHeightPx > 0f) sheetHeightPx else windowHeightPx)
        val partialOffset by rememberUpdatedState(
            (sheetHeightPx - windowHeightPx * PartialDetentFraction).takeIf { !skipPartiallyExpanded && it > 0f },
        )
        val openOffset = partialOffset ?: 0f

        fun animateOffsetTo(target: Float, initialVelocity: Float, spec: FiniteAnimationSpec<Float>): Job {
            settleJob?.cancel()
            return scope.launch {
                animate(offsetPx, target, initialVelocity, spec) { value, _ -> offsetPx = value }
            }.also { settleJob = it }
        }

        fun settle(velocity: Float) {
            val flingThreshold = with(density) { FlingVelocityThresholdDp.dp.toPx() }
            val anchors = listOfNotNull(0f, partialOffset, hiddenOffset).sorted()
            val target = when {
                velocity > flingThreshold -> anchors.firstOrNull { it > offsetPx + 1f } ?: hiddenOffset
                velocity < -flingThreshold -> anchors.lastOrNull { it < offsetPx - 1f } ?: 0f
                else -> {
                    val projected = offsetPx + velocity * FlingProjectionSeconds
                    val dismissLine = hiddenOffset - sheetHeightPx * (1f - DismissThresholdFraction)
                    if (projected > dismissLine.coerceAtLeast(partialOffset ?: 0f)) {
                        hiddenOffset
                    } else {
                        anchors.filter { it < hiddenOffset }.minByOrNull { abs(it - projected) } ?: 0f
                    }
                }
            }
            if (target >= hiddenOffset) {
                animateOffsetTo(hiddenOffset, velocity, if (reducedMotion) snap() else motion.exitSpec())
                onDismissRequest()
            } else {
                animateOffsetTo(target, velocity, if (reducedMotion) snap() else motion.spatialSpring())
            }
        }

        fun dragBy(delta: Float): Float {
            settleJob?.cancel()
            val before = offsetPx
            offsetPx = (offsetPx + delta).coerceIn(0f, hiddenOffset)
            return offsetPx - before
        }

        // Inner scrolling content scrolls first; leftover downward drag moves the sheet, and upward
        // drag expands a partially expanded sheet before the content scrolls (§4).
        val nestedConnection = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                    if (available.y < 0f && source == NestedScrollSource.UserInput) {
                        Offset(0f, dragBy(available.y))
                    } else {
                        Offset.Zero
                    }

                override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                    if (available.y > 0f && source == NestedScrollSource.UserInput) {
                        Offset(0f, dragBy(available.y))
                    } else {
                        Offset.Zero
                    }

                override suspend fun onPreFling(available: Velocity): Velocity =
                    if (offsetPx > 0f) {
                        settle(available.y)
                        available
                    } else {
                        Velocity.Zero
                    }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (offsetPx > 0f) settle(available.y)
                    return Velocity.Zero
                }
            }
        }

        LaunchedEffect(visible, sheetHeightPx > 0f) {
            if (sheetHeightPx <= 0f) return@LaunchedEffect
            val scrimSpec = tween<Float>(durationMillis = motion.scrimFadeDurationMillis, easing = AuraEasing.Standard)
            if (visible) {
                coroutineScope {
                    if (reducedMotion) {
                        offsetPx = openOffset
                        launch { sheetAlpha.animateTo(1f, motion.reducedFadeSpec()) }
                        launch { scrimProgress.animateTo(1f, motion.reducedFadeSpec()) }
                    } else {
                        sheetAlpha.snapTo(1f)
                        launch { scrimProgress.animateTo(1f, scrimSpec) }
                        animateOffsetTo(openOffset, 0f, motion.spatialSpring())
                    }
                }
            } else {
                coroutineScope {
                    if (reducedMotion) {
                        launch { sheetAlpha.animateTo(0f, motion.reducedFadeSpec()) }
                        launch { scrimProgress.animateTo(0f, motion.reducedFadeSpec()) }
                    } else {
                        launch { scrimProgress.animateTo(0f, scrimSpec) }
                        animateOffsetTo(hiddenOffset, 0f, motion.exitSpec()).join()
                    }
                }
                onHidden()
            }
        }

        // Scrim: consumes every tap so nothing underneath receives it; dismisses when allowed.
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .auraPart(PartSpecId, "scrim")
                .graphicsLayer { alpha = scrimProgress.value }
                .background(colors.interaction.scrim.copy(alpha = level4.scrimAlpha))
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClickLabel = dismissContentDescription,
                    role = Role.Button,
                    onClick = { if (dismissOnClickOutside) onDismissRequest() },
                )
                .semantics {
                    if (dismissOnClickOutside) contentDescription = dismissContentDescription
                },
        )

        SheetSurface(
            modifier = modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = SheetMaxWidth)
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                .offset { IntOffset(0, offsetPx.roundToInt()) }
                .graphicsLayer { alpha = sheetAlpha.value }
                .semantics {
                    paneTitle = sheetContentDescription
                    isTraversalGroup = true
                    this[AuraMotionProgressKey] = if (hiddenOffset > 0f) 1f - offsetPx / hiddenOffset else 1f
                }
                .nestedScroll(nestedConnection)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta -> dragBy(delta) },
                    onDragStopped = { velocity -> settle(velocity) },
                ),
            material = material,
            sampleBackdrop = sampleBackdrop,
            elevationLevel = level4,
        ) {
            Column {
                SheetHandle(
                    semanticsModifier = Modifier.semantics {
                        contentDescription = dragHandleContentDescription
                        val partial = partialOffset
                        if (partial != null) {
                            // Toggles between the half-height detent and full height.
                            onClick(label = dragHandleContentDescription) {
                                animateOffsetTo(
                                    if (offsetPx > 1f) 0f else partial,
                                    0f,
                                    if (reducedMotion) snap() else motion.spatialSpring(),
                                )
                                true
                            }
                        }
                        customActions = listOf(
                            CustomAccessibilityAction(dismissContentDescription) {
                                onDismissRequest()
                                true
                            },
                        )
                    },
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun SheetSurface(
    modifier: Modifier,
    material: AuraMaterial,
    sampleBackdrop: Boolean,
    elevationLevel: io.github.bluemarlins.aura.foundation.elevation.AuraElevationLevel,
    content: @Composable () -> Unit,
) {
    val colors = AuraTheme.colors
    val shape: Shape = AuraTheme.shapes.extraLarge.copy(
        bottomStart = CornerSize(0.dp),
        bottomEnd = CornerSize(0.dp),
    )
    if (material == AuraMaterial.Solid) {
        Box(
            modifier = modifier
                .auraPart(PartSpecId, "root")
                .shadow(elevation = elevationLevel.elevation, shape = shape, clip = false)
                .clip(shape)
                .background(colors.surface.floating)
                .border(1.dp, colors.border.subtle, shape),
        ) {
            content()
        }
    } else {
        GlassSurface(
            modifier = modifier.auraPart(PartSpecId, "root"),
            material = material,
            shape = shape,
            cornerRadiusHint = 24.dp,
            // A dialog window cannot sample the main window's backdrop; it shows the tint only.
            backdropState = if (sampleBackdrop) LocalGlassBackdropState.current else null,
            elevation = elevationLevel,
        ) {
            content()
        }
    }
}

@Composable
private fun SheetHandle(semanticsModifier: Modifier) {
    val colors = AuraTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(HandleZoneHeight)
            .then(semanticsModifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .padding(top = HandleTopInset)
                .auraPart(PartSpecId, "handle")
                .size(width = HandleWidth, height = HandleHeight)
                .clip(AuraTheme.shapes.full)
                .background(colors.content.tertiary),
        )
    }
}

@Preview(name = "AuraStandardBottomSheet", showBackground = true)
@Composable
private fun AuraStandardBottomSheetPreview() {
    AuraTheme(colorMode = AuraColorMode.Light) {
        Box(modifier = Modifier.fillMaxSize().background(AuraTheme.colors.background.primary)) {
            AuraStandardBottomSheet(modifier = Modifier.align(Alignment.BottomCenter)) {
                AuraListItem(headline = "Share")
                AuraListItem(headline = "Duplicate")
            }
        }
    }
}
