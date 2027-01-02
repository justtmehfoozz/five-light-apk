package com.example.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.example.data.model.AppearanceMode
import com.example.data.mushaf.MushafBookmarkStore
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafDownloadState
import com.example.data.mushaf.MushafDownloader
import com.example.data.mushaf.MushafJuzHizbData
import com.example.data.mushaf.MushafLine
import com.example.data.mushaf.MushafLineType
import com.example.data.mushaf.MushafPageData
import com.example.data.mushaf.MushafRepository
import com.example.data.mushaf.MushafVerseContent
import com.example.data.mushaf.MushafWordItem
import com.example.data.mushaf.SurahFrameAsset
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.FiveLightTheme
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val MushafNavyColor = Color(0xFF0B1F6B)
private val MushafOrnamentStops = floatArrayOf(0f, 0.22f, 0.42f, 0.62f, 0.80f, 1.0f)
private val MushafOrnamentColors = intArrayOf(
    0xFF0B1F6B.toInt(),
    0xFF0B1F6B.toInt(),
    0xFF0A5EC0.toInt(),
    0xFF3A9FD9.toInt(),
    0xFF62C4E0.toInt(),
    0xFF62C4E0.toInt()
)
private val MushafOrnamentDarkStops = floatArrayOf(0f, 1.0f)
private val MushafOrnamentDarkColors = intArrayOf(
    0xFF62C4E0.toInt(),
    0xFF3A9FD9.toInt()
)

private sealed interface MushafReaderLoadState {
    data object Loading : MushafReaderLoadState
    data class Ready(val bundle: MushafBundle, val initialPage: Int) : MushafReaderLoadState
    data class Error(val message: String) : MushafReaderLoadState
}

