package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppearanceMode
import com.example.data.model.Surah
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafJuzHizbData
import com.example.data.mushaf.MushafSurahIndexItem
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.fiveLightDockGlass
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.AppBackground
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.QuietEmptyState
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticDockBackground
import com.example.ui.theme.semanticDockBorder
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Small-detail FiveLight accent tint (#8D6B1E light, #494556 dark).
 */
@Composable
private fun mushafAccentTint(isDark: Boolean): Color {
    return mushafSmallAccent(isDark)
}

internal val MUSHAF_TOP_BAR_HEIGHT = 68.dp

/**
 * Floating glass top bar reusing the exact same modifier as the Dua Library header
 * ([CenteredGlassActionHeader] -> [fiveLightDockGlass]): 46dp circular back button
 * and 46dp stadium icon pill inside 48dp touch targets.
 * Bookmark icon only opens the Bookmarks list and never changes icon or state.
 */
@Composable
internal fun MushafFloatingTopBar(
    hazeState: HazeState,
    isDark: Boolean,
    onBack: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenIndex: () -> Unit,
    onOpenSettings: () -> Unit,
    blurEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    val backInteractionSource = remember { MutableInteractionSource() }
    val backPressed by backInteractionSource.collectIsPressedAsState()
    val backScale by animateFloatAsState(
        targetValue = if (backPressed) 0.96f else 1f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "mushaf_back_scale"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .height(MUSHAF_TOP_BAR_HEIGHT)
                .padding(horizontal = 15.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Circular glass back button matching CenteredGlassActionHeader's GlassHeaderCircleButton
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = backScale
                        scaleY = backScale
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .fiveLightDockGlass(
                            hazeState = hazeState,
                            shape = CircleShape,
                            isDark = isDark,
                            blurEnabled = blurEnabled
                        )
                        .indication(
                            interactionSource = backInteractionSource,
                            indication = ripple(bounded = true)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = backInteractionSource,
                            indication = null,
                            onClick = {
                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                onBack()
                            }
                        )
                        .testTag("mushaf_back_button")
                )
            }

            // Right stadium glass icon pill matching Dua Library header (fiveLightDockGlass)
            Row(
                modifier = Modifier
                    .height(46.dp)
                    .fiveLightDockGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        isDark = isDark,
                        blurEnabled = blurEnabled
                    )
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                @Composable
                fun TopBarAction(
                    icon: androidx.compose.ui.graphics.vector.ImageVector,
                    contentDescription: String,
                    testTag: String,
                    onClick: () -> Unit
                ) {
                    val interactionSource = remember { MutableInteractionSource() }
                    val pressed by interactionSource.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.96f else 1f,
                        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 120, easing = FastOutSlowInEasing),
                        label = "topbar_scale_$testTag"
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(bounded = true),
                                onClick = {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    onClick()
                                }
                            )
                            .testTag(testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = contentDescription,
                            tint = primaryText,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                TopBarAction(
                    icon = Icons.Rounded.BookmarkBorder,
                    contentDescription = "Bookmarks",
                    testTag = "mushaf_bookmark_button",
                    onClick = onOpenBookmarks
                )
                TopBarAction(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    contentDescription = "Index",
                    testTag = "mushaf_index_button",
                    onClick = onOpenIndex
                )
                TopBarAction(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    testTag = "mushaf_settings_button",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

/**
 * Floating dock-glass drag popup reusing [fiveLightDockGlass] shown directly above the bottom
 * panel while touching/dragging the ruler. Two centred lines: surah name and "N/604".
 */
@Composable
internal fun MushafSliderDragPopup(
    previewPageState: State<Int>,
    surahNames: Array<String>,
    totalPages: Int,
    hazeState: HazeState,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val shape = RoundedCornerShape(18.dp)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = shape,
                    isDark = isDark
                )
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("mushaf_slider_popup"),
            contentAlignment = Alignment.Center
        ) {
            MushafSliderPopupText(
                previewPageState = previewPageState,
                surahNames = surahNames,
                totalPages = totalPages,
                primaryText = primaryText,
                secondaryText = secondaryText
            )
        }
    }
}

