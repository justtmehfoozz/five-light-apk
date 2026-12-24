package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AdhkarData
import com.example.data.model.AdhkarPersistedState
import com.example.data.model.AdhkarReaderPrefs
import com.example.data.model.AdhkarSession
import com.example.data.model.QuranTranslation
import com.example.data.model.ResolvedAdhkar
import com.example.ui.components.AdhkarLightNode
import com.example.ui.components.AdhkarLightPalette
import com.example.ui.components.AdhkarLightRing
import com.example.ui.components.CenteredGlassActionHeader
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.rememberAdhkarPalette
import com.example.ui.components.rememberPredictiveBackState
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticBackground
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay

private enum class AdhkarMode {
    RING,
    READER,
    END
}

@Composable
fun AdhkarScreen(
    adhkarState: AdhkarPersistedState,
    onEnsureFajrReset: () -> Unit,
    getNextFajrMillis: () -> Long?,
    onSelectSession: (AdhkarSession) -> Unit,
    onSetCount: (AdhkarSession, String, Int) -> Unit,
    onSetIndex: (AdhkarSession, Int) -> Unit,
    onUpdateReaderPrefs: (AdhkarReaderPrefs) -> Unit,
    onBack: () -> Unit,
    onReaderOpenChange: (Boolean) -> Unit = {},
    initialItemTitle: String? = null,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onSelectTranslation: (QuranTranslation) -> Unit = {},
    isActiveTab: Boolean = true,
    openSessionDirectly: AdhkarSession? = null,
    onDirectOpenConsumed: () -> Unit = {}
) {
    val isReducedMotion = rememberIsReducedMotion()
    var modeName by rememberSaveable { mutableStateOf(AdhkarMode.RING.name) }
    val mode = remember(modeName) { AdhkarMode.valueOf(modeName) }
    var readerStartIndex by rememberSaveable { mutableIntStateOf(0) }

    val morningItems = remember { AdhkarData.itemsForSession(AdhkarSession.MORNING) }
    val eveningItems = remember { AdhkarData.itemsForSession(AdhkarSession.EVENING) }

    val selectedSession = adhkarState.lastSelectedSession
    val activeItems = if (selectedSession == AdhkarSession.MORNING) morningItems else eveningItems
    val activeProgress = adhkarState.progressFor(selectedSession)

    val morningCompletedIds = remember(morningItems, adhkarState.morning.counts) {
        completedIdSet(morningItems, adhkarState.morning.counts)
    }
    val eveningCompletedIds = remember(eveningItems, adhkarState.evening.counts) {
        completedIdSet(eveningItems, adhkarState.evening.counts)
    }

    // Track last-seen completed IDs per session (in-memory only; never touches persisted state).
    var lastSeenMorningIds by remember { mutableStateOf(morningCompletedIds) }
    var lastSeenEveningIds by remember { mutableStateOf(eveningCompletedIds) }

    // Play the completion breath at most once per completed session cycle.
    var morningBreathPlayed by rememberSaveable {
        mutableStateOf(morningItems.isNotEmpty() && morningCompletedIds.size >= morningItems.size)
    }
    var eveningBreathPlayed by rememberSaveable {
        mutableStateOf(eveningItems.isNotEmpty() && eveningCompletedIds.size >= eveningItems.size)
    }

    var travelEventKey by remember { mutableIntStateOf(0) }
    var travelFromIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var travelSession by remember { mutableStateOf<AdhkarSession?>(null) }
    var pendingBreath by remember { mutableStateOf(false) }

    // Verify Fajr reset on entry and schedule live reset at next Fajr.
    LaunchedEffect(Unit) {
        onEnsureFajrReset()
        while (true) {
            val nextFajr = getNextFajrMillis() ?: break
            val waitMs = (nextFajr - System.currentTimeMillis() + 1000L).coerceAtLeast(1000L)
            delay(waitMs.coerceAtMost(60 * 60 * 1000L))
            onEnsureFajrReset()
        }
    }

    // Reset breath/seen tracking if a session becomes incomplete again (e.g., Fajr reset).
    LaunchedEffect(morningCompletedIds, eveningCompletedIds) {
        if (morningCompletedIds.size < morningItems.size && morningBreathPlayed) {
            morningBreathPlayed = false
        }
        if (morningCompletedIds.isEmpty() && lastSeenMorningIds.isNotEmpty()) {
            lastSeenMorningIds = emptySet()
        }
        if (eveningCompletedIds.size < eveningItems.size && eveningBreathPlayed) {
            eveningBreathPlayed = false
        }
        if (eveningCompletedIds.isEmpty() && lastSeenEveningIds.isNotEmpty()) {
            lastSeenEveningIds = emptySet()
        }
    }

    // Dispatch traveling light arc(s) and one-shot completion breath when Ring or End becomes visible.
    LaunchedEffect(mode, selectedSession, morningCompletedIds, eveningCompletedIds) {
        if (mode == AdhkarMode.READER) {
            travelFromIndices = emptyList()
            pendingBreath = false
            travelSession = null
            return@LaunchedEffect
        }

        if (travelSession != null && travelSession != selectedSession) {
            travelFromIndices = emptyList()
            pendingBreath = false
            travelSession = null
        }

        val items = if (selectedSession == AdhkarSession.MORNING) morningItems else eveningItems
        val currentCompleted = if (selectedSession == AdhkarSession.MORNING) {
            morningCompletedIds
        } else {
            eveningCompletedIds
        }
        val lastSeen = if (selectedSession == AdhkarSession.MORNING) {
            lastSeenMorningIds
        } else {
            lastSeenEveningIds
        }
        val alreadyBreathed = if (selectedSession == AdhkarSession.MORNING) {
            morningBreathPlayed
        } else {
            eveningBreathPlayed
        }

        val newlyCompletedIndices = items.mapIndexedNotNull { idx, item ->
            if (item.id in currentCompleted && item.id !in lastSeen) idx else null
        }

        val allCompleteNow = items.isNotEmpty() && currentCompleted.size >= items.size
        val shouldBreath = allCompleteNow && !alreadyBreathed && lastSeen.size < items.size

        if (newlyCompletedIndices.isNotEmpty() || shouldBreath) {
            travelSession = selectedSession
            travelFromIndices = newlyCompletedIndices
            pendingBreath = shouldBreath
            travelEventKey += 1

            if (selectedSession == AdhkarSession.MORNING) {
                lastSeenMorningIds = currentCompleted
                if (shouldBreath) morningBreathPlayed = true
            } else {
                lastSeenEveningIds = currentCompleted
                if (shouldBreath) eveningBreathPlayed = true
            }
        }
    }

    // Handle deep link from global search
    LaunchedEffect(initialItemTitle) {
        if (!initialItemTitle.isNullOrBlank()) {
            val entry = AdhkarData.DAILY_ADHKAR.firstOrNull { it.matchesTitle(initialItemTitle) }
            if (entry != null) {
                val targetSession = when {
                    selectedSession in entry.sessions -> selectedSession
                    AdhkarSession.MORNING in entry.sessions -> AdhkarSession.MORNING
                    else -> AdhkarSession.EVENING
                }
                val sessionItems = if (targetSession == AdhkarSession.MORNING) morningItems else eveningItems
                val idx = sessionItems.indexOfFirst { it.id == entry.id }.coerceAtLeast(0)
                onSelectSession(targetSession)
                readerStartIndex = idx
                modeName = AdhkarMode.READER.name
            }
        }
    }

    // Handle direct session launch from Prayer Journey (Morning / Evening Adhkar)
    LaunchedEffect(openSessionDirectly) {
        val targetSession = openSessionDirectly ?: return@LaunchedEffect
        val sessionItems = if (targetSession == AdhkarSession.MORNING) morningItems else eveningItems
        val sessionProgress = adhkarState.progressFor(targetSession)
        val idx = (sessionProgress.firstUnfinishedIndex(sessionItems) ?: 0)
            .coerceIn(0, (sessionItems.size - 1).coerceAtLeast(0))
        onSelectSession(targetSession)
        readerStartIndex = idx
        onSetIndex(targetSession, idx)
        modeName = AdhkarMode.READER.name
        onDirectOpenConsumed()
    }

    // Hide the bottom dock while in Reader mode; restore when leaving AdhkarScreen.
    LaunchedEffect(mode) {
        onReaderOpenChange(mode == AdhkarMode.READER)
    }
    DisposableEffect(Unit) {
        onDispose { onReaderOpenChange(false) }
    }

    // Handle system back on End screen -> return to Ring
    val endBackState = rememberPredictiveBackState()
    RegisterPredictiveBackHandler(
        enabled = isActiveTab && mode == AdhkarMode.END,
        backState = endBackState,
        onBack = { modeName = AdhkarMode.RING.name }
    )

    val morningNodes = remember(morningItems, adhkarState.morning) {
        buildLightNodes(morningItems, adhkarState.morning.counts)
    }
    val eveningNodes = remember(eveningItems, adhkarState.evening) {
        buildLightNodes(eveningItems, adhkarState.evening.counts)
    }
    val activeNodes = if (selectedSession == AdhkarSession.MORNING) morningNodes else eveningNodes

    val openReaderAt: (Int) -> Unit = { idx ->
        val safeIdx = idx.coerceIn(0, (activeItems.size - 1).coerceAtLeast(0))
        readerStartIndex = safeIdx
        onSetIndex(selectedSession, safeIdx)
        modeName = AdhkarMode.READER.name
    }

    val currentTravelIndices = if (travelSession == selectedSession) travelFromIndices else emptyList()
    val currentTravelKey = if (travelSession == selectedSession) travelEventKey else 0
    val currentPlayBreath = travelSession == selectedSession && pendingBreath

    val clearTravelForKey: (Int) -> Unit = { key ->
        if (key == travelEventKey) {
            travelFromIndices = emptyList()
        }
    }
    val clearBreathForKey: (Int) -> Unit = { key ->
        if (key == travelEventKey) {
            pendingBreath = false
        }
    }

    AnimatedContent(
        targetState = mode,
        transitionSpec = {
            if (isReducedMotion) {
                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
            } else {
                when {
                    targetState == AdhkarMode.READER ->
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    initialState == AdhkarMode.READER ->
                        fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                    targetState == AdhkarMode.END ->
                        slideInHorizontally(tween(240)) { it / 6 } + fadeIn(tween(240)) togetherWith
                            fadeOut(tween(180))
                    else ->
                        fadeIn(tween(220)) togetherWith
                            slideOutHorizontally(tween(200)) { it / 6 } + fadeOut(tween(180))
                }
            }
        },
        label = "adhkar_mode_transition",
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.semanticBackground)
    ) { currentMode ->
        when (currentMode) {
            AdhkarMode.RING -> {
                val firstUnfinishedIdx = activeProgress.firstUnfinishedIndex(activeItems)
                val firstUnfinishedTitle = firstUnfinishedIdx?.let { activeItems.getOrNull(it)?.title }
                AdhkarLightRingScreen(
                    selectedSession = selectedSession,
                    morningDone = adhkarState.morning.completedCount(morningItems),
                    morningTotal = morningItems.size,
                    eveningDone = adhkarState.evening.completedCount(eveningItems),
                    eveningTotal = eveningItems.size,
                    activeNodes = activeNodes,
                    activeDone = activeProgress.completedCount(activeItems),
                    activeTotal = activeItems.size,
                    firstUnfinishedIndex = firstUnfinishedIdx,
                    firstUnfinishedTitle = firstUnfinishedTitle,
                    travelFromIndices = currentTravelIndices,
                    travelEventKey = currentTravelKey,
                    playCompletionBreath = currentPlayBreath,
                    onTravelFinished = { clearTravelForKey(currentTravelKey) },
                    onBreathFinished = { clearBreathForKey(currentTravelKey) },
                    onSelectSession = onSelectSession,
                    onStartOrContinue = {
                        val nextIdx = activeProgress.firstUnfinishedIndex(activeItems) ?: 0
                        openReaderAt(nextIdx)
                    },
                    onLightClick = openReaderAt,
                    onBack = onBack
                )
            }

            AdhkarMode.READER -> {
                AdhkarReaderScreen(
                    session = selectedSession,
                    items = activeItems,
                    counts = activeProgress.counts,
                    initialIndex = readerStartIndex,
                    readerPrefs = adhkarState.readerPrefs,
                    onPageChanged = { page -> onSetIndex(selectedSession, page) },
                    onIncrementCount = { entryId, nextCount ->
                        onSetCount(selectedSession, entryId, nextCount)
                    },
                    onUpdateReaderPrefs = onUpdateReaderPrefs,
                    onSessionFinished = { modeName = AdhkarMode.END.name },
                    onClose = { modeName = AdhkarMode.RING.name },
                    selectedTranslation = selectedTranslation,
                    onSelectTranslation = onSelectTranslation,
                    isActiveTab = isActiveTab
                )
            }

            AdhkarMode.END -> {
                val completedCount = activeProgress.completedCount(activeItems)
                val remainingCount = (activeItems.size - completedCount).coerceAtLeast(0)
                val allComplete = remainingCount == 0 && activeItems.isNotEmpty()
                val nextTitle = activeProgress.firstUnfinishedIndex(activeItems)
                    ?.let { activeItems.getOrNull(it)?.title }

                AdhkarEndScreen(
                    session = selectedSession,
                    nodes = activeNodes,
                    completedCount = completedCount,
                    totalCount = activeItems.size,
                    remainingCount = remainingCount,
                    allComplete = allComplete,
                    nextUnfinishedTitle = nextTitle,
                    travelFromIndices = currentTravelIndices,
                    travelEventKey = currentTravelKey,
                    playCompletionBreath = currentPlayBreath,
                    onTravelFinished = { clearTravelForKey(currentTravelKey) },
                    onBreathFinished = { clearBreathForKey(currentTravelKey) },
                    onPrimaryAction = {
                        if (allComplete) {
                            modeName = AdhkarMode.RING.name
                        } else {
                            val nextIdx = activeProgress.firstUnfinishedIndex(activeItems) ?: 0
                            openReaderAt(nextIdx)
                        }
                    },
                    onBackToRing = { modeName = AdhkarMode.RING.name },
                    onLightClick = openReaderAt
                )
            }
        }
    }
}

