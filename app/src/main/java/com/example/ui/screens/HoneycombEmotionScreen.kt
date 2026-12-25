package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.EmotionItem
import com.example.data.model.QuranTranslation
import com.example.data.util.DuaItem
import com.example.data.util.EmotionData
import com.example.data.util.EmotionLocalizationData
import com.example.ui.components.CenteredGlassActionHeader
import com.example.ui.components.MorphLanguageMenu
import com.example.ui.components.TopProgressiveBlurContainer
import com.example.ui.components.fiveLightDockGlass
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.rememberPredictiveBackState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import com.example.ui.theme.semanticSurfaceElevated
import com.example.ui.util.LocalVolumeKeyDispatcher
import com.example.ui.util.VolumeKeyEventListener
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

// =========================================================================
// MATHEMATICALLY CONSISTENT 3-4-3-4 STAGGERED HEXAGONAL LATTICE
// =========================================================================

private data class GridSlot(
    val emotionIndex: Int,
    val row: Int,
    val col: Int,
    val logicalX: Float,
    val logicalY: Float
)

private fun generateDense3434RowGrid(count: Int, pitchPx: Float): List<GridSlot> {
    if (count <= 0) return emptyList()

    val slots = mutableListOf<GridSlot>()
    val rowSpacingPx = pitchPx * 0.8660254f // sqrt(3)/2 vertical row pitch

    var remaining = count
    var rowIndex = 0
    val rowCapacities = mutableListOf<Int>()

    while (remaining > 0) {
        val capacity = if (rowIndex % 2 == 0) 3 else 4
        val itemsInRow = minOf(remaining, capacity)
        rowCapacities.add(itemsInRow)
        remaining -= itemsInRow
        rowIndex++
    }

    val totalRows = rowCapacities.size

    var itemIndex = 0
    for (r in 0 until totalRows) {
        val itemsInThisRow = rowCapacities[r]
        val y = (r.toFloat() - (totalRows - 1) / 2.0f) * rowSpacingPx

        for (c in 0 until itemsInThisRow) {
            val x = (c.toFloat() - (itemsInThisRow - 1) / 2.0f) * pitchPx
            slots.add(GridSlot(itemIndex, r, c, x, y))
            itemIndex++
        }
    }

    return slots
}

// =========================================================================
// PRECOMPUTED COLOR & GRADIENT STYLING CACHE
// =========================================================================

private data class PrecomputedBubbleStyle(
    val emotion: EmotionItem,
    val baseColor: Color,
    val gradient: Brush,
    val isDarkText: Boolean
)

private fun adjustLightness(color: Color, deltaFactor: Float): Color {
    val r = color.red
    val g = color.green
    val b = color.blue
    val a = color.alpha

    return if (deltaFactor > 0f) {
        Color(
            red = (r + (1f - r) * deltaFactor).coerceIn(0f, 1f),
            green = (g + (1f - g) * deltaFactor).coerceIn(0f, 1f),
            blue = (b + (1f - b) * deltaFactor).coerceIn(0f, 1f),
            alpha = a
        )
    } else {
        val mult = (1f + deltaFactor).coerceIn(0f, 1f)
        Color(
            red = (r * mult).coerceIn(0f, 1f),
            green = (g * mult).coerceIn(0f, 1f),
            blue = (b * mult).coerceIn(0f, 1f),
            alpha = a
        )
    }
}

// =========================================================================
// CENTRALIZED REST INSETS & FISHEYE-AWARE PAN BOUNDS
// =========================================================================

private val REST_LINE_GAP = 12.dp

private data class HoneycombRestInsetsPx(
    val topRestInsetPx: Float,
    val bottomRestInsetPx: Float,
    val headerBottomPx: Float
)

@Composable
private fun rememberHoneycombRestInsetsPx(
    measuredHeaderTotalHeightPx: Float,
    dockHeightPx: Float,
    dockBottomMarginPx: Float
): HoneycombRestInsetsPx {
    val density = LocalDensity.current
    val statusBarInsetPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarInsetPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val restGapPx = with(density) { REST_LINE_GAP.toPx() }

    val resolvedHeaderTotalPx = if (measuredHeaderTotalHeightPx > 0f) {
        measuredHeaderTotalHeightPx
    } else {
        statusBarInsetPx + with(density) { 56.dp.toPx() }
    }
    val headerHeightPx = (resolvedHeaderTotalPx - statusBarInsetPx).coerceAtLeast(0f)
    val topRestInsetPx = statusBarInsetPx + headerHeightPx + restGapPx

    val resolvedDockHeightPx = if (dockHeightPx >= 0f) {
        dockHeightPx
    } else {
        with(density) { 60.dp.toPx() }
    }
    val resolvedDockBottomMarginPx = if (dockBottomMarginPx >= 0f) {
        dockBottomMarginPx
    } else {
        navBarInsetPx + with(density) { 24.dp.toPx() }
    }
    val bottomRestInsetPx = resolvedDockHeightPx + resolvedDockBottomMarginPx + restGapPx

    return HoneycombRestInsetsPx(
        topRestInsetPx = topRestInsetPx,
        bottomRestInsetPx = bottomRestInsetPx,
        headerBottomPx = statusBarInsetPx + headerHeightPx
    )
}

private class MutablePanBounds(
    var maxPanX: Float = 0f,
    var minPanY: Float = 0f,
    var maxPanY: Float = 0f
)

private const val LENS_S_MAX = 1.06f
private const val LENS_S_MIN = 0.48f
private const val LENS_COMPRESSION_ALPHA = 0.12f

