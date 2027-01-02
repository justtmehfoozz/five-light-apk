package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.QuickChipGrooveColors
import kotlin.math.abs

/**
 * Shared recessed groove fill clipped to [cornerRadius] (or a 50% capsule when null).
 * Preserves the exact quick-action chip groove surface geometry.
 */
fun Modifier.neumorphicGrooveFill(
    fillColor: Color,
    cornerRadius: Dp? = null
): Modifier {
    val shape = if (cornerRadius != null) {
        RoundedCornerShape(cornerRadius)
    } else {
        RoundedCornerShape(percent = 50)
    }
    return this
        .clip(shape)
        .background(fillColor)
}

/**
 * Shared recessed groove overlay: exact inner shading (including the dark branch
 * Color.White 0.02f / 0.01f), light-only outer rim, and groove shadow offsets/blur
 * (dark: 1dp, 1.2dp, 2dp; light: [QuickActionGrooveDefaults]).
 *
 * Pass [cornerRadius] = null for capsule (`h / 2f`), matching the quick-action chip groove
 * pixel-identically. [beforeInnerShadows] lets chips draw edge fades underneath the inner shadow.
 */
internal data class GrooveShadowMetrics(
    val dx: Float,
    val dy: Float,
    val blur: Float
)

internal fun androidx.compose.ui.unit.Density.resolveGrooveShadowMetrics(
    isDark: Boolean
): GrooveShadowMetrics = GrooveShadowMetrics(
    dx = (if (isDark) 1.dp else QuickActionGrooveDefaults.GrooveShadowOffsetX).toPx(),
    dy = (if (isDark) 1.2.dp else QuickActionGrooveDefaults.GrooveShadowOffsetY).toPx(),
    blur = (if (isDark) 2.dp else QuickActionGrooveDefaults.GrooveShadowBlur).toPx()
)

@Composable
fun Modifier.neumorphicGrooveOverlay(
    colors: QuickChipGrooveColors,
    isDark: Boolean,
    cornerRadius: Dp? = null,
    beforeInnerShadows: (DrawScope.(w: Float, h: Float, radius: Float) -> Unit)? = null
): Modifier {
    val density = LocalDensity.current
    val currentColors by rememberUpdatedState(colors)
    val currentIsDark by rememberUpdatedState(isDark)
    val currentBeforeInnerShadows by rememberUpdatedState(beforeInnerShadows)

    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val darkForCache = currentIsDark
        val radius = cornerRadius?.toPx() ?: (h / 2f)

        val shadowMetrics = density.resolveGrooveShadowMetrics(darkForCache)
        val grooveShadowDx = shadowMetrics.dx
        val grooveShadowDy = shadowMetrics.dy
        val grooveShadowBlur = shadowMetrics.blur

        val clipPath = AndroidPath().apply {
            addRoundRect(0f, 0f, w, h, radius, radius, AndroidPath.Direction.CW)
        }

        val strokeWidth = grooveShadowBlur * 2f +
            maxOf(abs(grooveShadowDx), abs(grooveShadowDy)) * 2f + 16f
        val halfStroke = strokeWidth / 2f
        val extra = grooveShadowBlur * 2f + 8f

        // Top-left dark inner shadow ring (pushed outward on bottom-right to avoid bleed).
        val tlRect = RectF(
            -halfStroke + grooveShadowDx,
            -halfStroke + grooveShadowDy,
            w + halfStroke + grooveShadowDx + extra,
            h + halfStroke + grooveShadowDy + extra
        )
        // Bottom-right bright inner highlight ring (pushed outward on top-left to avoid bleed).
        val brRect = RectF(
            -halfStroke - grooveShadowDx - extra,
            -halfStroke - grooveShadowDy - extra,
            w + halfStroke - grooveShadowDx,
            h + halfStroke - grooveShadowDy
        )

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(grooveShadowBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(grooveShadowBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val ringCornerRadius = radius + halfStroke
        val rimWidthPx = 0.75.dp.toPx()

        onDrawBehind {
            val c = currentColors
            val dark = currentIsDark

            currentBeforeInnerShadows?.invoke(this, w, h, radius)

            // Real inner shadows clipped to the groove shape above content (and chip edge fades).
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.clipPath(clipPath)

                if (dark) {
                    shadowPaint.color = Color.White.copy(alpha = 0.05f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                    highlightPaint.color = Color.White.copy(alpha = 0.025f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.88f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)

                    highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.55f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                } else {
                    // Subtle non-BlurMaskFilter fallback for API 26-27 (light mode)
                    shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.35f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                    highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.40f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                }

                nc.restore()
            }

            // Light mode only: dark mode uses no outer rim outline.
            if (!dark) {
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            c.grooveInnerShadow.copy(alpha = 0.55f),
                            Color.Transparent,
                            c.grooveInnerHighlight.copy(alpha = 0.85f)
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = CornerRadius(radius, radius),
                    style = Stroke(width = rimWidthPx)
                )
            }
        }
    }
}

