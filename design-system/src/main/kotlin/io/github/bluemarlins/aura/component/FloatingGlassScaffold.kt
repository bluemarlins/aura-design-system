package io.github.bluemarlins.aura.component

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.foundation.layout.AuraHeightClass
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Computes the exact bottom content clearance needed for scrollable lists so the final item
 * never hides behind [FloatingBottomIsland] or the system navigation bar.
 */
fun calculateBottomIslandContentPadding(
    navBarBottomInset: Dp,
    islandHeight: Dp = 60.dp,
    bottomMargin: Dp = 16.dp,
    extraBreathing: Dp = 16.dp,
): Dp = navBarBottomInset + islandHeight + bottomMargin + extraBreathing

/**
 * Computes continuous `[0f, 1f]` scroll progress over [threshold] (`0dp..64dp`) from a [LazyListState]
 * and keeps [LocalGlassBackdropState] invalidated as items pass beneath floating glass bars.
 */
@Composable
fun rememberFloatingScrollProgress(
    listState: LazyListState,
    threshold: Dp = 64.dp,
): Float {
    val density = LocalDensity.current
    val backdropState = LocalGlassBackdropState.current
    val thresholdPx = remember(density, threshold) {
        with(density) { threshold.toPx().coerceAtLeast(1f) }
    }
    val progress by remember(listState, thresholdPx) {
        derivedStateOf {
            calculateScrollProgress(
                firstVisibleIndex = listState.firstVisibleItemIndex,
                firstVisibleOffsetPx = listState.firstVisibleItemScrollOffset,
                thresholdPx = thresholdPx,
            )
        }
    }
    LaunchedEffect(listState, backdropState) {
        if (backdropState == null) return@LaunchedEffect
        snapshotFlow {
            listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect {
                backdropState.invalidateBackdrop()
            }
    }
    return progress
}

/**
 * Computes continuous `[0f, 1f]` scroll progress over [threshold] (`0dp..64dp`) from a [ScrollState]
 * and keeps [LocalGlassBackdropState] invalidated as content passes beneath floating glass bars.
 */
@Composable
fun rememberFloatingScrollProgress(
    scrollState: ScrollState,
    threshold: Dp = 64.dp,
): Float {
    val density = LocalDensity.current
    val backdropState = LocalGlassBackdropState.current
    val thresholdPx = remember(density, threshold) {
        with(density) { threshold.toPx().coerceAtLeast(1f) }
    }
    val progress by remember(scrollState, thresholdPx) {
        derivedStateOf {
            calculateScrollProgress(
                firstVisibleIndex = 0,
                firstVisibleOffsetPx = scrollState.value,
                thresholdPx = thresholdPx,
            )
        }
    }
    LaunchedEffect(scrollState, backdropState) {
        if (backdropState == null) return@LaunchedEffect
        snapshotFlow { scrollState.value }
            .distinctUntilChanged()
            .collect {
                backdropState.invalidateBackdrop()
            }
    }
    return progress
}

internal val LocalScaffoldHandlesBottomHide = compositionLocalOf { false }

/**
 * Layer 3 same-window overlay entry hosted by [FloatingGlassScaffold].
 *
 * Rendering anchored menus in the scaffold's own window lets [GlassSurface] sample the live
 * Layer 0 [GlassBackdropState] directly behind the menu for real Glass blur and LiquidGlass refraction.
 */
internal class AuraSpatialOverlayEntry(
    val id: Any,
    val onDismissRequest: () -> Unit,
    val content: @Composable (hostOriginInRoot: Offset, hostSize: IntSize) -> Unit,
)

internal class AuraSpatialOverlayHost {
    val entries = mutableStateListOf<AuraSpatialOverlayEntry>()

    fun set(entry: AuraSpatialOverlayEntry) {
        val index = entries.indexOfFirst { it.id == entry.id }
        if (index >= 0) {
            entries[index] = entry
        } else {
            entries.add(entry)
        }
    }

    fun remove(id: Any) {
        entries.removeAll { it.id == id }
    }
}

internal val LocalAuraOverlayHost = compositionLocalOf<AuraSpatialOverlayHost?> { null }

/** Scroll distance over which the top fading edge reaches full strength. */
private val TopEdgeFadeRamp = 24.dp

/**
 * Top fading edge (iOS `ScrollEdgeEffectStyle.soft`): masks the content's alpha so it is invisible
 * under the status bar and ramps back to full opacity at [fadeHeight]. Being an alpha mask rather than
 * a colour veil, it reads the same over any background, photo or card in Light and Dark.
 * [progress] (`0f` = off, `1f` = full) is read in the draw phase, so scrolling only redraws.
 */
internal fun Modifier.scrollEdgeFade(
    fadeHeight: Dp,
    statusBarHeight: Dp,
    progress: () -> Float,
): Modifier = this
    .graphicsLayer {
        // DstIn needs its own offscreen buffer; skip the cost while the fade is off.
        compositingStrategy = if (progress() > 0.001f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
    }
    .drawWithContent {
        drawContent()
        val p = progress().coerceIn(0f, 1f)
        val fadePx = fadeHeight.toPx().coerceAtMost(size.height)
        if (p <= 0.001f || fadePx <= 0f) return@drawWithContent
        val statusFraction = (statusBarHeight.toPx() / fadePx).coerceIn(0f, 1f)

        fun maskAlpha(visible: Float) = Color.Black.copy(alpha = 1f - p * (1f - visible))

        drawRect(
            brush = Brush.verticalGradient(
                0f to maskAlpha(0f),
                statusFraction to maskAlpha(0f),
                (statusFraction + (1f - statusFraction) * 0.55f) to maskAlpha(0.55f),
                1f to maskAlpha(1f),
                endY = fadePx,
            ),
            size = Size(size.width, fadePx),
            blendMode = BlendMode.DstIn,
        )
    }

/**
 * Spatial 4-Layer Edge-to-Edge Scaffold:
 * - **Layer 0 (Base Canvas):** 100% full-bleed scrollable canvas recorded via [rememberGlassBackdropState]
 *   so floating bars see real scrolled content passing behind them.
 * - **Layer 1 (Edge Protection):** A top fading edge driven by content scroll offset (content dissolves under
 *   the status bar and top chrome) and a progressive bottom gradient scrim, without opaque cutouts.
 * - **Layer 2 (Floating Chrome):** [topBar] and [bottomBar] floating cleanly above Layer 0/1, with
 *   optional synchronized show/hide via [adaptiveBarState].
 * - **Layer 3 (Transient Overlay):** Full-screen tap-to-dismiss + Morphing [overlay] slot.
 *
 * Automatically computes bottom safe `contentPadding` (`islandHeight + navigationBars + bottomMargin + breathing`)
 * so final scrollable items clear the Floating Bottom Island cleanly.
 */
@Composable
fun FloatingGlassScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    bottomBar: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    overlay: @Composable BoxScope.(GlassBackdropState) -> Unit = {},
    overlayVisible: Boolean = false,
    onDismissOverlay: () -> Unit = {},
    hasBottomIsland: Boolean = true,
    bottomIslandHeight: Dp = 60.dp,
    bottomIslandMargin: Dp = 16.dp,
    snackbarHost: @Composable () -> Unit = {},
    containerColor: Color = AuraTheme.colors.background.primary,
    contentColor: Color = AuraTheme.colors.content.primary,
    adaptiveBarState: AuraAdaptiveBarState? = null,
    topBarClearance: Dp = if (adaptiveBarState != null) {
        if (AuraTheme.window.heightClass == AuraHeightClass.Compact) 48.dp else 112.dp
    } else {
        64.dp
    },
    dismissOverlayLabel: String = "Dismiss",
    content: @Composable (PaddingValues) -> Unit,
) {
    val colors = AuraTheme.colors
    val density = LocalDensity.current
    val backdropState = rememberGlassBackdropState()
    val overlayHost = remember { AuraSpatialOverlayHost() }
    var hostOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var hostSize by remember { mutableStateOf(IntSize.Zero) }
    val hasSpatialOverlay = overlayVisible || overlayHost.entries.isNotEmpty()

    LaunchedEffect(hasSpatialOverlay, adaptiveBarState) {
        adaptiveBarState?.updatePinnedFlags(menuOpen = hasSpatialOverlay)
    }

    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val contentPadding = PaddingValues(
        top = statusTopPadding + topBarClearance,
        bottom = if (hasBottomIsland) {
            calculateBottomIslandContentPadding(
                navBarBottomInset = navBottomPadding,
                islandHeight = bottomIslandHeight,
                bottomMargin = bottomIslandMargin,
                extraBreathing = 16.dp,
            )
        } else {
            navBottomPadding + 16.dp
        },
    )

    // iOS 26 ScrollEdgeEffectStyle.soft: pure background luminance veil in Light mode (no muddy gray shadow),
    // subtle deep scrim blend in Dark mode.
    val edgeScrimBase = if (colors.isDark) {
        lerp(
            start = containerColor,
            stop = colors.interaction.scrim.copy(alpha = 1f),
            fraction = 0.22f,
        )
    } else {
        containerColor
    }

    val isMinimizeMode = adaptiveBarState?.minimizeOnScrollDown == true
    val topFadeHeight = statusTopPadding + maxOf(topBarClearance, 64.dp) + 28.dp
    val bottomHideFraction = if (isMinimizeMode) {
        0f
    } else {
        adaptiveBarState?.hideFraction?.coerceIn(0f, 1f) ?: 0f
    }
    val bottomMinimizeFraction = adaptiveBarState?.minimizeFraction?.coerceIn(0f, 1f) ?: 0f
    val bottomHideTravelPx = remember(density, navBottomPadding, bottomIslandHeight, bottomIslandMargin) {
        with(density) { (navBottomPadding + bottomIslandHeight + bottomIslandMargin + 24.dp).toPx() }
    }

    ProvideAuraContentColorTextStyle(
        contentColor = contentColor,
        textStyle = AuraTheme.typography.bodyMedium,
    ) {
        CompositionLocalProvider(
            LocalGlassBackdropState provides backdropState,
            LocalAuraAdaptiveBarState provides adaptiveBarState,
            LocalScaffoldHandlesBottomHide provides (adaptiveBarState != null && !isMinimizeMode),
            LocalAuraOverlayHost provides overlayHost,
        ) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coords ->
                        val origin = coords.positionInRoot()
                        if (hostOriginInRoot != origin) hostOriginInRoot = origin
                        if (hostSize != coords.size) hostSize = coords.size
                    }
                    .background(containerColor)
                    .then(
                        if (adaptiveBarState != null) {
                            Modifier.nestedScroll(adaptiveBarState.nestedScrollConnection)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                // Layer 0: Base Edge-to-Edge Scrollable Canvas (captured for real blur/refraction)
                // The container colour is painted inside the captured layer. Painted only on the outer
                // Box, the sampled copy had a transparent base, so a blurred copy could not cover the
                // sharp original and content behind the chrome stayed readable through the glass.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .glassBackdropSource(backdropState)
                        .background(containerColor),
                ) {
                    // Layer 1 (top): fading edge. Content dissolves into the container colour under the
                    // status bar and the top chrome instead of sliding beneath them at full strength.
                    // It is driven by the content's own scroll offset, not by the bar's morph: the bar
                    // settles back to docked when a short scroll is released (FAB-06), while the content
                    // stays scrolled under the status bar. The mask sits inside the captured layer so the
                    // glass copy and the original fade together.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .scrollEdgeFade(
                                fadeHeight = topFadeHeight,
                                statusBarHeight = statusTopPadding,
                                progress = {
                                    if (adaptiveBarState == null) {
                                        1f
                                    } else {
                                        val rampPx = with(density) { TopEdgeFadeRamp.toPx() }
                                        (adaptiveBarState.scrollOffsetPx / rampPx).coerceIn(0f, 1f)
                                    }
                                },
                            ),
                    ) {
                        content(contentPadding)
                    }
                }

                // Layer 1 (bottom): Progressive Edge Scrim (protects floating chrome contrast without cutting opaque slabs)
                // ScrollEdgeEffectStyle.soft veil (0 → 0.45 → 0.90) under the bottom island.
                val edgePeakAlpha = if (colors.isDark) {
                    (AuraTheme.elevation.level3.scrimAlpha * 2.1f).coerceIn(0f, 0.88f)
                } else {
                    (AuraTheme.elevation.level3.scrimAlpha * 2.2f).coerceIn(0f, 0.90f)
                }
                val edgeMidAlpha = if (colors.isDark) {
                    (AuraTheme.elevation.level1.scrimAlpha * 2.2f).coerceIn(0f, 0.42f)
                } else {
                    (AuraTheme.elevation.level1.scrimAlpha * 2.4f).coerceIn(0f, 0.45f)
                }
                if (hasBottomIsland && (1f - bottomHideFraction) > 0.01f) {
                    val bottomScrimAlpha = ((1f - bottomHideFraction) * (1f - 0.25f * bottomMinimizeFraction)).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(navBottomPadding + bottomIslandHeight + bottomIslandMargin + 32.dp)
                            .graphicsLayer { alpha = bottomScrimAlpha }
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.35f to edgeScrimBase.copy(alpha = edgeMidAlpha),
                                    1f to edgeScrimBase.copy(alpha = edgePeakAlpha * 0.9f),
                                ),
                            ),
                    )
                }

                // Layer 2: Floating Chrome (Top Pill Bar & Bottom Island synchronized in same frame)
                topBar(backdropState)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (adaptiveBarState != null && !isMinimizeMode) {
                                translationY = bottomHideTravelPx * bottomHideFraction
                                alpha = (1f - bottomHideFraction).coerceIn(0f, 1f)
                            }
                        }
                        .navigationBarsPadding(),
                ) {
                    bottomBar(backdropState)
                }

                // Layer 2/3: Snackbar host clearing bottom navigation chrome and insets
                val effectiveIslandHeight = bottomIslandHeight - (12.dp * bottomMinimizeFraction)
                val visibleBottomHeight = if (hasBottomIsland) {
                    (effectiveIslandHeight + bottomIslandMargin) * (1f - bottomHideFraction)
                } else {
                    0.dp
                }
                val snackbarBottomOffset = navBottomPadding + visibleBottomHeight
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = snackbarBottomOffset),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    snackbarHost()
                }

                // Layer 3: Transient Overlay Scrim + Morphing Popover Layer
                if (overlayVisible) {
                    val dismissInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                colors.interaction.scrim.copy(
                                    alpha = AuraTheme.elevation.level1.scrimAlpha,
                                ),
                            )
                            // Screen readers announce the scrim as a labelled dismiss button.
                            .clickable(
                                interactionSource = dismissInteraction,
                                indication = null,
                                onClickLabel = dismissOverlayLabel,
                                role = Role.Button,
                                onClick = onDismissOverlay,
                            )
                            .semantics { contentDescription = dismissOverlayLabel },
                    )
                }
                overlay(backdropState)

                // Layer 3: Same-window anchored spatial overlays (e.g. AuraDropdownMenu)
                overlayHost.entries.forEach { entry ->
                    val focusRequester = remember(entry.id) { FocusRequester() }
                    LaunchedEffect(entry.id) {
                        runCatching { focusRequester.requestFocus() }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(focusRequester)
                            .focusable()
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyUp &&
                                    (event.key == Key.Back || event.key == Key.Escape)
                                ) {
                                    entry.onDismissRequest()
                                    true
                                } else {
                                    false
                                }
                            },
                    ) {
                        val entryDismissInteraction = remember(entry.id) { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = entryDismissInteraction,
                                    indication = null,
                                    onClick = entry.onDismissRequest,
                                ),
                        )
                        entry.content(hostOriginInRoot, hostSize)
                    }
                }
            }
        }
    }
}
