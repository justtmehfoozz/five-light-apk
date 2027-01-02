package com.example.ui.screens

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import android.text.TextPaint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafLineType
import com.example.data.mushaf.MushafVerseContent
import com.example.data.mushaf.MushafWordItem
import com.example.data.util.QuranData
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticAccentForeground
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticError
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private const val MAX_SHARE_AYAHS = 10
private const val MUSHAF_SHARE_DIR = "mushaf_share"
private const val SHARE_RELEASE_URL = "https://github.com/justtmehfoozz/five-light-apk/releases/latest"
private const val PHOTO_DARK_OVERLAY_ALPHA = 0.56f
private const val FRAME_NAVY_HEX = 0xFF0B1F6BL
private const val EXPORT_CARD_WIDTH_PX = 1080
private const val EXPORT_MIN_HEIGHT_PX = 1080
private const val EXPORT_MAX_HEIGHT_PX = 3600

@Immutable
internal data class MushafShareSwatch(
    val id: String,
    val label: String,
    val background: Color,
    val textColor: Color,
    val secondaryTextColor: Color,
    val frameTint: Color?,
    val headerTextColor: Color,
    val isDarkCard: Boolean
)

@Immutable
internal data class MushafShareWord(
    val word: MushafWordItem,
    val pageNumber: Int
)

private val MushafShareSwatches: List<MushafShareSwatch> = listOf(
    MushafShareSwatch(
        id = "black",
        label = "Black",
        background = Color(0xFF17161D),
        textColor = Color.White,
        secondaryTextColor = Color(0xFFD0D0D6),
        frameTint = Color.White,
        headerTextColor = Color.White,
        isDarkCard = true
    ),
    MushafShareSwatch(
        id = "sand",
        label = "Sand",
        background = Color(0xFFEFE6D5),
        textColor = Color(0xFF1F1A14),
        secondaryTextColor = Color(0xFF6B5E4E),
        frameTint = null,
        headerTextColor = Color(FRAME_NAVY_HEX),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "pink",
        label = "Pink",
        background = Color(0xFFF8DCE4),
        textColor = Color(0xFF2B141D),
        secondaryTextColor = Color(0xFF704A58),
        frameTint = Color(0xFF6B213A),
        headerTextColor = Color(0xFF58172E),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "green",
        label = "Green",
        background = Color(0xFFDCECE0),
        textColor = Color(0xFF132619),
        secondaryTextColor = Color(0xFF45624E),
        frameTint = Color(0xFF1B5E3A),
        headerTextColor = Color(0xFF13472C),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "rose",
        label = "Rose",
        background = Color(0xFFEBD0D3),
        textColor = Color(0xFF2A1519),
        secondaryTextColor = Color(0xFF6B4A50),
        frameTint = Color(0xFF6E2832),
        headerTextColor = Color(0xFF581E27),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "olive",
        label = "Olive",
        background = Color(0xFFE3E5CE),
        textColor = Color(0xFF202412),
        secondaryTextColor = Color(0xFF596040),
        frameTint = Color(0xFF444D1E),
        headerTextColor = Color(0xFF343B15),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "blue_grey",
        label = "Blue-grey",
        background = Color(0xFFDCE3EA),
        textColor = Color(0xFF15202B),
        secondaryTextColor = Color(0xFF4C5C6C),
        frameTint = null,
        headerTextColor = Color(FRAME_NAVY_HEX),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "lavender",
        label = "Lavender",
        background = Color(0xFFE6E0F4),
        textColor = Color(0xFF1F1833),
        secondaryTextColor = Color(0xFF5C5177),
        frameTint = Color(0xFF4A3482),
        headerTextColor = Color(0xFF3B286B),
        isDarkCard = false
    ),
    MushafShareSwatch(
        id = "orange",
        label = "Orange",
        background = Color(0xFFF9E3CE),
        textColor = Color(0xFF2E1A0B),
        secondaryTextColor = Color(0xFF775338),
        frameTint = Color(0xFF8A4212),
        headerTextColor = Color(0xFF6E320B),
        isDarkCard = false
    )
)

/**
 * Formats copied ayah text strictly from the existing Quran reader's Unicode Arabic text
 * (never QPC glyph codes), matching the required Copy specification.
 */
internal fun formatMushafAyahCopyText(content: MushafVerseContent): String {
    return buildString {
        append(content.unicodeArabic.trim())
        append('\n')
        append('[')
        append(content.surahNameEnglish)
        append(": ")
        append(content.ayahNumber)
        append(']')
        append('\n')
        append("Shared with FiveLight")
        append('\n')
        append(SHARE_RELEASE_URL)
    }
}

