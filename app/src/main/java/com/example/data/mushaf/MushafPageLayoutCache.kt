package com.example.data.mushaf

import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.runtime.Immutable

internal const val MUSHAF_FIRST_LINE_CENTER_FRACTION = 0.138f
internal const val MUSHAF_LAST_LINE_CENTER_FRACTION = 0.91f
internal const val MUSHAF_HORIZONTAL_MARGIN_FRACTION = 0.03f
internal const val MUSHAF_MAX_LINE_WIDTH_FRACTION = 0.94f
internal const val MUSHAF_OPENING_FIRST_ROW_CENTER_FRACTION = 0.46f
internal const val MUSHAF_OPENING_ROW_SPACING_WIDTH_FRACTION = 0.10f

internal val MUSHAF_ORNAMENT_LIGHT_STOPS = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.80f, 1.0f)
internal val MUSHAF_ORNAMENT_LIGHT_COLORS = intArrayOf(
    0xFF0B1F6B.toInt(),
    0xFF0B1F6B.toInt(),
    0xFF0A5EC0.toInt(),
    0xFF3A9FD9.toInt(),
    0xFF62C4E0.toInt(),
    0xFF62C4E0.toInt()
)
internal val MUSHAF_ORNAMENT_DARK_STOPS = floatArrayOf(0f, 1.0f)
internal val MUSHAF_ORNAMENT_DARK_COLORS = intArrayOf(
    0xFF62C4E0.toInt(),
    0xFF3A9FD9.toInt()
)

internal fun computeMushafSlotCenterYFraction(slotIndex: Int): Float {
    val clamped = slotIndex.coerceIn(0, 14)
    val step = (MUSHAF_LAST_LINE_CENTER_FRACTION - MUSHAF_FIRST_LINE_CENTER_FRACTION) / 14f
    return MUSHAF_FIRST_LINE_CENTER_FRACTION + clamped * step
}

@Immutable
data class MushafLayoutConfig(
    val screenWidthPx: Float,
    val screenHeightPx: Float,
    val fontSizePx: Float,
    val lineHeightPx: Float,
    val centeredWordGapPx: Float
)

data class MushafPlacedWord(
    val word: MushafWordItem,
    val leftX: Float,
    val rightX: Float,
    val widthPx: Float,
    val ayahKey: Int,
    val ornamentPath: AndroidPath? = null,
    val ornamentLightShader: RadialGradient? = null,
    val ornamentDarkShader: RadialGradient? = null
)

data class MushafPlacedLine(
    val lineIndex: Int,
    val lineNumber: Int,
    val isBasmallah: Boolean,
    val enableAyahSelection: Boolean,
    val slotCenterY: Float,
    val slotTopY: Float,
    val slotBottomY: Float,
    val slotHeightPx: Float,
    val baselineY: Float,
    val lineCenterX: Float,
    val fitScaleX: Float,
    val accessibleText: String,
    val words: List<MushafPlacedWord>
)

data class MushafPreparedPageLayout(
    val pageNumber: Int,
    val config: MushafLayoutConfig,
    val pageTypeface: Typeface,
    val p1Typeface: Typeface,
    val lines: List<MushafPlacedLine>,
    val ayahKeys: IntArray
)

internal data class MushafLineHorizontalPlacement(
    val fitScaleX: Float,
    val layoutWidth: Float,
    val wordLefts: FloatArray
)

/**
 * Pure RTL horizontal placement matching the original MushafWordLine rules:
 * - Overflow (totalWordsWidth > targetWidth): compress horizontally around center with gap = 0.
 * - Centered: space words by [centeredWordGapPx] (tightening if needed to fit), centered in [targetWidth].
 * - Justified: spread words evenly across [targetWidth].
 * Word 0 is placed at the right edge moving left.
 */
