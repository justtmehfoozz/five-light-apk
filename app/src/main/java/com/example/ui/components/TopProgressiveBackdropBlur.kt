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
    val TransitionHeight: Dp = 30.dp

    /**
     * Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect` (~20dp CSS/iOS blur).
     * Previously 18dp sigma behaved like a ~36dp blur and saturated the transition far too early.
     */
    val MaxBlurRadius: Dp = 10.dp

    /** Shorter transition for Home because there is no fixed header below the status bar. */
    val HomeStatusBarTransitionHeight: Dp = 72.dp
    val HomeStatusBarMaxBlurRadius: Dp = 8.dp
}

/**
 * Five native Skia Gaussian sigma fractions cross-faded back-to-front as an exact
 * partition-of-unity pyramid across the full transition height (e.g. 30dp):
 * - Level 1 (0.08x = 0.8dp sigma): whisper-soft onset leaving pure sharp pixels at the far edge
 * - Level 2 (0.20x = 2.0dp sigma): subtle atmospheric softening
 * - Level 3 (0.40x = 4.0dp sigma): balanced mid-transition blur
 * - Level 4 (0.68x = 6.8dp sigma): smooth build toward full softness
 * - Level 5 (1.00x = 10.0dp sigma): full existing intended sigma right at the fixed header
 *
 * Unlike independent overlapping `smootherstep` ramps (whose multiplicative `SrcOver` blending
 * compressed the effective sigma drop into the upper ~12dp with a peak slope of 0.87 dp/dp and a
 * visible frosted band near the top), solving exact partition-of-unity alphas between adjacent
 * sigma levels guarantees that effective blur follows [topScrollEdgeProgress] strictly
 * monotonically with peak slope 0.49 dp/dp and no intermediate shelf or discontinuity.
 */
private val TOP_BLUR_LEVEL_FRACTIONS = floatArrayOf(0.08f, 0.20f, 0.40f, 0.68f, 1.00f)

/**
 * Asymmetric C1 scroll-edge blur progression where `s = 0f` is the far sharp edge (e.g. 30dp below
 * the header) and `s = 1f` is the header bottom (`0dp`):
 * - Gradual whisper onset near `s = 0` (`30dp`), zero derivative at the sharp boundary.
 * - Unhurried, continuous expansion through the midpoint (~4.4dp effective sigma at 15dp).
 * - Smooth arrival at full `10.0dp` sigma at `s = 1` (`0dp`) without a hard cliff or band.
 */
private fun topScrollEdgeProgress(s: Float): Float {
    val t = s.coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return (smooth * (0.75f + 0.25f * t)).coerceIn(0f, 1f)
}

/**
 * Inverts the strictly monotonic [topScrollEdgeProgress] via binary search to locate the exact
 * normalized distance below the header where a given sigma fraction begins or finishes fading.
 */
private fun findNormalizedYForProgress(targetProgress: Float): Float {
    val target = targetProgress.coerceIn(0f, 1f)
    if (target <= 0f) return 1f
    if (target >= 1f) return 0f

    var lo = 0f
    var hi = 1f
    repeat(24) {
        val mid = (lo + hi) * 0.5f
        if (topScrollEdgeProgress(mid) < target) {
            lo = mid
        } else {
            hi = mid
        }
    }
    return (1f - (lo + hi) * 0.5f).coerceIn(0f, 1f)
}

/**
 * Builds an exact partition-of-unity vertical alpha mask mapped explicitly to `[0f, totalHeightPx]`
 * for level [levelIndex] in [TOP_BLUR_LEVEL_FRACTIONS]:
 * - Above `startY` (closer to the header): fully opaque (`alpha = 1f`), guaranteeing no sharp
 *   sub-pixel bleed beneath higher blur levels.
 * - Between `startY` and `endY`: 24 high-resolution samples solving exact back-to-front `SrcOver`
 *   cross-fade weights from `1f` down to `0f` against the adjacent lower sigma level (or sharp
 *   content for level 0).
 * - Below `endY`: completely transparent (`alpha = 0f`), leaving underlying pixels untouched.
 */
