package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.PrayerLogEntity
import com.example.data.model.AdhkarSession
import com.example.data.model.JourneyNodeType
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerJourneyNode
import com.example.data.model.PrayerName
import com.example.data.model.PrayerStatus
import com.example.data.util.PrayerCalc
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.rememberIsReducedMotion
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

private const val CARD_COLOR_DURATION_MS = 200
private val ExpandEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private object LightPathPalette {
    val DarkPrimaryText = Color.White
    val DarkSecondaryText = Color.White.copy(alpha = 0.70f)
    val DarkAccent = Color(0xFFA29BB8)
    val DarkMissed = Color(0xFFE0A3A3)

    val LightPrimaryText = Color(0xFF141416)
    val LightSecondaryText = Color.Black.copy(alpha = 0.65f)
    val LightAccent = Color(0xFF494556)
    val LightMissed = Color(0xFF7D3434)
}

@Composable
fun PrayerJourneySheet(
    nodes: List<PrayerJourneyNode>,
    fardPrayers: List<PrayerItem> = emptyList(),
    is24Hour: Boolean = false,
    onTogglePrayer: (PrayerName) -> Unit = {},
    onSetPrayerStatus: (PrayerName, PrayerStatus) -> Unit = { _, _ -> },
    onSetPrayerStatusWithDate: ((PrayerName, String, PrayerStatus) -> Unit)? = null,
    todayPrayerLog: PrayerLogEntity? = null,
    todayDateString: String = "",
    onOpenAdhkarSession: (AdhkarSession) -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isAppInDarkTheme()
    val isReducedMotion = rememberIsReducedMotion()
    val bgColor = MaterialTheme.colorScheme.background
    val hazeState = remember { HazeState() }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var measuredHeaderHeight by remember { mutableStateOf<Dp?>(null) }
    val headerAnchorHeight = measuredHeaderHeight ?: (statusBarTop + 56.dp)
    val listTopPadding = headerAnchorHeight + 10.dp

    val primaryText = if (isDark) LightPathPalette.DarkPrimaryText else LightPathPalette.LightPrimaryText
    val secondaryText = if (isDark) LightPathPalette.DarkSecondaryText else LightPathPalette.LightSecondaryText
    val accent = if (isDark) LightPathPalette.DarkAccent else LightPathPalette.LightAccent
    val missedColor = if (isDark) LightPathPalette.DarkMissed else LightPathPalette.LightMissed

    // Live clock for the "Now" card countdown
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    // Expanded card state (single expanded node keeps the path serene)
    var expandedNodeId by remember { mutableStateOf<String?>(null) }

    // Steady-anchor tracking when closing a card above the newly tapped card
    var expandAnchorKey by remember { mutableStateOf<String?>(null) }
    var expandAnchorOffset by remember { mutableIntStateOf(0) }
    var expandAnchorToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(expandAnchorToken) {
        if (expandAnchorToken == 0 || isReducedMotion) return@LaunchedEffect
        val key = expandAnchorKey ?: return@LaunchedEffect
        val targetOffset = expandAnchorOffset
        val startTime = withFrameNanos { it }
        while (true) {
            if (listState.isScrollInProgress) break
            val nowNanos = withFrameNanos { it }
            val current = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key }
            if (current != null && current.offset != targetOffset) {
                listState.dispatchRawDelta((current.offset - targetOffset).toFloat())
            }
            if ((nowNanos - startTime) >= 320_000_000L) break
        }
    }

    // Light path fill animation (under 700ms; respects reduced motion)
    val lineFillAnim = remember { Animatable(if (isReducedMotion) 1f else 0f) }
    LaunchedEffect(isReducedMotion, nodes.isNotEmpty()) {
        if (nodes.isEmpty()) return@LaunchedEffect
        if (isReducedMotion) {
            lineFillAnim.snapTo(1f)
        } else {
            lineFillAnim.snapTo(0f)
            lineFillAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing)
            )
        }
    }

    // Very gentle breathing pulse for the current point on the light line (read strictly inside Canvas draw)
    val breatheAlphaState: State<Float>
    val breatheScaleState: State<Float>
    if (isReducedMotion) {
        breatheAlphaState = remember { mutableFloatStateOf(0.28f) }
        breatheScaleState = remember { mutableFloatStateOf(1f) }
    } else {
        val transition = rememberInfiniteTransition(label = "light_path_breathe")
        breatheAlphaState = transition.animateFloat(
            initialValue = 0.16f,
            targetValue = 0.40f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "light_path_breathe_alpha"
        )
        breatheScaleState = transition.animateFloat(
            initialValue = 0.90f,
            targetValue = 1.18f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "light_path_breathe_scale_val"
        )
    }

    val currentIndex = remember(nodes) { nodes.indexOfFirst { it.isCurrentNow } }
    val currentNode = if (currentIndex >= 0) nodes[currentIndex] else nodes.firstOrNull()
    val nextDistinctNode = remember(nodes, currentIndex) {
        if (currentNode == null) null
        else nodes.drop((currentIndex + 1).coerceAtLeast(0))
            .firstOrNull { it.timeMillis > currentNode.timeMillis }
    }

    // Start at the top with the Now card visible; auto-scroll only if the current item is off screen.
    var hasCheckedInitialScroll by remember { mutableStateOf(false) }
    LaunchedEffect(nodes.isNotEmpty(), currentIndex) {
        if (hasCheckedInitialScroll || nodes.isEmpty() || currentIndex < 0) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        hasCheckedInitialScroll = true
        val currentKey = "${nodes[currentIndex].id}_${nodes[currentIndex].dateString}"
        val layoutInfo = listState.layoutInfo
        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.key == currentKey }
        val isOffScreen = visibleItem == null ||
            (visibleItem.offset + visibleItem.size > layoutInfo.viewportEndOffset)
        if (isOffScreen) {
            val targetLazyIndex = 1 + currentIndex // 0 = Now card, 1..n = timeline nodes
            if (isReducedMotion) {
                listState.scrollToItem(index = targetLazyIndex)
            } else {
                listState.animateScrollToItem(index = targetLazyIndex)
            }
        }
    }

    // Strictly count TODAY's 5 Fard prayers (never mix in previous night's Maghrib/Isha)
    val todayCompletedCount = remember(todayPrayerLog) {
        val log = todayPrayerLog ?: return@remember 0
        listOf(
            PrayerName.FAJR,
            PrayerName.DHUHR,
            PrayerName.ASR,
            PrayerName.MAGHRIB,
            PrayerName.ISHA
        ).count { log.isCompleted(it) }
    }

    val applyPrayerStatus: (PrayerJourneyNode, PrayerStatus) -> Unit = { node, status ->
        val pName = node.prayerName
        if (pName != null && !node.isFuture) {
            val targetDate = node.dateString.ifBlank { todayDateString }
            if (onSetPrayerStatusWithDate != null && targetDate.isNotBlank()) {
                onSetPrayerStatusWithDate(pName, targetDate, status)
            } else {
                onSetPrayerStatus(pName, status)
            }
        }
    }

    // Full-screen overlay inside the main Compose tree so Haze backdrop blur samples live content.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("prayer_journey_screen")
    ) {
        // Match Dua Library's exact TopProgressiveBlurContainer + opaque LazyColumn setup.
        TopProgressiveBlurContainer(
            anchorHeight = headerAnchorHeight,
            backgroundColor = bgColor,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .haze(state = hazeState)
                    .background(bgColor),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = listTopPadding,
                    bottom = 36.dp
                )
            ) {
                // "Now" card on top
                if (currentNode != null) {
                    item(key = "now_card") {
                        LightPathNowCard(
                            currentNode = currentNode,
                            nextNode = nextDistinctNode,
                            fardPrayers = fardPrayers,
                            is24Hour = is24Hour,
                            nowMillis = nowMillis,
                            isDark = isDark,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accent = accent,
                            modifier = Modifier.padding(bottom = 20.dp)
                        )
                    }
                }

                if (nodes.isEmpty()) {
                    item(key = "empty_state") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Calculating prayer timeline...",
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                color = secondaryText
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = nodes,
                        key = { _, node -> "${node.id}_${node.dateString}" }
                    ) { index, node ->
                        val isExpanded = expandedNodeId == node.id
                        LightPathTimelineItem(
                            node = node,
                            index = index,
                            totalCount = nodes.size,
                            currentIndex = currentIndex,
                            lineFillProgress = lineFillAnim.value,
                            breatheAlphaProvider = { breatheAlphaState.value },
                            breatheScaleProvider = { breatheScaleState.value },
                            isExpanded = isExpanded,
                            isDark = isDark,
                            isReducedMotion = isReducedMotion,
                            primaryText = primaryText,
                            secondaryText = secondaryText,
                            accent = accent,
                            missedColor = missedColor,
                            onToggleExpand = {
                                val itemKey = "${node.id}_${node.dateString}"
                                val closingId = expandedNodeId
                                val nextId = if (isExpanded) null else node.id
                                if (nextId != null && closingId != null && closingId != nextId) {
                                    val closingIdx = nodes.indexOfFirst { it.id == closingId }
                                    if (closingIdx in 0 until index) {
                                        listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == itemKey }
                                            ?.let { info ->
                                                expandAnchorKey = itemKey
                                                expandAnchorOffset = info.offset
                                                expandAnchorToken += 1
                                            }
                                    }
                                }
                                expandedNodeId = nextId
                            },
                            onSetStatus = { status -> applyPrayerStatus(node, status) },
                            onOpenAdhkar = { session -> onOpenAdhkarSession(session) }
                        )
                    }
                }

                // Quiet footer: strictly today's 5 Fard prayers, no streaks
                item(key = "journey_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 24.dp, bottom = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.width(40.dp),
                            thickness = 1.dp,
                            color = secondaryText.copy(alpha = 0.25f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Today: $todayCompletedCount/5 prayers",
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.3.sp,
                            color = secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("prayer_journey_footer")
                        )
                    }
                }
            }
        }

        // Floating frosted glass header
        LightPathHeader(
            hazeState = hazeState,
            isDark = isDark,
            primaryText = primaryText,
            onDismiss = onDismiss,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .onSizeChanged { size ->
                    measuredHeaderHeight = with(density) { size.height.toDp() }
                }
        )
    }
}

