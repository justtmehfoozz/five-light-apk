package com.example.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object SoftScrollEdgeBlurDefaults {
    val FadeLength: Dp = 40.dp
    val BottomMaxBlurRadius: Dp = 18.dp
    val HeightBoost: Dp = 12.dp
}

@Composable
fun BottomScrollEdgeProgressiveBlur(
    regionHeight: Dp,
    modifier: Modifier = Modifier,
    maxBlurRadius: Dp = SoftScrollEdgeBlurDefaults.BottomMaxBlurRadius,
    backgroundColor: Color = MaterialTheme.colorScheme.background,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (enabled) {
                    Modifier.progressiveEdge(
                        atTop = false,
                        heightPx = {
                            (regionHeight + SoftScrollEdgeBlurDefaults.HeightBoost).toPx()
                        },
                        radiusPx = { maxBlurRadius.toPx() },
                        backgroundColor = backgroundColor
                    )
                } else {
                    Modifier
                }
            )
            .testTag("bottom_scroll_edge_blur"),
        content = content
    )
}