private fun buildTopLevelAlphaMask(
    levelIndex: Int,
    anchorHeightPx: Float,
    transitionHeightPx: Float,
    totalHeightPx: Float,
    steps: Int = 24
): Brush {
    val safeTotal = totalHeightPx.coerceAtLeast(1f)
    val prevFraction = if (levelIndex == 0) 0f else TOP_BLUR_LEVEL_FRACTIONS[levelIndex - 1]
    val currFraction = TOP_BLUR_LEVEL_FRACTIONS[levelIndex]
    val fractionSpan = (currFraction - prevFraction).coerceAtLeast(0.0001f)

    val fadeStartFraction = findNormalizedYForProgress(currFraction)
    val fadeEndFraction = findNormalizedYForProgress(prevFraction)

    val startY = (anchorHeightPx + transitionHeightPx * fadeStartFraction).coerceIn(0f, safeTotal)
    val endY = (anchorHeightPx + transitionHeightPx * fadeEndFraction).coerceIn(startY, safeTotal)

    val startStop = (startY / safeTotal).coerceIn(0f, 1f)
    val endStop = (endY / safeTotal).coerceIn(startStop, 1f)

    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (startStop > 0f) {
        stops.add(0f to Color.White)
    }

    if (endStop > startStop && transitionHeightPx > 0.001f) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val y = startY + (endY - startY) * u
            val pos = (y / safeTotal).coerceIn(0f, 1f)
            val s = 1f - ((y - anchorHeightPx) / transitionHeightPx).coerceIn(0f, 1f)
            val p = topScrollEdgeProgress(s)
            val alpha = ((p - prevFraction) / fractionSpan).coerceIn(0f, 1f)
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
        List(TOP_BLUR_LEVEL_FRACTIONS.size) { graphicsContext.createGraphicsLayer() }
    }

    DisposableEffect(graphicsContext, sourceLayer, blurLayers) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            blurLayers.forEach { graphicsContext.releaseGraphicsLayer(it) }
        }
    }

    // Configure each native Skia Gaussian blur RenderEffect only when density or radius changes.
    remember(blurLayers, maxBlurRadiusPx) {
        TOP_BLUR_LEVEL_FRACTIONS.forEachIndexed { index, radiusFraction ->
            val radiusPx = (maxBlurRadiusPx * radiusFraction).coerceAtLeast(0.5f)
            blurLayers[index].renderEffect = RenderEffect.createBlurEffect(
                radiusPx,
                radiusPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
        true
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
                val effectiveAnchorPx = anchorHeightPx.coerceAtMost(clampedTotalHeightPx)
                val effectiveTransitionPx = (clampedTotalHeightPx - effectiveAnchorPx).coerceAtLeast(0f)
                // Pad recording past Skia's full ~3.0x sigma Gaussian kernel support so the
                // blur never clamps or creates a faint edge band near the end of the transition.
                val padPx = maxBlurRadiusPx * 3.0f
                val stripHeightInt = ceil((clampedTotalHeightPx + padPx).coerceAtMost(size.height))
                    .toInt()
                    .coerceAtLeast(1)
                val fullSize = IntSize(widthInt.coerceAtLeast(1), heightInt.coerceAtLeast(1))
                val stripSize = IntSize(widthInt.coerceAtLeast(1), stripHeightInt)
                val clipBounds = Rect(0f, 0f, size.width, clampedTotalHeightPx)
                val maskSize = Size(size.width, clampedTotalHeightPx)
                val levelMasks = List(TOP_BLUR_LEVEL_FRACTIONS.size) { index ->
                    buildTopLevelAlphaMask(
                        levelIndex = index,
                        anchorHeightPx = effectiveAnchorPx,
                        transitionHeightPx = effectiveTransitionPx,
                        totalHeightPx = clampedTotalHeightPx
                    )
                }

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
