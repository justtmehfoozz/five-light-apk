package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild

/**
 * Shared tuning defaults for FiveLight's soft progressive backdrop blur at scroll edges.
 *
 * Uses Haze 1.0.2's hardware-accelerated progressive blur pipeline:
 * - Android 13+ (API 33+): two-pass separable AGSL RuntimeShader (per-pixel variable blur radius).
 * - Android 12/12L (API 31-32): graduated multi-band RenderEffect blur layers.
 * - Android 8-11 (API 26-30): skipped completely so the existing edge vignette serves as a clean fallback.
 */
object SoftScrollEdgeBlurDefaults {
    val TopTransitionHeight: Dp = 80.dp
    val TopMaxBlurRadius: Dp = 18.dp

    val BottomTransitionHeight: Dp = 72.dp
    val BottomMaxBlurRadius: Dp = 16.dp

    val HomeStatusBarTransitionHeight: Dp = 56.dp
    val HomeStatusBarMaxBlurRadius: Dp = 14.dp

    /**
     * Smooth zero-slope ease curve matching natural optical falloff:
     * - 0% (header/dock edge): 100% blur radius
     * - 25%: ~85% blur radius
     * - 50%: ~50% blur radius
     * - 75%: ~15% blur radius
     * - 100%: 0% blur radius (sharp content, zero visible boundary)
     */
    val SmoothFalloffEasing: Easing = CubicBezierEasing(0.37f, 0.0f, 0.63f, 1.0f)
}

/**
 * Non-interactive top scroll-edge progressive backdrop blur anchored to the bottom boundary
 * of a fixed top header (or status bar when scrolled on Home).
 *
 * Region [0, anchorHeight] is blurred uniformly at [maxBlurRadius] so content visible behind
 * the status bar and between floating glass header controls blends cleanly without a hard seam.
 * Region [anchorHeight, anchorHeight + transitionHeight] eases continuously from [maxBlurRadius]
 * down to 0dp so content beyond the transition remains completely sharp.
 *
 * Place immediately above the `.haze(state = hazeState)` scrolling content and below the fixed
 * header so foreground header controls, icons, and typography remain completely sharp.
 */
@Composable
fun TopScrollEdgeProgressiveBlur(
    hazeState: HazeState,
    anchorHeight: Dp,
    modifier: Modifier = Modifier,
    transitionHeight: Dp = SoftScrollEdgeBlurDefaults.TopTransitionHeight,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.TopMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    easing: Easing = SoftScrollEdgeBlurDefaults.SmoothFalloffEasing,
    alphaProvider: (() -> Float)? = null
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val density = LocalDensity.current
    val safeAnchorHeight = anchorHeight.coerceAtLeast(0.dp)
    val safeTransitionHeight = transitionHeight.coerceAtLeast(1.dp)
    val totalHeight = safeAnchorHeight + safeTransitionHeight

    val anchorHeightPx = with(density) { safeAnchorHeight.toPx() }
    val totalHeightPx = with(density) { totalHeight.toPx() }

    val hazeStyle = remember(backgroundColor, maxBlurRadius) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tints = emptyList(),
            blurRadius = maxBlurRadius,
            noiseFactor = 0f,
            fallbackTint = HazeTint.Unspecified
        )
    }

    val progressive = remember(anchorHeightPx, totalHeightPx, easing) {
        HazeProgressive.verticalGradient(
            easing = easing,
            startY = anchorHeightPx,
            startIntensity = 1f,
            endY = totalHeightPx,
            endIntensity = 0f,
            preferPerformance = false
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .then(
                if (alphaProvider != null) {
                    Modifier.graphicsLayer {
                        alpha = alphaProvider().coerceIn(0f, 1f)
                    }
                } else {
                    Modifier
                }
            )
            .hazeChild(
                state = hazeState,
                style = hazeStyle
            ) {
                this.progressive = progressive
            }
            .testTag("top_scroll_edge_blur")
    )
}

/**
 * Non-interactive bottom scroll-edge progressive backdrop blur confined strictly to the
 * empty space between the bottom edge of the floating navigation dock and the bottom edge
 * of the screen.
 *
 * - Upper boundary (`y = 0`): aligned precisely with the measured bottom edge of the dock;
 *   blur intensity starts at 0dp so it never cuts sharply against the dock or extends upward into it.
 * - Lower boundary (`y = regionHeight`): bottom edge of the display, smoothly reaching
 *   [maxBlurRadius] through the empty space and system gesture/navigation area.
 * - Clipped strictly to `[0, regionHeight]` via `clipToBounds()` so blur can never bleed upward
 *   behind or across the bottom navigation dock.
 *
 * Place immediately above the `.haze(state = hazeState)` content container and below
 * `FiveLightEdgeVignette()` / `SereneBottomNavBar()`.
 */
@Composable
fun BottomScrollEdgeProgressiveBlur(
    hazeState: HazeState,
    regionHeight: Dp,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.BottomMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    easing: Easing = SoftScrollEdgeBlurDefaults.SmoothFalloffEasing
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val safeRegionHeight = regionHeight.coerceAtLeast(0.dp)
    if (safeRegionHeight <= 0.dp) return

    val density = LocalDensity.current
    val regionHeightPx = with(density) { safeRegionHeight.toPx() }
    if (regionHeightPx <= 0f) return

    val hazeStyle = remember(backgroundColor, maxBlurRadius) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tints = emptyList(),
            blurRadius = maxBlurRadius,
            noiseFactor = 0f,
            fallbackTint = HazeTint.Unspecified
        )
    }

    val progressive = remember(regionHeightPx, easing) {
        HazeProgressive.verticalGradient(
            easing = easing,
            startY = 0f,
            startIntensity = 0f,
            endY = regionHeightPx,
            endIntensity = 1f,
            preferPerformance = false
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(safeRegionHeight)
            .clipToBounds()
            .hazeChild(
                state = hazeState,
                style = hazeStyle
            ) {
                this.progressive = progressive
            }
            .testTag("bottom_scroll_edge_blur")
    )
}
