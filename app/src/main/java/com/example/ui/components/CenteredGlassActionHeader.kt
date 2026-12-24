package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import dev.chrisbanes.haze.HazeState

/**
 * Symmetric three-part floating glass header using the exact bottom dock Haze glass styling
 * (without refraction, lensing, or specular overlays).
 *
 * Layout: 46dp circular back button aligned CenterStart, 46dp stadium title pill
 * mathematically centred relative to the entire screen, and a 46dp circular action
 * button aligned CenterEnd. Both circular buttons reserve a 48dp touch target.
 */
@Composable
fun CenteredGlassActionHeader(
    title: String,
    hazeState: HazeState,
    onBack: () -> Unit,
    trailingIcon: ImageVector,
    trailingContentDescription: String,
    onTrailingClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleColor: Color = if (isAppInDarkTheme()) Color(0xFFF2F2EE) else Color.semanticPrimaryText,
    iconTint: Color = titleColor,
    backContentDescription: String = stringResource(R.string.action_back),
    backButtonTestTag: String = "glass_header_back_button",
    trailingButtonTestTag: String = "glass_header_trailing_button",
    showTrailingButton: Boolean = true,
    subtitle: String? = null
) {
    val isDark = isAppInDarkTheme()
    val controlSize = 46.dp
    val touchTargetSize = 48.dp
    val sideOverhang = (touchTargetSize - controlSize) / 2 // 1.dp
    val minPillClearance = 12.dp

    // 15dp padding + 1dp overhang inside each 48dp touch target = 16dp visual margin on both edges.
    // Because both sides are strictly equal, Alignment.Center is the exact screen centre.
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 15.dp, end = 15.dp, top = 8.dp)
    ) {
        // Reserve (1dp overhang + 46dp circle + 12dp clearance) on BOTH sides so the centred pill
        // never overlaps either circular button at any screen width or font scale.
        val reservedPerSide = sideOverhang + controlSize + minPillClearance
        val maxCenteredPillWidth = (maxWidth - reservedPerSide * 2).coerceAtLeast(0.dp)

        // LEFT: Circular glass back button (46dp visual, 48dp touch target).
        GlassHeaderCircleButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = backContentDescription,
            iconTint = iconTint,
            hazeState = hazeState,
            isDark = isDark,
            onClick = onBack,
            testTag = backButtonTestTag,
            modifier = Modifier.align(Alignment.CenterStart)
        )

        // CENTRE: Stadium-shaped glass category title pill mathematically centred on screen.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = maxCenteredPillWidth)
                .then(
                    if (subtitle != null) {
                        Modifier.heightIn(min = controlSize)
                    } else {
                        Modifier.height(controlSize)
                    }
                )
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .padding(
                    horizontal = 16.dp,
                    vertical = if (subtitle != null) 6.dp else 0.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            if (subtitle != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontFamily = SerifHeaderFont,
                        fontSize = 18.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = subtitle,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.semanticMutedText,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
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

        // RIGHT: Circular glass action button (46dp visual, 48dp touch target) or matching Spacer.
        if (showTrailingButton) {
            GlassHeaderCircleButton(
                icon = trailingIcon,
                contentDescription = trailingContentDescription,
                iconTint = iconTint,
                hazeState = hazeState,
                isDark = isDark,
                onClick = onTrailingClick,
                testTag = trailingButtonTestTag,
                modifier = Modifier.align(Alignment.CenterEnd)
            )
        } else {
            Spacer(
                modifier = Modifier
                    .size(touchTargetSize)
                    .align(Alignment.CenterEnd)
            )
        }
    }
}

@Composable
private fun GlassHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    iconTint: Color,
    hazeState: HazeState,
    isDark: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "glass_circle_btn_scale"
    )

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint
            )
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .semantics {
                    this.contentDescription = contentDescription
                }
                .testTag(testTag)
        )
    }
}