@Composable
private fun MushafSliderPopupText(
    previewPageState: State<Int>,
    surahNames: Array<String>,
    totalPages: Int,
    primaryText: Color,
    secondaryText: Color
) {
    val previewPage = previewPageState.value
    val surahName = if (previewPage in surahNames.indices) surahNames[previewPage] else ""
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (surahName.isNotBlank()) {
            Text(
                text = surahName,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = primaryText,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = "$previewPage/$totalPages",
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            color = secondaryText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Full-width bottom slider panel attached to the physical bottom edge (no side margins,
 * rounded top corners, square bottom corners, no drop shadow), reusing the main dock's
 * exact [LiquidGlassSurface]. All geometry is relative to screen width [screenWidth] (W).
 * Forced to [LayoutDirection.Ltr] so positions stay physically left/right regardless of RTL page.
 */
@Composable
internal fun MushafFloatingBottomPanel(
    currentPage: Int,
    totalPages: Int,
    hizbLabels: Array<String>,
    savedPage: Int?,
    isDraggingState: State<Boolean>,
    previewPageState: State<Int>,
    pendingPageState: State<Int>,
    screenWidth: Dp,
    screenWidthPx: Float,
    hazeState: HazeState,
    isDark: Boolean,
    onReturn: () -> Unit,
    onOpenSearch: () -> Unit,
    onDragStart: (originPage: Int, initialTargetPage: Int) -> Unit,
    onDragPageChange: (targetPage: Int) -> Unit,
    onDragRelease: () -> Unit,
    onDragEnd: (targetPage: Int) -> Unit,
    onDragCancel: () -> Unit,
    blurEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    var returnIconFlipped by remember { mutableStateOf(false) }
    val returnIconRotationY by animateFloatAsState(
        targetValue = if (returnIconFlipped) 180f else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "mushaf_return_icon_turn"
    )

    val panelHeight = screenWidth * 0.34f
    val row1Height = 24.dp
    val row1BottomPadding = (screenWidth * 0.27f - row1Height / 2f).coerceAtLeast(0.dp)
    val row2Height = maxOf(48.dp, screenWidth * 0.09f)
    val row2BottomPadding = (screenWidth * 0.17f - row2Height / 2f).coerceAtLeast(0.dp)
    val returnIconSize = screenWidth * 0.045f
    val searchIconSize = screenWidth * 0.04f
    val sideInset = screenWidth * 0.05f
    val rulerSideInset = screenWidth * 0.14f
    val iconCenterX = screenWidth * 0.07f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        LiquidGlassSurface(
            modifier = modifier
                .fillMaxWidth()
                .height(panelHeight)
                .testTag("mushaf_bottom_panel"),
            hazeState = hazeState,
            backgroundColor = Color.semanticDockBackground,
            borderColor = Color.semanticDockBorder.copy(alpha = 0.20f),
            cornerRadius = 24.dp,
            bottomCornerRadius = 0.dp,
            borderWidth = 0.5.dp,
            elevation = 0.dp,
            spotShadowColor = Color.Transparent,
            ambientShadowColor = Color.Transparent,
            isDark = isDark,
            blurEnabled = blurEnabled
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Row 1 (centre at 27% W from physical bottom): isolated leaf so only text recomposes on tick.
                MushafPanelMetaRow(
                    currentPage = currentPage,
                    isDraggingState = isDraggingState,
                    previewPageState = previewPageState,
                    pendingPageState = pendingPageState,
                    hizbLabels = hizbLabels,
                    mutedText = mutedText,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = row1BottomPadding, start = sideInset, end = sideInset)
                        .height(row1Height)
                )

                // Row 2 (centre at 17% W from physical bottom): return, ticks, handle, and search
                // share ONE vertical centre line.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(bottom = row2BottomPadding)
                        .height(row2Height)
                ) {
                    // Return button: 48dp target centred at 7% W from LEFT.
                    val returnInteraction = remember { MutableInteractionSource() }
                    val hasSavedPage = savedPage != null
                    val returnTint = if (hasSavedPage) primaryText else primaryText.copy(alpha = 0.60f)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = iconCenterX - 24.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = if (savedPage != null) {
                                    "Return to page $savedPage"
                                } else {
                                    "No saved page"
                                }
                            }
                            .clickable(
                                enabled = hasSavedPage,
                                interactionSource = returnInteraction,
                                indication = ripple(bounded = true),
                                onClick = {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    returnIconFlipped = !returnIconFlipped
                                    onReturn()
                                }
                            )
                            .testTag("mushaf_return_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        MushafReturnUTurnIcon(
                            color = returnTint,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(returnIconSize)
                                .graphicsLayer { rotationY = returnIconRotationY }
                        )
                        if (savedPage != null) {
                            Text(
                                text = "$savedPage",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.sp,
                                lineHeight = 10.sp,
                                color = secondaryText,
                                maxLines = 1,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = returnIconSize / 2f + 8.dp)
                                    .testTag("mushaf_return_page_number")
                            )
                        }
                    }

                    // Tick ruler: symmetric margins so handle centre is strictly at 50% W.
                    MushafPageRuler(
                        currentPage = currentPage,
                        totalPages = totalPages,
                        screenWidthPx = screenWidthPx,
                        isDark = isDark,
                        onDragStart = onDragStart,
                        onDragPageChange = onDragPageChange,
                        onDragRelease = onDragRelease,
                        onDragEnd = onDragEnd,
                        onDragCancel = onDragCancel,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth()
                            .padding(horizontal = rulerSideInset)
                            .height(row2Height)
                    )

                    // Search button: 48dp target centred at 7% W from RIGHT.
                    val searchInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = -(iconCenterX - 24.dp))
                            .size(48.dp)
                            .clip(CircleShape)
                            .semantics {
                                contentDescription = "Search pages or surahs"
                            }
                            .clickable(
                                interactionSource = searchInteraction,
                                indication = ripple(bounded = true),
                                onClick = {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    onOpenSearch()
                                }
                            )
                            .testTag("mushaf_panel_search_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        MushafSearchGlassIcon(
                            color = primaryText,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(searchIconSize)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafPanelMetaRow(
    currentPage: Int,
    isDraggingState: State<Boolean>,
    previewPageState: State<Int>,
    pendingPageState: State<Int>,
    hizbLabels: Array<String>,
    mutedText: Color,
    modifier: Modifier = Modifier
) {
    val displayedPage = when {
        isDraggingState.value -> previewPageState.value
        pendingPageState.value != -1 -> pendingPageState.value
        else -> currentPage
    }
    val hizbLabel = if (displayedPage in hizbLabels.indices) hizbLabels[displayedPage] else ""
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$displayedPage",
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = mutedText,
            maxLines = 1,
            modifier = Modifier.testTag("mushaf_panel_page_number")
        )

        Text(
            text = hizbLabel,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = mutedText,
            maxLines = 1,
            modifier = Modifier.testTag("mushaf_panel_hizb")
        )
    }
}

/**
 * Custom thin outlined U-turn return icon (1.5dp stroke):
 * short top horizontal line, left half-circle, bottom line going right ending in an arrowhead.
 */
