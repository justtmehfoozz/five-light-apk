package com.example.ui.screens

import androidx.compose.ui.res.stringResource
import com.example.R
import android.content.Intent
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.rememberPredictiveBackState
import com.example.ui.theme.semanticDockBorder

import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticSuccess
import com.example.ui.theme.semanticError
import com.example.ui.theme.semanticSurface
import com.example.ui.theme.semanticSurfaceElevated
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticBackground
import com.example.ui.theme.semanticWarning


import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.theme.*
import com.example.ui.theme.FiveLightMotion
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.fiveLightPressable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.CloudDownload
import com.example.data.audio.BulkDownloadPhase
import com.example.data.audio.SurahDownloadStatus
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.db.BookmarkEntity
import com.example.data.model.QuranLastRead
import com.example.data.model.QuranTranslation
import com.example.data.model.QuranWordInfo
import com.example.data.model.Surah
import com.example.data.model.Verse
import com.example.data.util.QuranData
import com.example.ui.components.CenteredGlassActionHeader
import com.example.ui.components.MorphMenu
import com.example.ui.components.PageHeader
import com.example.ui.components.SegmentedTabs
import com.example.ui.components.SurahOverviewContent
import com.example.ui.components.TopProgressiveBlurContainer
import com.example.ui.components.WordExplorerBottomSheet
import com.example.ui.components.fiveLightDockGlass
import com.example.ui.theme.ArabicTextStyle
import com.example.ui.theme.SerifHeaderFont
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

