package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.EaseInOut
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
import androidx.compose.ui.graphics.luminance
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
 * Captures the live scrolling content once, blurs a single padded top strip using Skia's native
 * `RenderEffect.createBlurEffect`, and composites it over the sharp source through one continuous
 * vertical alpha mask spanning from the very top edge down to `anchorHeight + transitionHeight`.
 */
object TopProgressiveBackdropBlurDefaults {
    /** Transition extension below fixed headers. */
    val TransitionHeight: Dp = 32.dp
    val FadeLength: Dp = 56.dp

    /** Maximum Skia Gaussian sigma passed to `RenderEffect.createBlurEffect`. */
    val MaxBlurRadius: Dp = 24.dp

    /** Separate status-bar transition used by Home (no fixed header below the status bar). */
    val HomeStatusBarTransitionHeight: Dp = 68.dp
    val HomeStatusBarMaxBlurRadius: Dp = 24.dp
}

/**
 * Builds one continuous vertical `DstIn` alpha mask from `0f` (top edge, full blur) down to
 * `totalHeightPx` (slightly below the header, easing smoothly to zero via `EaseInOut`).
 */
private fun buildTopContinuousAlphaMask(
    totalHeightPx: Float,
    fadeLengthPx: Float,
    steps: Int = 32
): Brush {
    val total = totalHeightPx.coerceAtLeast(1f)
    val fadeStart = ((total - fadeLengthPx) / total).coerceIn(0f, 1f)
    val stops = ArrayList<Pair<Float, Color>>(steps + 2)
    if (fadeStart > 0f) stops.add(0f to Color.White)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val pos = fadeStart + (1f - fadeStart) * t
        stops.add(pos to Color.White.copy(alpha = 1f - EaseInOut.transform(t)))
    }
    return Brush.verticalGradient(
        colorStops = stops.toTypedArray(),
        startY = 0f,
        endY = total
    )
}

/**
 * Wraps a screen's scrolling content and renders a continuous, single-pass progressive Gaussian
 * backdrop blur spanning from the top edge of the screen down slightly below the fixed header.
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

    // Configure the single native Skia Gaussian blur RenderEffect.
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

                // Internal blur sampling region is padded past Skia's ~3.0x sigma Gaussian kernel
                // support so real scrolling pixels are sampled cleanly beyond the visible boundary.
                // Only the final composited output is clipped to clampedTotalHeightPx.
                val padPx = maxBlurRadiusPx * 3.0f
                val stripHeightInt = ceil((clampedTotalHeightPx + padPx).coerceAtMost(size.height))
                    .toInt()
                    .coerceAtLeast(1)

                val fullSize = IntSize(widthInt.coerceAtLeast(1), heightInt.coerceAtLeast(1))
                val stripSize = IntSize(widthInt.coerceAtLeast(1), stripHeightInt)
                val clipBounds = Rect(0f, 0f, size.width, clampedTotalHeightPx)
                val maskSize = Size(size.width, clampedTotalHeightPx)
                val alphaMask = buildTopContinuousAlphaMask(
                    totalHeightPx = clampedTotalHeightPx,
                    fadeLengthPx = TopProgressiveBackdropBlurDefaults.FadeLength.toPx()
                )

                val edgeAlpha = if (backgroundColor.luminance() < 0.5f) 0.84f else 0.66f
                val vignette = Brush.verticalGradient(
                    0.00f to backgroundColor.copy(alpha = edgeAlpha),
                    0.20f to backgroundColor.copy(alpha = edgeAlpha * 0.70f),
                    0.40f to backgroundColor.copy(alpha = edgeAlpha * 0.42f),
                    0.60f to backgroundColor.copy(alpha = edgeAlpha * 0.20f),
                    0.80f to backgroundColor.copy(alpha = edgeAlpha * 0.06f),
                    1.00f to backgroundColor.copy(alpha = 0f),
                    startY = 0f,
                    endY = clampedTotalHeightPx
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
                    //    Gaussian filtering never runs out of real neighbouring pixels at the bottom edge.
                    blurLayer.record(size = stripSize) {
                        drawRect(color = backgroundColor)
                        drawLayer(sourceLayer)
                    }

                    // 4. Composite the blurred layer over the sharp source through one continuous
                    //    vertical DstIn mask, clipped strictly to [0, clampedTotalHeightPx].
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

                    drawRect(
                        brush = vignette,
                        topLeft = Offset.Zero,
                        size = maskSize,
                        alpha = resolvedAlpha
                    )
                }
            },
        content = content
    )
}
