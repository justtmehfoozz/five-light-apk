package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdhkarReaderPrefs
import com.example.data.model.AdhkarSession
import com.example.data.model.ResolvedAdhkar
import com.example.ui.components.AdhkarLightPalette
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.rememberAdhkarPalette
import com.example.ui.components.rememberPredictiveBackState
import com.example.ui.theme.ArabicText
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticBackground
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhkarReaderScreen(
    items: List<ResolvedAdhkar>,
    counts: Map<String, Int>,
    initialIndex: Int,
    readerPrefs: AdhkarReaderPrefs,
    onPageChanged: (Int) -> Unit,
    onIncrementCount: (entryId: String, nextCount: Int) -> Unit,
    onUpdateReaderPrefs: (AdhkarReaderPrefs) -> Unit,
    onSessionFinished: () -> Unit,
    onClose: () -> Unit,
    session: AdhkarSession = AdhkarSession.MORNING,
    isActiveTab: Boolean = true
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val palette = rememberAdhkarPalette(session)
    val isReducedMotion = rememberIsReducedMotion()
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestCounts by rememberUpdatedState(counts)

    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })

    var benefitItem by remember { mutableStateOf<ResolvedAdhkar?>(null) }
    var showAppearanceSheet by remember { mutableStateOf(false) }

    // Track pending auto-advance keyed by page index so swiping away cancels cleanly.
    var autoAdvanceTrigger by remember { mutableStateOf<Pair<Int, Long>?>(null) }

    val predictiveBackState = rememberPredictiveBackState()
    RegisterPredictiveBackHandler(
        enabled = isActiveTab && benefitItem == null && !showAppearanceSheet,
        backState = predictiveBackState,
        onBack = onClose
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                onPageChanged(page)
            }
    }

    LaunchedEffect(autoAdvanceTrigger) {
        val (completedPage, _) = autoAdvanceTrigger ?: return@LaunchedEffect
        delay(if (isReducedMotion) 200L else 420L)
        if (pagerState.currentPage != completedPage) return@LaunchedEffect

        val allDone = items.all { item -> (latestCounts[item.id] ?: 0) >= item.repeatCount }
        when {
            allDone -> onSessionFinished()
            completedPage < items.lastIndex -> {
                if (isReducedMotion) {
                    pagerState.scrollToPage(completedPage + 1)
                } else {
                    pagerState.animateScrollToPage(completedPage + 1)
                }
            }
            else -> onSessionFinished()
        }
    }

    val currentItem = items[pagerState.currentPage.coerceIn(0, items.lastIndex)]
    val currentCount = (counts[currentItem.id] ?: 0).coerceAtMost(currentItem.repeatCount)
    val isCurrentComplete = currentCount >= currentItem.repeatCount
    val hasBenefitOrSource = currentItem.benefit.isNotBlank() || currentItem.source.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.semanticBackground)
            .statusBarsPadding()
            .testTag("adhkar_reader_screen")
    ) {
        // Top Bar: Close | Segmented progress bar | Aa
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("adhkar_reader_close_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close reader",
                    tint = Color.semanticPrimaryText,
                    modifier = Modifier.size(22.dp)
                )
            }

            // Segmented progress bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
                    .testTag("adhkar_segmented_progress")
            ) {
                items.forEachIndexed { index, item ->
                    val done = (counts[item.id] ?: 0) >= item.repeatCount
                    val active = index == pagerState.currentPage
                    val barColor = when {
                        done -> palette.accentGlow
                        active -> palette.accent.copy(alpha = 0.50f)
                        palette.isDark -> Color.White.copy(alpha = 0.18f)
                        else -> Color.Black.copy(alpha = 0.14f)
                    }
                    val targetHeight = if (active) 4.dp else 3.dp

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(targetHeight)
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = { showAppearanceSheet = true }
                    )
                    .semantics { contentDescription = "Text appearance settings" }
                    .testTag("adhkar_reader_aa_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Aa",
                    fontFamily = SerifHeaderFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.semanticPrimaryText
                )
            }
        }

        // Scrollable single-dhikr pages (never covered by the Benefit button or tap zone)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("adhkar_reader_pager")
        ) { pageIndex ->
            val item = items[pageIndex]
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.widthIn(max = 600.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = item.title,
                            fontFamily = SerifHeaderFont,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.semanticPrimaryText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(28.dp))

                        // Large primary Arabic text
                        ArabicText(
                            text = item.arabic,
                            fontSize = readerPrefs.arabicFontSizeSp.sp,
                            lineHeight = (readerPrefs.arabicFontSizeSp * 1.85f).sp,
                            color = Color.semanticPrimaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (readerPrefs.showTransliteration && item.transliteration.isNotBlank()) {
                            Spacer(modifier = Modifier.height(24.dp))
                            Text(
                                text = item.transliteration,
                                fontFamily = SpaceGrotesk,
                                fontStyle = FontStyle.Italic,
                                fontSize = 14.5.sp,
                                lineHeight = 22.sp,
                                color = Color.semanticSecondaryText,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (readerPrefs.showTranslation && item.translation.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = item.translation,
                                fontFamily = SpaceGrotesk,
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = Color.semanticPrimaryText.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }

        // Fixed Benefit button right above the tap zone (always visible, never counts)
        if (hasBenefitOrSource) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.semanticControl.copy(alpha = if (palette.isDark) 0.72f else 0.90f),
                    border = BorderStroke(1.dp, Color.semanticBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = { benefitItem = currentItem }
                        )
                        .testTag("adhkar_benefit_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .padding(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Benefit",
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.semanticPrimaryText
                        )
                    }
                }
            }
        }

        // Fixed bottom tap zone (never covers scrolling text, respects gesture bar)
        AdhkarCountTapZone(
            currentCount = currentCount,
            targetCount = currentItem.repeatCount,
            isComplete = isCurrentComplete,
            palette = palette,
            onTap = {
                if (currentCount < currentItem.repeatCount) {
                    val nextCount = currentCount + 1
                    onIncrementCount(currentItem.id, nextCount)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (nextCount >= currentItem.repeatCount) {
                        autoAdvanceTrigger = pagerState.currentPage to System.nanoTime()
                    }
                } else {
                    val allDone = items.all { item -> (latestCounts[item.id] ?: 0) >= item.repeatCount }
                    if (allDone || pagerState.currentPage >= items.lastIndex) {
                        onSessionFinished()
                    } else {
                        scope.launch {
                            if (isReducedMotion) {
                                pagerState.scrollToPage(pagerState.currentPage + 1)
                            } else {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    }
                }
            }
        )
    }

    // Benefit Bottom Sheet
    val activeBenefitItem = benefitItem
    if (activeBenefitItem != null) {
        ModalBottomSheet(
            onDismissRequest = { benefitItem = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.semanticSurface,
            contentColor = Color.semanticPrimaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Benefit",
                    fontFamily = SerifHeaderFont,
                    fontSize = 24.sp,
                    color = Color.semanticPrimaryText
                )
                Text(
                    text = activeBenefitItem.title,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.accent
                )
                if (activeBenefitItem.benefit.isNotBlank()) {
                    Text(
                        text = activeBenefitItem.benefit,
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = Color.semanticPrimaryText
                    )
                }
                if (activeBenefitItem.source.isNotBlank()) {
                    HorizontalDivider(color = Color.semanticBorder)
                    Text(
                        text = "Source",
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.semanticMutedText
                    )
                    Text(
                        text = activeBenefitItem.source,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = Color.semanticSecondaryText
                    )
                }
            }
        }
    }

    // Aa Reader Appearance Bottom Sheet
    if (showAppearanceSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAppearanceSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.semanticSurface,
            contentColor = Color.semanticPrimaryText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Reading Appearance",
                    fontFamily = SerifHeaderFont,
                    fontSize = 24.sp,
                    color = Color.semanticPrimaryText
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Arabic Text Size",
                            fontFamily = SpaceGrotesk,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.semanticPrimaryText
                        )
                        Text(
                            text = "${readerPrefs.arabicFontSizeSp.toInt()} sp",
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            color = palette.accent
                        )
                    }
                    Slider(
                        value = readerPrefs.arabicFontSizeSp,
                        onValueChange = { newSize ->
                            onUpdateReaderPrefs(readerPrefs.copy(arabicFontSizeSp = newSize))
                        },
                        valueRange = AdhkarReaderPrefs.MIN_ARABIC_SIZE_SP..AdhkarReaderPrefs.MAX_ARABIC_SIZE_SP,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = Color.semanticBorder
                        ),
                        modifier = Modifier.testTag("adhkar_arabic_size_slider")
                    )
                }

                HorizontalDivider(color = Color.semanticBorder)

                ReaderSettingToggleRow(
                    label = "Transliteration",
                    checked = readerPrefs.showTransliteration,
                    accentColor = palette.accent,
                    onCheckedChange = { enabled ->
                        onUpdateReaderPrefs(readerPrefs.copy(showTransliteration = enabled))
                    },
                    testTag = "adhkar_toggle_transliteration"
                )

                ReaderSettingToggleRow(
                    label = "Translation",
                    checked = readerPrefs.showTranslation,
                    accentColor = palette.accent,
                    onCheckedChange = { enabled ->
                        onUpdateReaderPrefs(readerPrefs.copy(showTranslation = enabled))
                    },
                    testTag = "adhkar_toggle_translation"
                )
            }
        }
    }
}

