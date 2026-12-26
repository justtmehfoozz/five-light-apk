package com.example.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.QuickChipGrooveColors
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.rememberNaturalFlingBehavior
import com.example.ui.theme.semanticQuickChipGroove
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Centralized dimensions, shadow geometry, and animation timings for the Home quick-action groove.
 */
object QuickActionGrooveDefaults {
    // Structure
    val GrooveHorizontalMargin = 16.dp
    val GrooveMinHeight = 66.dp
    val GrooveInnerPadding = 8.dp
    val PillMinHeight = 48.dp
    val PillGap = 10.dp
    val PillHorizontalPadding = 18.dp
    val PillVerticalPadding = 10.dp
    val PillIconSize = 18.dp
    val PillIconLabelGap = 8.dp
    val PillLabelSize = 14.sp

    // Depth & edge transition
    val EdgeFadeWidth = 20.dp
    val EdgeTransitionRange = 44.dp
    const val EDGE_MIN_SCALE = 0.94f
    const val EDGE_MIN_ALPHA = 0.55f
    const val EDGE_MIN_SHADOW = 0.15f

    // Groove inner shadow (single top-left light source)
    val GrooveShadowOffsetX = 2.dp
    val GrooveShadowOffsetY = 2.5.dp
    val GrooveShadowBlur = 5.dp

    // Pill outer dual shadows (single top-left light source)
    val PillShadowOffsetX = 2.5.dp
    val PillShadowOffsetY = 3.dp
    val PillShadowBlur = 4.5.dp
    val PillHighlightOffsetX = 2.dp
    val PillHighlightOffsetY = 2.dp
    val PillHighlightBlur = 4.dp

    // Pill pressed inner shadow
    val PillPressedInnerOffsetX = 1.5.dp
    val PillPressedInnerOffsetY = 2.dp
    val PillPressedInnerBlur = 3.5.dp

    // Interaction & entry animations
    const val PRESS_SCALE = 0.97f
    const val PRESS_DOWN_DURATION_MS = 120
    const val PRESS_RELEASE_DURATION_MS = 220
    val EntrySlideOffset = 24.dp
    const val ENTRY_DURATION_MS = 450
    const val ENTRY_STAGGER_MS = 70L
}

private object QuickActionGrooveSession {
    var hasPlayedEntry: Boolean = false
}

data class QuickActionChipItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

/**
 * Recessed soft-depth groove containing horizontally scrollable raised pill quick actions.
 * The groove rim, edge fade, and inner shadow draw ABOVE the pills so pills slide underneath.
 */