@Composable
fun MushafScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val parentIsDark = isAppInDarkTheme()
    val downloadState by MushafDownloader.state.collectAsState()

    var themeMode by remember(context) { mutableStateOf(MushafRepository.getThemeMode(context)) }
    var keepScreenOn by remember(context) { mutableStateOf(MushafRepository.getKeepScreenOn(context)) }

    DisposableEffect(view, keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    LaunchedEffect(context) {
        MushafDownloader.syncState(context)
    }

    FiveLightTheme(appearanceMode = themeMode) {
        val isDark = isAppInDarkTheme()
        val bgColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFFFFCF7)

        DisposableEffect(view, isDark, parentIsDark) {
            var ctx = view.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window
            val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
            val previousNavContrast = if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced
            } else {
                null
            }
            insetsController?.isAppearanceLightStatusBars = !isDark
            insetsController?.isAppearanceLightNavigationBars = !isDark
            if (window != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
            }
            onDispose {
                insetsController?.isAppearanceLightStatusBars = !parentIsDark
                insetsController?.isAppearanceLightNavigationBars = !parentIsDark
                if (window != null && previousNavContrast != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = previousNavContrast
                }
            }
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor)
                .testTag("mushaf_screen")
        ) {
            when (val dlState = downloadState) {
                MushafDownloadState.Ready -> {
                    var loadState by remember { mutableStateOf<MushafReaderLoadState>(MushafReaderLoadState.Loading) }
                    LaunchedEffect(context) {
                        loadState = try {
                            val bundle = MushafRepository.load(context)
                            val savedPage = MushafRepository.getLastPage(context, bundle.totalPages)
                            MushafReaderLoadState.Ready(bundle = bundle, initialPage = savedPage)
                        } catch (e: Exception) {
                            MushafReaderLoadState.Error(e.message ?: "Unable to load Mushaf data.")
                        }
                    }

                    when (val state = loadState) {
                        MushafReaderLoadState.Loading -> {
                            MushafLoadingView()
                        }

                        is MushafReaderLoadState.Error -> {
                            MushafErrorView(
                                message = state.message,
                                onRetry = { MushafDownloader.startOrResume(context) },
                                onBack = onBack
                            )
                        }

                        is MushafReaderLoadState.Ready -> {
                            MushafReaderContent(
                                bundle = state.bundle,
                                initialPage = state.initialPage,
                                themeMode = themeMode,
                                keepScreenOn = keepScreenOn,
                                onSelectThemeMode = { mode ->
                                    themeMode = mode
                                    MushafRepository.saveThemeMode(context, mode)
                                },
                                onToggleKeepScreenOn = { enabled ->
                                    keepScreenOn = enabled
                                    MushafRepository.saveKeepScreenOn(context, enabled)
                                },
                                onBack = onBack
                            )
                        }
                    }
                }

                else -> {
                    MushafDownloadView(
                        state = dlState,
                        onStartOrResume = { MushafDownloader.startOrResume(context) },
                        onPause = { MushafDownloader.pause(context) },
                        onCancel = { MushafDownloader.cancelAndClearPartial(context) },
                        onBack = onBack
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafDownloadView(
    state: MushafDownloadState,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onCancel: () -> Unit,
    onBack: () -> Unit
) {
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val accentColor = Color.semanticPrimaryAccent
    val surfaceColor = Color.semanticSurface
    val borderColor = Color.semanticBorder

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("mushaf_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryText
                    )
                }
                Text(
                    text = "Madani Mushaf",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = primaryText
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = surfaceColor,
                shape = RoundedCornerShape(24.dp),
                border = androidx.compose.foundation.BorderStroke(0.75.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_download_card")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Download Madani Mushaf",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = primaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "604 pages · King Fahd Complex (QPC V2) fonts & layout",
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Download size: ~201 MB (${MushafDownloader.formatMb(MushafDownloader.EXPECTED_ZIP_BYTES)})",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = primaryText
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    when (state) {
                        is MushafDownloadState.Idle -> {
                            Button(
                                onClick = onStartOrResume,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("mushaf_download_start_button")
                            ) {
                                Text(
                                    text = "Download",
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        MushafDownloadState.CheckingStorage -> {
                            CircularProgressIndicator(
                                color = accentColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Checking free storage…",
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = secondaryText
                            )
                        }

                        is MushafDownloadState.Downloading -> {
                            val progress = if (state.totalBytes > 0L) {
                                (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = accentColor,
                                trackColor = borderColor.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${MushafDownloader.formatMb(state.downloadedBytes)} / ${MushafDownloader.formatMb(state.totalBytes)} (${(progress * 100).toInt()}%)",
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = secondaryText,
                                modifier = Modifier.testTag("mushaf_download_progress_text")
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onPause,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mushaf_download_pause_button")
                                ) {
                                    Text(
                                        text = "Pause",
                                        fontFamily = SpaceGrotesk,
                                        color = primaryText
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancel,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mushaf_download_cancel_button")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        fontFamily = SpaceGrotesk,
                                        color = secondaryText
                                    )
                                }
                            }
                        }

                        is MushafDownloadState.Paused -> {
                            val progress = if (state.totalBytes > 0L) {
                                (state.downloadedBytes.toFloat() / state.totalBytes.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = accentColor,
                                trackColor = borderColor.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Paused · ${MushafDownloader.formatMb(state.downloadedBytes)} / ${MushafDownloader.formatMb(state.totalBytes)}",
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = secondaryText
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onStartOrResume,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mushaf_download_resume_button")
                                ) {
                                    Text(
                                        text = "Resume",
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                OutlinedButton(
                                    onClick = onCancel,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mushaf_download_cancel_button")
                                ) {
                                    Text(
                                        text = "Cancel",
                                        fontFamily = SpaceGrotesk,
                                        color = secondaryText
                                    )
                                }
                            }
                        }

                        is MushafDownloadState.Extracting -> {
                            val progress = if (state.totalEntries > 0) {
                                (state.extractedEntries.toFloat() / state.totalEntries.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = accentColor,
                                trackColor = borderColor.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Extracting files (${state.extractedEntries}/${state.totalEntries})…",
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = secondaryText
                            )
                        }

                        is MushafDownloadState.Error -> {
                            Text(
                                text = state.message,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = secondaryText,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onStartOrResume,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("mushaf_download_retry_button")
                                ) {
                                    Text(
                                        text = if (state.partialBytes > 0L) "Resume" else "Retry",
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (state.partialBytes > 0L) {
                                    OutlinedButton(
                                        onClick = onCancel,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("mushaf_download_cancel_button")
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            fontFamily = SpaceGrotesk,
                                            color = secondaryText
                                        )
                                    }
                                }
                            }
                        }

                        MushafDownloadState.Ready -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafLoadingView() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(
            color = Color.semanticPrimaryAccent,
            strokeWidth = 2.5.dp,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Preparing Mushaf…",
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            color = Color.semanticSecondaryText
        )
    }
}

@Composable
private fun MushafErrorView(
    message: String,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Unable to Open Mushaf",
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = Color.semanticPrimaryText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            fontFamily = SpaceGrotesk,
            fontSize = 14.sp,
            color = Color.semanticSecondaryText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(onClick = onBack) {
                Text("Go Back", fontFamily = SpaceGrotesk, color = Color.semanticSecondaryText)
            }
            TextButton(onClick = onRetry) {
                Text("Retry", fontFamily = SpaceGrotesk, fontWeight = FontWeight.SemiBold, color = Color.semanticPrimaryAccent)
            }
        }
    }
}

@Composable
private fun MushafReaderContent(
    bundle: MushafBundle,
    initialPage: Int,
    themeMode: AppearanceMode,
    keepScreenOn: Boolean,
    onSelectThemeMode: (AppearanceMode) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current
    val clipboardManager = LocalClipboardManager.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isReducedMotion = rememberIsReducedMotion()
    val isDark = isAppInDarkTheme()
    val pageBgColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFFFFCF7)
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val accentColor = Color.semanticPrimaryAccent
    val surfaceColor = Color.semanticSurface

    // Immersive by default: top bar and bottom panel start hidden.
    var controlsVisible by remember { mutableStateOf(false) }
    var showIndexSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showCreditsDialog by remember { mutableStateOf(false) }
    var showBookmarkTabsSheet by remember { mutableStateOf(false) }
    var showShareScreen by remember { mutableStateOf(false) }
    var shareInitialAyah by remember { mutableStateOf<MushafAyahRef?>(null) }

    // Ayah selection / highlight state (long-press word or jump from Bookmark Tabs screen).
    var selectedAyahSheet by remember { mutableStateOf<MushafAyahRef?>(null) }
    var highlightedAyah by remember { mutableStateOf<MushafAyahRef?>(null) }
    var highlightedAyahPage by remember { mutableStateOf<Int?>(null) }
    var selectedVerseContent by remember { mutableStateOf<MushafVerseContent?>(null) }
    var isLoadingVerseContent by remember { mutableStateOf(false) }

    // Persisted scroll direction ("horizontal" | "vertical") and ayah highlight colours.
    var scrollDirection by remember(context) { mutableStateOf(MushafRepository.getScrollDirection(context)) }
    val isVerticalMode = scrollDirection.equals("vertical", ignoreCase = true)
    var ayahHighlights by remember(context) { mutableStateOf(MushafRepository.getAyahHighlights(context)) }

    // Single source of truth for current page across scroll-direction switches.
    var activePage by remember(bundle) {
        mutableIntStateOf(initialPage.coerceIn(1, bundle.totalPages))
    }
    var jumpRequest by remember { mutableStateOf<Pair<Int, Long>?>(null) }
    var nextJumpToken by remember { mutableLongStateOf(1L) }
    var lastHandledJumpToken by remember { mutableLongStateOf(0L) }

    // Continuous progress for top buttons & bottom panel (enter 220ms, exit 180ms, FastOutSlowInEasing).
    val controlsProgress by animateFloatAsState(
        targetValue = if (controlsVisible) 1f else 0f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = if (controlsVisible) 220 else 180,
                easing = FastOutSlowInEasing
            )
        },
        label = "mushaf_controls_progress"
    )
    // Page header/footer crossfade opposite direction: 220ms enter when bars hide, 180ms exit when bars show.
    val pageChromeAlpha by animateFloatAsState(
        targetValue = if (controlsVisible) 0f else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = if (controlsVisible) 180 else 220,
                easing = FastOutSlowInEasing
            )
        },
        label = "mushaf_page_chrome_alpha"
    )

    // Ensure default bookmark tabs (Recitation, Memorize, Tadabbur) exist in Room (fivelight_db).
    LaunchedEffect(context) {
        MushafBookmarkStore.ensureDefaultTabs(context)
    }

    val bookmarkTabs by remember(context) {
        MushafBookmarkStore.observeTabs(context)
    }.collectAsState(initial = MushafBookmarkStore.DEFAULT_TABS)

    val allAyahBookmarks by remember(context) {
        MushafBookmarkStore.observeAllAyahBookmarks(context)
    }.collectAsState(initial = emptyList())

    // Load Unicode Arabic text + selected-language translation strictly from QuranData.
    LaunchedEffect(selectedAyahSheet, context) {
        val ref = selectedAyahSheet
        if (ref == null) {
            selectedVerseContent = null
            isLoadingVerseContent = false
        } else {
            isLoadingVerseContent = true
            selectedVerseContent = MushafBookmarkStore.loadVerseContent(context, ref.surah, ref.ayah)
            isLoadingVerseContent = false
        }
    }

    // Saved jump origin for back-and-forward return button (normal swipes do not change it).
    var savedPage by remember { mutableStateOf<Int?>(null) }

    // Debounced font preload while sliding (only after ~100 ms on one page) and deferred smooth open job.
    var idlePreloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingOpenJob by remember { mutableStateOf<Job?>(null) }
    val pageSwitchAlpha = remember { Animatable(1f) }
    var lastObservedPage by remember(bundle) { mutableIntStateOf(initialPage.coerceIn(1, bundle.totalPages)) }
    var swipeDirection by remember { mutableIntStateOf(1) }

    // Warm precomputed 604-page metadata arrays once off the first touch frame.
    LaunchedEffect(bundle) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            bundle.pageSurahNames
            bundle.pageHizbLabels
        }
    }

    val mushafHazeState = remember { HazeState() }

    val currentPageNumber = activePage
    val currentPageData = bundle.getPage(currentPageNumber)
    val headerSurah = currentPageData?.headerSurah
    val selectedAyahSavedTabIds = remember(allAyahBookmarks, selectedAyahSheet) {
        val ref = selectedAyahSheet ?: return@remember emptySet()
        allAyahBookmarks
            .filter { it.surahNumber == ref.surah && it.ayahNumber == ref.ayah }
            .mapTo(HashSet()) { it.tabId }
    }
    val anyOverlayOpen = showIndexSheet ||
        showSettingsSheet ||
        showCreditsDialog ||
        showBookmarkTabsSheet ||
        showShareScreen ||
        selectedAyahSheet != null

    // Background-preload 2 pages before & after the current page in the active swipe direction.
    LaunchedEffect(bundle, currentPageNumber, swipeDirection) {
        bundle.preloadWindow(currentPageNumber, swipeDirection)
    }

    fun requestScrollToPage(targetPage: Int) {
        val safeTarget = targetPage.coerceIn(1, bundle.totalPages)
        activePage = safeTarget
        val token = nextJumpToken++
        jumpRequest = safeTarget to token
    }

    fun performJump(targetPage: Int, originPage: Int = currentPageNumber) {
        val safeTarget = targetPage.coerceIn(1, bundle.totalPages)
        if (safeTarget != originPage) {
            savedPage = originPage
            requestScrollToPage(safeTarget)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBgColor)
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight
        val screenWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val screenHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
        val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
        val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
        val bottomPanelHeightPx = screenWidthPx * 0.34f
        var topBarHeightPx by remember { mutableFloatStateOf(0f) }

        val surahNameRowHeightDp = 28.dp
        val footerRowHeightDp = 28.dp
        val globalTypography = remember(screenWidthPx, screenHeightPx, statusBarTopPx, navBarBottomPx, density) {
            computeMushafGlobalTypography(
                screenWidthPx = screenWidthPx,
                screenHeightPx = screenHeightPx,
                statusBarTopPx = statusBarTopPx,
                navBarBottomPx = navBarBottomPx,
                surahNameHeightPx = with(density) { surahNameRowHeightDp.toPx() },
                footerHeightPx = with(density) { footerRowHeightDp.toPx() },
                verticalGapPx = with(density) { 8.dp.toPx() }
            )
        }

        val isMushafBlurActive = controlsVisible || controlsProgress > 0.001f

        // LAYER 1: Edge-to-edge Mushaf pager behind the status bar and gesture bar.
        // Header and footer belong to each page inside the pager and scroll with it.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isMushafBlurActive) Modifier.haze(state = mushafHazeState) else Modifier)
                .background(pageBgColor)
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        if (!anyOverlayOpen) {
                            controlsVisible = !controlsVisible
                        }
                    })
                }
        ) {
            val renderPage: @Composable (Int) -> Unit = { pageIndex ->
                val pageNum = pageIndex + 1
                val pageData = bundle.getPage(pageNum)
                if (pageData != null) {
                    // Cache-only read on the main thread; zero disk I/O during swipe/drag.
                    var loadedPageFont by remember(bundle, pageNum) {
                        mutableStateOf(bundle.getCachedPageFont(pageNum))
                    }
                    LaunchedEffect(bundle, pageNum) {
                        if (loadedPageFont == null) {
                            loadedPageFont = bundle.preloadPageFont(pageNum)
                        }
                    }

                    MushafMadaniPageView(
                        pageData = pageData,
                        bundle = bundle,
                        screenWidth = screenWidth,
                        screenHeight = screenHeight,
                        globalTypography = globalTypography,
                        pageTypeface = loadedPageFont?.first,
                        pageFontFamily = loadedPageFont?.second,
                        p1Typeface = bundle.p1Typeface,
                        p1FontFamily = bundle.p1FontFamily,
                        wordColor = primaryText,
                        isDark = isDark,
                        isReducedMotion = isReducedMotion,
                        headerFooterAlpha = pageChromeAlpha,
                        ayahHighlights = ayahHighlights,
                        selectedAyahSheet = selectedAyahSheet,
                        highlightedAyah = highlightedAyah,
                        onToggleControls = {
                            if (!anyOverlayOpen) {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onWordLongPress = { surah, ayah ->
                            if (!anyOverlayOpen) {
                                FiveLightHaptics.performStrongTap(view, haptic, vibrationEnabled)
                                val ref = MushafAyahRef(surah, ayah)
                                highlightedAyah = ref
                                highlightedAyahPage = pageNum
                                selectedAyahSheet = ref
                            }
                        }
                    )
                }
            }

            Crossfade(
                targetState = isVerticalMode,
                animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 250),
                modifier = Modifier.graphicsLayer { alpha = pageSwitchAlpha.value },
                label = "mushaf_scroll_direction_crossfade"
            ) { vertical ->
                // Each pager owns its own state, starting at the exact same current page.
                val startIndex = remember { (activePage - 1).coerceIn(0, bundle.totalPages - 1) }
                val modePagerState = rememberPagerState(
                    initialPage = startIndex,
                    pageCount = { bundle.totalPages }
                )

                val snappyFlingBehavior = PagerDefaults.flingBehavior(
                    state = modePagerState,
                    pagerSnapDistance = PagerSnapDistance.atMost(1),
                    snapAnimationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )

                LaunchedEffect(vertical, isVerticalMode) {
                    if (vertical == isVerticalMode && modePagerState.currentPage + 1 != activePage) {
                        modePagerState.scrollToPage((activePage - 1).coerceIn(0, bundle.totalPages - 1))
                    }
                }

                LaunchedEffect(modePagerState, vertical, isVerticalMode) {
                    if (vertical != isVerticalMode) return@LaunchedEffect
                    snapshotFlow { modePagerState.currentPage + 1 }
                        .distinctUntilChanged()
                        .collect { page ->
                            if (page != lastObservedPage) {
                                swipeDirection = if (page > lastObservedPage) 1 else -1
                                lastObservedPage = page
                            }
                            activePage = page
                        }
                }

                LaunchedEffect(modePagerState, vertical, isVerticalMode) {
                    if (vertical != isVerticalMode) return@LaunchedEffect
                    snapshotFlow { modePagerState.settledPage + 1 }
                        .distinctUntilChanged()
                        .collect { page ->
                            MushafRepository.saveLastPage(context, page)
                            val targetPage = highlightedAyahPage
                            if (targetPage != null && page != targetPage && selectedAyahSheet == null) {
                                highlightedAyah = null
                                highlightedAyahPage = null
                            }
                        }
                }

                LaunchedEffect(jumpRequest, modePagerState, vertical, isVerticalMode) {
                    if (vertical != isVerticalMode) return@LaunchedEffect
                    val req = jumpRequest ?: return@LaunchedEffect
                    if (req.second <= lastHandledJumpToken) return@LaunchedEffect
                    lastHandledJumpToken = req.second
                    val targetIndex = (req.first - 1).coerceIn(0, bundle.totalPages - 1)
                    modePagerState.scrollToPage(targetIndex)
                }

                if (!vertical) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        HorizontalPager(
                            state = modePagerState,
                            beyondViewportPageCount = 2,
                            flingBehavior = snappyFlingBehavior,
                            key = { index -> index + 1 },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("mushaf_pager")
                        ) { pageIndex ->
                            renderPage(pageIndex)
                        }
                    }
                } else {
                    VerticalPager(
                        state = modePagerState,
                        beyondViewportPageCount = 2,
                        flingBehavior = snappyFlingBehavior,
                        key = { index -> index + 1 },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("mushaf_vertical_pager")
                    ) { pageIndex ->
                        renderPage(pageIndex)
                    }
                }
            }
        }

        // LAYER 2: Top glass buttons overlay (continuously composed; slides fully offscreen UP
        // by own height + status bar inset with no fade/scaling so live glass blur stays active).
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .graphicsLayer {
                    val fallbackHeightPx = with(density) { 80.dp.toPx() }
                    val distance = (if (topBarHeightPx > 0f) topBarHeightPx else fallbackHeightPx) + statusBarTopPx
                    translationY = -(1f - controlsProgress) * distance
                }
                .statusBarsPadding()
                .onSizeChanged { topBarHeightPx = it.height.toFloat() }
        ) {
            MushafFloatingTopBar(
                hazeState = mushafHazeState,
                isDark = isDark,
                blurEnabled = isMushafBlurActive,
                onBack = { if (controlsProgress > 0.05f) onBack() },
                onOpenBookmarks = { if (controlsProgress > 0.05f) showBookmarkTabsSheet = true },
                onOpenIndex = { if (controlsProgress > 0.05f) showIndexSheet = true },
                onOpenSettings = { if (controlsProgress > 0.05f) showSettingsSheet = true }
            )
        }

        // LAYER 3: Isolated bottom panel + drag popup overlay so dragging the slider never
        // recomposes the reader, Crossfade, pagers, top bar, or sheets.
        MushafBottomSliderOverlay(
            bundle = bundle,
            currentPageNumber = currentPageNumber,
            savedPage = savedPage,
            controlsVisible = controlsVisible,
            controlsProgress = controlsProgress,
            isReducedMotion = isReducedMotion,
            screenWidth = screenWidth,
            screenWidthPx = screenWidthPx,
            bottomPanelHeightPx = bottomPanelHeightPx,
            navBarBottomPx = navBarBottomPx,
            hazeState = mushafHazeState,
            isDark = isDark,
            blurEnabled = isMushafBlurActive,
            onReturn = {
                if (controlsProgress > 0.05f) {
                    val target = savedPage
                    if (target != null && target != currentPageNumber) {
                        savedPage = currentPageNumber
                        requestScrollToPage(target)
                    }
                }
            },
            onOpenSearch = {
                if (controlsProgress > 0.05f) showIndexSheet = true
            },
            onDragInterrupt = {
                idlePreloadJob?.cancel()
                idlePreloadJob = null
                pendingOpenJob?.cancel()
                pendingOpenJob = null
                if (pageSwitchAlpha.value < 0.999f) {
                    coroutineScope.launch { pageSwitchAlpha.snapTo(1f) }
                }
            },
            onPreviewPageChange = { targetPage, dir ->
                swipeDirection = dir
                // Preload only when the slider slows or pauses (~100 ms on one page); cancel older requests.
                idlePreloadJob?.cancel()
                idlePreloadJob = coroutineScope.launch {
                    kotlinx.coroutines.delay(100L)
                    bundle.preloadPageFont(targetPage)
                }
            },
            onCommitJump = { targetPage, originPage ->
                idlePreloadJob?.cancel()
                idlePreloadJob = null
                pendingOpenJob?.cancel()
                if (targetPage == currentPageNumber) {
                    pendingOpenJob = null
                } else {
                    pendingOpenJob = coroutineScope.launch {
                        // Keep the old page fully visible while loading target font in the background.
                        bundle.preloadPageFont(targetPage)
                        if (isReducedMotion) {
                            performJump(targetPage = targetPage, originPage = originPage)
                            pageSwitchAlpha.snapTo(1f)
                        } else {
                            // Short ~150 ms smooth fade: brief fade out, instant switch with cached font, fade in.
                            pageSwitchAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing)
                            )
                            performJump(targetPage = targetPage, originPage = originPage)
                            androidx.compose.runtime.withFrameNanos { }
                            pageSwitchAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                            )
                        }
                        pendingOpenJob = null
                    }
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        )

        // LAYER 3: Full-screen Index / Search sheet.
        MushafIndexSheet(
            visible = showIndexSheet,
            bundle = bundle,
            currentPage = currentPageNumber,
            currentSurahNumber = headerSurah?.number,
            isDark = isDark,
            onJumpToPage = { targetPage ->
                showIndexSheet = false
                performJump(targetPage = targetPage, originPage = currentPageNumber)
            },
            onDismiss = { showIndexSheet = false }
        )

        // LAYER 4: Solid opaque Reader Settings sheet.
        MushafSettingsSheet(
            visible = showSettingsSheet,
            themeMode = themeMode,
            scrollDirection = scrollDirection,
            keepScreenOn = keepScreenOn,
            isDark = isDark,
            onSelectThemeMode = onSelectThemeMode,
            onSelectScrollDirection = { newDir ->
                val normalized = if (newDir.equals("vertical", ignoreCase = true)) "vertical" else "horizontal"
                if (!normalized.equals(scrollDirection, ignoreCase = true)) {
                    scrollDirection = normalized
                    MushafRepository.saveScrollDirection(context, normalized)
                }
            },
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onOpenCredits = { showCreditsDialog = true },
            onDismiss = { showSettingsSheet = false }
        )

        // LAYER 5: Ayah selection action sheet (Highlight colours, Bookmark tabs, Share, Copy, Translation).
        MushafAyahActionSheet(
            visible = selectedAyahSheet != null,
            ayahRef = selectedAyahSheet,
            verseContent = selectedVerseContent,
            isLoadingVerse = isLoadingVerseContent,
            tabs = bookmarkTabs,
            savedTabIds = selectedAyahSavedTabIds,
            savedHighlightColorId = selectedAyahSheet?.let { ayahHighlights["${it.surah}:${it.ayah}"] },
            isDark = isDark,
            onSelectHighlightColor = { colorId ->
                val ref = selectedAyahSheet ?: return@MushafAyahActionSheet
                val key = "${ref.surah}:${ref.ayah}"
                val nextMap = HashMap(ayahHighlights)
                if (colorId == "none") {
                    nextMap.remove(key)
                    MushafRepository.saveAyahHighlight(context, ref.surah, ref.ayah, null)
                } else {
                    nextMap[key] = colorId
                    MushafRepository.saveAyahHighlight(context, ref.surah, ref.ayah, colorId)
                }
                ayahHighlights = nextMap
            },
            onToggleTab = { tabId ->
                val ref = selectedAyahSheet ?: return@MushafAyahActionSheet
                coroutineScope.launch {
                    MushafBookmarkStore.toggleAyahInTab(
                        context = context,
                        tabId = tabId,
                        surahNumber = ref.surah,
                        ayahNumber = ref.ayah
                    )
                }
            },
            onAddCustomTab = { name, colorHex, onResult ->
                coroutineScope.launch {
                    val result = MushafBookmarkStore.addCustomTab(
                        context = context,
                        rawName = name,
                        colorHex = colorHex
                    )
                    onResult(result)
                }
            },
            onShare = {
                val ref = selectedAyahSheet ?: return@MushafAyahActionSheet
                shareInitialAyah = ref
                showShareScreen = true
            },
            onCopy = { content ->
                val copyText = formatMushafAyahCopyText(content)
                clipboardManager.setText(AnnotatedString(copyText))
            },
            onDismiss = {
                selectedAyahSheet = null
                highlightedAyah = null
                highlightedAyahPage = null
            }
        )

        // LAYER 6: Bookmark Tabs screen opened by the top bar Bookmark icon.
        MushafBookmarkTabsSheet(
            visible = showBookmarkTabsSheet,
            bundle = bundle,
            tabs = bookmarkTabs,
            allBookmarks = allAyahBookmarks,
            isDark = isDark,
            onOpenAyah = { surah, ayah, page ->
                showBookmarkTabsSheet = false
                performJump(targetPage = page, originPage = currentPageNumber)
                highlightedAyah = MushafAyahRef(surah, ayah)
                highlightedAyahPage = page
            },
            onDeleteAyah = { tabId, surah, ayah ->
                coroutineScope.launch {
                    MushafBookmarkStore.removeAyahFromTab(
                        context = context,
                        tabId = tabId,
                        surahNumber = surah,
                        ayahNumber = ayah
                    )
                }
            },
            onDismiss = { showBookmarkTabsSheet = false }
        )

        // LAYER 7: Full-screen Ayah Share card composer opened from the ayah sheet.
        MushafShareScreen(
            visible = showShareScreen,
            bundle = bundle,
            initialAyah = shareInitialAyah,
            isDark = isDark,
            onDismiss = { showShareScreen = false }
        )
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            containerColor = surfaceColor,
            title = {
                Text(
                    text = "Credits",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            },
            text = {
                Text(
                    text = bundle.creditsText,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = secondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = { showCreditsDialog = false }) {
                    Text(
                        text = "Close",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            },
            modifier = Modifier.testTag("mushaf_credits_dialog")
        )
    }
}