private fun completedIdSet(
    items: List<ResolvedAdhkar>,
    counts: Map<String, Int>
): Set<String> = items
    .asSequence()
    .filter { (counts[it.id] ?: 0) >= it.repeatCount.coerceAtLeast(1) }
    .map { it.id }
    .toSet()

private fun buildLightNodes(
    items: List<ResolvedAdhkar>,
    counts: Map<String, Int>
): List<AdhkarLightNode> {
    val firstUnfinished = items.indexOfFirst { (counts[it.id] ?: 0) < it.repeatCount }
    return items.mapIndexed { index, item ->
        val c = (counts[item.id] ?: 0).coerceAtLeast(0)
        val target = item.repeatCount.coerceAtLeast(1)
        AdhkarLightNode(
            id = item.id,
            title = item.title,
            isCompleted = c >= target,
            isCurrent = index == firstUnfinished,
            progress = (c.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        )
    }
}

@Composable
private fun AdhkarLightRingScreen(
    selectedSession: AdhkarSession,
    morningDone: Int,
    morningTotal: Int,
    eveningDone: Int,
    eveningTotal: Int,
    activeNodes: List<AdhkarLightNode>,
    activeDone: Int,
    activeTotal: Int,
    firstUnfinishedIndex: Int?,
    firstUnfinishedTitle: String?,
    travelFromIndices: List<Int>,
    travelEventKey: Int,
    playCompletionBreath: Boolean,
    onTravelFinished: () -> Unit,
    onBreathFinished: () -> Unit,
    onSelectSession: (AdhkarSession) -> Unit,
    onStartOrContinue: () -> Unit,
    onLightClick: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = rememberAdhkarPalette(selectedSession)
    val headerHazeState = remember { HazeState() }
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var measuredHeaderHeight by remember { mutableStateOf<Dp?>(null) }
    val topPadding = (measuredHeaderHeight ?: (statusBarTop + 56.dp)) + 4.dp
    val bottomDockClearance = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 96.dp

    val isSessionComplete = activeTotal > 0 && activeDone >= activeTotal
    val ctaLabel = when {
        isSessionComplete -> "Read Again"
        activeDone in 1 until activeTotal && firstUnfinishedIndex != null -> "Continue"
        else -> "Start"
    }
    val ringSubtitle = when {
        isSessionComplete -> "Completed"
        !firstUnfinishedTitle.isNullOrBlank() -> firstUnfinishedTitle
        else -> ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.semanticBackground)
            .testTag("adhkar_ring_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .haze(state = headerHazeState)
                .background(androidx.compose.ui.graphics.Color.semanticBackground)
                .padding(top = topPadding, bottom = bottomDockClearance)
        ) {
            // Larger ring (~75% of screen width), bounded cleanly on tablets and shorter phones.
            val ringSize = minOf(maxWidth * 0.75f, maxHeight * 0.56f).coerceIn(220.dp, 360.dp)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Balanced slightly upward to settle calmly above the controls.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AdhkarLightRing(
                        nodes = activeNodes,
                        centerPrimaryText = "$activeDone of $activeTotal",
                        centerSecondaryText = ringSubtitle,
                        session = selectedSession,
                        ringSize = ringSize,
                        interactive = true,
                        centerSecondaryIsAccent = isSessionComplete,
                        travelFromIndices = travelFromIndices,
                        travelEventKey = travelEventKey,
                        playCompletionBreath = playCompletionBreath,
                        onTravelFinished = onTravelFinished,
                        onBreathFinished = onBreathFinished,
                        onLightClick = onLightClick
                    )
                }

                // Session selector + primary CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdhkarSessionButton(
                            session = AdhkarSession.MORNING,
                            icon = Icons.Outlined.WbSunny,
                            doneCount = morningDone,
                            totalCount = morningTotal,
                            isSelected = selectedSession == AdhkarSession.MORNING,
                            selectedPalette = palette,
                            onClick = { onSelectSession(AdhkarSession.MORNING) },
                            modifier = Modifier.weight(1f)
                        )
                        AdhkarSessionButton(
                            session = AdhkarSession.EVENING,
                            icon = Icons.Outlined.NightsStay,
                            doneCount = eveningDone,
                            totalCount = eveningTotal,
                            isSelected = selectedSession == AdhkarSession.EVENING,
                            selectedPalette = palette,
                            onClick = { onSelectSession(AdhkarSession.EVENING) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = onStartOrContinue,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accentButtonBg,
                            contentColor = palette.accentButtonContent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(CircleShape)
                            .testTag("adhkar_primary_cta")
                    ) {
                        Text(
                            text = ctaLabel,
                            fontFamily = SpaceGrotesk,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Glass header matching the 99 Names screen (back circle + centered title pill, no trailing icon)
        CenteredGlassActionHeader(
            title = stringResource(R.string.explore_daily_adhkar),
            hazeState = headerHazeState,
            onBack = onBack,
            trailingIcon = Icons.Outlined.Translate,
            trailingContentDescription = "",
            onTrailingClick = {},
            showTrailingButton = false,
            titleColor = androidx.compose.ui.graphics.Color.semanticPrimaryText,
            iconTint = androidx.compose.ui.graphics.Color.semanticPrimaryText,
            backContentDescription = stringResource(R.string.action_back),
            backButtonTestTag = "adhkar_back_button",
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { size ->
                    measuredHeaderHeight = with(density) { size.height.toDp() }
                }
        )
    }
}

@Composable
private fun AdhkarSessionButton(
    session: AdhkarSession,
    icon: ImageVector,
    doneCount: Int,
    totalCount: Int,
    isSelected: Boolean,
    selectedPalette: AdhkarLightPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val bgColor = if (isSelected) {
        selectedPalette.accentContainer
    } else {
        androidx.compose.ui.graphics.Color.semanticControl.copy(
            alpha = if (selectedPalette.isDark) 0.55f else 0.72f
        )
    }
    val borderColor = if (isSelected) {
        selectedPalette.accentGlow.copy(alpha = if (selectedPalette.isDark) 0.70f else 0.60f)
    } else {
        androidx.compose.ui.graphics.Color.semanticBorder
    }
    val subtitle = if (totalCount > 0 && doneCount >= totalCount) {
        "Completed"
    } else {
        "$doneCount of $totalCount"
    }

    Surface(
        shape = shape,
        color = bgColor,
        border = BorderStroke(if (isSelected) 1.25.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag("adhkar_session_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) {
                    selectedPalette.accent
                } else {
                    androidx.compose.ui.graphics.Color.semanticSecondaryText
                },
                modifier = Modifier.size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = session.label,
                    fontFamily = SpaceGrotesk,
                    fontSize = 14.5.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = androidx.compose.ui.graphics.Color.semanticPrimaryText
                )
                Text(
                    text = subtitle,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = if (isSelected) {
                        selectedPalette.accent
                    } else {
                        androidx.compose.ui.graphics.Color.semanticMutedText
                    }
                )
            }
        }
    }
}

