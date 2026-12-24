package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AdhkarSession
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.adhkarAccentDarkTint
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticPrimaryAccentDark
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
data class AdhkarLightPalette(
    val accent: Color,
    val accentContainer: Color,
    val accentGlow: Color,
    val accentButtonBg: Color,
    val accentButtonContent: Color,
    val isDark: Boolean
)

/**
 * Unified Daily Adhkar palette shared identically by Morning and Evening:
 * - Dark mode: soft lavender (#A29BB8) for glow and highlights, #494556 for button fills.
 * - Light mode: #494556 for highlights, glow, and fills for readable contrast.
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun rememberAdhkarPalette(
    session: AdhkarSession = AdhkarSession.MORNING
): AdhkarLightPalette {
    val isDark = isAppInDarkTheme()
    val eveningDarkFill = Color.semanticPrimaryAccentDark // #494556
    val softLavender = Color.adhkarAccentDarkTint // #A29BB8

    return if (isDark) {
        AdhkarLightPalette(
            accent = softLavender,
            accentContainer = softLavender.copy(alpha = 0.22f),
            accentGlow = softLavender,
            accentButtonBg = eveningDarkFill,
            accentButtonContent = Color.White,
            isDark = true
        )
    } else {
        AdhkarLightPalette(
            accent = eveningDarkFill,
            accentContainer = eveningDarkFill.copy(alpha = 0.12f),
            accentGlow = eveningDarkFill,
            accentButtonBg = eveningDarkFill,
            accentButtonContent = Color.White,
            isDark = false
        )
    }
}

@Immutable
data class AdhkarLightNode(
    val id: String,
    val title: String,
    val isCompleted: Boolean,
    val isCurrent: Boolean,
    val progress: Float
)

/**
 * Circular ring of small lights representing each adhkar in the selected session.
 * Features:
 * - Clearly visible unlit ring track in both sessions and both themes.
 * - One-shot opening stagger (< 500ms).
 * - One-shot traveling light arc along the track for newly completed items.
 * - One-shot gentle completion "breath" (scale + glow) when the final light turns on.
 */
