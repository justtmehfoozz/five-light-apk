package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.pow

/**
 * Defaults for FiveLight's standalone top progressive backdrop blur.
 *
 * Completely independent of Haze's `BLUR_SKSL` shader and `BottomScrollEdgeProgressiveBlur`.
 * Captures the live scrolling content once, blurs a single padded top strip using Skia's native
 * `RenderEffect.createBlurEffect` with the existing maximum sigma, and composites it over the
 * sharp source through one continuous vertical alpha mask clipped strictly to the 25dp transition.
 */
object TopProgressiveBackdropBlurDefaults {
    /** Exact transition length below fixed headers. */
    val TransitionHeight: Dp = 25.dp

    /**
     * Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect` (~20dp CSS/iOS blur).
     * Preserved unchanged.
     */
    val MaxBlurRadius: Dp = 10.dp

    /** Separate status-bar transition used by Home (no fixed header below the status bar). */
    val HomeStatusBarTransitionHeight: Dp = 72.dp
    val HomeStatusBarMaxBlurRadius: Dp = 8.dp
}

/**
 * Gradual ease-in blur contribution curve where `s = 0f` is the far sharp edge (25dp below the
 * header) and `s = 1f` is the header bottom (`0dp`):
 *
 * `intensity = smoothstep(0, 1, s^1.8)`
 *
 * Values across the 25dp transition:
 * - `25.0dp` (`s = 0.0`): `0.000` (completely sharp, zero slope)
 * - `22.5dp` (`s = 0.1`): `0.001` (imperceptible onset)
 * - `20.0dp` (`s = 0.2`): `0.009` (whisper-soft, text remains clear)
 * - `17.5dp` (`s = 0.3`): `0.036` (very subtle early softening)
 * - `15.0dp` (`s = 0.4`): `0.097` (gentle rise)
 * - `12.5dp` (`s = 0.5`): `0.200` (subtle midpoint)
 * - `10.0dp` (`s = 0.6`): `0.350` (progressive development)
 * - ` 7.5dp` (`s = 0.7`): `0.539` (medium blur develops late)
 * - ` 5.0dp` (`s = 0.8`): `0.744` (smooth late build)
 * - ` 2.5dp` (`s = 0.9`): `0.921` (eases into header)
 * - ` 0.0dp` (`s = 1.0`): `1.000` (full 10dp sigma at header bottom, zero slope)
 */
private fun topScrollEdgeIntensity(s: Float): Float {
    val t = s.coerceIn(0f, 1f)
    val powered = t.toDouble().pow(1.8).toFloat().coerceIn(0f, 1f)
    return (powered * powered * (3f - 2f * powered)).coerceIn(0f, 1f)
}

/**
 * Builds one continuous vertical `DstIn` alpha mask mapped explicitly to `[0f, totalHeightPx]`:
 * - `[0f, anchorHeightPx]` (behind the fixed header): opaque (`alpha = 1f`) so the header backdrop
 *   receives full blur contribution.
 * - `[anchorHeightPx, totalHeightPx]` (exact `25dp` transition region): 32 high-resolution stops
 *   sampled smoothly from [topScrollEdgeIntensity] (`1f` at header down to `0f` at far edge).
 *
 * Replacing five piecewise-masked blur layers with one continuous mask eliminates the C0-only
 * derivative kinks / Mach bands where adjacent blur levels previously handed off.
 */
private fun buildTopContinuousAlphaMask(
    anchorHeightPx: Float,
    transitionHeightPx: Float,
    totalHeightPx: Float,
    steps: Int = 32
): Brush {
    val safeTotal = totalHeightPx.coerceAtLeast(1f)
    val clampedAnchor = anchorHeightPx.coerceIn(0f, safeTotal)
    val anchorStop = (clampedAnchor / safeTotal).coerceIn(0f, 1f)

    val stops = ArrayList<Pair<Float, Color>>(steps + 2)
    if (anchorStop > 0f) {
        stops.add(0f to Color.White)
    }

    if (transitionHeightPx > 0.001f && anchorStop < 1f) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat() // 0 = header edge, 1 = far sharp edge
            val y = clampedAnchor + (safeTotal - clampedAnchor) * u
            val pos = (y / safeTotal).coerceIn(0f, 1f)
            val s = 1f - u // 1 = header edge, 0 = far sharp edge
            val alpha = topScrollEdgeIntensity(s)
            stops.add(pos to Color.White.copy(alpha = alpha))
        }
    } else {
        stops.add(anchorStop to Color.White)
        stops.add(1f to Color.White.copy(alpha = 0f))
    }

    return Brush.verticalGradient(
        colorStops = stops.toTypedArray(),
        startY = 0f,
        endY = safeTotal
    )
}

/**
 * Wraps a screen's scrolling content and renders a continuous, single-pass progressive Gaussian
 * backdrop blur anchored at the top edge beneath the fixed header.
 *
 * Place the fixed floating header (which can continue using Haze glass independently) as a
 * sibling *after* this container so header icons, text, and glass surfaces remain crisp above
 * the scroll-edge blur.
 *
 * On Android 8–11 (API < 31), renders [content] directly with zero overhead so the existing edge
 * vignette provides a clean fallback.
 */