@Composable
fun QuranScreen(
    dailyQuranGoal: Int = 0,
    onSetDailyGoal: (Int) -> Unit = {},
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedSurah: Surah?,
    verses: List<Verse>,
    onSelectSurah: (Surah) -> Unit,
    fontSizeSp: Float,
    onFontSizeChange: (Float) -> Unit,
    showEnglishTranslation: Boolean,
    onToggleEnglish: () -> Unit,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onSelectTranslation: (QuranTranslation) -> Unit = {},
    isNightReadingMode: Boolean,
    onToggleNightReading: () -> Unit,
    playingSurahNumberProvider: () -> Int?,
    playingVerseNumberProvider: () -> Int?,
    isPlayingAudioProvider: () -> Boolean,
    isLoadingAudioProvider: () -> Boolean = { false },
    audioProgressProvider: () -> Float = { 0f },
    surahPlaybackProgress: androidx.compose.runtime.State<Map<Int, Float>>,
    surahDownloadStates: Map<Int, SurahDownloadStatus> = emptyMap(),
    completedTickSurahs: Set<Int> = emptySet(),
    onDownloadSurah: (Int) -> Unit = {},
    onDeleteDownloadedSurah: (Int) -> Unit = {},
    isBulkDownloadingQuran: Boolean = false,
    bulkDownloadPhase: BulkDownloadPhase = if (isBulkDownloadingQuran) BulkDownloadPhase.DOWNLOADING else BulkDownloadPhase.IDLE,
    bulkDownloadedCount: Int = 0,
    bulkDownloadProgress: Float = 0f,
    bulkDownloadStatusText: String = "",
    onDownloadAll114Surahs: () -> Unit = {},
    onCancelBulkDownload: () -> Unit = {},
    onPlayVerseAudio: (Verse) -> Unit,
    onPlaySurah: (Surah) -> Unit = {},
    bookmarks: List<BookmarkEntity>,
    onToggleBookmark: (Verse, Boolean) -> Unit,
    onToggleSurahBookmark: (Surah, Boolean) -> Unit = { _, _ -> },
    lastReadPosition: QuranLastRead? = null,
    surahScrollPositions: androidx.compose.runtime.State<Map<Int, Int>>,
    onSaveScrollPosition: (surahNumber: Int, verseIndex: Int) -> Unit = { _, _ -> },
    onSaveReadingPosition: (surahNumber: Int, verseNumber: Int, verseIndex: Int) -> Unit = { s, _, i ->
        onSaveScrollPosition(s, i)
    },
    onRecordRecentlyAccessed: (surahNumber: Int, verseNumber: Int) -> Unit = { _, _ -> },
    onGetScrollPosition: (surahNumber: Int) -> Int = { 0 },
    initialOpenReadingView: Boolean = false,
    onResetInitialReadingView: () -> Unit = {},
    initialTargetVerseNumber: Int = 0,
    onResetInitialTargetVerse: () -> Unit = {},
    onScrolledAwayFromActiveVerseChange: (Boolean) -> Unit = {},
    jumpToActiveVerseTrigger: Long = 0L,
    isActiveTab: Boolean = true,
    onReadingModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0: All Surahs, 1: Bookmarks
    var isReadingViewActive by rememberSaveable { mutableStateOf(false) }
    var surahSubTab by rememberSaveable { mutableIntStateOf(0) } // 0: Read, 1: Overview & Map
    var showFontSizeControls by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var activeLensVerse by remember { mutableStateOf<Verse?>(null) }
    var activeWordInfo by remember { mutableStateOf<QuranWordInfo?>(null) }
    var quickActionSurah by remember { mutableStateOf<Surah?>(null) }
    var contextMenuVerse by remember { mutableStateOf<Verse?>(null) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isReadingViewActive) {
        if (!isReadingViewActive) {
            surahSubTab = 0
            showOverflowMenu = false
        }
        onReadingModeChange(isReadingViewActive)
    }

    LaunchedEffect(selectedSurah?.number) {
        surahSubTab = 0
        showOverflowMenu = false
    }

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val isReducedMotion = remember {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1.0f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }

    val naturalFlingBehavior = rememberNaturalFlingBehavior()

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(2000)
            feedbackMessage = null
        }
    }

    var hasCompletedEntrance by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!hasCompletedEntrance) {
            kotlinx.coroutines.delay(550)
            hasCompletedEntrance = true
        }
    }

    var pendingTargetVerse by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(initialOpenReadingView, initialTargetVerseNumber) {
        if (initialOpenReadingView && selectedSurah != null) {
            if (initialTargetVerseNumber > 0) {
                pendingTargetVerse = initialTargetVerseNumber
            }
            isReadingViewActive = true
            surahSubTab = 0
            onReadingModeChange(true)
            onResetInitialReadingView()
            if (initialTargetVerseNumber > 0) {
                onResetInitialTargetVerse()
            }
        }
    }

    val surahListState = rememberSaveable(saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() }
    val bookmarksListState = rememberSaveable(saver = androidx.compose.foundation.lazy.LazyListState.Saver) { androidx.compose.foundation.lazy.LazyListState() }

    val bgContainer = MaterialTheme.colorScheme.background
    val textPrimary = MaterialTheme.colorScheme.onSurface
    val cardBg = MaterialTheme.colorScheme.surface

    val quranPredictiveState = rememberPredictiveBackState()
    val isQuranBackActive = showOverflowMenu || showFontSizeControls || activeLensVerse != null || quickActionSurah != null || contextMenuVerse != null || isReadingViewActive

    RegisterPredictiveBackHandler(
        enabled = isActiveTab && isQuranBackActive,
        backState = quranPredictiveState,
        onBack = {
            if (showOverflowMenu) {
                showOverflowMenu = false
            } else if (showFontSizeControls) {
                showFontSizeControls = false
            } else if (activeLensVerse != null) {
                activeLensVerse = null
            } else if (quickActionSurah != null) {
                quickActionSurah = null
            } else if (contextMenuVerse != null) {
                contextMenuVerse = null
            } else if (isReadingViewActive) {
                if (surahSubTab == 1) {
                    surahSubTab = 0
                } else {
                    isReadingViewActive = false
                    onReadingModeChange(false)
                }
            }
        }
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgContainer)
    ) {
        val isMotionReduced = rememberIsReducedMotion()
        val currentSurah = selectedSurah

        AnimatedContent(
            targetState = isReadingViewActive && currentSurah != null,
            transitionSpec = {
                if (targetState) {
                    FiveLightMotion.slideFadeForward(isMotionReduced)
                } else {
                    FiveLightMotion.slideFadeBackward(isMotionReduced)
                }
            },
            label = "QuranScreenViewTransition"
        ) { isReaderView ->
            if (isReaderView && currentSurah != null) {
            val listState = rememberSaveable(
                currentSurah.number,
                saver = androidx.compose.foundation.lazy.LazyListState.Saver
            ) {
                androidx.compose.foundation.lazy.LazyListState(
                    firstVisibleItemIndex = 0,
                    firstVisibleItemScrollOffset = 0
                )
            }

            val overviewListState = rememberSaveable(
                currentSurah.number,
                saver = androidx.compose.foundation.lazy.LazyListState.Saver
            ) {
                androidx.compose.foundation.lazy.LazyListState()
            }

            val surahOverview = remember(selectedSurah.number, context) {
                QuranData.getSurahOverview(context, selectedSurah.number)
            }

            val displayVerses = remember(selectedSurah.number, verses) {
                if (selectedSurah.number == 1 && verses.size == 7) {
                    // Exclude duplicate Bismillah (first raw item) and present the 6 actual verses numbered 1..6
                    verses.drop(1).mapIndexed { index, v ->
                        v.copy(
                            verseNumber = index + 1,
                            verseKey = "1:${index + 1}"
                        )
                    }
                } else {
                    verses
                }
            }

            val hasBismillah = remember(selectedSurah.number, displayVerses) {
                selectedSurah.number != 9 && displayVerses.none { it.verseNumber == 0 }
            }

            // Track whether the user actively scrolled during this reading session so
            // merely opening another Surah for reference never overwrites lastReadPosition.
            var hasUserScrolled by remember(currentSurah.number) { mutableStateOf(false) }

            LaunchedEffect(listState, currentSurah.number) {
                snapshotFlow { listState.isScrollInProgress }
                    .collect { inProgress ->
                        if (inProgress) {
                            hasUserScrolled = true
                        }
                    }
            }

            // Navigate directly to a requested Ayah (from Continue Reading, Recent chips,
            // Bookmarks, Lens, or Word Explorer). If targeting Ayah 1, land at index 0 so
            // the Bismillah block remains visible above it.
            LaunchedEffect(currentSurah.number, displayVerses.isNotEmpty(), pendingTargetVerse) {
                if (displayVerses.isNotEmpty() && pendingTargetVerse > 0) {
                    val verseIdx = displayVerses.indexOfFirst { it.verseNumber == pendingTargetVerse }
                        .takeIf { it >= 0 }
                        ?: (pendingTargetVerse - 1).coerceIn(0, displayVerses.lastIndex)
                    val targetListIdx = when {
                        verseIdx == 0 -> 0
                        hasBismillah -> verseIdx + 1
                        else -> verseIdx
                    }
                    listState.scrollToItem(targetListIdx, scrollOffset = 0)
                    pendingTargetVerse = 0
                }
            }

            // Save scroll & actual reading position as user actively scrolls (debounced to avoid jank)
            LaunchedEffect(listState, currentSurah.number, displayVerses.size, hasBismillah) {
                snapshotFlow { listState.firstVisibleItemIndex }
                    .distinctUntilChanged()
                    .debounce(250L)
                    .collect { listIndex ->
                        if (hasUserScrolled && displayVerses.isNotEmpty() && listIndex >= 0) {
                            val actualVerseIdx = if (hasBismillah) {
                                (listIndex - 1).coerceIn(0, displayVerses.lastIndex)
                            } else {
                                listIndex.coerceIn(0, displayVerses.lastIndex)
                            }
                            val actualVerse = displayVerses.getOrNull(actualVerseIdx)
                            if (actualVerse != null) {
                                onSaveReadingPosition(currentSurah.number, actualVerse.verseNumber, actualVerseIdx)
                            }
                        }
                    }
            }

            DisposableEffect(currentSurah.number) {
                onDispose {
                    if (hasUserScrolled && displayVerses.isNotEmpty()) {
                        val listIndex = listState.firstVisibleItemIndex
                        if (listIndex >= 0) {
                            val actualVerseIdx = if (hasBismillah) {
                                (listIndex - 1).coerceIn(0, displayVerses.lastIndex)
                            } else {
                                listIndex.coerceIn(0, displayVerses.lastIndex)
                            }
                            val actualVerse = displayVerses.getOrNull(actualVerseIdx)
                            if (actualVerse != null) {
                                onSaveReadingPosition(currentSurah.number, actualVerse.verseNumber, actualVerseIdx)
                            }
                        }
                    }
                }
            }

            var userPausedAutoScroll by remember { mutableStateOf(false) }
            val coroutineScope = rememberCoroutineScope()

            // Find playing item index in the list
            val currentPlayingIndex = remember(playingVerseNumberProvider(), playingSurahNumberProvider(), currentSurah.number, displayVerses, hasBismillah) {
                if (playingSurahNumberProvider() == currentSurah.number && playingVerseNumberProvider() != null && displayVerses.isNotEmpty()) {
                    val rawIndex = displayVerses.indexOfFirst { it.verseNumber == playingVerseNumberProvider() }
                    if (rawIndex >= 0) {
                        if (hasBismillah) rawIndex + 1 else rawIndex
                    } else if (playingVerseNumberProvider() == 0 && hasBismillah) {
                        0
                    } else -1
                } else -1
            }

            // Track user scroll interactions: respect manual scrolling with robust hysteresis (SHOW_THRESHOLD = 400dp, HIDE_THRESHOLD = 200dp)
            val currentDensity = LocalDensity.current
            LaunchedEffect(listState, currentPlayingIndex) {
                if (currentPlayingIndex < 0) {
                    userPausedAutoScroll = false
                    return@LaunchedEffect
                }
                snapshotFlow {
                    val info = listState.layoutInfo
                    val visibleItems = info.visibleItemsInfo
                    if (visibleItems.isEmpty()) return@snapshotFlow userPausedAutoScroll
                    val activeItem = visibleItems.firstOrNull { it.index == currentPlayingIndex }
                    if (activeItem != null) {
                        false
                    } else {
                        val firstVis = visibleItems.first()
                        val lastVis = visibleItems.last()
                        val avgItemSize = (visibleItems.sumOf { it.size }.toFloat() / visibleItems.size).coerceAtLeast(100f)
                        val vpHeight = (info.viewportEndOffset - info.viewportStartOffset).toFloat()
                        val distancePx = if (currentPlayingIndex < firstVis.index) {
                            val itemDiff = (firstVis.index - currentPlayingIndex).toFloat()
                            (itemDiff * avgItemSize + firstVis.offset).coerceAtLeast(0f)
                        } else {
                            val itemDiff = (currentPlayingIndex - lastVis.index).toFloat()
                            val lastItemBottom = (lastVis.offset + lastVis.size).toFloat()
                            (itemDiff * avgItemSize + (lastItemBottom - vpHeight)).coerceAtLeast(0f)
                        }
                        val distanceDp = distancePx / currentDensity.density
                        if (userPausedAutoScroll) {
                            // Hysteresis: stay paused until user returns within 200dp
                            distanceDp > 200f
                        } else {
                            // Pause once user scrolls 400dp away
                            distanceDp >= 400f
                        }
                    }
                }
                .distinctUntilChanged()
                .collect { isFarAway ->
                    userPausedAutoScroll = isFarAway
                }
            }

            // Sync scrolled-away status with parent / bottom audio dock
            LaunchedEffect(userPausedAutoScroll, currentPlayingIndex, isReadingViewActive, selectedSurah.number, playingSurahNumberProvider()) {
                val isAway = userPausedAutoScroll && (currentPlayingIndex >= 0) && isReadingViewActive && (selectedSurah.number == playingSurahNumberProvider())
                onScrolledAwayFromActiveVerseChange(isAway)
            }

            // Handle jump to active verse trigger: smoothly scroll to active verse, hiding pill as viewport arrives
            LaunchedEffect(jumpToActiveVerseTrigger) {
                if (jumpToActiveVerseTrigger > 0L && currentPlayingIndex >= 0) {
                    val targetScrollIndex = (currentPlayingIndex - 1).coerceAtLeast(0)
                    if (isReducedMotion) {
                        listState.scrollToItem(targetScrollIndex)
                    } else {
                        listState.animateScrollToItem(
                            index = targetScrollIndex,
                            scrollOffset = 0
                        )
                    }
                    userPausedAutoScroll = false
                }
            }

            // Auto-scroll list smoothly to keep currently playing verse in view when not paused by manual scrolling
            LaunchedEffect(currentPlayingIndex, userPausedAutoScroll) {
                if (currentPlayingIndex >= 0 && !userPausedAutoScroll) {
                    val targetScrollIndex = (currentPlayingIndex - 1).coerceAtLeast(0)
                    if (isReducedMotion) {
                        listState.scrollToItem(targetScrollIndex)
                    } else {
                        listState.animateScrollToItem(
                            index = targetScrollIndex,
                            scrollOffset = 0
                        )
                    }
                }
            }

            val headerHazeState = remember { HazeState() }
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            var measuredHeaderHeight by remember { mutableStateOf<Dp?>(null) }
            val headerAnchorHeight = measuredHeaderHeight ?: (statusBarTop + 56.dp)
            val listTopPadding = headerAnchorHeight + 8.dp
            val surahPillSubtitle = "\u2066${selectedSurah.versesCount} ayahs • \u2067${selectedSurah.nameArabic}\u2069\u2069"

            // Detailed Verse Reader View
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgContainer)
            ) {
                TopProgressiveBlurContainer(
                    anchorHeight = headerAnchorHeight,
                    backgroundColor = bgContainer,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .haze(state = headerHazeState)
                            .background(bgContainer)
                    ) {
                        AnimatedContent(
                            targetState = surahSubTab,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
                            },
                            label = "surah_subtab_transition",
                            modifier = Modifier.fillMaxSize()
                        ) { activeSubTab ->
                            if (activeSubTab == 1) {
                                val currentReadingVerseNumber = remember(listState.firstVisibleItemIndex, displayVerses, hasBismillah) {
                                    val visibleIdx = listState.firstVisibleItemIndex
                                    val verseIdx = if (hasBismillah) (visibleIdx - 1).coerceAtLeast(0) else visibleIdx
                                    displayVerses.getOrNull(verseIdx)?.verseNumber ?: 1
                                }

                                SurahOverviewContent(
                                    surah = selectedSurah,
                                    overview = surahOverview,
                                    currentReadingVerseNumber = currentReadingVerseNumber,
                                    listState = overviewListState,
                                    topContentPadding = listTopPadding,
                                    onNavigateToVerse = { verseNum ->
                                        surahSubTab = 0
                                        coroutineScope.launch {
                                            val targetVerseIndex = if (displayVerses.isNotEmpty()) {
                                                val match = displayVerses.indexOfFirst { it.verseNumber == verseNum }
                                                if (match >= 0) {
                                                    if (hasBismillah && match > 0) match + 1 else match
                                                } else 0
                                            } else 0
                                            if (isReducedMotion) {
                                                listState.scrollToItem(targetVerseIndex)
                                            } else {
                                                listState.animateScrollToItem(targetVerseIndex)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                        // Verses List with Shimmer Skeletons
                        AnimatedContent(
                            targetState = displayVerses.isEmpty(),
                            transitionSpec = {
                                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
                            },
                            label = "verses_loading_transition"
                        ) { isLoading ->
                            if (isLoading) {
                                val isReducedMotionSkeleton = rememberIsReducedMotion()
                                val shimmerAlphaProvider: () -> Float = if (!isReducedMotionSkeleton) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "quran_skeleton_shimmer")
                                    val shimmerAlphaState = infiniteTransition.animateFloat(
                                        initialValue = 0.06f,
                                        targetValue = 0.10f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(durationMillis = 1350, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "shimmer_alpha"
                                    )
                                    remember(shimmerAlphaState) { { shimmerAlphaState.value } }
                                } else {
                                    remember { { 0.08f } }
                                }

                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    contentPadding = PaddingValues(
                                        start = 20.dp,
                                        end = 20.dp,
                                        top = listTopPadding,
                                        bottom = 140.dp
                                    ),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(4, key = { it }, contentType = { "verse_skeleton" }) {
                                        VerseCardSkeleton(
                                            isNightMode = isNightReadingMode,
                                            shimmerAlphaProvider = shimmerAlphaProvider
                                        )
                                    }
                                    item(contentType = "reader_spacer") {
                                        Spacer(modifier = Modifier.height(140.dp))
                                    }
                                }
                            } else {
                                val bookmarkedKeys = remember(bookmarks) {
                                    bookmarks.map { "${it.surahNumber}_${it.verseNumber}" }.toSet()
                                }

                                Box(modifier = Modifier.fillMaxSize()) {
                                    LazyColumn(
                                        state = listState,
                                        flingBehavior = naturalFlingBehavior,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        contentPadding = PaddingValues(
                                            start = 20.dp,
                                            end = 20.dp,
                                            top = listTopPadding,
                                            bottom = 140.dp
                                        ),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        if (selectedSurah.number != 9 && displayVerses.none { it.verseNumber == 0 }) {
                                            item(
                                                key = "bismillah_header_${selectedSurah.number}",
                                                contentType = "bismillah_header"
                                            ) {
                                                val bismillahVerse = remember(selectedSurah.number) {
                                                    com.example.data.util.QuranData.getSurahBismillah(selectedSurah.number) ?: Verse(
                                                        surahNumber = selectedSurah.number,
                                                        verseNumber = 0,
                                                        textArabic = com.example.data.util.QuranData.BISMILLAH_ARABIC,
                                                        textEnglish = com.example.data.util.QuranData.BISMILLAH_ENGLISH,
                                                        textRomanUrdu = com.example.data.util.QuranData.BISMILLAH_ROMAN_URDU,
                                                        audioUrl = com.example.data.util.QuranData.BISMILLAH_AUDIO_URL,
                                                        verseKey = "${selectedSurah.number}:0"
                                                    )
                                                }
                                                val isBismillahBookmarked = bookmarkedKeys.contains("${bismillahVerse.surahNumber}_${bismillahVerse.verseNumber}")

                                                val onPlayBismillah = remember(bismillahVerse) { { onPlayVerseAudio(bismillahVerse) } }
                                                val onBookmarkBismillah = remember(bismillahVerse, isBismillahBookmarked) { { onToggleBookmark(bismillahVerse, isBismillahBookmarked) } }
                                                val onLensBismillah = remember(bismillahVerse) { { activeLensVerse = bismillahVerse } }
                                                val onLongClickBismillah = remember(bismillahVerse) {
                                                    {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        contextMenuVerse = bismillahVerse
                                                    }
                                                }

                                                BismillahHeader(
                                                    verse = bismillahVerse,
                                                    fontSizeSp = fontSizeSp,
                                                    showTranslation = showEnglishTranslation,
                                                    selectedTranslation = selectedTranslation,
                                                    isPlayingAudioProvider = isPlayingAudioProvider,
                                                    isLoadingAudioProvider = isLoadingAudioProvider,
                                                    isBookmarked = isBismillahBookmarked,
                                                    playingSurahNumberProvider = playingSurahNumberProvider,
                                                    playingVerseNumberProvider = playingVerseNumberProvider,
                                                    onPlayAudio = onPlayBismillah,
                                                    onToggleBookmark = onBookmarkBismillah,
                                                    onOpenLens = onLensBismillah,
                                                    onLongClick = onLongClickBismillah,
                                                    onWordClick = { wordInfo -> activeWordInfo = wordInfo }
                                                )
                                            }
                                        }

                                        items(
                                            items = displayVerses,
                                            key = { it.verseKey },
                                            contentType = { "verse_card" }
                                        ) { verse ->
                                            val isBookmarked = bookmarkedKeys.contains("${verse.surahNumber}_${verse.verseNumber}")

                                            val onPlay = remember(verse) { { onPlayVerseAudio(verse) } }
                                            val onBookmark = remember(verse, isBookmarked) { { onToggleBookmark(verse, isBookmarked) } }
                                            val onLens = remember(verse) { { activeLensVerse = verse } }
                                            val onLong = remember(verse) {
                                                {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    contextMenuVerse = verse
                                                }
                                            }

                                            VerseCard(
                                                verse = verse,
                                                fontSizeSp = fontSizeSp,
                                                showTranslation = showEnglishTranslation,
                                                selectedTranslation = selectedTranslation,
                                                isNightMode = isNightReadingMode,
                                                playingSurahNumberProvider = playingSurahNumberProvider,
                                                playingVerseNumberProvider = playingVerseNumberProvider,
                                                isPlayingAudioProvider = isPlayingAudioProvider,
                                                isLoadingAudioProvider = isLoadingAudioProvider,
                                                isBookmarked = isBookmarked,
                                                onPlayAudio = onPlay,
                                                onToggleBookmark = onBookmark,
                                                onOpenLens = onLens,
                                                onLongClick = onLong,
                                                onWordClick = { wordInfo -> activeWordInfo = wordInfo }
                                            )
                                        }

                                        if (showEnglishTranslation && selectedTranslation == QuranTranslation.ROMAN_URDU) {
                                            item(
                                                key = "translation_credit",
                                                contentType = "translation_credit"
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.quran_translation_credit_roman_urdu),
                                                    style = MaterialTheme.typography.bodySmall.copy(
                                                        fontFamily = SpaceGrotesk,
                                                        fontSize = 11.5.sp
                                                    ),
                                                    color = Color.semanticMutedText,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 24.dp, vertical = 16.dp)
                                                        .testTag("quran_translation_credit")
                                                )
                                            }
                                        }

                                        item(
                                            key = "reader_bottom_spacer",
                                            contentType = "reader_spacer"
                                        ) {
                                            Spacer(modifier = Modifier.height(180.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                    }
                }

                // Font Size Slider Overlay positioned cleanly below the floating glass header
                if (showFontSizeControls) {
                    Card(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(top = listTopPadding, start = 20.dp, end = 20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, Color.semanticBorder)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Arabic Text Size: ${fontSizeSp.toInt()} sp",
                                style = MaterialTheme.typography.labelLarge,
                                color = textPrimary
                            )
                            Slider(
                                value = fontSizeSp,
                                onValueChange = onFontSizeChange,
                                valueRange = 18f..42f,
                                modifier = Modifier.testTag("font_size_slider")
                            )
                        }
                    }
                }

                // Symmetric floating glass header matching 99 Names of Allah (Back | Two-line Surah Pill | Spacer for MorphMenu)
                CenteredGlassActionHeader(
                    title = selectedSurah.nameEnglish,
                    subtitle = surahPillSubtitle,
                    hazeState = headerHazeState,
                    onBack = {
                        if (surahSubTab == 1) {
                            surahSubTab = 0
                        } else {
                            isReadingViewActive = false
                            onReadingModeChange(false)
                        }
                    },
                    trailingIcon = Icons.Default.MoreVert,
                    trailingContentDescription = "Reader options",
                    onTrailingClick = {},
                    titleColor = textPrimary,
                    iconTint = textPrimary,
                    backContentDescription = stringResource(R.string.action_back),
                    backButtonTestTag = "quran_reader_back_btn",
                    trailingButtonTestTag = "quran_reader_overflow_btn",
                    showTrailingButton = false,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .onSizeChanged { size ->
                            measuredHeaderHeight = with(currentDensity) { size.height.toDp() }
                        }
                )

                val menuTopPadding = measuredHeaderHeight
                    ?.let { 8.dp + ((it - statusBarTop - 8.dp - 48.dp) / 2).coerceAtLeast(0.dp) }
                    ?: 8.dp
                val isReaderDark = com.example.ui.theme.isAppInDarkTheme()

                // Morphing overflow menu — placed as the LAST child outside the blur source layer.
                MorphMenu(
                    open = showOverflowMenu,
                    onOpenChange = { showOverflowMenu = it },
                    menuWidth = 256.dp,
                    buttonContentDescription = "Reader options",
                    buttonTestTag = "quran_reader_overflow_btn",
                    glass = { shape ->
                        Modifier.fiveLightDockGlass(
                            hazeState = headerHazeState,
                            shape = shape,
                            isDark = isReaderDark
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Reader options",
                            tint = textPrimary
                        )
                    },
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(top = menuTopPadding, end = 15.dp)
                ) { close ->
                    val onSurface = MaterialTheme.colorScheme.onSurface
                    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

                    // Overview
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = showOverflowMenu) {
                                if (surahSubTab == 1) {
                                    surahSubTab = 0
                                } else {
                                    surahSubTab = 1
                                    showFontSizeControls = false
                                }
                                close()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("quran_reader_overview_option"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                            contentDescription = null,
                            tint = onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Overview",
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = if (surahSubTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (surahSubTab == 1) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Show Translation
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = showOverflowMenu) {
                                onToggleEnglish()
                                close()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Translate,
                            contentDescription = null,
                            tint = onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.quran_translation_toggle),
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = if (showEnglishTranslation) FontWeight.Bold else FontWeight.Normal,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (showEnglishTranslation) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Arabic Font Size
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = showOverflowMenu) {
                                showFontSizeControls = !showFontSizeControls
                                close()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FormatSize,
                            contentDescription = null,
                            tint = onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.quran_text_size),
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = if (showFontSizeControls) FontWeight.Bold else FontWeight.Normal,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (showFontSizeControls) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Active",
                                tint = onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    HorizontalDivider(
                        color = onSurface.copy(alpha = 0.14f),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    Text(
                        text = stringResource(R.string.quran_translation_section),
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )

                    // English
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = showOverflowMenu) {
                                onSelectTranslation(QuranTranslation.ENGLISH)
                                close()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("quran_translation_option_en"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.quran_translation_english),
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            fontWeight = if (selectedTranslation == QuranTranslation.ENGLISH) FontWeight.Bold else FontWeight.Normal,
                            color = onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedTranslation == QuranTranslation.ENGLISH) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Roman Urdu (with translator credit)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable(enabled = showOverflowMenu) {
                                onSelectTranslation(QuranTranslation.ROMAN_URDU)
                                close()
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("quran_translation_option_roman_urdu"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.quran_translation_roman_urdu),
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = if (selectedTranslation == QuranTranslation.ROMAN_URDU) FontWeight.Bold else FontWeight.Normal,
                                color = onSurface
                            )
                            Text(
                                text = QuranTranslation.ROMAN_URDU.creditLabel,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                color = onSurfaceVariant
                            )
                        }
                        if (selectedTranslation == QuranTranslation.ROMAN_URDU) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // Directory View (Surah List / Bookmarks)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
            ) {
                PageHeader(
                    title = "Holy Quran",
                    subtitle = null,
                    includeStatusBarPadding = false,
                    horizontalPadding = 0.dp,
                    titleColor = textPrimary
                )

                // Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("surah_search_input"),
                    placeholder = { Text("Search Surah name or number...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.semanticControl,
                        unfocusedContainerColor = Color.semanticControl,
                        focusedBorderColor = if (com.example.ui.theme.isAppInDarkTheme()) Color.semanticPrimaryAccent else Color.semanticDockBorder,
                        unfocusedBorderColor = if (com.example.ui.theme.isAppInDarkTheme()) Color.semanticBorder else Color.semanticDockBorder,
                        focusedTextColor = Color.semanticPrimaryText,
                        unfocusedTextColor = Color.semanticPrimaryText,
                        focusedLeadingIconColor = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticDockBorder,
                        unfocusedLeadingIconColor = if (com.example.ui.theme.isAppInDarkTheme()) Color.semanticSecondaryText else Color.semanticDockBorder,
                        focusedPlaceholderColor = Color.semanticMutedText,
                        unfocusedPlaceholderColor = Color.semanticMutedText
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Minimal Segmented Tabs: All Surahs, Bookmarks, Planner
                val quranTabs = remember { listOf("All Surahs", "Bookmarks", "Planner") }
                SegmentedTabs(
                    tabs = quranTabs,
                    selectedIndex = selectedTab,
                    onTabSelected = { selectedTab = it },
                    modifier = Modifier.fillMaxWidth(),
                    testTagPrefix = "quran_tab"
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (selectedTab == 0) {
                    // Filtered Surahs List - Uses shared GlobalSearchEngine for smart matching and ranking
                    val filteredSurahs = remember(searchQuery) {
                        if (searchQuery.isBlank()) {
                            QuranData.SURAHS_DIRECTORY
                        } else {
                            com.example.data.util.GlobalSearchEngine.searchSurahs(searchQuery)
                        }
                    }

                    LazyColumn(
                        state = surahListState,
                        flingBehavior = naturalFlingBehavior,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (searchQuery.isEmpty()) {
                            item(key = "bulk_audio_download_banner") {
                                val isBannerDark = isAppInDarkTheme()
                                val bannerAccent = if (isBannerDark) Color(0xFFA29BB8) else Color.semanticPrimaryAccent
                                val totalSurahs = QuranData.SURAHS_DIRECTORY.size
                                val effectivePhase = when {
                                    isBulkDownloadingQuran -> BulkDownloadPhase.DOWNLOADING
                                    else -> bulkDownloadPhase
                                }
                                val subtitleText = when (effectivePhase) {
                                    BulkDownloadPhase.DOWNLOADING -> bulkDownloadStatusText.ifBlank { "Downloading $bulkDownloadedCount/$totalSurahs" }
                                    BulkDownloadPhase.PAUSED -> bulkDownloadStatusText.ifBlank { "Paused · $bulkDownloadedCount/$totalSurahs downloaded" }
                                    BulkDownloadPhase.FAILED -> bulkDownloadStatusText.ifBlank { "Download failed · $bulkDownloadedCount/$totalSurahs downloaded" }
                                    BulkDownloadPhase.ALL_DOWNLOADED -> "All $totalSurahs Surahs downloaded"
                                    BulkDownloadPhase.IDLE -> bulkDownloadStatusText.ifBlank {
                                        if (bulkDownloadedCount > 0) "$bulkDownloadedCount/$totalSurahs Surahs downloaded"
                                        else "Download all $totalSurahs Surahs for 100% offline playback"
                                    }
                                }
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp)),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, Color.semanticBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(CircleShape)
                                                        .background(bannerAccent.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (effectivePhase == BulkDownloadPhase.ALL_DOWNLOADED) {
                                                            Icons.Filled.CheckCircle
                                                        } else {
                                                            Icons.Outlined.CloudDownload
                                                        },
                                                        contentDescription = null,
                                                        tint = bannerAccent,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Column {
                                                    Text(
                                                        text = "Offline-First Audio Recitation",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = textPrimary
                                                    )
                                                    Text(
                                                        text = subtitleText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (effectivePhase == BulkDownloadPhase.FAILED) {
                                                            Color.semanticError
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(8.dp))

                                            when (effectivePhase) {
                                                BulkDownloadPhase.DOWNLOADING -> {
                                                    Surface(
                                                        onClick = onCancelBulkDownload,
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = bannerAccent.copy(alpha = 0.14f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("bulk_download_pause_button")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Pause,
                                                                contentDescription = "Pause Download",
                                                                tint = bannerAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Pause",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = bannerAccent
                                                            )
                                                        }
                                                    }
                                                }
                                                BulkDownloadPhase.PAUSED -> {
                                                    Surface(
                                                        onClick = onDownloadAll114Surahs,
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = bannerAccent.copy(alpha = 0.14f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("bulk_download_resume_button")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.PlayArrow,
                                                                contentDescription = null,
                                                                tint = bannerAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Resume",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = bannerAccent
                                                            )
                                                        }
                                                    }
                                                }
                                                BulkDownloadPhase.FAILED -> {
                                                    Surface(
                                                        onClick = onDownloadAll114Surahs,
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = Color.semanticError.copy(alpha = 0.14f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("bulk_download_retry_button")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Refresh,
                                                                contentDescription = null,
                                                                tint = Color.semanticError,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Retry",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color.semanticError
                                                            )
                                                        }
                                                    }
                                                }
                                                BulkDownloadPhase.ALL_DOWNLOADED -> {
                                                    Text(
                                                        text = "All downloaded",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = bannerAccent,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)
                                                    )
                                                }
                                                BulkDownloadPhase.IDLE -> {
                                                    Surface(
                                                        onClick = onDownloadAll114Surahs,
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = bannerAccent.copy(alpha = 0.14f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("bulk_download_all_button")
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Filled.Download,
                                                                contentDescription = null,
                                                                tint = bannerAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = "Download All",
                                                                style = MaterialTheme.typography.labelMedium,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isBannerDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (effectivePhase == BulkDownloadPhase.DOWNLOADING ||
                                            effectivePhase == BulkDownloadPhase.PAUSED ||
                                            (effectivePhase == BulkDownloadPhase.FAILED && bulkDownloadProgress > 0f)
                                        ) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            androidx.compose.material3.LinearProgressIndicator(
                                                progress = { bulkDownloadProgress.coerceIn(0f, 1f) },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp)),
                                                color = if (effectivePhase == BulkDownloadPhase.FAILED) Color.semanticError else bannerAccent,
                                                trackColor = Color.semanticBorder
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        items(
                            items = filteredSurahs,
                            key = { it.number },
                            contentType = { "surah_list_item" }
                        ) { surah ->
                            val isPlayingThisSurah = playingSurahNumberProvider() == surah.number
                            val isLastReadSurah = playingSurahNumberProvider() == null && lastReadPosition?.surahNumber == surah.number
                            val isCurrent = isPlayingThisSurah || isLastReadSurah

                            val audioProgressVal by remember(surah.number) { androidx.compose.runtime.derivedStateOf { surahPlaybackProgress.value[surah.number] ?: 0f } }
                            val scrollPos by remember(surah.number) { androidx.compose.runtime.derivedStateOf { surahScrollPositions.value[surah.number] } }
                            val pos = scrollPos
                            val readingProgressVal = if (pos != null && surah.versesCount > 0) {
                                ((pos + 1).toFloat() / surah.versesCount.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val progress = if (audioProgressVal > 0f) audioProgressVal else readingProgressVal
                            val dlStatus = surahDownloadStates[surah.number]

                            val onDownload = remember(surah.number) { { onDownloadSurah(surah.number) } }
                            val onSurahClick = remember(surah) {
                                {
                                    onRecordRecentlyAccessed(surah.number, 1)
                                    pendingTargetVerse = 0
                                    onSelectSurah(surah)
                                    isReadingViewActive = true
                                }
                            }
                            val onSurahLongClick = remember(surah) { { quickActionSurah = surah } }

                            SurahListItem(
                                surah = surah,
                                isCurrent = isCurrent,
                                playbackProgress = progress,
                                downloadStatus = dlStatus,
                                showCompletionTick = surah.number in completedTickSurahs,
                                onDownloadClick = onDownload,
                                onClick = onSurahClick,
                                onLongClick = onSurahLongClick
                            )
                        }

                        item {
                            Spacer(modifier = Modifier.height(120.dp))
                        }
                    }
                } else if (selectedTab == 1) {
                    // Bookmarks List
                    if (bookmarks.isEmpty()) {
                        QuietEmptyState(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No bookmarked verses yet.\nTap the bookmark icon while reading to save verses.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = bookmarksListState,
                            flingBehavior = naturalFlingBehavior,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = bookmarks,
                                key = { "${it.surahNumber}_${it.verseNumber}" },
                                contentType = { "bookmark_list_item" }
                            ) { bookmark ->
                                Card(
                                    onClick = {
                                        val surahMeta = QuranData.SURAHS_DIRECTORY.find { it.number == bookmark.surahNumber }
                                        if (surahMeta != null) {
                                            val safeVerse = bookmark.verseNumber.coerceIn(1, surahMeta.versesCount)
                                            onRecordRecentlyAccessed(surahMeta.number, safeVerse)
                                            pendingTargetVerse = safeVerse
                                            onSelectSurah(surahMeta)
                                            isReadingViewActive = true
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                                ) {
                                    val isDarkScreen = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = "${bookmark.surahNameEnglish} (${bookmark.surahNameArabic}) - Verse ${bookmark.verseNumber}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isDarkScreen) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = bookmark.verseTextArabic,
                                            style = ArabicTextStyle.copy(fontSize = 20.sp),
                                            color = if (isDarkScreen) Color(0xFFF2F2EE) else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = bookmark.verseTextTranslation,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDarkScreen) Color(0xFFA8A8A2) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(120.dp))
                            }
                        }
                    }
                }
            }
        }

        // Part 5: Long-Press Surah Quick Actions Bottom Sheet
        quickActionSurah?.let { surah ->
            val isSurahBookmarked = bookmarks.any { it.surahNumber == surah.number }
            val savedVerseIndex = surahScrollPositions.value[surah.number]
            val status = surahDownloadStates[surah.number]

            SurahQuickActionSheet(
                surah = surah,
                isBookmarked = isSurahBookmarked,
                savedVerseIndex = savedVerseIndex,
                downloadStatus = status,
                onToggleBookmark = {
                    onToggleSurahBookmark(surah, isSurahBookmarked)
                },
                onPlayAudio = {
                    onPlaySurah(surah)
                },
                onDownloadAudio = {
                    onDownloadSurah(surah.number)
                },
                onDeleteDownload = {
                    onDeleteDownloadedSurah(surah.number)
                },
                onJumpToLastRead = {
                    val savedIdx = onGetScrollPosition(surah.number)
                    val verseForHistory = (savedIdx + 1).coerceIn(1, surah.versesCount)
                    onRecordRecentlyAccessed(surah.number, verseForHistory)
                    pendingTargetVerse = if (savedIdx > 0) verseForHistory else 0
                    onSelectSurah(surah)
                    isReadingViewActive = true
                },
                onDismiss = { quickActionSurah = null }
            )
        }

        if (activeLensVerse != null) {
            val context = androidx.compose.ui.platform.LocalContext.current
            val lensInfo = remember(activeLensVerse, selectedTranslation) {
                com.example.data.util.QuranData.getQuranLensInfoForVerse(
                    context,
                    activeLensVerse!!.surahNumber,
                    activeLensVerse!!.verseNumber,
                    translation = selectedTranslation
                )
            }
            com.example.ui.components.QuranLensSheet(
                lensInfo = lensInfo,
                selectedTranslation = selectedTranslation,
                onSelectOccurrence = { surahNum, verseNum ->
                    val surahMeta = com.example.data.util.QuranData.SURAHS_DIRECTORY.find { it.number == surahNum }
                    if (surahMeta != null) {
                        val safeVerse = verseNum.coerceIn(1, surahMeta.versesCount)
                        onRecordRecentlyAccessed(surahMeta.number, safeVerse)
                        pendingTargetVerse = safeVerse
                        onSelectSurah(surahMeta)
                        isReadingViewActive = true
                    }
                },
                onDismiss = { activeLensVerse = null }
            )
        }

        // Verse Context Menu Sheet (Part 3 — Context Menu)
        if (contextMenuVerse != null) {
            val menuVerse = contextMenuVerse!!
            val isMenuVerseBookmarked = bookmarks.any { it.surahNumber == menuVerse.surahNumber && it.verseNumber == menuVerse.verseNumber }
            val currentSurahName = selectedSurah?.nameEnglish ?: "Surah ${menuVerse.surahNumber}"

            VerseContextMenuSheet(
                verse = menuVerse,
                surahName = currentSurahName,
                isBookmarked = isMenuVerseBookmarked,
                onCopyArabic = {
                    clipboardManager.setText(AnnotatedString(menuVerse.textArabic))
                    feedbackMessage = "Arabic text copied"
                },
                onShareVerse = {
                    val activeTranslation = menuVerse.translationFor(selectedTranslation)
                    val shareText = buildString {
                        append(menuVerse.textArabic)
                        if (activeTranslation.isNotBlank()) {
                            append("\n\n")
                            append(activeTranslation)
                        }
                        append("\n\n— Surah ")
                        append(currentSurahName)
                        append(" (")
                        append(menuVerse.surahNumber)
                        append(":")
                        append(menuVerse.verseNumber)
                        append(")")
                    }
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        putExtra(Intent.EXTRA_TITLE, "$currentSurahName ${menuVerse.surahNumber}:${menuVerse.verseNumber}")
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Share Verse")
                    context.startActivity(shareIntent)
                },
                onCopyVerseWithTranslation = {
                    val activeTranslation = menuVerse.translationFor(selectedTranslation)
                    val fullText = buildString {
                        append(menuVerse.textArabic)
                        if (activeTranslation.isNotBlank()) {
                            append("\n\n")
                            append(activeTranslation)
                        }
                        append("\n\n— Surah ")
                        append(currentSurahName)
                        append(" (")
                        append(menuVerse.surahNumber)
                        append(":")
                        append(menuVerse.verseNumber)
                        append(")")
                    }
                    clipboardManager.setText(AnnotatedString(fullText))
                    feedbackMessage = "Verse & translation copied"
                },
                onPlayAudio = {
                    onPlayVerseAudio(menuVerse)
                },
                onToggleBookmark = {
                    onToggleBookmark(menuVerse, isMenuVerseBookmarked)
                    feedbackMessage = if (isMenuVerseBookmarked) "Bookmark removed" else "Bookmark saved"
                },
                onExploreWords = {
                    val verseWords = QuranData.getWordsForVerse(context, menuVerse.surahNumber, menuVerse.verseNumber)
                    if (verseWords.isNotEmpty()) {
                        activeWordInfo = verseWords.first()
                    }
                },
                onDismiss = { contextMenuVerse = null }
            )
        }

        // Word Explorer Bottom Sheet (Phase 2: Arabic Word Explorer)
        if (activeWordInfo != null) {
            WordExplorerBottomSheet(
                wordInfo = activeWordInfo!!,
                selectedTranslation = selectedTranslation,
                onNavigateToVerse = { surahNum, verseNum ->
                    val surahMeta = QuranData.SURAHS_DIRECTORY.find { it.number == surahNum }
                    if (surahMeta != null) {
                        val safeVerse = verseNum.coerceIn(1, surahMeta.versesCount)
                        onRecordRecentlyAccessed(surahMeta.number, safeVerse)
                        pendingTargetVerse = safeVerse
                        onSelectSurah(surahMeta)
                        isReadingViewActive = true
                        surahSubTab = 0
                    }
                },
                onDismiss = { activeWordInfo = null }
            )
        }

        // Subdued Minimal Feedback Banner
        AnimatedVisibility(
            visible = feedbackMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it },
            exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 90.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.semanticSurfaceElevated,
                border = BorderStroke(1.dp, Color.semanticBorder),
                shadowElevation = 4.dp
            ) {
                Text(
                    text = feedbackMessage ?: "",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.semanticPrimaryText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SurahListItem(
    surah: Surah,
    isCurrent: Boolean = false,
    playbackProgress: Float = 0f,
    downloadStatus: SurahDownloadStatus? = null,
    showCompletionTick: Boolean = false,
    onDownloadClick: (() -> Unit)? = null,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }
    val cardBg = MaterialTheme.colorScheme.surface
    val defaultBorder = MaterialTheme.colorScheme.outline
    val goldAccent = Color.semanticPrimaryAccent
    val cardBorder = if (isCurrent) {
        goldAccent.copy(alpha = if (isDark) 0.85f else 0.75f)
    } else {
        defaultBorder
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .fiveLightPressable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("surah_item_${surah.number}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isCurrent) goldAccent.copy(alpha = if (isDark) 0.08f else 0.05f)
                    else Color.Transparent
                )
        ) {
            // Amber left-edge accent for Current Surah
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 2.dp)
                        .width(3.dp)
                        .height(34.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(goldAccent)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    // Surah Number Badge with Circular Playback Progress Ring
                    Box(
                        modifier = Modifier.size(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Badge background circle
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(if (isDark) Color(0xFF2C2C2E).copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        )

                        // Circular playback progress ring around Surah number
                        if (playbackProgress > 0f) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                            ) {
                                val strokeWidth = 2.dp.toPx()
                                drawArc(
                                    color = goldAccent.copy(alpha = if (isDark) 0.95f else 0.90f),
                                    startAngle = -90f,
                                    sweepAngle = 360f * playbackProgress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Text(
                            text = "${surah.number}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = surah.nameEnglish,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isDark) Color(0xFFF2F2EE) else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (isCurrent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(goldAccent.copy(alpha = 0.18f))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "Current",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${surah.englishTranslation} • ${if (surah.number == 1) 6 else surah.versesCount} verses",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) Color(0xFFA8A8A2) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isActivelyDownloading = downloadStatus is SurahDownloadStatus.Downloading
                    val showTick = !isActivelyDownloading && showCompletionTick
                    val indicatorColor = if (isDark) Color(0xFFA29BB8) else goldAccent
                    val isReducedMotion = rememberIsReducedMotion()
                    val tickAlpha by animateFloatAsState(
                        targetValue = if (showTick) 1f else 0f,
                        animationSpec = if (isReducedMotion) {
                            snap()
                        } else {
                            tween(durationMillis = if (showTick) 120 else 300)
                        },
                        label = "surah_download_tick_alpha"
                    )

                    // Fixed 22.dp slot (16.dp indicator + 6.dp gap) keeps Arabic text stationary.
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        when {
                            isActivelyDownloading -> {
                                val active = downloadStatus as SurahDownloadStatus.Downloading
                                CircularProgressIndicator(
                                    progress = { active.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.size(16.dp),
                                    color = indicatorColor,
                                    trackColor = indicatorColor.copy(alpha = 0.22f),
                                    strokeWidth = 2.dp
                                )
                            }
                            showTick || tickAlpha > 0.01f -> {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Download complete",
                                    tint = indicatorColor,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .graphicsLayer { alpha = tickAlpha }
                                )
                            }
                        }
                    }

                    Text(
                        text = surah.nameArabic,
                        style = ArabicTextStyle.copy(fontSize = 22.sp),
                        color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahQuickActionSheet(
    surah: Surah,
    isBookmarked: Boolean,
    savedVerseIndex: Int?,
    downloadStatus: SurahDownloadStatus? = null,
    onToggleBookmark: () -> Unit,
    onPlayAudio: () -> Unit,
    onDownloadAudio: () -> Unit = {},
    onDeleteDownload: () -> Unit = {},
    onJumpToLastRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
            )
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${surah.number}. ${surah.nameEnglish}",
                        fontFamily = SerifHeaderFont,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) Color(0xFFF2F2EE) else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${surah.englishTranslation} • ${if (surah.number == 1) 6 else surah.versesCount} verses",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) Color(0xFFA8A8A2) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = surah.nameArabic,
                    style = ArabicTextStyle.copy(fontSize = 24.sp),
                    color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                thickness = 1.dp
            )

            // Action 1: Bookmark / Remove Bookmark
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onToggleBookmark()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = if (isBookmarked) "Remove Bookmark" else "Bookmark Surah",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isBookmarked) "Remove from saved bookmarks" else "Save verse 1 to bookmarks",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action 2: Play Audio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onPlayAudio()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Play Audio",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Listen from Verse 1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action 3: Offline Download / Delete
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (downloadStatus is SurahDownloadStatus.Downloaded) {
                            onDeleteDownload()
                        } else {
                            onDownloadAudio()
                        }
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (downloadStatus) {
                        is SurahDownloadStatus.Downloaded -> Icons.Filled.Delete
                        is SurahDownloadStatus.Downloading -> Icons.Filled.DownloadDone
                        else -> Icons.Outlined.Download
                    },
                    contentDescription = null,
                    tint = if (downloadStatus is SurahDownloadStatus.Downloaded) Color.semanticError else (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = when (downloadStatus) {
                            is SurahDownloadStatus.Downloaded -> "Delete Offline Audio"
                            is SurahDownloadStatus.Downloading -> "Downloading (${(downloadStatus.progress * 100).toInt()}%)"
                            is SurahDownloadStatus.Paused -> "Resume Offline Download"
                            is SurahDownloadStatus.Error -> "Retry Offline Download"
                            else -> "Download Audio for Offline Use"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (downloadStatus) {
                            is SurahDownloadStatus.Downloaded -> "Remove downloaded MP3 files from device storage"
                            is SurahDownloadStatus.Downloading -> "Downloading ${downloadStatus.downloadedVerses} of ${downloadStatus.totalVerses} verses..."
                            is SurahDownloadStatus.Paused -> "${downloadStatus.downloadedVerses} of ${downloadStatus.totalVerses} verses saved on device"
                            is SurahDownloadStatus.Error -> downloadStatus.message
                            else -> "Save recitation to disk for 100% offline listening"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Action 3: Jump to Last Read Verse (if history exists)
            if (savedVerseIndex != null) {
                val totalSurahVerses = if (surah.number == 1) 6 else surah.versesCount
                val verseNum = (savedVerseIndex + 1).coerceAtMost(totalSurahVerses)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onJumpToLastRead()
                            onDismiss()
                        }
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Jump to Last Read Verse",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Resume at Verse $verseNum of $totalSurahVerses",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}


private fun Int.toArabicIndicDigits(): String {
    val arabicIndicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    val str = this.toString()
    val sb = StringBuilder(str.length)
    for (ch in str) {
        if (ch in '0'..'9') {
            sb.append(arabicIndicDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

@Composable
fun VerseNumberBadge(
    verseNumber: Int,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val accent = Color.semanticPrimaryAccent
    val arabicNumeral = remember(verseNumber) { verseNumber.toArabicIndicDigits() }

    Box(
        modifier = modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = if (isDark) 0.12f else 0.08f))
            .border(
                width = 1.dp,
                color = accent.copy(alpha = if (isDark) 0.5f else 0.4f),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = arabicNumeral,
            fontFamily = AmiriFont,
            fontSize = if (arabicNumeral.length > 2) 10.5.sp else 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent,
            textAlign = TextAlign.Center,
            modifier = Modifier.offset(y = (-1).dp)
        )
    }
}

data class ArabicTokenRange(
    val tokenIndex: Int,
    val start: Int,
    val end: Int,
    val text: String
)

@Composable
fun WordExplorerInteractiveText(
    textArabic: String,
    surahNumber: Int,
    verseNumber: Int,
    fontSize: androidx.compose.ui.unit.TextUnit,
    color: Color,
    textAlign: TextAlign,
    onWordClick: ((QuranWordInfo) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var layoutResult by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }

    // Pre-calculate token ranges in textArabic using whitespace boundary with exact tokenIndex
    val tokenList = remember(textArabic) {
        val regex = Regex("\\S+")
        regex.findAll(textArabic).mapIndexed { index, matchResult ->
            ArabicTokenRange(
                tokenIndex = index,
                start = matchResult.range.first,
                end = matchResult.range.last + 1,
                text = matchResult.value
            )
        }.toList()
    }

    val gestureModifier = if (onWordClick != null && tokenList.isNotEmpty()) {
        Modifier.pointerInput(textArabic, surahNumber, verseNumber) {
            detectTapGestures(
                onTap = { tapOffset ->
                    val currentLayout = layoutResult ?: return@detectTapGestures
                    val lineCount = currentLayout.lineCount
                    if (lineCount == 0) return@detectTapGestures

                    // 1. Vertical boundary: ensure tap is within valid text line vertical range
                    val lineIndex = currentLayout.getLineForVerticalPosition(tapOffset.y)
                    if (lineIndex < 0 || lineIndex >= lineCount) return@detectTapGestures

                    val lineTop = currentLayout.getLineTop(lineIndex)
                    val lineBottom = currentLayout.getLineBottom(lineIndex)
                    if (tapOffset.y < lineTop || tapOffset.y > lineBottom) return@detectTapGestures

                    // 2. Horizontal boundary: ensure tap is within rendered line horizontal bounds
                    val lineLeft = currentLayout.getLineLeft(lineIndex)
                    val lineRight = currentLayout.getLineRight(lineIndex)
                    if (tapOffset.x < lineLeft || tapOffset.x > lineRight) return@detectTapGestures

                    // 3. Exact character offset at tap position
                    val charOffset = currentLayout.getOffsetForPosition(tapOffset)
                    if (charOffset < 0 || charOffset >= textArabic.length) return@detectTapGestures

                    // 4. Strict token containment: character must be strictly within candidate token range
                    val candidateToken = tokenList.firstOrNull { charOffset in it.start until it.end }
                        ?: return@detectTapGestures

                    // 5. Visual glyph bounding box check: calculate exact rendered geometry of the candidate word
                    var wordLeft = Float.MAX_VALUE
                    var wordRight = Float.MIN_VALUE
                    var wordTop = Float.MAX_VALUE
                    var wordBottom = Float.MIN_VALUE
                    var hasValidGlyph = false

                    for (i in candidateToken.start until candidateToken.end) {
                        if (i in 0 until textArabic.length) {
                            val charBox = currentLayout.getBoundingBox(i)
                            if (charBox.width > 0f && charBox.height > 0f) {
                                wordLeft = minOf(wordLeft, charBox.left)
                                wordRight = maxOf(wordRight, charBox.right)
                                wordTop = minOf(wordTop, charBox.top)
                                wordBottom = maxOf(wordBottom, charBox.bottom)
                                hasValidGlyph = true
                            }
                        }
                    }

                    if (!hasValidGlyph) return@detectTapGestures

                    // Strict horizontal check: tap must be within the word's glyph bounds (with minimal 2px tolerance)
                    val hTolerance = 2f
                    if (tapOffset.x < (wordLeft - hTolerance) || tapOffset.x > (wordRight + hTolerance)) {
                        return@detectTapGestures
                    }

                    // Strict vertical check: tap must be within the word's line height
                    if (tapOffset.y < lineTop || tapOffset.y > lineBottom) {
                        return@detectTapGestures
                    }

                    // 6. Linguistic database lookup: verify this token is an actual Quranic Arabic word (and not a waqf pause sign)
                    val wordInfo = QuranData.getWordInfo(context, surahNumber, verseNumber, candidateToken.tokenIndex)
                    if (wordInfo != null) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onWordClick(wordInfo)
                    }
                }
            )
        }
    } else {
        Modifier
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = textArabic,
            style = ArabicTextStyle.copy(
                fontSize = fontSize,
                lineHeight = (fontSize.value * 2.05f).sp,
                color = color,
                textAlign = textAlign
            ),
            onTextLayout = { layoutResult = it },
            modifier = modifier.then(gestureModifier)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BismillahHeader(
    verse: Verse,
    fontSizeSp: Float,
    showTranslation: Boolean,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    isPlayingAudioProvider: () -> Boolean = { false },
    isLoadingAudioProvider: () -> Boolean = { false },
    isBookmarked: Boolean,
    playingSurahNumberProvider: () -> Int? = { null },
    playingVerseNumberProvider: () -> Int? = { null },
    onPlayAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenLens: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onWordClick: ((QuranWordInfo) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val accent = Color.semanticPrimaryAccent
    val textPrimary = Color.semanticPrimaryText
    val isReducedMotion = rememberIsReducedMotion()
    val isVerseActive by remember(verse.surahNumber, verse.verseNumber) { androidx.compose.runtime.derivedStateOf { (playingSurahNumberProvider() == verse.surahNumber) && (playingVerseNumberProvider() == verse.verseNumber) } }
    val isPlaying by remember { androidx.compose.runtime.derivedStateOf { isVerseActive && isPlayingAudioProvider() } }
    val isLoading by remember { androidx.compose.runtime.derivedStateOf { isVerseActive && isLoadingAudioProvider() && !isPlayingAudioProvider() } }

    // 8. Subtle first-appearance animation in the current reading session
    val hasBeenSeen = rememberSaveable(verse.verseKey) { mutableStateOf(false) }
    val animProgress = remember { Animatable(if (isReducedMotion || hasBeenSeen.value) 1f else 0f) }

    LaunchedEffect(verse.verseKey) {
        if (!isReducedMotion && !hasBeenSeen.value) {
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
            )
            hasBeenSeen.value = true
        } else {
            animProgress.snapTo(1f)
        }
    }

    val motionModifier = if (isReducedMotion) {
        Modifier
    } else {
        Modifier.graphicsLayer {
            alpha = animProgress.value
            translationY = (1f - animProgress.value) * 12.dp.toPx()
        }
    }

    val activeAlpha by animateFloatAsState(
        targetValue = if (isVerseActive) 1f else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "bismillahActiveHighlight"
    )

    val longPressModifier = if (onLongClick != null) {
        Modifier.pointerInput(verse.verseKey) {
            detectTapGestures(
                onLongPress = { onLongClick() }
            )
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(motionModifier)
            .then(longPressModifier)
            .clip(RoundedCornerShape(14.dp))
            .drawBehind {
                if (activeAlpha > 0.005f) {
                    val bgTint = accent.copy(alpha = (if (isDark) 0.14f else 0.10f) * activeAlpha)
                    drawRoundRect(
                        color = bgTint,
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                    val barWidth = 3.5.dp.toPx()
                    val barMargin = 8.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = activeAlpha * 0.95f),
                        topLeft = Offset(3.5.dp.toPx(), barMargin),
                        size = Size(barWidth, (size.height - barMargin * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
            .padding(top = 16.dp, bottom = 20.dp, start = 12.dp, end = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 4. Subtle tapered divider ABOVE Bismillah (approx 1px, 48% screen width, faded edges, tiny diamond)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.48f)
                .height(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(1.dp)) {
                val brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        accent.copy(alpha = if (isDark) 0.6f else 0.5f),
                        Color.Transparent
                    )
                )
                drawRect(brush = brush)
            }
            Canvas(modifier = Modifier.size(5.dp)) {
                val path = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height / 2f)
                    close()
                }
                drawPath(path = path, color = accent.copy(alpha = if (isDark) 0.8f else 0.7f))
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Dominant Arabic Bismillah text centered, large, prominent (Word Explorer enabled)
        WordExplorerInteractiveText(
            textArabic = verse.textArabic,
            surahNumber = verse.surahNumber,
            verseNumber = verse.verseNumber,
            fontSize = (fontSizeSp * 1.06f).sp,
            color = textPrimary,
            textAlign = TextAlign.Center,
            onWordClick = onWordClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        // Translation centered if enabled
        val translationText = verse.translationFor(selectedTranslation)
        if (showTranslation && translationText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = translationText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.2.sp
                ),
                color = Color.semanticSecondaryText,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Action Icons Hierarchy
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Play (Prioritized with subtle circular accent background)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .fiveLightPressable(onClick = onPlayAudio),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) accent
                            else accent.copy(alpha = if (isDark) 0.18f else 0.12f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            color = if (isPlaying) Color.White else (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent),
                            strokeWidth = 2.dp
                        )
                    } else {
                        AnimatedContent(
                            targetState = isPlaying,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(180)) togetherWith
                                        fadeOut(animationSpec = tween(140))
                            },
                            label = "bismillahPlayPauseAnim"
                        ) { activePlaying ->
                            Icon(
                                imageVector = if (activePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (activePlaying) "Pause Audio" else "Play Audio",
                                tint = if (activePlaying) Color.White else (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Lens / Search (Subtle, 50-60% opacity)
            if (onOpenLens != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenLens),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = "Quran Lens",
                        tint = textPrimary.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Bookmark (Accurate state)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleBookmark),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = isBookmarked,
                    transitionSpec = {
                        fadeIn(animationSpec = tween(180)) togetherWith
                                fadeOut(animationSpec = tween(140))
                    },
                    label = "bismillahBookmarkAnim"
                ) { activeBookmarked ->
                    Icon(
                        imageVector = if (activeBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (activeBookmarked) "Remove Bookmark" else "Bookmark",
                        tint = if (activeBookmarked) (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent) else textPrimary.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Subtle bottom separator line
        Box(
            modifier = Modifier
                .fillMaxWidth(0.35f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.semanticBorder.copy(alpha = if (isDark) 0.35f else 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun VerseCard(
    verse: Verse,
    fontSizeSp: Float,
    showTranslation: Boolean,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    isNightMode: Boolean,
    playingSurahNumberProvider: () -> Int? = { null },
    playingVerseNumberProvider: () -> Int? = { null },
    isPlayingAudioProvider: () -> Boolean = { false },
    isLoadingAudioProvider: () -> Boolean = { false },
    isBookmarked: Boolean,
    onPlayAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenLens: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onWordClick: ((QuranWordInfo) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isNightMode || isAppInDarkTheme()
    val accent = Color.semanticPrimaryAccent
    val textPrimary = Color.semanticPrimaryText
    val isReducedMotion = rememberIsReducedMotion()
    val isVerseActive by remember(verse.surahNumber, verse.verseNumber) { androidx.compose.runtime.derivedStateOf { (playingSurahNumberProvider() == verse.surahNumber) && (playingVerseNumberProvider() == verse.verseNumber) } }
    val isPlaying by remember { androidx.compose.runtime.derivedStateOf { isVerseActive && isPlayingAudioProvider() } }
    val isLoading by remember { androidx.compose.runtime.derivedStateOf { isVerseActive && isLoadingAudioProvider() && !isPlayingAudioProvider() } }

    // 8. Subtle first-appearance animation in the current reading session
    val hasBeenSeen = rememberSaveable(verse.verseKey) { mutableStateOf(false) }
    val animProgress = remember { Animatable(if (isReducedMotion || hasBeenSeen.value) 1f else 0f) }

    LaunchedEffect(verse.verseKey) {
        if (!isReducedMotion && !hasBeenSeen.value) {
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 230, easing = FastOutSlowInEasing)
            )
            hasBeenSeen.value = true
        } else {
            animProgress.snapTo(1f)
        }
    }

    val motionModifier = if (isReducedMotion) {
        Modifier
    } else {
        Modifier.graphicsLayer {
            alpha = animProgress.value
            translationY = (1f - animProgress.value) * 12.dp.toPx()
        }
    }

    val activeAlpha by animateFloatAsState(
        targetValue = if (isVerseActive) 1f else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "verseActiveHighlight"
    )

    val longPressModifier = if (onLongClick != null) {
        Modifier.pointerInput(verse.verseKey) {
            detectTapGestures(
                onLongPress = { onLongClick() }
            )
        }
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(motionModifier)
            .then(longPressModifier)
            .clip(RoundedCornerShape(12.dp))
            .drawBehind {
                if (activeAlpha > 0.005f) {
                    val bgTint = accent.copy(alpha = (if (isDark) 0.14f else 0.10f) * activeAlpha)
                    drawRoundRect(
                        color = bgTint,
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx())
                    )
                    val barWidth = 3.5.dp.toPx()
                    val barMargin = 6.dp.toPx()
                    drawRoundRect(
                        color = accent.copy(alpha = activeAlpha * 0.95f),
                        topLeft = Offset(3.5.dp.toPx(), barMargin),
                        size = Size(barWidth, (size.height - barMargin * 2).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
            }
            .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
    ) {
        // Verse Header: Arabic-Indic Number Badge on Start, Action Icons on End
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 3. Small circular verse-number badge with Arabic-Indic numerals
            VerseNumberBadge(verseNumber = verse.verseNumber)

            // 2. Action Icons Hierarchy: Play prioritized, Search & Bookmark subtle
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Play Button (Prioritized with subtle circular accent background)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .fiveLightPressable(onClick = onPlayAudio),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPlaying) accent
                                else accent.copy(alpha = if (isDark) 0.18f else 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(15.dp),
                                color = if (isPlaying) Color.White else (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent),
                                strokeWidth = 2.dp
                            )
                        } else {
                            AnimatedContent(
                                targetState = isPlaying,
                                transitionSpec = {
                                    fadeIn(animationSpec = tween(180)) togetherWith
                                            fadeOut(animationSpec = tween(140))
                                },
                                label = "versePlayPauseAnim"
                            ) { activePlaying ->
                                Icon(
                                    imageVector = if (activePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (activePlaying) "Pause Audio" else "Play Audio",
                                    tint = if (activePlaying) Color.White else (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                // Quran Lens / Search (50-60% opacity, 18dp icon, 48dp touch target)
                if (onOpenLens != null) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenLens),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Quran Lens",
                            tint = textPrimary.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bookmark (Accurate state: filled accent when bookmarked, 55% outlined when not)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleBookmark),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = isBookmarked,
                        transitionSpec = {
                            fadeIn(animationSpec = tween(180)) togetherWith
                                    fadeOut(animationSpec = tween(140))
                        },
                        label = "verseBookmarkAnim"
                    ) { activeBookmarked ->
                        Icon(
                            imageVector = if (activeBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (activeBookmarked) "Remove Bookmark" else "Bookmark",
                            tint = if (activeBookmarked) (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent) else textPrimary.copy(alpha = 0.55f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Dominant Arabic Qur'an Text (RTL, large, generous line-height, Word Explorer enabled)
        WordExplorerInteractiveText(
            textArabic = verse.textArabic,
            surahNumber = verse.surahNumber,
            verseNumber = verse.verseNumber,
            fontSize = fontSizeSp.sp,
            color = textPrimary,
            textAlign = TextAlign.End,
            onWordClick = onWordClick,
            modifier = Modifier.fillMaxWidth()
        )

        // Translation: visually secondary, comfortable typography, vertical breathing room
        val translationText = verse.translationFor(selectedTranslation)
        if (showTranslation && translationText.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = translationText,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 0.2.sp
                ),
                color = Color.semanticSecondaryText,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 5. Continuous flow divider (subtle, non-distracting)
        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(
            color = Color.semanticBorder.copy(alpha = if (isDark) 0.25f else 0.35f),
            thickness = 0.75.dp
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerseContextMenuSheet(
    verse: Verse,
    surahName: String,
    isBookmarked: Boolean,
    onCopyArabic: () -> Unit,
    onShareVerse: () -> Unit,
    onCopyVerseWithTranslation: () -> Unit,
    onPlayAudio: () -> Unit,
    onToggleBookmark: () -> Unit,
    onExploreWords: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetBg = Color.semanticSurface
    val textPrimary = Color.semanticPrimaryText
    val textSecondary = Color.semanticSecondaryText
    val accent = Color.semanticPrimaryAccent

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(textSecondary.copy(alpha = 0.35f))
            )
        },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Verse reference & Arabic snippet
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (verse.verseNumber == 0) "Bismillah" else "Surah $surahName • Verse ${verse.verseNumber}",
                        fontFamily = SerifHeaderFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = "Verse Actions",
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        color = textSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = if (verse.verseNumber == 0) "Opening" else "${verse.surahNumber}:${verse.verseNumber}",
                        fontFamily = SpaceGrotesk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            HorizontalDivider(
                color = Color.semanticBorder,
                thickness = 1.dp
            )

            // Action 1: Copy Arabic
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onCopyArabic()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Copy Arabic",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary
                    )
                    Text(
                        text = "Copies exact Arabic Uthmani text",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            // Action 2: Share Verse
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onShareVerse()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Share,
                    contentDescription = null,
                    tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Share Verse",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary
                    )
                    Text(
                        text = "Share Arabic, translation, and reference",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            // Action 3: Copy Verse with Translation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onCopyVerseWithTranslation()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notes,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Copy Arabic & Translation",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary
                    )
                    Text(
                        text = "Copies text with English meaning and reference",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            // Action 4: Play Audio
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onPlayAudio()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "Play Recitation",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary
                    )
                    Text(
                        text = "Listen to audio recitation of this verse",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            // Action 5: Bookmark Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        onToggleBookmark()
                        onDismiss()
                    }
                    .padding(vertical = 12.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    tint = if (isBookmarked) (if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent) else textSecondary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = if (isBookmarked) "Remove Bookmark" else "Bookmark Verse",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        color = textPrimary
                    )
                    Text(
                        text = if (isBookmarked) "Remove from saved bookmarks" else "Save this verse for quick access",
                        fontFamily = SpaceGrotesk,
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary
                    )
                }
            }

            // Action 6: Explore Arabic Words (Phase 2)
            if (onExploreWords != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onExploreWords()
                            onDismiss()
                        }
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        tint = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "Explore Arabic Words",
                            fontFamily = SpaceGrotesk,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = textPrimary
                        )
                        Text(
                            text = "Inspect root, lemma, and grammar of this verse",
                            fontFamily = SpaceGrotesk,
                            style = MaterialTheme.typography.bodySmall,
                            color = textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerseCardSkeleton(
    isNightMode: Boolean,
    shimmerAlphaProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val isDark = isNightMode || isAppInDarkTheme()
    val baseColor = if (isDark) Color.White else LightPrimaryText

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 12.dp)
    ) {
        // Header: circular badge on left, action icons on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Arabic text block placeholders (RTL right-aligned)
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // English translation placeholders (LTR left-aligned)
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .drawBehind { drawRect(baseColor.copy(alpha = shimmerAlphaProvider())) }
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(
            color = Color.semanticBorder.copy(alpha = 0.2f),
            thickness = 0.75.dp
        )
    }
}