internal fun computeMushafLineHorizontalPlacements(
    wordWidths: FloatArray,
    targetWidth: Float,
    centeredWordGapPx: Float,
    forceCentered: Boolean
): MushafLineHorizontalPlacement {
    val count = wordWidths.size
    val safeTarget = targetWidth.coerceAtLeast(1f)
    if (count == 0) {
        return MushafLineHorizontalPlacement(
            fitScaleX = 1f,
            layoutWidth = safeTarget,
            wordLefts = FloatArray(0)
        )
    }

    var totalWordsWidth = 0f
    for (i in 0 until count) {
        totalWordsWidth += wordWidths[i]
    }

    val fitScaleX: Float
    val layoutWidth: Float
    val gapPx: Float
    val startRightX: Float

    if (totalWordsWidth > safeTarget) {
        fitScaleX = safeTarget / totalWordsWidth
        layoutWidth = totalWordsWidth
        gapPx = 0f
        startRightX = layoutWidth
    } else if (forceCentered) {
        fitScaleX = 1f
        layoutWidth = safeTarget
        val desiredTotal = totalWordsWidth + centeredWordGapPx * (count - 1).coerceAtLeast(0)
        gapPx = if (count <= 1) {
            0f
        } else if (desiredTotal <= safeTarget) {
            centeredWordGapPx
        } else {
            (safeTarget - totalWordsWidth) / (count - 1)
        }
        val usedWidth = totalWordsWidth + gapPx * (count - 1).coerceAtLeast(0)
        startRightX = (layoutWidth + usedWidth) * 0.5f
    } else {
        fitScaleX = 1f
        layoutWidth = safeTarget
        gapPx = if (count > 1) {
            (safeTarget - totalWordsWidth) / (count - 1)
        } else {
            0f
        }
        startRightX = layoutWidth
    }

    val wordLefts = FloatArray(count)
    var cursorX = startRightX
    for (i in 0 until count) {
        cursorX -= wordWidths[i]
        wordLefts[i] = cursorX
        cursorX -= gapPx
    }

    return MushafLineHorizontalPlacement(
        fitScaleX = fitScaleX,
        layoutWidth = layoutWidth,
        wordLefts = wordLefts
    )
}

internal fun findMushafWordAtOffset(
    layout: MushafPreparedPageLayout,
    x: Float,
    y: Float,
    horizontalPaddingPx: Float = 0f
): MushafPlacedWord? {
    val lines = layout.lines
    for (i in lines.indices) {
        val line = lines[i]
        if (!line.enableAyahSelection) continue
        if (y < line.slotTopY || y > line.slotBottomY) continue
        val unscaledX = if (line.fitScaleX < 1f) {
            line.lineCenterX + (x - line.lineCenterX) / line.fitScaleX
        } else {
            x
        }
        val words = line.words
        // Exact word hit first.
        for (wIdx in words.indices) {
            val w = words[wIdx]
            if (w.ayahKey != 0 && unscaledX >= w.leftX && unscaledX <= w.rightX) {
                return w
            }
        }
        // Small horizontal tolerance matching highlight bleed for edge long-presses.
        if (horizontalPaddingPx > 0f) {
            for (wIdx in words.indices) {
                val w = words[wIdx]
                if (w.ayahKey != 0 &&
                    unscaledX >= w.leftX - horizontalPaddingPx &&
                    unscaledX <= w.rightX + horizontalPaddingPx
                ) {
                    return w
                }
            }
        }
    }
    return null
}

private fun buildAccessibleLineText(line: MushafLine): String {
    if (line.type == MushafLineType.BASMALLAH) {
        return "Bismillah ir-Rahman ir-Rahim"
    }
    val first = line.words.firstOrNull { it.surah > 0 && it.ayah > 0 }
    val last = line.words.lastOrNull { it.surah > 0 && it.ayah > 0 }
    return when {
        first == null || last == null -> "Quran line ${line.lineNumber}"
        first.surah == last.surah && first.ayah == last.ayah ->
            "Surah ${first.surah}, Ayah ${first.ayah}"
        first.surah == last.surah ->
            "Surah ${first.surah}, Ayah ${first.ayah} to ${last.ayah}"
        else ->
            "Surah ${first.surah}, Ayah ${first.ayah} to Surah ${last.surah}, Ayah ${last.ayah}"
    }
}

