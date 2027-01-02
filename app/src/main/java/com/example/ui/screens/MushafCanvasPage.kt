package com.example.ui.screens

import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.mushaf.MushafPreparedPageLayout
import com.example.data.mushaf.findMushafWordAtOffset
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.semanticPrimaryAccent

private val MushafOrnamentLightOutlineArgb = 0xFF0B1F6B.toInt()
private val MushafOrnamentDarkOutlineArgb = 0xFF3A9FD9.toInt()

/**
 * Single-Canvas Mushaf text & ornament renderer:
 * - Zero per-word Text composables, zero per-word pointerInputs, zero onPlaced callbacks.
 * - Uses precomputed off-main-thread word geometry and cached ayah-end ornament paths/shaders.
 * - Zero Paint/Path/Shader allocations inside the draw loop and zero state writes during draw.
 * - Reads highlight animation states strictly inside the draw block (200 ms fade with 0 recompositions).
 */
@Composable
internal fun MushafCanvasPageLayer(
    preparedLayout: MushafPreparedPageLayout?,
    wordColor: Color,
    isDark: Boolean,
    isReducedMotion: Boolean,
    ayahHighlights: Map<String, String>,
    selectedAyahSheet: MushafAyahRef?,
    highlightedAyah: MushafAyahRef?,
    onToggleControls: () -> Unit,
    onWordLongPress: (surah: Int, ayah: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val bleedPx = with(density) { 2.dp.toPx() }
    val radiusPx = with(density) { 6.dp.toPx() }
    val outlineWidthPx = with(density) { 0.25.dp.toPx() }
    val wordColorArgb = wordColor.toArgb()
    val outlineColorArgb = if (isDark) MushafOrnamentDarkOutlineArgb else MushafOrnamentLightOutlineArgb

    val tempSelectionColor = if (isDark) {
        HeroAccentTintDark.copy(alpha = 0.22f)
    } else {
        Color.semanticPrimaryAccent.copy(alpha = 0.14f)
    }

    val currentLayout by rememberUpdatedState(preparedLayout)
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnWordLongPress by rememberUpdatedState(onWordLongPress)

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }
    val ornamentFillPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }
    val ornamentStrokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }
    }
    val highlightPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
    }

    if (preparedLayout == null) {
        // Still allow tapping the page area while layout finishes preparing.
        Box(
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { currentOnToggleControls() })
                }
        )
        return
    }

    // Collect animated highlight color States without reading .value in composition.
    val ayahKeys = preparedLayout.ayahKeys
    val animatedColorStates = HashMap<Int, State<Color>>(ayahKeys.size)
    for (i in ayahKeys.indices) {
        val ayahKey = ayahKeys[i]
        key(ayahKey) {
            val surah = ayahKey ushr 16
            val ayah = ayahKey and 0xFFFF
            val savedColor = findMushafHighlightColor(ayahHighlights["$surah:$ayah"], isDark)
            val isTempSelected = (selectedAyahSheet?.surah == surah && selectedAyahSheet.ayah == ayah) ||
                (selectedAyahSheet == null && highlightedAyah?.surah == surah && highlightedAyah.ayah == ayah)
            val targetColor = savedColor ?: if (isTempSelected) tempSelectionColor else Color.Transparent
            animatedColorStates[ayahKey] = animateColorAsState(
                targetValue = targetColor,
                animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 200),
                label = "mushaf_ayah_hl_${surah}_${ayah}"
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Lightweight per-line accessibility nodes (no Text, no pointerInput, no onPlaced).
        val lines = preparedLayout.lines
        for (i in lines.indices) {
            val placedLine = lines[i]
            val topDp = with(density) { placedLine.slotTopY.toDp() }
            val heightDp = with(density) { placedLine.slotHeightPx.toDp() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topDp)
                    .fillMaxWidth()
                    .height(heightDp)
                    .semantics {
                        contentDescription = placedLine.accessibleText
                    }
            )
        }

        // Single Canvas for all lines, highlights, words, and ayah-end ornaments on the page.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(bleedPx) {
                    detectTapGestures(
                        onTap = { currentOnToggleControls() },
                        onLongPress = { offset ->
                            val layout = currentLayout ?: return@detectTapGestures
                            val hit = findMushafWordAtOffset(layout, offset.x, offset.y, bleedPx)
                            if (hit != null && hit.word.surah > 0 && hit.word.ayah > 0) {
                                currentOnWordLongPress(hit.word.surah, hit.word.ayah)
                            }
                        }
                    )
                }
        ) {
            val layout = preparedLayout
            textPaint.textSize = layout.config.fontSizePx
            textPaint.color = wordColorArgb
            ornamentStrokePaint.strokeWidth = outlineWidthPx
            ornamentStrokePaint.color = outlineColorArgb

            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                val pageLines = layout.lines
                for (lineIdx in pageLines.indices) {
                    val line = pageLines[lineIdx]
                    val scaled = line.fitScaleX < 1f
                    if (scaled) {
                        nc.save()
                        nc.scale(line.fitScaleX, 1f, line.lineCenterX, line.slotCenterY)
                    }

                    val words = line.words

                    // Pass 1: continuous merged highlight blocks per ayah run (2.dp bleed, 6.dp radius).
                    if (line.enableAyahSelection && words.isNotEmpty()) {
                        var runAyahKey = 0
                        var runMinX = Float.POSITIVE_INFINITY
                        var runMaxX = Float.NEGATIVE_INFINITY
                        var runColor = Color.Transparent

                        for (wIdx in words.indices) {
                            val pw = words[wIdx]
                            val key = pw.ayahKey
                            val color = if (key != 0) {
                                animatedColorStates[key]?.value ?: Color.Transparent
                            } else {
                                Color.Transparent
                            }
                            if (key == 0 || color.alpha <= 0.005f) {
                                if (runAyahKey != 0 && runColor.alpha > 0.005f && runMinX <= runMaxX) {
                                    highlightPaint.color = runColor.toArgb()
                                    nc.drawRoundRect(
                                        runMinX - bleedPx,
                                        line.slotTopY,
                                        runMaxX + bleedPx,
                                        line.slotBottomY,
                                        radiusPx,
                                        radiusPx,
                                        highlightPaint
                                    )
                                }
                                runAyahKey = 0
                                runMinX = Float.POSITIVE_INFINITY
                                runMaxX = Float.NEGATIVE_INFINITY
                                runColor = Color.Transparent
                            } else if (key == runAyahKey) {
                                if (pw.leftX < runMinX) runMinX = pw.leftX
                                if (pw.rightX > runMaxX) runMaxX = pw.rightX
                            } else {
                                if (runAyahKey != 0 && runColor.alpha > 0.005f && runMinX <= runMaxX) {
                                    highlightPaint.color = runColor.toArgb()
                                    nc.drawRoundRect(
                                        runMinX - bleedPx,
                                        line.slotTopY,
                                        runMaxX + bleedPx,
                                        line.slotBottomY,
                                        radiusPx,
                                        radiusPx,
                                        highlightPaint
                                    )
                                }
                                runAyahKey = key
                                runMinX = pw.leftX
                                runMaxX = pw.rightX
                                runColor = color
                            }
                        }
                        if (runAyahKey != 0 && runColor.alpha > 0.005f && runMinX <= runMaxX) {
                            highlightPaint.color = runColor.toArgb()
                            nc.drawRoundRect(
                                runMinX - bleedPx,
                                line.slotTopY,
                                runMaxX + bleedPx,
                                line.slotBottomY,
                                radiusPx,
                                radiusPx,
                                highlightPaint
                            )
                        }
                    }

                    // Pass 2: draw words and pre-built ayah-end ornaments with zero allocations.
                    textPaint.typeface = if (line.isBasmallah) layout.p1Typeface else layout.pageTypeface
                    val baselineY = line.baselineY
                    for (wIdx in words.indices) {
                        val pw = words[wIdx]
                        val ornamentPath = pw.ornamentPath
                        val ornamentShader = if (isDark) pw.ornamentDarkShader else pw.ornamentLightShader
                        if (ornamentPath != null && ornamentShader != null) {
                            ornamentFillPaint.shader = ornamentShader
                            nc.drawPath(ornamentPath, ornamentFillPaint)
                            nc.drawPath(ornamentPath, ornamentStrokePaint)
                        } else {
                            nc.drawText(pw.word.text, pw.leftX, baselineY, textPaint)
                        }
                    }

                    if (scaled) {
                        nc.restore()
                    }
                }
            }
        }
    }
}