@Composable
private fun MushafReturnUTurnIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    val path = remember { Path() }
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { 1.5.dp.toPx() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = strokeWidthPx / 2f
        val topY = h * 0.24f
        val bottomY = h * 0.72f
        val midY = (topY + bottomY) / 2f
        val radius = (bottomY - topY) / 2f
        val arcLeft = pad
        val arcRight = arcLeft + radius * 2f
        val rightX = w - pad
        val headX = w * 0.26f
        val headY = h * 0.19f

        path.reset()
        // Short top line going left into the left half-circle.
        path.moveTo(w * 0.62f, topY)
        path.lineTo(arcLeft + radius, topY)
        // Left half-circle going down counter-clockwise (270° -> 90°).
        path.arcTo(
            rect = Rect(left = arcLeft, top = topY, right = arcRight, bottom = bottomY),
            startAngleDegrees = 270f,
            sweepAngleDegrees = -180f,
            forceMoveTo = false
        )
        // Bottom line going right.
        path.lineTo(rightX, bottomY)
        // Right-pointing arrowhead.
        path.moveTo(rightX - headX, bottomY - headY)
        path.lineTo(rightX, bottomY)
        path.lineTo(rightX - headX, bottomY + headY)

        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidthPx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // Keep midY referenced cleanly if adjusted; no extra draw needed.
        if (midY < 0f) return@Canvas
    }
}

/**
 * Custom thin outlined magnifying glass icon (1.5dp stroke) matching the U-turn return icon.
 */