/**
 * Shared raised/inset neumorphic surface matching the quick-action chip pill pixel-identically:
 * dual soft outer shadows with per-theme alphas, surface fill, press/inset inner shadow,
 * and per-theme specular rims (dark top edge line, light diagonal gradient rim).
 *
 * [pressProgressProvider]: `0f` = raised, `1f` = inset.
 * [cornerRadius]: `null` uses capsule (`h / 2f`).
 * [fillColorProvider]: optional override for blending fill color (defaults to [QuickChipGrooveColors.pillFill]).
 */
@Composable
fun Modifier.neumorphicRaisedSurface(
    colors: QuickChipGrooveColors,
    isDark: Boolean,
    pressProgressProvider: () -> Float,
    entryProgressProvider: () -> Float = { 1f },
    cornerRadius: Dp? = null,
    fillColorProvider: (() -> Color)? = null
): Modifier {
    val density = LocalDensity.current
    val currentColors by rememberUpdatedState(colors)
    val currentIsDark by rememberUpdatedState(isDark)
    val currentPressProgressProvider by rememberUpdatedState(pressProgressProvider)
    val currentEntryProgressProvider by rememberUpdatedState(entryProgressProvider)
    val currentFillColorProvider by rememberUpdatedState(fillColorProvider)

    val darkOffsetX = with(density) { QuickActionGrooveDefaults.PillShadowOffsetX.toPx() }
    val darkOffsetY = with(density) { QuickActionGrooveDefaults.PillShadowOffsetY.toPx() }
    val darkBlur = with(density) { QuickActionGrooveDefaults.PillShadowBlur.toPx() }

    val lightOffsetX = with(density) { QuickActionGrooveDefaults.PillHighlightOffsetX.toPx() }
    val lightOffsetY = with(density) { QuickActionGrooveDefaults.PillHighlightOffsetY.toPx() }
    val lightBlur = with(density) { QuickActionGrooveDefaults.PillHighlightBlur.toPx() }

    val innerOffsetX = with(density) { QuickActionGrooveDefaults.PillPressedInnerOffsetX.toPx() }
    val innerOffsetY = with(density) { QuickActionGrooveDefaults.PillPressedInnerOffsetY.toPx() }
    val innerBlur = with(density) { QuickActionGrooveDefaults.PillPressedInnerBlur.toPx() }

    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val radius = cornerRadius?.toPx() ?: (h / 2f)

        val surfaceRect = RectF(0f, 0f, w, h)
        val clipPath = AndroidPath().apply {
            addRoundRect(surfaceRect, radius, radius, AndroidPath.Direction.CW)
        }

        // Dual soft outer shadow paints
        val outerDarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(darkBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val outerLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(lightBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        // Pressed / inset inner shadow geometry
        val innerStroke = innerBlur * 2f + maxOf(abs(innerOffsetX), abs(innerOffsetY)) * 2f + 12f
        val innerHalf = innerStroke / 2f
        val innerExtra = innerBlur * 2f + 6f
        val innerTlRect = RectF(
            -innerHalf + innerOffsetX,
            -innerHalf + innerOffsetY,
            w + innerHalf + innerOffsetX + innerExtra,
            h + innerHalf + innerOffsetY + innerExtra
        )
        val innerBrRect = RectF(
            -innerHalf - innerOffsetX - innerExtra,
            -innerHalf - innerOffsetY - innerExtra,
            w + innerHalf - innerOffsetX,
            h + innerHalf - innerOffsetY
        )
        val innerCornerRadius = radius + innerHalf

        val innerShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStroke
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val innerHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = innerStroke
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        val darkTopStrokeWidth = 1.dp.toPx()
        val lightRimStrokeWidth = 0.6.dp.toPx()

        onDrawBehind {
            val c = currentColors
            val dark = currentIsDark
            val press = currentPressProgressProvider().coerceIn(0f, 1f)
            val entry = currentEntryProgressProvider().coerceIn(0f, 1f)
            val outerFactor = (1f - press) * entry

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas

                // 1. Raised surface dual soft outer shadows (softens as press approaches 1)
                if (outerFactor > 0.005f) {
                    outerDarkPaint.color = c.pillOuterShadow.copy(
                        alpha = (if (dark) 0.9f else 0.78f) * outerFactor
                    ).toArgb()
                    nc.save()
                    nc.translate(darkOffsetX, darkOffsetY)
                    nc.drawRoundRect(surfaceRect, radius, radius, outerDarkPaint)
                    nc.restore()

                    outerLightPaint.color = c.pillOuterHighlight.copy(
                        alpha = (if (dark) 0.85f else 0.95f) * outerFactor
                    ).toArgb()
                    nc.save()
                    nc.translate(-lightOffsetX, -lightOffsetY)
                    nc.drawRoundRect(surfaceRect, radius, radius, outerLightPaint)
                    nc.restore()
                }

                // 2. Surface fill
                if (entry > 0.001f) {
                    val baseFill = currentFillColorProvider?.invoke() ?: c.pillFill
                    fillPaint.color = baseFill.copy(alpha = baseFill.alpha * entry).toArgb()
                    nc.drawRoundRect(surfaceRect, radius, radius, fillPaint)
                }

                // 3. Soft inner shadow fading in as press approaches 1
                if (press > 0.005f && entry > 0.001f) {
                    nc.save()
                    nc.clipPath(clipPath)

                    innerShadowPaint.color = c.pillOuterShadow.copy(
                        alpha = (if (dark) 0.72f else 0.5f) * press * entry
                    ).toArgb()
                    nc.drawRoundRect(innerTlRect, innerCornerRadius, innerCornerRadius, innerShadowPaint)

                    innerHighlightPaint.color = c.pillOuterHighlight.copy(
                        alpha = (if (dark) 0.45f else 0.7f) * press * entry
                    ).toArgb()
                    nc.drawRoundRect(innerBrRect, innerCornerRadius, innerCornerRadius, innerHighlightPaint)

                    nc.restore()
                }
            }

            // 4. Specular rim when raised; fades out as surface sinks.
            if (outerFactor > 0.005f) {
                if (dark) {
                    val inset = darkTopStrokeWidth / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                c.pillTopEdgeHighlight.copy(alpha = 0.85f * outerFactor),
                                c.pillTopEdgeHighlight.copy(alpha = 0.25f * outerFactor),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h * 0.55f
                        ),
                        topLeft = Offset(inset, inset),
                        size = Size(
                            (w - darkTopStrokeWidth).coerceAtLeast(0f),
                            (h - darkTopStrokeWidth).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(
                            (radius - inset).coerceAtLeast(0f),
                            (radius - inset).coerceAtLeast(0f)
                        ),
                        style = Stroke(width = darkTopStrokeWidth)
                    )
                } else {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                c.pillOuterHighlight.copy(alpha = 0.8f * outerFactor),
                                Color.Transparent,
                                c.pillOuterShadow.copy(alpha = 0.18f * outerFactor)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(w, h)
                        ),
                        cornerRadius = CornerRadius(radius, radius),
                        style = Stroke(width = lightRimStrokeWidth)
                    )
                }
            }
        }
    }
}