@Composable
private fun AdhkarCountTapZone(
    currentCount: Int,
    targetCount: Int,
    isComplete: Boolean,
    palette: AdhkarLightPalette,
    onTap: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isSingleCount = targetCount <= 1

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.985f else 1f,
        animationSpec = if (isReducedMotion) snap() else tween(110, easing = FastOutSlowInEasing),
        label = "adhkar_tap_zone_scale"
    )

    val fraction = (currentCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "adhkar_tap_zone_border_fill"
    )

    val tapCorner = 24.dp
    val tapShape = RoundedCornerShape(tapCorner)
    val baseBorderColor = if (isComplete) {
        palette.accentGlow.copy(alpha = 0.55f)
    } else {
        Color.semanticBorder
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = tapShape,
            color = if (isComplete) palette.accentContainer else Color.semanticSurface,
            border = if (isSingleCount) BorderStroke(1.dp, baseBorderColor) else null,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(88.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(tapShape)
                .then(
                    if (!isSingleCount) {
                        Modifier.drawWithCache {
                            val cornerPx = tapCorner.toPx()
                            val strokeBasePx = 1.dp.toPx()
                            val strokeActivePx = 2.dp.toPx()
                            val inset = strokeActivePx / 2f
                            val path = buildClockwiseRoundedRectPath(
                                width = size.width,
                                height = size.height,
                                cornerRadius = (cornerPx - inset).coerceAtLeast(0f),
                                inset = inset
                            )
                            val measure = PathMeasure().apply { setPath(path, false) }
                            val totalLength = measure.length
                            val segmentPath = Path()

                            onDrawWithContent {
                                drawContent()
                                drawPath(
                                    path = path,
                                    color = baseBorderColor,
                                    style = Stroke(width = strokeBasePx)
                                )
                                val fill = animatedFraction
                                if (fill > 0.002f && totalLength > 0f) {
                                    segmentPath.reset()
                                    measure.getSegment(
                                        startDistance = 0f,
                                        stopDistance = (totalLength * fill).coerceAtMost(totalLength),
                                        destination = segmentPath,
                                        startWithMoveTo = true
                                    )
                                    drawPath(
                                        path = segmentPath,
                                        color = palette.accentGlow,
                                        style = Stroke(width = strokeActivePx, cap = StrokeCap.Round)
                                    )
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    role = Role.Button,
                    onClick = onTap
                )
                .semantics {
                    contentDescription = when {
                        isSingleCount && isComplete -> "Completed. Tap to continue"
                        isSingleCount -> "Tap when done"
                        isComplete -> "Completed $currentCount of $targetCount. Tap to continue"
                        else -> "Count $currentCount of $targetCount. Tap to count"
                    }
                }
                .testTag("adhkar_count_tap_zone")
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isSingleCount to isComplete,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                        }
                    },
                    label = "adhkar_tap_zone_content"
                ) { (single, done) ->
                    if (single) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (done) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(palette.accentContainer)
                                        .border(1.5.dp, palette.accent, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = "Completed",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.accent
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .border(
                                            width = 1.75.dp,
                                            color = Color.semanticSecondaryText.copy(alpha = 0.72f),
                                            shape = CircleShape
                                        )
                                )
                                Text(
                                    text = "Tap when done",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.semanticPrimaryText
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (done) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "$currentCount/$targetCount",
                                        fontFamily = SerifHeaderFont,
                                        fontSize = 30.sp,
                                        color = palette.accent
                                    )
                                }
                                Text(
                                    text = "Completed",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.accent
                                )
                            } else {
                                Text(
                                    text = "$currentCount/$targetCount",
                                    fontFamily = SerifHeaderFont,
                                    fontSize = 34.sp,
                                    color = Color.semanticPrimaryText
                                )
                                Text(
                                    text = "Tap to count",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    color = Color.semanticMutedText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Builds a clockwise rounded-rectangle path starting at top-center (12 o'clock)
 * so border progress fills naturally around the perimeter on each tap.
 */
private fun buildClockwiseRoundedRectPath(
    width: Float,
    height: Float,
    cornerRadius: Float,
    inset: Float
): Path {
    val left = inset
    val top = inset
    val right = (width - inset).coerceAtLeast(left)
    val bottom = (height - inset).coerceAtLeast(top)
    val r = cornerRadius.coerceAtMost(minOf(right - left, bottom - top) / 2f).coerceAtLeast(0f)
    val d = r * 2f
    val midX = (left + right) / 2f

    return Path().apply {
        moveTo(midX, top)
        lineTo(right - r, top)
        if (r > 0f) {
            arcTo(Rect(right - d, top, right, top + d), -90f, 90f, forceMoveTo = false)
        }
        lineTo(right, bottom - r)
        if (r > 0f) {
            arcTo(Rect(right - d, bottom - d, right, bottom), 0f, 90f, forceMoveTo = false)
        }
        lineTo(left + r, bottom)
        if (r > 0f) {
            arcTo(Rect(left, bottom - d, left + d, bottom), 90f, 90f, forceMoveTo = false)
        }
        lineTo(left, top + r)
        if (r > 0f) {
            arcTo(Rect(left, top, left + d, top + d), 180f, 90f, forceMoveTo = false)
        }
        lineTo(midX, top)
    }
}

@Composable
private fun ReaderSettingToggleRow(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = Color.semanticPrimaryText
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = Color.semanticMutedText,
                uncheckedTrackColor = Color.semanticControl,
                uncheckedBorderColor = Color.semanticBorder
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
