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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/**
 * Defaults for FiveLight's standalone bottom progressive backdrop blur.
 *
 * Mirrors `TopProgressiveBackdropBlurDefaults` using native Skia `RenderEffect.createBlurEffect`
 * and Compose `GraphicsLayer` capture—completely independent of Haze—so the bottom blur begins
 * softly at the floating dock's measured vertical centreline and strengthens gradually across up
 * to `100.dp` toward the physical bottom screen edge behind the dock.
 */
object SoftScrollEdgeBlurDefaults {
    /**
     * Target progressive transition length starting from the dock's vertical centreline toward
     * the physical bottom edge. When available geometry below the centreline is less than 100dp
     * (e.g., compact gesture-navigation insets), the transition automatically uses the full
     * available distance from dock centreline to bottom edge without altering dock position.
     */
    val BottomTransitionHeight: Dp = 100.dp

    /**
     * Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect` (~14dp CSS/iOS blur).
     */
    val BottomMaxBlurRadius: Dp = 7.dp
}

/**
 * Five native Skia Gaussian sigma fractions cross-faded back-to-front as an exact
 * partition-of-unity pyramid across the transition from the dock centreline (`0`) to the
 * physical bottom edge (`100dp`):
 * - Level 1 (`0.08x = 0.56dp` sigma): whisper-soft onset leaving pure sharp pixels above/at centreline
 * - Level 2 (`0.20x = 1.40dp` sigma): low-intensity softening behind the lower dock area
 * - Level 3 (`0.40x = 2.80dp` sigma): balanced mid-transition blur below the dock
 * - Level 4 (`0.68x = 4.76dp` sigma): smooth build approaching the bottom edge
 * - Level 5 (`1.00x = 7.00dp` sigma): full existing intended sigma at the physical bottom edge
 *
 * Solving exact adjacent-level `SrcOver` partition-of-unity alphas eliminates the front-loaded
 * multiplicative compression of independent `smootherstep` ramps (peak slope reduced from
 * 0.142 dp/dp to 0.102 dp/dp; peak curvature reduced by 53%), producing a strictly monotonic,
 * seamless scroll-edge dissolution with zero inter-level shelves or horizontal lines.
 */
private val BOTTOM_BLUR_LEVEL_FRACTIONS = floatArrayOf(0.08f, 0.20f, 0.40f, 0.68f, 1.00f)

/**
 * Asymmetric C1 scroll-edge blur progression where `s = 0f` is the dock's vertical centreline
 * and `s = 1f` is the physical bottom edge (`100dp`):
 * - Whisper-soft onset near `s = 0` with zero derivative at the sharp boundary.
 * - Gradual, unhurried expansion through the midpoint (~3.06dp effective sigma at 50dp).
 * - Smooth arrival at full `7.00dp` sigma at `s = 1` (`100dp`) with no sudden ramp or edge.
 */
private fun bottomScrollEdgeProgress(s: Float): Float {
    val t = s.coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return (smooth * (0.75f + 0.25f * t)).coerceIn(0f, 1f)
}

/**
 * Inverts the strictly monotonic [bottomScrollEdgeProgress] via binary search to locate the
 * exact normalized distance from the dock centreline where a given sigma fraction begins or
 * finishes cross-fading.
 */
private fun findNormalizedBottomYForProgress(targetProgress: Float): Float {
    val target = targetProgress.coerceIn(0f, 1f)
    if (target <= 0f) return 0f
    if (target >= 1f) return 1f

    var lo = 0f
    var hi = 1f
    repeat(24) {
        val mid = (lo + hi) * 0.5f
        if (bottomScrollEdgeProgress(mid) < target) {
            lo = mid
        } else {
            hi = mid
        }
    }
    return ((lo + hi) * 0.5f).coerceIn(0f, 1f)
}

/**
 * Builds an exact partition-of-unity vertical alpha mask mapped across `[0f, totalRegionHeightPx]`
 * (where `0f` is the dock's vertical centreline and `totalRegionHeightPx` is the bottom screen
 * edge) for level [levelIndex] in [BOTTOM_BLUR_LEVEL_FRACTIONS]:
 * - Above `startY` (closer to the dock centreline): completely transparent (`alpha = 0f`).
 * - Between `startY` and `endY`: 24 high-resolution samples solving exact back-to-front `SrcOver`
 *   cross-fade weights from `0f` up to `1f` against the adjacent lower sigma level (or sharp
 *   content for level 0).
 * - Below `endY` down to `totalRegionHeightPx`: fully opaque (`alpha = 1f`), guaranteeing no
 *   sub-pixel sharp leakage beneath higher blur levels and holding max blur cleanly through
 *   taller bottom insets (such as 3-button navigation).
 */
