package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Centralized timing constants for the Home header update pill morph animation.
 * Uses pure [tween] with [FastOutSlowInEasing] (no spring/bounce) and does not affect
 * the Dua Library language button morph or any other animation.
 */
object UpdatePillAnimationTimings {
    // Appear (circle to pill)
    const val APPEAR_START_DELAY_MS = 600L
    const val APPEAR_WIDTH_DURATION_MS = 900
    const val APPEAR_ICON_DELAY_MS = 350L
    const val APPEAR_ICON_DURATION_MS = 450
    const val APPEAR_DOT_DURATION_MS = 250

    // Remove (pill to circle)
    const val REMOVE_HOLD_DELAY_MS = 900L
    const val REMOVE_CONTENT_DURATION_MS = 350
    const val REMOVE_WIDTH_DELAY_MS = 150L
    const val REMOVE_WIDTH_DURATION_MS = 800

    // Reduced-motion fallback
    const val REDUCED_MOTION_FADE_MS = 200
}

/**
 * Home header Settings gear that morphs leftward into a single continuous two-icon pill
 * (Update + Settings) when an app update is available, and morphs back into the gear circle
 * on the next launch after the update is installed.
 *
 * Reports a fixed 38dp x 38dp layout size to the parent header so the gear never moves and
 * the header title/row never shifts or flickers during morphing.
 */