@Composable
fun QuickActionGrooveRow(
    items: List<QuickActionChipItem>,
    scrollState: ScrollState,
    isHomeVisible: Boolean,
    onTouchStateChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = Color.semanticQuickChipGroove
    val isDark = isAppInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val density = LocalDensity.current
    val flingBehavior = rememberNaturalFlingBehavior()
    val currentOnTouchChanged by rememberUpdatedState(onTouchStateChanged)

    val grooveShape = remember { RoundedCornerShape(percent = 50) }

    // Viewport width cached in state read only in draw/layer phases (zero recomposition per scroll).
    var viewportWidthPx by remember { mutableFloatStateOf(0f) }

    // One-time entry animation per app launch (groove is already present).
    val entryProgresses = remember(items.size) {
        List(items.size) {
            Animatable(if (QuickActionGrooveSession.hasPlayedEntry) 1f else 0f)
        }
    }

    LaunchedEffect(isHomeVisible) {
        if (isHomeVisible && !QuickActionGrooveSession.hasPlayedEntry) {
            QuickActionGrooveSession.hasPlayedEntry = true
            coroutineScope {
                entryProgresses.forEachIndexed { index, animatable ->
                    launch {
                        if (index > 0) {
                            delay(index * QuickActionGrooveDefaults.ENTRY_STAGGER_MS)
                        }
                        animatable.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = QuickActionGrooveDefaults.ENTRY_DURATION_MS,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                }
            }
        }
    }

    // Consume all remaining horizontal scroll delta & fling velocity so the Home HorizontalPager
    // never steals drags inside the groove, even at scroll = 0 or scroll = maxValue.
    val horizontalLockConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return Offset(x = available.x, y = 0f)
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                return Velocity(x = available.x, y = 0f)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentOnTouchChanged(false)
        }
    }

    val grooveInsetPx = with(density) { QuickActionGrooveDefaults.GrooveInnerPadding.toPx() }
    val edgeFadeWidthPx = with(density) { QuickActionGrooveDefaults.EdgeFadeWidth.toPx() }
    val edgeTransitionRangePx = with(density) { QuickActionGrooveDefaults.EdgeTransitionRange.toPx() }
    val entrySlidePx = with(density) { QuickActionGrooveDefaults.EntrySlideOffset.toPx() }

    val grooveShadowDx = with(density) { QuickActionGrooveDefaults.GrooveShadowOffsetX.toPx() }
    val grooveShadowDy = with(density) { QuickActionGrooveDefaults.GrooveShadowOffsetY.toPx() }
    val grooveShadowBlur = with(density) { QuickActionGrooveDefaults.GrooveShadowBlur.toPx() }

    // Keep latest colors readable in draw lambda without rebuilding BlurMaskFilter / Paths on theme flip.
    val currentColors by rememberUpdatedState(colors)
    val currentIsDark by rememberUpdatedState(isDark)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = QuickActionGrooveDefaults.GrooveHorizontalMargin)
            .heightIn(min = QuickActionGrooveDefaults.GrooveMinHeight)
            .clip(grooveShape)
            .background(colors.grooveFill)
            .onSizeChanged { viewportWidthPx = it.width.toFloat() }
            .nestedScroll(horizontalLockConnection)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val anyPressed = event.changes.any { it.pressed }
                        currentOnTouchChanged(anyPressed)
                    }
                }
            }
            .testTag("home_quick_action_groove"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Layer 1 (middle): Horizontally scrollable pills inside the fixed groove.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(
                    state = scrollState,
                    flingBehavior = flingBehavior
                )
                .padding(
                    horizontal = QuickActionGrooveDefaults.GrooveInnerPadding,
                    vertical = QuickActionGrooveDefaults.GrooveInnerPadding
                ),
            horizontalArrangement = Arrangement.spacedBy(QuickActionGrooveDefaults.PillGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, item ->
                val entryAnim = entryProgresses.getOrNull(index)
                QuickActionGroovePill(
                    item = item,
                    colors = colors,
                    isDark = isDark,
                    isReducedMotion = isReducedMotion,
                    scrollState = scrollState,
                    viewportWidthProvider = { viewportWidthPx },
                    insetPx = grooveInsetPx,
                    edgeTransitionRangePx = edgeTransitionRangePx,
                    entryProgressProvider = { entryAnim?.value ?: 1f },
                    entrySlidePx = entrySlidePx
                )
            }
        }

        // Layer 2 (overlay ABOVE pills): Edge fades (only when more content exists on that side)
        // + real recessed groove inner shadow, bottom-right inner highlight, and subtle rim.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val radius = h / 2f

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
                        val scrollX = scrollState.value.toFloat()
                        val maxScrollX = scrollState.maxValue.toFloat()

                        // Soft edge fades (~20dp), drawn only when more content exists on that side.
                        if (maxScrollX > 0.5f) {
                            val leftFadeAlpha = (scrollX / edgeFadeWidthPx).coerceIn(0f, 1f)
                            if (leftFadeAlpha > 0.01f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            c.grooveFill.copy(alpha = leftFadeAlpha),
                                            c.grooveFill.copy(alpha = 0f)
                                        ),
                                        startX = 0f,
                                        endX = edgeFadeWidthPx
                                    ),
                                    topLeft = Offset.Zero,
                                    size = androidx.compose.ui.geometry.Size(edgeFadeWidthPx, h)
                                )
                            }

                            val rightFadeAlpha = ((maxScrollX - scrollX) / edgeFadeWidthPx).coerceIn(0f, 1f)
                            if (rightFadeAlpha > 0.01f) {
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            c.grooveFill.copy(alpha = 0f),
                                            c.grooveFill.copy(alpha = rightFadeAlpha)
                                        ),
                                        startX = w - edgeFadeWidthPx,
                                        endX = w
                                    ),
                                    topLeft = Offset(w - edgeFadeWidthPx, 0f),
                                    size = androidx.compose.ui.geometry.Size(edgeFadeWidthPx, h)
                                )
                            }
                        }

                        // Real inner shadows clipped to the groove capsule above the pills.
                        drawIntoCanvas { canvas ->
                            val nc = canvas.nativeCanvas
                            nc.save()
                            nc.clipPath(clipPath)

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                shadowPaint.color = c.grooveInnerShadow.copy(
                                    alpha = if (dark) 0.92f else 0.88f
                                ).toArgb()
                                nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)

                                highlightPaint.color = c.grooveInnerHighlight.copy(
                                    alpha = if (dark) 0.85f else 0.95f
                                ).toArgb()
                                nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                            } else {
                                // Subtle non-BlurMaskFilter fallback for API 26-27
                                shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.35f).toArgb()
                                nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                                highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.45f).toArgb()
                                nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                            }

                            nc.restore()
                        }

                        // Ultra-subtle inner lip rim matching top-left light source so the recessed edge
                        // reads crisply over sliding pills without looking like a heavy border.
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    c.grooveInnerShadow.copy(alpha = if (dark) 0.7f else 0.55f),
                                    Color.Transparent,
                                    c.grooveInnerHighlight.copy(alpha = if (dark) 0.65f else 0.85f)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                            style = Stroke(width = rimWidthPx)
                        )
                    }
                }
        )
    }
}