@Composable
fun TopProgressiveBlurContainer(
    anchorHeight: Dp,
    modifier: Modifier = Modifier,
    transitionHeight: Dp = TopProgressiveBackdropBlurDefaults.TransitionHeight,
    maxBlurRadius: Dp = TopProgressiveBackdropBlurDefaults.MaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    alphaProvider: (() -> Float)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        Box(modifier = modifier.fillMaxSize(), content = content)
        return
    }

    val density = LocalDensity.current
    val graphicsContext = LocalGraphicsContext.current

    val safeAnchorHeight = anchorHeight.coerceAtLeast(0.dp)
    val safeTransitionHeight = transitionHeight.coerceAtLeast(1.dp)
    val safeMaxBlurRadius = maxBlurRadius.coerceAtLeast(1.dp)
    val totalHeight = safeAnchorHeight + safeTransitionHeight

    val anchorHeightPx = with(density) { safeAnchorHeight.toPx() }
    val totalHeightPx = with(density) { totalHeight.toPx() }
    val maxBlurRadiusPx = with(density) { safeMaxBlurRadius.toPx() }

    val sourceLayer = remember(graphicsContext) {
        graphicsContext.createGraphicsLayer()
    }
    val blurLayer = remember(graphicsContext) {
        graphicsContext.createGraphicsLayer()
    }

    DisposableEffect(graphicsContext, sourceLayer, blurLayer) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            graphicsContext.releaseGraphicsLayer(blurLayer)
        }
    }

    // Configure the single native Skia Gaussian blur RenderEffect using the preserved max sigma.
    remember(blurLayer, maxBlurRadiusPx) {
        val sigmaPx = maxBlurRadiusPx.coerceAtLeast(0.5f)
        blurLayer.renderEffect = RenderEffect.createBlurEffect(
            sigmaPx,
            sigmaPx,
            Shader.TileMode.CLAMP
        ).asComposeRenderEffect()
        true
    }

    val layerPaint = remember { Paint() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val widthInt = size.width.toInt()
                val heightInt = size.height.toInt()
                val clampedTotalHeightPx = totalHeightPx.coerceAtMost(size.height)
                val effectiveAnchorPx = anchorHeightPx.coerceAtMost(clampedTotalHeightPx)
                val effectiveTransitionPx = (clampedTotalHeightPx - effectiveAnchorPx).coerceAtLeast(0f)

                // Internal blur sampling region is padded past Skia's ~3.0x sigma Gaussian kernel
                // support so real scrolling pixels are sampled cleanly beyond the visible boundary.
                // Only the final composited output is clipped to clampedTotalHeightPx (anchor + 25dp).
                val padPx = maxBlurRadiusPx * 3.0f
                val stripHeightInt = ceil((clampedTotalHeightPx + padPx).coerceAtMost(size.height))
                    .toInt()
                    .coerceAtLeast(1)

                val fullSize = IntSize(widthInt.coerceAtLeast(1), heightInt.coerceAtLeast(1))
                val stripSize = IntSize(widthInt.coerceAtLeast(1), stripHeightInt)
                val clipBounds = Rect(0f, 0f, size.width, clampedTotalHeightPx)
                val maskSize = Size(size.width, clampedTotalHeightPx)
                val alphaMask = buildTopContinuousAlphaMask(
                    anchorHeightPx = effectiveAnchorPx,
                    transitionHeightPx = effectiveTransitionPx,
                    totalHeightPx = clampedTotalHeightPx
                )

                onDrawWithContent {
                    val resolvedAlpha = alphaProvider?.invoke()?.coerceIn(0f, 1f) ?: 1f

                    if (resolvedAlpha <= 0.001f || widthInt <= 0 || heightInt <= 0 || clampedTotalHeightPx <= 1f) {
                        drawContent()
                        return@onDrawWithContent
                    }

                    // 1. Capture the live scrolling content once (also updates HazeState for the header).
                    sourceLayer.record(size = fullSize) {
                        this@onDrawWithContent.drawContent()
                    }

                    // 2. Render the crisp scrolling source directly to screen.
                    drawLayer(sourceLayer)

                    // 3. Record a padded strip into the single native Skia blur GraphicsLayer so
                    //    Gaussian filtering never runs out of real neighbouring pixels at 25dp.
                    blurLayer.record(size = stripSize) {
                        drawRect(color = backgroundColor)
                        drawLayer(sourceLayer)
                    }

                    // 4. Composite the blurred layer over the sharp source through one continuous
                    //    vertical DstIn mask, clipped strictly to [0, anchorHeight + 25dp].
                    layerPaint.alpha = resolvedAlpha
                    drawContext.canvas.saveLayer(clipBounds, layerPaint)
                    try {
                        drawContext.canvas.clipRect(clipBounds)
                        drawLayer(blurLayer)
                        drawRect(
                            brush = alphaMask,
                            topLeft = Offset.Zero,
                            size = maskSize,
                            blendMode = BlendMode.DstIn
                        )
                    } finally {
                        drawContext.canvas.restore()
                    }
                }
            },
        content = content
    )
}