/**
 * Computes exact per-word geometry, baselines, overflow compression, and cached ayah-end ornament
 * paths/shaders off the main thread using the exact page Typeface (and p1Typeface for basmallah).
 */
fun computeMushafPageLayout(
    pageData: MushafPageData,
    config: MushafLayoutConfig,
    pageTypeface: Typeface,
    p1Typeface: Typeface
): MushafPreparedPageLayout {
    val isOpeningPage = pageData.pageNumber == 1 || pageData.pageNumber == 2
    val maxLineWidthPx = (config.screenWidthPx * MUSHAF_MAX_LINE_WIDTH_FRACTION).coerceAtLeast(1f)
    val pageCenterX = config.screenWidthPx * 0.5f

    val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = pageTypeface
        textSize = config.fontSizePx
        style = Paint.Style.FILL
    }
    val basmallahPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = p1Typeface
        textSize = config.fontSizePx
        style = Paint.Style.FILL
    }
    val pageFm = pagePaint.fontMetrics
    val basmallahFm = basmallahPaint.fontMetrics
    val glyphBounds = RectF()

    val placedLines = ArrayList<MushafPlacedLine>(pageData.lines.size)
    val distinctAyahKeys = LinkedHashSet<Int>(16)

    if (isOpeningPage) {
        val firstRowCenter = config.screenHeightPx * MUSHAF_OPENING_FIRST_ROW_CENTER_FRACTION
        val rowSpacing = config.screenWidthPx * MUSHAF_OPENING_ROW_SPACING_WIDTH_FRACTION
        var rowIndex = 0
        for (line in pageData.lines) {
            if (line.type == MushafLineType.SURAH_NAME) continue
            val isBasmallah = line.type == MushafLineType.BASMALLAH
            val paint = if (isBasmallah) basmallahPaint else pagePaint
            val fm = if (isBasmallah) basmallahFm else pageFm
            val slotCenterY = firstRowCenter + rowSpacing * rowIndex
            val placed = buildPlacedLine(
                line = line,
                lineIndex = rowIndex,
                isBasmallah = isBasmallah,
                enableAyahSelection = !isBasmallah,
                forceCentered = true,
                slotCenterY = slotCenterY,
                pageCenterX = pageCenterX,
                maxLineWidthPx = maxLineWidthPx,
                config = config,
                paint = paint,
                fontMetrics = fm,
                glyphBounds = glyphBounds,
                distinctAyahKeys = distinctAyahKeys
            )
            placedLines.add(placed)
            rowIndex++
        }
    } else {
        for (idx in pageData.lines.indices) {
            val line = pageData.lines[idx]
            if (line.type == MushafLineType.SURAH_NAME) continue
            val slotIndex = if (line.lineNumber in 1..15) line.lineNumber - 1 else idx.coerceIn(0, 14)
            val slotCenterY = config.screenHeightPx * computeMushafSlotCenterYFraction(slotIndex)
            val isBasmallah = line.type == MushafLineType.BASMALLAH
            val paint = if (isBasmallah) basmallahPaint else pagePaint
            val fm = if (isBasmallah) basmallahFm else pageFm
            val placed = buildPlacedLine(
                line = line,
                lineIndex = idx,
                isBasmallah = isBasmallah,
                enableAyahSelection = !isBasmallah,
                forceCentered = isBasmallah || line.isCentered,
                slotCenterY = slotCenterY,
                pageCenterX = pageCenterX,
                maxLineWidthPx = maxLineWidthPx,
                config = config,
                paint = paint,
                fontMetrics = fm,
                glyphBounds = glyphBounds,
                distinctAyahKeys = distinctAyahKeys
            )
            placedLines.add(placed)
        }
    }

    return MushafPreparedPageLayout(
        pageNumber = pageData.pageNumber,
        config = config,
        pageTypeface = pageTypeface,
        p1Typeface = p1Typeface,
        lines = placedLines,
        ayahKeys = distinctAyahKeys.toIntArray()
    )
}

