package com.example.ui.screens

import android.app.Activity
import android.content.ContextWrapper
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.data.model.AppearanceMode
import com.example.data.mushaf.MushafBookmarkStore
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafDownloadState
import com.example.data.mushaf.MushafDownloader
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
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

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

    DisposableEffect(view, parentIsDark) {
        onDispose {
            var ctx = view.context
            while (ctx is ContextWrapper) {
                if (ctx is Activity) break
                ctx = ctx.baseContext
            }
            val window = (ctx as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !parentIsDark
            }
        }
    }

    LaunchedEffect(context) {
        MushafDownloader.syncState(context)
    }

    FiveLightTheme(appearanceMode = themeMode) {
        val isDark = isAppInDarkTheme()
        val bgColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF4F1EA)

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
    val pageBgColor = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF4F1EA)
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val accentColor = Color.semanticPrimaryAccent
    val surfaceColor = Color.semanticSurface

    // Haze state blurs the live Mushaf page behind floating glass bars, popups, and sheets.
    val mushafHazeState = remember { HazeState() }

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

    // Previous page number remembered after a slider, index, or search jump.
    var returnPage by remember { mutableStateOf<Int?>(null) }

    // RTL tick-mark slider drag state.
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderOriginPage by remember { mutableIntStateOf(initialPage) }
    var sliderPreviewPage by remember { mutableIntStateOf(initialPage) }

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, bundle.totalPages - 1),
        pageCount = { bundle.totalPages }
    )

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage + 1 }
            .distinctUntilChanged()
            .collect { pageNumber ->
                MushafRepository.saveLastPage(context, pageNumber)
                val targetPage = highlightedAyahPage
                if (targetPage != null && pageNumber != targetPage && selectedAyahSheet == null) {
                    highlightedAyah = null
                    highlightedAyahPage = null
                }
            }
    }

    val currentPageNumber = pagerState.currentPage + 1
    val currentPageData = bundle.getPage(currentPageNumber)
    val headerSurah = currentPageData?.headerSurah
    val bookmarkedAyahKeys = remember(allAyahBookmarks) {
        allAyahBookmarks.mapTo(HashSet(allAyahBookmarks.size)) { (it.surahNumber shl 16) or it.ayahNumber }
    }
    val isCurrentPageBookmarked = remember(bookmarkedAyahKeys, currentPageData) {
        currentPageData?.lines?.any { line ->
            line.type == MushafLineType.AYAH && line.words.any { word ->
                word.surah > 0 && word.ayah > 0 && ((word.surah shl 16) or word.ayah) in bookmarkedAyahKeys
            }
        } == true
    }
    val selectedAyahSavedTabIds = remember(allAyahBookmarks, selectedAyahSheet) {
        val ref = selectedAyahSheet ?: return@remember emptySet()
        allAyahBookmarks
            .filter { it.surahNumber == ref.surah && it.ayahNumber == ref.ayah }
            .mapTo(HashSet()) { it.tabId }
    }
    val previewSurahName = remember(bundle, sliderPreviewPage) {
        bundle.getPage(sliderPreviewPage)?.headerSurah?.nameEnglish.orEmpty()
    }
    val anyOverlayOpen = showIndexSheet ||
        showSettingsSheet ||
        showCreditsDialog ||
        showBookmarkTabsSheet ||
        showShareScreen ||
        selectedAyahSheet != null
    val pageHorizontalPadding = 12.dp

    fun performJump(targetPage: Int, originPage: Int = currentPageNumber) {
        val safeTarget = targetPage.coerceIn(1, bundle.totalPages)
        if (safeTarget != originPage) {
            returnPage = originPage
            coroutineScope.launch {
                pagerState.scrollToPage(safeTarget - 1)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBgColor)
    ) {
        // LAYER 1: Fixed-size Mushaf canvas + subtle immersive chrome.
        // Never changes height or padding when floating overlay bars toggle.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = mushafHazeState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .pointerInput(Unit) {
                    detectTapGestures(onTap = {
                        if (!anyOverlayOpen) {
                            controlsVisible = !controlsVisible
                        }
                    })
                }
        ) {
            // Subtle top surah name (first surah on the page), alternating odd/even side.
            MushafImmersiveTopBar(
                surah = headerSurah,
                pageNumber = currentPageNumber,
                controlsVisible = controlsVisible,
                horizontalPadding = pageHorizontalPadding
            )

            // Right-to-left 604-page HorizontalPager
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val contentWidthPx = with(density) {
                    (maxWidth - pageHorizontalPadding * 2).toPx().coerceAtLeast(1f)
                }
                val contentHeight = maxHeight

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { index -> index + 1 },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("mushaf_pager")
                    ) { pageIndex ->
                        val pageNum = pageIndex + 1
                        val pageData = bundle.getPage(pageNum)
                        if (pageData != null) {
                            val pageTypeface = remember(bundle, pageNum) {
                                bundle.getPageTypeface(pageNum)
                            }
                            val pageFontFamily = remember(bundle, pageNum) {
                                bundle.getPageFontFamily(pageNum)
                            }
                            val p1Typeface = remember(bundle) { bundle.getPageTypeface(1) }
                            val p1FontFamily = remember(bundle) { bundle.getPageFontFamily(1) }

                            // One font size per page, computed from the widest line of THAT page.
                            val pageFontSizePx = remember(bundle, pageNum, contentWidthPx) {
                                val ratio = bundle.getPageMaxLineWidthRatio(pageNum)
                                (contentWidthPx / ratio) * 0.96f
                            }
                            val pageFontSize = with(density) { pageFontSizePx.toSp() }
                            val centeredWordGap = with(density) {
                                (pageFontSizePx * MushafRepository.CENTERED_WORD_GAP_RATIO).toDp()
                            }

                            MushafMadaniPageView(
                                pageData = pageData,
                                bundle = bundle,
                                pageTypeface = pageTypeface,
                                pageFontFamily = pageFontFamily,
                                p1Typeface = p1Typeface,
                                p1FontFamily = p1FontFamily,
                                fontSize = pageFontSize,
                                centeredWordGap = centeredWordGap,
                                horizontalPadding = pageHorizontalPadding,
                                availableHeight = contentHeight,
                                wordColor = primaryText,
                                isDark = isDark,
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
                }
            }

            // Subtle bottom page number + empty Hizb placeholder slot, alternating odd/even sides.
            MushafImmersiveBottomBar(
                pageNumber = currentPageNumber,
                controlsVisible = controlsVisible,
                horizontalPadding = pageHorizontalPadding
            )
        }

        // LAYER 2: Floating glass top bar (slide + fade animation, overlaid without resizing page).
        AnimatedVisibility(
            visible = controlsVisible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { -it } + fadeIn(tween(200))
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { -it } + fadeOut(tween(160))
            },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            MushafFloatingTopBar(
                hazeState = mushafHazeState,
                isDark = isDark,
                isBookmarked = isCurrentPageBookmarked,
                onBack = onBack,
                onToggleBookmark = { showBookmarkTabsSheet = true },
                onOpenIndex = { showIndexSheet = true },
                onOpenSettings = { showSettingsSheet = true }
            )
        }

        // LAYER 3: Floating bottom stack (Return pill, drag popup, and glass bottom panel).
        val bottomOverlayPadding by animateDpAsState(
            targetValue = if (controlsVisible) 12.dp else 36.dp,
            animationSpec = if (isReducedMotion) snap() else tween(220, easing = FastOutSlowInEasing),
            label = "mushaf_bottom_overlay_padding"
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = bottomOverlayPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Slider drag popup: "Surah name  N/604"
            AnimatedVisibility(
                visible = controlsVisible && isDraggingSlider,
                enter = if (isReducedMotion) fadeIn(snap()) else fadeIn(tween(120)),
                exit = if (isReducedMotion) fadeOut(snap()) else fadeOut(tween(140))
            ) {
                MushafSliderDragPopup(
                    surahName = previewSurahName,
                    previewPage = sliderPreviewPage,
                    totalPages = bundle.totalPages,
                    hazeState = mushafHazeState,
                    isDark = isDark
                )
            }

            // Return button showing previous page after a slider, index, or search jump.
            val prevPage = returnPage
            AnimatedVisibility(
                visible = prevPage != null &&
                    !isDraggingSlider &&
                    !showIndexSheet &&
                    !showSettingsSheet &&
                    !showBookmarkTabsSheet &&
                    !showShareScreen &&
                    selectedAyahSheet == null,
                enter = if (isReducedMotion) fadeIn(snap()) else fadeIn(tween(180)),
                exit = if (isReducedMotion) fadeOut(snap()) else fadeOut(tween(150))
            ) {
                if (prevPage != null) {
                    MushafReturnPill(
                        previousPage = prevPage,
                        hazeState = mushafHazeState,
                        isDark = isDark,
                        onReturn = {
                            val target = returnPage
                            returnPage = null
                            if (target != null && target != currentPageNumber) {
                                coroutineScope.launch {
                                    pagerState.scrollToPage((target - 1).coerceIn(0, bundle.totalPages - 1))
                                }
                            }
                        }
                    )
                }
            }

            // Bottom glass panel with RTL tick-mark page slider (slide + fade animation).
            AnimatedVisibility(
                visible = controlsVisible,
                enter = if (isReducedMotion) {
                    fadeIn(snap())
                } else {
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
                },
                exit = if (isReducedMotion) {
                    fadeOut(snap())
                } else {
                    slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
                }
            ) {
                MushafFloatingBottomPanel(
                    currentPage = currentPageNumber,
                    totalPages = bundle.totalPages,
                    surahName = if (isDraggingSlider) previewSurahName else headerSurah?.nameEnglish.orEmpty(),
                    isDragging = isDraggingSlider,
                    previewPage = sliderPreviewPage,
                    hazeState = mushafHazeState,
                    isDark = isDark,
                    onDragStart = { origin, target ->
                        sliderOriginPage = origin
                        sliderPreviewPage = target
                        isDraggingSlider = true
                    },
                    onDragPageChange = { target ->
                        sliderPreviewPage = target
                    },
                    onDragEnd = { target ->
                        isDraggingSlider = false
                        performJump(targetPage = target, originPage = sliderOriginPage)
                    },
                    onDragCancel = {
                        isDraggingSlider = false
                    }
                )
            }
        }

        // LAYER 4: In-window glass Index / Search sheet (untouched).
        MushafIndexSheet(
            visible = showIndexSheet,
            bundle = bundle,
            currentPage = currentPageNumber,
            currentSurahNumber = headerSurah?.number,
            bookmarks = emptyList(),
            hazeState = mushafHazeState,
            isDark = isDark,
            onJumpToPage = { targetPage ->
                showIndexSheet = false
                performJump(targetPage = targetPage, originPage = currentPageNumber)
            },
            onRemoveBookmark = {},
            onDismiss = { showIndexSheet = false }
        )

        // LAYER 5: In-window glass Reader Settings sheet.
        MushafSettingsSheet(
            visible = showSettingsSheet,
            themeMode = themeMode,
            keepScreenOn = keepScreenOn,
            hazeState = mushafHazeState,
            isDark = isDark,
            onSelectThemeMode = onSelectThemeMode,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onOpenCredits = { showCreditsDialog = true },
            onDismiss = { showSettingsSheet = false }
        )

        // LAYER 6: Ayah selection action sheet (Bookmark tabs, Share, Copy, Translation).
        MushafAyahActionSheet(
            visible = selectedAyahSheet != null,
            ayahRef = selectedAyahSheet,
            verseContent = selectedVerseContent,
            isLoadingVerse = isLoadingVerseContent,
            tabs = bookmarkTabs,
            savedTabIds = selectedAyahSavedTabIds,
            hazeState = mushafHazeState,
            isDark = isDark,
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

        // LAYER 7: Bookmark Tabs screen opened by the top bar Bookmark icon.
        MushafBookmarkTabsSheet(
            visible = showBookmarkTabsSheet,
            bundle = bundle,
            tabs = bookmarkTabs,
            allBookmarks = allAyahBookmarks,
            hazeState = mushafHazeState,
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

        // LAYER 8: Full-screen Ayah Share card composer opened from the ayah sheet.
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
private fun MushafMadaniPageView(
    pageData: MushafPageData,
    bundle: MushafBundle,
    pageTypeface: Typeface,
    pageFontFamily: FontFamily,
    p1Typeface: Typeface,
    p1FontFamily: FontFamily,
    fontSize: TextUnit,
    centeredWordGap: Dp,
    horizontalPadding: Dp,
    availableHeight: Dp,
    wordColor: Color,
    isDark: Boolean,
    highlightedAyah: MushafAyahRef?,
    onToggleControls: () -> Unit,
    onWordLongPress: (surah: Int, ayah: Int) -> Unit
) {
    val isOpeningPage = pageData.pageNumber == 1 || pageData.pageNumber == 2
    val verticalPadding = if (isOpeningPage) 20.dp else 8.dp
    val lineArrangement = if (isOpeningPage) {
        Arrangement.spacedBy(
            space = ((availableHeight - verticalPadding * 2) / 20f).coerceIn(8.dp, 20.dp),
            alignment = Alignment.CenterVertically
        )
    } else {
        Arrangement.SpaceEvenly
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalArrangement = lineArrangement,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        pageData.lines.forEach { line ->
            when (line.type) {
                MushafLineType.SURAH_NAME -> {
                    MushafSurahHeader(
                        line = line,
                        bundle = bundle,
                        isDark = isDark
                    )
                }

                MushafLineType.BASMALLAH -> {
                    // Basmallah line uses word IDs 1-4 rendered exclusively with p1.ttf.
                    MushafWordLine(
                        line = line,
                        typeface = p1Typeface,
                        fontFamily = p1FontFamily,
                        fontSize = fontSize,
                        centeredWordGap = centeredWordGap,
                        forceCentered = true,
                        wordColor = wordColor,
                        isDark = isDark,
                        enableAyahSelection = false,
                        highlightedAyah = null,
                        onToggleControls = onToggleControls,
                        onWordLongPress = onWordLongPress
                    )
                }

                MushafLineType.AYAH -> {
                    MushafWordLine(
                        line = line,
                        typeface = pageTypeface,
                        fontFamily = pageFontFamily,
                        fontSize = fontSize,
                        centeredWordGap = centeredWordGap,
                        forceCentered = isOpeningPage || line.isCentered,
                        wordColor = wordColor,
                        isDark = isDark,
                        enableAyahSelection = true,
                        highlightedAyah = highlightedAyah,
                        onToggleControls = onToggleControls,
                        onWordLongPress = onWordLongPress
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
    isDark: Boolean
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
        val frameAspect = frame.bitmap.width.toFloat() / frame.bitmap.height.toFloat()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(frameAspect),
            contentAlignment = Alignment.Center
        ) {
            val frameWidth = maxWidth
            val frameHeight = maxHeight
            // Measured transparent center inside 6400x800 surah_frame.png:
            // clear width ~44.8% at 60% height (safe inner box: 42% w × 54% h).
            val safeCenterWidth = frameWidth * 0.42f
            val safeCenterHeight = frameHeight * 0.54f
            val density = LocalDensity.current
            val headerFontSize = remember(bundle, nameLigature, safeCenterWidth, safeCenterHeight, density) {
                val safeWidthPx = with(density) { safeCenterWidth.toPx() }
                val safeHeightPx = with(density) { safeCenterHeight.toPx() }
                val gapPx = with(density) { 2.dp.toPx() }
                val refPx = 100f
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = bundle.surahTypeface
                    textSize = refPx
                }
                val iconRatio = paint.measureText(bundle.surahIconLigature) / refPx
                val nameRatio = paint.measureText(nameLigature) / refPx
                val combinedRatio = (iconRatio + nameRatio).coerceAtLeast(0.5f)
                val maxByWidth = ((safeWidthPx - gapPx).coerceAtLeast(1f) / combinedRatio) * 0.94f
                val maxByHeight = safeHeightPx * 0.78f
                with(density) { minOf(maxByWidth, maxByHeight).coerceAtLeast(1f).toSp() }
            }

            // Preserve original frame colors and aspect ratio with ContentScale.Fit (no stretch, no tint).
            Image(
                bitmap = frame.bitmap.asImageBitmap(),
                contentDescription = line.surah?.nameEnglish ?: "Surah header",
                contentScale = ContentScale.Fit,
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
                modifier = Modifier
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
    centeredWordGap: Dp,
    forceCentered: Boolean,
    wordColor: Color,
    isDark: Boolean,
    enableAyahSelection: Boolean,
    highlightedAyah: MushafAyahRef?,
    onToggleControls: () -> Unit,
    onWordLongPress: (surah: Int, ayah: Int) -> Unit
) {
    val arrangement = if (forceCentered) {
        Arrangement.spacedBy(centeredWordGap, Alignment.CenterHorizontally)
    } else {
        Arrangement.SpaceBetween
    }
    val highlightColor = if (isDark) {
        HeroAccentTintDark.copy(alpha = 0.22f)
    } else {
        Color.semanticPrimaryAccent.copy(alpha = 0.14f)
    }
    val currentOnToggleControls by rememberUpdatedState(onToggleControls)
    val currentOnWordLongPress by rememberUpdatedState(onWordLongPress)

    // Explicit RTL Row with one Text per word; never wraps.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            line.words.forEach { word ->
                val isHighlighted = enableAyahSelection &&
                    highlightedAyah != null &&
                    word.surah > 0 &&
                    word.ayah > 0 &&
                    word.surah == highlightedAyah.surah &&
                    word.ayah == highlightedAyah.ayah

                // Draw-only highlight + long-press detector: zero change to word size or spacing.
                val wordModifier = if (enableAyahSelection && word.surah > 0 && word.ayah > 0) {
                    Modifier
                        .drawBehind {
                            if (isHighlighted) {
                                val bleedPx = 2.dp.toPx()
                                val radiusPx = 4.dp.toPx()
                                drawRoundRect(
                                    color = highlightColor,
                                    topLeft = Offset(-bleedPx, 0f),
                                    size = Size(size.width + bleedPx * 2f, size.height),
                                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                                )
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
                        fallbackColor = wordColor,
                        modifier = wordModifier
                    )
                } else {
                    Text(
                        text = word.text,
                        fontFamily = fontFamily,
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.85f,
                        color = wordColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = wordModifier
                    )
                }
            }
        }
    }
}

/**
 * Renders the ayah-end ornament word without changing its measured size, baseline, or line spacing:
 * - Solid #FFFFFF circle behind the ornament sized strictly inside its outer edge (light & dark).
 * - Radial gradient fill: #0B1F6B (0-22%), #0A5EC0 (42%), #3A9FD9 (62%), #62C4E0 (80%).
 * - Thin ~0.25dp #0B1F6B outline drawn over the fill.
 */
@Composable
private fun MushafAyahOrnamentWord(
    word: MushafWordItem,
    typeface: Typeface,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    fallbackColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var textLayoutResult by remember(word.id, word.text, fontSize) {
        mutableStateOf<TextLayoutResult?>(null)
    }
    val fontSizePx = with(density) { fontSize.toPx() }
    val outlineWidthPx = with(density) { 0.25.dp.toPx() }

    val fillPaint = remember(typeface, fontSizePx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            style = Paint.Style.FILL
        }
    }
    val strokePaint = remember(typeface, fontSizePx, outlineWidthPx) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            style = Paint.Style.STROKE
            strokeWidth = outlineWidthPx
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            color = 0xFF0B1F6B.toInt()
        }
    }
    val glyphPath = remember { AndroidPath() }
    val glyphBounds = remember { RectF() }
    val shaderCache = remember(fontSizePx) {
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
        lineHeight = fontSize * 1.85f,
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
            val minDim = minOf(glyphBounds.width(), glyphBounds.height())
            val maxDim = maxOf(glyphBounds.width(), glyphBounds.height())
            if (minDim <= 0f || maxDim <= 0f) {
                drawContent()
                return@drawWithContent
            }

            // 1. White #FFFFFF circle behind the ornament, sized strictly inside its outer edge.
            drawCircle(
                color = Color.White,
                radius = minDim * 0.36f,
                center = Offset(cx, cy)
            )

            // 2. Radial gradient fill + 3. Thin ~0.25dp #0B1F6B outline over the fill.
            val gradRadius = maxDim * 0.50f
            val shader = if (shaderCache.cx == cx && shaderCache.cy == cy && shaderCache.r == gradRadius) {
                shaderCache.shader
            } else {
                RadialGradient(
                    cx,
                    cy,
                    gradRadius,
                    MushafOrnamentColors,
                    MushafOrnamentStops,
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
