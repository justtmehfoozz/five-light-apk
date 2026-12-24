package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Defaults for FiveLight's standalone top progressive backdrop blur.
 */
object TopProgressiveBackdropBlurDefaults {
    /** Transition extension below fixed headers. */
    val TransitionHeight: Dp = 32.dp
    val FadeLength: Dp = 56.dp

    /** Maximum blur radius passed to the variable-radius shader. */
    val MaxBlurRadius: Dp = 18.dp

    /** Separate status-bar transition used by Home (no fixed header below the status bar). */
    val HomeStatusBarTransitionHeight: Dp = 68.dp
    val HomeStatusBarMaxBlurRadius: Dp = 18.dp
}

/**
 * Wraps a screen's scrolling content and renders a continuous, variable-radius progressive blur
 * and matching vignette spanning from the top edge of the screen down slightly below the fixed header.
 */
@Composable
fun TopProgressiveBlurContainer(
    anchorHeight: Dp,
    modifier: Modifier = Modifier,
    transitionHeight: Dp = TopProgressiveBackdropBlurDefaults.TransitionHeight,
    maxBlurRadius: Dp = TopProgressiveBackdropBlurDefaults.MaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    alphaProvider: (() -> Float)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .progressiveEdge(
                atTop = true,
                heightPx = { (anchorHeight + transitionHeight).toPx() },
                radiusPx = { maxBlurRadius.toPx() },
                backgroundColor = backgroundColor,
                alphaProvider = alphaProvider
            ),
        content = content
    )
}
