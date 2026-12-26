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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
    val GrooveMinHeight = 56.dp
    val GrooveInnerPadding = 8.dp
    val GrooveVerticalContentPadding = 4.dp // + 4.dp touch-target buffer = 8.dp visual space
    val PillTouchTargetMinHeight = 48.dp
    val PillMinHeight = 40.dp
    val PillGap = 8.dp
    val PillHorizontalPadding = 14.dp
    val PillVerticalPadding = 8.dp
    val PillIconSize = 16.dp
    val PillIconLabelGap = 8.dp
    val PillLabelSize = 13.sp

    // Edge fade
    val EdgeFadeWidth = 20.dp

    // Groove inner shadow (single top-left light source, ~25% smaller)
    val GrooveShadowOffsetX = 1.5.dp
    val GrooveShadowOffsetY = 1.9.dp
    val GrooveShadowBlur = 3.75.dp

    // Pill outer dual shadows (single top-left light source, ~25% smaller)
    val PillShadowOffsetX = 1.9.dp
    val PillShadowOffsetY = 2.25.dp
    val PillShadowBlur = 3.4.dp
    val PillHighlightOffsetX = 1.5.dp
    val PillHighlightOffsetY = 1.5.dp
    val PillHighlightBlur = 3.dp

    // Pill pressed inner shadow (~25% smaller)
    val PillPressedInnerOffsetX = 1.1.dp
    val PillPressedInnerOffsetY = 1.5.dp
    val PillPressedInnerBlur = 2.6.dp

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
    listState: LazyListState,
    isHomeVisible: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = Color.semanticQuickChipGroove
    val isDark = isAppInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val density = LocalDensity.current

    val grooveShape = remember { RoundedCornerShape(percent = 50) }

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
                        try {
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
                        } finally {
                            animatable.snapTo(1f)
                        }
                    }
                }
            }
        }
    }

    // Consume only leftover horizontal scroll delta & fling velocity so the Home HorizontalPager
    // stays still when dragging past the first or last chip, without interfering with LazyRow.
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

    val edgeFadeWidthPx = with(density) { QuickActionGrooveDefaults.EdgeFadeWidth.toPx() }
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
            .nestedScroll(horizontalLockConnection)
            .testTag("home_quick_action_groove"),
        contentAlignment = Alignment.CenterStart
    ) {
        // Layer 1 (middle): Standard LazyRow drag & fling inside the fixed groove.
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                horizontal = QuickActionGrooveDefaults.GrooveInnerPadding,
                vertical = QuickActionGrooveDefaults.GrooveVerticalContentPadding
            ),
            horizontalArrangement = Arrangement.spacedBy(QuickActionGrooveDefaults.PillGap),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(
                items = items,
                key = { _, item -> item.id }
            ) { index, item ->
                val entryAnim = entryProgresses.getOrNull(index)
                QuickActionGroovePill(
                    item = item,
                    colors = colors,
                    isDark = isDark,
                    isReducedMotion = isReducedMotion,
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

                    // Dark-mode-only soft 6dp inner glow along the bottom-right edge (#101013).
                    val darkGlowBlurPx = 6.dp.toPx()
                    val darkGlowStrokeWidth = darkGlowBlurPx * 2f +
                        maxOf(abs(grooveShadowDx), abs(grooveShadowDy)) * 2f + 16f
                    val darkGlowHalf = darkGlowStrokeWidth / 2f
                    val darkGlowExtra = darkGlowBlurPx * 2f + 8f
                    val darkGlowBrRect = RectF(
                        -darkGlowHalf - grooveShadowDx - darkGlowExtra,
                        -darkGlowHalf - grooveShadowDy - darkGlowExtra,
                        w + darkGlowHalf - grooveShadowDx,
                        h + darkGlowHalf - grooveShadowDy
                    )
                    val darkGlowCornerRadius = radius + darkGlowHalf
                    val darkGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        this.strokeWidth = darkGlowStrokeWidth
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            maskFilter = BlurMaskFilter(darkGlowBlurPx, BlurMaskFilter.Blur.NORMAL)
                        }
                    }

                    onDrawBehind {
                        val c = currentColors
                        val dark = currentIsDark

                        // Soft edge fades (~20dp), drawn only when more content exists on that side.
                        if (listState.canScrollBackward) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        c.grooveFill,
                                        c.grooveFill.copy(alpha = 0f)
                                    ),
                                    startX = 0f,
                                    endX = edgeFadeWidthPx
                                ),
                                topLeft = Offset.Zero,
                                size = androidx.compose.ui.geometry.Size(edgeFadeWidthPx, h)
                            )
                        }

                        if (listState.canScrollForward) {
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        c.grooveFill.copy(alpha = 0f),
                                        c.grooveFill
                                    ),
                                    startX = w - edgeFadeWidthPx,
                                    endX = w
                                ),
                                topLeft = Offset(w - edgeFadeWidthPx, 0f),
                                size = androidx.compose.ui.geometry.Size(edgeFadeWidthPx, h)
                            )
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

                                if (dark) {
                                    darkGlowPaint.color = c.grooveBottomRightGlow.copy(alpha = 0.75f).toArgb()
                                    nc.drawRoundRect(darkGlowBrRect, darkGlowCornerRadius, darkGlowCornerRadius, darkGlowPaint)
                                } else {
                                    highlightPaint.color = c.grooveInnerHighlight.copy(
                                        alpha = 0.55f
                                    ).toArgb()
                                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                                }
                            } else {
                                // Subtle non-BlurMaskFilter fallback for API 26-27
                                shadowPaint.color = c.grooveInnerShadow.copy(alpha = 0.35f).toArgb()
                                nc.drawRoundRect(tlRect, ringCornerRadius, ringCornerRadius, shadowPaint)
                                if (dark) {
                                    darkGlowPaint.color = c.grooveBottomRightGlow.copy(alpha = 0.30f).toArgb()
                                    nc.drawRoundRect(darkGlowBrRect, darkGlowCornerRadius, darkGlowCornerRadius, darkGlowPaint)
                                } else {
                                    highlightPaint.color = c.grooveInnerHighlight.copy(alpha = 0.40f).toArgb()
                                    nc.drawRoundRect(brRect, ringCornerRadius, ringCornerRadius, highlightPaint)
                                }
                            }

                            nc.restore()
                        }

                        // Drawn above pills and edge fade so pills slide under it and fades never erase it.
                        if (dark) {
                            val darkRimWidthPx = 1.dp.toPx()
                            val inset = darkRimWidthPx / 2f
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(c.grooveRimTop, c.grooveRimBottom),
                                    start = Offset(0f, 0f),
                                    end = Offset(w, h)
                                ),
                                topLeft = Offset(inset, inset),
                                size = androidx.compose.ui.geometry.Size(
                                    (w - darkRimWidthPx).coerceAtLeast(0f),
                                    (h - darkRimWidthPx).coerceAtLeast(0f)
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    (radius - inset).coerceAtLeast(0f),
                                    (radius - inset).coerceAtLeast(0f)
                                ),
                                style = Stroke(width = darkRimWidthPx)
                            )
                        } else {
                            // Light mode: unchanged.
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        c.grooveInnerShadow.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        c.grooveInnerHighlight.copy(alpha = 0.85f)
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(w, h)
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                                style = Stroke(width = rimWidthPx)
                            )
                        }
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

    // Outer 48dp touch-target container (adds 4dp transparent space above/below the 40dp visual pill
    // so total visual clearance inside the 56dp groove is 8dp and outer shadows never clip).
    Box(
        modifier = Modifier
            .heightIn(min = QuickActionGrooveDefaults.PillTouchTargetMinHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    FiveLightHaptics.performLightTap(view, hapticFeedback, isVibrationEnabled)
                    item.onClick()
                }
            )
            .padding(vertical = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = item.label
                role = Role.Button
            }
            .testTag("quick_action_chip_${item.id}"),
        contentAlignment = Alignment.Center
    ) {
    Box(
        modifier = Modifier
            .heightIn(min = QuickActionGrooveDefaults.PillMinHeight)
            // Keep alpha = 1f on this outer layer so Compose never allocates a tight rectangular
            // offscreen buffer that clips the blurred outer shadows or causes popping.
            .graphicsLayer {
                val entry = entryProgressProvider().coerceIn(0f, 1f)
                val sinkScale = lerp(1f, QuickActionGrooveDefaults.PRESS_SCALE, currentPressProgress)

                transformOrigin = TransformOrigin.Center
                scaleX = sinkScale
                scaleY = sinkScale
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
                    val entry = entryProgressProvider().coerceIn(0f, 1f)
                    val outerFactor = (1f - press) * entry

                    drawIntoCanvas { canvas ->
                        val nc = canvas.nativeCanvas

                        // 1. Raised pill dual soft outer shadows (constant across scroll; softens on press)
                        if (outerFactor > 0.005f) {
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
                        if (entry > 0.001f) {
                            fillPaint.color = c.pillFill.copy(alpha = c.pillFill.alpha * entry).toArgb()
                            nc.drawRoundRect(pillRect, radius, radius, fillPaint)
                        }

                        // 3. Soft inner shadow fading in on press
                        if (press > 0.005f && entry > 0.001f) {
                            nc.save()
                            nc.clipPath(clipPath)

                            innerShadowPaint.color = c.pillOuterShadow.copy(
                                alpha = (if (dark) 0.72f else 0.5f) * press * entry
                            ).toArgb()
                            nc.drawRoundRect(innerTlRect, innerCornerRadius, innerCornerRadius, innerShadowPaint)

                            innerHighlightPaint.color = c.pillOuterHighlight.copy(
                                alpha = (if (dark) 0.45f else 0.7f) * press * entry
                            ).toArgb()
                            nc.drawRoundRect(innerBrRect, innerCornerRadius, innerCornerRadius, innerHighlightPaint)

                            nc.restore()
                        }
                    }

                    // Specular rim when raised; fades out as pill sinks.
                    // Dark mode: faint 1dp #2C2C32 highlight along the rounded top edge only.
                    // Light mode: unchanged.
                    if (outerFactor > 0.005f) {
                        if (dark) {
                            val topStrokeWidth = 1.dp.toPx()
                            val inset = topStrokeWidth / 2f
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        c.pillTopEdgeHighlight.copy(alpha = 0.85f * outerFactor),
                                        c.pillTopEdgeHighlight.copy(alpha = 0.25f * outerFactor),
                                        Color.Transparent
                                    ),
                                    startY = 0f,
                                    endY = h * 0.55f
                                ),
                                topLeft = Offset(inset, inset),
                                size = androidx.compose.ui.geometry.Size(
                                    (w - topStrokeWidth).coerceAtLeast(0f),
                                    (h - topStrokeWidth).coerceAtLeast(0f)
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                                    (radius - inset).coerceAtLeast(0f),
                                    (radius - inset).coerceAtLeast(0f)
                                ),
                                style = Stroke(width = topStrokeWidth)
                            )
                        } else {
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        c.pillOuterHighlight.copy(alpha = 0.8f * outerFactor),
                                        Color.Transparent,
                                        c.pillOuterShadow.copy(alpha = 0.18f * outerFactor)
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
            }
            .clip(pillShape)
            .padding(
                horizontal = QuickActionGrooveDefaults.PillHorizontalPadding,
                vertical = QuickActionGrooveDefaults.PillVerticalPadding
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.graphicsLayer {
                alpha = entryProgressProvider().coerceIn(0f, 1f)
            },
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
}
