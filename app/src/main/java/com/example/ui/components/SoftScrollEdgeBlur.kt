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
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

object SoftScrollEdgeBlurDefaults {
    val FadeLength: Dp = 40.dp
    val BottomMaxBlurRadius: Dp = 24.dp
}

@Composable
fun BottomScrollEdgeProgressiveBlur(
    regionHeight: Dp,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.BottomMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        Box(modifier = modifier.fillMaxSize(), content = content)
        return
    }

    val graphicsContext = LocalGraphicsContext.current
    val sourceLayer = remember(graphicsContext) { graphicsContext.createGraphicsLayer() }
    val blurLayer = remember(graphicsContext) { graphicsContext.createGraphicsLayer() }

    DisposableEffect(graphicsContext, sourceLayer, blurLayer) {
        onDispose {
            graphicsContext.releaseGraphicsLayer(sourceLayer)
            graphicsContext.releaseGraphicsLayer(blurLayer)
        }
    }

    val layerPaint = remember { Paint() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val height = if (enabled) regionHeight.toPx().coerceIn(0f, size.height) else 0f
                if (size.width < 1f || height <= 1f) {
                    return@drawWithCache onDrawWithContent { drawContent() }
                }

                val radius = maxBlurRadius.toPx().coerceAtLeast(0.5f)
                blurLayer.renderEffect = RenderEffect.createBlurEffect(
                    radius, radius, Shader.TileMode.CLAMP
                ).asComposeRenderEffect()

                val top = size.height - height
                val stripTop = (top - radius * 3f).coerceAtLeast(0f)
                val fullSize = IntSize(size.width.toInt(), size.height.toInt())
                val stripSize = IntSize(
                    size.width.toInt(),
                    ceil(size.height - stripTop).toInt().coerceAtLeast(1)
                )
                val bounds = Rect(0f, top, size.width, size.height)
                val areaSize = Size(size.width, height)

                // 0 at the top of the region, full from FadeLength below it
                val fadeEnd = (SoftScrollEdgeBlurDefaults.FadeLength.toPx() / height).coerceIn(0.05f, 1f)
                val maskStops = ArrayList<Pair<Float, Color>>()
                for (i in 0..32) {
                    val t = i / 32f
                    maskStops.add(t * fadeEnd to Color.White.copy(alpha = EaseInOut.transform(t)))
                }
                if (fadeEnd < 1f) maskStops.add(1f to Color.White)
                val mask = Brush.verticalGradient(
                    colorStops = maskStops.toTypedArray(),
                    startY = top,
                    endY = size.height
                )

                val edgeAlpha = if (backgroundColor.luminance() < 0.5f) 0.84f else 0.66f
                val vignette = Brush.verticalGradient(
                    0.00f to backgroundColor.copy(alpha = 0f),
                    0.20f to backgroundColor.copy(alpha = edgeAlpha * 0.06f),
                    0.40f to backgroundColor.copy(alpha = edgeAlpha * 0.20f),
                    0.60f to backgroundColor.copy(alpha = edgeAlpha * 0.42f),
                    0.80f to backgroundColor.copy(alpha = edgeAlpha * 0.70f),
                    1.00f to backgroundColor.copy(alpha = edgeAlpha),
                    startY = top,
                    endY = size.height
                )

                onDrawWithContent {
                    sourceLayer.record(size = fullSize) {
                        this@onDrawWithContent.drawContent()
                    }
                    drawLayer(sourceLayer)

                    blurLayer.record(size = stripSize) {
                        drawRect(color = backgroundColor)
                        translate(left = 0f, top = -stripTop) {
                            drawLayer(sourceLayer)
                        }
                    }

                    drawContext.canvas.saveLayer(bounds, layerPaint)
                    try {
                        drawContext.canvas.clipRect(bounds)
                        translate(left = 0f, top = stripTop) {
                            drawLayer(blurLayer)
                        }
                        drawRect(
                            brush = mask,
                            topLeft = Offset(0f, top),
                            size = areaSize,
                            blendMode = BlendMode.DstIn
                        )
                    } finally {
                        drawContext.canvas.restore()
                    }

                    drawRect(brush = vignette, topLeft = Offset(0f, top), size = areaSize)
                }
            }
            .testTag("bottom_scroll_edge_blur"),
        content = content
    )
}