private fun buildPlacedLine(
    line: MushafLine,
    lineIndex: Int,
    isBasmallah: Boolean,
    enableAyahSelection: Boolean,
    forceCentered: Boolean,
    slotCenterY: Float,
    pageCenterX: Float,
    maxLineWidthPx: Float,
    config: MushafLayoutConfig,
    paint: Paint,
    fontMetrics: Paint.FontMetrics,
    glyphBounds: RectF,
    distinctAyahKeys: MutableSet<Int>
): MushafPlacedLine {
    val words = line.words
    val count = words.size
    val wordWidths = FloatArray(count)
    for (i in 0 until count) {
        wordWidths[i] = paint.measureText(words[i].text)
    }

    val placement = computeMushafLineHorizontalPlacements(
        wordWidths = wordWidths,
        targetWidth = maxLineWidthPx,
        centeredWordGapPx = config.centeredWordGapPx,
        forceCentered = forceCentered
    )

    val textHeight = (fontMetrics.descent - fontMetrics.ascent).coerceAtLeast(1f)
    val slotHeightPx = maxOf(config.lineHeightPx, textHeight)
    val slotTopY = (slotCenterY - slotHeightPx * 0.5f).coerceAtLeast(0f)
    val slotBottomY = slotTopY + slotHeightPx
    val baselineY = slotCenterY - (fontMetrics.ascent + fontMetrics.descent) * 0.5f
    val lineOriginX = pageCenterX - placement.layoutWidth * 0.5f

    val placedWords = ArrayList<MushafPlacedWord>(count)
    for (i in 0 until count) {
        val word = words[i]
        val leftX = lineOriginX + placement.wordLefts[i]
        val widthPx = wordWidths[i]
        val rightX = leftX + widthPx
        val ayahKey = if (enableAyahSelection && word.surah > 0 && word.ayah > 0) {
            ((word.surah shl 16) or word.ayah).also { distinctAyahKeys.add(it) }
        } else {
            0
        }

        var ornamentPath: AndroidPath? = null
        var lightShader: RadialGradient? = null
        var darkShader: RadialGradient? = null
        if (word.isAyahEnd && word.text.isNotEmpty()) {
            val path = AndroidPath()
            paint.getTextPath(word.text, 0, word.text.length, leftX, baselineY, path)
            if (!path.isEmpty) {
                path.computeBounds(glyphBounds, true)
                val maxDim = maxOf(glyphBounds.width(), glyphBounds.height())
                if (glyphBounds.width() > 0f && maxDim > 0f) {
                    val cx = glyphBounds.centerX()
                    val cy = glyphBounds.centerY()
                    val gradRadius = maxDim * 0.50f
                    ornamentPath = path
                    lightShader = RadialGradient(
                        cx,
                        cy,
                        gradRadius,
                        MUSHAF_ORNAMENT_LIGHT_COLORS,
                        MUSHAF_ORNAMENT_LIGHT_STOPS,
                        Shader.TileMode.CLAMP
                    )
                    darkShader = RadialGradient(
                        cx,
                        cy,
                        gradRadius,
                        MUSHAF_ORNAMENT_DARK_COLORS,
                        MUSHAF_ORNAMENT_DARK_STOPS,
                        Shader.TileMode.CLAMP
                    )
                }
            }
        }

        placedWords.add(
            MushafPlacedWord(
                word = word,
                leftX = leftX,
                rightX = rightX,
                widthPx = widthPx,
                ayahKey = ayahKey,
                ornamentPath = ornamentPath,
                ornamentLightShader = lightShader,
                ornamentDarkShader = darkShader
            )
        )
    }

    return MushafPlacedLine(
        lineIndex = lineIndex,
        lineNumber = line.lineNumber,
        isBasmallah = isBasmallah,
        enableAyahSelection = enableAyahSelection,
        slotCenterY = slotCenterY,
        slotTopY = slotTopY,
        slotBottomY = slotBottomY,
        slotHeightPx = slotHeightPx,
        baselineY = baselineY,
        lineCenterX = pageCenterX,
        fitScaleX = placement.fitScaleX,
        accessibleText = buildAccessibleLineText(line),
        words = placedWords
    )
}