private fun computeBubbleScreenY(
    slot: GridSlot,
    scale: Float,
    panX: Float,
    panY: Float,
    centerY: Float,
    rInnerPx: Float,
    rOuterPx: Float
): Float {
    val dx = slot.logicalX * scale + panX
    val dy = slot.logicalY * scale + panY
    val dist = sqrt(dx * dx + dy * dy)
    val rInner = rInnerPx * scale
    val rOuter = rOuterPx * scale
    val normDist = if (rOuter > rInner) ((dist - rInner) / (rOuter - rInner)).coerceIn(0f, 1f) else 1f
    val compFactor = if (dist > rInner) {
        val compRatio = 1.0f - LENS_COMPRESSION_ALPHA * normDist.toDouble().pow(1.2).toFloat()
        val compDist = rInner + (dist - rInner) * compRatio
        if (dist > 0.0001f) compDist / dist else 1.0f
    } else {
        1.0f
    }
    return centerY + dy * compFactor
}

private fun computeBubbleRadius(
    slot: GridSlot,
    baseDiameterPx: Float,
    scale: Float,
    panX: Float,
    panY: Float,
    rInnerPx: Float,
    rOuterPx: Float
): Float {
    val dx = slot.logicalX * scale + panX
    val dy = slot.logicalY * scale + panY
    val dist = sqrt(dx * dx + dy * dy)
    val rInner = rInnerPx * scale
    val rOuter = rOuterPx * scale
    val normDist = if (rOuter > rInner) ((dist - rInner) / (rOuter - rInner)).coerceIn(0f, 1f) else 1f
    val falloffFraction = 0.5f * (1.0f + cos(Math.PI * normDist).toFloat())
    val itemScale = LENS_S_MIN + (LENS_S_MAX - LENS_S_MIN) * falloffFraction
    return (baseDiameterPx * scale * itemScale) * 0.5f
}

private fun measureCloudTopScreenY(
    slots: List<GridSlot>,
    topCandidateIndices: IntArray,
    baseDiameterPx: Float,
    scale: Float,
    panX: Float,
    panY: Float,
    centerY: Float,
    rInnerPx: Float,
    rOuterPx: Float
): Float {
    var minTop = Float.MAX_VALUE
    for (i in topCandidateIndices.indices) {
        val slot = slots[topCandidateIndices[i]]
        val y = computeBubbleScreenY(slot, scale, panX, panY, centerY, rInnerPx, rOuterPx)
        val r = computeBubbleRadius(slot, baseDiameterPx, scale, panX, panY, rInnerPx, rOuterPx)
        val top = y - r
        if (top < minTop) minTop = top
    }
    return minTop
}

private fun measureCloudBottomScreenY(
    slots: List<GridSlot>,
    bottomCandidateIndices: IntArray,
    baseDiameterPx: Float,
    scale: Float,
    panX: Float,
    panY: Float,
    centerY: Float,
    rInnerPx: Float,
    rOuterPx: Float
): Float {
    var maxBottom = -Float.MAX_VALUE
    for (i in bottomCandidateIndices.indices) {
        val slot = slots[bottomCandidateIndices[i]]
        val y = computeBubbleScreenY(slot, scale, panX, panY, centerY, rInnerPx, rOuterPx)
        val r = computeBubbleRadius(slot, baseDiameterPx, scale, panX, panY, rInnerPx, rOuterPx)
        val bottom = y + r
        if (bottom > maxBottom) maxBottom = bottom
    }
    return maxBottom
}

private inline fun solveMonotonicRoot(
    lowBound: Float,
    highBound: Float,
    crossinline eval: (Float) -> Float
): Float {
    var lo = lowBound
    var hi = highBound
    for (step in 0 until 22) {
        val mid = (lo + hi) * 0.5f
        if (eval(mid) < 0f) {
            lo = mid
        } else {
            hi = mid
        }
    }
    return (lo + hi) * 0.5f
}

private fun solvePanBounds(
    outBounds: MutablePanBounds,
    slots: List<GridSlot>,
    topCandidateIndices: IntArray,
    bottomCandidateIndices: IntArray,
    minLogicalX: Float,
    maxLogicalX: Float,
    minLogicalY: Float,
    maxLogicalY: Float,
    baseDiameterPx: Float,
    baseScale: Float,
    panXForVertical: Float,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    topRestInsetPx: Float,
    bottomRestInsetPx: Float,
    rInnerPx: Float,
    rOuterPx: Float,
    densityPx: Float
) {
    if (slots.isEmpty() || topCandidateIndices.isEmpty() || bottomCandidateIndices.isEmpty()) {
        outBounds.maxPanX = 0f
        outBounds.minPanY = 0f
        outBounds.maxPanY = 0f
        return
    }

    // Horizontal pan bounds: keep existing 24dp (>= 16dp) side clearance at all zoom levels.
    val radiusPadding = (baseDiameterPx / 2f) * baseScale * LENS_S_MAX + (24f * densityPx)
    val contentWidthPx = (maxLogicalX - minLogicalX) * baseScale + 2f * radiusPadding
    val maxPanX = if (contentWidthPx <= viewportWidthPx) {
        0f
    } else {
        (contentWidthPx - viewportWidthPx) * 0.5f
    }

    val clampedPanX = panXForVertical.coerceIn(-maxPanX, maxPanX)
    val centerY = viewportHeightPx * 0.5f
    val restTopY = topRestInsetPx.coerceIn(0f, viewportHeightPx)
    val restBottomY = (viewportHeightPx - bottomRestInsetPx).coerceIn(restTopY, viewportHeightPx)
    val clearMidY = (restTopY + restBottomY) * 0.5f

    val searchExtent = (abs(maxLogicalY) + abs(minLogicalY)) * baseScale +
        viewportHeightPx * 2f + baseDiameterPx * baseScale * 2f

    // At panYAtTopLimit, the top edge of the outermost top row rests exactly at topRestInsetPx.
    val panYAtTopLimit = solveMonotonicRoot(-searchExtent, searchExtent) { candidatePanY ->
        measureCloudTopScreenY(
            slots, topCandidateIndices, baseDiameterPx, baseScale,
            clampedPanX, candidatePanY, centerY, rInnerPx, rOuterPx
        ) - restTopY
    }

    // At panYAtBottomLimit, the bottom edge of the outermost bottom row rests at (height - bottomRestInsetPx).
    val panYAtBottomLimit = solveMonotonicRoot(-searchExtent, searchExtent) { candidatePanY ->
        measureCloudBottomScreenY(
            slots, bottomCandidateIndices, baseDiameterPx, baseScale,
            clampedPanX, candidatePanY, centerY, rInnerPx, rOuterPx
        ) - restBottomY
    }

    outBounds.maxPanX = maxPanX
    if (panYAtTopLimit <= panYAtBottomLimit) {
        // Cloud fits completely inside the vertical clear zone: center vertically and disable vertical panning.
        val panYCentered = solveMonotonicRoot(-searchExtent, searchExtent) { candidatePanY ->
            val topY = measureCloudTopScreenY(
                slots, topCandidateIndices, baseDiameterPx, baseScale,
                clampedPanX, candidatePanY, centerY, rInnerPx, rOuterPx
            )
            val bottomY = measureCloudBottomScreenY(
                slots, bottomCandidateIndices, baseDiameterPx, baseScale,
                clampedPanX, candidatePanY, centerY, rInnerPx, rOuterPx
            )
            ((topY + bottomY) * 0.5f) - clearMidY
        }
        outBounds.minPanY = panYCentered
        outBounds.maxPanY = panYCentered
    } else {
        outBounds.minPanY = panYAtBottomLimit
        outBounds.maxPanY = panYAtTopLimit
    }
}

