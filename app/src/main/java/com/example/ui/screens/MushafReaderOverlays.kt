package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppearanceMode
import com.example.data.model.Surah
import com.example.data.mushaf.MushafBookmark
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafSurahIndexItem
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.fiveLightDockGlass
import com.example.ui.components.fiveLightPopupGlass
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.QuietEmptyState
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticAccentForeground
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * Accent tint used for icons, active slider ticks, and subtle highlights so contrast stays crisp
 * in both light (warm gold) and dark (soft lavender-slate) themes.
 */
@Composable
private fun mushafAccentTint(isDark: Boolean): Color {
    return if (isDark) HeroAccentTintDark else Color.semanticPrimaryAccent
}

/**
 * Always-present subtle top chrome showing the first surah on the current page.
 * Alternates sides by page parity (odd = right, even = left) and keeps constant height
 * so the Mushaf page never resizes or jumps when overlay bars toggle.
 */
@Composable
internal fun MushafImmersiveTopBar(
    surah: Surah?,
    pageNumber: Int,
    controlsVisible: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp
) {
    val isOddPage = pageNumber % 2 == 1
    val mutedText = Color.semanticMutedText
    val alpha by animateFloatAsState(
        targetValue = if (controlsVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "mushaf_immersive_top_alpha"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .padding(horizontal = horizontalPadding + 4.dp)
                .graphicsLayer { this.alpha = alpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (isOddPage) Arrangement.End else Arrangement.Start
        ) {
            if (surah != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isOddPage) {
                        Text(
                            text = surah.nameArabic,
                            fontFamily = AmiriFont,
                            fontSize = 13.sp,
                            color = mutedText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = surah.nameEnglish,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = mutedText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("mushaf_immersive_surah_name")
                        )
                    } else {
                        Text(
                            text = surah.nameEnglish,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = mutedText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("mushaf_immersive_surah_name")
                        )
                        Text(
                            text = surah.nameArabic,
                            fontFamily = AmiriFont,
                            fontSize = 13.sp,
                            color = mutedText.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Always-present subtle bottom chrome showing the page number and an empty Hizb placeholder area.
 * Alternates sides for odd and even pages (odd = page on right / Hizb slot on left;
 * even = page on left / Hizb slot on right). Hizb text is intentionally left empty.
 */
@Composable
internal fun MushafImmersiveBottomBar(
    pageNumber: Int,
    controlsVisible: Boolean,
    horizontalPadding: androidx.compose.ui.unit.Dp
) {
    val isOddPage = pageNumber % 2 == 1
    val mutedText = Color.semanticMutedText
    val alpha by animateFloatAsState(
        targetValue = if (controlsVisible) 0f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "mushaf_immersive_bottom_alpha"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .padding(horizontal = horizontalPadding + 4.dp)
                .graphicsLayer { this.alpha = alpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (isOddPage) {
                // Empty Hizb placeholder slot (left side on odd pages).
                Box(
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .testTag("mushaf_hizb_placeholder"),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = "",
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        color = mutedText.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }

                Text(
                    text = "$pageNumber",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = mutedText.copy(alpha = 0.9f),
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .widthIn(min = 40.dp)
                        .testTag("mushaf_page_number")
                )
            } else {
                Text(
                    text = "$pageNumber",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = mutedText.copy(alpha = 0.9f),
                    textAlign = TextAlign.Start,
                    modifier = Modifier
                        .widthIn(min = 40.dp)
                        .testTag("mushaf_page_number")
                )

                // Empty Hizb placeholder slot (right side on even pages).
                Box(
                    modifier = Modifier
                        .widthIn(min = 56.dp)
                        .testTag("mushaf_hizb_placeholder"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "",
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        color = mutedText.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Floating glass top bar using FiveLight's dock glass style:
 * Circular Back button on the left and a glass action pill (Bookmark, Index, Settings) on the right.
 */
@Composable
internal fun MushafFloatingTopBar(
    hazeState: HazeState,
    isDark: Boolean,
    isBookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val accentTint = mushafAccentTint(isDark)
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Back circle (46dp glass visual inside 48dp touch target, matching CenteredGlassActionHeader)
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .fiveLightDockGlass(
                            hazeState = hazeState,
                            shape = CircleShape,
                            isDark = isDark
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = {
                            FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                            onBack()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mushaf_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Right glass pill: Bookmark | Index | Settings
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .fiveLightDockGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        isDark = isDark
                    )
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                        onToggleBookmark()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mushaf_bookmark_button")
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark page",
                        tint = if (isBookmarked) accentTint else primaryText,
                        modifier = Modifier.size(21.dp)
                    )
                }

                IconButton(
                    onClick = {
                        FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                        onOpenIndex()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mushaf_index_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                        contentDescription = "Surah index and bookmarks",
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(
                    onClick = {
                        FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                        onOpenSettings()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mushaf_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Reader settings",
                        tint = primaryText,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating glass return pill displayed only after a slider, index, or search jump.
 */
@Composable
internal fun MushafReturnPill(
    previousPage: Int,
    hazeState: HazeState,
    isDark: Boolean,
    onReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val accentTint = mushafAccentTint(isDark)
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .heightIn(min = 48.dp)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(bounded = true),
                    onClick = {
                        FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                        onReturn()
                    }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("mushaf_return_button"),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Back to $previousPage",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = primaryText,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Glass popup shown directly above the bottom panel while dragging the page slider.
 * Exact text format: "Surah name  N/604"
 */
@Composable
internal fun MushafSliderDragPopup(
    surahName: String,
    previewPage: Int,
    totalPages: Int,
    hazeState: HazeState,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val label = if (surahName.isNotBlank()) {
        "$surahName  $previewPage/$totalPages"
    } else {
        "$previewPage/$totalPages"
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fiveLightPopupGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("mushaf_slider_popup"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = primaryText,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating glass bottom panel containing the RTL tick-mark page slider (1 at right, 604 at left).
 */
@Composable
internal fun MushafFloatingBottomPanel(
    currentPage: Int,
    totalPages: Int,
    surahName: String,
    isDragging: Boolean,
    previewPage: Int,
    hazeState: HazeState,
    isDark: Boolean,
    onDragStart: (originPage: Int, initialTargetPage: Int) -> Unit,
    onDragPageChange: (targetPage: Int) -> Unit,
    onDragEnd: (targetPage: Int) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val displayedPage = if (isDragging) previewPage else currentPage
    val shape = RoundedCornerShape(26.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = shape,
                    isDark = isDark
                )
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .testTag("mushaf_bottom_panel")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$totalPages",
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    color = mutedText,
                    maxLines = 1
                )

                Text(
                    text = if (surahName.isNotBlank()) "$surahName · $displayedPage" else "$displayedPage",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (isDragging) primaryText else secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Text(
                    text = "1",
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    color = mutedText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            MushafRtlTickSlider(
                currentPage = displayedPage,
                originPage = currentPage,
                totalPages = totalPages,
                isDragging = isDragging,
                isDark = isDark,
                onDragStart = onDragStart,
                onDragPageChange = onDragPageChange,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            )
        }
    }
}

/**
 * Custom RTL tick-mark scrubber for pages 1..604:
 * - Page 1 is at the RIGHT edge.
 * - Page 604 is at the LEFT edge.
 * - Dragging left advances pages; dragging right goes back.
 * - Light soft-tick haptics fire when crossing page boundaries during scrub.
 */
@Composable
private fun MushafRtlTickSlider(
    currentPage: Int,
    originPage: Int,
    totalPages: Int,
    isDragging: Boolean,
    isDark: Boolean,
    onDragStart: (originPage: Int, initialTargetPage: Int) -> Unit,
    onDragPageChange: (targetPage: Int) -> Unit,
    onDragEnd: (targetPage: Int) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = mushafAccentTint(isDark)
    val inactiveTickColor = if (isDark) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.semanticBorder.copy(alpha = 0.95f)
    }
    val thumbColor = if (isDark) Color.White else accentColor
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "mushaf_thumb_scale"
    )

    var lastTickTimeMs by remember { mutableLongStateOf(0L) }
    var lastHapticPage by remember { mutableIntStateOf(currentPage) }
    val latestOriginPage by rememberUpdatedState(originPage)

    val safeTotal = totalPages.coerceAtLeast(2)
    val fraction = ((currentPage - 1).toFloat() / (safeTotal - 1).toFloat()).coerceIn(0f, 1f)

    fun mapXToPage(x: Float, widthPx: Float): Int {
        if (widthPx <= 0f) return 1
        // RTL: right edge = page 1 (progress 0f), left edge = page totalPages (progress 1f).
        val progress = ((widthPx - x) / widthPx).coerceIn(0f, 1f)
        return (1 + (progress * (safeTotal - 1)).roundToInt()).coerceIn(1, safeTotal)
    }

    Box(
        modifier = modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = currentPage.toFloat(),
                    range = 1f..safeTotal.toFloat()
                )
                stateDescription = "Page $currentPage of $safeTotal"
            }
            .pointerInput(safeTotal, vibrationEnabled) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val widthPx = size.width.toFloat()
                    val startOrigin = latestOriginPage
                    var activePage = mapXToPage(down.position.x, widthPx)
                    down.consume()

                    onDragStart(startOrigin, activePage)
                    FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                    lastHapticPage = activePage
                    lastTickTimeMs = android.os.SystemClock.elapsedRealtime()

                    var pointerId = down.id
                    var releasedNormally = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            releasedNormally = true
                            change.consume()
                            break
                        }
                        if (change.positionChange() != Offset.Zero) {
                            val nextPage = mapXToPage(change.position.x, widthPx)
                            change.consume()
                            if (nextPage != activePage) {
                                activePage = nextPage
                                onDragPageChange(activePage)
                                val now = android.os.SystemClock.elapsedRealtime()
                                if (now - lastTickTimeMs >= 24L) {
                                    FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                                    lastTickTimeMs = now
                                    lastHapticPage = activePage
                                }
                            }
                        }
                    }

                    if (releasedNormally) {
                        onDragEnd(activePage)
                    } else {
                        onDragCancel()
                    }
                }
            }
            .testTag("mushaf_page_slider"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h / 2f
            val tickCount = 76 // 77 evenly spaced vertical tick marks (0..76)
            val edgePadding = 3.dp.toPx()
            val usableW = (w - edgePadding * 2f).coerceAtLeast(1f)
            val activeX = edgePadding + usableW * (1f - fraction)

            val normalTickWidth = 1.15.dp.toPx()
            val majorTickWidth = 1.7.dp.toPx()
            val smallTickH = 8.dp.toPx()
            val mediumTickH = 13.dp.toPx()
            val majorTickH = 19.dp.toPx()

            for (i in 0..tickCount) {
                val t = i.toFloat() / tickCount.toFloat()
                // Draw from left (604) to right (1); ticks at x >= activeX are visited (active).
                val x = edgePadding + usableW * t
                val isMajor = i == 0 || i == tickCount || i % 19 == 0
                val isMedium = !isMajor && i % 4 == 0
                val tickH = when {
                    isMajor -> majorTickH
                    isMedium -> mediumTickH
                    else -> smallTickH
                }
                val tickW = if (isMajor) majorTickWidth else normalTickWidth
                val isActive = x >= activeX - 0.5f

                drawRoundRect(
                    color = if (isActive) accentColor else inactiveTickColor,
                    topLeft = Offset(x - tickW / 2f, centerY - tickH / 2f),
                    size = Size(tickW, tickH),
                    cornerRadius = CornerRadius(tickW / 2f, tickW / 2f)
                )
            }

            // Crisp scrubber indicator needle at active page position
            val needleW = 3.4.dp.toPx() * (if (isDragging) 1.18f else 1f)
            val needleH = (26.dp.toPx() * thumbScale).coerceAtMost(h)
            drawRoundRect(
                color = thumbColor,
                topLeft = Offset(activeX - needleW / 2f, centerY - needleH / 2f),
                size = Size(needleW, needleH),
                cornerRadius = CornerRadius(needleW / 2f, needleW / 2f)
            )
        }
    }
}

/**
 * In-window glass Index sheet with:
 * - Search bar (page number or surah name; NO ayah text search)
 * - SegmentedTabs: "Surahs" (all 114 with start page from surah_name DB rows) & "Bookmarks"
 */
@Composable
internal fun MushafIndexSheet(
    visible: Boolean,
    bundle: MushafBundle,
    currentPage: Int,
    currentSurahNumber: Int?,
    bookmarks: List<MushafBookmark>,
    hazeState: HazeState,
    isDark: Boolean,
    onJumpToPage: (Int) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }

    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder
    val accentTint = mushafAccentTint(isDark)
    val accentFill = Color.semanticPrimaryAccent
    val accentFg = Color.semanticAccentForeground

    val listState = rememberLazyListState()

    LaunchedEffect(visible) {
        if (visible) {
            searchQuery = ""
        }
    }

    LaunchedEffect(visible, selectedTab, currentSurahNumber) {
        if (visible && selectedTab == 0 && searchQuery.isBlank() && currentSurahNumber != null) {
            val idx = bundle.surahIndex.indexOfFirst { it.surah.number == currentSurahNumber }
            if (idx > 2) {
                listState.scrollToItem((idx - 2).coerceAtLeast(0))
            }
        }
    }

    val trimmedQuery = searchQuery.trim()
    val parsedPageMatch = remember(trimmedQuery, bundle.totalPages) {
        val cleaned = trimmedQuery
            .lowercase()
            .removePrefix("page")
            .removePrefix("pg")
            .removePrefix("p.")
            .removePrefix("p")
            .trim()
        val num = cleaned.toIntOrNull()
        if (num != null && num in 1..bundle.totalPages) num else null
    }
    val filteredSurahs = remember(trimmedQuery, bundle.surahIndex) {
        if (trimmedQuery.isEmpty()) {
            bundle.surahIndex
        } else {
            val normQuery = normalizeSearchText(trimmedQuery)
            val isDigitsOnly = trimmedQuery.all { it.isDigit() }
            bundle.surahIndex.filter { item ->
                val s = item.surah
                if (isDigitsOnly && s.number.toString() == trimmedQuery) return@filter true
                normalizeSearchText(s.nameEnglish).contains(normQuery) ||
                    normalizeSearchText(s.englishTranslation).contains(normQuery) ||
                    s.nameArabic.contains(trimmedQuery) ||
                    s.number.toString() == trimmedQuery
            }
        }
    }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Scrim
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(if (isReducedMotion) snap() else tween(200)),
            exit = fadeOut(if (isReducedMotion) snap() else tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // Slide-up frosted glass sheet
        AnimatedVisibility(
            visible = visible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.84f)
                        .fiveLightPopupGlass(
                            hazeState = hazeState,
                            shape = sheetShape,
                            isDark = isDark
                        )
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {} // Consume clicks inside sheet
                        )
                        .testTag("mushaf_index_sheet")
                ) {
                    // Handle bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(mutedText.copy(alpha = 0.45f))
                        )
                    }

                    // Header row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Index",
                            fontFamily = SerifHeaderFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = primaryText
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_index_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close index",
                                tint = primaryText
                            )
                        }
                    }

                    // Search field (page number or surah name; NO ayah text search)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(Color.semanticControl.copy(alpha = if (isDark) 0.55f else 0.80f))
                            .border(0.75.dp, borderColor.copy(alpha = 0.7f), CircleShape)
                            .padding(start = 16.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = mutedText,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Page number or surah name",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 14.sp,
                                    color = mutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 14.sp,
                                    color = primaryText
                                ),
                                cursorBrush = SolidColor(accentTint),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        val target = parsedPageMatch ?: filteredSurahs.firstOrNull()?.startPage
                                        if (target != null) {
                                            onJumpToPage(target)
                                        }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mushaf_index_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("mushaf_index_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = secondaryText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (trimmedQuery.isNotEmpty()) {
                        // Unified search results for page number or surah name
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            if (parsedPageMatch != null) {
                                item(key = "page_match_$parsedPageMatch") {
                                    val pageSurah = bundle.getPage(parsedPageMatch)?.headerSurah
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(accentFill)
                                            .clickable { onJumpToPage(parsedPageMatch) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("mushaf_search_page_result"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Go to Page $parsedPageMatch",
                                                fontFamily = SpaceGrotesk,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                                color = accentFg
                                            )
                                            if (pageSurah != null) {
                                                Text(
                                                    text = pageSurah.nameEnglish,
                                                    fontFamily = SpaceGrotesk,
                                                    fontSize = 12.sp,
                                                    color = accentFg.copy(alpha = 0.85f)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$parsedPageMatch / ${bundle.totalPages}",
                                            fontFamily = SpaceGrotesk,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.sp,
                                            color = accentFg.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                            }

                            if (filteredSurahs.isNotEmpty()) {
                                items(
                                    items = filteredSurahs,
                                    key = { "search_surah_${it.surah.number}" }
                                ) { item ->
                                    MushafSurahIndexRow(
                                        item = item,
                                        isCurrentSurah = item.surah.number == currentSurahNumber,
                                        accentTint = accentTint,
                                        primaryText = primaryText,
                                        secondaryText = secondaryText,
                                        mutedText = mutedText,
                                        borderColor = borderColor,
                                        onClick = { onJumpToPage(item.startPage) }
                                    )
                                }
                            } else if (parsedPageMatch == null) {
                                item(key = "no_search_results") {
                                    QuietEmptyState(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = null,
                                                tint = mutedText,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "No matching surah or page",
                                                fontFamily = SpaceGrotesk,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 14.sp,
                                                color = secondaryText
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Try a page number (1–${bundle.totalPages}) or surah name.",
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 12.sp,
                                                color = mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Surahs / Bookmarks segmented tabs (FiveLight's own component)
                        SegmentedTabs(
                            tabs = listOf("Surahs", "Bookmarks"),
                            selectedIndex = selectedTab,
                            onTabSelected = { selectedTab = it },
                            testTagPrefix = "mushaf_index_tab",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        if (selectedTab == 0) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                            ) {
                                items(
                                    items = bundle.surahIndex,
                                    key = { "surah_${it.surah.number}" }
                                ) { item ->
                                    MushafSurahIndexRow(
                                        item = item,
                                        isCurrentSurah = item.surah.number == currentSurahNumber,
                                        accentTint = accentTint,
                                        primaryText = primaryText,
                                        secondaryText = secondaryText,
                                        mutedText = mutedText,
                                        borderColor = borderColor,
                                        onClick = { onJumpToPage(item.startPage) }
                                    )
                                }
                            }
                        } else {
                            if (bookmarks.isEmpty()) {
                                QuietEmptyState(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                tint = mutedText,
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(modifier = Modifier.height(12.dp))
                                            Text(
                                                text = "No bookmarks yet",
                                                fontFamily = SpaceGrotesk,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp,
                                                color = primaryText
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Tap the bookmark icon in the top bar to save a page.",
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 13.sp,
                                                color = secondaryText,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                                ) {
                                    items(
                                        items = bookmarks,
                                        key = { "bookmark_${it.pageNumber}" }
                                    ) { bookmark ->
                                        val pageSurah = bundle.getPage(bookmark.pageNumber)?.headerSurah
                                        MushafBookmarkRow(
                                            bookmark = bookmark,
                                            surah = pageSurah,
                                            isCurrentPage = bookmark.pageNumber == currentPage,
                                            accentTint = accentTint,
                                            primaryText = primaryText,
                                            secondaryText = secondaryText,
                                            mutedText = mutedText,
                                            borderColor = borderColor,
                                            onClick = { onJumpToPage(bookmark.pageNumber) },
                                            onRemove = { onRemoveBookmark(bookmark.pageNumber) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafSurahIndexRow(
    item: MushafSurahIndexItem,
    isCurrentSurah: Boolean,
    accentTint: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    val surah = item.surah
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_surah_row_${surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (isCurrentSurah) {
                        Modifier.background(accentTint.copy(alpha = 0.12f))
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .border(
                        width = 0.75.dp,
                        color = if (isCurrentSurah) accentTint.copy(alpha = 0.65f) else borderColor,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${surah.number}",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = if (isCurrentSurah) accentTint else secondaryText
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.nameEnglish,
                    fontFamily = SpaceGrotesk,
                    fontWeight = if (isCurrentSurah) FontWeight.SemiBold else FontWeight.Medium,
                    fontSize = 15.sp,
                    color = if (isCurrentSurah) accentTint else primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${surah.revelationPlace} · ${surah.versesCount} verses",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFont,
                    fontSize = 18.sp,
                    color = if (isCurrentSurah) accentTint else primaryText,
                    maxLines = 1
                )
                Text(
                    text = "p. ${item.startPage}",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = secondaryText
                )
            }
        }
        HorizontalDivider(
            color = borderColor.copy(alpha = 0.28f),
            thickness = 0.5.dp,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

@Composable
private fun MushafBookmarkRow(
    bookmark: MushafBookmark,
    surah: Surah?,
    isCurrentPage: Boolean,
    accentTint: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    borderColor: Color,
    onClick: () -> Unit,
    onRemove: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mushaf_bookmark_row_${bookmark.pageNumber}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .then(
                    if (isCurrentPage) {
                        Modifier.background(accentTint.copy(alpha = 0.12f))
                    } else {
                        Modifier
                    }
                )
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Bookmark,
                contentDescription = null,
                tint = accentTint,
                modifier = Modifier.size(20.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah?.nameEnglish ?: "Page ${bookmark.pageNumber}",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (surah != null) "Page ${bookmark.pageNumber} · ${surah.nameArabic}" else "Page ${bookmark.pageNumber}",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("mushaf_bookmark_remove_${bookmark.pageNumber}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove bookmark for page ${bookmark.pageNumber}",
                    tint = mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        HorizontalDivider(
            color = borderColor.copy(alpha = 0.28f),
            thickness = 0.5.dp,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }
}

/**
 * In-window glass Reader Settings sheet:
 * - Theme (System / Light / Dark) matching FiveLight's AppearanceSegmentedControl
 * - Keep screen on toggle
 * - Credits entry (opens existing CREDITS.txt dialog)
 */
@Composable
internal fun MushafSettingsSheet(
    visible: Boolean,
    themeMode: AppearanceMode,
    keepScreenOn: Boolean,
    hazeState: HazeState,
    isDark: Boolean,
    onSelectThemeMode: (AppearanceMode) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onOpenCredits: () -> Unit,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder
    val accentFill = Color.semanticPrimaryAccent
    val accentFg = Color.semanticAccentForeground

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(if (isReducedMotion) snap() else tween(200)),
            exit = fadeOut(if (isReducedMotion) snap() else tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fiveLightPopupGlass(
                            hazeState = hazeState,
                            shape = sheetShape,
                            isDark = isDark
                        )
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .padding(bottom = 16.dp)
                        .testTag("mushaf_settings_sheet")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(mutedText.copy(alpha = 0.45f))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Reader Settings",
                            fontFamily = SerifHeaderFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = primaryText
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_settings_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close settings",
                                tint = primaryText
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        Text(
                            text = "APPEARANCE",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.2.sp,
                            color = secondaryText
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        MushafThemeSelector(
                            selectedMode = themeMode,
                            onModeSelected = onSelectThemeMode
                        )

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = borderColor.copy(alpha = 0.35f), thickness = 0.5.dp)
                        Spacer(modifier = Modifier.height(12.dp))

                        // Keep screen on row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleKeepScreenOn(!keepScreenOn) }
                                .padding(vertical = 8.dp)
                                .testTag("mushaf_keep_screen_on_row"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WbSunny,
                                contentDescription = null,
                                tint = primaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keep screen on",
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 15.sp,
                                    color = primaryText
                                )
                                Text(
                                    text = "Prevent display from sleeping while reading",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    color = secondaryText
                                )
                            }
                            Switch(
                                checked = keepScreenOn,
                                onCheckedChange = onToggleKeepScreenOn,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = accentFg,
                                    checkedTrackColor = accentFill,
                                    uncheckedThumbColor = secondaryText,
                                    uncheckedTrackColor = Color.semanticControl
                                ),
                                modifier = Modifier.testTag("mushaf_keep_screen_on_switch")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = borderColor.copy(alpha = 0.35f), thickness = 0.5.dp)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Credits row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onDismiss()
                                    onOpenCredits()
                                }
                                .padding(vertical = 10.dp)
                                .testTag("mushaf_credits_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Credits & Attributions",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = primaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class MushafThemeOption(
    val mode: AppearanceMode,
    val label: String,
    val icon: ImageVector
)

@Composable
private fun MushafThemeSelector(
    selectedMode: AppearanceMode,
    onModeSelected: (AppearanceMode) -> Unit
) {
    val options = remember {
        listOf(
            MushafThemeOption(AppearanceMode.SYSTEM, "System", Icons.Outlined.Smartphone),
            MushafThemeOption(AppearanceMode.LIGHT, "Light", Icons.Outlined.LightMode),
            MushafThemeOption(AppearanceMode.DARK, "Dark", Icons.Outlined.DarkMode)
        )
    }
    val selectedIndex = options.indexOfFirst { it.mode == selectedMode }.coerceAtLeast(0)
    val isReducedMotion = rememberIsReducedMotion()
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
        label = "mushaf_theme_selector"
    )

    val containerBg = Color.semanticControl
    val activePillBg = Color.semanticPrimaryAccent
    val activeContentColor = Color.semanticAccentForeground
    val inactiveContentColor = Color.semanticSecondaryText

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(containerBg)
            .border(1.dp, Color.semanticBorder, CircleShape)
            .padding(3.dp)
    ) {
        val segmentWidth = maxWidth / options.size

        Box(
            modifier = Modifier
                .offset(x = (animatedIndex * segmentWidth.value).dp)
                .width(segmentWidth)
                .height(48.dp)
                .clip(CircleShape)
                .background(activePillBg)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEach { opt ->
                val isSelected = opt.mode == selectedMode
                val contentColor = if (isSelected) activeContentColor else inactiveContentColor

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { onModeSelected(opt.mode) }
                        .testTag("mushaf_theme_${opt.label.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = opt.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = opt.label,
                            fontFamily = SpaceGrotesk,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 13.sp,
                            color = contentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private fun normalizeSearchText(input: String): String {
    return buildString(input.length) {
        for (ch in input.lowercase()) {
            if (ch.isLetterOrDigit()) append(ch)
        }
    }
}