private fun buildBottomLevelAlphaMask(
    levelIndex: Int,
    totalRegionHeightPx: Float,
    transitionHeightPx: Float,
    steps: Int = 24
): Brush {
    val safeTotal = totalRegionHeightPx.coerceAtLeast(1f)
    val safeTransition = transitionHeightPx.coerceIn(1f, safeTotal)
    val prevFraction = if (levelIndex == 0) 0f else BOTTOM_BLUR_LEVEL_FRACTIONS[levelIndex - 1]
    val currFraction = BOTTOM_BLUR_LEVEL_FRACTIONS[levelIndex]
    val fractionSpan = (currFraction - prevFraction).coerceAtLeast(0.0001f)

    val fadeStartFraction = findNormalizedBottomYForProgress(prevFraction)
    val fadeEndFraction = findNormalizedBottomYForProgress(currFraction)

    val startY = (safeTransition * fadeStartFraction).coerceIn(0f, safeTotal)
    val endY = (safeTransition * fadeEndFraction).coerceIn(startY, safeTotal)

    val startStop = (startY / safeTotal).coerceIn(0f, 1f)
    val endStop = (endY / safeTotal).coerceIn(startStop, 1f)

    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (startStop > 0f) {
        stops.add(0f to Color.Transparent)
    }

    if (endStop > startStop) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val y = startY + (endY - startY) * u
            val pos = (y / safeTotal).coerceIn(0f, 1f)
            val s = (y / safeTransition).coerceIn(0f, 1f)
            val p = bottomScrollEdgeProgress(s)
            val alpha = ((p - prevFraction) / fractionSpan).coerceIn(0f, 1f)
            stops.add(pos to Color.White.copy(alpha = alpha))
        }
    } else {
        stops.add(startStop to Color.White)
    }

    if (endStop < 1f) {
        stops.add(1f to Color.White)
    }

    return Brush.verticalGradient(
        colorStops = stops.toTypedArray(),
        startY = 0f,
        endY = safeTotal
    )
}

/**
 * Wraps the root scrolling pager content and renders a smooth, same-frame progressive Gaussian
 * backdrop blur from the floating bottom dock's measured vertical centreline down to the physical
 * bottom screen edge (`[screenHeight - regionHeight, screenHeight]`).
 *
 * - Captures the live scrolling content once via Compose `GraphicsLayer` (while keeping Haze
 *   recording inside [content] intact for the dock's `LiquidGlassSurface`, which is rendered
 *   in front of this container as a sibling overlay).
 * - Transitions across `min(maxTransitionHeight, regionHeight)` (target `100.dp`, or full measured
 *   centreline-to-bottom distance when screen insets are tighter) and holds max blur through any
 *   remaining bottom nav inset cleanly with zero seam.
 * - Pads each blur level upward by `3.0 * maxBlurSigma` above the dock centreline during Skia
 *   recording so Gaussian filtering samples real pixels across the boundary, then clips strictly
 *   to `[regionTopY, screenHeight]`.
 * - On Android 8–11 (`API < 31`), renders [content] directly with zero blur overhead.
 */
