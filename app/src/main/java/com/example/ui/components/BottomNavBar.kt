package com.example.ui.components

import androidx.compose.ui.res.stringResource
import com.example.R

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.Surface
import androidx.compose.ui.zIndex
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.ui.theme.fiveLightPressable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.example.data.model.DhikrPreset
import com.example.data.model.NameOfAllah
import com.example.data.model.Surah
import com.example.data.util.DailyDua
import com.example.data.util.QuranData
import com.example.data.util.DuaItem
import com.example.data.model.AdhkarEntry
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticDockBackground
import com.example.ui.theme.semanticDockBorder
import com.example.ui.theme.semanticDockIconActive
import com.example.ui.theme.semanticDockIconActiveBg
import com.example.ui.theme.semanticDockIconInactive
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class NavItem(val route: String, val labelRes: Int, val iconSelected: ImageVector, val iconUnselected: ImageVector) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    QIBLA("qibla", R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore),
    QURAN("quran", R.string.nav_quran, Icons.Filled.AutoStories, Icons.Outlined.AutoStories),
    TASBEEH("tasbeeh", R.string.nav_tasbeeh, Icons.Filled.RadioButtonChecked, Icons.Outlined.RadioButtonUnchecked),
    EXPLORE("explore", R.string.nav_explore, Icons.Filled.Menu, Icons.Outlined.Menu)
}

val DOCK_SPRING_FLOAT = spring<Float>(
    stiffness = 380f,
    dampingRatio = 0.78f
)

val DOCK_DRAG_SPRING = spring<Float>(
    stiffness = 1200f,
    dampingRatio = 0.85f
)

val DOCK_RELEASE_SNAP_SPRING = spring<Float>(
    stiffness = 260f,
    dampingRatio = 0.80f
)

val DOCK_BOUNDARY_BOUNCE_SPRING = spring<Float>(
    stiffness = 320f,
    dampingRatio = 0.65f
)

val DOCK_RESTING_SPRING = spring<Float>(
    stiffness = 380f,
    dampingRatio = 0.78f
)

val DOCK_SPRING_COLOR = spring<Color>(
    stiffness = 400f,
    dampingRatio = 0.8f
)

/**
 * Animated icon morphing between a 3-horizontal-line hamburger menu (progress = 0f)
 * and a magnifying glass search icon (progress = 1f).
 */
@Composable
fun HamburgerToSearchIcon(
    progress: Float,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        val cap = StrokeCap.Round

        val w = size.width
        val h = size.height
        val scaleX = w / 24f
        val scaleY = h / 24f

        fun lerp(start: Float, stop: Float, fraction: Float): Float {
            return start + (stop - start) * fraction
        }

        val t = progress.coerceIn(0f, 1f)

        // Path 1: Top line -> Top arc of magnifying glass
        val p1P0x = lerp(4f, 5.3f, t) * scaleX
        val p1P0y = lerp(7f, 10.5f, t) * scaleY
        val p1P1x = lerp(12f, 10.5f, t) * scaleX
        val p1P1y = lerp(7f, 0.1f, t) * scaleY
        val p1P2x = lerp(20f, 15.7f, t) * scaleX
        val p1P2y = lerp(7f, 10.5f, t) * scaleY

        val path1 = Path().apply {
            moveTo(p1P0x, p1P0y)
            quadraticTo(p1P1x, p1P1y, p1P2x, p1P2y)
        }

        // Path 2: Middle line -> Bottom arc of magnifying glass
        val p2P0x = lerp(4f, 5.3f, t) * scaleX
        val p2P0y = lerp(12f, 10.5f, t) * scaleY
        val p2P1x = lerp(12f, 10.5f, t) * scaleX
        val p2P1y = lerp(12f, 20.9f, t) * scaleY
        val p2P2x = lerp(20f, 15.7f, t) * scaleX
        val p2P2y = lerp(12f, 10.5f, t) * scaleY

        val path2 = Path().apply {
            moveTo(p2P0x, p2P0y)
            quadraticTo(p2P1x, p2P1y, p2P2x, p2P2y)
        }

        // Path 3: Bottom line -> Handle of magnifying glass
        val h0x = lerp(4f, 14.18f, t) * scaleX
        val h0y = lerp(17f, 14.18f, t) * scaleY
        val h1x = lerp(20f, 19.5f, t) * scaleX
        val h1y = lerp(17f, 19.5f, t) * scaleY

        val strokeStyle = Stroke(
            width = strokeWidth,
            cap = cap,
            join = StrokeJoin.Round
        )

        drawPath(path1, color = tint, style = strokeStyle)
        drawPath(path2, color = tint, style = strokeStyle)
        drawLine(
            color = tint,
            start = Offset(h0x, h0y),
            end = Offset(h1x, h1y),
            strokeWidth = strokeWidth,
            cap = cap
        )
    }
}