/**
 * Collects every word for (surah, fromAyah..toAyah) from the already-loaded MushafBundle,
 * preserving each word's exact pageNumber so it renders with its own QPC page font (pN.ttf).
 */
private fun collectWordsForAyahRange(
    bundle: MushafBundle,
    surahNumber: Int,
    fromAyah: Int,
    toAyah: Int
): List<MushafShareWord> {
    val startPage = bundle.getAyahStartPage(surahNumber, fromAyah) ?: 1
    val result = ArrayList<MushafShareWord>(24)
    var seenAny = false

    for (pageNum in startPage..bundle.totalPages) {
        val page = bundle.getPage(pageNum) ?: continue
        for (line in page.lines) {
            if (line.type != MushafLineType.AYAH) continue
            for (word in line.words) {
                if (word.surah == surahNumber && word.ayah in fromAyah..toAyah) {
                    seenAny = true
                    result.add(MushafShareWord(word = word, pageNumber = pageNum))
                } else if (seenAny && (word.surah > surahNumber || (word.surah == surahNumber && word.ayah > toAyah))) {
                    return result
                }
            }
        }
    }
    return result
}

private fun getShareCacheDir(context: Context): File {
    val dir = File(context.cacheDir, MUSHAF_SHARE_DIR)
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir
}

private fun cleanupOldShareFiles(dir: File, keepName: String? = null) {
    val files = dir.listFiles() ?: return
    val cutoff = System.currentTimeMillis() - 10 * 60 * 1000L
    for (file in files) {
        if (file.name != keepName && file.lastModified() < cutoff) {
            runCatching { file.delete() }
        }
    }
}

private fun createTempCameraPhotoFile(context: Context): File {
    val dir = getShareCacheDir(context)
    cleanupOldShareFiles(dir)
    return File(dir, "camera_bg_${System.currentTimeMillis()}.jpg")
}

private fun decodeSampledRotatedBitmap(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int
): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > maxDimensionPx * 2 ||
        bounds.outHeight / sampleSize > maxDimensionPx * 2
    ) {
        sampleSize *= 2
    }

    val decodeOptions = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val decoded = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOptions)
    } ?: return null

    val orientation = runCatching {
        resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
    }

    val maxActual = maxOf(decoded.width, decoded.height)
    if (maxActual > maxDimensionPx) {
        val scale = maxDimensionPx.toFloat() / maxActual.toFloat()
        matrix.postScale(scale, scale)
    }

    if (matrix.isIdentity) return decoded

    val transformed = Bitmap.createBitmap(
        decoded,
        0,
        0,
        decoded.width,
        decoded.height,
        matrix,
        true
    )
    if (transformed != decoded) {
        decoded.recycle()
    }
    return transformed
}

private data class MeasuredShareWord(
    val item: MushafShareWord,
    val paint: TextPaint,
    val widthPx: Float
)

private data class ShareCardLayout(
    val fontSizePx: Float,
    val lineHeightPx: Float,
    val wordGapPx: Float,
    val lines: List<List<MeasuredShareWord>>,
    val cardHeightPx: Int
)

private fun wrapShareLines(
    words: List<MushafShareWord>,
    bundle: MushafBundle,
    fontSizePx: Float,
    maxLineWidthPx: Float,
    wordGapPx: Float
): List<List<MeasuredShareWord>> {
    val paintByPage = HashMap<Int, TextPaint>()
    fun paintForPage(pageNum: Int): TextPaint {
        return paintByPage.getOrPut(pageNum) {
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = bundle.getPageTypeface(pageNum)
                textSize = fontSizePx
            }
        }
    }

    val lines = ArrayList<List<MeasuredShareWord>>()
    var currentLine = ArrayList<MeasuredShareWord>()
    var currentWidth = 0f

    for (item in words) {
        val paint = paintForPage(item.pageNumber)
        val width = paint.measureText(item.word.text)
        val nextWidth = if (currentLine.isEmpty()) width else currentWidth + wordGapPx + width

        if (currentLine.isNotEmpty() && nextWidth > maxLineWidthPx) {
            lines.add(currentLine)
            currentLine = ArrayList()
            currentWidth = 0f
        }
        currentLine.add(MeasuredShareWord(item = item, paint = paint, widthPx = width))
        currentWidth = if (currentLine.size == 1) width else currentWidth + wordGapPx + width
    }
    if (currentLine.isNotEmpty()) {
        lines.add(currentLine)
    }
    return lines
}

