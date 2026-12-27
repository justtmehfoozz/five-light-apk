package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.ui.theme.SpaceGrotesk
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/**
 * State describing a prayer card long-press menu anchored to the pressed card in root coordinates.
 */
data class PrayerCardMenuState(
    val prayerName: PrayerName,
    val displayName: String,
    val currentStatus: PrayerStatus,
    val anchorRectInRoot: Rect,
    val onSelectStatus: (PrayerStatus) -> Unit
)

/**
 * Morphing glass context menu for Daily Prayer cards.
 * Matches the exact morph animation (`spring(dampingRatio = 0.75f, stiffness = 400f)`),
 * `RoundedCornerShape(24.dp)` circle-to-card geometry, fade curve, scrim dismiss, BackHandler,
 * and `fiveLightDockGlass` live blur style used by the Dua Library header `MorphLanguageMenu`.
 *
 * Opens from the pressed card's anchor rectangle and clamps cleanly inside screen/inset bounds.
 */
@Composable
fun BoxScope.PrayerStatusMorphMenuOverlay(
    menuState: PrayerCardMenuState?,
    overlayTopLeftInRoot: () -> Offset,
    hazeState: HazeState,
    isDark: Boolean,
    isReducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    // Keep the last active state alive while closing so the reverse morph plays smoothly.
    var displayedState by remember { mutableStateOf(menuState) }
    LaunchedEffect(menuState) {
        if (menuState != null) {
            displayedState = menuState
        }
    }

    val open = menuState != null
    val p by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = if (isReducedMotion) {
            tween(durationMillis = 150)
        } else {
            spring(dampingRatio = 0.75f, stiffness = 400f)
        },
        label = "prayer_status_morph"
    )

    val activeState = displayedState
    val showOverlay = open || (p > 0.01f && activeState != null)
    if (!showOverlay || activeState == null) {
        return
    }

    val density = LocalDensity.current
    val buttonDp = 48.dp
    val menuWidthDp = 216.dp
    val buttonPx = with(density) { buttonDp.roundToPx() }
    val menuWidthPx = with(density) { menuWidthDp.roundToPx() }
    val marginPx = with(density) { 16.dp.roundToPx() }
    val topInsetPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx()
    }
    val bottomInsetPx = with(density) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx()
    }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    var containerHeightPx by remember { mutableIntStateOf(0) }
    var measuredMenuHeightPx by remember { mutableIntStateOf(with(density) { 172.dp.roundToPx() }) }

    val shape = remember { RoundedCornerShape(24.dp) }
    val cardInteractionSource = remember { MutableInteractionSource() }

    BackHandler(enabled = open) { onDismiss() }

    // Container size probe + dismiss scrim
    Box(
        Modifier
            .matchParentSize()
            .onSizeChanged {
                containerWidthPx = it.width
                containerHeightPx = it.height
            }
            .then(
                if (open) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures { onDismiss() }
                    }
                } else {
                    Modifier
                }
            )
    )

    val rootOffset = overlayTopLeftInRoot()
    val localAnchor = activeState.anchorRectInRoot.translate(-rootOffset.x, -rootOffset.y)

    // Origin circle centered on the pressed card (clamped to screen margins).
    val safeMinX = marginPx
    val safeMaxX = if (containerWidthPx > 0) {
        (containerWidthPx - marginPx).coerceAtLeast(safeMinX + menuWidthPx)
    } else {
        safeMinX + menuWidthPx
    }
    val safeMinY = topInsetPx + marginPx
    val safeMaxY = if (containerHeightPx > 0) {
        (containerHeightPx - bottomInsetPx - marginPx).coerceAtLeast(safeMinY + buttonPx)
    } else {
        Constraints.Infinity
    }

    val maxMenuHeightPx = if (safeMaxY != Constraints.Infinity) {
        (safeMaxY - safeMinY).coerceAtLeast(buttonPx)
    } else {
        Constraints.Infinity
    }

    // Target top-left of the expanded card: aligned near pressed card center, strictly on screen.
    val effectiveMenuHeightPx = measuredMenuHeightPx.coerceAtMost(
        if (maxMenuHeightPx != Constraints.Infinity) maxMenuHeightPx else measuredMenuHeightPx
    )
    val anchorCenterX = localAnchor.center.x.roundToInt()
    val anchorCenterY = localAnchor.center.y.roundToInt()

    val expandedLeftPx = (anchorCenterX - menuWidthPx / 2).coerceIn(
        safeMinX,
        (safeMaxX - menuWidthPx).coerceAtLeast(safeMinX)
    )
    val expandedTopPx = if (safeMaxY != Constraints.Infinity) {
        (anchorCenterY - effectiveMenuHeightPx / 2).coerceIn(
            safeMinY,
            (safeMaxY - effectiveMenuHeightPx).coerceAtLeast(safeMinY)
        )
    } else {
        (anchorCenterY - effectiveMenuHeightPx / 2).coerceAtLeast(safeMinY)
    }

    val originLeftPx = (anchorCenterX - buttonPx / 2).coerceIn(
        safeMinX,
        (safeMaxX - buttonPx).coerceAtLeast(safeMinX)
    )
    val originTopPx = if (safeMaxY != Constraints.Infinity) {
        (anchorCenterY - buttonPx / 2).coerceIn(
            safeMinY,
            (safeMaxY - buttonPx).coerceAtLeast(safeMinY)
        )
    } else {
        (anchorCenterY - buttonPx / 2).coerceAtLeast(safeMinY)
    }

    val currentLeftPx = if (isReducedMotion) expandedLeftPx else lerp(originLeftPx, expandedLeftPx, p)
    val currentTopPx = if (isReducedMotion) expandedTopPx else lerp(originTopPx, expandedTopPx, p)

    Layout(
        content = {
            Column(
                modifier = Modifier
                    .requiredWidth(menuWidthDp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
                    .graphicsLayer {
                        alpha = if (isReducedMotion) {
                            p.coerceIn(0f, 1f)
                        } else {
                            ((p - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        }
                    }
            ) {
                PrayerMorphMenuRow(
                    label = "Prayed",
                    icon = Icons.Filled.Check,
                    selected = activeState.currentStatus == PrayerStatus.PRAYED,
                    enabled = open,
                    testTag = "prayer_menu_prayed",
                    onClick = {
                        activeState.onSelectStatus(PrayerStatus.PRAYED)
                        onDismiss()
                    }
                )
                PrayerMorphMenuRow(
                    label = "Missed",
                    icon = Icons.Outlined.ErrorOutline,
                    selected = activeState.currentStatus == PrayerStatus.MISSED,
                    enabled = open,
                    testTag = "prayer_menu_missed",
                    onClick = {
                        activeState.onSelectStatus(PrayerStatus.MISSED)
                        onDismiss()
                    }
                )
                PrayerMorphMenuRow(
                    label = "Reset",
                    icon = Icons.Outlined.RadioButtonUnchecked,
                    selected = activeState.currentStatus == PrayerStatus.NEEDS_INPUT,
                    enabled = open,
                    testTag = "prayer_menu_reset",
                    onClick = {
                        activeState.onSelectStatus(PrayerStatus.NEEDS_INPUT)
                        onDismiss()
                    }
                )
            }
        },
        modifier = Modifier
            .offset { IntOffset(currentLeftPx, currentTopPx) }
            .then(
                if (isReducedMotion) {
                    Modifier.graphicsLayer { alpha = p.coerceIn(0f, 1f) }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .fiveLightDockGlass(
                hazeState = hazeState,
                shape = shape,
                isDark = isDark
            )
            .clickable(
                interactionSource = cardInteractionSource,
                indication = null
            ) {}
            .testTag("prayer_status_morph_menu")
    ) { measurables, _ ->
        val contentPlaceable = measurables[0].measure(
            Constraints(
                minWidth = menuWidthPx,
                maxWidth = menuWidthPx,
                minHeight = 0,
                maxHeight = maxMenuHeightPx
            )
        )
        if (contentPlaceable.height != measuredMenuHeightPx) {
            measuredMenuHeightPx = contentPlaceable.height
        }

        val currentWidthPx = if (isReducedMotion) {
            menuWidthPx
        } else {
            lerp(buttonPx, menuWidthPx, p).coerceAtLeast(buttonPx)
        }
        val currentHeightPx = if (isReducedMotion) {
            contentPlaceable.height
        } else {
            lerp(buttonPx, contentPlaceable.height, p).coerceAtLeast(buttonPx)
        }

        layout(currentWidthPx, currentHeightPx) {
            contentPlaceable.placeRelative(
                x = (currentWidthPx - contentPlaceable.width) / 2,
                y = (currentHeightPx - contentPlaceable.height) / 2
            )
        }
    }
}

@Composable
private fun PrayerMorphMenuRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
