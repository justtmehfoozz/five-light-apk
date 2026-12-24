package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdhkarReaderPrefs
import com.example.data.model.AdhkarSession
import com.example.data.model.QuranTranslation
import com.example.data.model.ResolvedAdhkar
import com.example.ui.components.AdhkarLightPalette
import com.example.ui.components.BottomScrollEdgeProgressiveBlur
import com.example.ui.components.MorphMenu
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.TopProgressiveBlurContainer
import com.example.ui.components.fiveLightDockGlass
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
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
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
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onSelectTranslation: (QuranTranslation) -> Unit = {},
    isActiveTab: Boolean = true
) {
    if (items.isEmpty()) {
        LaunchedEffect(Unit) { onClose() }
        return
    }

    val palette = rememberAdhkarPalette(session)
    val isReducedMotion = rememberIsReducedMotion()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val latestCounts by rememberUpdatedState(counts)
    val headerHazeState = remember { HazeState() }

    val safeInitial = initialIndex.coerceIn(0, items.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { items.size })

    var benefitItem by remember { mutableStateOf<ResolvedAdhkar?>(null) }
    var showOptionsMenu by remember { mutableStateOf(false) }
    var showTextSizeSlider by remember { mutableStateOf(false) }
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderIdleTrigger by remember { mutableIntStateOf(0) }
    var tapZoneHeightPx by remember { mutableIntStateOf(0) }

    // Track pending auto-advance keyed by page index so swiping away cancels cleanly.
    var autoAdvanceTrigger by remember { mutableStateOf<Pair<Int, Long>?>(null) }

    // Auto-hide floating text size slider 3 seconds after opening or after the finger is lifted.
    LaunchedEffect(showTextSizeSlider, isDraggingSlider, sliderIdleTrigger) {
        if (showTextSizeSlider && !isDraggingSlider) {
            delay(3000L)
            showTextSizeSlider = false
        }
    }

    BackHandler(enabled = isActiveTab && showTextSizeSlider) {
        showTextSizeSlider = false
    }

    val predictiveBackState = rememberPredictiveBackState()
    RegisterPredictiveBackHandler(
        enabled = isActiveTab && benefitItem == null && !showOptionsMenu && !showTextSizeSlider,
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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var measuredHeaderHeight by remember { mutableStateOf<Dp?>(null) }
    val headerAnchorHeight = measuredHeaderHeight ?: (statusBarTop + 56.dp)
    val contentTopPadding = headerAnchorHeight + 8.dp
    val bgColor = Color.semanticBackground
    val dotBaseColor = if (palette.isDark) Color.White else Color(0xFF1A1A1A)
    val tapZoneHeightDp = with(density) { tapZoneHeightPx.toDp() }
    val bottomControlsHeight = if (tapZoneHeightDp > 0.dp) tapZoneHeightDp else navBarBottom + 124.dp
    val bottomBlurRegionHeight = navBarBottom + 68.dp
    val contentBottomPadding = bottomControlsHeight + 24.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("adhkar_reader_screen")
    ) {
        // Scrollable single-dhikr pages sit behind BOTH the floating header and the floating
        // bottom controls with progressive blur and fade at both edges in light and dark modes.
        TopProgressiveBlurContainer(
            anchorHeight = headerAnchorHeight,
            backgroundColor = bgColor,
            modifier = Modifier.fillMaxSize()
        ) {
            BottomScrollEdgeProgressiveBlur(
                regionHeight = bottomBlurRegionHeight,
                backgroundColor = bgColor,
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .haze(state = headerHazeState)
                        .background(bgColor)
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("adhkar_reader_pager")
                    ) { pageIndex ->
                        val item = items[pageIndex]
                        val scrollState = rememberScrollState()

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                                .padding(
                                    start = 24.dp,
                                    end = 24.dp,
                                    top = contentTopPadding + 16.dp,
                                    bottom = contentBottomPadding
                                ),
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

                            val translationText = item.translationFor(selectedTranslation)
                            if (readerPrefs.showTranslation && translationText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = translationText,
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
            }
            }
        }

        // Floating bottom controls layer (outside Haze source & blur containers):
        // centred 96dp circular frosted glass counter (112dp touch area) + 48dp Benefit glass button.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { size -> tapZoneHeightPx = size.height }
                .navigationBarsPadding()
                .padding(bottom = 12.dp)
                .height(112.dp)
        ) {
            AdhkarCountTapZone(
                currentCount = currentCount,
                targetCount = currentItem.repeatCount,
                isComplete = isCurrentComplete,
                palette = palette,
                hazeState = headerHazeState,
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
                },
                modifier = Modifier.align(Alignment.Center)
            )

            // Benefit button: 48dp circular frosted glass info button positioned to the right
            // of the counter (20dp visual gap, 12dp non-overlapping touch gap), vertically centred.
            if (hasBenefitOrSource) {
                ReaderGlassBenefitButton(
                    hazeState = headerHazeState,
                    isDark = palette.isDark,
                    iconTint = Color.semanticPrimaryText,
                    onClick = { benefitItem = currentItem },
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = 92.dp)
                )
            }
        }

        // Floating header layer (outside Haze source): glass Close button + centred dots glass pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    measuredHeaderHeight = with(density) { size.height.toDp() }
                }
                .statusBarsPadding()
                .padding(start = 15.dp, end = 15.dp, top = 8.dp)
                .height(48.dp)
        ) {
            ReaderGlassCloseButton(
                hazeState = headerHazeState,
                isDark = palette.isDark,
                iconTint = Color.semanticPrimaryText,
                onClick = onClose,
                modifier = Modifier.align(Alignment.CenterStart)
            )

            // Progress dots inside a single frosted glass pill matching the Dua Library title pill.
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 60.dp)
                    .height(46.dp)
                    .fiveLightDockGlass(
                        hazeState = headerHazeState,
                        shape = CircleShape,
                        isDark = palette.isDark
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("adhkar_progress_dots")
                ) {
                    items.forEachIndexed { index, item ->
                        val done = (counts[item.id] ?: 0) >= item.repeatCount
                        val active = index == pagerState.currentPage
                        val targetAlpha = when {
                            active -> 1f
                            done -> 1f
                            else -> 0.28f
                        }
                        val targetSize = if (active) 8.dp else 5.5.dp
                        val dotAlpha by animateFloatAsState(
                            targetValue = targetAlpha,
                            animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                            label = "adhkar_dot_alpha_$index"
                        )
                        val dotSize by animateDpAsState(
                            targetValue = targetSize,
                            animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
                            label = "adhkar_dot_size_$index"
                        )

                        Box(
                            modifier = Modifier
                                .size(dotSize)
                                .clip(CircleShape)
                                .background(dotBaseColor.copy(alpha = dotAlpha))
                        )
                    }
                }
            }
        }

        // Tap-outside scrim for the floating text size slider (blocks counting and swiping while open).
        if (showTextSizeSlider) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { showTextSizeSlider = false }
                    }
            )
        }

        // Compact floating frosted glass text size slider positioned just above the tap zone.
        AnimatedVisibility(
            visible = showTextSizeSlider,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.96f)
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.96f)
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp)
                .padding(bottom = bottomControlsHeight + 12.dp)
        ) {
            val sliderShape = RoundedCornerShape(22.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(sliderShape)
                    .fiveLightDockGlass(
                        hazeState = headerHazeState,
                        shape = sliderShape,
                        isDark = palette.isDark
                    )
                    .pointerInput(Unit) {
                        detectTapGestures { /* Consume taps inside the slider card */ }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("adhkar_floating_text_size_slider")
            ) {
                Icon(
                    imageVector = Icons.Outlined.FormatSize,
                    contentDescription = "Arabic text size",
                    tint = Color.semanticPrimaryText,
                    modifier = Modifier.size(18.dp)
                )
                Slider(
                    value = readerPrefs.arabicFontSizeSp,
                    onValueChange = { newSize ->
                        isDraggingSlider = true
                        onUpdateReaderPrefs(readerPrefs.copy(arabicFontSizeSp = newSize))
                    },
                    onValueChangeFinished = {
                        isDraggingSlider = false
                        sliderIdleTrigger += 1
                    },
                    valueRange = AdhkarReaderPrefs.MIN_ARABIC_SIZE_SP..AdhkarReaderPrefs.MAX_ARABIC_SIZE_SP,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = dotBaseColor.copy(alpha = 0.20f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("adhkar_arabic_size_slider")
                )
                Text(
                    text = "${readerPrefs.arabicFontSizeSp.toInt()}",
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.semanticPrimaryText,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(24.dp)
                )
            }
        }

        // Morphing triple-dot overflow menu — placed as the LAST child outside the blur source layer.
        MorphMenu(
            open = showOptionsMenu,
            onOpenChange = { showOptionsMenu = it },
            menuWidth = 240.dp,
            buttonContentDescription = "Reader options",
            buttonTestTag = "adhkar_reader_more_button",
            glass = { shape ->
                Modifier.fiveLightDockGlass(
                    hazeState = headerHazeState,
                    shape = shape,
                    isDark = palette.isDark
                )
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Reader options",
                    tint = Color.semanticPrimaryText
                )
            },
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 8.dp, end = 15.dp)
        ) { close ->
            val onSurface = MaterialTheme.colorScheme.onSurface
            val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

            // Text Size
            ReaderMorphMenuRow(
                label = "Text Size",
                icon = Icons.Outlined.FormatSize,
                checked = showTextSizeSlider,
                onSurface = onSurface,
                enabled = showOptionsMenu,
                testTag = "adhkar_menu_text_size",
                onClick = {
                    showTextSizeSlider = true
                    sliderIdleTrigger += 1
                    close()
                }
            )

            // Transliteration
            ReaderMorphMenuRow(
                label = "Transliteration",
                icon = Icons.Outlined.Notes,
                checked = readerPrefs.showTransliteration,
                onSurface = onSurface,
                enabled = showOptionsMenu,
                testTag = "adhkar_menu_transliteration",
                onClick = {
                    onUpdateReaderPrefs(
                        readerPrefs.copy(showTransliteration = !readerPrefs.showTransliteration)
                    )
                }
            )

            // Translation toggle
            ReaderMorphMenuRow(
                label = "Translation",
                icon = Icons.Outlined.Translate,
                checked = readerPrefs.showTranslation,
                onSurface = onSurface,
                enabled = showOptionsMenu,
                testTag = "adhkar_menu_translation",
                onClick = {
                    onUpdateReaderPrefs(
                        readerPrefs.copy(showTranslation = !readerPrefs.showTranslation)
                    )
                }
            )

            HorizontalDivider(
                color = onSurface.copy(alpha = 0.14f),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )

            Text(
                text = "Translation",
                fontFamily = SpaceGrotesk,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            // English
            ReaderMorphMenuRow(
                label = "English",
                icon = null,
                checked = selectedTranslation == QuranTranslation.ENGLISH,
                onSurface = onSurface,
                enabled = showOptionsMenu,
                testTag = "adhkar_menu_lang_english",
                onClick = {
                    onSelectTranslation(QuranTranslation.ENGLISH)
                    close()
                }
            )

            // Roman Urdu
            ReaderMorphMenuRow(
                label = "Roman Urdu",
                icon = null,
                checked = selectedTranslation == QuranTranslation.ROMAN_URDU,
                onSurface = onSurface,
                enabled = showOptionsMenu,
                testTag = "adhkar_menu_lang_roman_urdu",
                onClick = {
                    onSelectTranslation(QuranTranslation.ROMAN_URDU)
                    close()
                }
            )
        }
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

}