/**
 * Liquid Glass Morphing Dock Component
 * Behaves as ONE CONTINUOUS MATERIAL SURFACE morphing between:
 *  - DOCK (Navigation dock with floating indicator)
 *  - MUSIC PLAYER (Expanded audio playback bar with scrubbing, controls, and track info)
 *  - SEARCH (Full-width search bar traveling smoothly to top position)
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SereneBottomNavBar(
    currentRoute: String,
    onNavigate: (NavItem) -> Unit,
    hazeState: HazeState,
    pagerFraction: Float? = null,
    pagerFractionProvider: (() -> Float)? = null,
    selectorController: DockSelectorStateController? = null,
    isPlaybackModeProvider: (() -> Boolean) = { false },
    playingSurahNumberProvider: (() -> Int?) = { null },
    playingVerseNumberProvider: (() -> Int?) = { null },
    isPlayingProvider: (() -> Boolean) = { false },
    isLoadingProvider: (() -> Boolean) = { false },
    isPlayingFlow: kotlinx.coroutines.flow.StateFlow<Boolean>? = null,
    isLoadingFlow: kotlinx.coroutines.flow.StateFlow<Boolean>? = null,
    audioProgress: Float = 0f,
    audioProgressProvider: (() -> Float)? = null,
    audioProgressFlow: kotlinx.coroutines.flow.StateFlow<Float>? = null,
    audioDurationMsFlow: kotlinx.coroutines.flow.StateFlow<Long>? = null,
    audioDurationMs: Long = 0L,
    onPlayPause: () -> Unit = {},
    onSkipPrevious: () -> Unit = {},
    onSkipNext: () -> Unit = {},
    onStopAudio: () -> Unit = {},
    onSeekAudio: (Float) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    isSearchActive: Boolean = false,
    onDismissSearch: () -> Unit = {},
    onSelectSurah: (Surah) -> Unit = {},
    onSelectDua: (DailyDua) -> Unit = {},
    onSelectDuaItem: (DuaItem) -> Unit = {},
    onSelectDhikr: (DhikrPreset) -> Unit = {},
    onSelectAdhkarItem: (AdhkarEntry) -> Unit = {},
    onSelectNameOfAllah: (NameOfAllah) -> Unit = {},
    searchScope: ExploreSearchScope = ExploreSearchScope.GLOBAL_EXPLORE,
    allDhikrs: List<DhikrPreset> = emptyList(),
    dockFifthSlotMode: String = "more",
    onFifthSlotMoreTap: () -> Unit = {},
    onExpandPlayer: () -> Unit = {},
    isScrolledAwayFromActiveVerse: Boolean = false,
    onJumpToActiveVerse: () -> Unit = {},
    onExpandNavBar: () -> Unit = {},
    scrollCompactProgress: Float = 0f,
    onSpaceBelowDockPxChanged: ((Float) -> Unit)? = null,
    onDockCenterToBottomPxChanged: ((Float) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isPlaybackMode = isPlaybackModeProvider()
    val playingSurahNumber = playingSurahNumberProvider()
    val playingVerseNumber = playingVerseNumberProvider()
    var lastPlayingSurahNumber by remember { mutableStateOf(playingSurahNumber) }
    var lastPlayingVerseNumber by remember { mutableStateOf(playingVerseNumber) }
    if (playingSurahNumber != null) {
        if (playingSurahNumber != lastPlayingSurahNumber && playingVerseNumber == null) {
            lastPlayingVerseNumber = null
        }
        lastPlayingSurahNumber = playingSurahNumber
    }
    if (playingVerseNumber != null) {
        lastPlayingVerseNumber = playingVerseNumber
    }
    val displaySurahNumber = playingSurahNumber ?: lastPlayingSurahNumber
    val displayVerseNumber = if (playingSurahNumber != null) {
        playingVerseNumber ?: lastPlayingVerseNumber
    } else {
        lastPlayingVerseNumber
    }
    val currentIsPlaying = isPlayingFlow?.collectAsStateWithLifecycle()?.value ?: isPlayingProvider()
    val currentIsLoading = isLoadingFlow?.collectAsStateWithLifecycle()?.value ?: isLoadingProvider()
    val isPlaying = currentIsPlaying
    // Spinner ONLY shown if genuine waiting/buffering AND NOT actively playing
    val isLoading = currentIsLoading && !currentIsPlaying
    val currentRouteState by rememberUpdatedState(currentRoute)
    val currentOnOpenSearch by rememberUpdatedState(onOpenSearch)
    val currentOnFifthSlotMoreTap by rememberUpdatedState(onFifthSlotMoreTap)
    val currentOnNavigate by rememberUpdatedState(onNavigate)
    val currentOnExpandNavBar by rememberUpdatedState(onExpandNavBar)

    val isDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }

    // Active morph state
    val morphState = when {
        isSearchActive -> DockMorphState.SEARCH
        isPlaybackMode -> DockMorphState.MUSIC
        else -> DockMorphState.DOCK
    }

    // Material theme colors
    val targetDockBg = if (isSearchActive) {
        if (isDark) Color(0xFF17161D) else Color.semanticControl
    } else {
        Color.semanticDockBackground
    }
    val dockBg by animateColorAsState(targetValue = targetDockBg, animationSpec = DOCK_SPRING_COLOR, label = "dockBg")

    val lightSearchBorderColor = Color.semanticDockBorder
    val lightSearchIconColor = Color(0xFF4A4A4A)
    val lightSearchClearIconColor = Color(0xFF5A5A5A)

    val targetDockBorderColor = when (morphState) {
        DockMorphState.SEARCH -> if (isDark) Color.semanticPrimaryAccent else lightSearchBorderColor
        DockMorphState.MUSIC -> if (isPlaying) {
            Color.semanticPrimaryAccent.copy(alpha = if (isDark) 0.50f else 0.40f)
        } else {
            Color.semanticPrimaryAccent.copy(alpha = if (isDark) 0.22f else 0.18f)
        }
        DockMorphState.DOCK -> Color.semanticDockBorder
    }
    val dockBorderColor by animateColorAsState(targetValue = targetDockBorderColor, animationSpec = DOCK_SPRING_COLOR, label = "dockBorderColor")

    val activeHighlightBg = Color.dockActiveIndicator
    val activeIconColor = Color.White
    val controlIconColor = if (isDark) activeIconColor else Color.semanticPrimaryText
    val inactiveIconColor = Color.semanticDockIconInactive

    val spotShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        com.example.ui.theme.AppBackground.copy(alpha = 0.22f)
    }

    val ambientShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.20f)
    } else {
        com.example.ui.theme.AppBackground.copy(alpha = 0.09f)
    }

    val view = LocalView.current
    val hapticFeedback = LocalHapticFeedback.current
    val isReducedMotion = rememberIsReducedMotion()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var searchQuery by remember { mutableStateOf("") }

    // Selector glow pulse: runs for ~4.4s (one gentle breath) after an interaction, then stops completely.
    val idlePulseAnimatable = remember { Animatable(0f) }
    var lastPulseTriggerKey by remember { mutableIntStateOf(0) }
    val idlePulseState: androidx.compose.runtime.State<Float> = idlePulseAnimatable.asState()

    LaunchedEffect(lastPulseTriggerKey, isReducedMotion) {
        if (isReducedMotion) {
            idlePulseAnimatable.snapTo(0.5f)
            return@LaunchedEffect
        }
        if (lastPulseTriggerKey == 0) {
            idlePulseAnimatable.snapTo(0f)
            return@LaunchedEffect
        }
        idlePulseAnimatable.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1600, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f))
        )
        idlePulseAnimatable.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 2200, easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f))
        )
    }

    // Active music player breathing pulse: only create the infinite transition while audio is actively playing.
    val musicIndicatorScaleState: androidx.compose.runtime.State<Float>
    val musicIndicatorAlphaState: androidx.compose.runtime.State<Float>
    if (!isReducedMotion && isPlaying) {
        val musicIndicatorTransition = rememberInfiniteTransition(label = "musicIndicatorPulse")
        musicIndicatorScaleState = musicIndicatorTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "musicIndicatorScale"
        )
        musicIndicatorAlphaState = musicIndicatorTransition.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.28f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "musicIndicatorAlpha"
        )
    } else {
        musicIndicatorScaleState = remember { mutableFloatStateOf(1f) }
        musicIndicatorAlphaState = remember { mutableFloatStateOf(0.16f) }
    }

    // Morph animatables for shared surface
    val morphAnimatable = remember { Animatable(if (isSearchActive) 1f else 0f) }
    val movementAnimatable = remember { Animatable(if (isSearchActive) 1f else 0f) }
    val isMorphingActive = morphAnimatable.isRunning || movementAnimatable.isRunning

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            // Phase 1: Morph Expansion
            morphAnimatable.animateTo(
                targetValue = 1f,
                animationSpec = if (isReducedMotion) tween(100) else spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            // Phase 2: Upward Translation
            movementAnimatable.animateTo(
                targetValue = 1f,
                animationSpec = if (isReducedMotion) tween(100) else tween(
                    durationMillis = 450,
                    easing = CubicBezierEasing(0.1f, 0.8f, 0.1f, 1.0f)
                )
            )

            delay(50)
            try {
                focusRequester.requestFocus()
                keyboardController?.show()
            } catch (_: Exception) {}
        } else {
            keyboardController?.hide()

            // Phase 1: Downward Translation
            movementAnimatable.animateTo(
                targetValue = 0f,
                animationSpec = if (isReducedMotion) tween(100) else tween(
                    durationMillis = 400,
                    easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
                )
            )
            // Phase 2: Morph Contraction
            morphAnimatable.animateTo(
                targetValue = 0f,
                animationSpec = if (isReducedMotion) tween(100) else spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )

            searchQuery = ""
        }
    }

    val morphFraction = morphAnimatable.value
    val movementFraction = movementAnimatable.value
    val transformProgress = maxOf(morphFraction, movementFraction)

    val searchPredictiveState = rememberPredictiveBackState()
    RegisterPredictiveBackHandler(
        enabled = isSearchActive || transformProgress > 0.01f,
        backState = searchPredictiveState,
        onBack = {
            keyboardController?.hide()
            onDismissSearch()
        }
    )

    val isVibrationEnabled = LocalVibrationEnabled.current

    fun performActivationHaptic() {
        if (!isVibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            }
        } catch (_: Exception) {
            try {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            } catch (_: Exception) {}
        }
    }

    fun performItemChangeHaptic() {
        if (!isVibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                view.performHapticFeedback(HapticFeedbackConstants.SEGMENT_TICK)
            } else {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        } catch (_: Exception) {
            try {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } catch (_: Exception) {}
        }
    }

    val selectedIndex = when (currentRoute) {
        "home" -> 0
        "qibla" -> 1
        "quran" -> 2
        "tasbeeh" -> 3
        "explore", "calendar", "search" -> 4
        else -> 0
    }
    val defaultController = rememberDockSelectorController(initialIndex = selectedIndex)
    val controller = selectorController ?: defaultController

    LaunchedEffect(controller, selectedIndex) {
        lastPulseTriggerKey += 1
    }

    LaunchedEffect(controller) {
        androidx.compose.runtime.snapshotFlow { controller.isDragging.value }
            .collect { dragging ->
                if (dragging) {
                    lastPulseTriggerKey += 1
                }
            }
    }

    LaunchedEffect(controller, pagerFractionProvider, pagerFraction, selectedIndex) {
        androidx.compose.runtime.snapshotFlow {
            when {
                pagerFractionProvider != null -> pagerFractionProvider.invoke()
                pagerFraction != null -> pagerFraction
                else -> selectedIndex.toFloat()
            }
        }.collect { targetPos ->
            if (!controller.isDragging.value) {
                controller.syncWithPager(targetPos)
            }
        }
    }

    val displayIndicatorFraction = controller.ballPositionAnimatable.value

    // Trailing position for soft drag light trail behind selector ball
    val trailPositionAnimatable = remember { Animatable(displayIndicatorFraction) }
    LaunchedEffect(controller) {
        androidx.compose.runtime.snapshotFlow { controller.ballPositionAnimatable.value }
            .collect { pos ->
                trailPositionAnimatable.animateTo(
                    targetValue = pos,
                    animationSpec = spring(
                        dampingRatio = 0.82f,
                        stiffness = 200f
                    )
                )
            }
    }

    val effectiveCompact = if (morphState == DockMorphState.DOCK || morphState == DockMorphState.MUSIC) {
        scrollCompactProgress.coerceIn(0f, 1f)
    } else {
        0f
    }

    val musicFraction by animateFloatAsState(
        targetValue = if (morphState == DockMorphState.MUSIC) 1f else 0f,
        animationSpec = if (isReducedMotion) tween(100) else spring(dampingRatio = 0.8f, stiffness = 380f),
        label = "dockMusicMorph"
    )
    val musicContentAlpha = (kotlin.math.abs(musicFraction - 0.5f) * 2f).coerceIn(0f, 1f)
    val showMusicPlayer = musicFraction >= 0.5f
    val currentMusicContentAlpha by rememberUpdatedState(musicContentAlpha)

    val musicMorphWidth = lerp(
        lerp(276.dp, 262.dp, effectiveCompact),
        lerp(330.dp, 313.5.dp, effectiveCompact),
        musicFraction
    )
    val musicMorphHeight = lerp(
        lerp(60.dp, 57.dp, effectiveCompact),
        lerp(76.dp, 72.2.dp, effectiveCompact),
        musicFraction
    )
    val musicMorphCornerRadius = musicMorphHeight / 2

    // Base Dimensions for the shared surface
    val targetBaseWidth = when (morphState) {
        DockMorphState.SEARCH -> 340.dp
        DockMorphState.MUSIC, DockMorphState.DOCK -> musicMorphWidth
    }
    val targetBaseHeight = when (morphState) {
        DockMorphState.SEARCH -> 60.dp
        DockMorphState.MUSIC, DockMorphState.DOCK -> musicMorphHeight
    }
    val targetCornerRadius = when (morphState) {
        DockMorphState.SEARCH -> targetBaseHeight / 2
        DockMorphState.MUSIC, DockMorphState.DOCK -> musicMorphCornerRadius
    }

    val useDockCompact = morphState == DockMorphState.DOCK || (morphState == DockMorphState.MUSIC && !showMusicPlayer)
    val dockRowWidth = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(256.dp, 243.2.dp, effectiveCompact)
    } else {
        256.dp
    }
    val slotPitchDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(52.dp, 49.4.dp, effectiveCompact)
    } else {
        52.dp
    }
    val ballSizeDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(44.dp, 41.8.dp, effectiveCompact)
    } else {
        44.dp
    }
    val iconContainerSizeDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(48.dp, 45.6.dp, effectiveCompact)
    } else {
        48.dp
    }
    val iconSizeDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(22.dp, 20.9.dp, effectiveCompact)
    } else {
        22.dp
    }
    val ballStartOffsetDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(2.dp, 1.9.dp, effectiveCompact)
    } else {
        2.dp
    }
    val trailOffsetDp = if (useDockCompact) {
        androidx.compose.ui.unit.lerp(24.dp, 22.8.dp, effectiveCompact)
    } else {
        24.dp
    }

    val animatedBaseWidth by animateDpAsState(
        targetValue = targetBaseWidth,
        animationSpec = if (morphState == DockMorphState.DOCK || morphState == DockMorphState.MUSIC) snap() else LIQUID_GLASS_SPRING_DP,
        label = "liquidGlassWidth"
    )
    val animatedBaseHeight by animateDpAsState(
        targetValue = targetBaseHeight,
        animationSpec = if (morphState == DockMorphState.DOCK || morphState == DockMorphState.MUSIC) snap() else LIQUID_GLASS_SPRING_DP,
        label = "liquidGlassHeight"
    )
    val animatedCornerRadius by animateDpAsState(
        targetValue = targetCornerRadius,
        animationSpec = if (morphState == DockMorphState.DOCK || morphState == DockMorphState.MUSIC) snap() else LIQUID_GLASS_SPRING_DP,
        label = "liquidGlassRadius"
    )

    // Navigation Animatable alphas & scales
    val navAlphas = remember { List(5) { Animatable(1f) } }
    val navScales = remember { List(5) { Animatable(1f) } }
    val navYOffsets = remember { List(5) { Animatable(0f) } }

    val playPauseAlpha = remember { Animatable(0f) }
    val playPauseScale = remember { Animatable(0.6f) }
    val playPauseYOffset = remember { Animatable(12f) }

    val flankAlpha = remember { Animatable(0f) }
    val flankScale = remember { Animatable(0.6f) }
    val flankYOffset = remember { Animatable(12f) }

    val closeAlpha = remember { Animatable(0f) }
    val closeScale = remember { Animatable(0.5f) }

    // Playback Mode Morph Transition Logic
    LaunchedEffect(isPlaybackMode) {
        if (isPlaybackMode) {
            launch {
                navAlphas[0].animateTo(0f, animationSpec = tween(130, easing = FastOutLinearInEasing))
                navScales[0].snapTo(0.6f)
            }
            launch {
                navAlphas[4].animateTo(0f, animationSpec = tween(130, easing = FastOutLinearInEasing))
                navScales[4].snapTo(0.6f)
            }
            launch {
                navAlphas[1].animateTo(0f, animationSpec = tween(130, delayMillis = 15, easing = FastOutLinearInEasing))
                navScales[1].snapTo(0.6f)
            }
            launch {
                navAlphas[3].animateTo(0f, animationSpec = tween(130, delayMillis = 15, easing = FastOutLinearInEasing))
                navScales[3].snapTo(0.6f)
            }
            launch {
                navAlphas[2].animateTo(0f, animationSpec = tween(130, delayMillis = 30, easing = FastOutLinearInEasing))
                navScales[2].snapTo(0.6f)
            }

            val enterSpring = spring<Float>(stiffness = 420f, dampingRatio = 0.7f)
            launch {
                delay(70)
                launch { playPauseAlpha.animateTo(1f, tween(160)) }
                launch { playPauseScale.animateTo(1f, enterSpring) }
                launch { playPauseYOffset.animateTo(0f, enterSpring) }
            }
            launch {
                delay(110)
                launch { flankAlpha.animateTo(1f, tween(160)) }
                launch { flankScale.animateTo(1f, enterSpring) }
                launch { flankYOffset.animateTo(0f, enterSpring) }
            }

            val closeSpring = spring<Float>(stiffness = 320f, dampingRatio = 0.8f)
            launch {
                delay(90)
                launch { closeAlpha.animateTo(1f, tween(180)) }
                launch { closeScale.animateTo(1f, closeSpring) }
            }
        } else {
            launch {
                closeAlpha.animateTo(0f, tween(120))
                closeScale.animateTo(0.5f, tween(120))
            }
            launch {
                flankAlpha.animateTo(0f, tween(120))
                flankScale.snapTo(0.6f)
            }
            launch {
                delay(30)
                playPauseAlpha.animateTo(0f, tween(120))
                playPauseScale.snapTo(0.6f)
            }

            val enterSpring = spring<Float>(stiffness = 420f, dampingRatio = 0.7f)
            launch {
                delay(70)
                launch { navAlphas[2].animateTo(1f, tween(160)) }
                launch { navScales[2].animateTo(1f, enterSpring) }
                launch { navYOffsets[2].animateTo(0f, enterSpring) }
            }
            launch {
                delay(105)
                listOf(1, 3).forEach { i ->
                    launch { navAlphas[i].animateTo(1f, tween(160)) }
                    launch { navScales[i].animateTo(1f, enterSpring) }
                    launch { navYOffsets[i].animateTo(0f, enterSpring) }
                }
            }
            launch {
                delay(140)
                listOf(0, 4).forEach { i ->
                    launch { navAlphas[0].animateTo(1f, tween(160)) }
                    launch { navScales[0].animateTo(1f, enterSpring) }
                    launch { navYOffsets[0].animateTo(0f, enterSpring) }
                    launch { navAlphas[4].animateTo(1f, tween(160)) }
                    launch { navScales[4].animateTo(1f, enterSpring) }
                    launch { navYOffsets[4].animateTo(0f, enterSpring) }
                }
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val searchTargetWidthDp = (maxWidth - 32.dp).coerceAtLeast(280.dp)
        val currentWidthDp = lerp(animatedBaseWidth, searchTargetWidthDp, morphFraction)

        val topSafeArea = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        val topSpacing = 24.dp
        val finalSearchY = maxOf(topSafeArea + topSpacing, 84.dp)

        val bottomRestingOffset = navBarPadding + 24.dp
        val dockHeight = animatedBaseHeight
        val restingTopY = maxHeight - bottomRestingOffset - dockHeight
        val targetTravelY = -(restingTopY - finalSearchY)
        val currentTranslateY = targetTravelY * movementFraction

        val backdropAlpha = transformProgress.coerceIn(0f, 1f) * 0.55f
        val navIconsAlpha = (1f - (morphFraction / 0.5f)).coerceIn(0f, 1f)
        val searchContentAlpha = ((morphFraction - 0.5f) / 0.5f).coerceIn(0f, 1f)
        val resultsAlpha = movementFraction.coerceIn(0f, 1f)

        // Backdrop Dim Overlay
        if (backdropAlpha > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = backdropAlpha }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        keyboardController?.hide()
                        onDismissSearch()
                    }
            )
        }

        // Search Results Panel
        if (resultsAlpha > 0.001f) {
            val resultsOffsetY = lerp(16.dp, 0.dp, resultsAlpha)
            val resultsTopPadding = finalSearchY + dockHeight + 12.dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.TopCenter)
                    .padding(top = resultsTopPadding, start = 12.dp, end = 12.dp, bottom = 12.dp)
                    .imePadding()
                    .graphicsLayer {
                        alpha = resultsAlpha
                        translationY = resultsOffsetY.toPx()
                    }
            ) {
                DockSearchResultsPanel(
                    searchQuery = searchQuery,
                    scope = searchScope,
                    allDhikrs = allDhikrs,
                    onSelectSurah = { surah ->
                        keyboardController?.hide()
                        onSelectSurah(surah)
                        onDismissSearch()
                    },
                    onSelectDua = { dua ->
                        keyboardController?.hide()
                        onSelectDua(dua)
                        onDismissSearch()
                    },
                    onSelectDuaItem = { duaItem ->
                        keyboardController?.hide()
                        onSelectDuaItem(duaItem)
                        onDismissSearch()
                    },
                    onSelectDhikr = { dhikr ->
                        keyboardController?.hide()
                        onSelectDhikr(dhikr)
                        onDismissSearch()
                    },
                    onSelectAdhkarItem = { adhkarItem ->
                        keyboardController?.hide()
                        onSelectAdhkarItem(adhkarItem)
                        onDismissSearch()
                    },
                    onSelectNameOfAllah = { name ->
                        keyboardController?.hide()
                        onSelectNameOfAllah(name)
                        onDismissSearch()
                    },
                    isDark = isDark
                )
            }
        }

        // SINGLE CONTINUOUS LIQUID GLASS MORPHING CONTAINER
        LiquidGlassSurface(
            modifier = Modifier
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .offset(y = currentTranslateY)
                .width(currentWidthDp)
                .height(dockHeight)
                .onGloballyPositioned { coords ->
                    if (!isSearchActive && morphFraction < 0.01f) {
                        val parentHeight = coords.parentLayoutCoordinates?.size?.height ?: return@onGloballyPositioned
                        val dockBounds = coords.boundsInParent()
                        val belowDockPx = (parentHeight - dockBounds.bottom).coerceAtLeast(0f)
                        val dockCenterY = (dockBounds.top + dockBounds.bottom) * 0.5f
                        val dockCenterToBottomPx = (parentHeight - dockCenterY).coerceAtLeast(0f)
                        onSpaceBelowDockPxChanged?.invoke(belowDockPx)
                        onDockCenterToBottomPxChanged?.invoke(dockCenterToBottomPx)
                    }
                },
            hazeState = hazeState,
            backgroundColor = dockBg,
            borderColor = dockBorderColor,
            cornerRadius = animatedCornerRadius,
            borderWidth = 1.5.dp,
            elevation = 16.dp,
            spotShadowColor = spotShadowColor,
            ambientShadowColor = ambientShadowColor,
            isMorphing = isMorphingActive,
            morphProgress = transformProgress,
            isDark = isDark
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                // STATE 1 & STATE 2: DOCK & MUSIC PLAYER CONTENT
                if (navIconsAlpha > 0.001f) {
                    val currentNavIconsAlpha by rememberUpdatedState(navIconsAlpha)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        if (!showMusicPlayer) {
                            // DOCK NAVIGATION ITEMS (5 SLOTS)
                            Box(
                                modifier = Modifier
                                    .width(dockRowWidth)
                                    .fillMaxHeight()
                                    .align(Alignment.Center)
                                    .pointerInput(isSearchActive, controller) {
                                        if (isSearchActive) return@pointerInput
                                        coroutineScope {
                                            awaitPointerEventScope {
                                                while (true) {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    if (currentMusicContentAlpha * currentNavIconsAlpha < 0.5f) {
                                                        continue
                                                    }
                                                    currentOnExpandNavBar()
                                                    val startX = down.position.x
                                                    val startY = down.position.y
                                                    val containerHeightPx = size.height.toFloat()
                                                    val slotPitchPx = slotPitchDp.toPx()
                                                    val startOffsetPx = (iconContainerSizeDp / 2f).toPx()

                                                    controller.onGestureStart(
                                                        startX = startX,
                                                        slotPitchPx = slotPitchPx,
                                                        startOffsetPx = startOffsetPx,
                                                        currentRoute = currentRouteState,
                                                        onFifthSlotAction = {
                                                            if (currentRouteState == "explore") {
                                                                currentOnOpenSearch()
                                                            } else {
                                                                currentOnNavigate(NavItem.EXPLORE)
                                                                currentOnFifthSlotMoreTap()
                                                            }
                                                        }
                                                    )

                                                    var isCanceled = false
                                                    try {
                                                        do {
                                                            val event = awaitPointerEvent()
                                                            val pointer = event.changes.firstOrNull { it.id == down.id } ?: break

                                                            if (pointer.pressed) {
                                                                val movedOk = controller.onGestureMove(
                                                                    currentX = pointer.position.x,
                                                                    currentY = pointer.position.y,
                                                                    startX = startX,
                                                                    startY = startY,
                                                                    containerHeightPx = containerHeightPx,
                                                                    slotPitchPx = slotPitchPx,
                                                                    startOffsetPx = startOffsetPx,
                                                                    onNavigate = currentOnNavigate
                                                                )
                                                                if (!movedOk) {
                                                                    isCanceled = true
                                                                    break
                                                                }
                                                            } else {
                                                                break
                                                            }
                                                        } while (event.changes.any { it.pressed })
                                                    } finally {
                                                        if (isCanceled) {
                                                            controller.cancelGesture()
                                                        }
                                                    }

                                                    if (!isCanceled) {
                                                        controller.onGestureRelease(
                                                            currentRoute = currentRouteState,
                                                            onNavigate = currentOnNavigate,
                                                            onFifthSlotAction = {
                                                                if (currentRouteState == "explore") {
                                                                    currentOnOpenSearch()
                                                                } else {
                                                                    currentOnNavigate(NavItem.EXPLORE)
                                                                    currentOnFifthSlotMoreTap()
                                                                }
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.CenterStart
                            ) {
                                // Soft trailing light trail behind the moving selector ball
                                val trailFraction = trailPositionAnimatable.value
                                val trailDelta = displayIndicatorFraction - trailFraction
                                val trailDistance = kotlin.math.abs(trailDelta)

                                if (trailDistance > 0.012f) {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer { alpha = navIconsAlpha * musicContentAlpha }
                                    ) {
                                        val currentCenterPx = (displayIndicatorFraction * slotPitchDp.toPx()) + trailOffsetDp.toPx()
                                        val trailCenterPx = (trailFraction * slotPitchDp.toPx()) + trailOffsetDp.toPx()
                                        val centerYPx = size.height / 2f

                                        val minXPx = minOf(currentCenterPx, trailCenterPx) - (slotPitchDp.toPx() * 0.3f)
                                        val maxXPx = maxOf(currentCenterPx, trailCenterPx) + (slotPitchDp.toPx() * 0.3f)
                                        val trailHeightPx = ballSizeDp.toPx() * 0.82f
                                        val topPx = centerYPx - (trailHeightPx / 2f)

                                        val trailAlpha = if (isDark) {
                                            (trailDistance * 1.5f).coerceIn(0.12f, 0.46f)
                                        } else {
                                            (trailDistance * 1.1f).coerceIn(0.08f, 0.32f)
                                        }

                                        val trailColor = activeHighlightBg.copy(alpha = trailAlpha)

                                        // Horizontal gradient from tail to head
                                        drawRoundRect(
                                            brush = Brush.horizontalGradient(
                                                colors = if (currentCenterPx >= trailCenterPx) {
                                                    listOf(
                                                        Color.Transparent,
                                                        trailColor.copy(alpha = trailAlpha * 0.45f),
                                                        trailColor
                                                    )
                                                } else {
                                                    listOf(
                                                        trailColor,
                                                        trailColor.copy(alpha = trailAlpha * 0.45f),
                                                        Color.Transparent
                                                    )
                                                },
                                                startX = minXPx,
                                                endX = maxXPx
                                            ),
                                            topLeft = Offset(minXPx, topPx),
                                            size = Size(maxXPx - minXPx, trailHeightPx),
                                            cornerRadius = CornerRadius(trailHeightPx / 2f, trailHeightPx / 2f)
                                        )
                                    }
                                }

                                // Active Highlight Pill with outer glow shadow
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .graphicsLayer {
                                            translationX = (displayIndicatorFraction * slotPitchDp.toPx()) + ballStartOffsetDp.toPx()
                                            scaleX = controller.ballScale.value
                                            scaleY = controller.ballScale.value
                                            alpha = navIconsAlpha * musicContentAlpha
                                        }
                                        .size(ballSizeDp)
                                        .drawBehind {
                                            val scaleVal = controller.ballScale.value
                                            val pressProgress = ((scaleVal - 1f) / 0.10f).coerceIn(0f, 1f)

                                            // Gentle breathing pulse when idle, smoothly blending into press-and-hold
                                            val effectiveIdlePulse = idlePulseState.value * (1f - pressProgress)
                                            val restingAlpha = if (isDark) {
                                                androidx.compose.ui.util.lerp(0.15f, 0.32f, effectiveIdlePulse)
                                            } else {
                                                androidx.compose.ui.util.lerp(0.10f, 0.25f, effectiveIdlePulse)
                                            }
                                            val maxPressedAlpha = if (isDark) 0.65f else 0.48f
                                            val glowAlpha = androidx.compose.ui.util.lerp(restingAlpha, maxPressedAlpha, pressProgress)

                                            val restingExpandPx = androidx.compose.ui.util.lerp(3.dp.toPx(), 6.5.dp.toPx(), effectiveIdlePulse)
                                            val maxPressedExpandPx = 10.dp.toPx()
                                            val maxGlowExpandPx = androidx.compose.ui.util.lerp(restingExpandPx, maxPressedExpandPx, pressProgress)

                                            val glowColor = activeHighlightBg.copy(alpha = glowAlpha)
                                            val centerPx = Offset(size.width / 2f, size.height / 2f)
                                            val baseRadiusPx = size.width / 2f

                                            // Faint outer glow shadow with idle breathing pulse and press confirmation
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colorStops = arrayOf(
                                                        0.0f to glowColor,
                                                        0.65f to glowColor.copy(alpha = glowAlpha * 0.45f),
                                                        1.0f to glowColor.copy(alpha = 0f)
                                                    ),
                                                    center = centerPx,
                                                    radius = baseRadiusPx + maxGlowExpandPx
                                                ),
                                                center = centerPx,
                                                radius = baseRadiusPx + maxGlowExpandPx
                                            )

                                            // Very brief, minimal ring-ripple animation upon initial press
                                            val rippleAlpha = controller.pressRippleAlpha.value
                                            val rippleProgress = controller.pressRippleProgress.value
                                            if (rippleAlpha > 0.001f) {
                                                val rippleRadius = baseRadiusPx + androidx.compose.ui.util.lerp(1.dp.toPx(), 14.dp.toPx(), rippleProgress)
                                                val ringStrokeWidth = androidx.compose.ui.util.lerp(2.dp.toPx(), 0.75.dp.toPx(), rippleProgress)
                                                val ringColor = if (isDark) {
                                                    activeHighlightBg.copy(alpha = rippleAlpha * 0.80f)
                                                } else {
                                                    activeHighlightBg.copy(alpha = rippleAlpha * 0.60f)
                                                }
                                                drawCircle(
                                                    color = ringColor,
                                                    radius = rippleRadius,
                                                    center = centerPx,
                                                    style = Stroke(width = ringStrokeWidth)
                                                )
                                            }
                                        }
                                        .clip(CircleShape)
                                        .background(activeHighlightBg)
                                )

                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    NavItem.entries.forEachIndexed { index, item ->
                                        val active = kotlin.math.round(displayIndicatorFraction).toInt().coerceIn(0, 4) == index

                                        val animatedIconColor by animateColorAsState(
                                            targetValue = if (active) activeIconColor else inactiveIconColor,
                                            animationSpec = DOCK_SPRING_COLOR,
                                            label = "dockIconColor"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .size(iconContainerSizeDp)
                                                .testTag("nav_${item.route}")
                                                .graphicsLayer {
                                                    if (index == 4) {
                                                        val targetNaturalX = androidx.compose.ui.unit.lerp(232.dp, 220.4.dp, effectiveCompact)
                                                        val naturalX = (currentWidthDp.toPx() - dockRowWidth.toPx()) / 2f + targetNaturalX.toPx()
                                                        val actualX = androidx.compose.ui.util.lerp(naturalX, 26.dp.toPx(), morphFraction)
                                                        translationX = actualX - naturalX

                                                        val targetScale = 20f / 22f
                                                        scaleX = androidx.compose.ui.util.lerp(1f, targetScale, morphFraction) * navScales[index].value
                                                        scaleY = scaleX
                                                        alpha = navAlphas[index].value * musicContentAlpha
                                                    } else {
                                                        alpha = navAlphas[index].value * navIconsAlpha * musicContentAlpha
                                                        scaleX = navScales[index].value * (1f - transformProgress * 0.35f).coerceIn(0.65f, 1f)
                                                        scaleY = navScales[index].value * (1f - transformProgress * 0.35f).coerceIn(0.65f, 1f)
                                                        translationX = -12.dp.toPx() * transformProgress
                                                        translationY = navYOffsets[index].value.dp.toPx()
                                                    }
                                                }
                                                .clip(CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (index == 4) {
                                                val isExploreActive = currentRoute == "explore"
                                                val exploreMorphProgress by animateFloatAsState(
                                                    targetValue = if (isExploreActive) 1f else 0f,
                                                    animationSpec = tween(
                                                        durationMillis = 200,
                                                        easing = CubicBezierEasing(0.4f, 0.0f, 0.2f, 1.0f)
                                                    ),
                                                    label = "exploreIconMorphProgress"
                                                )

                                                val startColor = animatedIconColor
                                                val endColor = if (isDark) Color(0xFFE5E2DC) else lightSearchIconColor
                                                val effectiveIconColor = androidx.compose.ui.graphics.lerp(startColor, endColor, morphFraction)

                                                val finalIconMorphProgress = (exploreMorphProgress + morphFraction).coerceIn(0f, 1f)

                                                HamburgerToSearchIcon(
                                                    progress = finalIconMorphProgress,
                                                    tint = effectiveIconColor,
                                                    modifier = Modifier.size(iconSizeDp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = if (active) item.iconSelected else item.iconUnselected,
                                                    contentDescription = stringResource(item.labelRes),
                                                    tint = animatedIconColor,
                                                    modifier = Modifier.size(iconSizeDp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // MUSIC PLAYER / AUDIO PLAYBACK CONTROLS
                            val playingSurah = remember(displaySurahNumber) {
                                displaySurahNumber?.let { num ->
                                    QuranData.SURAHS_DIRECTORY.find { it.number == num }
                                }
                            }
                            val haptic = LocalHapticFeedback.current
                            val canTapMusic = !isSearchActive && musicContentAlpha >= 0.5f

                            val ambientPulseAlphaState: androidx.compose.runtime.State<Float> = if (!isReducedMotion && isPlaying) {
                                val ambientInfiniteTransition = rememberInfiniteTransition(label = "ambientPulse")
                                ambientInfiniteTransition.animateFloat(
                                    initialValue = 0.08f,
                                    targetValue = 0.20f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(2800, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "ambientAlpha"
                                )
                            } else {
                                remember { mutableFloatStateOf(0.12f) }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = musicContentAlpha * navIconsAlpha }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures { _, dragAmount ->
                                            if (currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f && dragAmount < -18f) {
                                                onExpandPlayer()
                                            }
                                        }
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Left artwork/track identity badge (tap to expand full player, subtle ambient pulse when playing)
                                val primaryAccent = Color.semanticPrimaryAccent
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .graphicsLayer {
                                            alpha = flankAlpha.value
                                            scaleX = flankScale.value * musicIndicatorScaleState.value
                                            scaleY = flankScale.value * musicIndicatorScaleState.value
                                        }
                                        .clip(CircleShape)
                                        .drawBehind {
                                            val a = if (isPlaying && !isReducedMotion) ambientPulseAlphaState.value else musicIndicatorAlphaState.value
                                            drawCircle(color = primaryAccent.copy(alpha = a))
                                        }
                                        .clickable(enabled = canTapMusic) {
                                            if (flankAlpha.value * currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                currentOnExpandNavBar(); onExpandPlayer()
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = "Expand Full Player",
                                        tint = if (isDark) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                // Center Column: Title & Interactive Seeker
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    // Title & Controls Row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Track label (tap to expand full player)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 4.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = canTapMusic) {
                                                    if (currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                        currentOnExpandNavBar(); onExpandPlayer()
                                                    }
                                                },
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            AnimatedContent(
                                                targetState = Pair(playingSurah?.nameEnglish ?: "Quran Recitation", displayVerseNumber),
                                                transitionSpec = {
                                                    if (isReducedMotion) {
                                                        fadeIn(animationSpec = snap()) togetherWith fadeOut(animationSpec = snap())
                                                    } else {
                                                        (fadeIn(animationSpec = tween(280)) + slideInVertically(animationSpec = tween(280)) { 6 }) togetherWith
                                                                (fadeOut(animationSpec = tween(180)) + slideOutVertically(animationSpec = tween(180)) { -6 })
                                                    }
                                                },
                                                label = "dockTrackInfoAnim"
                                            ) { (surahTitle, verseNum) ->
                                                Column(
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Text(
                                                        text = surahTitle,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = controlIconColor,
                                                            fontSize = 12.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (verseNum != null) "Verse $verseNum • Tap for details" else (playingSurah?.nameArabic ?: "Surah Recitation"),
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            color = inactiveIconColor,
                                                            fontSize = 10.sp
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }

                                        // Playback buttons: Previous, Play/Pause, Next
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Skip Previous
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .graphicsLayer {
                                                        alpha = flankAlpha.value
                                                        scaleX = flankScale.value
                                                        scaleY = flankScale.value
                                                        translationY = flankYOffset.value.dp.toPx()
                                                    }
                                                    .clip(CircleShape)
                                                    .fiveLightPressable(enabled = canTapMusic) {
                                                        if (flankAlpha.value * currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipPrevious()
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.SkipPrevious,
                                                    contentDescription = "Previous Verse",
                                                    tint = controlIconColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            // Play / Pause Focal Button (with Loading state)
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .graphicsLayer {
                                                        alpha = playPauseAlpha.value
                                                        scaleX = playPauseScale.value
                                                        scaleY = playPauseScale.value
                                                        translationY = playPauseYOffset.value.dp.toPx()
                                                    }
                                                    .clip(CircleShape)
                                                    .background(Color.semanticPrimaryAccent)
                                                    .fiveLightPressable(enabled = canTapMusic) {
                                                        if (playPauseAlpha.value * currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onPlayPause()
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isLoading) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(18.dp),
                                                        color = Color.semanticAccentForeground,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    AnimatedContent(
                                                        targetState = isPlaying,
                                                        transitionSpec = {
                                                            fadeIn(animationSpec = tween(180)) togetherWith
                                                                    fadeOut(animationSpec = tween(140))
                                                        },
                                                        label = "dockPlayPauseIconAnim"
                                                    ) { activePlaying ->
                                                        Icon(
                                                            imageVector = if (activePlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                            contentDescription = if (activePlaying) "Pause" else "Play",
                                                            tint = Color.semanticAccentForeground,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            // Skip Next
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .graphicsLayer {
                                                        alpha = flankAlpha.value
                                                        scaleX = flankScale.value
                                                        scaleY = flankScale.value
                                                        translationY = flankYOffset.value.dp.toPx()
                                                    }
                                                    .clip(CircleShape)
                                                    .fiveLightPressable(enabled = canTapMusic) {
                                                        if (flankAlpha.value * currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSkipNext()
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.SkipNext,
                                                    contentDescription = "Next Verse",
                                                    tint = controlIconColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Interactive Scrubbing Progress Bar
                                    val progressAccent = Color.semanticPrimaryAccent
                                    val inactiveTrackColor = if (isDark) Color.White.copy(alpha = 0.20f) else Color.Black.copy(alpha = 0.14f)
                                    var isDraggingProgress by remember { mutableStateOf(false) }
                                    var dragProgressFraction by remember { mutableFloatStateOf(0f) }
                                    val progressState = rememberSmoothAudioProgressState(
                                        audioProgressFlow = audioProgressFlow,
                                        audioDurationMsFlow = audioDurationMsFlow,
                                        fallbackProgress = audioProgressProvider?.invoke() ?: audioProgress,
                                        fallbackDurationMs = audioDurationMs,
                                        isPlaying = isPlaying,
                                        isLoading = isLoading,
                                        isDragging = isDraggingProgress,
                                        dragProgressFraction = dragProgressFraction
                                    )
                                    val trackHeight by animateDpAsState(if (isDraggingProgress) 4.dp else 2.dp, animationSpec = tween(180), label = "trackH")
                                    val thumbWidth by animateDpAsState(if (isDraggingProgress) 12.dp else 8.dp, animationSpec = tween(180), label = "thumbW")
                                    val thumbHeight by animateDpAsState(if (isDraggingProgress) 6.dp else 4.dp, animationSpec = tween(180), label = "thumbH")

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(12.dp)
                                            .pointerInput(Unit) {
                                                detectTapGestures(
                                                    onPress = { offset ->
                                                        if (currentMusicContentAlpha * currentNavIconsAlpha < 0.5f) return@detectTapGestures
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                        dragProgressFraction = fraction
                                                        isDraggingProgress = true
                                                        onSeekAudio(fraction)
                                                        tryAwaitRelease()
                                                        isDraggingProgress = false
                                                    }
                                                )
                                            }
                                            .pointerInput(Unit) {
                                                detectHorizontalDragGestures(
                                                    onDragStart = { offset ->
                                                        if (currentMusicContentAlpha * currentNavIconsAlpha < 0.5f) return@detectHorizontalDragGestures
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        isDraggingProgress = true
                                                        dragProgressFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                    },
                                                    onDragEnd = {
                                                        if (!isDraggingProgress) return@detectHorizontalDragGestures
                                                        isDraggingProgress = false
                                                        onSeekAudio(dragProgressFraction)
                                                    },
                                                    onDragCancel = {
                                                        isDraggingProgress = false
                                                    },
                                                    onHorizontalDrag = { change, _ ->
                                                        if (!isDraggingProgress) return@detectHorizontalDragGestures
                                                        change.consume()
                                                        dragProgressFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                    }
                                                )
                                            },
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        androidx.compose.foundation.Canvas(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(12.dp)
                                        ) {
                                            val prog = progressState.value.coerceIn(0f, 1f)
                                            val h = trackHeight.toPx()
                                            val w = size.width
                                            val yOffset = (size.height - h) / 2f
                                            val cr = androidx.compose.ui.geometry.CornerRadius(h / 2f, h / 2f)

                                            // Inactive Track
                                            drawRoundRect(
                                                color = inactiveTrackColor,
                                                topLeft = androidx.compose.ui.geometry.Offset(0f, yOffset),
                                                size = androidx.compose.ui.geometry.Size(w, h),
                                                cornerRadius = cr
                                            )

                                            // Active Track
                                            if (prog > 0f) {
                                                val activeWidth = (w * prog).coerceIn(0f, w)
                                                drawRoundRect(
                                                    color = progressAccent,
                                                    topLeft = androidx.compose.ui.geometry.Offset(0f, yOffset),
                                                    size = androidx.compose.ui.geometry.Size(activeWidth, h),
                                                    cornerRadius = cr
                                                )

                                                // Progress Thumb
                                                val tw = thumbWidth.toPx()
                                                val th = thumbHeight.toPx()
                                                val thumbRadius = androidx.compose.ui.geometry.CornerRadius(th / 2f, th / 2f)
                                                drawRoundRect(
                                                    color = progressAccent,
                                                    topLeft = androidx.compose.ui.geometry.Offset((activeWidth - tw / 2f).coerceIn(0f, w - tw), (size.height - th) / 2f),
                                                    size = androidx.compose.ui.geometry.Size(tw, th),
                                                    cornerRadius = thumbRadius
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(6.dp))

                                // Subtle Divider & Close Button
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(1.dp)
                                            .height(24.dp)
                                            .background(dockBorderColor.copy(alpha = 0.35f))
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .graphicsLayer {
                                                alpha = closeAlpha.value
                                                scaleX = closeScale.value
                                                scaleY = closeScale.value
                                            }
                                            .clip(CircleShape)
                                            .clickable(enabled = canTapMusic) {
                                                if (closeAlpha.value * currentMusicContentAlpha * currentNavIconsAlpha >= 0.5f) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onStopAudio()
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "Dismiss audio bar",
                                            tint = inactiveIconColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // STATE 3: SEARCH BAR CONTENT
                if (isSearchActive || transformProgress > 0.001f) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = searchContentAlpha }
                            .padding(start = 16.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Magnifying glass traveling smoothly into place
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = if (isDark) dockBorderColor else lightSearchIconColor,
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .size(20.dp)
                        )

                        // Search Text Input
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    try {
                                        focusRequester.requestFocus()
                                        keyboardController?.show()
                                    } catch (_: Exception) {}
                                }
                        ) {
                            if (searchQuery.isEmpty()) {
                                val placeholderText = when (searchScope) {
                                    ExploreSearchScope.GLOBAL_EXPLORE -> "Search the Qur’an, duas, adhkar & more"
                                    ExploreSearchScope.DUA_LIBRARY -> "Search duas or categories..."
                                    ExploreSearchScope.NAMES_OF_ALLAH -> "Search by name, meaning or number..."
                                    ExploreSearchScope.DAILY_ADHKAR -> "Search adhkar..."
                                }
                                Text(
                                    text = placeholderText,
                                    color = if (isDark) Color(0xFF8E8E93) else Color(0xFF7A7771),
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                enabled = isSearchActive,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                                    .testTag("search_text_input"),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = if (isDark) activeIconColor else Color.semanticDockIconActiveBg,
                                    fontSize = 15.sp
                                ),
                                cursorBrush = SolidColor(Color.semanticPrimaryAccent),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = {
                                    keyboardController?.hide()
                                })
                            )
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Single Context-Aware 'X' Button:
                        // - If text exists: clears the query, keeps search mode open for immediate typing
                        // - If text is empty: exits search mode, dismisses keyboard, morphs back to dock
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(dockBorderColor.copy(alpha = 0.25f))
                                .clickable {
                                    if (searchQuery.isNotEmpty()) {
                                        searchQuery = ""
                                        try {
                                            focusRequester.requestFocus()
                                        } catch (_: Exception) {}
                                    } else {
                                        keyboardController?.hide()
                                        onDismissSearch()
                                    }
                                }
                                .testTag("close_search_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (searchQuery.isNotEmpty()) "Clear search query" else "Close search",
                                tint = if (isDark) activeIconColor else lightSearchClearIconColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // INDEPENDENT FLOATING JUMP-TO-CURRENT-VERSE CONTROL
        JumpToCurrentVerseControl(
            visible = isScrolledAwayFromActiveVerse && isPlaybackMode && !isSearchActive && (playingVerseNumber != null),
            playingVerseNumber = playingVerseNumber,
            isDark = isDark,
            isReducedMotion = isReducedMotion,
            dockTranslateY = currentTranslateY,
            dockHeight = dockHeight,
            onClick = onJumpToActiveVerse,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

/**
 * Independent floating Jump-to-Current-Verse control that appears cleanly above the Audio Player
 * when the user scrolls sufficiently away from the currently playing verse.
 *
 * Visual Presentation & Geometry:
 * - Completely independent floating pill with ~12dp visual gap above the Audio Player dock
 * - Zero material morphing, zero neck/connector, zero player deformation
 * - Highest z-index layering above the player and content
 *
 * Clean Independent Motion:
 * - Entrance: opacity 0 -> 1, translationY +10dp -> 0dp over 260ms (smooth Ease-Out curve)
 * - Exit: opacity 1 -> 0, translationY 0dp -> +10dp over 200ms (smooth Ease-In curve)
 * - Reduced Motion: pure instant/fade transition with 0dp translation
 */