@Composable
private fun MushafBottomSliderOverlay(
    bundle: MushafBundle,
    currentPageNumber: Int,
    savedPage: Int?,
    controlsVisible: Boolean,
    controlsProgress: Float,
    isReducedMotion: Boolean,
    screenWidth: Dp,
    screenWidthPx: Float,
    bottomPanelHeightPx: Float,
    navBarBottomPx: Float,
    hazeState: HazeState,
    isDark: Boolean,
    blurEnabled: Boolean = true,
    onReturn: () -> Unit,
    onOpenSearch: () -> Unit,
    onDragInterrupt: () -> Unit,
    onPreviewPageChange: (targetPage: Int, direction: Int) -> Unit,
    onCommitJump: (targetPage: Int, originPage: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Store dragging/preview page as State holders so ticks only recompose leaf Text composables,
    // never this overlay, the panel, its haze blur, or the ruler.
    val isDraggingState = remember { mutableStateOf(false) }
    var isSliderPopupVisible by remember { mutableStateOf(false) }
    val sliderOriginPageState = remember { mutableIntStateOf(currentPageNumber) }
    val sliderPreviewPageState = remember { mutableIntStateOf(currentPageNumber) }

    LaunchedEffect(currentPageNumber) {
        if (!isDraggingState.value) {
            sliderPreviewPageState.intValue = currentPageNumber
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = controlsVisible && isSliderPopupVisible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                fadeIn(tween(120)) + scaleIn(tween(120, easing = FastOutSlowInEasing), initialScale = 0.90f)
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                fadeOut(tween(120)) + scaleOut(tween(120, easing = FastOutSlowInEasing), targetScale = 0.90f)
            },
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            MushafSliderDragPopup(
                previewPageState = sliderPreviewPageState,
                surahNames = bundle.pageSurahNames,
                totalPages = bundle.totalPages,
                hazeState = hazeState,
                isDark = isDark
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val distance = bottomPanelHeightPx + navBarBottomPx
                    translationY = (1f - controlsProgress) * distance
                }
        ) {
            MushafFloatingBottomPanel(
                currentPage = currentPageNumber,
                totalPages = bundle.totalPages,
                hizbLabels = bundle.pageHizbLabels,
                savedPage = savedPage,
                isDraggingState = isDraggingState,
                previewPageState = sliderPreviewPageState,
                screenWidth = screenWidth,
                screenWidthPx = screenWidthPx,
                hazeState = hazeState,
                isDark = isDark,
                blurEnabled = blurEnabled,
                onReturn = onReturn,
                onOpenSearch = onOpenSearch,
                onDragStart = { origin, target ->
                    onDragInterrupt()
                    sliderOriginPageState.intValue = origin
                    sliderPreviewPageState.intValue = target
                    isDraggingState.value = true
                    isSliderPopupVisible = true
                },
                onDragPageChange = { target ->
                    val prev = sliderPreviewPageState.intValue
                    val dir = if (target >= prev) 1 else -1
                    sliderPreviewPageState.intValue = target
                    onPreviewPageChange(target, dir)
                },
                onDragRelease = {
                    isSliderPopupVisible = false
                },
                onDragEnd = { target ->
                    isDraggingState.value = false
                    isSliderPopupVisible = false
                    sliderPreviewPageState.intValue = target
                    onCommitJump(target, sliderOriginPageState.intValue)
                },
                onDragCancel = {
                    onDragInterrupt()
                    isDraggingState.value = false
                    isSliderPopupVisible = false
                    sliderPreviewPageState.intValue = currentPageNumber
                }
            )
        }
    }
}