@Composable
fun AdhkarLightRing(
    nodes: List<AdhkarLightNode>,
    centerPrimaryText: String,
    centerSecondaryText: String,
    session: AdhkarSession = AdhkarSession.MORNING,
    modifier: Modifier = Modifier,
    ringSize: Dp = 288.dp,
    interactive: Boolean = true,
    centerSecondaryIsAccent: Boolean = false,
    travelFromIndices: List<Int> = emptyList(),
    travelEventKey: Int = 0,
    playCompletionBreath: Boolean = false,
    onTravelFinished: () -> Unit = {},
    onBreathFinished: () -> Unit = {},
    onLightClick: (Int) -> Unit = {}
) {
    val palette = rememberAdhkarPalette(session)
    val isReducedMotion = rememberIsReducedMotion()
    val completedCount = nodes.count { it.isCompleted }
    val completionFraction = if (nodes.isNotEmpty()) completedCount.toFloat() / nodes.size else 0f

    val latestOnTravelFinished by rememberUpdatedState(onTravelFinished)
    val latestOnBreathFinished by rememberUpdatedState(onBreathFinished)

    val animatedCompletion by animateFloatAsState(
        targetValue = completionFraction,
        animationSpec = if (isReducedMotion) snap() else tween(420, easing = FastOutSlowInEasing),
        label = "adhkar_ring_completion"
    )

    // One-shot staggered entrance (< 500ms total).
    val entranceProgress = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (isReducedMotion) {
            entranceProgress.snapTo(1f)
        } else {
            entranceProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 450, easing = LinearEasing)
            )
        }
    }

    // One-shot traveling light arc driver (0f..totalTimeline).
    val travelClock = remember { Animatable(0f) }
    val activeTravelIndices = remember(travelEventKey) { travelFromIndices }
    val arcDuration = 0.44f
    val arcStagger = 0.14f
    val travelTotalSpan = if (activeTravelIndices.isNotEmpty()) {
        arcDuration + (activeTravelIndices.size - 1) * arcStagger
    } else {
        0f
    }

    // One-shot completion breath driver.
    val breathScale = remember { Animatable(1f) }
    val breathGlow = remember { Animatable(0f) }

    LaunchedEffect(travelEventKey, playCompletionBreath) {
        val hasTravel = travelEventKey > 0 && activeTravelIndices.isNotEmpty()
        if (hasTravel) {
            if (isReducedMotion) {
                travelClock.snapTo(0f)
                latestOnTravelFinished()
            } else {
                // Brief settle after screen transition so the arc is clearly seen.
                delay(140L)
                travelClock.snapTo(0f)
                val durationMs = (travelTotalSpan * 1000f).roundToInt().coerceIn(420, 1250)
                travelClock.animateTo(
                    targetValue = travelTotalSpan,
                    animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                )
                travelClock.snapTo(0f)
                latestOnTravelFinished()
            }
        } else if (travelEventKey > 0) {
            latestOnTravelFinished()
        }

        if (playCompletionBreath) {
            if (isReducedMotion) {
                // Simple gentle glow fade only, no scale motion.
                breathGlow.snapTo(0f)
                breathGlow.animateTo(0.65f, tween(220, easing = FastOutSlowInEasing))
                breathGlow.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
                latestOnBreathFinished()
            } else {
                // Single calm breath (scale + glow), then rests.
                breathScale.snapTo(1f)
                breathGlow.snapTo(0f)
                breathGlow.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
                breathScale.animateTo(1.045f, tween(260, easing = FastOutSlowInEasing))
                breathScale.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
                breathGlow.animateTo(0f, tween(460, easing = FastOutSlowInEasing))
                latestOnBreathFinished()
            }
        }
    }

    // Clearly visible unlit track & dots in both sessions and both themes.
    val unlitTrackColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.24f)
    } else {
        Color.Black.copy(alpha = 0.16f)
    }
    val unlitDotColor = if (palette.isDark) {
        Color.White.copy(alpha = 0.46f)
    } else {
        Color.Black.copy(alpha = 0.30f)
    }

    val density = LocalDensity.current
    val touchSizeDp = 48.dp
    val touchSizePx = with(density) { touchSizeDp.toPx() }
    val innerTextMaxWidth = ringSize * 0.66f

    BoxWithConstraints(
        modifier = modifier
            .size(ringSize)
            .graphicsLayer {
                val s = breathScale.value
                scaleX = s
                scaleY = s
            }
            .testTag("adhkar_light_ring"),
        contentAlignment = Alignment.Center
    ) {
        val diameterPx = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val centerPx = diameterPx / 2f
        val orbitRadiusPx = diameterPx * 0.42f
        val count = nodes.size.coerceAtLeast(1)
        val segmentSweep = 360f / count

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val orbitRadius = size.minDimension * 0.42f
            val arcTopLeft = Offset(center.x - orbitRadius, center.y - orbitRadius)
            val arcSize = Size(orbitRadius * 2f, orbitRadius * 2f)

            val ent = entranceProgress.value
            val breathG = breathGlow.value

            // Soft center ambient wash that deepens as lights complete + brief completion breath.
            val ambientAlpha = 0.06f + 0.16f * animatedCompletion + 0.18f * breathG
            if (ambientAlpha > 0.065f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.accentGlow.copy(alpha = ambientAlpha.coerceAtMost(0.45f)),
                            Color.Transparent
                        ),
                        center = center,
                        radius = orbitRadius * (1.18f + 0.10f * breathG)
                    ),
                    radius = orbitRadius * (1.18f + 0.10f * breathG),
                    center = center
                )
            }

            // Clearly visible unlit guide ring in both sessions and both themes.
            drawCircle(
                color = unlitTrackColor,
                radius = orbitRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Full lit ring halo when entire session is complete.
            if (animatedCompletion >= 0.999f) {
                val ringAlpha = (if (palette.isDark) 0.44f else 0.34f) + 0.30f * breathG
                drawCircle(
                    color = palette.accentGlow.copy(alpha = ringAlpha.coerceAtMost(0.82f)),
                    radius = orbitRadius,
                    center = center,
                    style = Stroke(width = (1.75f + 1.0f * breathG).dp.toPx())
                )
            }

            // Traveling thin light arc(s) along the ring for newly completed items.
            val clock = travelClock.value
            if (clock > 0f && activeTravelIndices.isNotEmpty()) {
                activeTravelIndices.forEachIndexed { order, fromIdx ->
                    val safeIdx = ((fromIdx % count) + count) % count
                    val localRaw = (clock - order * arcStagger) / arcDuration
                    if (localRaw > 0f && localRaw < 1f) {
                        val p = FastOutSlowInEasing.transform(localRaw)
                        val startAngleBase = -90f + segmentSweep * safeIdx
                        val tail = (p - 0.60f).coerceAtLeast(0f)
                        val sweep = (p - tail) * segmentSweep
                        val startAngle = startAngleBase + tail * segmentSweep
                        val fade = if (localRaw > 0.78f) {
                            ((1f - localRaw) / 0.22f).coerceIn(0f, 1f)
                        } else {
                            1f
                        }

                        if (sweep > 0.5f) {
                            drawArc(
                                color = palette.accentGlow.copy(alpha = 0.42f * fade),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = palette.accent.copy(alpha = 0.95f * fade),
                                startAngle = startAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        val headAngleRad = (startAngleBase + p * segmentSweep) * (PI / 180.0)
                        val headCenter = Offset(
                            center.x + (orbitRadius * cos(headAngleRad)).toFloat(),
                            center.y + (orbitRadius * sin(headAngleRad)).toFloat()
                        )
                        drawCircle(
                            color = palette.accentGlow.copy(alpha = 0.55f * fade),
                            radius = 7.dp.toPx(),
                            center = headCenter
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.90f * fade),
                            radius = 2.2.dp.toPx(),
                            center = headCenter
                        )
                    }
                }
            }

            // Draw each light node with one-shot staggered entrance alpha.
            nodes.forEachIndexed { index, node ->
                val nodeAlpha = if (count <= 1) {
                    ent
                } else {
                    val start = (index.toFloat() / count) * 0.58f
                    ((ent - start) / 0.42f).coerceIn(0f, 1f)
                }

                val angleRad = (-90.0 + segmentSweep * index) * (PI / 180.0)
                val x = center.x + (orbitRadius * cos(angleRad)).toFloat()
                val y = center.y + (orbitRadius * sin(angleRad)).toFloat()
                val nodeCenter = Offset(x, y)

                val glowRadius = when {
                    node.isCompleted -> (21f + 6f * breathG).dp.toPx()
                    node.progress > 0f -> 15.dp.toPx()
                    node.isCurrent -> 13.dp.toPx()
                    else -> 0f
                }

                if (glowRadius > 0f && nodeAlpha > 0.01f) {
                    val baseGlowAlpha = when {
                        node.isCompleted -> (if (palette.isDark) 0.52f else 0.36f) + 0.20f * breathG
                        node.progress > 0f -> if (palette.isDark) 0.32f else 0.24f
                        else -> if (palette.isDark) 0.22f else 0.16f
                    }
                    val glowAlpha = (baseGlowAlpha * nodeAlpha).coerceAtMost(0.85f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.accentGlow.copy(alpha = glowAlpha),
                                palette.accentGlow.copy(alpha = glowAlpha * 0.30f),
                                Color.Transparent
                            ),
                            center = nodeCenter,
                            radius = glowRadius
                        ),
                        radius = glowRadius,
                        center = nodeCenter
                    )
                }

                // Current / next unfinished delicate outer ring
                if (node.isCurrent && !node.isCompleted && nodeAlpha > 0.01f) {
                    drawCircle(
                        color = palette.accent.copy(alpha = 0.78f * nodeAlpha),
                        radius = 9.5.dp.toPx(),
                        center = nodeCenter,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                val coreRadius = when {
                    node.isCompleted -> 5.75.dp.toPx()
                    node.progress > 0f -> 5.dp.toPx()
                    node.isCurrent -> 4.5.dp.toPx()
                    else -> 4.dp.toPx()
                }
                val coreColor = when {
                    node.isCompleted -> palette.accentGlow.copy(alpha = nodeAlpha)
                    node.progress > 0f -> palette.accentGlow.copy(
                        alpha = (0.58f + 0.32f * node.progress) * nodeAlpha
                    )
                    node.isCurrent -> palette.accent.copy(alpha = 0.72f * nodeAlpha)
                    else -> unlitDotColor.copy(alpha = unlitDotColor.alpha * nodeAlpha)
                }

                if (nodeAlpha > 0.01f) {
                    drawCircle(
                        color = coreColor,
                        radius = coreRadius,
                        center = nodeCenter
                    )

                    // Soft inner highlight on lit lights
                    if (node.isCompleted) {
                        drawCircle(
                            color = Color.White.copy(
                                alpha = (if (palette.isDark) 0.72f else 0.62f) * nodeAlpha
                            ),
                            radius = 2.dp.toPx(),
                            center = nodeCenter
                        )
                    }
                }
            }
        }

        // Accessible 48dp touch targets positioned on top of each light node.
        if (interactive) {
            nodes.forEachIndexed { index, node ->
                val angleRad = (-90.0 + segmentSweep * index) * (PI / 180.0)
                val x = centerPx + (orbitRadiusPx * cos(angleRad)).toFloat() - touchSizePx / 2f
                val y = centerPx + (orbitRadiusPx * sin(angleRad)).toFloat() - touchSizePx / 2f
                val statusLabel = if (node.isCompleted) "completed" else "not completed"

                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset { IntOffset(x.roundToInt(), y.roundToInt()) }
                        .size(touchSizeDp)
                        .clip(CircleShape)
                        .clickable(
                            role = Role.Button,
                            onClick = { onLightClick(index) }
                        )
                        .semantics {
                            contentDescription = "${node.title}, $statusLabel"
                        }
                        .testTag("adhkar_light_$index")
                )
            }
        }

        // Centered progress readout + next unfinished adhkar title (max 2 lines) or "Completed".
        Column(
            modifier = Modifier.widthIn(max = innerTextMaxWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = centerPrimaryText,
                fontFamily = SerifHeaderFont,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Normal,
                color = Color.semanticPrimaryText,
                textAlign = TextAlign.Center
            )
            if (centerSecondaryText.isNotEmpty()) {
                AnimatedContent(
                    targetState = centerSecondaryText to centerSecondaryIsAccent,
                    transitionSpec = {
                        if (isReducedMotion) {
                            fadeIn(snap()) togetherWith fadeOut(snap())
                        } else {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                        }
                    },
                    label = "adhkar_ring_center_subtitle"
                ) { (text, isAccent) ->
                    Text(
                        text = text,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isAccent) palette.accent else Color.semanticSecondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = innerTextMaxWidth)
                    )
                }
            }
        }
    }
}
