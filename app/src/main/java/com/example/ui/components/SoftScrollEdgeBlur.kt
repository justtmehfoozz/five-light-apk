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
 * to `90.dp` toward the physical bottom screen edge behind the dock.
 */
object SoftScrollEdgeBlurDefaults {
    /**
     * Target progressive transition length starting from the dock's vertical centreline toward
     * the physical bottom edge. When available geometry below the centreline is less than 90dp
     * (e.g., compact gesture-navigation insets), the transition automatically uses the full
     * available distance from dock centreline to bottom edge without altering dock position.
     */
    val BottomTransitionHeight: Dp = 90.dp

    /**
     * Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect` (~14dp CSS/iOS blur).
     */
    val BottomMaxBlurRadius: Dp = 7.dp
}

private data class BottomBlurLevelSpec(
    val radiusFraction: Float,
    /** Normalized position in [0, 1] along the transition from dock centreline (`0`) to max-blur (`1`). */
    val fadeStart: Float,
    /** Normalized position in [0, 1] where this level reaches full alpha (`alpha = 1f`). */
    val fadeEnd: Float
)

/**
 * Four broadly overlapping native Skia Gaussian sigma levels blended back-to-front over crisp
 * scrolling content in the reverse vertical direction of the top blur, tuned for a smooth,
 * perceptible progression across the full ~90dp transition (rather than bunched near the bottom):
 * - At `0.00` (dock vertical centreline): C2 zero alpha (`f(0)=0, f'(0)=0, f''(0)=0`), crisp text.
 * - Level 1 (`0.12x = 0.84dp` sigma): `0.00..0.48` — whisper-soft onset in lower half of dock.
 * - Level 2 (`0.30x = 2.10dp` sigma): `0.16..0.68` — low-intensity blur emerging around/below dock bottom.
 * - Level 3 (`0.58x = 4.06dp` sigma): `0.34..0.84` — smooth medium blur across lower-middle zone.
 * - Level 4 (`1.00x = 7.00dp` sigma): `0.54..1.00` — full softness concentrating at bottom screen edge.
 */
private val BOTTOM_BLUR_LEVELS = listOf(
    BottomBlurLevelSpec(radiusFraction = 0.12f, fadeStart = 0.00f, fadeEnd = 0.48f),
    BottomBlurLevelSpec(radiusFraction = 0.30f, fadeStart = 0.16f, fadeEnd = 0.68f),
    BottomBlurLevelSpec(radiusFraction = 0.58f, fadeStart = 0.34f, fadeEnd = 0.84f),
    BottomBlurLevelSpec(radiusFraction = 1.00f, fadeStart = 0.54f, fadeEnd = 1.00f)
)

private fun bottomSmootherStep(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

/**
 * Builds a C2-continuous vertical alpha mask mapped across `[0f, totalRegionHeightPx]` (where `0f`
 * is the dock's vertical centreline and `totalRegionHeightPx` is the bottom screen edge):
 * - `[0, transitionHeightPx * fadeStart]`: completely transparent (`alpha = 0f`), zero blur.
 * - `[transitionHeightPx * fadeStart, transitionHeightPx * fadeEnd]`: smooth 20-step quintic
 *   smootherstep ramp from `0f` up to `1f`.
 * - Beyond `transitionHeightPx * fadeEnd` down to `totalRegionHeightPx`: full opacity (`1f`),
 *   so taller insets (such as 3-button navigation) hold max blur smoothly to the bottom edge.
 */
private fun buildBottomLevelAlphaMask(
    totalRegionHeightPx: Float,
    transitionHeightPx: Float,
    fadeStartFraction: Float,
    fadeEndFraction: Float,
    steps: Int = 20
): Brush {
    val safeTotal = totalRegionHeightPx.coerceAtLeast(1f)
    val safeTransition = transitionHeightPx.coerceIn(1f, safeTotal)
    val startStop = ((safeTransition * fadeStartFraction) / safeTotal).coerceIn(0f, 1f)
    val endStop = ((safeTransition * fadeEndFraction) / safeTotal).coerceIn(startStop, 1f)

    val stops = ArrayList<Pair<Float, Color>>(steps + 3)
    if (startStop > 0f) {
        stops.add(0f to Color.Transparent)
    }

    if (endStop > startStop) {
        for (i in 0..steps) {
            val u = i.toFloat() / steps.toFloat()
            val pos = startStop + (endStop - startStop) * u
            val alpha = bottomSmootherStep(u).coerceIn(0f, 1f)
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
 * - Transitions across `min(maxTransitionHeight, regionHeight)` (target `90.dp`, or full measured
 *   centreline-to-bottom distance when screen insets are tighter) and holds max blur through any
 *   remaining bottom nav inset cleanly with zero seam.
 * - Pads each blur level upward by `2.5 * maxBlurSigma` above the dock centreline during Skia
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
        List(BOTTOM_BLUR_LEVELS.size) { graphicsContext.createGraphicsLayer() }
    }

    DisposableEffect(graphicsContext, sourceLayer, blurLayers) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            blurLayers.forEach { graphicsContext.releaseGraphicsLayer(it) }
        }
    }

    remember(blurLayers, effectiveMaxBlurPx) {
        BOTTOM_BLUR_LEVELS.forEachIndexed { index, spec ->
            val sigmaPx = (effectiveMaxBlurPx * spec.radiusFraction).coerceAtLeast(0.5f)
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
                // Pad recording upward past Skia's Gaussian tail (~2.5x sigma) above dock centreline
                // so the blur samples real scrolling pixels with zero horizontal seam or boundary.
                val padPx = (activeMaxBlurPxState * 2.5f).coerceAtMost(regionTopY)
                val stripTopY = regionTopY - padPx
                val stripHeightInt = ceil((size.height - stripTopY).coerceAtLeast(1f))
                    .toInt()
                    .coerceAtLeast(1)

                val fullSize = IntSize(widthInt, heightInt)
                val stripSize = IntSize(widthInt, stripHeightInt)
                val clipBounds = Rect(0f, regionTopY, size.width, size.height)
                val maskSize = Size(size.width, clampedRegionHeightPx)
                val bgColor = activeBackgroundColorState

                val levelMasks = BOTTOM_BLUR_LEVELS.map { spec ->
                    buildBottomLevelAlphaMask(
                        totalRegionHeightPx = clampedRegionHeightPx,
                        transitionHeightPx = effectiveTransitionPx,
                        fadeStartFraction = spec.fadeStart,
                        fadeEndFraction = spec.fadeEnd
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
