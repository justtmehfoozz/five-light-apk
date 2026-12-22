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

/**
 * Defaults for FiveLight's standalone top progressive backdrop blur.
 *
 * Completely independent of Haze's `BLUR_SKSL` shader and `BottomScrollEdgeProgressiveBlur`.
 * Builds a continuous multi-level hardware Gaussian pyramid directly via Compose `GraphicsLayer`
 * and Skia's native `RenderEffect.createBlurEffect`, eliminating integer loop banding, `sigma`
 * cutoff lines, and layer-offset misalignment.
 */
object TopProgressiveBackdropBlurDefaults {
    /** Default transition length below fixed headers. */
    val TransitionHeight: Dp = 100.dp

    /**
     * Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect` (~20dp CSS/iOS blur).
     * Previously 18dp sigma behaved like a ~36dp blur and saturated the transition far too early.
     */
    val MaxBlurRadius: Dp = 10.dp

    /** Shorter transition for Home because there is no fixed header below the status bar. */
    val HomeStatusBarTransitionHeight: Dp = 72.dp
    val HomeStatusBarMaxBlurRadius: Dp = 8.dp
}

private data class BlurLevelSpec(
    val radiusFraction: Float,
    /** Normalized position in [0, 1] below header where this level holds full alpha (1f). */
    val fadeStart: Float,
    /** Normalized position in [0, 1] below header where this level reaches zero alpha (0f). */
    val fadeEnd: Float
)

/**
 * Four broadly overlapping native Skia Gaussian sigma levels blended back-to-front over the sharp
 * scrolling content across the full 100dp transition:
 * - Level 1 (0.10x = 1.0dp sigma): 0.50..1.00 (50dp wide feather to pure 0 at the bottom edge)
 * - Level 2 (0.25x = 2.5dp sigma): 0.30..0.78 (48dp wide gentle middle overlap)
 * - Level 3 (0.55x = 5.5dp sigma): 0.12..0.58 (46dp wide moderate-to-strong overlap)
 * - Level 4 (1.00x = 10.0dp sigma): 0.00..0.42 (42dp wide ramp reaching full sigma at the header)
 *
 * Effective perceived blur reaches exactly ~50% at the 50dp midpoint and tapers with C2
 * continuity (zero 1st and 2nd derivative) all the way to 0dp at 100dp.
 */
private val TOP_BLUR_LEVELS = listOf(
    BlurLevelSpec(radiusFraction = 0.10f, fadeStart = 0.50f, fadeEnd = 1.00f),
    BlurLevelSpec(radiusFraction = 0.25f, fadeStart = 0.30f, fadeEnd = 0.78f),
    BlurLevelSpec(radiusFraction = 0.55f, fadeStart = 0.12f, fadeEnd = 0.58f),
    BlurLevelSpec(radiusFraction = 1.00f, fadeStart = 0.00f, fadeEnd = 0.42f)
)

private fun topSmootherStep(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

/**
 * Builds a C2-continuous vertical alpha mask mapped explicitly to `[0f, totalHeightPx]`:
 * - `[0, anchorHeightPx]`: fully opaque (`alpha = 1f`) behind the status bar and fixed header.
 * - `[anchorHeightPx + fadeStart * transitionHeightPx, anchorHeightPx + fadeEnd * transitionHeightPx]`:
 *   smooth quintic smootherstep transition from `1f` down to `0f`.
 * - Beyond `fadeEnd`: completely transparent (`alpha = 0f`), leaving underlying pixels untouched.
 */
private fun buildTopLevelAlphaMask(
    anchorHeightPx: Float,
    transitionHeightPx: Float,
    totalHeightPx: Float,
    fadeStartFraction: Float,
    fadeEndFraction: Float,
    steps: Int = 16
): Brush {
    val safeTotal = totalHeightPx.coerceAtLeast(1f)
    val startY = (anchorHeightPx + transitionHeightPx * fadeStartFraction).coerceIn(0f, safeTotal)
    val endY = (anchorHeightPx + transitionHeightPx * fadeEndFraction).coerceIn(startY, safeTotal)

    val startStop = (startY / safeTotal).coerceIn(0f, 1f)
    val endStop = (endY / safeTotal).coerceIn(startStop, 1f)

    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (startStop > 0f) {
        stops.add(0f to Color.White)
    }

    if (endStop > startStop) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val pos = startStop + (endStop - startStop) * u
            val alpha = (1f - topSmootherStep(u)).coerceIn(0f, 1f)
            stops.add(pos to Color.White.copy(alpha = alpha))
        }
    } else {
        stops.add(startStop to Color.Transparent)
    }

    if (endStop < 1f) {
        stops.add(1f to Color.Transparent)
    }

    return Brush.verticalGradient(
        colorStops = stops.toTypedArray(),
        startY = 0f,
        endY = safeTotal
    )
}