@Composable
private fun MushafSearchGlassIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val strokeWidthPx = with(density) { 1.5.dp.toPx() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = strokeWidthPx / 2f
        val radius = minOf(w, h) * 0.34f
        val cx = pad + radius
        val cy = pad + radius
        val diag = 0.70710677f
        val startX = cx + radius * diag
        val startY = cy + radius * diag
        val endX = w - pad
        val endY = h - pad

        drawCircle(
            color = color,
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = strokeWidthPx)
        )
        drawLine(
            color = color,
            start = Offset(startX, startY),
            end = Offset(endX, endY),
            strokeWidth = strokeWidthPx,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Centered-handle tick ruler for pages 1..604 (all dimensions relative to screen width W):
 * - Handle ALWAYS fixed at the horizontal center (3% W x 9% W, rounded bottom, pointed top).
 * - Only ticks move: one tick per page, 2.1% W apart, ~17 visible on each side.
 * - Left of handle = following pages (pageNum > p); right = previous pages (pageNum < p).
 *   Page 1: ticks only on the left. Page 604: ticks only on the right.
 * - Height/alpha fall smoothly from 8% W / 100% beside the handle to 2% W / 15% at the ends.
 * - Drag RIGHT increases page 1:1 and fractionally with no jumping (synchronous float state).
 * - Momentum continues in the drag direction only, then springs to the nearest tick.
 * - Popup opens on touch down and fades out immediately on release; drags jump live via scrollToPage.
 */
private val TickHeightPct = floatArrayOf(
    7.0f, 6.9f, 6.75f, 6.55f, 6.3f, 5.95f, 5.55f, 5.1f, 4.65f,
    4.2f, 3.75f, 3.3f, 2.9f, 2.55f, 2.25f, 2.05f, 1.9f, 1.9f
)
private val TickAlpha = floatArrayOf(
    1.00f, 1.00f, 0.95f, 0.85f, 0.80f, 0.78f, 0.72f, 0.65f, 0.57f,
    0.50f, 0.45f, 0.42f, 0.38f, 0.33f, 0.28f, 0.25f, 0.22f, 0.20f
)
private fun tickLerp(table: FloatArray, d: Float): Float {
    val c = d.coerceIn(0f, (table.size - 1).toFloat())
    val i = c.toInt().coerceAtMost(table.size - 2)
    return table[i] + (table[i + 1] - table[i]) * (c - i)
}

/**
 * Returns true if moving from [prevPage] to [nextPage] reaches or crosses at least one
 * multiple of 10 (10, 20, 30, ... 600) in either direction.
 */
internal fun crossedMushafMultipleOfTen(prevPage: Int, nextPage: Int): Boolean {
    if (prevPage == nextPage) return false
    return if (nextPage > prevPage) {
        (nextPage / 10) > (prevPage / 10)
    } else {
        ((nextPage - 1) / 10) < ((prevPage - 1) / 10)
    }
}

@Composable
private fun MushafPageRuler(
    currentPage: Int,
    totalPages: Int,
    screenWidthPx: Float,
    isDark: Boolean,
    onDragStart: (originPage: Int, initialTargetPage: Int) -> Unit,
    onDragPageChange: (targetPage: Int) -> Unit,
    onDragRelease: () -> Unit,
    onDragEnd: (targetPage: Int) -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeTotal = totalPages.coerceAtLeast(2)
    val density = LocalDensity.current
    val tickSpacingPx = (screenWidthPx * 0.021f).coerceAtLeast(1f)
    val tickWidthPx = with(density) { 1.dp.toPx() }
    val halfTickWidthPx = tickWidthPx * 0.5f
    val tickCornerRadius = CornerRadius(halfTickWidthPx, halfTickWidthPx)
    val handleWidthPx = screenWidthPx * 0.03f
    val handleHeightPx = screenWidthPx * 0.09f
    val handlePeakHeightPx = handleHeightPx * (8f / 36f)
    val handleBottomRadiusPx = with(density) { 3.dp.toPx() }
    val handleControlOffsetYPx = handlePeakHeightPx * 0.25f

    val handleColor = if (isDark) Color.White else Color.semanticPrimaryText
    val tickBaseColor = Color.semanticPrimaryText
    val handlePath = remember { Path() }

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val coroutineScope = rememberCoroutineScope()

    // Fractional page state read ONLY inside Canvas draw phase (never in composition/semantics).
    val rulerPageState = remember { mutableFloatStateOf(currentPage.coerceIn(1, safeTotal).toFloat()) }
    var semanticPage by remember { mutableIntStateOf(currentPage.coerceIn(1, safeTotal)) }
    var isInteracting by remember { mutableStateOf(false) }
    var pendingPage by remember { mutableIntStateOf(-1) }
    var activeSettleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(currentPage, isInteracting) {
        if (!isInteracting && activeSettleJob?.isActive != true) {
            val clamped = currentPage.coerceIn(1, safeTotal)
            if (pendingPage != -1) {
                if (clamped == pendingPage) {
                    pendingPage = -1
                } else {
                    // Hold ruler at the settled target page until currentPage actually equals it.
                    return@LaunchedEffect
                }
            }
            semanticPage = clamped
            val target = clamped.toFloat()
            if (abs(rulerPageState.floatValue - target) > 0.01f) {
                rulerPageState.floatValue = target
            }
        }
    }

    var lastTickTimeMs by remember { mutableLongStateOf(0L) }
    val latestCurrentPage by rememberUpdatedState(currentPage)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDragPageChange by rememberUpdatedState(onDragPageChange)
    val latestOnDragRelease by rememberUpdatedState(onDragRelease)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnDragCancel by rememberUpdatedState(onDragCancel)

    fun maybeHapticForCrossing(prevPage: Int, nextPage: Int) {
        if (crossedMushafMultipleOfTen(prevPage, nextPage)) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastTickTimeMs >= 40L) {
                FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                lastTickTimeMs = now
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .semantics {
                    // Reads settled integer semanticPage only; zero semantics invalidations during drag.
                    val intPage = semanticPage.coerceIn(1, safeTotal)
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = intPage.toFloat(),
                        range = 1f..safeTotal.toFloat()
                    )
                    stateDescription = "Page $intPage of $safeTotal"
                }
                .pointerInput(safeTotal, tickSpacingPx, vibrationEnabled) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        // Catch the ruler exactly where it is during glide/snap and clear any pending open.
                        activeSettleJob?.cancel()
                        activeSettleJob = null
                        pendingPage = -1
                        isInteracting = true

                        val startOrigin = latestCurrentPage.coerceIn(1, safeTotal)
                        var dragPage = rulerPageState.floatValue.coerceIn(1f, safeTotal.toFloat())
                        val initialPreview = dragPage.roundToInt().coerceIn(1, safeTotal)
                        var lastReportedPage = initialPreview

                        latestOnDragStart(startOrigin, initialPreview)

                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        val pointerId = down.id
                        var releasedNormally = false

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            if (!change.pressed) {
                                releasedNormally = true
                                change.consume()
                                break
                            }
                            val dx = change.positionChange().x
                            if (dx != 0f) {
                                change.consume()
                                // Physical LTR drag: dragging RIGHT (+dx) pulls following pages from left -> page increases 1:1.
                                dragPage = (dragPage + dx / tickSpacingPx)
                                    .coerceIn(1f, safeTotal.toFloat())
                                rulerPageState.floatValue = dragPage
                                val nextInt = dragPage.roundToInt().coerceIn(1, safeTotal)
                                if (nextInt != lastReportedPage) {
                                    maybeHapticForCrossing(lastReportedPage, nextInt)
                                    lastReportedPage = nextInt
                                    latestOnDragPageChange(nextInt)
                                }
                            }
                        }

                        if (releasedNormally) {
                            // Dismiss popup immediately on release so it fades out within 150ms.
                            latestOnDragRelease()

                            // Positive velocityX (fling RIGHT) -> positive pages/sec (increases page in drag direction).
                            val velocityX = velocityTracker.calculateVelocity().x
                            val velocityPagesPerSec = (velocityX / tickSpacingPx).coerceIn(-65f, 65f)
                            val settleAnim = Animatable(dragPage).apply {
                                updateBounds(lowerBound = 1f, upperBound = safeTotal.toFloat())
                            }
                            val job = coroutineScope.launch {
                                var settledCleanly = false
                                var finalSettledPage = dragPage.roundToInt().coerceIn(1, safeTotal)
                                try {
                                    var carryVelocity = velocityPagesPerSec
                                    if (abs(velocityPagesPerSec) > 3f) {
                                        val decaySpec = exponentialDecay<Float>(frictionMultiplier = 2.0f)
                                        val decayResult = settleAnim.animateDecay(velocityPagesPerSec, decaySpec) {
                                            rulerPageState.floatValue = value
                                            val liveInt = value.roundToInt().coerceIn(1, safeTotal)
                                            if (liveInt != lastReportedPage) {
                                                maybeHapticForCrossing(lastReportedPage, liveInt)
                                                lastReportedPage = liveInt
                                                latestOnDragPageChange(liveInt)
                                            }
                                        }
                                        carryVelocity = decayResult.endState.velocity
                                    }
                                    val finalPage = settleAnim.value.roundToInt().coerceIn(1, safeTotal)
                                    if (finalPage != lastReportedPage) {
                                        maybeHapticForCrossing(lastReportedPage, finalPage)
                                        lastReportedPage = finalPage
                                        latestOnDragPageChange(finalPage)
                                    }
                                    settleAnim.animateTo(
                                        targetValue = finalPage.toFloat(),
                                        animationSpec = spring(dampingRatio = 1f, stiffness = 400f),
                                        initialVelocity = carryVelocity
                                    ) {
                                        rulerPageState.floatValue = value
                                    }
                                    rulerPageState.floatValue = finalPage.toFloat()
                                    finalSettledPage = finalPage
                                    settledCleanly = true
                                } finally {
                                    if (activeSettleJob == coroutineContext[Job]) {
                                        activeSettleJob = null
                                    }
                                    if (settledCleanly) {
                                        pendingPage = if (finalSettledPage == latestCurrentPage.coerceIn(1, safeTotal)) -1 else finalSettledPage
                                        isInteracting = false
                                        semanticPage = finalSettledPage
                                        latestOnDragEnd(finalSettledPage)
                                    }
                                }
                            }
                            activeSettleJob = job
                        } else {
                            latestOnDragRelease()
                            pendingPage = -1
                            isInteracting = false
                            semanticPage = startOrigin
                            latestOnDragCancel()
                            val cancelAnim = Animatable(dragPage)
                            val job = coroutineScope.launch {
                                try {
                                    cancelAnim.animateTo(
                                        targetValue = startOrigin.toFloat(),
                                        animationSpec = spring(dampingRatio = 1f, stiffness = 400f)
                                    ) {
                                        rulerPageState.floatValue = value
                                    }
                                } finally {
                                    if (activeSettleJob == coroutineContext[Job]) {
                                        activeSettleJob = null
                                    }
                                }
                            }
                            activeSettleJob = job
                        }
                    }
                }
                .testTag("mushaf_page_slider"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@Canvas

                val centerY = h * 0.5f
                val centerX = w * 0.5f
                val p = rulerPageState.floatValue.coerceIn(1f, safeTotal.toFloat())

                // About 17 ticks visible on each side of the fixed center handle.
                val visibleHalfCount = 17f
                val maxDist = minOf(visibleHalfCount, (w * 0.5f - tickWidthPx) / tickSpacingPx)
                    .coerceAtLeast(1f)
                val minPage = (p - maxDist - 1f).toInt().coerceAtLeast(1)
                val maxPage = (p + maxDist + 1f).toInt().coerceAtMost(safeTotal)

                for (pageNum in minPage..maxPage) {
                    // Left of handle = following pages (pageNum > p -> tickX < centerX).
                    // Right of handle = previous pages (pageNum < p -> tickX > centerX).
                    val d = abs(pageNum - p)
                    if (d > maxDist) continue
                    val tickX = centerX + (p - pageNum) * tickSpacingPx
                    val tickH = screenWidthPx * tickLerp(TickHeightPct, d) / 100f
                    val tickAlpha = tickLerp(TickAlpha, d)

                    drawRoundRect(
                        color = tickBaseColor.copy(alpha = tickAlpha),
                        topLeft = Offset(tickX - halfTickWidthPx, centerY - tickH * 0.5f),
                        size = Size(tickWidthPx, tickH),
                        cornerRadius = tickCornerRadius
                    )
                }

                // Handle ALWAYS fixed at centerX: 12.dp x 36.dp, flat bottom with 3.dp rounded corners,
                // straight sides for 28.dp, top 8.dp curving smoothly to a soft point via two quadratics.
                val hw = handleWidthPx * 0.5f
                val topY = centerY - handleHeightPx * 0.5f
                val bottomY = centerY + handleHeightPx * 0.5f
                val shoulderY = topY + handlePeakHeightPx
                val r = handleBottomRadiusPx

                handlePath.reset()
                handlePath.moveTo(centerX, topY)
                handlePath.quadraticTo(centerX + hw, topY + handleControlOffsetYPx, centerX + hw, shoulderY)
                handlePath.lineTo(centerX + hw, bottomY - r)
                handlePath.arcTo(
                    rect = Rect(
                        left = centerX + hw - r * 2f,
                        top = bottomY - r * 2f,
                        right = centerX + hw,
                        bottom = bottomY
                    ),
                    startAngleDegrees = 0f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                handlePath.lineTo(centerX - hw + r, bottomY)
                handlePath.arcTo(
                    rect = Rect(
                        left = centerX - hw,
                        top = bottomY - r * 2f,
                        right = centerX - hw + r * 2f,
                        bottom = bottomY
                    ),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 90f,
                    forceMoveTo = false
                )
                handlePath.lineTo(centerX - hw, shoulderY)
                handlePath.quadraticTo(centerX - hw, topY + handleControlOffsetYPx, centerX, topY)
                handlePath.close()

                drawPath(
                    path = handlePath,
                    color = handleColor
                )
            }
        }
    }
}