internal const val MUSHAF_FIRST_LINE_CENTER_FRACTION = 0.138f
internal const val MUSHAF_LAST_LINE_CENTER_FRACTION = 0.91f
internal const val MUSHAF_TOP_META_CENTER_FRACTION = 0.085f
internal const val MUSHAF_BOTTOM_META_CENTER_FRACTION = 0.96f
internal const val MUSHAF_META_SIDE_MARGIN_FRACTION = 0.045f

internal fun computeMushafLineCenterYFraction(slotIndex: Int): Float {
    val clamped = slotIndex.coerceIn(0, 14)
    val step = (MUSHAF_LAST_LINE_CENTER_FRACTION - MUSHAF_FIRST_LINE_CENTER_FRACTION) / 14f
    return MUSHAF_FIRST_LINE_CENTER_FRACTION + clamped * step
}

internal data class MushafGlobalTypography(
    val fontSizePx: Float,
    val lineHeightFactor: Float,
    val lineHeightPx: Float
)

/**
 * Computes ONE global font size and line pitch for all 604 pages from screen size W x H only:
 * - base fontSize = 0.94 * W / 16
 * - if 15 lines do not fit between the top surah name (centre 8.5% H) and bottom footer,
 *   tightens line spacing first (down to 1.22x) and then reduces the single global font size
 *   equally for all pages.
 */
