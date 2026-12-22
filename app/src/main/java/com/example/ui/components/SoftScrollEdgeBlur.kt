package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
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
 * Shared tuning defaults for FiveLight's bottom progressive backdrop blur below the navigation dock.
 *
 * The top progressive backdrop blur has been separated into `TopProgressiveBackdropBlur.kt` so this
 * working bottom blur implementation remains completely isolated and untouched.
 */
object SoftScrollEdgeBlurDefaults {
    val BottomTransitionHeight: Dp = 72.dp
    val BottomMaxBlurRadius: Dp = 16.dp

    /**
     * C2-continuous quintic smootherstep (`6t^5 - 15t^4 + 10t^3`).
     */
    val SmoothFalloffEasing: Easing = Easing { fraction ->
        smootherStep(fraction)
    }

    /**
     * Smooth ease-in curve (`t^2`) for the bottom strip below the navigation dock so blur stays
     * crystal clear right under the dock and visibly deepens all the way to the screen edge.
     */
    val BottomProgressiveEasing: Easing = Easing { fraction ->
        val t = fraction.coerceIn(0f, 1f)
        t * t
    }
}

private fun smootherStep(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

/**
 * Builds a C2-continuous vertical alpha mask for `BlendMode.DstIn` compositing of a blurred
 * backdrop layer over sharp scrolling content.
 */
private fun buildVerticalAlphaMask(
    fadeStartFraction: Float,
    fadeEndFraction: Float,
    startAlpha: Float,
    endAlpha: Float,
    steps: Int = 10
): Brush {
    val safeStart = fadeStartFraction.coerceIn(0f, 1f)
    val safeEnd = fadeEndFraction.coerceIn(safeStart, 1f)
    val stops = ArrayList<Pair<Float, Color>>(steps + 3)

    if (safeStart > 0f) {
        stops.add(0f to Color.White.copy(alpha = startAlpha))
    }

    if (safeEnd > safeStart) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val pos = safeStart + (safeEnd - safeStart) * u
            val eased = smootherStep(u)
            val alpha = startAlpha + (endAlpha - startAlpha) * eased
            stops.add(pos to Color.White.copy(alpha = alpha.coerceIn(0f, 1f)))
        }
    } else {
        stops.add(safeStart to Color.White.copy(alpha = endAlpha))
    }

    if (safeEnd < 1f) {
        stops.add(1f to Color.White.copy(alpha = endAlpha))
    }

    return Brush.verticalGradient(colorStops = stops.toTypedArray())
}

/**
 * Non-interactive bottom scroll-edge progressive backdrop blur confined strictly to the
 * empty space between the bottom edge of the floating navigation dock and the bottom edge
 * of the screen.
 *
 * - Upper boundary (`y = 0`): aligned precisely with the measured bottom edge of the dock;
 *   completely clear (`0dp` blur, `0` alpha) so it never forms a seam or extends upward into it.
 * - Lower boundary (`y = regionHeight`): bottom edge of the display, smoothly deepening
 *   to [maxBlurRadius] through the empty space and system gesture/navigation area.
 * - Clipped strictly to `[0, regionHeight]` via `clipToBounds()` so blur can never bleed upward
 *   behind or across the bottom navigation dock.
 */
@Composable
fun BottomScrollEdgeProgressiveBlur(
    hazeState: HazeState,
    regionHeight: Dp,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.BottomMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    easing: Easing = SoftScrollEdgeBlurDefaults.BottomProgressiveEasing
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return

    val safeRegionHeight = regionHeight.coerceAtLeast(0.dp)
    if (safeRegionHeight <= 0.dp) return

    val density = LocalDensity.current
    val regionHeightPx = with(density) { safeRegionHeight.toPx() }
    if (regionHeightPx <= 0f) return

    // Preserve full maxBlurRadius on normal dock margins (>= ~36dp) while scaling gracefully
    // if a layout reports a very tight gap below the dock.
    val effectiveMaxBlurRadius = minOf(maxBlurRadius, safeRegionHeight * 0.45f)
    val effectiveMaxBlurRadiusPx = with(density) { effectiveMaxBlurRadius.toPx() }

    // Cancel Haze 1.0.2's unshifted mask vs padded GraphicsLayer contentOffset on API 33+.
    // Without this shift, a ~16dp blur across a ~48dp bottom strip starts ~33% blurred at the
    // dock edge and saturates flat at 100% blur ~16dp before the bottom edge.
    val shaderOffsetYPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        effectiveMaxBlurRadiusPx
    } else {
        0f
    }

    val hazeStyle = remember(backgroundColor, effectiveMaxBlurRadius) {
        HazeStyle(
            backgroundColor = backgroundColor,
            tints = emptyList(),
            blurRadius = effectiveMaxBlurRadius,
            noiseFactor = 0f,
            fallbackTint = HazeTint.Unspecified
        )
    }

    val progressive = remember(regionHeightPx, shaderOffsetYPx, easing) {
        HazeProgressive.verticalGradient(
            easing = easing,
            startY = shaderOffsetYPx,
            startIntensity = 0f,
            endY = regionHeightPx + shaderOffsetYPx,
            endIntensity = 1f,
            preferPerformance = false
        )
    }

    // Keep the edge directly under the dock completely crisp and feather blur alpha in smoothly
    // past the BLUR_SKSL radius = 1.0px onset (~t = 0.22..0.28 for t^2 across 2.0x-3.5x displays).
    val alphaMaskBrush = remember {
        buildVerticalAlphaMask(
            fadeStartFraction = 0.22f,
            fadeEndFraction = 0.72f,
            startAlpha = 0f,
            endAlpha = 1f
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(safeRegionHeight)
            .clipToBounds()
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = alphaMaskBrush,
                    blendMode = BlendMode.DstIn
                )
            }
            .hazeChild(
                state = hazeState,
                style = hazeStyle
            ) {
                this.progressive = progressive
            }
            .testTag("bottom_scroll_edge_blur")
    )
}