// =========================================================================
// EXACT COORDINATE-TRANSFORMED HIT-TESTING FOR TAPS
// =========================================================================

private fun findTappedEmotion(
    tapX: Float,
    tapY: Float,
    emotions: List<EmotionItem>,
    gridSlots: List<GridSlot>,
    baseDiameterPx: Float,
    pitchPx: Float,
    panX: Float,
    panY: Float,
    baseScale: Float,
    viewportWidthPx: Float,
    viewportHeightPx: Float,
    rInnerPx: Float,
    rOuterPx: Float
): EmotionItem? {
    var closestEmotion: EmotionItem? = null
    var minDistance = Float.MAX_VALUE

    val centerX = viewportWidthPx / 2f
    val centerY = viewportHeightPx / 2f

    val S_MAX = LENS_S_MAX
    val S_MIN = LENS_S_MIN
    val compressionAlpha = LENS_COMPRESSION_ALPHA

    emotions.forEachIndexed { index, emotion ->
        val slot = gridSlots.getOrNull(index) ?: return@forEachIndexed

        val pannedX = slot.logicalX * baseScale + panX
        val pannedY = slot.logicalY * baseScale + panY

        val dx = pannedX
        val dy = pannedY
        val dist = sqrt(dx * dx + dy * dy)

        val normDist = if (rOuterPx > rInnerPx) ((dist - rInnerPx) / (rOuterPx - rInnerPx)).coerceIn(0f, 1f) else 1f
        val falloffFraction = 0.5f * (1.0f + cos(Math.PI * normDist).toFloat())
        val itemScale = S_MIN + (S_MAX - S_MIN) * falloffFraction

        val compFactor = if (dist > rInnerPx) {
            val u = normDist
            val compRatio = 1.0f - compressionAlpha * u.toDouble().pow(1.2).toFloat()
            val compDist = rInnerPx + (dist - rInnerPx) * compRatio
            if (dist > 0.0001f) compDist / dist else 1.0f
        } else {
            1.0f
        }

        val compressedDx = dx * compFactor
        val compressedDy = dy * compFactor

        val screenX = centerX + compressedDx
        val screenY = centerY + compressedDy

        val renderedDiameterPx = baseDiameterPx * baseScale * itemScale

        val margin = renderedDiameterPx / 2f + 16f
        val isVisible = screenX >= -margin && screenX <= viewportWidthPx + margin &&
                screenY >= -margin && screenY <= viewportHeightPx + margin

        if (isVisible) {
            val dTouchX = tapX - screenX
            val dTouchY = tapY - screenY
            val touchDist = sqrt(dTouchX * dTouchX + dTouchY * dTouchY)
            val radius = renderedDiameterPx / 2f

            if (touchDist <= radius && touchDist < minDistance) {
                minDistance = touchDist
                closestEmotion = emotion
            }
        }
    }
    return closestEmotion
}