/**
 * Wraps a screen's scrolling content and renders a true, smooth, same-frame progressive Gaussian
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
    val transitionHeightPx = with(density) { safeTransitionHeight.toPx() }
    val totalHeightPx = with(density) { totalHeight.toPx() }
    val maxBlurRadiusPx = with(density) { safeMaxBlurRadius.toPx() }

    val sourceLayer = remember(graphicsContext) {
        graphicsContext.createGraphicsLayer()
    }
    val blurLayers = remember(graphicsContext) {
        List(TOP_BLUR_LEVELS.size) { graphicsContext.createGraphicsLayer() }
    }

    DisposableEffect(graphicsContext, sourceLayer, blurLayers) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            blurLayers.forEach { graphicsContext.releaseGraphicsLayer(it) }
        }
    }

    // Configure each native Skia Gaussian blur RenderEffect only when density or radius changes.
    remember(blurLayers, maxBlurRadiusPx) {
        TOP_BLUR_LEVELS.forEachIndexed { index, spec ->
            val radiusPx = (maxBlurRadiusPx * spec.radiusFraction).coerceAtLeast(0.5f)
            blurLayers[index].renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
        true
    }

    val levelMasks = remember(anchorHeightPx, transitionHeightPx, totalHeightPx) {
        TOP_BLUR_LEVELS.map { spec ->
            buildTopLevelAlphaMask(
                anchorHeightPx = anchorHeightPx,
                transitionHeightPx = transitionHeightPx,
                totalHeightPx = totalHeightPx,
                fadeStartFraction = spec.fadeStart,
                fadeEndFraction = spec.fadeEnd
            )
        }
    }

    val globalPaint = remember { Paint() }
    val levelPaint = remember { Paint() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val widthInt = size.width.toInt()
                val heightInt = size.height.toInt()
                val clampedTotalHeightPx = totalHeightPx.coerceAtMost(size.height)
                // Pad recording well past Skia's Gaussian tail (~2.5x sigma) so the blur never
                // clamps or creates a faint edge band near the end of the transition region.
                val padPx = maxBlurRadiusPx * 2.5f
                val stripHeightInt = ceil((clampedTotalHeightPx + padPx).coerceAtMost(size.height))
                    .toInt()
                    .coerceAtLeast(1)
                val fullSize = IntSize(widthInt.coerceAtLeast(1), heightInt.coerceAtLeast(1))
                val stripSize = IntSize(widthInt.coerceAtLeast(1), stripHeightInt)
                val clipBounds = Rect(0f, 0f, size.width, clampedTotalHeightPx)
                val maskSize = Size(size.width, clampedTotalHeightPx)

                onDrawWithContent {
                    val resolvedAlpha = alphaProvider?.invoke()?.coerceIn(0f, 1f) ?: 1f

                    if (resolvedAlpha <= 0.001f || widthInt <= 0 || heightInt <= 0 || clampedTotalHeightPx <= 1f) {
                        drawContent()
                        return@onDrawWithContent
                    }

                    // 1. Record the live scrolling frame once via CacheDrawScope.record
                    //    (whose ContentDrawScope receiver records directly into sourceLayer
                    //    and also updates HazeState for the glass header).
                    sourceLayer.record(size = fullSize) {
                        this@onDrawWithContent.drawContent()
                    }

                    // 2. Render the crisp scrolling content directly to the screen.
                    drawLayer(sourceLayer)

                    // 3. Record a padded top strip into each hardware Gaussian blur level so Skia
                    //    samples real scrolling pixels immediately below the transition boundary.
                    for (i in blurLayers.indices) {
                        blurLayers[i].record(size = stripSize) {
                            drawRect(color = backgroundColor)
                            drawLayer(sourceLayer)
                        }
                    }

                    // 4. Composite the overlapping blurred levels back-to-front using C2 DstIn masks,
                    //    clipped strictly to [0, clampedTotalHeightPx].
                    val useGlobalSaveLayer = resolvedAlpha < 0.999f

                    if (useGlobalSaveLayer) {
                        globalPaint.alpha = resolvedAlpha
                        drawContext.canvas.saveLayer(clipBounds, globalPaint)
                    } else {
                        drawContext.canvas.save()
                    }

                    try {
                        drawContext.canvas.clipRect(clipBounds)
                        for (i in blurLayers.indices) {
                            drawContext.canvas.saveLayer(clipBounds, levelPaint)
                            try {
                                drawLayer(blurLayers[i])
                                drawRect(
                                    brush = levelMasks[i],
                                    topLeft = Offset.Zero,
                                    size = maskSize,
                                    blendMode = BlendMode.DstIn
                                )
                            } finally {
                                drawContext.canvas.restore()
                            }
                        }
                    } finally {
                        drawContext.canvas.restore()
                    }
                }
            },
        content = content
    )
}