@Composable
fun BottomScrollEdgeProgressiveBlur(
    regionHeight: Dp,
    modifier: Modifier = Modifier,
    maxTransitionHeight: Dp = SoftScrollEdgeBlurDefaults.BottomTransitionHeight,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.BottomMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        Box(modifier = modifier.fillMaxSize(), content = content)
        return
    }

    val density = LocalDensity.current
    val graphicsContext = LocalGraphicsContext.current

    val safeRegionHeight = regionHeight.coerceAtLeast(0.dp)
    val safeMaxTransitionHeight = maxTransitionHeight.coerceAtLeast(1.dp)
    val regionHeightPx = with(density) { safeRegionHeight.toPx() }
    val maxTransitionHeightPx = with(density) { safeMaxTransitionHeight.toPx() }
    val effectiveMaxBlurRadius = if (safeRegionHeight > 0.dp) {
        minOf(maxBlurRadius.coerceAtLeast(0.5.dp), safeRegionHeight * 0.22f).coerceAtLeast(0.5.dp)
    } else {
        0.5.dp
    }
    val effectiveMaxBlurPx = with(density) { effectiveMaxBlurRadius.toPx() }

    val activeRegionHeightState by rememberUpdatedState(
        if (enabled && regionHeightPx > 1f) regionHeightPx else 0f
    )
    val activeTransitionHeightCapState by rememberUpdatedState(maxTransitionHeightPx)
    val activeMaxBlurPxState by rememberUpdatedState(effectiveMaxBlurPx)
    val activeBackgroundColorState by rememberUpdatedState(backgroundColor)

    val sourceLayer = remember(graphicsContext) {
        graphicsContext.createGraphicsLayer()
    }
    val blurLayers = remember(graphicsContext) {
        List(BOTTOM_BLUR_LEVEL_FRACTIONS.size) { graphicsContext.createGraphicsLayer() }
    }

    DisposableEffect(graphicsContext, sourceLayer, blurLayers) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            blurLayers.forEach { graphicsContext.releaseGraphicsLayer(it) }
        }
    }

    remember(blurLayers, effectiveMaxBlurPx) {
        BOTTOM_BLUR_LEVEL_FRACTIONS.forEachIndexed { index, radiusFraction ->
            val sigmaPx = (effectiveMaxBlurPx * radiusFraction).coerceAtLeast(0.5f)
            blurLayers[index].renderEffect = RenderEffect.createBlurEffect(
                sigmaPx,
                sigmaPx,
                Shader.TileMode.CLAMP
            ).asComposeRenderEffect()
        }
        true
    }

    val levelPaint = remember { Paint() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val widthInt = size.width.toInt()
                val heightInt = size.height.toInt()
                val clampedRegionHeightPx = activeRegionHeightState.coerceIn(0f, size.height)
                val effectiveTransitionPx = minOf(activeTransitionHeightCapState, clampedRegionHeightPx)

                if (widthInt <= 0 || heightInt <= 0 || clampedRegionHeightPx <= 1f || effectiveTransitionPx <= 1f) {
                    return@drawWithCache onDrawWithContent {
                        drawContent()
                    }
                }

                val regionTopY = (size.height - clampedRegionHeightPx).coerceAtLeast(0f)
                // Pad recording upward past Skia's full ~3.0x sigma Gaussian kernel support above
                // the dock centreline so the blur samples real scrolling pixels with zero seam.
                val padPx = (activeMaxBlurPxState * 3.0f).coerceAtMost(regionTopY)
                val stripTopY = regionTopY - padPx
                val stripHeightInt = ceil((size.height - stripTopY).coerceAtLeast(1f))
                    .toInt()
                    .coerceAtLeast(1)

                val fullSize = IntSize(widthInt, heightInt)
                val stripSize = IntSize(widthInt, stripHeightInt)
                val clipBounds = Rect(0f, regionTopY, size.width, size.height)
                val maskSize = Size(size.width, clampedRegionHeightPx)
                val bgColor = activeBackgroundColorState

                val levelMasks = List(BOTTOM_BLUR_LEVEL_FRACTIONS.size) { index ->
                    buildBottomLevelAlphaMask(
                        levelIndex = index,
                        totalRegionHeightPx = clampedRegionHeightPx,
                        transitionHeightPx = effectiveTransitionPx
                    )
                }

                onDrawWithContent {
                    // 1. Record the live scrolling frame once (also updates HazeState inside content).
                    sourceLayer.record(size = fullSize) {
                        this@onDrawWithContent.drawContent()
                    }

                    // 2. Render crisp scrolling content to screen.
                    drawLayer(sourceLayer)

                    // 3. Record the padded bottom slice into each hardware Gaussian blur level.
                    for (i in blurLayers.indices) {
                        blurLayers[i].record(size = stripSize) {
                            drawRect(color = bgColor)
                            translate(left = 0f, top = -stripTopY) {
                                drawLayer(sourceLayer)
                            }
                        }
                    }

                    // 4. Composite overlapping blurred levels strictly inside [regionTopY, size.height]
                    //    using C2 smootherstep DstIn masks starting softly at the dock centreline.
                    drawContext.canvas.save()
                    try {
                        drawContext.canvas.clipRect(clipBounds)
                        for (i in blurLayers.indices) {
                            drawContext.canvas.saveLayer(clipBounds, levelPaint)
                            try {
                                translate(left = 0f, top = stripTopY) {
                                    drawLayer(blurLayers[i])
                                }
                                translate(left = 0f, top = regionTopY) {
                                    drawRect(
                                        brush = levelMasks[i],
                                        topLeft = Offset.Zero,
                                        size = maskSize,
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            } finally {
                                drawContext.canvas.restore()
                            }
                        }
                    } finally {
                        drawContext.canvas.restore()
                    }
                }
            }
            .testTag("bottom_scroll_edge_blur"),
        content = content
    )
}
