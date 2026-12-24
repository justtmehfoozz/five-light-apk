package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Shared morphing glass menu shell extracted from [MorphLanguageMenu].
 *
 * Animates a 48dp circular button into a rounded glass card anchored to [Alignment.TopEnd]
 * using the exact spring, corner radius, fade timing, scrim, and back-handling semantics.
 * Content height is measured dynamically (capped to the available container height with scrolling).
 */
@Composable
fun BoxScope.MorphMenu(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    glass: @Composable (Shape) -> Modifier,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    menuWidth: Dp = 200.dp,
    buttonContentDescription: String? = null,
    buttonTestTag: String? = null,
    content: @Composable ColumnScope.(close: () -> Unit) -> Unit
) {
    val p by animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "morph"
    )
    val density = LocalDensity.current
    val button = 48.dp
    val buttonPx = with(density) { button.roundToPx() }
    val menuWidthPx = with(density) { menuWidth.roundToPx() }
    val navBarBottomPx = with(density) {
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().roundToPx()
    }
    val bottomMarginPx = navBarBottomPx + with(density) { 16.dp.roundToPx() }
    val shape = RoundedCornerShape(24.dp) // circle at 48dp, rounded card when open
    val cardInteractionSource = remember { MutableInteractionSource() }

    var containerHeightPx by remember { mutableIntStateOf(0) }
    var anchorTopPx by remember { mutableIntStateOf(0) }

    BackHandler(enabled = open) { onOpenChange(false) }

    // Non-interactive size probe matching parent Box so max menu height adapts to any screen/window.
    Box(
        Modifier
            .matchParentSize()
            .onSizeChanged { containerHeightPx = it.height }
    )

    if (open) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) {
                    detectTapGestures { onOpenChange(false) }
                }
        )
    }

    val maxMenuHeightPx = if (containerHeightPx > 0) {
        (containerHeightPx - anchorTopPx - bottomMarginPx).coerceAtLeast(buttonPx)
    } else {
        Constraints.Infinity
    }

    val showContent = open || p > 0.01f
    val close: () -> Unit = { onOpenChange(false) }

    Layout(
        content = {
            Box(
                Modifier
                    .size(button)
                    .graphicsLayer { alpha = (1f - p * 3f).coerceIn(0f, 1f) },
                contentAlignment = Alignment.Center
            ) {
                icon()
            }

            if (showContent) {
                Column(
                    Modifier
                        .requiredWidth(menuWidth)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                        .graphicsLayer { alpha = ((p - 0.35f) / 0.65f).coerceIn(0f, 1f) }
                ) {
                    content(close)
                }
            }
        },
        modifier = modifier
            .align(Alignment.TopEnd)
            .onGloballyPositioned { coords ->
                anchorTopPx = coords.positionInParent().y.toInt()
            }
            .clip(shape)
            .then(glass(shape))
            .then(
                if (!open) {
                    Modifier
                        .then(if (buttonTestTag != null) Modifier.testTag(buttonTestTag) else Modifier)
                        .then(
                            if (buttonContentDescription != null) {
                                Modifier.semantics { contentDescription = buttonContentDescription }
                            } else {
                                Modifier
                            }
                        )
                        .clickable(role = Role.Button) { onOpenChange(true) }
                } else {
                    // Consume taps on padding/dividers inside the open card so they don't fall through to the scrim.
                    Modifier.clickable(
                        interactionSource = cardInteractionSource,
                        indication = null
                    ) {}
                }
            )
    ) { measurables, _ ->
        val iconPlaceable = measurables[0].measure(Constraints.fixed(buttonPx, buttonPx))
        val contentPlaceable = measurables.getOrNull(1)?.measure(
            Constraints(
                minWidth = menuWidthPx,
                maxWidth = menuWidthPx,
                minHeight = 0,
                maxHeight = maxMenuHeightPx
            )
        )

        val targetHeightPx = contentPlaceable?.height ?: buttonPx
        val currentWidthPx = lerp(buttonPx, menuWidthPx, p).coerceAtLeast(buttonPx)
        val currentHeightPx = lerp(buttonPx, targetHeightPx, p).coerceAtLeast(buttonPx)

        layout(currentWidthPx, currentHeightPx) {
            iconPlaceable.placeRelative(
                x = currentWidthPx - iconPlaceable.width,
                y = 0
            )
            contentPlaceable?.placeRelative(
                x = currentWidthPx - contentPlaceable.width,
                y = 0
            )
        }
    }
}