internal fun computeMushafGlobalTypography(
    screenWidthPx: Float,
    screenHeightPx: Float,
    statusBarTopPx: Float,
    navBarBottomPx: Float,
    surahNameHeightPx: Float,
    footerHeightPx: Float,
    verticalGapPx: Float
): MushafGlobalTypography {
    val safeW = screenWidthPx.coerceAtLeast(1f)
    val safeH = screenHeightPx.coerceAtLeast(1f)
    val baseFontSizePx = (0.94f * safeW) / 16f
    val defaultFactor = 1.85f
    val minFactor = 1.22f
    val lineCount = 15f

    val contentTopPx = maxOf(statusBarTopPx, safeH * 0.085f + surahNameHeightPx / 2f)
    val contentBottomPx = safeH - navBarBottomPx - footerHeightPx
    val availHeightPx = (contentBottomPx - contentTopPx - verticalGapPx).coerceAtLeast(1f)

    val neededDefault = lineCount * baseFontSizePx * defaultFactor
    val (fontPx, factor) = if (neededDefault <= availHeightPx) {
        baseFontSizePx to defaultFactor
    } else {
        val neededMin = lineCount * baseFontSizePx * minFactor
        if (neededMin <= availHeightPx) {
            val fittedFactor = (availHeightPx / (lineCount * baseFontSizePx))
                .coerceIn(minFactor, defaultFactor)
            baseFontSizePx to fittedFactor
        } else {
            val fittedFontPx = (availHeightPx / (lineCount * minFactor)).coerceAtLeast(1f)
            fittedFontPx to minFactor
        }
    }
    return MushafGlobalTypography(
        fontSizePx = fontPx,
        lineHeightFactor = factor,
        lineHeightPx = fontPx * factor
    )
}

