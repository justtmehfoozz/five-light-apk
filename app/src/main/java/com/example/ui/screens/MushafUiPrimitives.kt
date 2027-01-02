package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

// FiveLight reader small-detail accents
internal val MushafAccentLight = Color(0xFF8D6B1E)
internal val MushafAccentDark = Color(0xFF494556)

internal fun mushafSmallAccent(isDark: Boolean): Color {
    return if (isDark) MushafAccentDark else MushafAccentLight
}

internal fun mushafDarkPillFill(isDark: Boolean): Color {
    return if (isDark) Color(0xFFF2F0F5) else Color(0xFF1D1B22)
}

internal fun mushafDarkPillContent(isDark: Boolean): Color {
    return if (isDark) Color(0xFF1A1820) else Color.White
}

// Clean dark mode bottom sheet palette (light mode unchanged)
internal val MushafDarkSheetBg = Color(0xFF17161A)
internal val MushafDarkControlBg = Color(0xFF232227)
internal val MushafDarkControlBorder = Color.White.copy(alpha = 0.08f)
internal val MushafDarkSelectedFill = Color(0xFFEDEAF2)
internal val MushafDarkSelectedContent = Color(0xFF1C1B20)
internal val MushafDarkDivider = Color.White.copy(alpha = 0.08f)

internal fun mushafNeutralPillFill(isDark: Boolean): Color {
    return if (isDark) MushafDarkControlBg else Color.Black.copy(alpha = 0.06f)
}

@Immutable
internal data class MushafHighlightSwatch(
    val id: String,
    val label: String,
    val baseColor: Color?
) {
    fun resolveColor(isDark: Boolean): Color? {
        val base = baseColor ?: return null
        return if (isDark) base.copy(alpha = 0.35f) else base
    }
}

internal val MushafHighlightSwatches: List<MushafHighlightSwatch> = listOf(
    MushafHighlightSwatch(id = "none", label = "None", baseColor = null),
    MushafHighlightSwatch(id = "green", label = "Green", baseColor = Color(0xFFA8D5C2)),
    MushafHighlightSwatch(id = "grey", label = "Grey", baseColor = Color(0xFFBDBDBD)),
    MushafHighlightSwatch(id = "mint", label = "Mint", baseColor = Color(0xFFBFE6DA)),
    MushafHighlightSwatch(id = "blue_grey", label = "Blue-grey", baseColor = Color(0xFFBCC6D6)),
    MushafHighlightSwatch(id = "lavender", label = "Lavender", baseColor = Color(0xFFCBBEDD)),
    MushafHighlightSwatch(id = "sand", label = "Sand", baseColor = Color(0xFFE3D8C8)),
    MushafHighlightSwatch(id = "pink", label = "Pink", baseColor = Color(0xFFF2C2CB)),
    MushafHighlightSwatch(id = "peach", label = "Peach", baseColor = Color(0xFFF8D3B8))
)

internal fun findMushafHighlightColor(id: String?, isDark: Boolean): Color? {
    if (id.isNullOrBlank() || id == "none") return null
    return MushafHighlightSwatches.firstOrNull { it.id == id }?.resolveColor(isDark)
}

/**
 * Reusable press-scale (0.94 with spring), clipped ripple, light haptic, and >= 48dp touch area helper.
 */