@Composable
fun MorphingUpdateSettingsButton(
    targetVersionCode: Long,
    installedVersionCode: Long,
    animatedAppearVersionCode: Long,
    isHomeVisible: Boolean,
    onAppearAnimated: (Long) -> Unit,
    onRemovalFinished: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val density = LocalDensity.current

    val pillHeight = 38.dp
    val collapsedWidth = 38.dp
    val expandedWidth = 86.dp
    val seamFromRight = 43.dp
    val touchTargetSize = 48.dp
    val pillShape = RoundedCornerShape(19.dp)

    val pillHeightPx = with(density) { pillHeight.roundToPx() }
    val collapsedWidthPx = with(density) { collapsedWidth.roundToPx() }
    val expandedWidthPx = with(density) { expandedWidth.roundToPx() }
    val seamFromRightPx = with(density) { seamFromRight.roundToPx() }
    val touchTargetPx = with(density) { touchTargetSize.roundToPx() }

    val hasNewerTarget = targetVersionCode > installedVersionCode && installedVersionCode > 0L
    val isJustUpdatedRemoval = targetVersionCode > 0L && installedVersionCode >= targetVersionCode

    // Determine initial frame state synchronously before drawing to prevent any flicker/jump.
    val initialProgress = when {
        isJustUpdatedRemoval -> 1f
        hasNewerTarget && animatedAppearVersionCode == targetVersionCode -> 1f
        else -> 0f
    }

    val widthProgress = remember { Animatable(initialProgress) }
    val iconProgress = remember { Animatable(initialProgress) }
    val dotAlpha = remember { Animatable(initialProgress) }
    val reducedMotionFade = remember { Animatable(initialProgress) }
    var isLeaving by remember { mutableStateOf(isJustUpdatedRemoval) }

    LaunchedEffect(targetVersionCode, installedVersionCode, isHomeVisible, isReducedMotion) {
        when {
            isJustUpdatedRemoval -> {
                isLeaving = true
                // Ensure the full pill is drawn immediately before the hold begins.
                if (widthProgress.value < 0.99f) widthProgress.snapTo(1f)
                if (iconProgress.value < 0.99f) iconProgress.snapTo(1f)
                if (dotAlpha.value < 0.99f) dotAlpha.snapTo(1f)
                if (reducedMotionFade.value < 0.99f) reducedMotionFade.snapTo(1f)

                if (isHomeVisible) {
                    delay(UpdatePillAnimationTimings.REMOVE_HOLD_DELAY_MS)
                    if (isReducedMotion) {
                        reducedMotionFade.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = UpdatePillAnimationTimings.REDUCED_MOTION_FADE_MS,
                                easing = FastOutSlowInEasing
                            )
                        )
                        widthProgress.snapTo(0f)
                        iconProgress.snapTo(0f)
                        dotAlpha.snapTo(0f)
                        reducedMotionFade.snapTo(1f)
                    } else {
                        coroutineScope {
                            launch {
                                iconProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_CONTENT_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                            launch {
                                dotAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_CONTENT_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                            launch {
                                delay(UpdatePillAnimationTimings.REMOVE_WIDTH_DELAY_MS)
                                widthProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_WIDTH_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    }
                    onRemovalFinished()
                }
            }

            hasNewerTarget -> {
                isLeaving = false
                if (animatedAppearVersionCode == targetVersionCode) {
                    widthProgress.snapTo(1f)
                    iconProgress.snapTo(1f)
                    dotAlpha.snapTo(1f)
                    reducedMotionFade.snapTo(1f)
                } else if (isHomeVisible) {
                    delay(UpdatePillAnimationTimings.APPEAR_START_DELAY_MS)
                    if (isReducedMotion) {
                        reducedMotionFade.snapTo(0f)
                        widthProgress.snapTo(1f)
                        iconProgress.snapTo(1f)
                        dotAlpha.snapTo(1f)
                        reducedMotionFade.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = UpdatePillAnimationTimings.REDUCED_MOTION_FADE_MS,
                                easing = FastOutSlowInEasing
                            )
                        )
                    } else {
                        reducedMotionFade.snapTo(1f)
                        coroutineScope {
                            launch {
                                widthProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.APPEAR_WIDTH_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                            launch {
                                delay(UpdatePillAnimationTimings.APPEAR_ICON_DELAY_MS)
                                iconProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.APPEAR_ICON_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                                dotAlpha.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.APPEAR_DOT_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    }
                    onAppearAnimated(targetVersionCode)
                }
            }

            else -> {
                // No target (or release was withdrawn): smoothly reverse-morph if currently expanded.
                isLeaving = true
                if (widthProgress.value > 0.01f || iconProgress.value > 0.01f || dotAlpha.value > 0.01f) {
                    if (isReducedMotion) {
                        reducedMotionFade.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = UpdatePillAnimationTimings.REDUCED_MOTION_FADE_MS,
                                easing = FastOutSlowInEasing
                            )
                        )
                        widthProgress.snapTo(0f)
                        iconProgress.snapTo(0f)
                        dotAlpha.snapTo(0f)
                        reducedMotionFade.snapTo(1f)
                    } else {
                        coroutineScope {
                            launch {
                                iconProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_CONTENT_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                            launch {
                                dotAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_CONTENT_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                            launch {
                                delay(UpdatePillAnimationTimings.REMOVE_WIDTH_DELAY_MS)
                                widthProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = UpdatePillAnimationTimings.REMOVE_WIDTH_DURATION_MS,
                                        easing = FastOutSlowInEasing
                                    )
                                )
                            }
                        }
                    }
                } else {
                    widthProgress.snapTo(0f)
                    iconProgress.snapTo(0f)
                    dotAlpha.snapTo(0f)
                    reducedMotionFade.snapTo(1f)
                }
                isLeaving = false
            }
        }
    }

    val isUpdateTappable by remember(hasNewerTarget, isLeaving) {
        derivedStateOf {
            hasNewerTarget && !isLeaving && widthProgress.value > 0.5f && reducedMotionFade.value > 0.5f
        }
    }

    val updateInteractionSource = remember { MutableInteractionSource() }
    val settingsInteractionSource = remember { MutableInteractionSource() }

    val outlineColor = MaterialTheme.colorScheme.outline
    val gearTint = MaterialTheme.colorScheme.onSurfaceVariant
    val updateTint = if (isDark) Color(0xFFE6E4EC) else Color(0xFF2D2B35)
    val accentDotColor = if (isDark) Color(0xFFC2BCD6) else Color(0xFF494556)
    val accentDotRingColor = MaterialTheme.colorScheme.background

    val p = widthProgress.value.coerceIn(0f, 1f)
    val iconVisibility = if (isReducedMotion) {
        if (p > 0.5f) reducedMotionFade.value else 0f
    } else {
        iconProgress.value.coerceIn(0f, 1f)
    }
    val dotVisibility = if (isReducedMotion) {
        if (p > 0.5f) reducedMotionFade.value else 0f
    } else {
        dotAlpha.value.coerceIn(0f, 1f)
    }
    val iconScale = if (isReducedMotion) {
        1f
    } else {
        0.7f + (0.3f * iconVisibility)
    }

    val currentPillWidthPx = if (isReducedMotion) {
        if (p > 0.5f) expandedWidthPx else collapsedWidthPx
    } else {
        lerp(collapsedWidthPx, expandedWidthPx, p).coerceIn(collapsedWidthPx, expandedWidthPx)
    }
    val currentPillWidthDp = with(density) { currentPillWidthPx.toDp() }
    val updateZoneWidthDp = with(density) { (currentPillWidthPx - seamFromRightPx).coerceAtLeast(0).toDp() }

    Layout(
        modifier = modifier,
        content = {
            // Child 0: Continuous clipped pill visual with bounded ripple halves.
            Box(
                modifier = Modifier
                    .width(currentPillWidthDp)
                    .height(pillHeight)
                    .clip(pillShape)
                    .border(
                        width = 1.dp,
                        color = if (isReducedMotion && p > 0.5f) {
                            outlineColor.copy(alpha = reducedMotionFade.value)
                        } else {
                            outlineColor
                        },
                        shape = pillShape
                    )
            ) {
                // Reduced-motion fallback: keep the stationary right-side circle outline fully crisp.
                if (isReducedMotion && p > 0.5f && reducedMotionFade.value < 0.99f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(collapsedWidth)
                            .border(1.dp, outlineColor, CircleShape)
                    )
                }

                // Update ripple zone (left half, clipped to pill shape)
                if (updateZoneWidthDp > 0.dp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .width(updateZoneWidthDp)
                            .fillMaxHeight()
                            .indication(
                                interactionSource = updateInteractionSource,
                                indication = ripple(bounded = true)
                            )
                    )
                }

                // Settings ripple zone (right half when expanded, full circle when collapsed)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(if (currentPillWidthPx > collapsedWidthPx + 2) seamFromRight else collapsedWidth)
                        .fillMaxHeight()
                        .indication(
                            interactionSource = settingsInteractionSource,
                            indication = ripple(bounded = true)
                        )
                )

                // Hairline divider separating Update & Settings inside the joined pill
                if (iconVisibility > 0.01f && currentPillWidthPx > collapsedWidthPx + 8) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = -seamFromRight)
                            .width(1.dp)
                            .height(16.dp)
                            .graphicsLayer { alpha = iconVisibility * 0.65f }
                            .background(outlineColor)
                    )
                }

                // Update icon + accent dot (left side, anchored relative to right so it rides the expansion cleanly)
                if (iconVisibility > 0.01f || dotVisibility > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = -seamFromRight)
                            .width(43.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.size(22.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconVisibility > 0.01f) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    tint = updateTint,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            alpha = iconVisibility
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }
                            if (dotVisibility > 0.01f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 1.dp, y = (-1).dp)
                                        .size(7.dp)
                                        .graphicsLayer {
                                            alpha = dotVisibility
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                        .clip(CircleShape)
                                        .background(accentDotRingColor)
                                        .padding(1.dp)
                                        .clip(CircleShape)
                                        .background(accentDotColor)
                                )
                            }
                        }
                    }
                }

                // Stationary Settings gear icon (always centered in the right 38dp circle)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(collapsedWidth),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        tint = gearTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Child 1: Settings 48dp x 48dp touch target (always active, never moves)
            Box(
                modifier = Modifier
                    .size(touchTargetSize)
                    .semantics { contentDescription = "Settings" }
                    .testTag("header_search_btn")
                    .clickable(
                        interactionSource = settingsInteractionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onOpenSettings
                    )
            )

            // Child 2: Update 48dp x 48dp touch target (only tappable when pill is settled and not leaving)
            Box(
                modifier = Modifier
                    .size(touchTargetSize)
                    .then(
                        if (isUpdateTappable) {
                            Modifier
                                .semantics { contentDescription = "Update available" }
                                .testTag("header_update_btn")
                                .clickable(
                                    interactionSource = updateInteractionSource,
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onOpenUpdate
                                )
                        } else {
                            Modifier
                        }
                    )
            )
        }
    ) { measurables, _ ->
        val pillPlaceable = measurables[0].measure(
            Constraints.fixed(currentPillWidthPx, pillHeightPx)
        )
        val settingsTouchPlaceable = measurables[1].measure(
            Constraints.fixed(touchTargetPx, touchTargetPx)
        )
        val updateTouchPlaceable = measurables[2].measure(
            Constraints.fixed(touchTargetPx, touchTargetPx)
        )

        // Report fixed 96dp x 48dp layout bounds so both 48dp touch targets stay strictly inside
        // hit-testable bounds while the pill stays anchored to the right edge with zero shift.
        val containerWidthPx = touchTargetPx * 2
        val containerHeightPx = touchTargetPx
        val pillTopY = (containerHeightPx - pillHeightPx) / 2

        layout(containerWidthPx, containerHeightPx) {
            // Pill expands strictly to the left from the fixed right edge.
            pillPlaceable.placeRelative(
                x = containerWidthPx - currentPillWidthPx,
                y = pillTopY
            )
            // Settings 48dp x 48dp touch target occupies the right half [48dp, 96dp].
            settingsTouchPlaceable.placeRelative(
                x = touchTargetPx,
                y = 0
            )
            // Update 48dp x 48dp touch target occupies the left half [0dp, 48dp].
            updateTouchPlaceable.placeRelative(
                x = 0,
                y = 0
            )
        }
    }
}