@Composable
private fun MushafMadaniPageView(
    pageData: MushafPageData,
    bundle: MushafBundle,
    screenWidth: Dp,
    screenHeight: Dp,
    globalTypography: MushafGlobalTypography,
    pageTypeface: Typeface?,
    pageFontFamily: FontFamily?,
    p1Typeface: Typeface,
    p1FontFamily: FontFamily,
    wordColor: Color,
    isDark: Boolean,
    isReducedMotion: Boolean,
    headerFooterAlpha: Float,
    ayahHighlights: Map<String, String>,
    selectedAyahSheet: MushafAyahRef?,
    highlightedAyah: MushafAyahRef?,
    onToggleControls: () -> Unit,
    onWordLongPress: (surah: Int, ayah: Int) -> Unit
) {
    val density = LocalDensity.current
    val mutedText = Color.semanticMutedText
    val isOpeningPage = pageData.pageNumber == 1 || pageData.pageNumber == 2
    val isOddPage = pageData.pageNumber % 2 == 1

    val effectiveFontSizePx = globalTypography.fontSizePx
    val effectiveLineHeightPx = globalTypography.lineHeightPx
    val effectiveFontSize = with(density) { effectiveFontSizePx.toSp() }
    val effectiveLineHeight = with(density) { effectiveLineHeightPx.toSp() }
    val lineHeightDp = with(density) { effectiveLineHeightPx.toDp() }
    val centeredWordGapPx = effectiveFontSizePx * MushafRepository.CENTERED_WORD_GAP_RATIO

    val lineHorizontalMargin = screenWidth * 0.03f
    val maxLineWidthPx = with(density) { (screenWidth * 0.94f).toPx().coerceAtLeast(1f) }
    val frameHeightDp = screenWidth * 0.125f

    val metaRowHeight = 28.dp
    val metaSideMargin = screenWidth * MUSHAF_META_SIDE_MARGIN_FRACTION
    val topMetaTop = (screenHeight * MUSHAF_TOP_META_CENTER_FRACTION - metaRowHeight / 2f).coerceAtLeast(0.dp)
    val bottomMetaTop = (screenHeight * MUSHAF_BOTTOM_META_CENTER_FRACTION - metaRowHeight / 2f).coerceAtLeast(0.dp)

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Page content (edge-to-edge full W x H coordinates; bars float over it without moving/resizing).
        if (isOpeningPage) {
            // Pages 1 & 2 (identical geometry, untouched):
            // - Frame center at 33% of H.
            // - 7 text rows below it, first row center at 46% of H, row spacing 10% of W.
            val frameTop = (screenHeight * 0.33f - frameHeightDp / 2f).coerceAtLeast(0.dp)
            val firstRowCenter = screenHeight * 0.46f
            val rowSpacing = screenWidth * 0.10f

            val frameLine = pageData.lines.firstOrNull { it.type == MushafLineType.SURAH_NAME }
            val textLines = pageData.lines.filter { it.type != MushafLineType.SURAH_NAME }

            if (frameLine != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = frameTop),
                    contentAlignment = Alignment.Center
                ) {
                    MushafSurahHeader(
                        line = frameLine,
                        bundle = bundle,
                        screenWidth = screenWidth,
                        isDark = isDark
                    )
                }
            }

            textLines.forEachIndexed { rowIndex, line ->
                val rowCenterY = firstRowCenter + rowSpacing * rowIndex
                val rowTop = (rowCenterY - lineHeightDp / 2f).coerceAtLeast(0.dp)
                val isBasmallah = line.type == MushafLineType.BASMALLAH
                val tf = if (isBasmallah) p1Typeface else pageTypeface
                val ff = if (isBasmallah) p1FontFamily else pageFontFamily
                if (tf != null && ff != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = rowTop, start = lineHorizontalMargin, end = lineHorizontalMargin)
                            .fillMaxWidth()
                            .height(lineHeightDp),
                        contentAlignment = Alignment.Center
                    ) {
                        MushafWordLine(
                            line = line,
                            typeface = tf,
                            fontFamily = ff,
                            fontSize = effectiveFontSize,
                            fontSizePx = effectiveFontSizePx,
                            lineHeight = effectiveLineHeight,
                            lineHeightPx = effectiveLineHeightPx,
                            maxLineWidthPx = maxLineWidthPx,
                            centeredWordGapPx = centeredWordGapPx,
                            forceCentered = true,
                            wordColor = wordColor,
                            isDark = isDark,
                            isReducedMotion = isReducedMotion,
                            enableAyahSelection = !isBasmallah,
                            ayahHighlights = if (isBasmallah) emptyMap() else ayahHighlights,
                            selectedAyahSheet = if (isBasmallah) null else selectedAyahSheet,
                            highlightedAyah = if (isBasmallah) null else highlightedAyah,
                            onToggleControls = onToggleControls,
                            onWordLongPress = onWordLongPress
                        )
                    }
                }
            }
        } else {
            // Pages 3-604: 15 equal-spaced line slots from 13.8% H (first center) to 91% H (last center).
            pageData.lines.forEachIndexed { idx, line ->
                val slotIndex = if (line.lineNumber in 1..15) line.lineNumber - 1 else idx.coerceIn(0, 14)
                val slotCenterY = screenHeight * computeMushafLineCenterYFraction(slotIndex)
                val slotTop = (slotCenterY - lineHeightDp / 2f).coerceAtLeast(0.dp)

                when (line.type) {
                    MushafLineType.SURAH_NAME -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = slotTop)
                                .fillMaxWidth()
                                .height(lineHeightDp)
                                .zIndex(-1f),
                            contentAlignment = Alignment.Center
                        ) {
                            MushafSurahHeader(
                                line = line,
                                bundle = bundle,
                                screenWidth = screenWidth,
                                isDark = isDark,
                                modifier = Modifier.wrapContentHeight(unbounded = true)
                            )
                        }
                    }

                    MushafLineType.BASMALLAH -> {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = slotTop, start = lineHorizontalMargin, end = lineHorizontalMargin)
                                .fillMaxWidth()
                                .height(lineHeightDp),
                            contentAlignment = Alignment.Center
                        ) {
                            MushafWordLine(
                                line = line,
                                typeface = p1Typeface,
                                fontFamily = p1FontFamily,
                                fontSize = effectiveFontSize,
                                fontSizePx = effectiveFontSizePx,
                                lineHeight = effectiveLineHeight,
                                lineHeightPx = effectiveLineHeightPx,
                                maxLineWidthPx = maxLineWidthPx,
                                centeredWordGapPx = centeredWordGapPx,
                                forceCentered = true,
                                wordColor = wordColor,
                                isDark = isDark,
                                isReducedMotion = isReducedMotion,
                                enableAyahSelection = false,
                                ayahHighlights = emptyMap(),
                                selectedAyahSheet = null,
                                highlightedAyah = null,
                                onToggleControls = onToggleControls,
                                onWordLongPress = onWordLongPress
                            )
                        }
                    }

                    MushafLineType.AYAH -> {
                        if (pageTypeface != null && pageFontFamily != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = slotTop, start = lineHorizontalMargin, end = lineHorizontalMargin)
                                    .fillMaxWidth()
                                    .height(lineHeightDp),
                                contentAlignment = Alignment.Center
                            ) {
                                MushafWordLine(
                                    line = line,
                                    typeface = pageTypeface,
                                    fontFamily = pageFontFamily,
                                    fontSize = effectiveFontSize,
                                    fontSizePx = effectiveFontSizePx,
                                    lineHeight = effectiveLineHeight,
                                    lineHeightPx = effectiveLineHeightPx,
                                    maxLineWidthPx = maxLineWidthPx,
                                    centeredWordGapPx = centeredWordGapPx,
                                    forceCentered = line.isCentered,
                                    wordColor = wordColor,
                                    isDark = isDark,
                                    isReducedMotion = isReducedMotion,
                                    enableAyahSelection = true,
                                    ayahHighlights = ayahHighlights,
                                    selectedAyahSheet = selectedAyahSheet,
                                    highlightedAyah = highlightedAyah,
                                    onToggleControls = onToggleControls,
                                    onWordLongPress = onWordLongPress
                                )
                            }
                        }
                    }
                }
            }
        }

        val pageJuz = remember(pageData) { MushafJuzHizbData.juzForPage(pageData) }
        val pageHizbLabel = remember(pageData) { MushafJuzHizbData.hizbQuarterLabelForPage(pageData) }

        // 2. Top metadata row: center at 8.5% of full H, side margins >= 4.5% of W.
        // Single Row with weighted surah name ensures "Juz N" always sits on the opposite side and never overlaps.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topMetaTop, start = metaSideMargin, end = metaSideMargin)
                    .fillMaxWidth()
                    .height(metaRowHeight)
                    .graphicsLayer { alpha = headerFooterAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = pageData.headerSurah?.nameEnglish.orEmpty(),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 12.dp)
                        .testTag("mushaf_page_surah_name")
                )
                Text(
                    text = "Juz $pageJuz",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("mushaf_page_juz")
                )
            }
        }

        // 3. Bottom metadata row: center at 96% of full H, side margins >= 4.5% of W.
        // Odd pages: Hizb LEFT, page number RIGHT. Even pages: page number LEFT, Hizb RIGHT.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = bottomMetaTop, start = metaSideMargin, end = metaSideMargin)
                    .fillMaxWidth()
                    .height(metaRowHeight)
                    .graphicsLayer { alpha = headerFooterAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (isOddPage) {
                    Text(
                        text = pageHizbLabel,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = mutedText,
                        maxLines = 1,
                        modifier = Modifier.testTag("mushaf_hizb_placeholder")
                    )
                    Text(
                        text = "${pageData.pageNumber}",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = mutedText,
                        maxLines = 1,
                        modifier = Modifier.testTag("mushaf_page_number")
                    )
                } else {
                    Text(
                        text = "${pageData.pageNumber}",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = mutedText,
                        maxLines = 1,
                        modifier = Modifier.testTag("mushaf_page_number")
                    )
                    Text(
                        text = pageHizbLabel,
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = mutedText,
                        maxLines = 1,
                        modifier = Modifier.testTag("mushaf_hizb_placeholder")
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafSurahHeader(
    line: MushafLine,
    bundle: MushafBundle,
    screenWidth: Dp,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val surahNumber = line.surahNumber ?: return
    val frame: SurahFrameAsset? = bundle.surahFrame
    val nameLigature = remember(bundle, surahNumber) {
        bundle.getSurahLigature(surahNumber)
    }
    // Name color #0B1F6B; switch to #FFFFFF in dark mode when the frame centre is transparent.
    val nameColor = if (isDark && (frame == null || frame.isCenterTransparent)) {
        Color.White
    } else {
        MushafNavyColor
    }

    if (frame != null) {
        // Visible artwork (transparent padding already trimmed in loadSurahFrame) spans exact
        // 94% W width (3% margin each side) and 12.5% W height.
        val frameWidth = screenWidth * 0.94f
        val frameHeight = screenWidth * 0.125f
        Box(
            modifier = modifier
                .width(frameWidth)
                .height(frameHeight),
            contentAlignment = Alignment.Center
        ) {
            // Keep surah name at its exact previous size inside the frame centre.
            val safeCenterWidth = frameWidth * 0.50f
            val safeCenterHeight = frameHeight * 0.76f
            val density = LocalDensity.current
            val headerFontSize = remember(bundle, surahNumber, nameLigature, frameWidth, density) {
                val safeWidthPx = with(density) { (frameWidth * 0.50f).toPx() }
                val referenceFrameHeightPx = with(density) { (frameWidth / 8f).toPx() }
                val gapPx = with(density) { 2.dp.toPx() }
                // Use IO pre-measured ratio so surah headers never measure text on the main thread.
                val combinedRatio = bundle.getSurahHeaderCombinedRatio(surahNumber) ?: run {
                    val refPx = 100f
                    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        typeface = bundle.surahTypeface
                        textSize = refPx
                    }
                    val iconRatio = paint.measureText(bundle.surahIconLigature) / refPx
                    val nameRatio = paint.measureText(nameLigature) / refPx
                    (iconRatio + nameRatio).coerceAtLeast(0.5f)
                }
                val maxByWidth = ((safeWidthPx - gapPx).coerceAtLeast(1f) / combinedRatio) * 0.94f
                val maxByHeight = referenceFrameHeightPx * 0.70f
                with(density) { minOf(maxByWidth, maxByHeight).coerceAtLeast(1f).toSp() }
            }

            Image(
                bitmap = frame.bitmap.asImageBitmap(),
                contentDescription = line.surah?.nameEnglish ?: "Surah header",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            // Centered RTL ligatures using surah-name-v4.ttf ("surah-icon" + "surah001".."surah114").
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(
                    modifier = Modifier
                        .width(safeCenterWidth)
                        .height(safeCenterHeight),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally)
                ) {
                    Text(
                        text = bundle.surahIconLigature,
                        fontFamily = bundle.surahFontFamily,
                        fontSize = headerFontSize,
                        color = nameColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                    Text(
                        text = nameLigature,
                        fontFamily = bundle.surahFontFamily,
                        fontSize = headerFontSize,
                        color = nameColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }
    } else {
        // Fallback when surah_frame.png is missing: show the ligature name without a frame.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
            ) {
                Text(
                    text = bundle.surahIconLigature,
                    fontFamily = bundle.surahFontFamily,
                    fontSize = 24.sp,
                    color = nameColor,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = nameLigature,
                    fontFamily = bundle.surahFontFamily,
                    fontSize = 24.sp,
                    color = nameColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun MushafWordLine(
    line: MushafLine,
    typeface: Typeface,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    fontSizePx: Float,
    lineHeight: TextUnit,
    lineHeightPx: Float,
    maxLineWidthPx: Float,
    centeredWordGapPx: Float,
    forceCentered: Boolean,
    wordColor: Color,
    isDark: Boolean,
    isReducedMotion: Boolean,
    enableAyahSelection: Boolean,
    ayahHighlights: Map<String, String>,
    selectedAyahSheet: MushafAyahRef?,
    highlightedAyah: MushafAyahRef?,
    onToggleControls: () -> Unit,
    onWordLongPress: (surah: Int, ayah: Int) -> Unit
) {
    val tempSelectionColor = if (isDark) {
        HeroAccentTintDark.copy(alpha = 0.22f)
    } else {
        Color.semanticPrimaryAccent.copy(alpha = 0.14f)
    }
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnWordLongPress by rememberUpdatedState(onWordLongPress)

    // Record horizontal bounds [left, right] of each word inside the Layout to draw continuous 6dp highlight blocks.
    val wordBounds = remember(line.lineNumber, line.words.firstOrNull()?.id, line.words.size) {
        mutableStateMapOf<Int, Pair<Float, Float>>()
    }

    // Horizontal scale factor applied ONLY when this single line's natural width exceeds 94% of W.
    val fitScaleState = remember(line.lineNumber, line.words.firstOrNull()?.id, line.words.size, typeface, fontSizePx) {
        mutableFloatStateOf(1f)
    }

    // Animate each distinct ayah's highlight colour on this line with a 200ms fade (instant if reduced motion).
    val distinctAyahKeys = remember(line.words, enableAyahSelection) {
        if (!enableAyahSelection) {
            emptyList()
        } else {
            line.words
                .asSequence()
                .filter { it.surah > 0 && it.ayah > 0 }
                .map { (it.surah shl 16) or it.ayah }
                .distinct()
                .toList()
        }
    }
    val animatedColorsByAyah = HashMap<Int, Color>(distinctAyahKeys.size)
    for (ayahKey in distinctAyahKeys) {
        key(ayahKey) {
            val surah = ayahKey ushr 16
            val ayah = ayahKey and 0xFFFF
            val savedColor = findMushafHighlightColor(ayahHighlights["$surah:$ayah"], isDark)
            val isTempSelected = (selectedAyahSheet?.surah == surah && selectedAyahSheet.ayah == ayah) ||
                (selectedAyahSheet == null && highlightedAyah?.surah == surah && highlightedAyah.ayah == ayah)
            val targetColor = savedColor ?: if (isTempSelected) tempSelectionColor else Color.Transparent
            val animatedColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 200),
                label = "mushaf_ayah_hl_${surah}_${ayah}"
            )
            animatedColorsByAyah[ayahKey] = animatedColor
        }
    }

    // Custom RTL Layout measuring words unconstrained so nothing clips, justifying normal lines,
    // centering short lines, and compressing horizontally ONLY when a single line exceeds 94% W.
    Layout(
        content = {
            line.words.forEachIndexed { idx, word ->
                val wordModifier = if (enableAyahSelection && word.surah > 0 && word.ayah > 0) {
                    Modifier
                        .onPlaced { coords ->
                            val left = coords.positionInParent().x
                            val right = left + coords.size.width.toFloat()
                            val prev = wordBounds[idx]
                            if (prev == null || kotlin.math.abs(prev.first - left) > 0.5f || kotlin.math.abs(prev.second - right) > 0.5f) {
                                wordBounds[idx] = left to right
                            }
                        }
                        .pointerInput(word.id, word.surah, word.ayah) {
                            detectTapGestures(
                                onTap = { currentOnToggleControls() },
                                onLongPress = { currentOnWordLongPress(word.surah, word.ayah) }
                            )
                        }
                } else {
                    Modifier
                }

                if (word.isAyahEnd) {
                    MushafAyahOrnamentWord(
                        word = word,
                        typeface = typeface,
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        fallbackColor = wordColor,
                        isDark = isDark,
                        modifier = wordModifier
                    )
                } else {
                    Text(
                        text = word.text,
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        color = wordColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = wordModifier
                    )
                }
            }
        },
        modifier = Modifier
            .wrapContentWidth(unbounded = true, align = Alignment.CenterHorizontally)
            .graphicsLayer { scaleX = fitScaleState.floatValue }
            .drawBehind {
                if (!enableAyahSelection || line.words.isEmpty()) return@drawBehind
                val bleedPx = 2.dp.toPx()
                val radiusPx = 6.dp.toPx()

                var runAyahKey = 0
                var runMinX = Float.POSITIVE_INFINITY
                var runMaxX = Float.NEGATIVE_INFINITY
                var runColor = Color.Transparent

                fun flushRun() {
                    if (runAyahKey != 0 && runColor.alpha > 0.005f && runMinX <= runMaxX) {
                        drawRoundRect(
                            color = runColor,
                            topLeft = Offset(runMinX - bleedPx, 0f),
                            size = Size((runMaxX - runMinX) + bleedPx * 2f, size.height),
                            cornerRadius = CornerRadius(radiusPx, radiusPx)
                        )
                    }
                    runAyahKey = 0
                    runMinX = Float.POSITIVE_INFINITY
                    runMaxX = Float.NEGATIVE_INFINITY
                    runColor = Color.Transparent
                }

                line.words.forEachIndexed { idx, word ->
                    val bounds = wordBounds[idx]
                    val key = if (word.surah > 0 && word.ayah > 0) {
                        (word.surah shl 16) or word.ayah
                    } else {
                        0
                    }
                    val color = if (key != 0) animatedColorsByAyah[key] ?: Color.Transparent else Color.Transparent

                    if (key == 0 || bounds == null || color.alpha <= 0.005f) {
                        flushRun()
                    } else if (key == runAyahKey) {
                        runMinX = minOf(runMinX, bounds.first)
                        runMaxX = maxOf(runMaxX, bounds.second)
                    } else {
                        flushRun()
                        runAyahKey = key
                        runMinX = bounds.first
                        runMaxX = bounds.second
                        runColor = color
                    }
                }
                flushRun()
            }
    ) { measurables, _ ->
        val unconstrained = Constraints(
            minWidth = 0,
            maxWidth = Constraints.Infinity,
            minHeight = 0,
            maxHeight = Constraints.Infinity
        )
        val placeables = measurables.map { it.measure(unconstrained) }
        val totalWordsWidth = placeables.sumOf { it.width }
        val maxHeight = maxOf(lineHeightPx.roundToInt(), placeables.maxOfOrNull { it.height } ?: 0)
        val targetWidth = maxLineWidthPx.roundToInt().coerceAtLeast(1)
        val count = placeables.size

        if (count == 0) {
            fitScaleState.floatValue = 1f
            return@Layout layout(targetWidth, maxHeight) {}
        }

        val layoutWidth: Int
        val gapPx: Float
        val startRightX: Float

        if (totalWordsWidth > targetWidth) {
            fitScaleState.floatValue = targetWidth.toFloat() / totalWordsWidth.toFloat()
            layoutWidth = totalWordsWidth
            gapPx = 0f
            startRightX = layoutWidth.toFloat()
        } else if (forceCentered) {
            fitScaleState.floatValue = 1f
            layoutWidth = targetWidth
            val desiredTotal = totalWordsWidth + centeredWordGapPx * (count - 1).coerceAtLeast(0)
            gapPx = if (count <= 1) {
                0f
            } else if (desiredTotal <= targetWidth) {
                centeredWordGapPx
            } else {
                (targetWidth - totalWordsWidth).toFloat() / (count - 1)
            }
            val usedWidth = totalWordsWidth + gapPx * (count - 1).coerceAtLeast(0)
            startRightX = (layoutWidth + usedWidth) / 2f
        } else {
            fitScaleState.floatValue = 1f
            layoutWidth = targetWidth
            gapPx = if (count > 1) {
                (targetWidth - totalWordsWidth).toFloat() / (count - 1)
            } else {
                0f
            }
            startRightX = layoutWidth.toFloat()
        }

        layout(layoutWidth, maxHeight) {
            // Explicit physical RTL placement: word 0 at right edge moving left.
            var cursorX = startRightX
            placeables.forEach { placeable ->
                cursorX -= placeable.width
                val y = (maxHeight - placeable.height) / 2
                placeable.place(x = cursorX.roundToInt(), y = y)
                cursorX -= gapPx
            }
        }
    }
}

/**
 * Renders the ayah-end ornament word without changing its measured size, baseline, or line spacing:
 * - No backing circle, disc, or background (page background shows through in both modes).
 * - Light mode: radial gradient #0B1F6B -> #0A5EC0 -> #3A9FD9 -> #62C4E0, #0B1F6B outline.
 * - Dark mode: radial gradient #62C4E0 (centre) -> #3A9FD9 (outer), #3A9FD9 outline.
 */
@Composable
private fun MushafAyahOrnamentWord(
    word: MushafWordItem,
    typeface: Typeface,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fallbackColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var textLayoutResult by remember(word.id, word.text, fontSize) {
        mutableStateOf<TextLayoutResult?>(null)
    }
    val fontSizePx = with(density) { fontSize.toPx() }
    val outlineWidthPx = with(density) { 0.25.dp.toPx() }
    val outlineColor = if (isDark) 0xFF3A9FD9.toInt() else 0xFF0B1F6B.toInt()
    val gradientColors = if (isDark) MushafOrnamentDarkColors else MushafOrnamentColors
    val gradientStops = if (isDark) MushafOrnamentDarkStops else MushafOrnamentStops

    val fillPaint = remember(typeface, fontSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            style = Paint.Style.FILL
        }
    }
    val strokePaint = remember(typeface, fontSizePx, outlineWidthPx, outlineColor) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            style = Paint.Style.STROKE
            strokeWidth = outlineWidthPx
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = outlineColor
        }
    }
    val glyphPath = remember { AndroidPath() }
    val glyphBounds = remember { RectF() }
    val shaderCache = remember(fontSizePx, isDark) {
        object {
            var cx: Float = Float.NaN
            var cy: Float = Float.NaN
            var r: Float = Float.NaN
            var shader: RadialGradient? = null
        }
    }

    Text(
        text = word.text,
        fontFamily = fontFamily,
        fontSize = fontSize,
        lineHeight = lineHeight,
        color = fallbackColor,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        onTextLayout = { textLayoutResult = it },
        modifier = modifier.drawWithContent {
            val layout = textLayoutResult
            if (layout == null || layout.lineCount == 0) {
                drawContent()
                return@drawWithContent
            }
            val baselineY = layout.getLineBaseline(0)
            val startX = layout.getLineLeft(0)
            glyphPath.reset()
            fillPaint.getTextPath(word.text, 0, word.text.length, startX, baselineY, glyphPath)
            if (glyphPath.isEmpty) {
                drawContent()
                return@drawWithContent
            }
            glyphPath.computeBounds(glyphBounds, true)
            val cx = glyphBounds.centerX()
            val cy = glyphBounds.centerY()
            val width = glyphBounds.width()
            val maxDim = maxOf(width, glyphBounds.height())
            if (width <= 0f || maxDim <= 0f) {
                drawContent()
                return@drawWithContent
            }

            // Radial gradient fill + thin ~0.25dp outline only (page background shows through inside).
            val gradRadius = maxDim * 0.50f
            val shader = if (shaderCache.cx == cx && shaderCache.cy == cy && shaderCache.r == gradRadius) {
                shaderCache.shader
            } else {
                RadialGradient(
                    cx,
                    cy,
                    gradRadius,
                    gradientColors,
                    gradientStops,
                    Shader.TileMode.CLAMP
                ).also {
                    shaderCache.cx = cx
                    shaderCache.cy = cy
                    shaderCache.r = gradRadius
                    shaderCache.shader = it
                }
            }
            fillPaint.shader = shader
            drawIntoCanvas { canvas ->
                val nc = canvas.nativeCanvas
                nc.drawPath(glyphPath, fillPaint)
                nc.drawPath(glyphPath, strokePaint)
            }
        }
    )
}