@Composable
private fun AdhkarEndScreen(
    session: AdhkarSession,
    nodes: List<AdhkarLightNode>,
    completedCount: Int,
    totalCount: Int,
    remainingCount: Int,
    allComplete: Boolean,
    nextUnfinishedTitle: String?,
    travelFromIndices: List<Int>,
    travelEventKey: Int,
    playCompletionBreath: Boolean,
    onTravelFinished: () -> Unit,
    onBreathFinished: () -> Unit,
    onPrimaryAction: () -> Unit,
    onBackToRing: () -> Unit,
    onLightClick: (Int) -> Unit
) {
    val palette = rememberAdhkarPalette(session)
    val headline = if (allComplete) {
        session.completedTitle
    } else {
        if (remainingCount == 1) "1 remaining" else "$remainingCount remaining"
    }
    val subtitle = if (allComplete) {
        "$completedCount of $totalCount completed"
    } else {
        "You have completed $completedCount of $totalCount in your ${session.label.lowercase()} adhkar."
    }
    val ringSubtitle = when {
        allComplete -> "Completed"
        !nextUnfinishedTitle.isNullOrBlank() -> nextUnfinishedTitle
        else -> ""
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.ui.graphics.Color.semanticBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("adhkar_end_screen")
    ) {
        val ringSize = minOf(maxWidth * 0.68f, maxHeight * 0.44f).coerceIn(216.dp, 316.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                AdhkarLightRing(
                    nodes = nodes,
                    centerPrimaryText = "$completedCount of $totalCount",
                    centerSecondaryText = ringSubtitle,
                    session = session,
                    ringSize = ringSize,
                    interactive = !allComplete,
                    centerSecondaryIsAccent = allComplete,
                    travelFromIndices = travelFromIndices,
                    travelEventKey = travelEventKey,
                    playCompletionBreath = playCompletionBreath,
                    onTravelFinished = onTravelFinished,
                    onBreathFinished = onBreathFinished,
                    onLightClick = onLightClick
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = headline,
                        fontFamily = SerifHeaderFont,
                        fontSize = 28.sp,
                        lineHeight = 34.sp,
                        color = androidx.compose.ui.graphics.Color.semanticPrimaryText,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitle,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = androidx.compose.ui.graphics.Color.semanticSecondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .padding(bottom = 80.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPrimaryAction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accentButtonBg,
                        contentColor = palette.accentButtonContent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .testTag("adhkar_end_primary_button")
                ) {
                    Text(
                        text = if (allComplete) "Done" else "Continue",
                        fontFamily = SpaceGrotesk,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!allComplete) {
                    TextButton(
                        onClick = onBackToRing,
                        modifier = Modifier
                            .height(48.dp)
                            .clip(CircleShape)
                            .testTag("adhkar_end_back_button")
                    ) {
                        Text(
                            text = "Back",
                            fontFamily = SpaceGrotesk,
                            fontSize = 14.sp,
                            color = androidx.compose.ui.graphics.Color.semanticSecondaryText
                        )
                    }
                }
            }
        }
    }
}