// =========================================================================
// MAIN HONEYCOMB EMOTION EXPLORER SCREEN
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HoneycombEmotionScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    dockHeightPx: Float = -1f,
    dockBottomMarginPx: Float = -1f,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onSelectTranslation: (QuranTranslation) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val volumeDispatcher = LocalVolumeKeyDispatcher.current
    val density = LocalDensity.current
    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }

    var selectedEmotionForDetail by remember { mutableStateOf<EmotionItem?>(null) }
    var pressedEmotionId by remember { mutableStateOf<String?>(null) }
    var showZoomBadge by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val bookmarkedDuaIds by remember(selectedEmotionForDetail) {
        mutableStateOf(getSavedDuaBookmarks(context))
    }

    // Predictive back
    val predictiveBackState = rememberPredictiveBackState()
    RegisterPredictiveBackHandler(
        enabled = true,
        backState = predictiveBackState,
        onBack = onBack
    )

    val filteredEmotions = remember { EmotionData.ALL_EMOTIONS }
    val localizedByEmotionId = remember(filteredEmotions, selectedTranslation) {
        filteredEmotions.associate { emotion ->
            emotion.id to EmotionLocalizationData.resolveEmotion(context, emotion, selectedTranslation)
        }
    }

    // Primitive Float States to drive GPU graphicsLayer transforms with zero recomposition
    val scaleState = remember { mutableFloatStateOf(1.0f) }
    val panXState = remember { mutableFloatStateOf(0f) }
    val panYState = remember { mutableFloatStateOf(0f) }
    var hasUserInteracted by remember { mutableStateOf(false) }

    var flingJob by remember { mutableStateOf<Job?>(null) }
    var reclampJob by remember { mutableStateOf<Job?>(null) }
    val scratchBounds = remember { MutablePanBounds() }
    var zoomReclampTrigger by remember { mutableIntStateOf(0) }

    val triggerZoomStep: (Float) -> Unit = { factor ->
        flingJob?.cancel()
        reclampJob?.cancel()
        hasUserInteracted = true
        val oldScale = scaleState.floatValue
        val newScale = (oldScale * factor).coerceIn(0.70f, 1.80f)
        val ratio = if (oldScale > 0.0001f) newScale / oldScale else 1f
        panXState.floatValue *= ratio
        panYState.floatValue *= ratio
        scaleState.floatValue = newScale
        zoomReclampTrigger++
        showZoomBadge = true
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    // Auto-hide volume zoom badge after 1.1 seconds
    LaunchedEffect(showZoomBadge) {
        if (showZoomBadge) {
            delay(1100L)
            showZoomBadge = false
        }
    }

    // Register Volume Up / Down Key Listener for physical button zooming
    DisposableEffect(volumeDispatcher) {
        val listener = object : VolumeKeyEventListener {
            override fun onVolumeKeyDown(keyCode: Int): Boolean {
                if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
                    triggerZoomStep(1.12f)
                    return true
                } else if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                    triggerZoomStep(0.88f)
                    return true
                }
                return false
            }

            override fun onVolumeKeyUp(keyCode: Int): Boolean {
                return keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
            }
        }
        volumeDispatcher?.setVolumeKeyEventListener(listener)
        onDispose {
            volumeDispatcher?.setVolumeKeyEventListener(null)
        }
    }

    val headerHazeState = remember { HazeState() }
    var measuredHeaderTotalHeightPx by remember { mutableFloatStateOf(-1f) }
    val restInsets = rememberHoneycombRestInsetsPx(
        measuredHeaderTotalHeightPx = measuredHeaderTotalHeightPx,
        dockHeightPx = dockHeightPx,
        dockBottomMarginPx = dockBottomMarginPx
    )
    val headerBottomDp = with(density) { restInsets.headerBottomPx.toDp() }
    val topRestInsetDp = with(density) { restInsets.topRestInsetPx.toDp() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopProgressiveBlurContainer(
            anchorHeight = 0.dp,
            transitionHeight = topRestInsetDp,
            backgroundColor = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = headerHazeState)
                .background(MaterialTheme.colorScheme.background)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .testTag("honeycomb_canvas")
            ) {
                val viewportWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(100f)
                val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(100f)

                val baseDiameterPx = with(density) { 80.dp.toPx() }
                val gapPx = with(density) { 10.dp.toPx() }
                val pitchPx = baseDiameterPx + gapPx // Exactly 1.125x diameter
                val rInnerPx = with(density) { 110.dp.toPx() }
                val rOuterPx = kotlin.math.max(viewportWidthPx, viewportHeightPx) * 0.65f

                // Precompute Dense 3-4-3-4 Staggered Row Grid Slots and extreme-row indices once
                val gridSlots = remember(filteredEmotions.size, pitchPx) {
                    generateDense3434RowGrid(filteredEmotions.size, pitchPx)
                }
                val gridMetrics = remember(gridSlots, pitchPx) {
                    var minX = 0f
                    var maxX = 0f
                    var minY = 0f
                    var maxY = 0f
                    if (gridSlots.isNotEmpty()) {
                        minX = Float.MAX_VALUE
                        maxX = -Float.MAX_VALUE
                        minY = Float.MAX_VALUE
                        maxY = -Float.MAX_VALUE
                        for (i in gridSlots.indices) {
                            val s = gridSlots[i]
                            if (s.logicalX < minX) minX = s.logicalX
                            if (s.logicalX > maxX) maxX = s.logicalX
                            if (s.logicalY < minY) minY = s.logicalY
                            if (s.logicalY > maxY) maxY = s.logicalY
                        }
                    }
                    val topThreshold = minY + pitchPx * 0.95f
                    val bottomThreshold = maxY - pitchPx * 0.95f
                    val topIndices = ArrayList<Int>(8)
                    val bottomIndices = ArrayList<Int>(8)
                    for (i in gridSlots.indices) {
                        val y = gridSlots[i].logicalY
                        if (y <= topThreshold) topIndices.add(i)
                        if (y >= bottomThreshold) bottomIndices.add(i)
                    }
                    object {
                        val minLogicalX = minX
                        val maxLogicalX = maxX
                        val minLogicalY = minY
                        val maxLogicalY = maxY
                        val topCandidateIndices = topIndices.toIntArray()
                        val bottomCandidateIndices = bottomIndices.toIntArray()
                    }
                }

                // Precompute Bubble Color Styles once per theme to eliminate allocations during drag
                val precomputedStyles = remember(filteredEmotions, isDark, baseDiameterPx) {
                    filteredEmotions.map { emotion ->
                        val bubbleColor = if (isDark) emotion.colorDark else emotion.colorLight
                        val lightColor = adjustLightness(bubbleColor, +0.08f)
                        val darkColor = adjustLightness(bubbleColor, -0.08f)
                        val diamPx = baseDiameterPx

                        val gradient = Brush.radialGradient(
                            colors = listOf(lightColor, bubbleColor, darkColor),
                            center = Offset(diamPx * 0.35f, diamPx * 0.30f),
                            radius = diamPx * 0.85f
                        )
                        PrecomputedBubbleStyle(emotion, bubbleColor, gradient, emotion.isDarkText)
                    }
                }

                val centerX = viewportWidthPx / 2f
                val centerY = viewportHeightPx / 2f
                val boxLeftPx = centerX - baseDiameterPx / 2f
                val boxTopPx = centerY - baseDiameterPx / 2f
                val boxLeftDp = with(density) { boxLeftPx.toDp() }
                val boxTopDp = with(density) { boxTopPx.toDp() }
                val baseDiameterDp = with(density) { baseDiameterPx.toDp() }

                val latestRestInsets by rememberUpdatedState(restInsets)
                val latestViewportWidthPx by rememberUpdatedState(viewportWidthPx)
                val latestViewportHeightPx by rememberUpdatedState(viewportHeightPx)
                val latestBaseDiameterPx by rememberUpdatedState(baseDiameterPx)
                val latestPitchPx by rememberUpdatedState(pitchPx)
                val latestRInnerPx by rememberUpdatedState(rInnerPx)
                val latestROuterPx by rememberUpdatedState(rOuterPx)
                val latestDensityPx by rememberUpdatedState(density.density)
                val latestGridSlots by rememberUpdatedState(gridSlots)
                val latestGridMetrics by rememberUpdatedState(gridMetrics)

                fun resolveBounds(outBounds: MutablePanBounds, scale: Float, panX: Float) {
                    val m = latestGridMetrics
                    val insets = latestRestInsets
                    solvePanBounds(
                        outBounds = outBounds,
                        slots = latestGridSlots,
                        topCandidateIndices = m.topCandidateIndices,
                        bottomCandidateIndices = m.bottomCandidateIndices,
                        minLogicalX = m.minLogicalX,
                        maxLogicalX = m.maxLogicalX,
                        minLogicalY = m.minLogicalY,
                        maxLogicalY = m.maxLogicalY,
                        baseDiameterPx = latestBaseDiameterPx,
                        baseScale = scale,
                        panXForVertical = panX,
                        viewportWidthPx = latestViewportWidthPx,
                        viewportHeightPx = latestViewportHeightPx,
                        topRestInsetPx = insets.topRestInsetPx,
                        bottomRestInsetPx = insets.bottomRestInsetPx,
                        rInnerPx = latestRInnerPx,
                        rOuterPx = latestROuterPx,
                        densityPx = latestDensityPx
                    )
                }

                fun launchAnimateReclamp() {
                    reclampJob?.cancel()
                    resolveBounds(scratchBounds, scaleState.floatValue, panXState.floatValue)
                    val targetX = panXState.floatValue.coerceIn(-scratchBounds.maxPanX, scratchBounds.maxPanX)
                    resolveBounds(scratchBounds, scaleState.floatValue, targetX)
                    val targetY = panYState.floatValue.coerceIn(scratchBounds.minPanY, scratchBounds.maxPanY)
                    val startX = panXState.floatValue
                    val startY = panYState.floatValue
                    if (abs(targetX - startX) < 0.25f && abs(targetY - startY) < 0.25f) {
                        panXState.floatValue = targetX
                        panYState.floatValue = targetY
                        return
                    }
                    reclampJob = coroutineScope.launch {
                        animate(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                        ) { progress, _ ->
                            val nextX = startX + (targetX - startX) * progress
                            val nextY = startY + (targetY - startY) * progress
                            panXState.floatValue = nextX
                            panYState.floatValue = nextY
                        }
                        // Final hard clamp in case rest insets shifted slightly during animation
                        resolveBounds(scratchBounds, scaleState.floatValue, panXState.floatValue)
                        val finalX = panXState.floatValue.coerceIn(-scratchBounds.maxPanX, scratchBounds.maxPanX)
                        resolveBounds(scratchBounds, scaleState.floatValue, finalX)
                        panXState.floatValue = finalX
                        panYState.floatValue = panYState.floatValue.coerceIn(scratchBounds.minPanY, scratchBounds.maxPanY)
                    }
                }

                // Start at top limit (Row 0 resting at topRestInset) until user interacts,
                // and keep bounds valid across rotation, font scale, inset, and size changes.
                SideEffect {
                    if (!hasUserInteracted && gridSlots.isNotEmpty()) {
                        resolveBounds(scratchBounds, scaleState.floatValue, 0f)
                        panXState.floatValue = 0f.coerceIn(-scratchBounds.maxPanX, scratchBounds.maxPanX)
                        panYState.floatValue = scratchBounds.maxPanY
                    }
                }

                LaunchedEffect(zoomReclampTrigger) {
                    if (zoomReclampTrigger > 0) {
                        launchAnimateReclamp()
                    }
                }

                LaunchedEffect(
                    restInsets.topRestInsetPx,
                    restInsets.bottomRestInsetPx,
                    viewportWidthPx,
                    viewportHeightPx
                ) {
                    if (hasUserInteracted) {
                        launchAnimateReclamp()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            var isDragging = false
                            var didZoom = false
                            var totalDrag = Offset.Zero
                            var lastTouchTime = 0L
                            val velocityTracker = VelocityTracker()
                            val dragTouchSlopPx = with(density) { 6.dp.toPx() }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                flingJob?.cancel()
                                reclampJob?.cancel()

                                lastTouchTime = System.currentTimeMillis()
                                totalDrag = Offset.Zero
                                isDragging = false
                                didZoom = false
                                velocityTracker.resetTracking()
                                velocityTracker.addPosition(down.uptimeMillis, down.position)

                                val curCenterX = latestViewportWidthPx * 0.5f
                                val curCenterY = latestViewportHeightPx * 0.5f

                                do {
                                    val event = awaitPointerEvent()
                                    val zoomFactor = event.calculateZoom()
                                    val panAmount = event.calculatePan()

                                    if (event.changes.size > 1 && (zoomFactor != 1.0f || panAmount != Offset.Zero)) {
                                        hasUserInteracted = true
                                        didZoom = true
                                        val oldScale = scaleState.floatValue
                                        val newScale = (oldScale * zoomFactor).coerceIn(0.70f, 1.80f)
                                        val scaleRatio = if (oldScale > 0.0001f) newScale / oldScale else 1f
                                        val centroid = event.calculateCentroid(useCurrent = true)
                                        val focalX = if (centroid != Offset.Unspecified) centroid.x - curCenterX else 0f
                                        val focalY = if (centroid != Offset.Unspecified) centroid.y - curCenterY else 0f

                                        panXState.floatValue =
                                            panXState.floatValue * scaleRatio + focalX * (1f - scaleRatio) + panAmount.x
                                        panYState.floatValue =
                                            panYState.floatValue * scaleRatio + focalY * (1f - scaleRatio) + panAmount.y
                                        scaleState.floatValue = newScale

                                        isDragging = true
                                        event.changes.forEach { it.consume() }
                                    } else if (panAmount != Offset.Zero) {
                                        totalDrag += panAmount
                                        if (totalDrag.getDistance() > dragTouchSlopPx) {
                                            isDragging = true
                                        }
                                        if (isDragging) {
                                            hasUserInteracted = true
                                            val currentScale = scaleState.floatValue
                                            resolveBounds(scratchBounds, currentScale, panXState.floatValue)
                                            val nextPanX = (panXState.floatValue + panAmount.x)
                                                .coerceIn(-scratchBounds.maxPanX, scratchBounds.maxPanX)
                                            resolveBounds(scratchBounds, currentScale, nextPanX)
                                            val nextPanY = (panYState.floatValue + panAmount.y)
                                                .coerceIn(scratchBounds.minPanY, scratchBounds.maxPanY)

                                            panXState.floatValue = nextPanX
                                            panYState.floatValue = nextPanY

                                            val change = event.changes.firstOrNull { it.pressed }
                                            if (change != null) {
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                            }

                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                val duration = System.currentTimeMillis() - lastTouchTime

                                if (didZoom) {
                                    launchAnimateReclamp()
                                } else if (isDragging) {
                                    val velocity = velocityTracker.calculateVelocity()
                                    val vx = velocity.x
                                    val vy = velocity.y
                                    val speed = sqrt(vx * vx + vy * vy)

                                    if (speed > 150f) {
                                        flingJob = coroutineScope.launch {
                                            var currentVx = vx.coerceIn(-4000f, 4000f)
                                            var currentVy = vy.coerceIn(-4000f, 4000f)
                                            var lastNanos = System.nanoTime()

                                            while (abs(currentVx) > 20f || abs(currentVy) > 20f) {
                                                withFrameNanos { frameTime ->
                                                    val dt = (frameTime - lastNanos) / 1_000_000_000f
                                                    lastNanos = frameTime
                                                    if (dt in 0.001f..0.1f) {
                                                        val currentScale = scaleState.floatValue
                                                        resolveBounds(scratchBounds, currentScale, panXState.floatValue)
                                                        val maxPanX = scratchBounds.maxPanX
                                                        val nextX = (panXState.floatValue + currentVx * dt)
                                                            .coerceIn(-maxPanX, maxPanX)

                                                        resolveBounds(scratchBounds, currentScale, nextX)
                                                        val minPanY = scratchBounds.minPanY
                                                        val maxPanY = scratchBounds.maxPanY
                                                        val nextY = (panYState.floatValue + currentVy * dt)
                                                            .coerceIn(minPanY, maxPanY)

                                                        if (nextX <= -maxPanX || nextX >= maxPanX) currentVx = 0f
                                                        if (nextY <= minPanY || nextY >= maxPanY) currentVy = 0f

                                                        panXState.floatValue = nextX
                                                        panYState.floatValue = nextY

                                                        val decay = 0.88f.pow(dt * 60f)
                                                        currentVx *= decay
                                                        currentVy *= decay
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else if (duration < 300L) {
                                    val tapX = down.position.x
                                    val tapY = down.position.y

                                    val currentScale = scaleState.floatValue
                                    val currentPanX = panXState.floatValue
                                    val currentPanY = panYState.floatValue

                                    val tapped = findTappedEmotion(
                                        tapX = tapX,
                                        tapY = tapY,
                                        emotions = filteredEmotions,
                                        gridSlots = latestGridSlots,
                                        baseDiameterPx = latestBaseDiameterPx,
                                        pitchPx = latestPitchPx,
                                        panX = currentPanX,
                                        panY = currentPanY,
                                        baseScale = currentScale,
                                        viewportWidthPx = latestViewportWidthPx,
                                        viewportHeightPx = latestViewportHeightPx,
                                        rInnerPx = latestRInnerPx * currentScale,
                                        rOuterPx = latestROuterPx * currentScale
                                    )

                                    if (tapped != null) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pressedEmotionId = tapped.id
                                        coroutineScope.launch {
                                            delay(80L)
                                            pressedEmotionId = null
                                            selectedEmotionForDetail = tapped
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    if (precomputedStyles.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No emotions found",
                                fontFamily = SerifHeaderFont,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.semanticPrimaryText
                            )
                        }
                    } else {
                        // Render 50 Spatial Honeycomb Bubbles driven by GPU graphicsLayer
                        val measurer = rememberTextMeasurer()
                        val maxWidthPx = with(LocalDensity.current) { (baseDiameterDp * 0.82f).toPx() }
                        val wordBreakRegex = remember { Regex("(?<=-)|\\s+") }
                        precomputedStyles.forEachIndexed { index, style ->
                            val slot = gridSlots.getOrNull(index) ?: return@forEachIndexed
                            val emotion = style.emotion
                            val isPressed = pressedEmotionId == emotion.id
                            val isBookmarked = bookmarkedDuaIds.contains(emotion.duaItem.id)

                            Box(
                                modifier = Modifier
                                    .offset(x = boxLeftDp, y = boxTopDp)
                                    .size(baseDiameterDp)
                                    .graphicsLayer {
                                        val px = panXState.floatValue
                                        val py = panYState.floatValue
                                        val sc = scaleState.floatValue

                                        val pannedX = slot.logicalX * sc + px
                                        val pannedY = slot.logicalY * sc + py

                                        val dx = pannedX
                                        val dy = pannedY
                                        val dist = sqrt(dx * dx + dy * dy)

                                        val rInner = rInnerPx * sc
                                        val rOuter = rOuterPx * sc

                                        val S_MAX = 1.06f
                                        val S_MIN = 0.48f

                                        val normDist = if (rOuter > rInner) ((dist - rInner) / (rOuter - rInner)).coerceIn(0f, 1f) else 1f
                                        val falloffFraction = 0.5f * (1.0f + cos(Math.PI * normDist).toFloat())
                                        val itemScale = S_MIN + (S_MAX - S_MIN) * falloffFraction

                                        val compressionAlpha = 0.12f
                                        val compFactor = if (dist > rInner) {
                                            val u = normDist
                                            val compRatio = 1.0f - compressionAlpha * u.toDouble().pow(1.2).toFloat()
                                            val compDist = rInner + (dist - rInner) * compRatio
                                            if (dist > 0.0001f) compDist / dist else 1.0f
                                        } else {
                                            1.0f
                                        }

                                        val compressedDx = dx * compFactor
                                        val compressedDy = dy * compFactor

                                        val screenX = centerX + compressedDx
                                        val screenY = centerY + compressedDy

                                        val renderedDiameter = baseDiameterPx * sc * itemScale
                                        val margin = renderedDiameter / 2f + 16f
                                        val isVisible = screenX >= -margin && screenX <= viewportWidthPx + margin &&
                                                screenY >= -margin && screenY <= viewportHeightPx + margin

                                        if (!isVisible) {
                                            alpha = 0f
                                        } else {
                                            alpha = 1f
                                            translationX = compressedDx
                                            translationY = compressedDy

                                            val totalScale = itemScale * sc * (if (isPressed) 0.92f else 1.0f)
                                            scaleX = totalScale
                                            scaleY = totalScale
                                        }
                                    }
                                    .shadow(
                                        elevation = if (isDark) 3.dp else 2.dp,
                                        shape = CircleShape
                                    )
                                    .clip(CircleShape)
                                    .background(style.gradient)
                                    .border(
                                        border = BorderStroke(0.75.dp, Color.White.copy(alpha = if (isDark) 0.12f else 0.22f)),
                                        shape = CircleShape
                                    )
                                    .padding(3.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val displayName = localizedByEmotionId[emotion.id]?.name ?: emotion.name
                                val label = when (displayName) {
                                    "Adm-e-Tahaffuz" -> "Adm-e-\nTahaffuz"
                                    "Ghair-yaqeeni" -> "Ghair-\nyaqeeni"
                                    "Pur-aitmaad" -> "Pur-\naitmaad"
                                    "Be-yaqeeni" -> "Be-\nyaqeeni"
                                    "Pur-sukoon" -> "Pur-\nsukoon"
                                    "Be-aaraam" -> "Be-\naaraam"
                                    "Khudkushi ke Khayal" -> "Khudkushi\nke Khayal"
                                    "Mohabbat ki Kami" -> "Mohabbat\nki Kami"
                                    "Purani Yaadein" -> "Purani\nYaadein"
                                    "Shadeed Ghussa" -> "Shadeed\nGhussa"
                                    "Bhatka Hua" -> "Bhatka\nHua"
                                    "Bojh Tale" -> "Bojh\nTale"
                                    "Dil Aazari" -> "Dil\nAazari"
                                    else -> displayName
                                }
                                val labelColor = if (style.isDarkText) Color(0xFF1F2937) else Color.White
                                val baseStyle = remember(labelColor) {
                                    TextStyle(
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = labelColor
                                    )
                                }
                                val fontSize = remember(label, maxWidthPx, baseStyle) {
                                    val parts = label.split(wordBreakRegex).filter { it.isNotEmpty() }
                                    var size = baseStyle.fontSize.value
                                    while (size > 8f && parts.any {
                                            measurer.measure(
                                                text = it,
                                                style = baseStyle.copy(fontSize = size.sp),
                                                softWrap = false,
                                                maxLines = 1
                                            ).size.width > maxWidthPx
                                        }
                                    ) size -= 0.5f
                                    size.sp
                                }
                                Text(
                                    text = label,
                                    style = baseStyle.copy(fontSize = fontSize),
                                    textAlign = TextAlign.Center,
                                    softWrap = false
                                )

                                if (isBookmarked) {
                                    Icon(
                                        imageVector = Icons.Filled.Bookmark,
                                        contentDescription = "Bookmarked",
                                        tint = if (style.isDarkText) Color(0xFF1F2937).copy(alpha = 0.85f) else Color.White.copy(alpha = 0.90f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 4.dp, end = 4.dp)
                                            .size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Volume Zoom Toast Feedback Badge
                AnimatedVisibility(
                    visible = showZoomBadge,
                    enter = fadeIn(animationSpec = tween(150)),
                    exit = fadeOut(animationSpec = tween(250)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = headerBottomDp + 8.dp, end = 16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.semanticSurfaceElevated.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, Color.semanticBorder),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = "${(scaleState.floatValue * 100).roundToInt()}%",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.semanticPrimaryText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        }

        // Floating symmetric three-part glass header matching Dua Library: Back | Centred Title | Spacer.
        CenteredGlassActionHeader(
            title = "I Am Feeling",
            hazeState = headerHazeState,
            onBack = onBack,
            trailingIcon = Icons.Outlined.Translate,
            trailingContentDescription = "Translation",
            onTrailingClick = {},
            titleColor = Color.semanticPrimaryText,
            iconTint = Color.semanticPrimaryText,
            backContentDescription = stringResource(R.string.action_back),
            backButtonTestTag = "honeycomb_back_button",
            trailingButtonTestTag = "honeycomb_translation_btn",
            showTrailingButton = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { size ->
                    measuredHeaderTotalHeightPx = size.height.toFloat()
                }
        )

        MorphLanguageMenu(
            options = QuranTranslation.entries.map { it.displayName },
            selected = selectedTranslation.displayName,
            onSelect = { name ->
                QuranTranslation.entries
                    .firstOrNull { it.displayName == name }
                    ?.let(onSelectTranslation)
            },
            glass = { shape ->
                Modifier.fiveLightDockGlass(
                    hazeState = headerHazeState,
                    shape = shape,
                    isDark = isDark
                )
            },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = "Translation",
                    tint = Color.semanticPrimaryText
                )
            },
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 8.dp, end = 15.dp)
        )
    }

    // Emotion Detail Bottom Sheet
    if (selectedEmotionForDetail != null) {
        EmotionDetailBottomSheet(
            emotion = selectedEmotionForDetail!!,
            selectedTranslation = selectedTranslation,
            onDismiss = { selectedEmotionForDetail = null }
        )
    }
}

private var lastEmotionShareTimestamp = 0L

private fun shareEmotionDuaText(
    context: Context,
    dua: DuaItem,
    title: String,
    meaning: String
) {
    val currentTime = System.currentTimeMillis()
    if (currentTime - lastEmotionShareTimestamp < 800L) {
        return
    }
    lastEmotionShareTimestamp = currentTime

    val shareContent = buildString {
        appendLine("✨ $title")
        appendLine()
        appendLine(dua.arabic)
        appendLine()
        appendLine(dua.transliteration)
        appendLine()
        appendLine("Translation:")
        appendLine("\"$meaning\"")
        if (!dua.reference.isNullOrBlank()) {
            appendLine()
            appendLine("📚 Source: ${dua.reference} (${dua.authenticityGrade})")
        }
        if (!dua.recommendedCount.isNullOrBlank()) {
            appendLine("⏱️ Recommended: ${dua.recommendedCount}")
        }
        appendLine()
        append("— Shared via FiveLight")
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, shareContent)
    }

    val chooser = Intent.createChooser(intent, "Share Supplication")
    val activity = context.findActivity()
    if (activity != null) {
        activity.startActivity(chooser)
    } else {
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

// =========================================================================
// EMOTION DUA DETAIL BOTTOM SHEET
// =========================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmotionDetailBottomSheet(
    emotion: EmotionItem,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }

    val dua = emotion.duaItem
    val localized = remember(emotion, selectedTranslation) {
        EmotionLocalizationData.resolveEmotion(context, emotion, selectedTranslation)
    }
    var isBookmarked by remember { mutableStateOf(getSavedDuaBookmarks(context).contains(dua.id)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.semanticSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isDark) emotion.colorDark.copy(alpha = 0.25f) else emotion.colorLight.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, if (isDark) emotion.colorDark else emotion.colorLight)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "FEELING: ${localized.name.uppercase()}",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) emotion.colorDark else emotion.colorLight
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.semanticSecondaryText
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = localized.title,
                fontFamily = SerifHeaderFont,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.semanticPrimaryText
            )

            if (emotion.isSensitive) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF991B1B).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFF991B1B).copy(alpha = 0.40f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "You are not alone. Call Tele-MANAS 14416 (free, 24x7) or 112 in an emergency.",
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEF4444),
                            lineHeight = 18.sp
                        )
                        val openDialer: (String) -> Unit = { number ->
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))
                                val activity = context.findActivity()
                                if (activity != null) {
                                    activity.startActivity(intent)
                                } else {
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    context.startActivity(intent)
                                }
                            } catch (_: Exception) {}
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { openDialer("14416") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFDC2626),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tele_manas_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneInTalk,
                                    contentDescription = "Call Tele-MANAS 14416",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Call 14416",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = { openDialer("112") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF991B1B),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("emergency_112_call_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhoneInTalk,
                                    contentDescription = "Call Emergency 112",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Call 112",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tele-MANAS: Free • 24x7 • Confidential",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.semanticSecondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.semanticSurfaceElevated,
                border = BorderStroke(1.dp, Color.semanticBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = dua.arabic,
                        fontFamily = SerifHeaderFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent,
                        textAlign = TextAlign.Right,
                        lineHeight = 36.sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = dua.transliteration,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.semanticPrimaryText,
                        lineHeight = 19.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "\"${localized.meaning}\"",
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        color = Color.semanticSecondaryText,
                        lineHeight = 19.sp
                    )

                    if (!dua.reference.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Source: ${dua.reference} (${dua.authenticityGrade})",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent
                        )
                    }

                    if (!localized.benefit.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Note: ${localized.benefit}",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            color = Color.semanticSecondaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isBookmarked = toggleDuaBookmark(context, dua.id)
                        Toast.makeText(
                            context,
                            if (isBookmarked) "Saved to Bookmarks" else "Removed from Bookmarks",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isBookmarked) (if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent) else Color.semanticPrimaryText
                    ),
                    border = BorderStroke(1.dp, if (isBookmarked) Color.semanticPrimaryAccent else Color.semanticBorder),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isBookmarked) "Saved" else "Bookmark",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clipboardManager.setText(AnnotatedString("${localized.title}\n\n${dua.arabic}\n\n${localized.meaning}\n\nReference: ${dua.reference ?: ""}"))
                        Toast.makeText(context, "Dua copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.semanticPrimaryText),
                    border = BorderStroke(1.dp, Color.semanticBorder),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Copy",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        shareEmotionDuaText(context, dua, localized.title, localized.meaning)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.semanticPrimaryAccent,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Share",
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}