@Composable
internal fun MushafPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.semanticPrimaryText,
    containerColor: Color = mushafNeutralPillFill(isDark),
    testTag: String? = null
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = if (isReducedMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "mushaf_pill_btn_scale"
    )

    Box(
        modifier = modifier
            .size(width = 52.dp, height = 48.dp) // >= 48dp touch target
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                    onClick()
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 48.dp, height = 36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(containerColor)
                .border(
                    width = 0.75.dp,
                    color = if (isDark) MushafDarkControlBorder else Color.semanticBorder.copy(alpha = 0.55f),
                    shape = CircleShape
                )
                .indication(interactionSource, ripple(bounded = true)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Rounded action pill button (48dp high) with press scale 0.94 spring, clipped ripple, light haptic.
 * Active state uses a filled dark pill with a white icon (inverted cleanly in dark mode).
 */
@Composable
internal fun MushafSheetActionPill(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val isReducedMotion = rememberIsReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = if (isReducedMotion) snap() else spring(dampingRatio = 0.72f, stiffness = 550f),
        label = "mushaf_action_pill_scale"
    )

    val bg = when {
        active -> if (isDark) MushafDarkSelectedFill else Color(0xFF1D1B22)
        else -> mushafNeutralPillFill(isDark)
    }
    val fg = when {
        active -> if (isDark) MushafDarkSelectedContent else Color.White
        !enabled -> Color.semanticMutedText
        else -> Color.semanticPrimaryText
    }
    val borderColor = if (active) {
        Color.Transparent
    } else {
        if (isDark) MushafDarkControlBorder else Color.semanticBorder.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(bg)
            .border(0.75.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = {
                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                    onClick()
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = fg,
                modifier = Modifier.size(22.dp)
            )
            if (trailingIcon != null) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

internal data class MushafSegmentOption(
    val label: String,
    val icon: ImageVector? = null
)

/**
 * Full-width segmented control with optional icons and a dark selected pill that glides smoothly
 * between options using a spring (instant when system animations are reduced/disabled).
 * Uses a dual-layer clipped label overlay so every label stays 100% visible & high-contrast
 * throughout the entire pill glide.
 */
@Composable
internal fun MushafGlidingSegmentedControl(
    options: List<MushafSegmentOption>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "mushaf_segment",
    pillTweenDurationMs: Int? = null
) {
    val isReducedMotion = rememberIsReducedMotion()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val density = LocalDensity.current

    val containerBg = if (isDark) MushafDarkControlBg else Color.semanticControl.copy(alpha = 0.90f)
    val pillBg = if (isDark) MushafDarkSelectedFill else Color(0xFF1D1B22)
    val activeContentColor = if (isDark) MushafDarkSelectedContent else Color.White
    val inactiveContentColor = Color.semanticSecondaryText

    val safeIndex = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val animatedIndex by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = when {
            isReducedMotion -> snap()
            pillTweenDurationMs != null -> tween(
                durationMillis = pillTweenDurationMs,
                easing = FastOutSlowInEasing
            )
            else -> spring(dampingRatio = 0.80f, stiffness = 380f)
        },
        label = "mushaf_gliding_pill"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(containerBg)
            .border(
                width = 0.75.dp,
                color = if (isDark) MushafDarkControlBorder else Color.semanticBorder.copy(alpha = 0.65f),
                shape = CircleShape
            )
            .padding(4.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val segmentWidth = maxWidth / count
        val segmentWidthPx = with(density) { segmentWidth.toPx() }
        val pillOffset = (animatedIndex * segmentWidth.value).dp
        val pillOffsetPx = animatedIndex * segmentWidthPx

        val pillClipShape = remember(pillOffsetPx, segmentWidthPx) {
            object : Shape {
                override fun createOutline(
                    size: Size,
                    layoutDirection: LayoutDirection,
                    density: Density
                ): Outline {
                    val left = pillOffsetPx.coerceIn(0f, size.width)
                    val right = (pillOffsetPx + segmentWidthPx).coerceIn(0f, size.width)
                    val r = size.height / 2f
                    return Outline.Rounded(
                        RoundRect(
                            rect = Rect(left, 0f, right, size.height),
                            cornerRadius = CornerRadius(r, r)
                        )
                    )
                }
            }
        }

        // Gliding dark pill
        Box(
            modifier = Modifier
                .offset(x = pillOffset)
                .width(segmentWidth)
                .height(48.dp)
                .clip(CircleShape)
                .background(pillBg)
        )

        // Base inactive labels (always rendered beneath the white clipped layer)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, opt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MushafSegmentLabelContent(
                        option = opt,
                        isBold = index == safeIndex,
                        color = inactiveContentColor
                    )
                }
            }
        }

        // Crisp white labels clipped strictly to the gliding pill's live bounds
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillClipShape),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, opt ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MushafSegmentLabelContent(
                        option = opt,
                        isBold = index == safeIndex,
                        color = activeContentColor
                    )
                }
            }
        }

        // Transparent interactive hit layer (>= 48dp touch targets with ripple)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, _ ->
                val isSelected = index == safeIndex
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(bounded = true),
                            onClick = {
                                if (!isSelected) {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    onSelect(index)
                                }
                            }
                        )
                        .semantics {
                            role = Role.Tab
                            this.selected = isSelected
                        }
                        .testTag("${testTagPrefix}_$index")
                )
            }
        }
    }
}