@Composable
fun JumpToCurrentVerseControl(
    visible: Boolean,
    playingVerseNumber: Int?,
    isDark: Boolean,
    isReducedMotion: Boolean,
    dockTranslateY: Dp,
    dockHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = updateTransition(targetState = visible, label = "jumpToVerseVisibility")

    val pillAlpha by transition.animateFloat(
        transitionSpec = {
            if (isReducedMotion) {
                snap()
            } else if (targetState) {
                // Calm, polished, lightweight 260ms ease-out entrance
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            } else {
                // Clean, responsive 200ms ease-in exit
                tween(durationMillis = 200, easing = FastOutLinearInEasing)
            }
        },
        label = "jumpPillAlpha"
    ) { isVis ->
        if (isVis) 1f else 0f
    }

    val pillOffsetY by transition.animateDp(
        transitionSpec = {
            if (isReducedMotion) {
                snap()
            } else if (targetState) {
                // Entrance: gently rises +10dp -> 0dp into position
                tween(durationMillis = 260, easing = FastOutSlowInEasing)
            } else {
                // Exit: gently moves downward 0dp -> +10dp as it fades
                tween(durationMillis = 200, easing = FastOutLinearInEasing)
            }
        },
        label = "jumpPillOffsetY"
    ) { isVis ->
        if (isVis) 0.dp else 10.dp
    }

    if (pillAlpha > 0.001f || visible) {
        // Semantic theme styling: Light mode uses #8D6B1E, Dark mode uses #494556 border & #D4CCE6 text/icon
        val jumpAccentColor = if (isDark) {
            Color(0xFFD4CCE6)
        } else {
            Color(0xFF8D6B1E)
        }

        val jumpSurfaceBg = if (isDark) {
            Color(0xFF17161D)
        } else {
            Color.White
        }

        val jumpBorderColor = if (isDark) {
            Color(0xFF494556)
        } else {
            Color(0xFF8D6B1E).copy(alpha = 0.30f)
        }

        val verseText = if (playingVerseNumber == 0) "Jump to Bismillah" else "Jump to Verse ${playingVerseNumber ?: 1}"

        // Position strictly above the audio player dock with a clean 12dp air gap (8–16dp specification)
        val dockTopBaseline = 24.dp + dockHeight + 12.dp

        Box(
            modifier = modifier
                .padding(bottom = dockTopBaseline)
                .offset(y = dockTranslateY + if (isReducedMotion) 0.dp else pillOffsetY)
                .graphicsLayer {
                    alpha = pillAlpha
                }
                .zIndex(50f), // Highest stacking order: always cleanly visible above player & reader text
            contentAlignment = Alignment.Center
        ) {
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = jumpSurfaceBg,
                border = BorderStroke(1.2.dp, jumpBorderColor),
                shadowElevation = if (isDark) 4.dp else 6.dp,
                modifier = Modifier
                    .height(36.dp)
                    .testTag("jump_to_current_verse_pill")
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Jump to Verse",
                        tint = jumpAccentColor,
                        modifier = Modifier.size(15.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = verseText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = jumpAccentColor,
                            fontSize = 12.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

