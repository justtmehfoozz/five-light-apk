package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.updater.ReleaseInfo
import com.example.data.updater.UpdateState
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private sealed interface BannerAssetState {
    data object Loading : BannerAssetState
    data class Loaded(val bitmap: ImageBitmap) : BannerAssetState
    data object Missing : BannerAssetState
}

private sealed interface ReleaseNoteBlock {
    data class Heading(val text: String) : ReleaseNoteBlock
    data class Bullet(val text: String) : ReleaseNoteBlock
    data class Paragraph(val text: String) : ReleaseNoteBlock
}

private val ModalDecelerateEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

@Composable
fun UpdateAvailableModal(
    updateState: UpdateState,
    currentVersionName: String,
    currentVersionCode: Long,
    canInstallPackages: Boolean,
    hazeState: HazeState,
    onUpdateNow: (ReleaseInfo) -> Unit,
    onHide: () -> Unit,
    onRemindMeLater: (ReleaseInfo) -> Unit,
    onInstall: (String) -> Unit,
    onRetryDownload: (ReleaseInfo?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isAppInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val isVibrationEnabled = LocalVibrationEnabled.current
    val haptic = LocalHapticFeedback.current

    // Keep track of the release displayed so Downloading / ReadyToInstall / Error retain context smoothly
    var lastShownRelease by remember { mutableStateOf<ReleaseInfo?>(null) }
    val activeRelease = when (updateState) {
        is UpdateState.UpdateAvailable -> updateState.releaseInfo
        is UpdateState.Downloading -> updateState.releaseInfo
        is UpdateState.ReadyToInstall -> updateState.releaseInfo
        is UpdateState.Error -> updateState.failedReleaseInfo ?: lastShownRelease
        else -> lastShownRelease
    }
    LaunchedEffect(activeRelease) {
        if (activeRelease != null) {
            lastShownRelease = activeRelease
        }
    }

    // Back press always hides without cancelling any in-flight download
    BackHandler(onBack = onHide)

    // Load bundled static poster offline from app/src/main/assets/Update_banner.png
    val bannerState by produceState<BannerAssetState>(initialValue = BannerAssetState.Loading, key1 = context) {
        value = withContext(Dispatchers.IO) {
            try {
                context.assets.open("Update_banner.png").use { stream ->
                    val decoded = BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        BannerAssetState.Loaded(decoded.asImageBitmap())
                    } else {
                        BannerAssetState.Missing
                    }
                }
            } catch (_: Exception) {
                BannerAssetState.Missing
            }
        }
    }

    // Entry animation (~300ms): soft dim/blur (~250ms), card fade + rise (+16dp -> 0) + scale (0.96 -> 1.0)
    val backdropAlpha = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    val cardProgress = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    val lightIgnition = remember { mutableStateListOf(0f, 0f, 0f, 0f, 0f) }

    LaunchedEffect(Unit) {
        if (isReducedMotion) {
            backdropAlpha.snapTo(1f)
            cardProgress.snapTo(1f)
            for (i in 0..4) lightIgnition[i] = 1f
        } else {
            launch {
                backdropAlpha.animateTo(1f, animationSpec = tween(250, easing = FastOutSlowInEasing))
            }
            launch {
                cardProgress.animateTo(1f, animationSpec = tween(300, easing = ModalDecelerateEasing))
            }
            delay(180L)
            for (i in 0..4) {
                launch {
                    val anim = Animatable(0f)
                    anim.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing)) {
                        lightIgnition[i] = value
                    }
                }
                delay(70L)
            }
        }
    }

    // Detect download completion transition for unison glow + optional soft haptic tick
    var wasDownloading by remember { mutableStateOf(updateState is UpdateState.Downloading) }
    val completionGlow = remember { Animatable(0f) }
    LaunchedEffect(updateState) {
        val isReadyNow = updateState is UpdateState.ReadyToInstall
        if (wasDownloading && isReadyNow) {
            if (isVibrationEnabled) {
                try {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } catch (_: Exception) {}
            }
            if (!isReducedMotion) {
                completionGlow.snapTo(0f)
                completionGlow.animateTo(1f, animationSpec = tween(260, easing = FastOutSlowInEasing))
                completionGlow.animateTo(0f, animationSpec = tween(340, easing = FastOutSlowInEasing))
            }
        }
        wasDownloading = updateState is UpdateState.Downloading
    }

    // FiveLight matte palette tuned to match Preferences v1.14 (12) pill & toggles
    val cardBackground = if (isDark) {
        Color(0xFF17161D).copy(alpha = 0.94f)
    } else {
        Color(0xFFF6F5F2).copy(alpha = 0.96f)
    }
    val cardBorder = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color.Black.copy(alpha = 0.08f)
    }
    val titleColor = if (isDark) Color(0xFFF2F1ED) else Color(0xFF1A191E)
    val bodyColor = if (isDark) Color(0xFFD5D4D0) else Color(0xFF34333A)
    val mutedColor = if (isDark) Color(0xFF9C9BA3) else Color(0xFF66646E)
    val accentFill = if (isDark) Color(0xFF494556) else Color(0xFF494556)
    val accentText = if (isDark) Color(0xFFC2BCD6) else Color(0xFF494556)
    val accentGlow = if (isDark) Color(0xFFA29BB8) else Color(0xFF5D576E)
    val notesSurface = if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.035f)
    val errorSurface = if (isDark) Color(0xFF3A1E22).copy(alpha = 0.65f) else Color(0xFFFCECEE)
    val errorAccent = if (isDark) Color(0xFFE58C95) else Color(0xFFB3261E)

    val cardShape = RoundedCornerShape(24.dp)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("update_available_modal"),
        contentAlignment = Alignment.Center
    ) {
        // Backdrop: soft dim + subtle blur over current screen
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeChild(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = Color.Transparent,
                        tint = HazeTint(Color.Black.copy(alpha = (if (isDark) 0.56f else 0.42f) * backdropAlpha.value)),
                        blurRadius = (16f * backdropAlpha.value).coerceAtLeast(0.5f).dp
                    )
                )
                .background(Color.Black.copy(alpha = (if (isDark) 0.34f else 0.22f) * backdropAlpha.value))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onHide
                )
        )

        // Centered elevated matte rounded card
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .graphicsLayer {
                    val p = cardProgress.value
                    alpha = p
                    val scale = 0.96f + (0.04f * p)
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - p) * 16.dp.toPx()
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Swallow clicks inside card
                ),
            shape = cardShape,
            color = cardBackground,
            border = BorderStroke(1.dp, cardBorder),
            shadowElevation = 20.dp,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. Header Visual: Bundled Static Poster + 5-Lights (graceful fallback if missing)
                when (val bState = bannerState) {
                    is BannerAssetState.Loaded -> {
                        Image(
                            bitmap = bState.bitmap,
                            contentDescription = "FiveLight update banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, cardBorder, RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                    BannerAssetState.Loading -> {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    BannerAssetState.Missing -> {
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                // 5 Prayer-Light Dots centerpiece
                val isDownloading = updateState is UpdateState.Downloading
                val downloadPercent = (updateState as? UpdateState.Downloading)?.progressPercent?.toFloat() ?: 0f
                val isComplete = updateState is UpdateState.ReadyToInstall
                FiveLightsProgressRow(
                    isDark = isDark,
                    accentColor = accentGlow,
                    ignitionAlphas = lightIgnition,
                    isDownloading = isDownloading,
                    isComplete = isComplete,
                    progressPercent = downloadPercent,
                    completionGlow = completionGlow.value,
                    isReducedMotion = isReducedMotion,
                    dotSize = if (bannerState is BannerAssetState.Missing) 11.dp else 9.dp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Title & Version Transition
                Text(
                    text = "Update Available",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = SerifHeaderFont,
                        fontSize = 30.sp,
                        lineHeight = 34.sp
                    ),
                    color = titleColor,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                if (activeRelease != null) {
                    val buildSuffix = if (activeRelease.versionCode > 0L) {
                        "  •  Build ${activeRelease.versionCode}"
                    } else ""
                    Text(
                        text = "v$currentVersionName  →  v${activeRelease.versionName}$buildSuffix",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = accentText,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 3. Body Area: What's New OR Inline Download Progress / Ready / Error
                AnimatedContent(
                    targetState = when (updateState) {
                        is UpdateState.Downloading -> "DOWNLOADING"
                        is UpdateState.ReadyToInstall -> "READY"
                        is UpdateState.Error -> "ERROR"
                        else -> "NOTES"
                    },
                    transitionSpec = {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                    },
                    label = "updateModalBody",
                    modifier = Modifier.fillMaxWidth()
                ) { phase ->
                    when (phase) {
                        "DOWNLOADING" -> {
                            val dl = updateState as? UpdateState.Downloading
                            val pct = (dl?.progressPercent ?: 0).coerceIn(0, 100)
                            val animFraction by animateFloatAsState(
                                targetValue = pct / 100f,
                                animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 220, easing = FastOutSlowInEasing),
                                label = "hairlineProgress"
                            )
                            val readBytes = dl?.bytesDownloaded ?: 0L
                            val totalBytes = dl?.totalBytes ?: 0L
                            val statusText = if (totalBytes > 0L) {
                                "${formatUpdateMb(readBytes)} / ${formatUpdateMb(totalBytes)}  •  $pct%"
                            } else {
                                "${formatUpdateMb(readBytes)}  •  $pct%"
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(notesSurface)
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Hairline progress bar
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.10f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(animFraction.coerceIn(0f, 1f))
                                            .height(3.dp)
                                            .clip(CircleShape)
                                            .background(accentGlow)
                                    )
                                }

                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp
                                    ),
                                    color = bodyColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        "READY" -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(notesSurface)
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp, vertical = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Download verified & ready",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = titleColor,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (canInstallPackages) {
                                        "Tap Install Update to continue with Android's installer."
                                    } else {
                                        "Enable 'Install unknown apps' once to complete installation."
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = SpaceGrotesk,
                                        lineHeight = 18.sp
                                    ),
                                    color = mutedColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        "ERROR" -> {
                            val err = updateState as? UpdateState.Error
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(errorSurface)
                                    .border(1.dp, errorAccent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = errorAccent,
                                    modifier = Modifier.size(18.dp).padding(top = 1.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Couldn't complete download",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = SpaceGrotesk,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = titleColor
                                    )
                                    Text(
                                        text = err?.message ?: "Please check your connection and try again.",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = SpaceGrotesk,
                                            lineHeight = 17.sp
                                        ),
                                        color = bodyColor.copy(alpha = 0.9f)
                                    )
                                }
                            }
                        }

                        else -> {
                            val releaseNotes = remember(activeRelease?.body) {
                                parseReleaseNotesMarkdown(activeRelease?.body.orEmpty())
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(notesSurface)
                                    .border(1.dp, cardBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = "WHAT'S NEW",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                        fontSize = 10.5.sp
                                    ),
                                    color = mutedColor
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 160.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (releaseNotes.isEmpty()) {
                                        Text(
                                            text = "Bug fixes, refinements, and performance improvements.",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = SpaceGrotesk,
                                                lineHeight = 18.sp
                                            ),
                                            color = bodyColor
                                        )
                                    } else {
                                        releaseNotes.forEach { block ->
                                            when (block) {
                                                is ReleaseNoteBlock.Heading -> {
                                                    Text(
                                                        text = parseInlineBold(block.text),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = SpaceGrotesk,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 12.5.sp,
                                                            lineHeight = 17.sp
                                                        ),
                                                        color = titleColor,
                                                        modifier = Modifier.padding(top = 2.dp)
                                                    )
                                                }
                                                is ReleaseNoteBlock.Bullet -> {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .padding(top = 7.dp)
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(accentGlow.copy(alpha = 0.85f))
                                                        )
                                                        Text(
                                                            text = parseInlineBold(block.text),
                                                            style = MaterialTheme.typography.bodySmall.copy(
                                                                fontFamily = SpaceGrotesk,
                                                                fontSize = 12.5.sp,
                                                                lineHeight = 18.sp
                                                            ),
                                                            color = bodyColor,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                    }
                                                }
                                                is ReleaseNoteBlock.Paragraph -> {
                                                    Text(
                                                        text = parseInlineBold(block.text),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            fontFamily = SpaceGrotesk,
                                                            fontSize = 12.5.sp,
                                                            lineHeight = 18.sp
                                                        ),
                                                        color = bodyColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 4. Trust line
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = mutedColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Verified GitHub release • HTTPS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = mutedColor.copy(alpha = 0.9f)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 5. Action Buttons
                val primaryButtonShape = RoundedCornerShape(14.dp)
                val primaryColors = ButtonDefaults.buttonColors(
                    containerColor = accentFill,
                    contentColor = Color(0xFFF3F1F8),
                    disabledContainerColor = accentFill.copy(alpha = 0.55f),
                    disabledContentColor = Color(0xFFF3F1F8).copy(alpha = 0.78f)
                )

                when (updateState) {
                    is UpdateState.Downloading -> {
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = primaryButtonShape,
                            colors = primaryColors,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_downloading_btn")
                        ) {
                            Text(
                                text = "Downloading...",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = onHide,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_hide_btn")
                        ) {
                            Text(
                                text = "Hide",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = mutedColor
                            )
                        }
                    }

                    is UpdateState.ReadyToInstall -> {
                        Button(
                            onClick = { onInstall(updateState.apkFilePath) },
                            shape = primaryButtonShape,
                            colors = primaryColors,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_install_btn")
                        ) {
                            Text(
                                text = if (canInstallPackages) "Install Update" else "Allow Install →",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = onHide,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_later_btn")
                        ) {
                            Text(
                                text = "Later",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = mutedColor
                            )
                        }
                    }

                    is UpdateState.Error -> {
                        Button(
                            onClick = { onRetryDownload(updateState.failedReleaseInfo ?: activeRelease) },
                            shape = primaryButtonShape,
                            colors = primaryColors,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_retry_btn")
                        ) {
                            Text(
                                text = "Retry Download",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = onHide,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_error_later_btn")
                        ) {
                            Text(
                                text = "Later",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = mutedColor
                            )
                        }
                    }

                    else -> {
                        Button(
                            onClick = {
                                activeRelease?.let(onUpdateNow)
                            },
                            enabled = activeRelease != null,
                            shape = primaryButtonShape,
                            colors = primaryColors,
                            contentPadding = PaddingValues(vertical = 13.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_update_now_btn")
                        ) {
                            Text(
                                text = "Update Now",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                val release = activeRelease
                                if (release != null) {
                                    onRemindMeLater(release)
                                } else {
                                    onHide()
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_modal_remind_later_btn")
                        ) {
                            Text(
                                text = "Remind me later",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = mutedColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FiveLightsProgressRow(
    isDark: Boolean,
    accentColor: Color,
    ignitionAlphas: List<Float>,
    isDownloading: Boolean,
    isComplete: Boolean,
    progressPercent: Float,
    completionGlow: Float,
    isReducedMotion: Boolean,
    dotSize: Dp
) {
    val unlitColor = if (isDark) {
        Color.White.copy(alpha = 0.16f)
    } else {
        Color.Black.copy(alpha = 0.14f)
    }
    val litColor = if (isDark) Color(0xFFD6D0E8) else accentColor

    val pulseFactorState: State<Float> = if (isDownloading && !isReducedMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "activeLightPulse")
        pulseTransition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "lightPulseAlpha"
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0..4) {
            val segStart = i * 20f
            val segEnd = (i + 1) * 20f
            val segmentProgress = ((progressPercent - segStart) / 20f).coerceIn(0f, 1f)
            val isActiveSeg = isDownloading && progressPercent >= segStart && progressPercent < segEnd
            val isFilledSeg = isComplete || (!isDownloading && ignitionAlphas.getOrElse(i) { 0f } > 0f) || progressPercent >= segEnd

            val animatedFill by animateFloatAsState(
                targetValue = when {
                    isComplete -> 1f
                    isDownloading -> segmentProgress
                    else -> ignitionAlphas.getOrElse(i) { 1f }
                },
                animationSpec = tween(
                    durationMillis = if (isReducedMotion) 0 else 240,
                    easing = FastOutSlowInEasing
                ),
                label = "lightFill_$i"
            )

            Box(
                modifier = Modifier
                    .size(dotSize + 10.dp)
                    .drawBehind {
                        val pulseFactor = pulseFactorState.value
                        val glowStrength = when {
                            completionGlow > 0f -> 0.55f * completionGlow
                            isActiveSeg -> 0.42f * pulseFactor
                            isComplete -> 0.24f
                            !isDownloading && isFilledSeg -> 0.16f * animatedFill
                            else -> 0f
                        }
                        if (glowStrength > 0.01f) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = (size.minDimension / 2f) * (1f + 0.35f * completionGlow)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = glowStrength),
                                        Color.Transparent
                                    ),
                                    center = center,
                                    radius = radius
                                ),
                                radius = radius,
                                center = center
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(dotSize)
                        .clip(CircleShape)
                        .background(unlitColor)
                ) {
                    val baseFill = if (isActiveSeg) (0.45f + 0.55f * animatedFill) else animatedFill
                    if (baseFill > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = (if (isActiveSeg) baseFill * pulseFactorState.value else baseFill).coerceIn(0f, 1f)
                                }
                                .clip(CircleShape)
                                .background(litColor)
                        )
                    }
                }
            }
        }
    }
}

private fun formatUpdateMb(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

private fun parseReleaseNotesMarkdown(raw: String): List<ReleaseNoteBlock> {
    if (raw.isBlank()) return emptyList()

    // Normalize basic HTML (from Atom feed fallback) into lightweight Markdown-ish lines
    val normalized = raw
        .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("</p\\s*>", RegexOption.IGNORE_CASE), "\n\n")
        .replace(Regex("</li\\s*>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<li[^>]*>", RegexOption.IGNORE_CASE), "- ")
        .replace(Regex("</?strong[^>]*>|</?b[^>]*>", RegexOption.IGNORE_CASE), "**")
        .replace(Regex("<h[1-6][^>]*>", RegexOption.IGNORE_CASE), "## ")
        .replace(Regex("</h[1-6]>", RegexOption.IGNORE_CASE), "\n")
        .replace(Regex("<[^>]+>"), "")
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("\r\n", "\n")

    val blocks = mutableListOf<ReleaseNoteBlock>()
    for (rawLine in normalized.lines()) {
        val line = rawLine.trim()
        if (line.isBlank()) continue
        // Skip metadata-only checksum lines if noisy? Keep short meaningful lines
        when {
            line.startsWith("#") -> {
                val heading = line.trimStart('#').trim()
                if (heading.isNotBlank()) blocks.add(ReleaseNoteBlock.Heading(heading))
            }
            line.startsWith("- ") || line.startsWith("* ") || line.startsWith("• ") -> {
                val bulletText = line.drop(2).trim()
                if (bulletText.isNotBlank()) blocks.add(ReleaseNoteBlock.Bullet(bulletText))
            }
            else -> {
                blocks.add(ReleaseNoteBlock.Paragraph(line))
            }
        }
    }
    return blocks
}

private fun parseInlineBold(text: String): AnnotatedString {
    if (!text.contains("**")) return AnnotatedString(text)
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            val start = text.indexOf("**", startIndex = idx)
            if (start == -1) {
                append(text.substring(idx))
                break
            }
            if (start > idx) {
                append(text.substring(idx, start))
            }
            val end = text.indexOf("**", startIndex = start + 2)
            if (end == -1) {
                append(text.substring(start))
                break
            }
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(text.substring(start + 2, end))
            }
            idx = end + 2
        }
    }
}