/**
 * Shared cached circular recessed dial well with engraved 12/3/6/9 notches.
 * Reuses the exact groove fill, top-left inner shadow metrics, dark/light inner shading alphas,
 * and light-only outer rim from [neumorphicGrooveOverlay]. Static across clock ticks.
 */
@Composable
fun Modifier.neumorphicCircularDialWell(
    colors: QuickChipGrooveColors,
    isDark: Boolean,
    accentColor: Color
): Modifier {
    val density = LocalDensity.current
    val currentColors by rememberUpdatedState(colors)
    val currentIsDark by rememberUpdatedState(isDark)
    val currentAccentColor by rememberUpdatedState(accentColor)

    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val darkForCache = currentIsDark
        val diameter = minOf(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val arcStrokeWidth = diameter * (3f / 88f)
        val radius = (diameter - arcStrokeWidth) / 2f

        val shadowMetrics = if (darkForCache) {
            GrooveShadowMetrics(
                dx = 2.0.dp.toPx(),
                dy = 2.2.dp.toPx(),
                blur = 4.5.dp.toPx()
            )
        } else {
            density.resolveGrooveShadowMetrics(false)
        }
        val dx = shadowMetrics.dx
        val dy = shadowMetrics.dy
        val blur = shadowMetrics.blur

        val ovalRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        val clipPath = AndroidPath().apply {
            addOval(ovalRect, AndroidPath.Direction.CW)
        }

        val strokeWidth = blur * 2f + maxOf(abs(dx), abs(dy)) * 2f + 16f
        val halfStroke = strokeWidth / 2f
        val extra = blur * 2f + 8f

        val tlRect = RectF(
            ovalRect.left - halfStroke + dx,
            ovalRect.top - halfStroke + dy,
            ovalRect.right + halfStroke + dx + extra,
            ovalRect.bottom + halfStroke + dy + extra
        )
        val brRect = RectF(
            ovalRect.left - halfStroke - dx - extra,
            ovalRect.top - halfStroke - dy - extra,
            ovalRect.right + halfStroke - dx,
            ovalRect.bottom + halfStroke - dy
        )

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val ringCornerRadius = radius + halfStroke
        val rimWidthPx = 0.75.dp.toPx()
        val darkRimWidthPx = 1.dp.toPx()
        val darkDialFill = Color(0xFF121117)
        val darkRimColor = Color(0xFF2E2D36)

        // Engraved 12 / 3 / 6 / 9 notch geometry (cached once per size/theme).
        val tickStrokeWidth = diameter * (1.7f / 88f)
        val tickOuter = radius - diameter * (5f / 88f)
        val tickInner = tickOuter - diameter * (5.5f / 88f)
        val engraveShadowDx = 0.55.dp.toPx()
        val engraveShadowDy = 0.65.dp.toPx()
        val engraveHighlightDx = -0.45.dp.toPx()
        val engraveHighlightDy = -0.45.dp.toPx()

        val tickStarts = Array(4) { i ->
            val rad = Math.toRadians((i * 90 - 90).toDouble())
            Offset(
                cx + kotlin.math.cos(rad).toFloat() * tickInner,
                cy + kotlin.math.sin(rad).toFloat() * tickInner
            )
        }
        val tickEnds = Array(4) { i ->
            val rad = Math.toRadians((i * 90 - 90).toDouble())
            Offset(
                cx + kotlin.math.cos(rad).toFloat() * tickOuter,
                cy + kotlin.math.sin(rad).toFloat() * tickOuter
            )
        }

        val wellCenter = Offset(cx, cy)

        onDrawBehind {
            val c = currentColors
            val dark = currentIsDark
            val accent = currentAccentColor

            // 1. Recessed circular well fill
            drawCircle(
                color = if (dark) darkDialFill else c.grooveFill,
                radius = radius,
                center = wellCenter
            )

            // 2. Clipped top-left inner shadow + bottom-right inner highlight
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.save()
                nc.clipPath(clipPath)

                if (dark) {
                    shadowPaint.color = Color.Black.copy(alpha = 0.85f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                    highlightPaint.color = darkRimColor.copy(alpha = 0.55f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.88f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)

                    highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.55f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                } else {
                    shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.35f).toArgb()
                    nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                    highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.40f).toArgb()
                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                }

                nc.restore()
            }

            // 3. Recessed rim: dark mode shows subtle #2E2D36 lip on bottom-right inner edge;
            // light mode preserves the diagonal groove rim unchanged.
            if (dark) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.48f to Color.Transparent,
                            1.0f to darkRimColor.copy(alpha = 0.85f)
                        ),
                        start = Offset(ovalRect.left, ovalRect.top),
                        end = Offset(ovalRect.right, ovalRect.bottom)
                    ),
                    radius = (radius - darkRimWidthPx / 2f).coerceAtLeast(0f),
                    center = wellCenter,
                    style = Stroke(width = darkRimWidthPx)
                )
            } else {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            c.grooveInnerShadow.copy(alpha = 0.55f),
                            Color.Transparent,
                            c.grooveInnerHighlight.copy(alpha = 0.85f)
                        ),
                        start = Offset(ovalRect.left, ovalRect.top),
                        end = Offset(ovalRect.right, ovalRect.bottom)
                    ),
                    radius = radius,
                    center = wellCenter,
                    style = Stroke(width = rimWidthPx)
                )
            }

            // 4. Short engraved notches at 12 (accent) and 3 / 6 / 9 (muted)
            val mutedTickColor = c.text.copy(alpha = if (dark) 0.45f else 0.34f)
            val engraveShadowColor = if (dark) {
                Color.Black.copy(alpha = 0.80f)
            } else {
                c.grooveInnerShadow.copy(alpha = 0.7f)
            }
            val engraveHighlightColor = if (dark) {
                darkRimColor.copy(alpha = 0.65f)
            } else {
                c.grooveInnerHighlight.copy(alpha = 0.85f)
            }

            for (i in 0 until 4) {
                val start = tickStarts[i]
                val end = tickEnds[i]

                // Bottom-right micro highlight (carved bottom lip)
                drawLine(
                    color = engraveHighlightColor,
                    start = Offset(start.x + engraveShadowDx, start.y + engraveShadowDy),
                    end = Offset(end.x + engraveShadowDx, end.y + engraveShadowDy),
                    strokeWidth = tickStrokeWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                // Top-left micro shadow (carved top lip)
                drawLine(
                    color = engraveShadowColor,
                    start = Offset(start.x + engraveHighlightDx, start.y + engraveHighlightDy),
                    end = Offset(end.x + engraveHighlightDx, end.y + engraveHighlightDy),
                    strokeWidth = tickStrokeWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
                // Main notch stroke
                drawLine(
                    color = if (i == 0) accent else mutedTickColor,
                    start = start,
                    end = end,
                    strokeWidth = tickStrokeWidth,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
    }
}

/**
 * Applies the exact dark-mode prayer card fill (#17161D), soft dual outer shadows,
 * and top-edge gradient specular rim (with no 1dp full outline). No-op in light mode.
 */
@Composable
fun Modifier.prayerCardDarkEdge(
    isDark: Boolean,
    cornerRadius: Dp
): Modifier = if (isDark) {
    this.neumorphicRaisedSurface(
        colors = com.example.ui.theme.DarkQuickChipGrooveColors,
        isDark = true,
        pressProgressProvider = { 0f },
        cornerRadius = cornerRadius
    )
} else {
    this
}
