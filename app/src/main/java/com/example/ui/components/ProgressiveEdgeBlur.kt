package com.example.ui.components

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.EaseInOut
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.IntSize
import kotlin.math.ceil

private const val VARIABLE_BLUR = """
uniform shader content;
uniform float2 area;
uniform float2 dir;
uniform float maxRadius;
uniform float atTop;

half4 main(float2 p) {
    float d = atTop > 0.5 ? area.y - p.y : p.y;
    float s = clamp(d / area.y, 0.0, 1.0);
    float r = maxRadius * pow(s, 2.5);
    if (r < 0.5) return content.eval(p);

    half4 sum = half4(0.0);
    float total = 0.0;
    for (int i = -24; i <= 24; i++) {
        float k = float(i) / 24.0;
        float w = exp(-2.0 * k * k);
        float2 q = clamp(p + dir * k * r, float2(0.5), area - float2(0.5));
        sum += content.eval(q) * w;
        total += w;
    }
    return sum / total;
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun CacheDrawScope.variableBlurLayer(
    area: Size,
    radius: Float,
    atTop: Boolean
): GraphicsLayer {
    fun pass(x: Float, y: Float): RenderEffect {
        val shader = RuntimeShader(VARIABLE_BLUR)
        shader.setFloatUniform("area", area.width, area.height)
        shader.setFloatUniform("dir", x, y)
        shader.setFloatUniform("maxRadius", radius)
        shader.setFloatUniform("atTop", if (atTop) 1f else 0f)
        return RenderEffect.createRuntimeShaderEffect(shader, "content")
    }
    val layer = obtainGraphicsLayer()
    layer.renderEffect = RenderEffect
        .createChainEffect(pass(0f, 1f), pass(1f, 0f))
        .asComposeRenderEffect()
    return layer
}

fun Modifier.progressiveEdge(
    atTop: Boolean,
    heightPx: CacheDrawScope.() -> Float,
    radiusPx: CacheDrawScope.() -> Float,
    backgroundColor: Color,
    alphaProvider: (() -> Float)? = null
): Modifier = drawWithCache {
    val height = ceil(heightPx()).coerceIn(0f, size.height)
    if (height <= 1f || size.width < 1f) {
        return@drawWithCache onDrawWithContent { drawContent() }
    }

    val top = if (atTop) 0f else size.height - height
    val area = Size(size.width, height)
    val fullSize = IntSize(size.width.toInt(), size.height.toInt())
    val areaSize = IntSize(size.width.toInt(), height.toInt())

    val source = obtainGraphicsLayer()
    val blur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        variableBlurLayer(area, radiusPx(), atTop)
    } else {
        null
    }

    val edgeAlpha = if (backgroundColor.luminance() < 0.5f) 0.80f else 0.66f
    val stops = Array(33) { i ->
        val t = i / 32f
        val strength = EaseInOut.transform(if (atTop) 1f - t else t)
        t to backgroundColor.copy(alpha = edgeAlpha * strength)
    }
    val vignette = Brush.verticalGradient(
        colorStops = stops,
        startY = top,
        endY = top + height
    )

    onDrawWithContent {
        val alpha = alphaProvider?.invoke()?.coerceIn(0f, 1f) ?: 1f
        source.record(size = fullSize) { this@onDrawWithContent.drawContent() }
        drawLayer(source)
        if (alpha <= 0.001f) return@onDrawWithContent

        if (blur != null) {
            blur.record(size = areaSize) {
                drawRect(color = backgroundColor)
                translate(top = -top) { drawLayer(source) }
            }
            blur.alpha = alpha
            translate(top = top) { drawLayer(blur) }
        }
        drawRect(
            brush = vignette,
            topLeft = Offset(0f, top),
            size = area,
            alpha = alpha
        )
    }
}