private fun renderMushafShareCardPng(
    context: Context,
    bundle: MushafBundle,
    surahNumber: Int,
    surahNameEnglish: String,
    fromAyah: Int,
    toAyah: Int,
    words: List<MushafShareWord>,
    swatch: MushafShareSwatch,
    backgroundPhoto: Bitmap?
): File {
    val widthPx = EXPORT_CARD_WIDTH_PX
    val horizontalPadding = 84f
    val topPadding = 84f
    val bottomPadding = 72f
    val frameToTextGap = 56f
    val textToFooterGap = 64f
    val footerHeight = 64f
    val maxTextWidth = widthPx - horizontalPadding * 2f

    val frame = bundle.surahFrame
    val frameWidth = widthPx - horizontalPadding * 2f
    val frameHeight = if (frame != null && frame.bitmap.width > 0) {
        frameWidth * (frame.bitmap.height.toFloat() / frame.bitmap.width.toFloat())
    } else {
        92f
    }

    val initialFontSize = when {
        words.size <= 12 -> 66f
        words.size <= 30 -> 58f
        words.size <= 60 -> 50f
        words.size <= 110 -> 44f
        else -> 38f
    }

    // Measure wrapped RTL lines; shrink font slightly if an unusually long 10-ayah passage exceeds cap.
    var fontSizePx = initialFontSize
    var chosenLayout: ShareCardLayout
    while (true) {
        val wordGapPx = fontSizePx * 0.16f
        val lineHeightPx = fontSizePx * 1.92f
        val wrapped = wrapShareLines(words, bundle, fontSizePx, maxTextWidth, wordGapPx)
        val textBlockHeight = wrapped.size * lineHeightPx
        val contentHeight = topPadding + frameHeight + frameToTextGap + textBlockHeight + textToFooterGap + footerHeight + bottomPadding
        val clampedHeight = contentHeight.toInt().coerceAtLeast(EXPORT_MIN_HEIGHT_PX)
        chosenLayout = ShareCardLayout(
            fontSizePx = fontSizePx,
            lineHeightPx = lineHeightPx,
            wordGapPx = wordGapPx,
            lines = wrapped,
            cardHeightPx = clampedHeight
        )
        if (clampedHeight <= EXPORT_MAX_HEIGHT_PX || fontSizePx <= 26f) {
            break
        }
        fontSizePx -= 4f
    }

    val finalHeight = chosenLayout.cardHeightPx.coerceAtMost(EXPORT_MAX_HEIGHT_PX)
    val bitmap = Bitmap.createBitmap(widthPx, finalHeight, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val hasPhoto = backgroundPhoto != null && !backgroundPhoto.isRecycled
    val effectiveTextColor = if (hasPhoto) AndroidColor.WHITE else swatch.textColor.toArgb()
    val effectiveSecondaryColor = if (hasPhoto) 0xFFE4E4EA.toInt() else swatch.secondaryTextColor.toArgb()
    val effectiveHeaderColor = if (hasPhoto) AndroidColor.WHITE else swatch.headerTextColor.toArgb()
    val effectiveFrameTint = when {
        hasPhoto -> AndroidColor.WHITE
        swatch.frameTint != null -> swatch.frameTint.toArgb()
        else -> null
    }
    val effectiveOrnamentColor = when {
        hasPhoto || swatch.isDarkCard -> AndroidColor.WHITE
        swatch.frameTint != null -> swatch.frameTint.toArgb()
        else -> FRAME_NAVY_HEX.toInt()
    }

    // 1. Background: photo (centerCrop + dark overlay) or solid colour swatch.
    if (hasPhoto && backgroundPhoto != null) {
        val srcW = backgroundPhoto.width.toFloat()
        val srcH = backgroundPhoto.height.toFloat()
        val scale = maxOf(widthPx / srcW, finalHeight / srcH)
        val cropW = widthPx / scale
        val cropH = finalHeight / scale
        val left = ((srcW - cropW) / 2f).toInt().coerceAtLeast(0)
        val top = ((srcH - cropH) / 2f).toInt().coerceAtLeast(0)
        val srcRect = Rect(
            left,
            top,
            (left + cropW).toInt().coerceAtMost(backgroundPhoto.width),
            (top + cropH).toInt().coerceAtMost(backgroundPhoto.height)
        )
        val dstRect = RectF(0f, 0f, widthPx.toFloat(), finalHeight.toFloat())
        canvas.drawBitmap(backgroundPhoto, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

        val overlayPaint = Paint().apply {
            color = AndroidColor.argb((PHOTO_DARK_OVERLAY_ALPHA * 255).toInt(), 0, 0, 0)
        }
        canvas.drawRect(0f, 0f, widthPx.toFloat(), finalHeight.toFloat(), overlayPaint)
    } else {
        canvas.drawColor(swatch.background.toArgb())
    }

    // Vertically center the frame + verse block above the footer when card uses min height.
    val textBlockHeight = chosenLayout.lines.size * chosenLayout.lineHeightPx
    val contentBlockHeight = frameHeight + frameToTextGap + textBlockHeight
    val availableAboveFooter = finalHeight - topPadding - footerHeight - textToFooterGap - bottomPadding
    val blockStartY = topPadding + ((availableAboveFooter - contentBlockHeight) / 2f).coerceAtLeast(0f)

    // 2. Surah frame + RTL ligatures (surah-icon + surahNNN) from surah-name-v4.ttf.
    val frameRect = RectF(
        horizontalPadding,
        blockStartY,
        horizontalPadding + frameWidth,
        blockStartY + frameHeight
    )
    if (frame != null) {
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            if (effectiveFrameTint != null) {
                colorFilter = PorterDuffColorFilter(effectiveFrameTint, PorterDuff.Mode.SRC_IN)
            }
        }
        canvas.drawBitmap(frame.bitmap, null, frameRect, framePaint)
    }

    val safeCenterW = frameWidth * 0.42f
    val safeCenterH = frameHeight * 0.54f
    val nameLigature = bundle.getSurahLigature(surahNumber)
    val iconLigature = bundle.surahIconLigature
    val refPx = 100f
    val measureHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bundle.surahTypeface
        textSize = refPx
    }
    val iconRatio = measureHeaderPaint.measureText(iconLigature) / refPx
    val nameRatio = measureHeaderPaint.measureText(nameLigature) / refPx
    val combinedRatio = (iconRatio + nameRatio).coerceAtLeast(0.5f)
    val gapPx = 6f
    val maxByWidth = ((safeCenterW - gapPx).coerceAtLeast(1f) / combinedRatio) * 0.94f
    val maxByHeight = safeCenterH * 0.78f
    val headerFontPx = minOf(maxByWidth, maxByHeight).coerceAtLeast(12f)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = bundle.surahTypeface
        textSize = headerFontPx
        color = effectiveHeaderColor
    }
    val iconW = headerPaint.measureText(iconLigature)
    val nameW = headerPaint.measureText(nameLigature)
    val totalHeaderW = iconW + gapPx + nameW
    val headerFm = headerPaint.fontMetrics
    val headerCenterY = frameRect.centerY() - (headerFm.ascent + headerFm.descent) / 2f
    // RTL order: icon on the right, surah name to its left.
    val iconX = frameRect.centerX() + totalHeaderW / 2f - iconW
    val nameX = iconX - gapPx - nameW
    canvas.drawText(iconLigature, iconX, headerCenterY, headerPaint)
    canvas.drawText(nameLigature, nameX, headerCenterY, headerPaint)

    // 3. Ayah words rendered RTL, centered per line, each word using its own page font (pN.ttf).
    var lineTopY = blockStartY + frameHeight + frameToTextGap
    for (line in chosenLayout.lines) {
        val totalLineW = line.sumOf { it.widthPx.toDouble() }.toFloat() +
            chosenLayout.wordGapPx * (line.size - 1).coerceAtLeast(0)
        var cursorRightX = widthPx / 2f + totalLineW / 2f
        val lineCenterY = lineTopY + chosenLayout.lineHeightPx / 2f

        for (mw in line) {
            mw.paint.color = if (mw.item.word.isAyahEnd) effectiveOrnamentColor else effectiveTextColor
            val fm = mw.paint.fontMetrics
            val baselineY = lineCenterY - (fm.ascent + fm.descent) / 2f
            val wordLeftX = cursorRightX - mw.widthPx
            canvas.drawText(mw.item.word.text, wordLeftX, baselineY, mw.paint)
            cursorRightX = wordLeftX - chosenLayout.wordGapPx
        }
        lineTopY += chosenLayout.lineHeightPx
    }

    // 4. Footer: subtle ayah reference + small "FiveLight" wordmark.
    val rangeLabel = if (fromAyah == toAyah) {
        "$surahNameEnglish · $fromAyah"
    } else {
        "$surahNameEnglish · $fromAyah–$toAyah"
    }
    val refLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = effectiveSecondaryColor
        textSize = 24f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL)
    }
    val wordmarkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = effectiveTextColor
        alpha = 225
        textSize = 28f
        letterSpacing = 0.08f
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD)
    }
    canvas.drawText(rangeLabel, widthPx / 2f, finalHeight - bottomPadding - 38f, refLabelPaint)
    canvas.drawText("FiveLight", widthPx / 2f, finalHeight - bottomPadding, wordmarkPaint)

    // 5. Write high-resolution PNG to cacheDir/mushaf_share.
    val dir = getShareCacheDir(context)
    val outputFile = File(dir, "fivelight_s${surahNumber}_${fromAyah}_${toAyah}_${System.currentTimeMillis()}.png")
    cleanupOldShareFiles(dir, keepName = outputFile.name)
    FileOutputStream(outputFile).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    bitmap.recycle()
    return outputFile
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MushafShareScreen(
    visible: Boolean,
    bundle: MushafBundle,
    initialAyah: MushafAyahRef?,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()

    AnimatedVisibility(
        visible = visible && initialAyah != null,
        enter = if (isReducedMotion) {
            fadeIn(snap())
        } else {
            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200))
        },
        exit = if (isReducedMotion) {
            fadeOut(snap())
        } else {
            slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(160))
        },
        modifier = Modifier.fillMaxSize()
    ) {
        if (initialAyah != null) {
            MushafShareScreenContent(
                bundle = bundle,
                initialAyah = initialAyah,
                isDark = isDark,
                onDismiss = onDismiss
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafShareScreenContent(
    bundle: MushafBundle,
    initialAyah: MushafAyahRef,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val coroutineScope = rememberCoroutineScope()
    val isReducedMotion = rememberIsReducedMotion()

    BackHandler(onBack = onDismiss)

    val surah = remember(initialAyah.surah) {
        QuranData.SURAHS_DIRECTORY.firstOrNull { it.number == initialAyah.surah }
    }
    val totalAyahsInSurah = (surah?.versesCount ?: initialAyah.ayah).coerceAtLeast(1)
    val surahNameEnglish = surah?.nameEnglish ?: "Surah ${initialAyah.surah}"

    var fromAyah by remember(initialAyah) {
        mutableIntStateOf(initialAyah.ayah.coerceIn(1, totalAyahsInSurah))
    }
    var toAyah by remember(initialAyah) {
        mutableIntStateOf(initialAyah.ayah.coerceIn(1, totalAyahsInSurah))
    }
    var fromMenuExpanded by remember { mutableStateOf(false) }
    var toMenuExpanded by remember { mutableStateOf(false) }

    var selectedSwatch by remember { mutableStateOf(MushafShareSwatches[1]) } // Default: Sand
    var showColorSwatches by remember { mutableStateOf(false) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var previewPhotoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    // Android Photo Picker (zero storage permissions).
    val albumPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoUri = uri
            showColorSwatches = false
            statusMessage = null
        }
    }

    // System Camera capture via FileProvider (no broad storage or CAMERA manifest permission).
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingCameraFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            val uri = runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
            if (uri != null) {
                selectedPhotoUri = uri
                showColorSwatches = false
                statusMessage = null
            }
        }
        pendingCameraFile = null
    }

    LaunchedEffect(selectedPhotoUri) {
        val uri = selectedPhotoUri
        if (uri == null) {
            previewPhotoBitmap = null
        } else {
            previewPhotoBitmap = withContext(Dispatchers.IO) {
                runCatching { decodeSampledRotatedBitmap(context, uri, maxDimensionPx = 1280) }.getOrNull()
            }
            if (previewPhotoBitmap == null) {
                statusMessage = "Unable to load selected image."
            }
        }
    }

    val shareWords = remember(bundle, initialAyah.surah, fromAyah, toAyah) {
        collectWordsForAyahRange(bundle, initialAyah.surah, fromAyah, toAyah)
    }

    val maxToAyah = minOf(totalAyahsInSurah, fromAyah + MAX_SHARE_AYAHS - 1)
    val selectedRangeCount = (toAyah - fromAyah + 1).coerceAtLeast(1)

    val pageBg = MaterialTheme.colorScheme.background
    val surfaceColor = Color.semanticSurface
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder
    val accentFill = Color.semanticPrimaryAccent
    val accentFg = Color.semanticAccentForeground

    val hasPhoto = previewPhotoBitmap != null
    val cardTextColor = if (hasPhoto) Color.White else selectedSwatch.textColor
    val cardSecondaryText = if (hasPhoto) Color(0xFFE4E4EA) else selectedSwatch.secondaryTextColor
    val cardHeaderColor = if (hasPhoto) Color.White else selectedSwatch.headerTextColor
    val cardFrameTint = when {
        hasPhoto -> Color.White
        selectedSwatch.frameTint != null -> selectedSwatch.frameTint
        else -> null
    }
    val cardOrnamentColor = when {
        hasPhoto || selectedSwatch.isDarkCard -> Color.White
        selectedSwatch.frameTint != null -> selectedSwatch.frameTint!!
        else -> Color(FRAME_NAVY_HEX)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(pageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("mushaf_share_screen")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mushaf_share_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryText
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Ayah",
                        fontFamily = SerifHeaderFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$surahNameEnglish · $selectedRangeCount ${if (selectedRangeCount == 1) "ayah" else "ayahs"} (max $MAX_SHARE_AYAHS)",
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Scrollable body: From/To selectors + live preview card
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Verse range dropdowns: From & To (same surah, To >= From, max 10 ayahs)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MushafRangeDropdownButton(
                        label = "From",
                        valueText = "Ayah $fromAyah",
                        expanded = fromMenuExpanded,
                        onExpandChange = { fromMenuExpanded = it },
                        options = (1..totalAyahsInSurah).toList(),
                        selectedOption = fromAyah,
                        onSelect = { selected ->
                            fromAyah = selected
                            if (toAyah < selected) {
                                toAyah = selected
                            } else if (toAyah > minOf(totalAyahsInSurah, selected + MAX_SHARE_AYAHS - 1)) {
                                toAyah = minOf(totalAyahsInSurah, selected + MAX_SHARE_AYAHS - 1)
                            }
                            fromMenuExpanded = false
                        },
                        surfaceColor = surfaceColor,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        testTag = "mushaf_share_from_dropdown",
                        modifier = Modifier.weight(1f)
                    )

                    MushafRangeDropdownButton(
                        label = "To",
                        valueText = "Ayah $toAyah",
                        expanded = toMenuExpanded,
                        onExpandChange = { toMenuExpanded = it },
                        options = (fromAyah..maxToAyah).toList(),
                        selectedOption = toAyah,
                        onSelect = { selected ->
                            toAyah = selected.coerceIn(fromAyah, maxToAyah)
                            toMenuExpanded = false
                        },
                        surfaceColor = surfaceColor,
                        borderColor = borderColor,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        testTag = "mushaf_share_to_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live design preview card
                val cardShape = RoundedCornerShape(22.dp)
                val previewFontSize = when {
                    shareWords.size <= 12 -> 24.sp
                    shareWords.size <= 30 -> 21.sp
                    shareWords.size <= 60 -> 18.sp
                    shareWords.size <= 110 -> 16.sp
                    else -> 14.sp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .shadow(
                            elevation = if (isDark) 12.dp else 10.dp,
                            shape = cardShape,
                            clip = false
                        )
                        .clip(cardShape)
                        .background(selectedSwatch.background)
                        .border(
                            width = 0.75.dp,
                            color = if (hasPhoto || selectedSwatch.isDarkCard) {
                                Color.White.copy(alpha = 0.14f)
                            } else {
                                Color.Black.copy(alpha = 0.08f)
                            },
                            shape = cardShape
                        )
                        .testTag("mushaf_share_preview_card")
                ) {
                    if (previewPhotoBitmap != null) {
                        Image(
                            bitmap = previewPhotoBitmap!!.asImageBitmap(),
                            contentDescription = "Selected background photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = PHOTO_DARK_OVERLAY_ALPHA))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // assets/mushaf/surah_frame.png + surah-name-v4.ttf ligatures
                        MushafShareSurahFrame(
                            surahNumber = initialAyah.surah,
                            surahNameEnglish = surahNameEnglish,
                            bundle = bundle,
                            frameTint = cardFrameTint,
                            headerColor = cardHeaderColor
                        )

                        // Ayahs rendered with each word's own QPC page font (pN.ttf), RTL wrapping between words.
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            FlowRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                shareWords.forEach { item ->
                                    val wordFontFamily = remember(bundle, item.pageNumber) {
                                        bundle.getPageFontFamily(item.pageNumber)
                                    }
                                    Text(
                                        text = item.word.text,
                                        fontFamily = wordFontFamily,
                                        fontSize = previewFontSize,
                                        lineHeight = previewFontSize * 1.9f,
                                        color = if (item.word.isAyahEnd) cardOrnamentColor else cardTextColor,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Visible
                                    )
                                }
                            }
                        }

                        // Footer: ayah reference + small "FiveLight" wordmark
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (fromAyah == toAyah) {
                                    "$surahNameEnglish · $fromAyah"
                                } else {
                                    "$surahNameEnglish · $fromAyah–$toAyah"
                                },
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                color = cardSecondaryText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "FiveLight",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp,
                                color = cardTextColor.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                if (statusMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = statusMessage.orEmpty(),
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = Color.semanticError,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Bottom control bar: swatch row (expandable), Colour/Album/Camera buttons, Share PNG button
            Surface(
                color = surfaceColor,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Expandable Colour swatch row (9 required colours)
                    AnimatedVisibility(
                        visible = showColorSwatches,
                        enter = if (isReducedMotion) fadeIn(snap()) else expandVertically(tween(180)) + fadeIn(tween(150)),
                        exit = if (isReducedMotion) fadeOut(snap()) else shrinkVertically(tween(160)) + fadeOut(tween(120))
                    ) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mushaf_share_swatch_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(items = MushafShareSwatches, key = { it.id }) { swatch ->
                                val isSelected = !hasPhoto && selectedSwatch.id == swatch.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clickable {
                                            FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                                            selectedPhotoUri = null
                                            selectedSwatch = swatch
                                            statusMessage = null
                                        }
                                        .padding(horizontal = 2.dp)
                                        .testTag("mushaf_share_swatch_${swatch.id}")
                                ) {
                                    Box(
                                        modifier = Modifier.size(48.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(swatch.background)
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) {
                                                        accentFill
                                                    } else {
                                                        borderColor.copy(alpha = 0.85f)
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "${swatch.label} selected",
                                                    tint = swatch.textColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = swatch.label,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 10.sp,
                                        color = if (isSelected) primaryText else mutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Action row: Colour, Album, Camera
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MushafShareToolButton(
                            icon = Icons.Outlined.Palette,
                            label = "Colour",
                            active = showColorSwatches || !hasPhoto,
                            borderColor = borderColor,
                            primaryText = primaryText,
                            accentColor = accentFill,
                            testTag = "mushaf_share_color_button",
                            onClick = {
                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                showColorSwatches = !showColorSwatches
                            },
                            modifier = Modifier.weight(1f)
                        )

                        MushafShareToolButton(
                            icon = Icons.Outlined.PhotoLibrary,
                            label = "Album",
                            active = hasPhoto,
                            borderColor = borderColor,
                            primaryText = primaryText,
                            accentColor = accentFill,
                            testTag = "mushaf_share_album_button",
                            onClick = {
                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                statusMessage = null
                                albumPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )

                        MushafShareToolButton(
                            icon = Icons.Outlined.CameraAlt,
                            label = "Camera",
                            active = false,
                            borderColor = borderColor,
                            primaryText = primaryText,
                            accentColor = accentFill,
                            testTag = "mushaf_share_camera_button",
                            onClick = {
                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                statusMessage = null
                                runCatching {
                                    val tempFile = createTempCameraPhotoFile(context)
                                    pendingCameraFile = tempFile
                                    val photoUri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        tempFile
                                    )
                                    cameraLauncher.launch(photoUri)
                                }.onFailure {
                                    pendingCameraFile = null
                                    statusMessage = "Camera is unavailable on this device."
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Primary Share button: exports high-resolution PNG and opens Android share sheet.
                    Button(
                        onClick = {
                            if (isExporting || shareWords.isEmpty()) return@Button
                            FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                            isExporting = true
                            statusMessage = null
                            val photoUriSnapshot = selectedPhotoUri
                            val swatchSnapshot = selectedSwatch
                            val fromSnapshot = fromAyah
                            val toSnapshot = toAyah
                            val wordsSnapshot = shareWords

                            coroutineScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val exportPhoto = photoUriSnapshot?.let { uri ->
                                            decodeSampledRotatedBitmap(context, uri, maxDimensionPx = 2048)
                                        }
                                        try {
                                            renderMushafShareCardPng(
                                                context = context,
                                                bundle = bundle,
                                                surahNumber = initialAyah.surah,
                                                surahNameEnglish = surahNameEnglish,
                                                fromAyah = fromSnapshot,
                                                toAyah = toSnapshot,
                                                words = wordsSnapshot,
                                                swatch = swatchSnapshot,
                                                backgroundPhoto = exportPhoto
                                            )
                                        } finally {
                                            exportPhoto?.recycle()
                                        }
                                    }
                                }
                                isExporting = false
                                result.onSuccess { file ->
                                    runCatching {
                                        val uri = FileProvider.getUriForFile(
                                            context,
                                            "${context.packageName}.fileprovider",
                                            file
                                        )
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            clipData = ClipData.newRawUri("FiveLight Ayah", uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Share Ayah"))
                                    }.onFailure {
                                        statusMessage = "Unable to open share sheet."
                                    }
                                }.onFailure {
                                    statusMessage = "Could not export image. Please try again."
                                }
                            }
                        },
                        enabled = !isExporting && shareWords.isNotEmpty(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentFill,
                            contentColor = accentFg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .heightIn(min = 52.dp)
                            .testTag("mushaf_share_export_button")
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                color = accentFg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Preparing image…",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Share",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafShareSurahFrame(
    surahNumber: Int,
    surahNameEnglish: String,
    bundle: MushafBundle,
    frameTint: Color?,
    headerColor: Color
) {
    val frame = bundle.surahFrame
    val nameLigature = remember(bundle, surahNumber) {
        bundle.getSurahLigature(surahNumber)
    }

    if (frame != null) {
        val frameAspect = frame.bitmap.width.toFloat() / frame.bitmap.height.toFloat()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(frameAspect),
            contentAlignment = Alignment.Center
        ) {
            val safeCenterWidth = maxWidth * 0.42f
            val safeCenterHeight = maxHeight * 0.54f
            val density = LocalDensity.current
            val headerFontSize = remember(bundle, nameLigature, safeCenterWidth, safeCenterHeight, density) {
                val safeWidthPx = with(density) { safeCenterWidth.toPx() }
                val safeHeightPx = with(density) { safeCenterHeight.toPx() }
                val gapPx = with(density) { 2.dp.toPx() }
                val refPx = 100f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bundle.surahTypeface
                    textSize = refPx
                }
                val iconRatio = paint.measureText(bundle.surahIconLigature) / refPx
                val nameRatio = paint.measureText(nameLigature) / refPx
                val combinedRatio = (iconRatio + nameRatio).coerceAtLeast(0.5f)
                val maxByWidth = ((safeWidthPx - gapPx).coerceAtLeast(1f) / combinedRatio) * 0.94f
                val maxByHeight = safeHeightPx * 0.78f
                with(density) { minOf(maxByWidth, maxByHeight).coerceAtLeast(1f).toSp() }
            }

            Image(
                bitmap = frame.bitmap.asImageBitmap(),
                contentDescription = surahNameEnglish,
                contentScale = ContentScale.Fit,
                colorFilter = frameTint?.let { ColorFilter.tint(it, BlendMode.SrcIn) },
                modifier = Modifier.fillMaxSize()
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .width(safeCenterWidth)
                        .height(safeCenterHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = bundle.surahIconLigature,
                        fontFamily = bundle.surahFontFamily,
                        fontSize = headerFontSize,
                        color = headerColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                    Text(
                        text = nameLigature,
                        fontFamily = bundle.surahFontFamily,
                        fontSize = headerFontSize,
                        color = headerColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    } else {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Text(
                    text = bundle.surahIconLigature,
                    fontFamily = bundle.surahFontFamily,
                    fontSize = 22.sp,
                    color = headerColor,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = nameLigature,
                    fontFamily = bundle.surahFontFamily,
                    fontSize = 22.sp,
                    color = headerColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MushafRangeDropdownButton(
    label: String,
    valueText: String,
    expanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    options: List<Int>,
    selectedOption: Int,
    onSelect: (Int) -> Unit,
    surfaceColor: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(surfaceColor)
                .border(0.85.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .clickable { onExpandChange(true) }
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag(testTag),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontFamily = SpaceGrotesk,
                    fontSize = 10.sp,
                    color = secondaryText,
                    maxLines = 1
                )
                Text(
                    text = valueText,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = primaryText,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Choose $label ayah",
                tint = secondaryText,
                modifier = Modifier.size(20.dp)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandChange(false) },
            containerColor = surfaceColor,
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            options.forEach { ayahNum ->
                val isSelected = ayahNum == selectedOption
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Ayah $ayahNum",
                            fontFamily = SpaceGrotesk,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = primaryText
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.semanticPrimaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        null
                    },
                    onClick = { onSelect(ayahNum) }
                )
            }
        }
    }
}

@Composable
private fun MushafShareToolButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    borderColor: Color,
    primaryText: Color,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) accentColor.copy(alpha = 0.12f) else Color.semanticControl.copy(alpha = 0.55f)
            )
            .border(
                width = if (active) 1.dp else 0.75.dp,
                color = if (active) accentColor.copy(alpha = 0.6f) else borderColor.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else primaryText,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = if (active) accentColor else primaryText,
            maxLines = 1
        )
    }
}