@Composable
private fun LightPathHeader(
    hazeState: HazeState,
    isDark: Boolean,
    primaryText: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val controlSize = 46.dp
    val touchTargetSize = 48.dp
    val sideOverhang = (touchTargetSize - controlSize) / 2
    val minPillClearance = 12.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 15.dp, end = 15.dp, top = 8.dp)
    ) {
        val reservedPerSide = sideOverhang + controlSize + minPillClearance
        val maxCenteredPillWidth = (maxWidth - reservedPerSide * 2).coerceAtLeast(0.dp)

        // Centered frosted glass title pill matching Dua Library header style
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = maxCenteredPillWidth)
                .height(controlSize)
                .fiveLightDockGlass(
                    hazeState = hazeState,
                    shape = CircleShape,
                    isDark = isDark
                )
                .padding(horizontal = 22.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Prayer Journey",
                fontFamily = SerifHeaderFont,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Circular frosted glass close button (46dp visual, 48dp touch target)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(touchTargetSize)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(
                    role = Role.Button,
                    onClick = onDismiss
                )
                .testTag("prayer_journey_close_button"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(controlSize)
                    .fiveLightDockGlass(
                        hazeState = hazeState,
                        shape = CircleShape,
                        isDark = isDark
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Prayer Journey",
                    tint = primaryText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatRemainingText(remainingMs: Long): String {
    val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(0L)
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        totalMinutes == 0L -> "< 1m remaining"
        hours > 0L && mins > 0L -> "${hours}h ${mins}m remaining"
        hours > 0L -> "${hours}h remaining"
        else -> "${mins}m remaining"
    }
}

@Composable
private fun LightPathNowCard(
    currentNode: PrayerJourneyNode,
    nextNode: PrayerJourneyNode?,
    fardPrayers: List<PrayerItem>,
    is24Hour: Boolean,
    nowMillis: Long,
    isDark: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isIshaNow = currentNode.prayerName == PrayerName.ISHA
    val nightWindow = remember(isIshaNow, fardPrayers, is24Hour, nowMillis) {
        if (isIshaNow && fardPrayers.isNotEmpty()) {
            PrayerCalc.calculateTahajjudWindow(fardPrayers, is24Hour, nowMillis)
        } else {
            null
        }
    }
    val hasIslamicMidnight = isIshaNow && nightWindow != null && nightWindow.islamicMidnightMillis > 0L
    val isPastIslamicMidnight = hasIslamicMidnight && nowMillis >= nightWindow!!.islamicMidnightMillis

    val targetMillis = if (hasIslamicMidnight && !isPastIslamicMidnight) {
        nightWindow!!.islamicMidnightMillis
    } else {
        nextNode?.timeMillis ?: currentNode.endTimeMillis.takeIf { it > nowMillis }
    }
    val remainingText = remember(nowMillis, targetMillis, hasIslamicMidnight, isPastIslamicMidnight) {
        if (isPastIslamicMidnight || targetMillis == null || targetMillis <= nowMillis) {
            null
        } else {
            formatRemainingText(targetMillis - nowMillis)
        }
    }

    val cardBg = if (isDark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val cardBorder = accent.copy(alpha = if (isDark) 0.42f else 0.34f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_journey_now_card"),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NOW",
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp,
                        color = accent
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentNode.title,
                        fontFamily = SerifHeaderFont,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText
                    )
                    if (currentNode.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = currentNode.subtitle,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            color = secondaryText
                        )
                    }
                    if (hasIslamicMidnight && isPastIslamicMidnight) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Isha can still be prayed if missed; do not delay without reason",
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Normal,
                            color = primaryText.copy(alpha = if (isDark) 0.90f else 0.88f)
                        )
                    } else if (remainingText != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = remainingText,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText
                        )
                        if (hasIslamicMidnight) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Preferred time ends ${nightWindow!!.islamicMidnightFormatted}",
                                fontFamily = SpaceGrotesk,
                                fontSize = 12.sp,
                                color = secondaryText
                            )
                        }
                    }
                }

                if (!currentNode.arabicTitle.isNullOrBlank()) {
                    Text(
                        text = currentNode.arabicTitle,
                        fontFamily = AmiriFont,
                        fontSize = 24.sp,
                        color = primaryText,
                        modifier = Modifier.padding(start = 12.dp, top = 8.dp)
                    )
                }
            }

            if (nextNode != null) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(
                    thickness = 0.75.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Next · ${nextNode.title}",
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = nextNode.timeFormatted,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryText,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LightPathTimelineItem(
    node: PrayerJourneyNode,
    index: Int,
    totalCount: Int,
    currentIndex: Int,
    lineFillProgress: Float,
    breatheAlphaProvider: () -> Float,
    breatheScaleProvider: () -> Float,
    isExpanded: Boolean,
    isDark: Boolean,
    isReducedMotion: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    missedColor: Color,
    onToggleExpand: () -> Unit,
    onSetStatus: (PrayerStatus) -> Unit,
    onOpenAdhkar: (AdhkarSession) -> Unit
) {
    val isFard = node.type == JourneyNodeType.FARD
    val isAdhkar = node.type == JourneyNodeType.ADHKAR
    // Aligned to each card's steady TopCenter header row so dots never jump during expand/collapse.
    val dotAnchorDp: Dp = when {
        isFard && node.isPassed -> 19.dp
        isFard -> 23.dp
        node.isPassed && !node.isActiveWindow -> 17.dp
        else -> 21.dp
    }
    val bottomGapDp: Dp = when {
        isFard && !node.isPassed -> 8.dp
        node.isPassed && !node.isActiveWindow -> 2.dp
        else -> 6.dp
    }
    val bgColor = MaterialTheme.colorScheme.background
    val density = LocalDensity.current

    // Fraction of lit segments around this node (animated from top down to currentIndex)
    val litBeforeFraction = when {
        index == 0 -> 0f
        currentIndex < 0 -> if (node.isPassed) 1f else 0f
        index <= currentIndex -> {
            val segStart = (index - 1).toFloat()
            (lineFillProgress * currentIndex - segStart).coerceIn(0f, 1f)
        }
        else -> 0f
    }
    val litAfterFraction = when {
        index >= totalCount - 1 -> 0f
        currentIndex < 0 -> if (node.isPassed) 1f else 0f
        index < currentIndex -> {
            val segStart = index.toFloat()
            (lineFillProgress * currentIndex - segStart).coerceIn(0f, 1f)
        }
        else -> 0f
    }
    val isDotReached = currentIndex < 0 || index < currentIndex ||
        (index == currentIndex && lineFillProgress >= 0.92f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Vertical light path gutter (non-interactive; never blocks taps)
        Canvas(
            modifier = Modifier
                .width(28.dp)
                .fillMaxHeight()
        ) {
            val centerX = size.width / 2f
            val dotY = with(density) { dotAnchorDp.toPx() }.coerceIn(0f, size.height)
            val trackColor = secondaryText.copy(alpha = if (isDark) 0.24f else 0.20f)
            val trackWidth = with(density) { 1.75.dp.toPx() }
            val litWidth = with(density) { 2.5.dp.toPx() }

            // Unlit base track
            if (index > 0) {
                drawLine(
                    color = trackColor,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, dotY),
                    strokeWidth = trackWidth,
                    cap = StrokeCap.Round
                )
            }
            if (index < totalCount - 1) {
                drawLine(
                    color = trackColor,
                    start = Offset(centerX, dotY),
                    end = Offset(centerX, size.height),
                    strokeWidth = trackWidth,
                    cap = StrokeCap.Round
                )
            }

            // Lit passed track animated from top to current
            if (index > 0 && litBeforeFraction > 0f) {
                drawLine(
                    color = accent,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, dotY * litBeforeFraction),
                    strokeWidth = litWidth,
                    cap = StrokeCap.Round
                )
            }
            if (index < totalCount - 1 && litAfterFraction > 0f) {
                drawLine(
                    color = accent,
                    start = Offset(centerX, dotY),
                    end = Offset(centerX, dotY + (size.height - dotY) * litAfterFraction),
                    strokeWidth = litWidth,
                    cap = StrokeCap.Round
                )
            }

            // Node point
            val dotCenter = Offset(centerX, dotY)
            when {
                node.isCurrentNow -> {
                    val haloRadius = with(density) { 11.dp.toPx() } * breatheScaleProvider()
                    drawCircle(
                        color = accent.copy(alpha = breatheAlphaProvider()),
                        radius = haloRadius,
                        center = dotCenter
                    )
                    drawCircle(
                        color = bgColor,
                        radius = with(density) { 6.5.dp.toPx() },
                        center = dotCenter
                    )
                    drawCircle(
                        color = accent,
                        radius = with(density) { 4.75.dp.toPx() },
                        center = dotCenter
                    )
                }
                node.isCompleted -> {
                    drawCircle(
                        color = accent,
                        radius = with(density) { 5.dp.toPx() },
                        center = dotCenter
                    )
                }
                node.isMissed -> {
                    drawCircle(
                        color = bgColor,
                        radius = with(density) { 5.dp.toPx() },
                        center = dotCenter
                    )
                    drawCircle(
                        color = missedColor,
                        radius = with(density) { 5.dp.toPx() },
                        center = dotCenter,
                        style = Stroke(width = with(density) { 1.75.dp.toPx() })
                    )
                }
                node.isActiveWindow -> {
                    drawCircle(
                        color = bgColor,
                        radius = with(density) { 5.dp.toPx() },
                        center = dotCenter
                    )
                    drawCircle(
                        color = accent,
                        radius = with(density) { 3.5.dp.toPx() },
                        center = dotCenter
                    )
                }
                node.isPassed && isDotReached -> {
                    drawCircle(
                        color = accent.copy(alpha = 0.85f),
                        radius = with(density) { 3.5.dp.toPx() },
                        center = dotCenter
                    )
                }
                else -> {
                    drawCircle(
                        color = bgColor,
                        radius = with(density) { 4.dp.toPx() },
                        center = dotCenter
                    )
                    drawCircle(
                        color = secondaryText.copy(alpha = 0.50f),
                        radius = with(density) { 4.dp.toPx() },
                        center = dotCenter,
                        style = Stroke(width = with(density) { 1.4.dp.toPx() })
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = bottomGapDp)
        ) {
            when {
                isFard -> FardJourneyCard(
                    node = node,
                    isExpanded = isExpanded,
                    isDark = isDark,
                    isReducedMotion = isReducedMotion,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    missedColor = missedColor,
                    onToggleExpand = onToggleExpand,
                    onSetStatus = onSetStatus
                )
                isAdhkar -> AdhkarJourneyRow(
                    node = node,
                    isDark = isDark,
                    isReducedMotion = isReducedMotion,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    onClick = {
                        val session = node.adhkarSession
                        if (session != null) onOpenAdhkar(session)
                    }
                )
                else -> NaflJourneyRow(
                    node = node,
                    isExpanded = isExpanded,
                    isDark = isDark,
                    isReducedMotion = isReducedMotion,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    accent = accent,
                    onToggleExpand = onToggleExpand
                )
            }
        }
    }
}

@Composable
private fun FardJourneyCard(
    node: PrayerJourneyNode,
    isExpanded: Boolean,
    isDark: Boolean,
    isReducedMotion: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    missedColor: Color,
    onToggleExpand: () -> Unit,
    onSetStatus: (PrayerStatus) -> Unit
) {
    val animSpecColor = tween<Color>(durationMillis = CARD_COLOR_DURATION_MS, easing = ExpandEasing)
    val animSpecDp = tween<Dp>(durationMillis = CARD_COLOR_DURATION_MS, easing = ExpandEasing)
    val isPassedCard = node.isPassed

    // Keep geometry constant across expand/collapse so header, border, and timeline dots move smoothly together.
    val verticalPad = if (isPassedCard) 8.dp else 11.dp
    val cornerRadius = if (isPassedCard) 14.dp else 16.dp
    val cardShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val targetBg = when {
        node.isCurrentNow -> if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.98f)
        isPassedCard && !isExpanded -> Color.Transparent
        isPassedCard -> if (isDark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.88f)
        else -> if (isDark) Color.White.copy(alpha = 0.045f) else Color.White.copy(alpha = 0.88f)
    }
    val targetBorderWidth = when {
        node.isCurrentNow -> 1.25.dp
        isPassedCard && !isExpanded -> 0.5.dp
        else -> 1.dp
    }
    val targetBorderColor = when {
        node.isCurrentNow -> accent.copy(alpha = if (isDark) 0.72f else 0.58f)
        isExpanded -> accent.copy(alpha = if (isDark) 0.45f else 0.38f)
        isPassedCard -> if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.15f)
        else -> if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
    }
    val targetTitleColor = if (isPassedCard && !isExpanded) {
        primaryText.copy(alpha = if (isDark) 0.86f else 0.84f)
    } else {
        primaryText
    }
    val targetArabicColor = if (isPassedCard && !isExpanded) {
        primaryText.copy(alpha = if (isDark) 0.84f else 0.82f)
    } else {
        primaryText
    }

    val cardBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "fard_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "fard_border"
    )
    val cardBorderWidth by animateDpAsState(
        targetValue = targetBorderWidth,
        animationSpec = if (isReducedMotion) snap() else animSpecDp,
        label = "fard_bw"
    )
    val titleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "fard_title"
    )
    val arabicColor by animateColorAsState(
        targetValue = targetArabicColor,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "fard_arabic"
    )

    val statusDescription = when {
        node.isCompleted -> "Prayed"
        node.isMissed -> "Missed"
        node.isFuture -> "Not yet available"
        else -> "Not marked"
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.98f else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "fard_press_scale"
    )
    val haptic = LocalHapticFeedback.current
    val rippleColor = accent.copy(alpha = if (isDark) 0.14f else 0.10f)

    // Outer 48dp touch area has no indication (no rectangular flash); ripple renders clipped inside cardShape.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onToggleExpand
            )
            .semantics {
                contentDescription = "${node.title}, ${node.timeFormatted}, $statusDescription"
            }
            .testTag("journey_node_${node.id}"),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(cardShape),
            shape = cardShape,
            color = cardBg,
            border = BorderStroke(cardBorderWidth, cardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .indication(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = rippleColor)
                    )
                    .padding(horizontal = 14.dp, vertical = verticalPad)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: name and Arabic side by side
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = node.title,
                                fontFamily = SpaceGrotesk,
                                fontSize = if (isPassedCard) 15.sp else 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!node.arabicTitle.isNullOrBlank()) {
                                Text(
                                    text = node.arabicTitle,
                                    fontFamily = AmiriFont,
                                    fontSize = if (isPassedCard) 15.sp else 17.sp,
                                    color = arabicColor,
                                    maxLines = 1
                                )
                            }
                        }
                        if (node.subtitle.isNotBlank()) {
                            Text(
                                text = node.subtitle,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                color = secondaryText
                            )
                        }
                    }

                    // Right: time + status circle (empty / check / cross; faded & non-tappable for future)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(start = 10.dp)
                    ) {
                        Text(
                            text = node.timeFormatted,
                            fontFamily = SpaceGrotesk,
                            fontSize = if (isPassedCard) 12.5.sp else 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = titleColor,
                            maxLines = 1
                        )
                        PrayerStatusCircle(
                            isCompleted = node.isCompleted,
                            isMissed = node.isMissed,
                            isFuture = node.isFuture,
                            isCompact = isPassedCard,
                            isDark = isDark,
                            isReducedMotion = isReducedMotion,
                            accent = accent,
                            missedColor = missedColor,
                            secondaryText = secondaryText
                        )
                    }
                }

                // Details open immediately with a fast fade-in alongside the expand curve.
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = if (isReducedMotion) {
                        EnterTransition.None
                    } else {
                        expandVertically(
                            animationSpec = tween(280, easing = ExpandEasing),
                            expandFrom = Alignment.Top
                        ) + fadeIn(tween(160))
                    },
                    exit = if (isReducedMotion) {
                        ExitTransition.None
                    } else {
                        shrinkVertically(
                            animationSpec = tween(220, easing = ExpandEasing),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(tween(120))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    if (node.windowFormatted.isNotBlank()) {
                        Text(
                            text = "Window: ${node.windowFormatted}",
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    if (node.virtue.isNotBlank()) {
                        Text(
                            text = node.virtue,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = primaryText
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    if (node.isFuture) {
                        Text(
                            text = "Available at ${node.timeFormatted}",
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            color = secondaryText,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        val onAccent = if (isDark) Color(0xFF141416) else Color.White
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrayerActionButton(
                                label = "Prayed",
                                selected = node.isCompleted,
                                selectedBg = accent,
                                selectedFg = onAccent,
                                unselectedBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                unselectedFg = primaryText,
                                borderColor = if (node.isCompleted) accent else secondaryText.copy(alpha = 0.25f),
                                onClick = {
                                    if (!node.isCompleted) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSetStatus(PrayerStatus.PRAYED)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("journey_mark_prayed_${node.id}")
                            )
                            PrayerActionButton(
                                label = "Missed",
                                selected = node.isMissed,
                                selectedBg = missedColor.copy(alpha = if (isDark) 0.24f else 0.14f),
                                selectedFg = missedColor,
                                unselectedBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f),
                                unselectedFg = primaryText,
                                borderColor = if (node.isMissed) missedColor else secondaryText.copy(alpha = 0.25f),
                                onClick = { onSetStatus(PrayerStatus.MISSED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("journey_mark_missed_${node.id}")
                            )
                            PrayerActionButton(
                                label = "Reset",
                                selected = false,
                                selectedBg = Color.Transparent,
                                selectedFg = secondaryText,
                                unselectedBg = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.03f),
                                unselectedFg = secondaryText,
                                borderColor = secondaryText.copy(alpha = 0.22f),
                                onClick = { onSetStatus(PrayerStatus.NEEDS_INPUT) },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("journey_mark_reset_${node.id}")
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PrayerStatusCircle(
    isCompleted: Boolean,
    isMissed: Boolean,
    isFuture: Boolean,
    isCompact: Boolean,
    isDark: Boolean,
    isReducedMotion: Boolean,
    accent: Color,
    missedColor: Color,
    secondaryText: Color
) {
    val circleSize = if (isCompact) 20.dp else 22.dp
    val iconSize = if (isCompact) 12.dp else 13.dp
    val onAccent = if (isDark) Color(0xFF141416) else Color.White

    var wasCompleted by remember { mutableStateOf(isCompleted) }
    val checkProgress = remember { Animatable(if (isCompleted) 1f else 0f) }
    val fullPath = remember { Path() }
    val segmentPath = remember { Path() }
    val pathMeasure = remember { PathMeasure() }

    LaunchedEffect(isCompleted, isReducedMotion) {
        if (isCompleted && !wasCompleted) {
            if (isReducedMotion) {
                checkProgress.snapTo(1f)
            } else {
                checkProgress.snapTo(0f)
                checkProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = ExpandEasing)
                )
            }
        } else if (isCompleted) {
            checkProgress.snapTo(1f)
        } else {
            checkProgress.snapTo(0f)
        }
        wasCompleted = isCompleted
    }

    when {
        isCompleted -> {
            Surface(
                modifier = Modifier.size(circleSize),
                shape = CircleShape,
                color = accent,
                border = BorderStroke(1.dp, accent)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(iconSize)) {
                        val w = size.width
                        val h = size.height
                        fullPath.reset()
                        fullPath.moveTo(w * 0.16f, h * 0.52f)
                        fullPath.lineTo(w * 0.40f, h * 0.76f)
                        fullPath.lineTo(w * 0.84f, h * 0.26f)
                        pathMeasure.setPath(fullPath, false)
                        segmentPath.reset()
                        pathMeasure.getSegment(0f, pathMeasure.length * checkProgress.value, segmentPath, true)
                        drawPath(
                            path = segmentPath,
                            color = onAccent,
                            style = Stroke(
                                width = w * 0.16f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }
        isMissed -> {
            Surface(
                modifier = Modifier.size(circleSize),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.3.dp, missedColor)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = missedColor,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
        else -> {
            val borderAlpha = when {
                isFuture -> if (isDark) 0.24f else 0.22f
                else -> if (isDark) 0.56f else 0.50f
            }
            Surface(
                modifier = Modifier
                    .size(circleSize)
                    .then(
                        if (isFuture) {
                            Modifier.semantics { contentDescription = "Not yet available" }
                        } else {
                            Modifier
                        }
                    ),
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, secondaryText.copy(alpha = borderAlpha))
            ) {}
        }
    }
}

@Composable
private fun PrayerActionButton(
    label: String,
    selected: Boolean,
    selectedBg: Color,
    selectedFg: Color,
    unselectedBg: Color,
    unselectedFg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val buttonShape = RoundedCornerShape(12.dp)
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = buttonShape,
        color = if (selected) selectedBg else unselectedBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) selectedFg else unselectedFg,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NaflJourneyRow(
    node: PrayerJourneyNode,
    isExpanded: Boolean,
    isDark: Boolean,
    isReducedMotion: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    onToggleExpand: () -> Unit
) {
    val animSpecColor = tween<Color>(durationMillis = CARD_COLOR_DURATION_MS, easing = ExpandEasing)
    val animSpecDp = tween<Dp>(durationMillis = CARD_COLOR_DURATION_MS, easing = ExpandEasing)
    val isPassedRow = node.isPassed && !node.isActiveWindow
    val verticalPad = if (isPassedRow) 7.dp else 10.dp
    val cornerRadius = if (isPassedRow) 12.dp else 14.dp
    val rowShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    val targetBg = when {
        node.isCurrentNow -> if (isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.96f)
        isPassedRow && !isExpanded -> Color.Transparent
        else -> if (isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.78f)
    }
    val targetBorderWidth = when {
        node.isCurrentNow -> 1.15.dp
        isPassedRow && !isExpanded -> 0.5.dp
        else -> 1.dp
    }
    val targetBorderColor = when {
        node.isCurrentNow -> accent.copy(alpha = if (isDark) 0.65f else 0.50f)
        isExpanded -> accent.copy(alpha = 0.38f)
        isPassedRow -> if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.13f)
        else -> if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)
    }
    val targetTitleColor = if (isPassedRow && !isExpanded) {
        primaryText.copy(alpha = if (isDark) 0.86f else 0.84f)
    } else {
        primaryText
    }

    val rowBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "nafl_bg"
    )
    val rowBorder by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "nafl_border"
    )
    val rowBorderWidth by animateDpAsState(
        targetValue = targetBorderWidth,
        animationSpec = if (isReducedMotion) snap() else animSpecDp,
        label = "nafl_bw"
    )
    val titleColor by animateColorAsState(
        targetValue = targetTitleColor,
        animationSpec = if (isReducedMotion) snap() else animSpecColor,
        label = "nafl_title"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(durationMillis = 280, easing = ExpandEasing)
        },
        label = "nafl_chevron_rotation"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.98f else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "nafl_press_scale"
    )
    val rippleColor = accent.copy(alpha = if (isDark) 0.14f else 0.10f)

    // Outer 48dp touch area has no indication; ripple renders clipped strictly inside rowShape.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onToggleExpand
            )
            .testTag("journey_node_${node.id}"),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(rowShape),
            shape = rowShape,
            color = rowBg,
            border = BorderStroke(rowBorderWidth, rowBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .indication(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = rippleColor)
                    )
                    .padding(horizontal = 13.dp, vertical = verticalPad)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = node.title,
                            fontFamily = SpaceGrotesk,
                            fontSize = if (isPassedRow) 13.sp else 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = secondaryText,
                            modifier = Modifier
                                .size(if (isPassedRow) 15.dp else 16.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!node.arabicTitle.isNullOrBlank()) {
                            Text(
                                text = node.arabicTitle,
                                fontFamily = AmiriFont,
                                fontSize = if (isPassedRow) 13.5.sp else 15.sp,
                                color = titleColor
                            )
                        }
                        Text(
                            text = node.timeFormatted,
                            fontFamily = SpaceGrotesk,
                            fontSize = if (isPassedRow) 12.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = titleColor
                        )
                    }
                }

                // Details open immediately with a fast fade-in alongside the expand curve.
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = if (isReducedMotion) {
                        EnterTransition.None
                    } else {
                        expandVertically(
                            animationSpec = tween(280, easing = ExpandEasing),
                            expandFrom = Alignment.Top
                        ) + fadeIn(tween(160))
                    },
                    exit = if (isReducedMotion) {
                        ExitTransition.None
                    } else {
                        shrinkVertically(
                            animationSpec = tween(220, easing = ExpandEasing),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(tween(120))
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                    HorizontalDivider(
                        thickness = 0.75.dp,
                        color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (node.windowFormatted.isNotBlank()) {
                        Text(
                            text = "Window: ${node.windowFormatted}",
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    if (node.virtue.isNotBlank()) {
                        Text(
                            text = node.virtue,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = primaryText
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun AdhkarJourneyRow(
    node: PrayerJourneyNode,
    isDark: Boolean,
    isReducedMotion: Boolean,
    primaryText: Color,
    secondaryText: Color,
    accent: Color,
    onClick: () -> Unit
) {
    val isActiveOrNow = node.isCurrentNow || node.isActiveWindow
    val isPassedCompact = node.isPassed && !isActiveOrNow
    val rowBg = when {
        isActiveOrNow -> if (isDark) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.92f)
        isPassedCompact -> Color.Transparent
        else -> if (isDark) Color.White.copy(alpha = 0.035f) else Color.White.copy(alpha = 0.78f)
    }
    val rowBorderWidth = when {
        isPassedCompact -> 0.5.dp
        else -> 1.dp
    }
    val rowBorder = when {
        isActiveOrNow -> accent.copy(alpha = if (isDark) 0.45f else 0.36f)
        isPassedCompact -> if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.13f)
        else -> if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f)
    }
    val titleColor = if (isPassedCompact) primaryText.copy(alpha = if (isDark) 0.86f else 0.84f) else primaryText
    val cornerRadius = if (isPassedCompact) 12.dp else 14.dp

    val rowShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && !isReducedMotion) 0.98f else 1f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "adhkar_press_scale"
    )
    val rippleColor = accent.copy(alpha = if (isDark) 0.14f else 0.10f)

    // Outer 48dp touch area has no indication; ripple renders clipped strictly inside rowShape.
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .semantics {
                contentDescription = "Open ${node.title} reader"
            }
            .testTag("journey_node_${node.id}"),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(rowShape),
            shape = rowShape,
            color = rowBg,
            border = BorderStroke(rowBorderWidth, rowBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .indication(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true, color = rippleColor)
                    )
                    .padding(horizontal = 13.dp, vertical = if (isPassedCompact) 7.dp else 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = node.title,
                    fontFamily = SpaceGrotesk,
                    fontSize = if (isPassedCompact) 13.sp else 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!node.arabicTitle.isNullOrBlank()) {
                        Text(
                            text = node.arabicTitle,
                            fontFamily = AmiriFont,
                            fontSize = if (isPassedCompact) 13.5.sp else 15.sp,
                            color = titleColor
                        )
                    }
                    Text(
                        text = node.timeFormatted,
                        fontFamily = SpaceGrotesk,
                        fontSize = if (isPassedCompact) 12.sp else 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = titleColor
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = secondaryText,
                        modifier = Modifier.size(if (isPassedCompact) 16.dp else 18.dp)
                    )
                }
            }
        }
    }
}