@Composable
private fun QuickActionGroovePill(
    item: QuickActionChipItem,
    colors: QuickChipGrooveColors,
    isDark: Boolean,
    isReducedMotion: Boolean,
    scrollState: ScrollState,
    viewportWidthProvider: () -> Float,
    insetPx: Float,
    edgeTransitionRangePx: Float,
    entryProgressProvider: () -> Float,
    entrySlidePx: Float
) {
    val density = LocalDensity.current
    val view = LocalView.current
    val hapticFeedback = LocalHapticFeedback.current
    val isVibrationEnabled = LocalVibrationEnabled.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isPressed) {
                QuickActionGrooveDefaults.PRESS_DOWN_DURATION_MS
            } else {
                QuickActionGrooveDefaults.PRESS_RELEASE_DURATION_MS
            },
            easing = FastOutSlowInEasing
        ),
        label = "quick_chip_press"
    )

    // Placed coordinates inside the scrollable Row (constant during horizontal scroll).
    var pillLeftInRowPx by remember { mutableFloatStateOf(0f) }
    var pillWidthPx by remember { mutableFloatStateOf(0f) }

    val currentColors by rememberUpdatedState(colors)
    val currentIsDark by rememberUpdatedState(isDark)
    val currentPressProgress by rememberUpdatedState(pressProgress)

    val pillShape = remember { RoundedCornerShape(percent = 50) }

    val darkOffsetX = with(density) { QuickActionGrooveDefaults.PillShadowOffsetX.toPx() }
    val darkOffsetY = with(density) { QuickActionGrooveDefaults.PillShadowOffsetY.toPx() }
    val darkBlur = with(density) { QuickActionGrooveDefaults.PillShadowBlur.toPx() }

    val lightOffsetX = with(density) { QuickActionGrooveDefaults.PillHighlightOffsetX.toPx() }
    val lightOffsetY = with(density) { QuickActionGrooveDefaults.PillHighlightOffsetY.toPx() }
    val lightBlur = with(density) { QuickActionGrooveDefaults.PillHighlightBlur.toPx() }

    val innerOffsetX = with(density) { QuickActionGrooveDefaults.PillPressedInnerOffsetX.toPx() }
    val innerOffsetY = with(density) { QuickActionGrooveDefaults.PillPressedInnerOffsetY.toPx() }
    val innerBlur = with(density) { QuickActionGrooveDefaults.PillPressedInnerBlur.toPx() }

    // Helper reading scrollState in draw/layer phase only (no recomposition per frame).
    val computeEdgeProgress: () -> Float = remember(scrollState, insetPx, edgeTransitionRangePx) {
        {
            val viewportW = viewportWidthProvider()
            val w = pillWidthPx
            if (viewportW <= 0f || w <= 0f || edgeTransitionRangePx <= 0f) {
                0f
            } else {
                val leftInViewport = pillLeftInRowPx - scrollState.value.toFloat()
                val rightInViewport = leftInViewport + w
                val leftClipped = (insetPx - leftInViewport).coerceAtLeast(0f)
                val rightClipped = (rightInViewport - (viewportW - insetPx)).coerceAtLeast(0f)
                (maxOf(leftClipped, rightClipped) / edgeTransitionRangePx).coerceIn(0f, 1f)
            }
        }
    }

    Box(
        modifier = Modifier
            .heightIn(min = QuickActionGrooveDefaults.PillMinHeight)
            .onGloballyPositioned { coords ->
                pillLeftInRowPx = coords.positionInParent().x
                pillWidthPx = coords.size.width.toFloat()
            }
            .graphicsLayer {
                val entry = entryProgressProvider().coerceIn(0f, 1f)
                val edge = computeEdgeProgress()
                val edgeScale = if (isReducedMotion) {
                    1f
                } else {
                    lerp(1f, QuickActionGrooveDefaults.EDGE_MIN_SCALE, edge)
                }
                val sinkScale = lerp(1f, QuickActionGrooveDefaults.PRESS_SCALE, currentPressProgress)
                val finalScale = edgeScale * sinkScale

                transformOrigin = TransformOrigin.Center
                scaleX = finalScale
                scaleY = finalScale
                alpha = lerp(1f, QuickActionGrooveDefaults.EDGE_MIN_ALPHA, edge) * entry
                translationX = if (isReducedMotion) 0f else (1f - entry) * entrySlidePx
            }
            .drawWithCache {
                val w = size.width
                val h = size.height
                val radius = h / 2f

                val pillRect = RectF(0f, 0f, w, h)
                val clipPath = AndroidPath().apply {
                    addRoundRect(pillRect, radius, radius, AndroidPath.Direction.CW)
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

                // Pressed inner shadow geometry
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

                onDrawBehind {
                    val c = currentColors
                    val dark = currentIsDark
                    val press = currentPressProgress.coerceIn(0f, 1f)
                    val edge = computeEdgeProgress()
                    val edgeShadowFactor = lerp(1f, QuickActionGrooveDefaults.EDGE_MIN_SHADOW, edge)
                    val outerFactor = edgeShadowFactor * (1f - press)

                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas

                        // 1. Raised pill dual soft outer shadows (top-left light source)
                        if (outerFactor > 0.01f) {
                            outerDarkPaint.color = c.pillOuterShadow.copy(
                                alpha = (if (dark) 0.9f else 0.78f) * outerFactor
                            ).toArgb()
                            nc.save()
                            nc.translate(darkOffsetX, darkOffsetY)
                            nc.drawRoundRect(pillRect, radius, radius, outerDarkPaint)
                            nc.restore()

                            outerLightPaint.color = c.pillOuterHighlight.copy(
                                alpha = (if (dark) 0.85f else 0.95f) * outerFactor
                            ).toArgb()
                            nc.save()
                            nc.translate(-lightOffsetX, -lightOffsetY)
                            nc.drawRoundRect(pillRect, radius, radius, outerLightPaint)
                            nc.restore()
                        }

                        // 2. Pill surface fill
                        fillPaint.color = c.pillFill.toArgb()
                        nc.drawRoundRect(pillRect, radius, radius, fillPaint)

                        // 3. Soft inner shadow fading in on press
                        if (press > 0.01f) {
                            nc.save()
                            nc.clipPath(clipPath)

                            innerShadowPaint.color = c.pillOuterShadow.copy(
                                alpha = (if (dark) 0.72f else 0.5f) * press
                            ).toArgb()
                            nc.drawRoundRect(innerTlRect, innerCornerRadius, innerCornerRadius, innerShadowPaint)

                            innerHighlightPaint.color = c.pillOuterHighlight.copy(
                                alpha = (if (dark) 0.45f else 0.7f) * press
                            ).toArgb()
                            nc.drawRoundRect(innerBrRect, innerCornerRadius, innerCornerRadius, innerHighlightPaint)

                            nc.restore()
                        }
                    }

                    // Very soft top-left specular hairline when raised; fades out as pill sinks.
                    if (outerFactor > 0.02f) {
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    c.pillOuterHighlight.copy(alpha = (if (dark) 0.35f else 0.8f) * outerFactor),
                                    Color.Transparent,
                                    c.pillOuterShadow.copy(alpha = (if (dark) 0.25f else 0.18f) * outerFactor)
                                ),
                                start = Offset(0f, 0f),
                                end = Offset(w, h)
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                            style = Stroke(width = 0.6.dp.toPx())
                        )
                    }
                }
            }
            .clip(pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    FiveLightHaptics.performLightTap(view, hapticFeedback, isVibrationEnabled)
                    item.onClick()
                }
            )
            .padding(
                horizontal = QuickActionGrooveDefaults.PillHorizontalPadding,
                vertical = QuickActionGrooveDefaults.PillVerticalPadding
            )
            .semantics(mergeDescendants = true) {
                contentDescription = item.label
                role = Role.Button
            }
            .testTag("quick_action_chip_${item.id}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = colors.icon,
                modifier = Modifier.size(QuickActionGrooveDefaults.PillIconSize)
            )
            Spacer(modifier = Modifier.width(QuickActionGrooveDefaults.PillIconLabelGap))
            Text(
                text = item.label,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = QuickActionGrooveDefaults.PillLabelSize,
                color = colors.text,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