/**
 * Full-screen Index sheet:
 * - Title "Index" + 48x36dp pill close button
 * - Search bar (page number or surah name; NO ayah text search)
 * - Gliding segmented control: "Juz" | "Surahs"
 * - Surahs: rounded cards with number circle, name, "Page X · N verses · Makkiyah/Medinan", arrow
 * - Juz: "Coming soon" (Juz and Hizb data will be provided later)
 */
@Composable
internal fun MushafIndexSheet(
    visible: Boolean,
    bundle: MushafBundle,
    currentPage: Int,
    currentSurahNumber: Int?,
    isDark: Boolean,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    // 0 = Juz, 1 = Surahs (default to Surahs so the 114 surah cards show right away)
    var selectedTab by remember { mutableIntStateOf(1) }
    var searchQuery by remember { mutableStateOf("") }

    val pageBg = MaterialTheme.colorScheme.background
    val cardBg = Color.semanticSurface
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder
    val accentTint = mushafAccentTint(isDark)
    val accentFill = if (isDark) MushafDarkSelectedFill else Color(0xFF1D1B22)
    val accentFg = if (isDark) MushafDarkSelectedContent else Color.White

    val listState = rememberLazyListState()

    LaunchedEffect(visible) {
        if (visible) {
            searchQuery = ""
        }
    }

    LaunchedEffect(visible, selectedTab, currentSurahNumber) {
        if (visible && selectedTab == 1 && searchQuery.isBlank() && currentSurahNumber != null) {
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

    AnimatedVisibility(
        visible = visible,
        enter = if (isReducedMotion) {
            fadeIn(snap())
        } else {
            slideInVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
            ) { it / 5 } + fadeIn(tween(200))
        },
        exit = if (isReducedMotion) {
            fadeOut(snap())
        } else {
            slideOutVertically(tween(200)) { it / 5 } + fadeOut(tween(160))
        },
        modifier = Modifier.fillMaxSize()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageBg)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .testTag("mushaf_index_sheet")
            ) {
                // Header: Title "Index" + 48x36dp pill close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Index",
                        fontFamily = SerifHeaderFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = primaryText
                    )
                    MushafPillIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close index",
                        isDark = isDark,
                        tint = primaryText,
                        onClick = onDismiss,
                        testTag = "mushaf_index_close_button"
                    )
                }

                // Search field (page number or surah name; NO ayah text search)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(if (isDark) MushafDarkControlBg else Color.semanticControl.copy(alpha = 0.88f))
                        .border(
                            0.75.dp,
                            if (isDark) MushafDarkControlBorder else borderColor.copy(alpha = 0.7f),
                            CircleShape
                        )
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = mutedText,
                        modifier = Modifier.size(22.dp)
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
                            cursorBrush = SolidColor(if (isDark) Color.White else accentTint),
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
                        MushafPillIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            isDark = isDark,
                            tint = secondaryText,
                            containerColor = Color.Transparent,
                            onClick = { searchQuery = "" },
                            testTag = "mushaf_index_search_clear"
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (trimmedQuery.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (parsedPageMatch != null) {
                            item(key = "page_match_$parsedPageMatch") {
                                val pageSurah = bundle.getPage(parsedPageMatch)?.headerSurah
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                        text = "$parsedPageMatch/${bundle.totalPages}",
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
                                    isDark = isDark,
                                    cardBg = cardBg,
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
                                            imageVector = Icons.Rounded.Search,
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
                    // Gliding segmented control: "Juz" | "Surahs"
                    MushafGlidingSegmentedControl(
                        options = remember {
                            listOf(
                                MushafSegmentOption(label = "Juz"),
                                MushafSegmentOption(label = "Surahs")
                            )
                        },
                        selectedIndex = selectedTab,
                        onSelect = { selectedTab = it },
                        isDark = isDark,
                        testTagPrefix = "mushaf_index_tab",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    if (selectedTab == 0) {
                        val juzListState = rememberLazyListState()
                        val surahNameByNumber = remember(bundle) {
                            bundle.surahIndex.associate { it.surah.number to it.surah.nameEnglish }
                        }
                        val juzEntries = remember(bundle, surahNameByNumber) {
                            MushafJuzHizbData.JUZ_STARTS.mapIndexed { idx, juzStart ->
                                val juzNum = idx + 1
                                val juzPage = bundle.getAyahStartPage(juzStart.surah, juzStart.ayah)
                                    ?: bundle.getSurahStartPage(juzStart.surah)
                                    ?: 1
                                val firstHizbNum = juzNum * 2 - 1
                                val secondHizbNum = juzNum * 2
                                val hizbItems = listOf(firstHizbNum, secondHizbNum).map { hizbNum ->
                                    val hStart = MushafJuzHizbData.hizbStartAyah(hizbNum)
                                    val hPage = bundle.getAyahStartPage(hStart.surah, hStart.ayah)
                                        ?: bundle.getSurahStartPage(hStart.surah)
                                        ?: 1
                                    MushafHizbIndexEntry(
                                        hizbNumber = hizbNum,
                                        surahName = surahNameByNumber[hStart.surah] ?: "Surah ${hStart.surah}",
                                        ayahNumber = hStart.ayah,
                                        startPage = hPage
                                    )
                                }
                                MushafJuzIndexEntry(
                                    juzNumber = juzNum,
                                    surahName = surahNameByNumber[juzStart.surah] ?: "Surah ${juzStart.surah}",
                                    ayahNumber = juzStart.ayah,
                                    startPage = juzPage,
                                    hizbs = hizbItems
                                )
                            }
                        }
                        val currentPageData = remember(bundle, currentPage) { bundle.getPage(currentPage) }
                        val currentJuzNumber = remember(currentPageData) {
                            MushafJuzHizbData.juzForPage(currentPageData)
                        }
                        val currentHizbNumber = remember(currentPageData) {
                            MushafJuzHizbData.hizbForPage(currentPageData)
                        }

                        LazyColumn(
                            state = juzListState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("mushaf_juz_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = juzEntries,
                                key = { "juz_${it.juzNumber}" }
                            ) { entry ->
                                MushafJuzIndexGroup(
                                    entry = entry,
                                    isCurrentJuz = entry.juzNumber == currentJuzNumber,
                                    currentHizbNumber = currentHizbNumber,
                                    isDark = isDark,
                                    cardBg = cardBg,
                                    accentTint = accentTint,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    mutedText = mutedText,
                                    borderColor = borderColor,
                                    onJumpToPage = onJumpToPage
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = bundle.surahIndex,
                                key = { "surah_${it.surah.number}" }
                            ) { item ->
                                MushafSurahIndexRow(
                                    item = item,
                                    isCurrentSurah = item.surah.number == currentSurahNumber,
                                    isDark = isDark,
                                    cardBg = cardBg,
                                    accentTint = accentTint,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    mutedText = mutedText,
                                    borderColor = borderColor,
                                    onClick = { onJumpToPage(item.startPage) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class MushafHizbIndexEntry(
    val hizbNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val startPage: Int
)

private data class MushafJuzIndexEntry(
    val juzNumber: Int,
    val surahName: String,
    val ayahNumber: Int,
    val startPage: Int,
    val hizbs: List<MushafHizbIndexEntry>
)

@Composable
private fun MushafJuzIndexGroup(
    entry: MushafJuzIndexEntry,
    isCurrentJuz: Boolean,
    currentHizbNumber: Int,
    isDark: Boolean,
    cardBg: Color,
    accentTint: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    borderColor: Color,
    onJumpToPage: (Int) -> Unit
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = if (isReducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "juz_card_scale_${entry.juzNumber}"
    )
    val cardShape = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Juz row (matches MushafSurahIndexRow styling)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(cardShape)
                .background(
                    if (isCurrentJuz) {
                        if (isDark) MushafDarkControlBg else accentTint.copy(alpha = 0.10f)
                    } else {
                        cardBg
                    }
                )
                .border(
                    width = if (isCurrentJuz) 1.dp else 0.75.dp,
                    color = if (isCurrentJuz) {
                        if (isDark) Color.White.copy(alpha = 0.18f) else accentTint.copy(alpha = 0.55f)
                    } else {
                        if (isDark) MushafDarkControlBorder else borderColor.copy(alpha = 0.55f)
                    },
                    shape = cardShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = {
                        FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                        onJumpToPage(entry.startPage)
                    }
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("mushaf_juz_row_${entry.juzNumber}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isCurrentJuz) {
                            if (isDark) Color.White.copy(alpha = 0.16f) else accentTint.copy(alpha = 0.14f)
                        } else {
                            mushafNeutralPillFill(isDark)
                        }
                    )
                    .border(
                        width = 0.75.dp,
                        color = if (isCurrentJuz) {
                            if (isDark) Color.White.copy(alpha = 0.35f) else accentTint.copy(alpha = 0.55f)
                        } else {
                            borderColor.copy(alpha = 0.5f)
                        },
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${entry.juzNumber}",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = if (isCurrentJuz && !isDark) accentTint else primaryText
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Juz ${entry.juzNumber}",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isCurrentJuz && !isDark) accentTint else primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${entry.surahName} ${entry.ayahNumber} · Page ${entry.startPage}",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Open Juz ${entry.juzNumber}",
                tint = mutedText,
                modifier = Modifier.size(22.dp)
            )
        }

        // Two Hizb sub-rows (2N - 1 and 2N)
        entry.hizbs.forEach { hizb ->
            val isCurrentHizb = hizb.hizbNumber == currentHizbNumber
            val hizbInteraction = remember { MutableInteractionSource() }
            val hizbShape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp)
                    .heightIn(min = 52.dp)
                    .clip(hizbShape)
                    .background(
                        if (isCurrentHizb) {
                            if (isDark) MushafDarkControlBg else accentTint.copy(alpha = 0.08f)
                        } else {
                            cardBg.copy(alpha = 0.85f)
                        }
                    )
                    .border(
                        width = if (isCurrentHizb) 1.dp else 0.75.dp,
                        color = if (isCurrentHizb) {
                            if (isDark) Color.White.copy(alpha = 0.16f) else accentTint.copy(alpha = 0.45f)
                        } else {
                            if (isDark) MushafDarkControlBorder else borderColor.copy(alpha = 0.45f)
                        },
                        shape = hizbShape
                    )
                    .clickable(
                        interactionSource = hizbInteraction,
                        indication = ripple(bounded = true),
                        onClick = {
                            FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                            onJumpToPage(hizb.startPage)
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("mushaf_hizb_row_${hizb.hizbNumber}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrentHizb) {
                                if (isDark) Color.White.copy(alpha = 0.14f) else accentTint.copy(alpha = 0.12f)
                            } else {
                                mushafNeutralPillFill(isDark)
                            }
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (isCurrentHizb) {
                                if (isDark) Color.White.copy(alpha = 0.30f) else accentTint.copy(alpha = 0.45f)
                            } else {
                                borderColor.copy(alpha = 0.45f)
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${hizb.hizbNumber}",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = if (isCurrentHizb && !isDark) accentTint else primaryText
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hizb ${hizb.hizbNumber}",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = if (isCurrentHizb && !isDark) accentTint else primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${hizb.surahName} ${hizb.ayahNumber} · Page ${hizb.startPage}",
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Open Hizb ${hizb.hizbNumber}",
                    tint = mutedText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatRevelationLabel(raw: String): String? {
    return when (raw.trim().lowercase()) {
        "meccan", "makkiyah", "makki", "makkah" -> "Makkiyah"
        "medinan", "madaniyah", "madani", "madinah" -> "Medinan"
        "" -> null
        else -> raw.trim()
    }
}

@Composable
private fun MushafSurahIndexRow(
    item: MushafSurahIndexItem,
    isCurrentSurah: Boolean,
    isDark: Boolean,
    cardBg: Color,
    accentTint: Color,
    primaryText: Color,
    secondaryText: Color,
    mutedText: Color,
    borderColor: Color,
    onClick: () -> Unit
) {
    val surah = item.surah
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = if (isReducedMotion) snap() else spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "surah_card_scale_${surah.number}"
    )

    val subtitle = remember(item.startPage, surah.versesCount, surah.revelationPlace) {
        buildList {
            add("Page ${item.startPage}")
            if (surah.versesCount > 0) {
                add("${surah.versesCount} verses")
            }
            formatRevelationLabel(surah.revelationPlace)?.let { add(it) }
        }.joinToString(" · ")
    }

    val cardShape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(
                if (isCurrentSurah) {
                    if (isDark) MushafDarkControlBg else accentTint.copy(alpha = 0.10f)
                } else {
                    cardBg
                }
            )
            .border(
                width = if (isCurrentSurah) 1.dp else 0.75.dp,
                color = if (isCurrentSurah) {
                    if (isDark) Color.White.copy(alpha = 0.18f) else accentTint.copy(alpha = 0.55f)
                } else {
                    if (isDark) MushafDarkControlBorder else borderColor.copy(alpha = 0.55f)
                },
                shape = cardShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = {
                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                    onClick()
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("mushaf_surah_row_${surah.number}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Number circle
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if (isCurrentSurah) {
                        if (isDark) Color.White.copy(alpha = 0.16f) else accentTint.copy(alpha = 0.14f)
                    } else {
                        mushafNeutralPillFill(isDark)
                    }
                )
                .border(
                    width = 0.75.dp,
                    color = if (isCurrentSurah) {
                        if (isDark) Color.White.copy(alpha = 0.35f) else accentTint.copy(alpha = 0.55f)
                    } else {
                        borderColor.copy(alpha = 0.5f)
                    },
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${surah.number}",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isCurrentSurah && !isDark) accentTint else primaryText
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = surah.nameEnglish,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isCurrentSurah && !isDark) accentTint else primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = surah.nameArabic,
                    fontFamily = AmiriFont,
                    fontSize = 17.sp,
                    color = if (isCurrentSurah && !isDark) accentTint else secondaryText,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                color = mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open ${surah.nameEnglish}",
            tint = mutedText,
            modifier = Modifier.size(22.dp)
        )
    }
}

/**
 * In-window glass Reader Settings bottom sheet:
 * - Title "Settings" + 48x36dp pill close button
 * - Label "Scroll direction": full-width gliding segmented control (Horizontal | Vertical)
 * - Appearance (System / Light / Dark) gliding segmented control
 * - Keep screen on toggle
 * - Credits entry
 */
@Composable
internal fun MushafSettingsSheet(
    visible: Boolean,
    themeMode: AppearanceMode,
    scrollDirection: String,
    keepScreenOn: Boolean,
    isDark: Boolean,
    onSelectThemeMode: (AppearanceMode) -> Unit,
    onSelectScrollDirection: (String) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onOpenCredits: () -> Unit,
    onDismiss: () -> Unit
) {
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val borderColor = Color.semanticBorder
    val accentFill = if (isDark) MushafDarkSelectedFill else MushafAccentLight
    val accentFg = if (isDark) MushafDarkSelectedContent else Color.White
    val dividerColor = if (isDark) MushafDarkDivider else borderColor.copy(alpha = 0.35f)

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    MushafDraggableBottomSheet(
        visible = visible,
        isDark = isDark,
        onDismiss = onDismiss,
        testTag = "mushaf_settings_sheet"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Settings",
                fontFamily = SerifHeaderFont,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = primaryText
            )
            MushafPillIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Close settings",
                isDark = isDark,
                tint = primaryText,
                onClick = onDismiss,
                testTag = "mushaf_settings_close_button"
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 18.dp)
        ) {
            // Scroll direction: Horizontal | Vertical
            Text(
                text = "Scroll direction",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = secondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

            val directionIndex = if (scrollDirection.equals("vertical", ignoreCase = true)) 1 else 0
            MushafGlidingSegmentedControl(
                options = remember {
                    listOf(
                        MushafSegmentOption(label = "Horizontal", icon = Icons.Rounded.SwapHoriz),
                        MushafSegmentOption(label = "Vertical", icon = Icons.Rounded.SwapVert)
                    )
                },
                selectedIndex = directionIndex,
                onSelect = { idx ->
                    onSelectScrollDirection(if (idx == 1) "vertical" else "horizontal")
                },
                isDark = isDark,
                testTagPrefix = "mushaf_scroll_dir",
                pillTweenDurationMs = 200
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Appearance",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = secondaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

            MushafThemeSelector(
                selectedMode = themeMode,
                isDark = isDark,
                onModeSelected = onSelectThemeMode
            )

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Keep screen on row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleKeepScreenOn(!keepScreenOn) }
                    .padding(vertical = 8.dp)
                    .testTag("mushaf_keep_screen_on_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = primaryText,
                    modifier = Modifier.size(22.dp)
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
                        uncheckedTrackColor = if (isDark) MushafDarkControlBg else Color.semanticControl
                    ),
                    modifier = Modifier.testTag("mushaf_keep_screen_on_switch")
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = dividerColor, thickness = 0.5.dp)
            Spacer(modifier = Modifier.height(6.dp))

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
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = secondaryText,
                    modifier = Modifier.size(22.dp)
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

@Composable
private fun MushafThemeSelector(
    selectedMode: AppearanceMode,
    isDark: Boolean,
    onModeSelected: (AppearanceMode) -> Unit
) {
    val options = remember {
        listOf(
            MushafSegmentOption("System", Icons.Rounded.Smartphone),
            MushafSegmentOption("Light", Icons.Rounded.LightMode),
            MushafSegmentOption("Dark", Icons.Rounded.DarkMode)
        )
    }
    val selectedIndex = when (selectedMode) {
        AppearanceMode.SYSTEM -> 0
        AppearanceMode.LIGHT -> 1
        AppearanceMode.DARK -> 2
    }
    MushafGlidingSegmentedControl(
        options = options,
        selectedIndex = selectedIndex,
        onSelect = { idx ->
            val mode = when (idx) {
                1 -> AppearanceMode.LIGHT
                2 -> AppearanceMode.DARK
                else -> AppearanceMode.SYSTEM
            }
            onModeSelected(mode)
        },
        isDark = isDark,
        testTagPrefix = "mushaf_theme"
    )
}

private fun normalizeSearchText(input: String): String {
    return buildString(input.length) {
        for (ch in input.lowercase()) {
            if (ch.isLetterOrDigit()) append(ch)
        }
    }
}