@Composable
private fun MushafSegmentLabelContent(
    option: MushafSegmentOption,
    isBold: Boolean,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (option.icon != null) {
            Icon(
                imageVector = option.icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = option.label,
            fontFamily = SpaceGrotesk,
            fontWeight = if (isBold) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 14.sp,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Shared Mushaf bottom sheet container (NO blur):
 * - Fading background dim
 * - Fully opaque solid surface throughout open/close (no fadeIn/fadeOut on sheet body)
 * - Spring entrance (dampingRatio = 0.85), instant when animations are off
 * - 28dp top corners + drag handle
 * - Swipe down anywhere on the handle/header to close
 */
@Composable
internal fun MushafDraggableBottomSheet(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetModifier: Modifier = Modifier,
    testTag: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 110.dp.toPx() }
    val coroutineScope = rememberCoroutineScope()
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visible) {
        if (visible) {
            dragOffsetPx = 0f
        }
    }

    val animatedDragOffset by animateFloatAsState(
        targetValue = dragOffsetPx,
        animationSpec = if (dragOffsetPx == 0f && !isReducedMotion) {
            spring(dampingRatio = 0.85f, stiffness = 420f)
        } else {
            snap()
        },
        label = "mushaf_sheet_drag_offset"
    )

    val draggableState = rememberDraggableState { delta ->
        val next = (dragOffsetPx + delta).coerceAtLeast(0f)
        dragOffsetPx = next
    }

    val solidSheetBg = if (isDark) MushafDarkSheetBg else Color(0xFFFFFFFF)
    val sheetBorderColor = if (isDark) Color.Transparent else Color.semanticBorder.copy(alpha = 0.70f)

    Box(modifier = modifier.fillMaxSize()) {
        // Background dim fades cleanly
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(if (isReducedMotion) snap() else tween(220)),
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

        // Solid opaque spring-in bottom sheet with 28dp top corners and swipe-down-to-close
        AnimatedVisibility(
            visible = visible,
            enter = if (isReducedMotion) {
                slideInVertically(snap()) { 0 }
            } else {
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f)
                ) { it }
            },
            exit = if (isReducedMotion) {
                slideOutVertically(snap()) { it }
            } else {
                slideOutVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f)
                ) { it }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = sheetModifier
                        .fillMaxWidth()
                        .offset { IntOffset(0, animatedDragOffset.roundToInt()) }
                        .shadow(
                            elevation = 16.dp,
                            shape = sheetShape,
                            spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.20f),
                            ambientColor = Color.Black.copy(alpha = if (isDark) 0.28f else 0.10f)
                        )
                        .clip(sheetShape)
                        .background(solidSheetBg)
                        .border(width = 0.75.dp, color = sheetBorderColor, shape = sheetShape)
                        .navigationBarsPadding()
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = draggableState,
                            onDragStopped = { velocity ->
                                if (dragOffsetPx > dismissThresholdPx || velocity > 1100f) {
                                    onDismiss()
                                } else {
                                    coroutineScope.launch { dragOffsetPx = 0f }
                                }
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                ) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(38.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.semanticMutedText.copy(alpha = 0.45f))
                        )
                    }

                    content()
                }
            }
        }
    }
}