@Composable
private fun ReaderGlassCloseButton(
    hazeState: HazeState,
    isDark: Boolean,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "adhkar_close_btn_scale"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics {
                    contentDescription = "Close reader"
                }
                .testTag("adhkar_reader_close_button")
        )
    }
}

@Composable
private fun ReaderMorphMenuRow(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    checked: Boolean,
    onSurface: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
            color = onSurface,
            modifier = Modifier.weight(1f)
        )
        if (checked) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Selected",
                tint = onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun ReaderGlassBenefitButton(
    hazeState: HazeState,
    isDark: Boolean,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "adhkar_benefit_btn_scale"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .fiveLightDockGlass(
                hazeState = hazeState,
                shape = CircleShape,
                isDark = isDark
            )
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Benefit"
            }
            .testTag("adhkar_benefit_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun AdhkarCountTapZone(
    currentCount: Int,
    targetCount: Int,
    isComplete: Boolean,
    palette: AdhkarLightPalette,
    hazeState: HazeState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val isSingleCount = targetCount <= 1

    val scale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.96f else 1f,
        animationSpec = if (isReducedMotion) snap() else tween(110, easing = FastOutSlowInEasing),
        label = "adhkar_tap_zone_scale"
    )

    val fraction = (currentCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "adhkar_tap_zone_ring_fill"
    )

    val trackColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color(0xFF1A1A1A).copy(alpha = 0.14f)
    }
    val emptyCircleColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.55f)
    } else {
        Color(0xFF1A1A1A).copy(alpha = 0.45f)
    }

    // Touch area (112dp) is larger than the visible frosted glass circle (96dp).
    Box(
        modifier = modifier
            .size(112.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        // Visible 96dp circular frosted glass button matching the header's glass style.
        Box(
            modifier = Modifier
                .size(96.dp)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = palette.isDark
                )
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (!isSingleCount) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.5.dp.toPx()
                    val trackStrokePx = 2.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(
                        width = (size.width - strokePx).coerceAtLeast(0f),
                        height = (size.height - strokePx).coerceAtLeast(0f)
                    )
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = trackStrokePx)
                    )
                    val fill = animatedFraction
                    if (fill > 0.002f) {
                        drawArc(
                            color = palette.accentGlow,
                            startAngle = -90f,
                            sweepAngle = 360f * fill,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }
            }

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
                    if (done) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(palette.accentContainer)
                                .border(1.5.dp, palette.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .border(
                                    width = 1.75.dp,
                                    color = emptyCircleColor,
                                    shape = CircleShape
                                )
                        )
                    }
                } else {
                    Text(
                        text = "$currentCount/$targetCount",
                        fontFamily = SerifHeaderFont,
                        fontSize = 28.sp,
                        color = if (done) palette.accent else Color.semanticPrimaryText
                    )
                }
            }
        }

        // Larger circular hit target covering the full 112dp outer box.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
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
        )
    }
}
