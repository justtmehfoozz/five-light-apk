package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.semanticPrimaryText
import dev.chrisbanes.haze.HazeState

/**
 * Reusable floating glass header matching the bottom dock's Haze glass styling
 * (without refraction, lensing, or specular overlays).
 *
 * Layout: a left-aligned Row containing a 46dp circular back button (48dp touch target)
 * followed by a 12dp visual gap and a 46dp tall stadium-shaped title pill.
 */
@Composable
fun GlassHeader(
    title: String,
    hazeState: HazeState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = if (isAppInDarkTheme()) Color(0xFFF2F2EE) else Color.semanticPrimaryText,
    backIconTint: Color = titleColor,
    backContentDescription: String = stringResource(R.string.action_back),
    backButtonTestTag: String = "glass_header_back_button",
    onTitleClick: (() -> Unit)? = null
) {
    val isDark = isAppInDarkTheme()
    val controlSize = 46.dp
    val touchTargetSize = 48.dp

    val backInteractionSource = remember { MutableInteractionSource() }
    val isBackPressed by backInteractionSource.collectIsPressedAsState()
    val backScale by animateFloatAsState(
        targetValue = if (isBackPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "glass_header_back_scale"
    )

    val pillInteractionSource = remember { MutableInteractionSource() }
    val isPillPressed by pillInteractionSource.collectIsPressedAsState()
    val pillScale by animateFloatAsState(
        targetValue = if (onTitleClick != null && isPillPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "glass_header_pill_scale"
    )

    // 15dp start padding + 1dp overhang inside the 48dp touch target = 16dp visual left margin.
    // 11dp spacer + 1dp overhang = 12dp visual gap between the 46dp circle and the title pill.
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 15.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Circular glass back button: 46dp visible circle inside a 48dp touch target.
        Box(
            modifier = Modifier
                .size(touchTargetSize)
                .graphicsLayer {
                    scaleX = backScale
                    scaleY = backScale
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(controlSize)
                    .fiveLightDockGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        isDark = isDark
                    )
                    .indication(
                        interactionSource = backInteractionSource,
                        indication = ripple(bounded = true)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = backIconTint
                )
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = backInteractionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onBack
                    )
                    .semantics {
                        contentDescription = backContentDescription
                    }
                    .testTag(backButtonTestTag)
            )
        }

        Spacer(modifier = Modifier.width(11.dp))

        // Stadium-shaped glass title pill: 46dp tall, sitting immediately beside the back button.
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .height(controlSize)
                .graphicsLayer {
                    scaleX = pillScale
                    scaleY = pillScale
                }
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .then(
                    if (onTitleClick != null) {
                        Modifier.clickable(
                            interactionSource = pillInteractionSource,
                            indication = ripple(bounded = true),
                            role = Role.Button,
                            onClick = onTitleClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                fontFamily = SerifHeaderFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
    }
}
