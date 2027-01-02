package com.example.ui.screens

import com.example.ui.components.HeroPrayerReminderPill
import com.example.ui.components.PrayerCardMenuState
import com.example.ui.components.prayerCardDarkEdge
import com.example.ui.components.PrayerStatusMorphMenuOverlay
import com.example.ui.components.QuickActionGrooveDefaults
import com.example.ui.components.REMINDER_CONFIRM_DURATION_MS
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.TopProgressiveBackdropBlurDefaults
import com.example.ui.components.TopProgressiveBlurContainer
import com.example.ui.components.evaluateCurrentPrayerReminder
import com.example.ui.components.fiveLightPopupGlass
import com.example.ui.components.formatPrayerReminderConfirmation
import com.example.ui.components.formatPrayerReminderPrompt
import com.example.ui.components.neumorphicCircularDialWell
import com.example.ui.components.neumorphicGrooveOverlay
import com.example.ui.components.neumorphicRaisedSurface
import com.example.ui.components.rememberPredictiveBackState
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticAccentForeground
import com.example.ui.theme.semanticSuccess
import com.example.ui.theme.semanticError
import com.example.ui.theme.semanticSurface
import com.example.ui.theme.semanticSurfaceElevated
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticBackground
import com.example.ui.theme.semanticWarning
import com.example.ui.theme.rememberNaturalFlingBehavior


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.Surface
import com.example.data.util.DailyContentProvider
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.Animatable
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarDuration
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.example.ui.theme.*
import com.example.ui.theme.PillInactiveBorder
import com.example.ui.theme.SurfaceLight
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import com.example.data.model.NaflPreferences
import com.example.data.model.NaflPrayerItem
import com.example.data.model.NaflType
import com.example.data.model.RightNowActionType
import com.example.data.model.RightNowItem
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SerifHeaderFont
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.PrayerLogEntity
import com.example.data.model.CityLocation
import com.example.data.model.HijriDate
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.util.HijriCalc
import com.example.ui.components.NavItem
import com.example.ui.components.PageHeader
import com.example.ui.theme.InstrumentSerifItalic
import com.example.ui.theme.PillActiveBg
import com.example.ui.theme.PillActiveText
import com.example.ui.theme.PillInactiveBg
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.getPrayerGradient
import com.example.ui.theme.getSeasonalPrayerGradientColors
import com.example.ui.theme.getPrayerDisplayName
import com.example.ui.theme.getPrayerArabicName
import com.example.ui.theme.getPrayerPoeticSubtext
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.scale
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.ArabicText
import kotlinx.coroutines.launch

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay

@Composable
fun StaggeredCardEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier) {
        content()
    }
}

data class FilterPillItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val navItem: NavItem?
)

@Composable
fun HomeFilterPillRow(
    selectedId: String = "today",
    onSelectFilter: (FilterPillItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            FilterPillItem("today", "Today", Icons.Outlined.WbSunny, null),
            FilterPillItem("qibla", "Qibla", Icons.Outlined.Explore, NavItem.QIBLA),
            FilterPillItem("quran", "Quran", Icons.Outlined.AutoStories, NavItem.QURAN),
            FilterPillItem("tasbeeh", "Tasbeeh", Icons.Outlined.RadioButtonUnchecked, NavItem.TASBEEH)
        )
    }

    val selectedIndex = items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)

    val trackBg = Color.semanticControl
    val activePillBg = Color.semanticPrimaryAccent
    val activeContentColor = Color.semanticAccentForeground
    val inactiveContentColor = Color.semanticSecondaryText

    val context = LocalContext.current
    val isReducedMotion = remember(context) {
        try {
            android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE, 1f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }

    val startSpec = if (isReducedMotion) snap() else spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    val endSpec = if (isReducedMotion) snap() else spring<Float>(
        dampingRatio = 0.55f,
        stiffness = Spring.StiffnessLow
    )

    val animatedStartIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = startSpec,
        label = "filterStart"
    )

    val animatedEndIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = endSpec,
        label = "filterEnd"
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(CircleShape)
            .background(trackBg)
            .border(1.dp, Color.semanticBorder, CircleShape)
            .padding(4.dp)
            .testTag("home_filter_pill_row")
    ) {
        val totalWidth = maxWidth
        val segmentWidth = totalWidth / items.size.toFloat()

        val startVal = minOf(animatedStartIndex, animatedEndIndex)
        val endVal = maxOf(animatedStartIndex, animatedEndIndex)

        val leftPos = (startVal * segmentWidth.value).dp
        val rightPos = ((endVal + 1f) * segmentWidth.value).dp
        val indicatorWidth = (rightPos - leftPos).coerceAtLeast(segmentWidth)

        Box(
            modifier = Modifier
                .offset(x = leftPos)
                .width(indicatorWidth)
                .height(40.dp)
                .clip(CircleShape)
                .background(activePillBg)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val isSelected = item.id == selectedId

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(CircleShape)
                        .clickable { onSelectFilter(item) }
                        .testTag("filter_pill_${item.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = if (isSelected) activeContentColor else inactiveContentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = item.label,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) activeContentColor else inactiveContentColor,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Refined Home Header Date Presentation
 * Location (small muted) -> Gregorian Date (small/medium primary with midnight transition)
 * -> Hijri Date (small secondary with maghrib transition and subtle "After Maghrib" indicator)
 */
@Composable
fun HomeHeaderDateSection(
    locationName: String,
    islamicDateState: com.example.data.model.IslamicDateState,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isReducedMotion = remember(context) {
        try {
            val durationScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            val transitionScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1f
            )
            durationScale == 0f || transitionScale == 0f
        } catch (_: Throwable) {
            false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_header_date_section"),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // 1. Location: small muted text
        if (locationName.isNotBlank()) {
            Text(
                text = locationName,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("header_location_text")
            )
        }

        // 2. Gregorian Date: small/medium primary or slightly emphasized text with Midnight transition
        val gregorianText = islamicDateState.gregorianDateFormatted.ifEmpty { "Today" }
        val headerSlidePx = with(androidx.compose.ui.platform.LocalDensity.current) { 8.dp.roundToPx() }
        AnimatedContent(
            targetState = gregorianText,
            transitionSpec = {
                if (isReducedMotion) {
                    fadeIn(tween(durationMillis = 100)) togetherWith fadeOut(tween(durationMillis = 100))
                } else {
                    (fadeIn(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) +
                            slideInVertically(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) { headerSlidePx })
                        .togetherWith(
                            fadeOut(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) { -headerSlidePx }
                        )
                }
            },
            label = "gregorian_date_transition"
        ) { targetGregorian ->
            Text(
                text = targetGregorian,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("gregorian_date_text")
            )
        }

        // 3. Hijri Date: small muted/secondary text with subtle "After Maghrib" indicator
        val hijriFormatted = if (islamicDateState.hijriDateFormatted.isNotEmpty()) {
            islamicDateState.hijriDateFormatted
        } else {
            HijriCalc.formatHijriString(islamicDateState.hijriDate)
        }
        val isAfterMaghrib = islamicDateState.isAfterMaghrib

        AnimatedContent(
            targetState = Pair(hijriFormatted, isAfterMaghrib),
            transitionSpec = {
                if (isReducedMotion) {
                    fadeIn(tween(durationMillis = 100)) togetherWith fadeOut(tween(durationMillis = 100))
                } else {
                    (fadeIn(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) +
                            slideInVertically(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) { headerSlidePx })
                        .togetherWith(
                            fadeOut(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) +
                                    slideOutVertically(animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)) { -headerSlidePx }
                        )
                }
            },
            label = "hijri_date_transition"
        ) { (hijriText, afterMaghrib) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = hijriText,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("hijri_date_text")
                )

                if (afterMaghrib) {
                    Text(
                        text = "·",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = "After Maghrib",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("after_maghrib_indicator")
                    )
                }
            }
        }
    }
}

@Composable
fun HomeScreen(
    nextPrayer: PrayerItem?,
    prayerTimes: List<PrayerItem>,
    allPrayerLogs: List<PrayerLogEntity> = emptyList(),
    qadaCounts: Map<PrayerName, Int> = emptyMap(),
    qadaEverAdded: Map<PrayerName, Boolean> = emptyMap(),
    onUpdateQadaCount: (PrayerName, Int) -> Unit = { _, _ -> },
    onMakeUpQadaPrayer: (PrayerName) -> Unit = {},
    countdownFormatted: androidx.compose.runtime.State<String>,
    remainingMillis: androidx.compose.runtime.State<Long> = remember(nextPrayer?.timeMillis, countdownFormatted) {
        androidx.compose.runtime.derivedStateOf {
            countdownFormatted.value
            val next = nextPrayer ?: return@derivedStateOf 0L
            (next.timeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        }
    },
    selectedCity: CityLocation,
    hijriDate: HijriDate,
    islamicDateState: com.example.data.model.IslamicDateState = com.example.data.model.IslamicDateState(),
    todayLog: PrayerLogEntity?,
    naflPreferences: NaflPreferences = NaflPreferences(),
    naflPrayerItems: List<NaflPrayerItem> = emptyList(),
    rightNowItem: RightNowItem? = null,
    contextState: com.example.data.model.FiveLightContextState = com.example.data.model.FiveLightContextState(),
    lastReadPosition: com.example.data.model.QuranLastRead? = null,
    recentlyReadList: List<com.example.data.model.QuranLastRead> = emptyList(),
    prayerJourneyNodes: List<com.example.data.model.PrayerJourneyNode> = emptyList(),
    dailyReflection: com.example.data.model.DailyReflectionItem? = null,
    selectedTranslation: com.example.data.model.QuranTranslation = com.example.data.model.QuranTranslation.ENGLISH,
    homeFeaturesPreferences: com.example.data.model.HomeFeaturesPreferences = com.example.data.model.HomeFeaturesPreferences(),
    showPrayerMode: PrayerItem? = null,
    isFriday: Boolean = false,
    todayDateString: String = "",
    prayerDayTimes: List<PrayerItem> = emptyList(),
    prayerDayDateString: String = "",
    isPrayerDayFriday: Boolean = isFriday,
    onClosePrayerMode: () -> Unit = {},
    onNavigateToQuranSurahVerse: (Int, Int) -> Unit = { _, _ -> },
    onSelectRecentQuranLocation: (Int, Int) -> Unit = { s, v -> onNavigateToQuranSurahVerse(s, v) },
    onTogglePrayer: (PrayerName) -> Unit,
    onSetPrayerStatus: (PrayerName, com.example.data.model.PrayerStatus) -> Unit = { _, _ -> },
    onSetPrayerStatusWithDate: (PrayerName, String, com.example.data.model.PrayerStatus) -> Unit = { _, _, _ -> },
    onSavePrayerNote: (PrayerName, String, String?) -> Unit = { _, _, _ -> },
    onAddPrayerToQada: (PrayerName, String) -> Unit = { _, _ -> },
    onQuickAccessNavigate: (NavItem) -> Unit,
    onOpenSettings: () -> Unit,
    isUpdateAvailable: Boolean = false,
    targetUpdateVersionCode: Long = -1L,
    installedVersionCode: Long = 0L,
    animatedPillAppearVersionCode: Long = -1L,
    isHomeOverlayBlockingHeader: Boolean = false,
    onOpenUpdatePopup: () -> Unit = {},
    onPillAppearAnimated: (Long) -> Unit = {},
    onPillRemovalFinished: () -> Unit = {},
    isActiveTab: Boolean = true,
    onOpenDailyPopup: ((DailyPopupContent) -> Unit)? = null,
    onOpenPrayerJourney: (() -> Unit)? = null,
    onOpenAdhkarSession: (com.example.data.model.AdhkarSession) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val quickChipsListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }
    val coroutineScope = rememberCoroutineScope()
    val todayStr = todayDateString.ifEmpty { todayLog?.date ?: remember(hijriDate) { java.time.LocalDate.now().toString() } }
    val activePrayerDayStr = prayerDayDateString.ifEmpty { todayStr }
    val activePrayerDayTimes = prayerDayTimes.ifEmpty { prayerTimes }

    val context = LocalContext.current
    val isReducedMotion = remember(context) {
        try {
            val durationScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            val transitionScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1.0f
            )
            durationScale == 0f || transitionScale == 0f
        } catch (_: Exception) {
            false
        }
    }

    var showDuaModal by remember { mutableStateOf(false) }
    var showHadithModal by remember { mutableStateOf(false) }
    var showPrayerJourneySheet by remember { mutableStateOf(false) }
    var showPersonalLogSheet by remember { mutableStateOf(false) }
    var activeEvidenceNaflType by remember { mutableStateOf<NaflType?>(null) }
    var prayerCardMenuState by remember { mutableStateOf<PrayerCardMenuState?>(null) }
    val homeOverlayTopLeftRef = remember {
        object {
            var offset: Offset = Offset.Zero
        }
    }

    val homePredictiveState = rememberPredictiveBackState()
    val isHomeOverlayActive = showPrayerMode != null || showPrayerJourneySheet || showPersonalLogSheet || showDuaModal || showHadithModal || activeEvidenceNaflType != null || prayerCardMenuState != null

    RegisterPredictiveBackHandler(
        enabled = isActiveTab && isHomeOverlayActive,
        backState = homePredictiveState,
        onBack = {
            if (showPrayerMode != null) {
                onClosePrayerMode()
            } else if (showPrayerJourneySheet) {
                showPrayerJourneySheet = false
            } else if (showPersonalLogSheet) {
                showPersonalLogSheet = false
            } else if (showDuaModal) {
                showDuaModal = false
            } else if (showHadithModal) {
                showHadithModal = false
            } else if (activeEvidenceNaflType != null) {
                activeEvidenceNaflType = null
            } else if (prayerCardMenuState != null) {
                prayerCardMenuState = null
            }
        }
    )

    // Deduplicate Next Opportunity against active Right Now item
    val showNextOpportunity = remember(contextState.nextOpportunity, rightNowItem) {
        val nextOpp = contextState.nextOpportunity ?: return@remember null
        if (rightNowItem != null && (
            nextOpp.title.equals(rightNowItem.title, ignoreCase = true) ||
            (nextOpp.title.contains("Adhkar", ignoreCase = true) && rightNowItem.title.contains("Adhkar", ignoreCase = true)) ||
            (nextOpp.title.contains("Tahajjud", ignoreCase = true) && rightNowItem.title.contains("Tahajjud", ignoreCase = true))
        )) {
            null
        } else {
            nextOpp
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var currentSnackbarJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    val showUndoSnackbar: (String, () -> Unit) -> Unit = remember(snackbarHostState, coroutineScope) {
        { message, onUndo ->
            currentSnackbarJob?.cancel()
            currentSnackbarJob = coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = "Undo",
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    onUndo()
                }
            }
        }
    }

    val showMessageSnackbar: (String) -> Unit = remember(snackbarHostState, coroutineScope) {
        { message ->
            currentSnackbarJob?.cancel()
            currentSnackbarJob = coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    val homeFlingBehavior = rememberNaturalFlingBehavior()

    // Retain the last valid next prayer so transient nulls never fall back to Fajr and flicker the clock.
    var lastValidNextPrayer by remember { mutableStateOf<PrayerItem?>(null) }
    if (nextPrayer != null) {
        lastValidNextPrayer = nextPrayer
    }
    val stableNextPrayer = nextPrayer ?: lastValidNextPrayer
    val isHeroCardInViewport by remember(listState, isActiveTab) {
        androidx.compose.runtime.derivedStateOf {
            isActiveTab && listState.layoutInfo.visibleItemsInfo.any { it.key == "home_hero_card" }
        }
    }

    val homeHazeState = remember { HazeState() }
    val homeStatusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .onGloballyPositioned { coords ->
                homeOverlayTopLeftRef.offset = coords.positionInRoot()
            }
    ) {
        TopProgressiveBlurContainer(
            anchorHeight = homeStatusBarTop,
            transitionHeight = TopProgressiveBackdropBlurDefaults.HomeStatusBarTransitionHeight,
            maxBlurRadius = TopProgressiveBackdropBlurDefaults.HomeStatusBarMaxBlurRadius,
            backgroundColor = MaterialTheme.colorScheme.background,
            alphaProvider = {
                if (listState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    (listState.firstVisibleItemScrollOffset / 96f).coerceIn(0f, 1f)
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
        val isHomeBlurActive = showDuaModal || showHadithModal || prayerCardMenuState != null
        androidx.compose.foundation.lazy.LazyColumn(
            state = listState,
            flingBehavior = homeFlingBehavior,
            modifier = Modifier
                .fillMaxSize()
                .then(if (isHomeBlurActive) Modifier.haze(state = homeHazeState) else Modifier)
                .background(MaterialTheme.colorScheme.background),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        // 1. HEADER
        item(key = "home_header") {
            PageHeader(
                title = "FiveLight",
                bottomPadding = 0.dp,
                actions = {
                    val effectiveTargetCode = if (targetUpdateVersionCode > 0L) {
                        targetUpdateVersionCode
                    } else if (isUpdateAvailable && installedVersionCode > 0L) {
                        installedVersionCode + 1L
                    } else {
                        -1L
                    }
                    com.example.ui.components.MorphingUpdateSettingsButton(
                        targetVersionCode = effectiveTargetCode,
                        installedVersionCode = installedVersionCode,
                        animatedAppearVersionCode = animatedPillAppearVersionCode,
                        isHomeVisible = isActiveTab && !isHomeOverlayBlockingHeader,
                        onAppearAnimated = onPillAppearAnimated,
                        onRemovalFinished = onPillRemovalFinished,
                        onOpenUpdate = onOpenUpdatePopup,
                        onOpenSettings = onOpenSettings
                    )
                },
                subtitleContent = {
                    HomeHeaderDateSection(
                        locationName = selectedCity.fullDisplayName,
                        islamicDateState = islamicDateState
                    )
                }
            )
        }

        // 2. CONTEXTUAL CHIPS ROW (Recessed soft-depth groove)
        item(key = "home_quick_chips") {
            val quickChipItems = remember(onOpenPrayerJourney, onOpenDailyPopup) {
                listOf(
                    com.example.ui.components.QuickActionChipItem(
                        id = "prayer_journey",
                        label = "Prayer Journey",
                        icon = Icons.Filled.Explore,
                        onClick = {
                            if (onOpenPrayerJourney != null) {
                                onOpenPrayerJourney()
                            } else {
                                showPrayerJourneySheet = true
                            }
                        }
                    ),
                    com.example.ui.components.QuickActionChipItem(
                        id = "dua_of_the_day",
                        label = "Dua of the Day",
                        icon = Icons.Outlined.AutoAwesome,
                        onClick = {
                            val dua = DailyContentProvider.getDuaForDate()
                            if (onOpenDailyPopup != null) {
                                onOpenDailyPopup(DailyPopupContent.Dua(dua))
                            } else {
                                showDuaModal = true
                            }
                        }
                    ),
                    com.example.ui.components.QuickActionChipItem(
                        id = "hadith_of_the_day",
                        label = "Hadith of the Day",
                        icon = Icons.AutoMirrored.Outlined.MenuBook,
                        onClick = {
                            val hadith = DailyContentProvider.getHadithForDate()
                            if (onOpenDailyPopup != null) {
                                onOpenDailyPopup(DailyPopupContent.Hadith(hadith))
                            } else {
                                showHadithModal = true
                            }
                        }
                    )
                )
            }
            com.example.ui.components.QuickActionGrooveRow(
                items = quickChipItems,
                listState = quickChipsListState,
                isHomeVisible = isActiveTab && !isHomeOverlayBlockingHeader
            )
        }

        var cardIndex = 0

        // 3. TODAY'S FIVE PRAYERS 2-COLUMN GRID
        val dailyPrayersIdx = cardIndex++
        item(key = "home_daily_prayers_grid") {
            StaggeredCardEntrance(index = dailyPrayersIdx) {
                DailyPrayersSection(
                    prayerTimes = activePrayerDayTimes,
                    todayLog = todayLog,
                    todayStr = activePrayerDayStr,
                    isFriday = isPrayerDayFriday,
                    onTogglePrayer = onTogglePrayer,
                    onSetPrayerStatus = onSetPrayerStatus,
                    isReducedMotion = isReducedMotion,
                    onShowUndoSnackbar = showUndoSnackbar,
                    onShowMessageSnackbar = showMessageSnackbar,
                    onOpenCardMenu = { menuState -> prayerCardMenuState = menuState }
                )
            }
        }

        // 4. CURRENT / NEXT PRAYER HIGHLIGHT HERO CARD
        val heroPrayer = stableNextPrayer ?: prayerTimes.firstOrNull()

        if (heroPrayer != null) {
            val heroStatus = if (heroPrayer.timeMillis > System.currentTimeMillis()) {
                com.example.data.model.PrayerStatus.FUTURE
            } else {
                com.example.data.db.PrayerLogEntity.resolvePrayerStatus(
                    todayLog,
                    heroPrayer.name,
                    heroPrayer.timeMillis,
                    activePrayerDayStr,
                    activePrayerDayStr
                )
            }
            val currentIdx = cardIndex++

            item(key = "home_hero_card") {
                StaggeredCardEntrance(index = currentIdx) {
                    FeaturedPrayerHeroCard(
                        prayer = heroPrayer,
                        countdown = countdownFormatted,
                        remainingMillis = remainingMillis,
                        prayerIdentity = stableNextPrayer?.name,
                        isCardOnScreen = isHeroCardInViewport,
                        status = heroStatus,
                        onToggle = { onTogglePrayer(heroPrayer.name) },
                        onSetStatus = { s -> onSetPrayerStatus(heroPrayer.name, s) },
                        isFriday = isFriday,
                        prayerTimes = prayerTimes,
                        todayLog = todayLog,
                        selectedTranslation = selectedTranslation,
                        onSetPrayerStatusByName = onSetPrayerStatus,
                        onShowUndoSnackbar = showUndoSnackbar,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
            }
        }

        // 5. REORDERABLE HOME FEATURES & NAFL PRAYERS
        homeFeaturesPreferences.featureOrder.forEach { featureKey ->
            when (featureKey.uppercase()) {
                "CONTINUE_READING" -> {
                    if (homeFeaturesPreferences.continueReadingEnabled) {
                        val cIdx = cardIndex++
                        item(key = "feature_continue_quran") {
                            StaggeredCardEntrance(index = cIdx) {
                                com.example.ui.components.ContinueQuranSection(
                                    lastRead = lastReadPosition,
                                    recentlyReadList = recentlyReadList,
                                    onContinueClick = { surahNum, verseNum ->
                                        onNavigateToQuranSurahVerse(surahNum, verseNum)
                                    },
                                    onSelectRecentItem = { surahNum, verseNum ->
                                        onSelectRecentQuranLocation(surahNum, verseNum)
                                    },
                                    onStartReadingClick = {
                                        onQuickAccessNavigate(NavItem.QURAN)
                                    }
                                )
                            }
                        }
                    }
                }
                "NAFL_PRAYERS" -> {
                    if (naflPreferences.isAnyEnabled && naflPrayerItems.isNotEmpty()) {
                        val cIdx = cardIndex++
                        item(key = "feature_nafl_prayers") {
                            StaggeredCardEntrance(index = cIdx) {
                                NaflPrayersSection(
                                    naflPrayerItems = naflPrayerItems,
                                    onOpenEvidence = { type -> activeEvidenceNaflType = type }
                                )
                            }
                        }
                    }
                }
                "TONIGHT" -> {
                    if (contextState.tonight != null && contextState.tonight.isNightActive && homeFeaturesPreferences.tonightEnabled) {
                        val cIdx = cardIndex++
                        item(key = "feature_tonight") {
                            StaggeredCardEntrance(index = cIdx) {
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    com.example.ui.components.TonightCard(
                                        tonight = contextState.tonight
                                    )
                                }
                            }
                        }
                    }
                }
                "REFLECTION" -> {
                    if (homeFeaturesPreferences.reflectionEnabled) {
                        val cIdx = cardIndex++
                        item(key = "feature_reflection_of_day") {
                            StaggeredCardEntrance(index = cIdx) {
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    com.example.ui.components.ReflectionOfTheDayCard(
                                        reflection = dailyReflection,
                                        selectedTranslation = selectedTranslation,
                                        onReflectClick = { surahNum, verseNum ->
                                            onNavigateToQuranSurahVerse(surahNum, verseNum)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                "MOMENTS" -> {
                    if (contextState.moment != null && homeFeaturesPreferences.momentsEnabled) {
                        val cIdx = cardIndex++
                        item(key = "feature_moments") {
                            StaggeredCardEntrance(index = cIdx) {
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    com.example.ui.components.FiveLightMomentCard(
                                        moment = contextState.moment,
                                        onActionClick = {
                                            when (contextState.moment.actionType) {
                                                RightNowActionType.OPEN_QURAN -> onQuickAccessNavigate(NavItem.QURAN)
                                                RightNowActionType.OPEN_ADHKAR -> onQuickAccessNavigate(NavItem.TASBEEH)
                                                else -> onQuickAccessNavigate(NavItem.HOME)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                "WEEKLY_OVERVIEW" -> {
                    if (contextState.weeklyOverview != null && homeFeaturesPreferences.weeklyOverviewEnabled) {
                        val cIdx = cardIndex++
                        item(key = "feature_weekly_overview") {
                            StaggeredCardEntrance(index = cIdx) {
                                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                                    com.example.ui.components.WeeklyWorshipOverviewCard(
                                        overview = contextState.weeklyOverview,
                                        onPrayerCellClick = { prayerName, dateStr, currentStatus ->
                                            val nextStatus = when (currentStatus) {
                                                com.example.data.model.PrayerStatus.PRAYED -> com.example.data.model.PrayerStatus.NEEDS_INPUT
                                                com.example.data.model.PrayerStatus.MISSED -> com.example.data.model.PrayerStatus.PRAYED
                                                com.example.data.model.PrayerStatus.NEEDS_INPUT -> com.example.data.model.PrayerStatus.PRAYED
                                                com.example.data.model.PrayerStatus.FUTURE -> com.example.data.model.PrayerStatus.FUTURE
                                            }
                                            if (nextStatus != com.example.data.model.PrayerStatus.FUTURE) {
                                                onSetPrayerStatusWithDate(prayerName, dateStr, nextStatus)
                                            }
                                        },
                                        onOpenPersonalLog = { showPersonalLogSheet = true }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ISLAMIC CALENDAR EVENT MOMENT CARD
        if (contextState.calendarMoment != null) {
            val cIdx = cardIndex++
            item(key = "feature_calendar_moment") {
                StaggeredCardEntrance(index = cIdx) {
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        com.example.ui.components.CalendarEventMomentCard(
                            eventMoment = contextState.calendarMoment
                        )
                    }
                }
            }
        }

        item(key = "home_bottom_spacer") { Spacer(modifier = Modifier.height(140.dp)) }
    }

        }

    if (showPrayerJourneySheet) {
        val inferred24Hour = remember(prayerTimes) {
            prayerTimes.firstOrNull()?.timeFormatted?.let {
                !it.contains("AM", ignoreCase = true) && !it.contains("PM", ignoreCase = true)
            } ?: false
        }
        com.example.ui.components.PrayerJourneySheet(
            nodes = prayerJourneyNodes,
            fardPrayers = prayerTimes,
            is24Hour = inferred24Hour,
            onTogglePrayer = onTogglePrayer,
            onSetPrayerStatus = onSetPrayerStatus,
            onSetPrayerStatusWithDate = onSetPrayerStatusWithDate,
            todayPrayerLog = todayLog,
            todayDateString = activePrayerDayStr,
            onOpenAdhkarSession = { session ->
                showPrayerJourneySheet = false
                onOpenAdhkarSession(session)
            },
            onDismiss = { showPrayerJourneySheet = false }
        )
    }

    if (showPersonalLogSheet) {
        com.example.ui.components.PersonalLogSheet(
            overview = contextState.weeklyOverview,
            todayLog = todayLog,
            allPrayerLogs = allPrayerLogs,
            qadaCounts = qadaCounts,
            qadaEverAdded = qadaEverAdded,
            onUpdateQadaCount = onUpdateQadaCount,
            onMakeUpQadaPrayer = onMakeUpQadaPrayer,
            onSetPrayerStatus = { pName, dStr, pStatus ->
                onSetPrayerStatusWithDate(pName, dStr, pStatus)
            },
            onSavePrayerNote = onSavePrayerNote,
            onAddPrayerToQada = onAddPrayerToQada,
            onDismiss = { showPersonalLogSheet = false },
            prayerDayDateString = activePrayerDayStr
        )
    }

    if (showPrayerMode != null) {
        com.example.ui.components.PrayerModeModal(
            prayer = showPrayerMode,
            onDismiss = onClosePrayerMode,
            onQiblaClick = { onQuickAccessNavigate(NavItem.QIBLA) }
        )
    }

    if (activeEvidenceNaflType != null) {
        NaflEvidenceModalBottomSheet(
            naflType = activeEvidenceNaflType!!,
            onDismiss = { activeEvidenceNaflType = null }
        )
    }

    val todayDua = remember(todayStr) { DailyContentProvider.getDuaForDate() }
    val todayHadith = remember(todayStr) { DailyContentProvider.getHadithForDate() }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
    )

    // Local fallback when HomeScreen is rendered standalone without MainActivity's root overlay host.
    if (showDuaModal) {
        DailyPopupOverlay(
            popup = DailyPopupContent.Dua(todayDua),
            hazeState = homeHazeState,
            isDark = isDark,
            onDismiss = { showDuaModal = false }
        )
    }

    if (showHadithModal) {
        DailyPopupOverlay(
            popup = DailyPopupContent.Hadith(todayHadith),
            hazeState = homeHazeState,
            isDark = isDark,
            onDismiss = { showHadithModal = false }
        )
    }

    PrayerStatusMorphMenuOverlay(
        menuState = prayerCardMenuState,
        overlayTopLeftInRoot = { homeOverlayTopLeftRef.offset },
        hazeState = homeHazeState,
        isDark = isAppInDarkTheme(),
        isReducedMotion = isReducedMotion,
        onDismiss = { prayerCardMenuState = null }
    )
    }
}

sealed class DailyPopupContent {
    data class Dua(val dua: com.example.data.util.DailyDua) : DailyPopupContent()
    data class Hadith(val hadith: com.example.data.util.DailyHadith) : DailyPopupContent()
}

@Composable
fun DailyPopupOverlay(
    popup: DailyPopupContent,
    hazeState: HazeState,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f)
    val closeIconTint = Color.semanticPrimaryText.copy(alpha = 0.88f)
    val secondaryTextColor = Color.semanticPrimaryText.copy(alpha = 0.95f)
    val referenceColor = Color.semanticPrimaryText

    FrostedGlassPopupOverlay(
        hazeState = hazeState,
        isDark = isDark,
        onDismiss = onDismiss
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (popup) {
                            is DailyPopupContent.Dua -> Icons.Outlined.AutoAwesome
                            is DailyPopupContent.Hadith -> Icons.AutoMirrored.Outlined.MenuBook
                        },
                        contentDescription = null,
                        tint = Color.semanticPrimaryText,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (popup) {
                            is DailyPopupContent.Dua -> "Dua of the Day"
                            is DailyPopupContent.Hadith -> "Hadith of the Day"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.semanticPrimaryText
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = closeIconTint
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (popup) {
                is DailyPopupContent.Dua -> {
                    ArabicText(
                        text = popup.dua.arabic,
                        fontSize = 25.sp,
                        textAlign = TextAlign.Center,
                        color = Color.semanticPrimaryText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = popup.dua.transliteration,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = secondaryTextColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = popup.dua.translation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.semanticPrimaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = popup.dua.reference,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = referenceColor,
                        textAlign = TextAlign.Center
                    )
                }

                is DailyPopupContent.Hadith -> {
                    ArabicText(
                        text = popup.hadith.arabic,
                        fontSize = 25.sp,
                        textAlign = TextAlign.Center,
                        color = Color.semanticPrimaryText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = popup.hadith.translation,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.semanticPrimaryText,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = popup.hadith.narrator,
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = secondaryTextColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(1.dp)
                            .background(dividerColor)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = popup.hadith.reference,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = referenceColor
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = popup.hadith.grade,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.semanticPrimaryText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedGlassPopupOverlay(
    hazeState: HazeState,
    isDark: Boolean,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val popupShape = RoundedCornerShape(24.dp)
    val scrimColor = Color.Black.copy(alpha = 0.60f)
    val cardInteractionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // 60% black dim scrim blocks taps and drags behind the popup (including the bottom dock).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor)
                .semantics { contentDescription = "Dismiss popup" }
                .pointerInput(onDismiss) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        var dragged = false
                        val slop = viewConfiguration.touchSlop
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!dragged && (change.position - down.position).getDistance() > slop) {
                                dragged = true
                            }
                            event.changes.forEach { it.consume() }
                            if (!change.pressed) {
                                if (!dragged) onDismiss()
                                break
                            }
                        }
                    }
                }
        )

        // Real frosted glass card: stronger blur, desaturated backdrop, and dark/light tint over blur.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .fiveLightPopupGlass(
                    hazeState = hazeState,
                    shape = popupShape,
                    isDark = isDark
                )
                .clickable(
                    interactionSource = cardInteractionSource,
                    indication = null,
                    onClick = {}
                )
        ) {
            content()
        }
    }
}


@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeaturedPrayerHeroCard(
    prayer: PrayerItem,
    countdown: androidx.compose.runtime.State<String>,
    remainingMillis: androidx.compose.runtime.State<Long> = remember(prayer.timeMillis, countdown) {
        androidx.compose.runtime.derivedStateOf {
            countdown.value
            (prayer.timeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        }
    },
    prayerIdentity: PrayerName? = prayer.name,
    isCardOnScreen: Boolean = true,
    status: com.example.data.model.PrayerStatus = com.example.data.model.PrayerStatus.FUTURE,
    onToggle: () -> Unit = {},
    onSetStatus: (com.example.data.model.PrayerStatus) -> Unit = {},
    isFriday: Boolean = false,
    prayerTimes: List<PrayerItem> = emptyList(),
    todayLog: PrayerLogEntity? = null,
    selectedTranslation: com.example.data.model.QuranTranslation = com.example.data.model.QuranTranslation.ENGLISH,
    onSetPrayerStatusByName: (PrayerName, com.example.data.model.PrayerStatus) -> Unit = { _, _ -> },
    onShowUndoSnackbar: (message: String, onUndo: () -> Unit) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val colors = Color.semanticQuickChipGroove
    val isDark = isAppInDarkTheme()
    val accentColor = colors.icon
    val secondsUrgentColor = if (isDark) HeroSecondsUrgentDark else HeroSecondsUrgentLight
    val nextPillBg = MaterialTheme.colorScheme.primary
    val nextPillText = Color.semanticAccentForeground
    val dividerColor = MaterialTheme.colorScheme.outline
    val clockRingColor = MaterialTheme.colorScheme.outline
    val clockTickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val clockHandColor = colors.text

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val isVibrationEnabled = LocalVibrationEnabled.current

    // Reduced motion accessibility check
    val context = LocalContext.current
    val isReducedMotion = remember(context) {
        try {
            val durationScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            val transitionScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1.0f
            )
            durationScale == 0f || transitionScale == 0f
        } catch (_: Exception) {
            false
        }
    }

    // Lifecycle-aware clock reference for the current-prayer ending reminder (updates every 15s and on resume).
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val reminderNowMillis by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = prayerTimes,
        key2 = lifecycleOwner
    ) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                value = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            while (true) {
                value = System.currentTimeMillis()
                delay(15_000L)
            }
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val reminderState = remember(prayerTimes, todayLog, isFriday, reminderNowMillis) {
        evaluateCurrentPrayerReminder(
            prayerTimes = prayerTimes,
            todayLog = todayLog,
            isFriday = isFriday,
            nowMillis = reminderNowMillis
        )
    }

    // Brief 2-second confirmation state after tapping the reminder pill (Undo clears it immediately).
    var confirmingPrayer by remember { mutableStateOf<Pair<PrayerName, String>?>(null) }
    var lastShownPromptPrayer by remember { mutableStateOf<Pair<PrayerName, String>?>(null) }
    LaunchedEffect(reminderState) {
        if (reminderState != null) {
            lastShownPromptPrayer = reminderState.prayerName to reminderState.displayName
        }
    }
    LaunchedEffect(confirmingPrayer) {
        if (confirmingPrayer != null) {
            delay(REMINDER_CONFIRM_DURATION_MS)
            confirmingPrayer = null
        }
    }

    val isReminderVisible = reminderState != null || confirmingPrayer != null
    val isReminderConfirmed = confirmingPrayer != null
    val activeReminderDisplayName = confirmingPrayer?.second
        ?: reminderState?.displayName
        ?: lastShownPromptPrayer?.second
        ?: getPrayerDisplayName(prayer.name, isFriday)
    val reminderText = if (isReminderConfirmed) {
        formatPrayerReminderConfirmation(activeReminderDisplayName, selectedTranslation)
    } else {
        formatPrayerReminderPrompt(activeReminderDisplayName, selectedTranslation)
    }

    // Feature 2: Last 15 Minutes Urgency State (from the single remainingMillis source)
    val isUrgent by remember(remainingMillis, prayerIdentity) {
        androidx.compose.runtime.derivedStateOf {
            prayerIdentity != null && remainingMillis.value in 1L..(15 * 60 * 1000L + 999L)
        }
    }
    // Subtle 6% size emphasis when <=15m (350ms smooth transition)
    val urgencyBaseScaleState = animateFloatAsState(
        targetValue = if (isUrgent) 1.06f else 1.0f,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "hero_urgency_scale"
    )

    // Calm heartbeat pulse (1.00 -> 1.025 -> 1.00 over 1.7s cycle, only active when <=15m)
    val heartbeatPulseState = if (isUrgent && !isReducedMotion) {
        val infiniteTransition = rememberInfiniteTransition(label = "hero_alive_transitions")
        infiniteTransition.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.025f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "hero_heartbeat_pulse"
        )
    } else {
        rememberUpdatedState(1.0f)
    }

    // Keep alpha = 1f on this outer raised card so blurred outer shadows are never clipped.
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .neumorphicRaisedSurface(
                colors = colors,
                isDark = isDark,
                pressProgressProvider = { 0f },
                cornerRadius = 24.dp
            )
            .padding(vertical = 16.dp)
            .testTag("featured_hero_card")
            .testTag("today_card")
    ) {
        val dividerWidth = 1.dp
        val minGap = 16.dp
        // Guarantees G1 == G2 == G3 == G4 >= 16.dp across equal left/right halves.
        val maxSlotWidth = ((maxWidth - dividerWidth - minGap * 4) / 2f).coerceAtLeast(80.dp)
        val slotSize = minOf(maxSlotWidth, 140.dp)

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left half: proportional analog clock, vertically & horizontally centred
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    HeroAnalogClock(
                        prayer = prayer,
                        remainingMillis = remainingMillis,
                        prayerIdentity = prayerIdentity,
                        isCardOnScreen = isCardOnScreen,
                        ringColor = clockRingColor,
                        tickColor = clockTickColor,
                        handColor = clockHandColor,
                        accentColor = accentColor,
                        secondsUrgentColor = secondsUrgentColor,
                        isUrgent = isUrgent,
                        isReducedMotion = isReducedMotion,
                        colors = colors,
                        isDark = isDark,
                        modifier = Modifier
                            .size(slotSize)
                            .aspectRatio(1f)
                    )
                }

                // Centre 1dp vertical divider (~70dp tall, not touching card edges)
                Box(
                    modifier = Modifier
                        .width(dividerWidth)
                        .height(70.dp)
                        .background(dividerColor)
                )

                // Right half: single centred column with name/Arabic/Next, PRAYER IN, countdown, prayer time
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = slotSize),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        HeroHeaderLine(
                            displayName = getPrayerDisplayName(prayer.name, isFriday),
                            arabicName = getPrayerArabicName(prayer.name, isFriday),
                            nextPillBg = nextPillBg,
                            nextPillText = nextPillText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        HeroCountdownDisplay(
                            countdown = countdown,
                            isUrgent = isUrgent,
                            urgencyBaseScaleState = urgencyBaseScaleState,
                            heartbeatPulseState = heartbeatPulseState,
                            maxWidth = slotSize
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        HeroPrayerTimeText(
                            timeFormatted = prayer.timeFormatted,
                            maxWidth = slotSize
                        )
                    }
                }
            }

            HeroPrayerReminderPill(
                visible = isReminderVisible,
                text = reminderText,
                isConfirmed = isReminderConfirmed,
                colors = colors,
                isDark = isDark,
                isReducedMotion = isReducedMotion,
                onClick = {
                    val target = reminderState ?: return@HeroPrayerReminderPill
                    val previousStatus = when {
                        todayLog?.isCompleted(target.prayerName) == true -> com.example.data.model.PrayerStatus.PRAYED
                        todayLog?.isMissed(target.prayerName) == true -> com.example.data.model.PrayerStatus.MISSED
                        else -> com.example.data.model.PrayerStatus.NEEDS_INPUT
                    }
                    FiveLightHaptics.performLightTap(view, haptic, isVibrationEnabled)
                    confirmingPrayer = target.prayerName to target.displayName
                    onSetPrayerStatusByName(target.prayerName, com.example.data.model.PrayerStatus.PRAYED)
                    val undoMsg = formatPrayerReminderConfirmation(target.displayName, selectedTranslation)
                    onShowUndoSnackbar(undoMsg) {
                        confirmingPrayer = null
                        onSetPrayerStatusByName(target.prayerName, previousStatus)
                    }
                }
            )
        }
    }
}

@Composable
private fun HeroHeaderLine(
    displayName: String,
    arabicName: String,
    nextPillBg: Color,
    nextPillText: Color,
    modifier: Modifier = Modifier
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val safetyBufferPx = with(density) { 4.dp.toPx() }

        val fitScale = remember(displayName, arabicName, maxWidthPx, density.fontScale) {
            val baseNameWidth = textMeasurer.measure(
                text = displayName,
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp
                ),
                maxLines = 1,
                softWrap = false
            ).size.width
            val baseArabicWidth = textMeasurer.measure(
                text = arabicName,
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = AmiriFont,
                    fontSize = 13.5.sp
                ),
                maxLines = 1,
                softWrap = false
            ).size.width
            val basePillTextWidth = textMeasurer.measure(
                text = "Next",
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp
                ),
                maxLines = 1,
                softWrap = false
            ).size.width
            val basePillPaddingPx = with(density) { 10.dp.toPx() } // 5.dp * 2
            val baseGapsPx = with(density) { 8.dp.toPx() } // 4.dp * 2
            // 1.08x allowance absorbs Amiri cursive overhangs / bold kerning so Arabic never clips.
            val totalBasePx = (baseNameWidth + baseArabicWidth * 1.08f + basePillTextWidth + basePillPaddingPx + baseGapsPx)
            val usableWidthPx = (maxWidthPx - safetyBufferPx).coerceAtLeast(1f)
            if (totalBasePx > usableWidthPx && totalBasePx > 0f) {
                (usableWidthPx / totalBasePx).coerceIn(0.50f, 1.0f)
            } else {
                1.0f
            }
        }

        val nameFontSize = (14.5f * fitScale).sp
        val arabicFontSize = (13.5f * fitScale).sp
        val pillFontSize = (9.5f * fitScale).sp
        val pillPadH = (5f * fitScale).dp
        val pillPadV = (2f * fitScale).dp
        val itemGap = (4f * fitScale).dp

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemGap, Alignment.CenterHorizontally)
        ) {
            AnimatedContent(
                targetState = Pair(displayName, arabicName),
                transitionSpec = {
                    fadeIn(tween(500, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(500, easing = FastOutSlowInEasing))
                },
                contentAlignment = Alignment.Center,
                label = "hero_title_transition"
            ) { (name, arabic) ->
                val pairScale = remember(name, arabic, maxWidthPx, density.fontScale) {
                    val nw = textMeasurer.measure(
                        text = name,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width
                    val aw = textMeasurer.measure(
                        text = arabic,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = AmiriFont,
                            fontSize = 13.5.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width
                    val pw = textMeasurer.measure(
                        text = "Next",
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp
                        ),
                        maxLines = 1,
                        softWrap = false
                    ).size.width
                    val padPx = with(density) { 10.dp.toPx() }
                    val gapPx = with(density) { 8.dp.toPx() }
                    val total = (nw + aw * 1.08f + pw + padPx + gapPx)
                    val usable = (maxWidthPx - safetyBufferPx).coerceAtLeast(1f)
                    if (total > usable && total > 0f) (usable / total).coerceIn(0.50f, 1.0f) else 1.0f
                }
                val pairGap = (4f * pairScale).dp
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(pairGap)
                ) {
                    Text(
                        text = name,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = (14.5f * pairScale).sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                    Text(
                        text = arabic,
                        fontFamily = AmiriFont,
                        fontSize = (13.5f * pairScale).sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(nextPillBg)
                    .padding(horizontal = pillPadH, vertical = pillPadV)
            ) {
                Text(
                    text = "Next",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = pillFontSize,
                    color = nextPillText,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun HeroPrayerTimeText(
    timeFormatted: String,
    maxWidth: androidx.compose.ui.unit.Dp
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
    val maxWidthPx = with(density) { maxWidth.toPx() }
    val fittedFontSize = remember(timeFormatted, maxWidthPx, density.fontScale) {
        val baseWidth = textMeasurer.measure(
            text = timeFormatted,
            style = androidx.compose.ui.text.TextStyle(
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            ),
            maxLines = 1,
            softWrap = false
        ).size.width
        if (baseWidth > maxWidthPx && baseWidth > 0) {
            (18f * (maxWidthPx / baseWidth.toFloat())).coerceIn(12f, 18f).sp
        } else {
            18.sp
        }
    }

    Text(
        text = timeFormatted,
        fontFamily = SpaceGrotesk,
        fontWeight = FontWeight.Bold,
        fontSize = fittedFontSize,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        softWrap = false
    )
}

private const val SECONDS_HAND_SHOW_THRESHOLD_MS = 60L * 60L * 1000L
private const val SECONDS_HAND_HIDE_THRESHOLD_MS = 61L * 60L * 1000L
private const val TIME_JUMP_THRESHOLD_MS = 2L * 60L * 1000L
private const val SECONDS_APPEAR_DURATION_MS = 800
private const val SECONDS_DISAPPEAR_DURATION_MS = 700
private const val SECONDS_REDUCED_FADE_MS = 250

private val SecondsSweepEasing = androidx.compose.animation.core.CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

private enum class SecondsTransitionMode {
    IDLE_HIDDEN,
    IDLE_VISIBLE,
    APPEARING,
    DISAPPEARING,
    FADING_IN,
    FADING_OUT
}

/**
 * Survives tab switches (beyondViewportPageCount disposal) and LazyColumn scroll recycling
 * so returning to Home never replays the second-hand appear/disappear transition.
 */
private object HeroClockVisibilityMemory {
    var initialized: Boolean = false
    var lastPrayerKey: String? = null
    var lastPrayerTimeMillis: Long = 0L
    var wasVisible: Boolean = false
}

private fun evaluateSecondsHandTarget(
    remainingMillis: Long,
    currentlyVisible: Boolean
): Boolean = when {
    remainingMillis <= 0L -> false
    remainingMillis <= SECONDS_HAND_SHOW_THRESHOLD_MS -> true
    remainingMillis > SECONDS_HAND_HIDE_THRESHOLD_MS -> false
    else -> currentlyVisible
}

@Composable
private fun HeroAnalogClock(
    prayer: PrayerItem,
    remainingMillis: androidx.compose.runtime.State<Long>,
    prayerIdentity: PrayerName?,
    isCardOnScreen: Boolean,
    ringColor: Color,
    tickColor: Color,
    handColor: Color,
    accentColor: Color,
    secondsUrgentColor: Color = accentColor,
    isUrgent: Boolean = false,
    isReducedMotion: Boolean = false,
    colors: QuickChipGrooveColors = Color.semanticQuickChipGroove,
    isDark: Boolean = isAppInDarkTheme(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val latestPrayerTimeMillis = androidx.compose.runtime.rememberUpdatedState(prayer.timeMillis)
    val hasValidNextPrayer = prayerIdentity != null
    val stablePrayerKey = prayerIdentity?.name

    // Immediate override timestamp set when system time/timezone/date changes.
    val timeOverrideRemaining = remember { androidx.compose.runtime.mutableStateOf<Long?>(null) }
    val timeOverrideElapsed = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    val currentRemainingMillis = run {
        val tickerRemaining = remainingMillis.value
        val override = timeOverrideRemaining.value
        if (override != null && (android.os.SystemClock.elapsedRealtime() - timeOverrideElapsed.longValue) < 1500L) {
            override
        } else {
            tickerRemaining
        }
    }

    // Derive the dial's 1-second reference clock from the same single remainingMillis source.
    val nowMillis = if (hasValidNextPrayer && currentRemainingMillis > 0L) {
        prayer.timeMillis - currentRemainingMillis
    } else {
        System.currentTimeMillis()
    }
    val calendar = remember(nowMillis) {
        java.util.Calendar.getInstance(com.example.data.util.PrayerCalc.activeTimeZone).apply {
            timeInMillis = nowMillis
        }
    }
    val hour = calendar.get(java.util.Calendar.HOUR)
    val minute = calendar.get(java.util.Calendar.MINUTE)
    val second = calendar.get(java.util.Calendar.SECOND)

    val currentMinuteFloat = minute + second / 60f
    val minuteSweepFrom12 = (currentMinuteFloat / 60f) * 360f
    val hourSweepFrom12 = ((hour + currentMinuteFloat / 60f) / 12f) * 360f
    val minuteAngleDeg = minuteSweepFrom12 - 90f
    val tickSecondsAngleDeg = second * 6f - 90f

    val showArc = hasValidNextPrayer && currentRemainingMillis in 1L..SECONDS_HAND_SHOW_THRESHOLD_MS
    val sweepAngle = if (showArc) (currentRemainingMillis / SECONDS_HAND_SHOW_THRESHOLD_MS.toFloat()) * 360f else 0f
    val latestTargetSweep = rememberUpdatedState(sweepAngle)
    val latestMinuteAngleDeg = rememberUpdatedState(minuteAngleDeg)

    // Initial visibility derived synchronously from current remaining time so tab/scroll
    // re-composition renders at the exact live state with zero flash or instant disappear.
    val initialVisible = hasValidNextPrayer && evaluateSecondsHandTarget(
        remainingMillis = currentRemainingMillis,
        currentlyVisible = HeroClockVisibilityMemory.wasVisible &&
            HeroClockVisibilityMemory.lastPrayerKey == stablePrayerKey &&
            HeroClockVisibilityMemory.lastPrayerTimeMillis == prayer.timeMillis
    )

    // Track real lifecycle foreground state immediately without a false->true bounce.
    var isAppInForeground by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
        )
    }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, _ ->
            isAppInForeground = lifecycleOwner.lifecycle.currentState.isAtLeast(
                androidx.lifecycle.Lifecycle.State.STARTED
            )
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Hysteresis visibility target updated from the single remainingMillis source & time broadcasts.
    var targetVisible by remember { mutableStateOf(initialVisible) }
    val tickTracker = remember {
        object {
            var lastPrayerKey: String? = stablePrayerKey
            var lastRemaining: Long? = currentRemainingMillis
            var lastElapsedMillis: Long = android.os.SystemClock.elapsedRealtime()
        }
    }

    // Per-frame timestamp read strictly inside Canvas draw phase (zero recomposition per frame).
    val smoothNowMillis = remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }

    // Keep smooth clock synced with 1s ticks even while peeking during a tab swipe.
    androidx.compose.runtime.LaunchedEffect(nowMillis) {
        smoothNowMillis.longValue = System.currentTimeMillis()
    }

    // Observe single remainingMillis source via snapshotFlow so effects never restart every second.
    androidx.compose.runtime.LaunchedEffect(stablePrayerKey) {
        if (stablePrayerKey == null) {
            tickTracker.lastPrayerKey = null
            tickTracker.lastRemaining = null
            targetVisible = false
            return@LaunchedEffect
        }

        val prayerChanged = tickTracker.lastPrayerKey != stablePrayerKey
        tickTracker.lastPrayerKey = stablePrayerKey
        if (prayerChanged) {
            tickTracker.lastRemaining = null
            tickTracker.lastElapsedMillis = 0L
            timeOverrideRemaining.value = null
            val initialRem = remainingMillis.value
            targetVisible = evaluateSecondsHandTarget(initialRem, currentlyVisible = false)
            tickTracker.lastRemaining = initialRem
            tickTracker.lastElapsedMillis = android.os.SystemClock.elapsedRealtime()
        }

        androidx.compose.runtime.snapshotFlow { remainingMillis.value }.collect { rem ->
            val nowElapsed = android.os.SystemClock.elapsedRealtime()
            val prevRem = tickTracker.lastRemaining
            val prevElapsed = tickTracker.lastElapsedMillis
            val elapsedDelta = if (prevElapsed > 0L) nowElapsed - prevElapsed else 0L
            val isTimeJump = prevRem != null && prevElapsed > 0L &&
                kotlin.math.abs((prevRem - rem) - elapsedDelta) > TIME_JUMP_THRESHOLD_MS

            tickTracker.lastRemaining = rem
            tickTracker.lastElapsedMillis = nowElapsed

            if (isTimeJump) {
                smoothNowMillis.longValue = System.currentTimeMillis()
                timeOverrideRemaining.value = null
            }

            targetVisible = evaluateSecondsHandTarget(
                remainingMillis = rem,
                currentlyVisible = targetVisible
            )
        }
    }

    // Listen for system time, timezone, and date changes while composed.
    androidx.compose.runtime.DisposableEffect(context, stablePrayerKey) {
        if (stablePrayerKey == null) {
            return@DisposableEffect onDispose { }
        }
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: android.content.Intent?) {
                val now = System.currentTimeMillis()
                val freshRemaining = (latestPrayerTimeMillis.value - now).coerceAtLeast(0L)
                val nowElapsed = android.os.SystemClock.elapsedRealtime()
                tickTracker.lastRemaining = freshRemaining
                tickTracker.lastElapsedMillis = nowElapsed
                timeOverrideRemaining.value = freshRemaining
                timeOverrideElapsed.longValue = nowElapsed
                smoothNowMillis.longValue = now
                targetVisible = evaluateSecondsHandTarget(
                    remainingMillis = freshRemaining,
                    currentlyVisible = targetVisible
                )
            }
        }
        val filter = android.content.IntentFilter().apply {
            addAction(android.content.Intent.ACTION_TIME_CHANGED)
            addAction(android.content.Intent.ACTION_TIMEZONE_CHANGED)
            addAction(android.content.Intent.ACTION_DATE_CHANGED)
        }
        androidx.core.content.ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
        }
    }

    // One-time color transition (400ms) for the seconds hand during the last 15 minutes (no blinking).
    val secondsHandColorState = animateColorAsState(
        targetValue = if (isUrgent) secondsUrgentColor else accentColor,
        animationSpec = if (isReducedMotion) {
            androidx.compose.animation.core.snap()
        } else {
            tween(durationMillis = 400, easing = FastOutSlowInEasing)
        },
        label = "hero_seconds_hand_color"
    )

    // Choreographed appear/disappear state machine for second hand, shadow lift, knob pulse,
    // arc, and recessed track. Never reset by tab switches or scroll recycling.
    val transitionAnim = remember { Animatable(if (initialVisible) 1f else 0f) }
    var transitionMode by remember {
        mutableStateOf(if (initialVisible) SecondsTransitionMode.IDLE_VISIBLE else SecondsTransitionMode.IDLE_HIDDEN)
    }
    val transitionData = remember {
        object {
            var initialized: Boolean = false
            var lastVisible: Boolean = initialVisible
            var appearStartWallMillis: Long = 0L
            var appearStartSecFloat: Float = 0f
            var appearTargetArcSweep: Float = sweepAngle
            var disappearStartSweepFrom12: Float = 0f
            var disappearStartArcSweep: Float = sweepAngle
            var disappearStartMinuteAngleDeg: Float = minuteAngleDeg
            var lastLiveArcSweep: Float = sweepAngle
            var lastLiveMinuteAngleDeg: Float = minuteAngleDeg
        }
    }

    if (showArc && sweepAngle > 0f && transitionMode == SecondsTransitionMode.IDLE_VISIBLE) {
        transitionData.lastLiveArcSweep = sweepAngle
        transitionData.lastLiveMinuteAngleDeg = minuteAngleDeg
    }

    // Initialize shared memory once on mount without triggering an animation replay on tab/scroll return.
    if (!transitionData.initialized) {
        transitionData.initialized = true
        HeroClockVisibilityMemory.initialized = true
        HeroClockVisibilityMemory.lastPrayerKey = stablePrayerKey
        HeroClockVisibilityMemory.lastPrayerTimeMillis = prayer.timeMillis
        HeroClockVisibilityMemory.wasVisible = initialVisible
        transitionData.lastVisible = initialVisible
    }

    // React strictly to true live visibility transitions (entering last hour / prayer time arriving).
    // Intentionally NOT keyed on isCardOnScreen so switching tabs or scrolling never vanishes or replays.
    androidx.compose.runtime.LaunchedEffect(targetVisible, isReducedMotion) {
        val wasVisible = transitionData.lastVisible
        if (targetVisible == wasVisible) {
            return@LaunchedEffect
        }
        transitionData.lastVisible = targetVisible
        HeroClockVisibilityMemory.lastPrayerKey = stablePrayerKey
        HeroClockVisibilityMemory.lastPrayerTimeMillis = latestPrayerTimeMillis.value
        HeroClockVisibilityMemory.wasVisible = targetVisible

        if (isReducedMotion) {
            transitionMode = if (targetVisible) SecondsTransitionMode.FADING_IN else SecondsTransitionMode.FADING_OUT
            transitionAnim.snapTo(0f)
            transitionAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SECONDS_REDUCED_FADE_MS,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            )
            transitionMode = if (targetVisible) SecondsTransitionMode.IDLE_VISIBLE else SecondsTransitionMode.IDLE_HIDDEN
            return@LaunchedEffect
        }

        if (targetVisible) {
            // Capture exact start wall time & second so the clockwise sweep lands seamlessly with zero jump.
            val startWall = System.currentTimeMillis()
            val startCal = java.util.Calendar.getInstance(com.example.data.util.PrayerCalc.activeTimeZone).apply {
                timeInMillis = startWall
            }
            transitionData.appearStartWallMillis = startWall
            transitionData.appearStartSecFloat =
                startCal.get(java.util.Calendar.SECOND) + startCal.get(java.util.Calendar.MILLISECOND) / 1000f
            transitionData.appearTargetArcSweep = latestTargetSweep.value
            transitionMode = SecondsTransitionMode.APPEARING
            transitionAnim.snapTo(0f)
            transitionAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SECONDS_APPEAR_DURATION_MS,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            )
            transitionMode = SecondsTransitionMode.IDLE_VISIBLE
        } else {
            // Capture live angle & arc sweep so disappear sweeps smoothly clockwise to 12,
            // retracts into the center, flattens the shadow, and fades arc + track together.
            val endWall = System.currentTimeMillis()
            val endCal = java.util.Calendar.getInstance(com.example.data.util.PrayerCalc.activeTimeZone).apply {
                timeInMillis = endWall
            }
            val secFloat = endCal.get(java.util.Calendar.SECOND) + endCal.get(java.util.Calendar.MILLISECOND) / 1000f
            transitionData.disappearStartSweepFrom12 = (secFloat * 6f).coerceIn(0f, 359.999f)
            transitionData.disappearStartArcSweep = if (transitionData.lastLiveArcSweep > 0.5f) {
                transitionData.lastLiveArcSweep
            } else {
                latestTargetSweep.value
            }
            transitionData.disappearStartMinuteAngleDeg = if (transitionData.lastLiveArcSweep > 0.5f) {
                transitionData.lastLiveMinuteAngleDeg
            } else {
                latestMinuteAngleDeg.value
            }
            transitionMode = SecondsTransitionMode.DISAPPEARING
            transitionAnim.snapTo(0f)
            transitionAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = SECONDS_DISAPPEAR_DURATION_MS,
                    easing = androidx.compose.animation.core.LinearEasing
                )
            )
            transitionData.lastLiveArcSweep = 0f
            transitionMode = SecondsTransitionMode.IDLE_HIDDEN
        }
    }

    // Keep visibility memory updated when prayer changes while visible/hidden.
    androidx.compose.runtime.LaunchedEffect(stablePrayerKey, prayer.timeMillis) {
        HeroClockVisibilityMemory.lastPrayerKey = stablePrayerKey
        HeroClockVisibilityMemory.lastPrayerTimeMillis = prayer.timeMillis
        HeroClockVisibilityMemory.wasVisible = targetVisible
    }

    val isTransitionActive = transitionMode != SecondsTransitionMode.IDLE_HIDDEN &&
        transitionMode != SecondsTransitionMode.IDLE_VISIBLE

    // Single guarded frame loop: runs while visible (when on-screen) or actively animating.
    val shouldRunFrameLoop by remember(isReducedMotion, isCardOnScreen, isAppInForeground, isTransitionActive, targetVisible) {
        androidx.compose.runtime.derivedStateOf {
            !isReducedMotion &&
                isAppInForeground &&
                (isTransitionActive || (isCardOnScreen && targetVisible))
        }
    }
    androidx.compose.runtime.LaunchedEffect(shouldRunFrameLoop) {
        if (shouldRunFrameLoop) {
            smoothNowMillis.longValue = System.currentTimeMillis()
            while (isActive) {
                androidx.compose.runtime.withFrameNanos {
                    smoothNowMillis.longValue = System.currentTimeMillis()
                }
            }
        }
    }

    // Hands sweep once from 12 o'clock (-90 deg) to current time (~700ms light spring) when card appears.
    val handSweepProgress = remember {
        Animatable(if (isReducedMotion) 1f else 0f)
    }
    androidx.compose.runtime.LaunchedEffect(isReducedMotion) {
        if (isReducedMotion) {
            handSweepProgress.snapTo(1f)
        } else if (handSweepProgress.value < 1f) {
            handSweepProgress.animateTo(
                targetValue = 1f,
                animationSpec = androidx.compose.animation.core.spring(
                    dampingRatio = 0.78f,
                    stiffness = 110f
                )
            )
        }
    }

    // Reusable Calendar and cached Paints for zero per-frame allocations during 60fps sweep.
    val drawCalendar = remember {
        java.util.Calendar.getInstance(com.example.data.util.PrayerCalc.activeTimeZone)
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val handShadowPaint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val blurPx = with(density) { 3.0.dp.toPx() }
                maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
        }
    }
    val knobShadowPaint = remember(density) {
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.FILL
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                val blurPx = with(density) { 3.0.dp.toPx() }
                maskFilter = android.graphics.BlurMaskFilter(blurPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
        }
    }

    // Layer 1: cached static dial (recessed circular well + inner shadows + bottom-right dark rim + engraved 12/3/6/9 notches).
    // Layer 2: dynamic Canvas redrawing ONLY arc track, arc, solid raised hands (fixed screen-space shadows + 0.5dp top-left outer edge), and knob.
    Box(
        modifier = modifier
            .neumorphicCircularDialWell(
                colors = colors,
                isDark = isDark,
                accentColor = accentColor
            )
            .semantics {
                contentDescription = "Analog clock showing current time"
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = minOf(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val arcStrokeWidth = diameter * (3f / 88f)
            val radius = (diameter - arcStrokeWidth) / 2f

            // Fixed screen-coordinate light offsets (top-left light source, never rotated with hands).
            val handShadowDx = 1.8.dp.toPx()
            val handShadowDy = 2.0.dp.toPx()
            val secShadowDx = 2.6.dp.toPx()
            val secShadowDy = 2.8.dp.toPx()
            val knobShadowDx = 1.6.dp.toPx()
            val knobShadowDy = 1.8.dp.toPx()
            // Exact 0.5dp diagonal magnitude toward top-left (drawn BEHIND solid hand body so no white line splits the middle).
            val edgeHighlightOffsetPx = -0.354.dp.toPx()
            val handShadowAlpha = if (isDark) 0.70f else 0.25f
            val shadowColorArgb = colors.pillOuterShadow.copy(alpha = handShadowAlpha).toArgb()
            val handEdgeColor = Color.White.copy(alpha = if (isDark) 0.90f else 0.85f)

            val dialSweepProgress = handSweepProgress.value
            val t = transitionAnim.value.coerceIn(0f, 1f)
            val mode = transitionMode

            // Resolve live time inside draw scope for smooth 60fps sweep without recomposition.
            val liveNow = smoothNowMillis.longValue
            val activeTz = com.example.data.util.PrayerCalc.activeTimeZone
            if (drawCalendar.timeZone.id != activeTz.id) {
                drawCalendar.timeZone = activeTz
            }
            drawCalendar.timeInMillis = liveNow
            val dHour = drawCalendar.get(java.util.Calendar.HOUR)
            val dMinute = drawCalendar.get(java.util.Calendar.MINUTE)
            val dSecond = drawCalendar.get(java.util.Calendar.SECOND)
            val dMillis = drawCalendar.get(java.util.Calendar.MILLISECOND)
            val continuousSec = dSecond + dMillis / 1000f
            val continuousMin = dMinute + continuousSec / 60f
            val continuousHour = dHour + continuousMin / 60f
            val useLiveClock = !isReducedMotion && (mode == SecondsTransitionMode.IDLE_VISIBLE || mode == SecondsTransitionMode.APPEARING)
            val liveMinuteSweepFrom12 = if (useLiveClock) (continuousMin / 60f) * 360f else minuteSweepFrom12
            val liveHourSweepFrom12 = if (useLiveClock) (continuousHour / 12f) * 360f else hourSweepFrom12
            val liveSecondsAngleDeg = if (useLiveClock) continuousSec * 6f - 90f else tickSecondsAngleDeg

            val drawnHourAngleDeg = -90f + liveHourSweepFrom12 * dialSweepProgress
            val drawnMinuteAngleDeg = -90f + liveMinuteSweepFrom12 * dialSweepProgress

            // Resolve choreographed parameters for second hand, shadow lift, knob pulse, arc, and track.
            val secLengthFactor: Float
            val secAlpha: Float
            val secShadowLift: Float
            val drawnSecondsAngleDeg: Float
            val knobPulseScale: Float
            val arcTrackSweepDeg: Float
            val arcTrackAlpha: Float
            val drawnArcSweep: Float
            val drawnArcStartAngle: Float
            val drawnArcAlpha: Float

            when (mode) {
                SecondsTransitionMode.IDLE_HIDDEN -> {
                    secLengthFactor = 0f
                    secAlpha = 0f
                    secShadowLift = 0f
                    drawnSecondsAngleDeg = -90f
                    knobPulseScale = 1f
                    arcTrackSweepDeg = 0f
                    arcTrackAlpha = 0f
                    drawnArcSweep = 0f
                    drawnArcStartAngle = minuteAngleDeg
                    drawnArcAlpha = 0f
                }
                SecondsTransitionMode.IDLE_VISIBLE -> {
                    secLengthFactor = 1f
                    secAlpha = 1f
                    secShadowLift = 1f
                    drawnSecondsAngleDeg = liveSecondsAngleDeg
                    knobPulseScale = 1f
                    val activeArc = if (showArc) sweepAngle else 0f
                    arcTrackSweepDeg = if (activeArc > 0.5f) 360f else 0f
                    arcTrackAlpha = if (activeArc > 0.5f) 1f else 0f
                    drawnArcSweep = activeArc
                    drawnArcStartAngle = minuteAngleDeg
                    drawnArcAlpha = if (activeArc > 0.5f) 1f else 0f
                }
                SecondsTransitionMode.APPEARING -> {
                    // 1. Centre knob gentle pulse (0..0.48)
                    knobPulseScale = if (t < 0.48f) {
                        1f + 0.24f * sin((t / 0.48f) * kotlin.math.PI).toFloat()
                    } else {
                        1f
                    }
                    // 2. Hand grows out from centre at 12 o'clock (0..0.40)
                    val growEased = FastOutSlowInEasing.transform((t / 0.40f).coerceIn(0f, 1f))
                    secLengthFactor = growEased
                    secAlpha = (t / 0.14f).coerceIn(0f, 1f)
                    // 3. Sweeps smoothly clockwise to the live continuous second with zero jump at t=1
                    val sweepEased = SecondsSweepEasing.transform(((t - 0.10f) / 0.90f).coerceIn(0f, 1f))
                    val elapsedSec = ((liveNow - transitionData.appearStartWallMillis).coerceAtLeast(0L)) / 1000f
                    val targetContinuousSweep = (transitionData.appearStartSecFloat + elapsedSec) * 6f
                    drawnSecondsAngleDeg = -90f + targetContinuousSweep * sweepEased
                    // 4. Shadow grows as hand lifts off the dial
                    secShadowLift = FastOutSlowInEasing.transform(((t - 0.05f) / 0.70f).coerceIn(0f, 1f))
                    // 5. Arc and its track draw in along with it
                    val arcEased = FastOutSlowInEasing.transform(t)
                    val targetArc = if (showArc) sweepAngle else transitionData.appearTargetArcSweep
                    arcTrackSweepDeg = 360f * arcEased
                    arcTrackAlpha = arcEased
                    drawnArcSweep = targetArc * arcEased
                    drawnArcStartAngle = minuteAngleDeg
                    drawnArcAlpha = 1f
                }
                SecondsTransitionMode.DISAPPEARING -> {
                    knobPulseScale = 1f
                    // 1. Sweeps forward clockwise to 12 o'clock (0..0.55)
                    val sweepFwdEased = FastOutSlowInEasing.transform((t / 0.55f).coerceIn(0f, 1f))
                    val startSweep = transitionData.disappearStartSweepFrom12
                    val clockwiseTo12 = if (startSweep <= 0.1f) 0f else (360f - startSweep)
                    drawnSecondsAngleDeg = -90f + startSweep + clockwiseTo12 * sweepFwdEased
                    // 2. Retracts into centre while shadow flattens (0.45..1.0)
                    val retractEased = FastOutSlowInEasing.transform(((t - 0.45f) / 0.55f).coerceIn(0f, 1f))
                    secLengthFactor = 1f - retractEased
                    secShadowLift = 1f - retractEased
                    secAlpha = 1f - ((retractEased - 0.65f) / 0.35f).coerceIn(0f, 1f)
                    // 3. Arc and track fade out smoothly over the full 700ms
                    val fadeOut = 1f - FastOutSlowInEasing.transform(t)
                    val startArc = transitionData.disappearStartArcSweep
                    arcTrackSweepDeg = if (startArc > 0.5f) 360f else 0f
                    arcTrackAlpha = fadeOut
                    drawnArcSweep = startArc
                    drawnArcStartAngle = transitionData.disappearStartMinuteAngleDeg
                    drawnArcAlpha = fadeOut
                }
                SecondsTransitionMode.FADING_IN -> {
                    secLengthFactor = 1f
                    secAlpha = t
                    secShadowLift = t
                    drawnSecondsAngleDeg = tickSecondsAngleDeg
                    knobPulseScale = 1f
                    val activeArc = if (showArc) sweepAngle else 0f
                    arcTrackSweepDeg = if (activeArc > 0.5f) 360f else 0f
                    arcTrackAlpha = if (activeArc > 0.5f) t else 0f
                    drawnArcSweep = activeArc
                    drawnArcStartAngle = minuteAngleDeg
                    drawnArcAlpha = if (activeArc > 0.5f) t else 0f
                }
                SecondsTransitionMode.FADING_OUT -> {
                    val fadeOut = 1f - t
                    secLengthFactor = 1f
                    secAlpha = fadeOut
                    secShadowLift = fadeOut
                    drawnSecondsAngleDeg = tickSecondsAngleDeg
                    knobPulseScale = 1f
                    val startArc = transitionData.disappearStartArcSweep
                    arcTrackSweepDeg = if (startArc > 0.5f) 360f else 0f
                    arcTrackAlpha = if (startArc > 0.5f) fadeOut else 0f
                    drawnArcSweep = startArc
                    drawnArcStartAngle = transitionData.disappearStartMinuteAngleDeg
                    drawnArcAlpha = if (startArc > 0.5f) fadeOut else 0f
                }
            }

            // 1. Countdown arc + shallow recessed track (visible ONLY with the arc in the last hour)
            if (drawnArcSweep > 0.5f && arcTrackAlpha > 0.005f) {
                val trackStrokeWidth = arcStrokeWidth * 1.25f
                val trackColor = (if (isDark) {
                    Color.Black.copy(alpha = 0.55f)
                } else {
                    colors.grooveInnerShadow.copy(alpha = 0.45f)
                }).let { it.copy(alpha = it.alpha * arcTrackAlpha) }
                val trackRimColor = (if (isDark) {
                    Color(0xFF2E2D36).copy(alpha = 0.65f)
                } else {
                    colors.grooveInnerHighlight.copy(alpha = 0.55f)
                }).let { it.copy(alpha = it.alpha * arcTrackAlpha) }
                val arcRectTopLeft = Offset(center.x - radius, center.y - radius)
                val arcRectSize = Size(radius * 2f, radius * 2f)
                // Subtle bottom-right highlight lip of recessed track
                drawArc(
                    color = trackRimColor,
                    startAngle = drawnArcStartAngle,
                    sweepAngle = arcTrackSweepDeg,
                    useCenter = false,
                    topLeft = Offset(arcRectTopLeft.x + 0.4.dp.toPx(), arcRectTopLeft.y + 0.4.dp.toPx()),
                    size = arcRectSize,
                    style = Stroke(width = trackStrokeWidth, cap = StrokeCap.Round)
                )
                // Recessed channel itself
                drawArc(
                    color = trackColor,
                    startAngle = drawnArcStartAngle,
                    sweepAngle = arcTrackSweepDeg,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    style = Stroke(width = trackStrokeWidth, cap = StrokeCap.Round)
                )

                val arcColorWithAlpha = accentColor.copy(alpha = accentColor.alpha * drawnArcAlpha)
                drawArc(
                    color = arcColorWithAlpha,
                    startAngle = drawnArcStartAngle,
                    sweepAngle = drawnArcSweep,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcRectSize,
                    style = Stroke(
                        width = arcStrokeWidth,
                        cap = StrokeCap.Round
                    )
                )
                val arcEndRad = Math.toRadians((drawnArcStartAngle + drawnArcSweep).toDouble())
                drawCircle(
                    color = arcColorWithAlpha,
                    radius = diameter * 0.025f,
                    center = Offset(
                        center.x + cos(arcEndRad).toFloat() * radius,
                        center.y + sin(arcEndRad).toFloat() * radius
                    )
                )
            }

            // 2. Hour hand (clearly shorter & thicker, solid body, 0.5dp top-left outer edge, fixed screen-space shadow)
            val hourRad = Math.toRadians(drawnHourAngleDeg.toDouble())
            val hourLength = radius * 0.44f
            val hourEnd = Offset(
                center.x + cos(hourRad).toFloat() * hourLength,
                center.y + sin(hourRad).toFloat() * hourLength
            )
            val hourStrokeWidth = diameter * (4.0f / 88f)
            drawIntoCanvas { canvas ->
                handShadowPaint.strokeWidth = hourStrokeWidth
                handShadowPaint.color = shadowColorArgb
                canvas.nativeCanvas.drawLine(
                    center.x + handShadowDx,
                    center.y + handShadowDy,
                    hourEnd.x + handShadowDx,
                    hourEnd.y + handShadowDy,
                    handShadowPaint
                )
            }
            // Top-left 0.5dp edge highlight behind the solid stroke (no center line)
            drawLine(
                color = handEdgeColor,
                start = Offset(center.x + edgeHighlightOffsetPx, center.y + edgeHighlightOffsetPx),
                end = Offset(hourEnd.x + edgeHighlightOffsetPx, hourEnd.y + edgeHighlightOffsetPx),
                strokeWidth = hourStrokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = handColor,
                start = center,
                end = hourEnd,
                strokeWidth = hourStrokeWidth,
                cap = StrokeCap.Round
            )

            // 3. Minute hand (clearly longer & slimmer, drawn ABOVE hour hand with its own soft drop shadow on it)
            val minuteRad = Math.toRadians(drawnMinuteAngleDeg.toDouble())
            val minuteLength = radius * 0.74f
            val minuteEnd = Offset(
                center.x + cos(minuteRad).toFloat() * minuteLength,
                center.y + sin(minuteRad).toFloat() * minuteLength
            )
            val minuteStrokeWidth = diameter * (2.2f / 88f)
            drawIntoCanvas { canvas ->
                handShadowPaint.strokeWidth = minuteStrokeWidth
                handShadowPaint.color = shadowColorArgb
                canvas.nativeCanvas.drawLine(
                    center.x + handShadowDx,
                    center.y + handShadowDy,
                    minuteEnd.x + handShadowDx,
                    minuteEnd.y + handShadowDy,
                    handShadowPaint
                )
            }
            drawLine(
                color = handEdgeColor,
                start = Offset(center.x + edgeHighlightOffsetPx, center.y + edgeHighlightOffsetPx),
                end = Offset(minuteEnd.x + edgeHighlightOffsetPx, minuteEnd.y + edgeHighlightOffsetPx),
                strokeWidth = minuteStrokeWidth,
                cap = StrokeCap.Round
            )
            drawLine(
                color = handColor,
                start = center,
                end = minuteEnd,
                strokeWidth = minuteStrokeWidth,
                cap = StrokeCap.Round
            )

            // 4. Smooth-sweeping seconds hand (ONLY when < 1 hour remains), solid body,
            // slightly larger fixed screen-space shadow offset scaled by lift progress.
            val secColor = secondsHandColorState.value
            val secondsRad = Math.toRadians(drawnSecondsAngleDeg.toDouble())
            val cosS = cos(secondsRad).toFloat()
            val sinS = sin(secondsRad).toFloat()
            val secondsFullLength = radius * 0.88f
            val secondsLength = secondsFullLength * secLengthFactor
            val tailLength = secondsFullLength * 0.15f * secLengthFactor
            if (secLengthFactor > 0.002f && secAlpha > 0.005f) {
                val secStart = Offset(center.x - cosS * tailLength, center.y - sinS * tailLength)
                val secEnd = Offset(center.x + cosS * secondsLength, center.y + sinS * secondsLength)
                val secStrokeWidth = diameter * (1.35f / 88f)
                val curSecShadowDx = secShadowDx * secShadowLift
                val curSecShadowDy = secShadowDy * secShadowLift
                drawIntoCanvas { canvas ->
                    handShadowPaint.strokeWidth = secStrokeWidth
                    handShadowPaint.color = colors.pillOuterShadow.copy(
                        alpha = handShadowAlpha * secShadowLift * secAlpha
                    ).toArgb()
                    canvas.nativeCanvas.drawLine(
                        secStart.x + curSecShadowDx,
                        secStart.y + curSecShadowDy,
                        secEnd.x + curSecShadowDx,
                        secEnd.y + curSecShadowDy,
                        handShadowPaint
                    )
                }
                val secEdgeColor = androidx.compose.ui.graphics.lerp(
                    secColor,
                    Color.White,
                    if (isDark) 0.45f else 0.65f
                ).copy(alpha = secAlpha)
                drawLine(
                    color = secEdgeColor,
                    start = Offset(secStart.x + edgeHighlightOffsetPx, secStart.y + edgeHighlightOffsetPx),
                    end = Offset(secEnd.x + edgeHighlightOffsetPx, secEnd.y + edgeHighlightOffsetPx),
                    strokeWidth = secStrokeWidth,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = secColor.copy(alpha = secColor.alpha * secAlpha),
                    start = secStart,
                    end = secEnd,
                    strokeWidth = secStrokeWidth,
                    cap = StrokeCap.Round
                )
            }

            // 5. Raised centre knob (fixed screen-space shadow + gentle pulse on second-hand appear)
            val knobRadius = diameter * (3.6f / 88f) * knobPulseScale
            drawIntoCanvas { canvas ->
                knobShadowPaint.color = shadowColorArgb
                canvas.nativeCanvas.drawCircle(
                    center.x + knobShadowDx,
                    center.y + knobShadowDy,
                    knobRadius,
                    knobShadowPaint
                )
            }
            drawCircle(
                color = accentColor,
                radius = knobRadius,
                center = center
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isDark) 0.30f else 0.45f),
                radius = knobRadius * 0.32f,
                center = Offset(center.x - knobRadius * 0.32f, center.y - knobRadius * 0.32f)
            )
        }
    }
}

data class CurrentPrayerContext(
    val currentPrayerName: PrayerName?,
    val progress: Float = 0f,
    val windowStartMillis: Long = 0L,
    val windowEndMillis: Long = 0L
)

fun calculateCurrentPrayerContext(
    prayerTimes: List<PrayerItem>,
    nowMillis: Long = System.currentTimeMillis()
): CurrentPrayerContext {
    val prayerMap = prayerTimes.associateBy { it.name }
    val fajr = prayerMap[PrayerName.FAJR]?.timeMillis ?: return CurrentPrayerContext(null)
    val sunrise = prayerMap[PrayerName.SUNRISE]?.timeMillis ?: return CurrentPrayerContext(null)
    val dhuhr = prayerMap[PrayerName.DHUHR]?.timeMillis ?: return CurrentPrayerContext(null)
    val asr = prayerMap[PrayerName.ASR]?.timeMillis ?: return CurrentPrayerContext(null)
    val maghrib = prayerMap[PrayerName.MAGHRIB]?.timeMillis ?: return CurrentPrayerContext(null)
    val isha = prayerMap[PrayerName.ISHA]?.timeMillis ?: return CurrentPrayerContext(null)

    val (currentName, windowStart, windowEnd) = when {
        nowMillis < fajr -> {
            // Isha overnight: after midnight until today's Fajr
            val start = if (isha >= fajr) isha - 24 * 3600 * 1000L else isha
            Triple(PrayerName.ISHA, start, fajr)
        }
        nowMillis < sunrise -> {
            // Fajr: Fajr start until Sunrise
            Triple(PrayerName.FAJR, fajr, sunrise)
        }
        nowMillis < dhuhr -> {
            // Between Sunrise and Dhuhr: no card should be highlighted
            Triple(null, 0L, 0L)
        }
        nowMillis < asr -> {
            // Dhuhr: Dhuhr start until Asr start
            Triple(PrayerName.DHUHR, dhuhr, asr)
        }
        nowMillis < maghrib -> {
            // Asr: Asr start until Maghrib start
            Triple(PrayerName.ASR, asr, maghrib)
        }
        nowMillis < isha -> {
            // Maghrib: Maghrib start until Isha start
            Triple(PrayerName.MAGHRIB, maghrib, isha)
        }
        else -> {
            // Isha: Isha start until next Fajr (tomorrow morning)
            val end = if (fajr <= isha) fajr + 24 * 3600 * 1000L else fajr
            Triple(PrayerName.ISHA, isha, end)
        }
    }

    if (currentName == null || windowEnd <= windowStart) {
        return CurrentPrayerContext(null, 0f, 0L, 0L)
    }

    val progress = ((nowMillis - windowStart).toDouble() / (windowEnd - windowStart).toDouble())
        .toFloat()
        .coerceIn(0f, 1f)

    return CurrentPrayerContext(
        currentPrayerName = currentName,
        progress = progress,
        windowStartMillis = windowStart,
        windowEndMillis = windowEnd
    )
}

const val SHOW_ZAWAL_STRIP = false
private const val PREFS_FIVELIGHT = "fivelight_prefs"
private const val KEY_FIVE_OF_FIVE_GLOW_DATE = "last_five_of_five_glow_date"
private val PRAYER_GROOVE_CORNER_RADIUS = 34.dp
private val PRAYER_GROOVE_INNER_PADDING = 10.dp
private val PRAYER_CARD_CORNER_RADIUS = 24.dp
private val PRAYER_CARD_GAP = 12.dp

@Composable
fun DailyPrayersSection(
    prayerTimes: List<PrayerItem>,
    todayLog: PrayerLogEntity?,
    todayStr: String,
    isFriday: Boolean,
    onTogglePrayer: (PrayerName) -> Unit,
    onSetPrayerStatus: (PrayerName, com.example.data.model.PrayerStatus) -> Unit,
    isReducedMotion: Boolean,
    onShowUndoSnackbar: (message: String, onUndo: () -> Unit) -> Unit = { _, _ -> },
    onShowMessageSnackbar: (message: String) -> Unit = {},
    onOpenCardMenu: (PrayerCardMenuState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = Color.semanticQuickChipGroove
    val isDark = isAppInDarkTheme()
    val context = LocalContext.current

    val dailyPrayers = remember(prayerTimes) {
        prayerTimes.filter { it.name != PrayerName.SUNRISE }
    }

    val completedCount = (todayLog?.getCompletedCount() ?: 0).coerceIn(0, 5)

    // Once-per-day 1.2s soft icon-colored glow around the groove when all 5 prayers are Prayed.
    val fiveOfFiveGlowAlpha = remember { Animatable(0f) }
    val glowPrefs = remember(context) {
        context.getSharedPreferences(PREFS_FIVELIGHT, android.content.Context.MODE_PRIVATE)
    }
    LaunchedEffect(completedCount, todayStr) {
        if (completedCount == 5 && glowPrefs.getString(KEY_FIVE_OF_FIVE_GLOW_DATE, null) != todayStr) {
            glowPrefs.edit().putString(KEY_FIVE_OF_FIVE_GLOW_DATE, todayStr).apply()
            val peakAlpha = if (isReducedMotion) 0.75f else 1f
            fiveOfFiveGlowAlpha.snapTo(0f)
            fiveOfFiveGlowAlpha.animateTo(
                targetValue = peakAlpha,
                animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)
            )
            fiveOfFiveGlowAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing)
            )
        }
    }
    val currentColors by rememberUpdatedState(colors)

    // Lifecycle-aware progress calculation updated on ON_RESUME and every 30 seconds
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val currentPrayerContext by produceState(
        initialValue = calculateCurrentPrayerContext(prayerTimes),
        key1 = prayerTimes,
        key2 = lifecycleOwner
    ) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                value = calculateCurrentPrayerContext(prayerTimes)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            while (true) {
                value = calculateCurrentPrayerContext(prayerTimes)
                delay(30_000L)
            }
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Lifecycle-aware Zawal restricted window state updated on ON_RESUME and every 15 seconds
    val zawalInfo by produceState(
        initialValue = com.example.data.util.ZawalCalc.calculateZawalInfo(prayerTimes),
        key1 = prayerTimes,
        key2 = lifecycleOwner
    ) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                value = com.example.data.util.ZawalCalc.calculateZawalInfo(prayerTimes)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            while (true) {
                value = com.example.data.util.ZawalCalc.calculateZawalInfo(prayerTimes)
                delay(15_000L)
            }
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val grooveShape = remember { RoundedCornerShape(PRAYER_GROOVE_CORNER_RADIUS) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Title row stays outside the groove.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daily Prayers",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "$completedCount of 5 prayers completed"
                }
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (i in 0 until 5) {
                        val isFilled = i < completedCount
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .then(
                                    if (isFilled) {
                                        Modifier.background(colors.icon)
                                    } else {
                                        Modifier.border(
                                            width = 1.dp,
                                            color = colors.text.copy(alpha = 0.28f),
                                            shape = CircleShape
                                        )
                                    }
                                )
                        )
                    }
                }
                Text(
                    text = "$completedCount of 5",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = colors.text.copy(alpha = 0.62f)
                )
            }
        }

        // Zawal Information Strip (hidden when SHOW_ZAWAL_STRIP is false, no empty gap)
        if (SHOW_ZAWAL_STRIP) {
            com.example.ui.components.ZawalInformationStrip(
                zawalInfo = zawalInfo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }

        val gridPairs = remember(dailyPrayers) {
            dailyPrayers.filter { it.name != PrayerName.ISHA }.chunked(2)
        }
        val ishaPrayer = remember(dailyPrayers) {
            dailyPrayers.find { it.name == PrayerName.ISHA }
        }

        // Single recessed groove containing all five cards (16dp outer margin aligned with chip groove).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = QuickActionGrooveDefaults.GrooveHorizontalMargin)
                .drawWithCache {
                    val cornerPx = PRAYER_GROOVE_CORNER_RADIUS.toPx()
                    val glowBlurPx = 14.dp.toPx()
                    val glowSpreadPx = 2.dp.toPx()
                    val glowRect = android.graphics.RectF(
                        -glowSpreadPx,
                        -glowSpreadPx,
                        size.width + glowSpreadPx,
                        size.height + glowSpreadPx
                    )
                    val glowRadius = cornerPx + glowSpreadPx
                    val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = 6.dp.toPx()
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                            maskFilter = android.graphics.BlurMaskFilter(
                                glowBlurPx,
                                android.graphics.BlurMaskFilter.Blur.NORMAL
                            )
                        }
                    }

                    onDrawBehind {
                        val alpha = fiveOfFiveGlowAlpha.value.coerceIn(0f, 1f)
                        if (alpha > 0.005f) {
                            glowPaint.color = currentColors.icon.copy(alpha = 0.55f * alpha).toArgb()
                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawRoundRect(
                                    glowRect,
                                    glowRadius,
                                    glowRadius,
                                    glowPaint
                                )
                            }
                        }
                    }
                }
                .background(colors.grooveFill, grooveShape)
                .testTag("daily_prayers_groove")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(PRAYER_GROOVE_INNER_PADDING),
                verticalArrangement = Arrangement.spacedBy(PRAYER_CARD_GAP)
            ) {
                gridPairs.forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(PRAYER_CARD_GAP)
                    ) {
                        pair.forEach { prayer ->
                            val status = com.example.data.db.PrayerLogEntity.resolvePrayerStatus(
                                todayLog, prayer.name, prayer.timeMillis, todayStr, todayStr
                            )
                            val isCurrent = currentPrayerContext.currentPrayerName == prayer.name
                            val currentProgress = if (isCurrent) currentPrayerContext.progress else 0f

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            ) {
                                PrayerGridCard(
                                    prayer = prayer,
                                    status = status,
                                    onToggle = { onTogglePrayer(prayer.name) },
                                    onSetStatus = { s -> onSetPrayerStatus(prayer.name, s) },
                                    isFriday = isFriday,
                                    isCurrent = isCurrent,
                                    currentProgress = currentProgress,
                                    isReducedMotion = isReducedMotion,
                                    onShowUndoSnackbar = onShowUndoSnackbar,
                                    onShowMessageSnackbar = onShowMessageSnackbar,
                                    onOpenCardMenu = onOpenCardMenu,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                if (ishaPrayer != null) {
                    val status = com.example.data.db.PrayerLogEntity.resolvePrayerStatus(
                        todayLog, ishaPrayer.name, ishaPrayer.timeMillis, todayStr, todayStr
                    )
                    val isCurrent = currentPrayerContext.currentPrayerName == ishaPrayer.name
                    val currentProgress = if (isCurrent) currentPrayerContext.progress else 0f

                    PrayerGridCard(
                        prayer = ishaPrayer,
                        status = status,
                        onToggle = { onTogglePrayer(ishaPrayer.name) },
                        onSetStatus = { s -> onSetPrayerStatus(ishaPrayer.name, s) },
                        isFriday = isFriday,
                        isCurrent = isCurrent,
                        currentProgress = currentProgress,
                        isReducedMotion = isReducedMotion,
                        onShowUndoSnackbar = onShowUndoSnackbar,
                        onShowMessageSnackbar = onShowMessageSnackbar,
                        onOpenCardMenu = onOpenCardMenu,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 160.dp)
                    )
                }
            }

            // Shared recessed groove overlay (exact inner shading + light-only rim, no chip edge fades).
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .neumorphicGrooveOverlay(
                        colors = colors,
                        isDark = isDark,
                        cornerRadius = PRAYER_GROOVE_CORNER_RADIUS
                    )
            )
        }
    }
}

fun getActivePrayerGlowColor(prayerName: com.example.data.model.PrayerName, isFriday: Boolean = false): Color {
    if (prayerName == com.example.data.model.PrayerName.DHUHR && isFriday) {
        return Color(0xFF34D399) // Mint / Emerald Green
    }
    return when (prayerName) {
        com.example.data.model.PrayerName.FAJR -> Color(0xFF60A5FA)    // Soft Blue
        com.example.data.model.PrayerName.SUNRISE -> Color(0xFFFBBF24) // Golden Yellow
        com.example.data.model.PrayerName.DHUHR -> Color(0xFFFBBF24)   // Golden Yellow
        com.example.data.model.PrayerName.ASR -> Color(0xFFF97316)     // Amber-Orange
        com.example.data.model.PrayerName.MAGHRIB -> Color(0xFFF43F5E) // Rose
        com.example.data.model.PrayerName.ISHA -> Color(0xFF818CF8)    // Indigo-Violet
    }
}

data class PrayerProgressBarColors(
    val filledColor: Color,
    val trackColor: Color,
    val glowColor: Color
)

fun getPrayerProgressBarColors(prayerName: com.example.data.model.PrayerName, isFriday: Boolean = false): PrayerProgressBarColors {
    if (prayerName == com.example.data.model.PrayerName.DHUHR && isFriday) {
        return PrayerProgressBarColors(
            filledColor = Color(0xFF34D399), // Mint / Emerald Green
            trackColor = Color(0xFF064E3B).copy(alpha = 0.40f), // Dark emerald track
            glowColor = Color(0xFF6EE7B7) // Soft mint glow
        )
    }
    return when (prayerName) {
        com.example.data.model.PrayerName.FAJR -> PrayerProgressBarColors(
            filledColor = Color(0xFF60A5FA), // Luminous blue
            trackColor = Color(0xFF1E3A8A).copy(alpha = 0.35f),
            glowColor = Color(0xFF93C5FD)
        )
        com.example.data.model.PrayerName.SUNRISE -> PrayerProgressBarColors(
            filledColor = Color(0xFFFDBA74), // Warm sunrise amber
            trackColor = Color(0xFF7C2D12).copy(alpha = 0.35f),
            glowColor = Color(0xFFFED7AA)
        )
        com.example.data.model.PrayerName.DHUHR -> PrayerProgressBarColors(
            filledColor = Color(0xFFFBBF24), // Golden yellow
            trackColor = Color(0xFF78350F).copy(alpha = 0.35f),
            glowColor = Color(0xFFFDE68A)
        )
        com.example.data.model.PrayerName.ASR -> PrayerProgressBarColors(
            filledColor = Color(0xFFF97316), // Amber orange
            trackColor = Color(0xFF7C2D12).copy(alpha = 0.35f),
            glowColor = Color(0xFFFDBA74)
        )
        com.example.data.model.PrayerName.MAGHRIB -> PrayerProgressBarColors(
            filledColor = Color(0xFFFB7185), // Muted rose-pink
            trackColor = Color(0xFF881337).copy(alpha = 0.35f),
            glowColor = Color(0xFFFDA4AF)
        )
        com.example.data.model.PrayerName.ISHA -> PrayerProgressBarColors(
            filledColor = Color(0xFFA78BFA), // Indigo / violet
            trackColor = Color(0xFF312E81).copy(alpha = 0.35f),
            glowColor = Color(0xFFC4B5FD)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrayerGridCard(
    prayer: PrayerItem,
    status: com.example.data.model.PrayerStatus,
    onToggle: () -> Unit,
    onSetStatus: (com.example.data.model.PrayerStatus) -> Unit = {},
    isFriday: Boolean = false,
    isCurrent: Boolean = false,
    currentProgress: Float = 0f,
    isReducedMotion: Boolean = false,
    onShowUndoSnackbar: (message: String, onUndo: () -> Unit) -> Unit = { _, _ -> },
    onShowMessageSnackbar: (message: String) -> Unit = {},
    onOpenCardMenu: (PrayerCardMenuState) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = Color.semanticQuickChipGroove
    val isDark = isAppInDarkTheme()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val isVibrationEnabled = LocalVibrationEnabled.current
    val coroutineScope = rememberCoroutineScope()

    val nowMillis = System.currentTimeMillis()
    val isFutureByTime = nowMillis < prayer.timeMillis
    val isFuture = status == com.example.data.model.PrayerStatus.FUTURE || isFutureByTime

    val isPrayed = status == com.example.data.model.PrayerStatus.PRAYED
    val isMissed = status == com.example.data.model.PrayerStatus.MISSED
    val isLogged = isPrayed || isMissed

    val displayName = getPrayerDisplayName(prayer.name, isFriday)

    // Store card root bounds without triggering recomposition during scrolling.
    val cardBoundsRef = remember {
        object {
            var rect: Rect = Rect.Zero
        }
    }

    // Touch press feedback matching quick-action chips (scale 0.97, no ripple).
    val cardInteractionSource = remember { MutableInteractionSource() }
    val isPressed by cardInteractionSource.collectIsPressedAsState()

    val touchPressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (isReducedMotion) {
            snap()
        } else {
            tween(
                durationMillis = if (isPressed) {
                    QuickActionGrooveDefaults.PRESS_DOWN_DURATION_MS
                } else {
                    QuickActionGrooveDefaults.PRESS_RELEASE_DURATION_MS
                },
                easing = FastOutSlowInEasing
            )
        },
        label = "prayer_touch_press_${prayer.name.id}"
    )

    // Prayed / Missed inset state (0 = raised, 1 = inset) + fill blend over 280ms FastOutSlowInEasing.
    val stateInsetProgress by animateFloatAsState(
        targetValue = if (isLogged) 1f else 0f,
        animationSpec = if (isReducedMotion) {
            tween(durationMillis = 160)
        } else {
            tween(durationMillis = 280, easing = FastOutSlowInEasing)
        },
        label = "prayer_inset_${prayer.name.id}"
    )

    // Checkmark stroke draw-in over 250ms (initialized to current state so scrolling/tab switches never replay).
    val checkProgress = remember { Animatable(if (isPrayed) 1f else 0f) }
    LaunchedEffect(isPrayed) {
        val target = if (isPrayed) 1f else 0f
        if (checkProgress.value != target) {
            checkProgress.animateTo(
                targetValue = target,
                animationSpec = if (isReducedMotion) {
                    tween(durationMillis = 160)
                } else {
                    tween(durationMillis = 250, easing = FastOutSlowInEasing)
                }
            )
        }
    }

    // Tiny horizontal shake animation for locked future prayer taps (disabled in reduced motion).
    val shakeOffset = remember { Animatable(0f) }

    fun triggerFutureRestriction() {
        if (!isReducedMotion) {
            coroutineScope.launch {
                shakeOffset.animateTo(-10f, tween(50))
                shakeOffset.animateTo(10f, tween(50))
                shakeOffset.animateTo(-6f, tween(50))
                shakeOffset.animateTo(6f, tween(50))
                shakeOffset.animateTo(0f, tween(50))
            }
        }
        onShowMessageSnackbar("$displayName hasn't started yet")
    }

    fun triggerStatusChange(targetStatus: com.example.data.model.PrayerStatus) {
        val previousStatus = status
        if (targetStatus == previousStatus) return

        FiveLightHaptics.performLightTap(view, haptic, isVibrationEnabled)

        // Write to Personal Log immediately
        onSetStatus(targetStatus)

        // Messaging
        val msg = when (targetStatus) {
            com.example.data.model.PrayerStatus.PRAYED -> "$displayName marked as prayed"
            com.example.data.model.PrayerStatus.MISSED -> "$displayName marked as missed"
            com.example.data.model.PrayerStatus.NEEDS_INPUT -> {
                if (previousStatus == com.example.data.model.PrayerStatus.PRAYED) {
                    "$displayName unmarked"
                } else {
                    "$displayName reset"
                }
            }
            else -> "$displayName updated"
        }

        onShowUndoSnackbar(msg) {
            onSetStatus(previousStatus)
        }
    }

    fun handleTickTap() {
        if (isFuture) {
            triggerFutureRestriction()
            return
        }

        val targetStatus = when (status) {
            com.example.data.model.PrayerStatus.PRAYED -> com.example.data.model.PrayerStatus.NEEDS_INPUT
            com.example.data.model.PrayerStatus.NEEDS_INPUT,
            com.example.data.model.PrayerStatus.MISSED,
            com.example.data.model.PrayerStatus.FUTURE -> com.example.data.model.PrayerStatus.PRAYED
        }

        triggerStatusChange(targetStatus)
    }

    fun handleLongClick() {
        if (isFuture) {
            triggerFutureRestriction()
            return
        }

        FiveLightHaptics.performLightTap(view, haptic, isVibrationEnabled)

        onOpenCardMenu(
            PrayerCardMenuState(
                prayerName = prayer.name,
                displayName = displayName,
                currentStatus = status,
                anchorRectInRoot = cardBoundsRef.rect,
                onSelectStatus = { selected ->
                    triggerStatusChange(selected)
                }
            )
        )
    }

    // Current prayer highlight fade (no infinite pulse).
    val highlightProgress by animateFloatAsState(
        targetValue = if (isCurrent) 1f else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "grid_highlight_fade_${prayer.name.id}"
    )

    // Progressive fill animation (smooth interpolation of 30-second progress)
    val animatedProgress by animateFloatAsState(
        targetValue = if (isCurrent) currentProgress else 0f,
        animationSpec = if (isReducedMotion) snap() else tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "grid_fill_progress_${prayer.name.id}"
    )

    val cardShape = remember { RoundedCornerShape(PRAYER_CARD_CORNER_RADIUS) }
    val currentColors by rememberUpdatedState(colors)
    val currentStateInset by rememberUpdatedState(stateInsetProgress)
    val currentTouchPress by rememberUpdatedState(touchPressProgress)

    // Cached checkmark Path & PathMeasure for 250ms draw-in.
    val checkPath = remember { Path() }
    val checkDrawPath = remember { Path() }
    val checkPathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .onGloballyPositioned { coords ->
                cardBoundsRef.rect = coords.boundsInRoot()
            }
            // Keep alpha = 1f on this outer layer so Compose never clips outer blurred shadows.
            .graphicsLayer {
                val sinkScale = if (isReducedMotion) {
                    1f
                } else {
                    androidx.compose.ui.util.lerp(1f, QuickActionGrooveDefaults.PRESS_SCALE, currentTouchPress)
                }
                transformOrigin = TransformOrigin.Center
                scaleX = sinkScale
                scaleY = sinkScale
                translationX = shakeOffset.value
            }
            .neumorphicRaisedSurface(
                colors = colors,
                isDark = isDark,
                pressProgressProvider = {
                    if (isReducedMotion) currentStateInset else maxOf(currentStateInset, currentTouchPress)
                },
                cornerRadius = PRAYER_CARD_CORNER_RADIUS,
                fillColorProvider = {
                    lerp(currentColors.pillFill, currentColors.grooveFill, currentStateInset)
                }
            )
            .border(
                border = if (highlightProgress > 0.001f) {
                    BorderStroke(1.dp, colors.icon.copy(alpha = highlightProgress))
                } else {
                    BorderStroke(0.dp, Color.Transparent)
                },
                shape = cardShape
            )
            .clip(cardShape)
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = null,
                onClick = { handleTickTap() },
                onLongClick = { handleLongClick() }
            )
            .testTag("prayer_card_${prayer.name.id}")
    ) {
        // Upper-Right Progress Bar in colors.icon (track at 0.22 alpha), no rainbow colors, no pulse.
        if (isCurrent && highlightProgress > 0.001f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 20.dp, end = 20.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Canvas(
                    modifier = Modifier
                        .width(52.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                ) {
                    val w = size.width
                    val h = size.height
                    val cornerRadius = CornerRadius(h / 2f, h / 2f)

                    drawRoundRect(
                        color = colors.icon.copy(alpha = (0.22f * highlightProgress).coerceIn(0f, 1f)),
                        topLeft = Offset.Zero,
                        size = Size(w, h),
                        cornerRadius = cornerRadius
                    )

                    val filledWidth = w * animatedProgress.coerceIn(0f, 1f)
                    if (filledWidth > 0f) {
                        drawRoundRect(
                            color = colors.icon.copy(alpha = highlightProgress.coerceIn(0f, 1f)),
                            topLeft = Offset.Zero,
                            size = Size(filledWidth, h),
                            cornerRadius = cornerRadius
                        )
                    }
                }
            }
        }

        // Main Card Content Container
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HandDrawnSkyIcon(
                        prayerName = prayer.name,
                        isFriday = isFriday,
                        tint = colors.icon,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = Pair(displayName, getPrayerArabicName(prayer.name, isFriday)),
                    transitionSpec = {
                        fadeIn(tween(300, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(300, easing = FastOutSlowInEasing))
                    },
                    label = "grid_title_transition"
                ) { (dispName, arabicName) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = dispName,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.text
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = arabicName,
                            fontFamily = AmiriFont,
                            fontSize = 12.sp,
                            color = colors.text.copy(alpha = if (isDark) 0.75f else 0.62f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                AnimatedContent(
                    targetState = getPrayerPoeticSubtext(prayer.name, isFriday),
                    transitionSpec = {
                        fadeIn(tween(300, easing = FastOutSlowInEasing)) togetherWith fadeOut(tween(300, easing = FastOutSlowInEasing))
                    },
                    label = "grid_subtext_transition"
                ) { subtext ->
                    Text(
                        text = subtext,
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = colors.text.copy(alpha = if (isDark) 0.75f else 0.62f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom Row: Status Circle + Prayer Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val targetCircleOutline = when {
                    isPrayed -> Color.Transparent
                    isFuture -> colors.text.copy(alpha = if (isDark) 0.3f else 0.2f)
                    else -> colors.text.copy(alpha = if (isDark) 0.65f else 0.5f)
                }
                val targetCircleFill = if (isPrayed) colors.icon else Color.Transparent
                val animatedCircleFill by animateColorAsState(
                    targetValue = targetCircleFill,
                    animationSpec = if (isReducedMotion) tween(160) else tween(250, easing = FastOutSlowInEasing),
                    label = "grid_status_fill_${prayer.name.id}"
                )

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(animatedCircleFill)
                        .border(
                            border = if (isPrayed) {
                                BorderStroke(0.dp, Color.Transparent)
                            } else {
                                BorderStroke(1.5.dp, targetCircleOutline)
                            },
                            shape = CircleShape
                        )
                        .semantics {
                            contentDescription = when (status) {
                                com.example.data.model.PrayerStatus.PRAYED -> "$displayName prayed"
                                com.example.data.model.PrayerStatus.MISSED -> "$displayName missed"
                                com.example.data.model.PrayerStatus.FUTURE -> "$displayName upcoming"
                                com.example.data.model.PrayerStatus.NEEDS_INPUT -> "Mark $displayName as prayed"
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val currentCheckProgress = checkProgress.value.coerceIn(0f, 1f)
                    if (currentCheckProgress > 0.01f) {
                        Canvas(modifier = Modifier.size(16.dp)) {
                            checkPath.reset()
                            checkPath.moveTo(size.width * 0.18f, size.height * 0.52f)
                            checkPath.lineTo(size.width * 0.42f, size.height * 0.76f)
                            checkPath.lineTo(size.width * 0.84f, size.height * 0.28f)

                            checkPathMeasure.setPath(checkPath, false)
                            val totalLength = checkPathMeasure.length
                            checkDrawPath.reset()
                            checkPathMeasure.getSegment(0f, totalLength * currentCheckProgress, checkDrawPath, true)

                            drawPath(
                                path = checkDrawPath,
                                color = colors.pillFill.copy(
                                    alpha = if (isReducedMotion) currentCheckProgress else 1f
                                ),
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    } else if (isMissed) {
                        Text(
                            text = "!",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = colors.text
                        )
                    }
                }

                Text(
                    text = prayer.timeFormatted,
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = colors.text
                )
            }
        }
    }
}

@Composable
fun HandDrawnSkyIcon(
    prayerName: PrayerName,
    isFriday: Boolean = false,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    tint: Color? = null
) {
    val resolvedColor = tint ?: color
    Canvas(modifier = modifier.size(24.dp)) {
        val color = resolvedColor
        val w = size.width
        val h = size.height
        val stroke = Stroke(
            width = 2.1.dp.toPx(),
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round
        )

        when (prayerName) {
            PrayerName.FAJR, PrayerName.SUNRISE -> {
                // Fajr / Sunrise: Semicircle rising ABOVE horizontal horizon line + 3 upward radial rays
                val horizonY = h * 0.70f
                drawLine(color, Offset(w * 0.10f, horizonY), Offset(w * 0.90f, horizonY), strokeWidth = stroke.width, cap = stroke.cap)

                val sunRadius = w * 0.22f
                drawArc(
                    color = color,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.50f - sunRadius, horizonY - sunRadius),
                    size = Size(sunRadius * 2f, sunRadius * 2f),
                    style = stroke
                )

                // 3 Upward rays
                drawLine(color, Offset(w * 0.50f, horizonY - sunRadius - h * 0.08f), Offset(w * 0.50f, h * 0.20f), strokeWidth = stroke.width, cap = stroke.cap)
                drawLine(color, Offset(w * 0.32f, horizonY - sunRadius * 0.75f), Offset(w * 0.22f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
                drawLine(color, Offset(w * 0.68f, horizonY - sunRadius * 0.75f), Offset(w * 0.78f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
            }

            PrayerName.DHUHR -> {
                if (isFriday) {
                    // Jummah Mosque / Minaret Line-art
                    drawLine(color, Offset(w * 0.12f, h * 0.84f), Offset(w * 0.88f, h * 0.84f), strokeWidth = stroke.width, cap = stroke.cap)
                    val domePath = Path().apply {
                        moveTo(w * 0.30f, h * 0.84f)
                        lineTo(w * 0.30f, h * 0.54f)
                        cubicTo(w * 0.30f, h * 0.36f, w * 0.44f, h * 0.24f, w * 0.50f, h * 0.18f)
                        cubicTo(w * 0.56f, h * 0.24f, w * 0.70f, h * 0.36f, w * 0.70f, h * 0.54f)
                        lineTo(w * 0.70f, h * 0.84f)
                    }
                    drawPath(domePath, color, style = stroke)
                    drawLine(color, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.5f, h * 0.10f), strokeWidth = stroke.width, cap = stroke.cap)
                    val archDoorPath = Path().apply {
                        moveTo(w * 0.42f, h * 0.84f)
                        lineTo(w * 0.42f, h * 0.68f)
                        cubicTo(w * 0.42f, h * 0.58f, w * 0.58f, h * 0.58f, w * 0.58f, h * 0.68f)
                        lineTo(w * 0.58f, h * 0.84f)
                    }
                    drawPath(archDoorPath, color, style = stroke)
                    drawLine(color, Offset(w * 0.18f, h * 0.84f), Offset(w * 0.18f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
                    drawLine(color, Offset(w * 0.13f, h * 0.34f), Offset(w * 0.23f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
                    drawLine(color, Offset(w * 0.18f, h * 0.34f), Offset(w * 0.18f, h * 0.22f), strokeWidth = stroke.width, cap = stroke.cap)
                    drawLine(color, Offset(w * 0.82f, h * 0.84f), Offset(w * 0.82f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
                    drawLine(color, Offset(w * 0.77f, h * 0.34f), Offset(w * 0.87f, h * 0.34f), strokeWidth = stroke.width, cap = stroke.cap)
                    drawLine(color, Offset(w * 0.82f, h * 0.84f), Offset(w * 0.82f, h * 0.22f), strokeWidth = stroke.width, cap = stroke.cap)
                } else {
                    // Dhuhr: High noon sun — Central circle with 8 clean, evenly spaced, short radial rays
                    val sunRadius = w * 0.20f
                    val center = Offset(w * 0.50f, h * 0.50f)
                    drawCircle(color, radius = sunRadius, center = center, style = stroke)

                    val innerRayRadius = w * 0.29f
                    val outerRayRadius = w * 0.40f
                    for (i in 0 until 8) {
                        val angleRad = Math.toRadians(i * 45.0)
                        val cosA = kotlin.math.cos(angleRad).toFloat()
                        val sinA = kotlin.math.sin(angleRad).toFloat()
                        val start = Offset(center.x + cosA * innerRayRadius, center.y + sinA * innerRayRadius)
                        val end = Offset(center.x + cosA * outerRayRadius, center.y + sinA * outerRayRadius)
                        drawLine(color, start, end, strokeWidth = stroke.width, cap = stroke.cap)
                    }
                }
            }

            PrayerName.ASR -> {
                // Asr: Afternoon sun near horizon — A sun circle sitting cleanly JUST ABOVE a straight horizontal line
                val horizonY = h * 0.72f
                drawLine(color, Offset(w * 0.10f, horizonY), Offset(w * 0.90f, horizonY), strokeWidth = stroke.width, cap = stroke.cap)

                val sunRadius = w * 0.18f
                val sunCenter = Offset(w * 0.50f, horizonY - sunRadius - h * 0.05f)
                drawCircle(color, radius = sunRadius, center = sunCenter, style = stroke)

                // 3 short, soft afternoon rays around the upper arc
                val innerRayR = sunRadius + w * 0.07f
                val outerRayR = innerRayR + w * 0.09f
                val angles = listOf(-135.0, -90.0, -45.0)
                for (angleDeg in angles) {
                    val angleRad = Math.toRadians(angleDeg)
                    val cosA = kotlin.math.cos(angleRad).toFloat()
                    val sinA = kotlin.math.sin(angleRad).toFloat()
                    val start = Offset(sunCenter.x + cosA * innerRayR, sunCenter.y + sinA * innerRayR)
                    val end = Offset(sunCenter.x + cosA * outerRayR, sunCenter.y + sinA * outerRayR)
                    drawLine(color, start, end, strokeWidth = stroke.width, cap = stroke.cap)
                }
            }

            PrayerName.MAGHRIB -> {
                // Maghrib: Sunset — Semicircle setting/dipping BELOW a straight horizontal horizon line
                val horizonY = h * 0.52f
                drawLine(color, Offset(w * 0.10f, horizonY), Offset(w * 0.90f, horizonY), strokeWidth = stroke.width, cap = stroke.cap)

                val sunRadius = w * 0.22f
                drawArc(
                    color = color,
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.50f - sunRadius, horizonY - sunRadius),
                    size = Size(sunRadius * 2f, sunRadius * 2f),
                    style = stroke
                )

                // 3 short setting rays pointing down/outward around the bottom arc
                val rayLen = w * 0.09f
                val angles = listOf(45.0, 90.0, 135.0)
                for (angleDeg in angles) {
                    val angleRad = Math.toRadians(angleDeg)
                    val cosA = kotlin.math.cos(angleRad).toFloat()
                    val sinA = kotlin.math.sin(angleRad).toFloat()
                    val start = Offset(w * 0.50f + cosA * (sunRadius + w * 0.06f), horizonY + sinA * (sunRadius + h * 0.06f))
                    val end = Offset(start.x + cosA * rayLen, start.y + sinA * rayLen)
                    drawLine(color, start, end, strokeWidth = stroke.width, cap = stroke.cap)
                }
            }

            PrayerName.ISHA -> {
                // Isha: Solid, substantial filled white crescent moon silhouette, centered in 24dp canvas
                val crescentPath = Path().apply {
                    moveTo(w * 0.70f, h * 0.14f)
                    cubicTo(
                        w * 0.26f, h * 0.22f,
                        w * 0.26f, h * 0.78f,
                        w * 0.70f, h * 0.86f
                    )
                    cubicTo(
                        w * 0.48f, h * 0.70f,
                        w * 0.48f, h * 0.30f,
                        w * 0.70f, h * 0.14f
                    )
                    close()
                }
                drawPath(crescentPath, color, style = androidx.compose.ui.graphics.drawscope.Fill)
            }
        }
    }
}

@Composable
fun RightNowCard(
    item: RightNowItem,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .prayerCardDarkEdge(isDark = isDark, cornerRadius = 20.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) Color.Transparent else MaterialTheme.colorScheme.surface,
        border = if (isDark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "RIGHT NOW",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = item.subtitle,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = if (isDark) Color(0xFFA8A8A2) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = item.description,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = if (isDark) Color(0xFFA8A8A2) else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    onClick = onActionClick,
                    shape = CircleShape,
                    color = if (isDark) Color(0xFF3A3845) else MaterialTheme.colorScheme.primary
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.actionText,
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onPrimary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NaflPrayersSection(
    naflPrayerItems: List<NaflPrayerItem>,
    onOpenEvidence: (NaflType) -> Unit,
    modifier: Modifier = Modifier
) {
    if (naflPrayerItems.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Nafl Prayers",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = "Recommended, not obligatory",
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val isDark = com.example.ui.theme.isAppInDarkTheme()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .prayerCardDarkEdge(isDark = isDark, cornerRadius = 18.dp),
            shape = RoundedCornerShape(18.dp),
            color = if (isDark) Color.Transparent else MaterialTheme.colorScheme.surface,
            border = if (isDark) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                naflPrayerItems.forEachIndexed { index, item ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    NaflPrayerRow(
                        item = item,
                        onOpenEvidence = { onOpenEvidence(item.type) }
                    )
                }
            }
        }
    }
}

@Composable
fun NaflPrayerRow(
    item: NaflPrayerItem,
    onOpenEvidence: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item.type.displayName.take(1),
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.type.displayName,
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(
                        onClick = onOpenEvidence,
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Evidence & Scholarly Note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                val now = System.currentTimeMillis()
                val isEnded = item.endMillis in 1..<now
                val subtitle = if (isEnded) {
                    "That window has ended. Another opportunity comes tomorrow."
                } else {
                    item.type.defaultSubtitle
                }

                Text(
                    text = subtitle,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = if (isEnded) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f) else (if (isDark) Color(0xFFA8A8A2) else LightMutedText)
                )
            }
        }

        Text(
            text = item.timeFormatted,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = if (item.isCurrentWindow) (if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.primary) else (if (isDark) Color(0xFFA8A8A2) else LightMutedText)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NaflEvidenceModalBottomSheet(
    naflType: NaflType,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = naflType.evidenceTitle,
                        fontFamily = SerifHeaderFont,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = naflType.arabicName,
                        fontFamily = AmiriFont,
                        fontSize = 18.sp,
                        color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

            Text(
                text = naflType.description,
                fontFamily = SpaceGrotesk,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFF17161D) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = if (com.example.ui.theme.isAppInDarkTheme()) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HADITH / TEXT REFERENCE",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        letterSpacing = 1.sp,
                        color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = naflType.referenceText,
                        fontFamily = SpaceGrotesk,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Grading: ${naflType.gradingText}",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!naflType.scholarlyNote.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "SCHOLARLY NOTE",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp,
                            color = if (isAppInDarkTheme()) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = naflType.scholarlyNote,
                            fontFamily = SpaceGrotesk,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}


@Composable
fun HeroCountdownDisplay(
    countdown: androidx.compose.runtime.State<String>,
    isUrgent: Boolean,
    urgencyBaseScaleState: androidx.compose.runtime.State<Float>,
    heartbeatPulseState: androidx.compose.runtime.State<Float>,
    maxWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "PRAYER IN",
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )
        val cleanCountdown = countdown.value.removePrefix("-")
        val parts = cleanCountdown.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val hoursStr = parts.getOrNull(0) ?: "00"
        val minutesStr = parts.getOrNull(1) ?: "00"
        val secondsStr = parts.getOrNull(2) ?: cleanCountdown

        val showHours = h > 0
        val showMinutes = h > 0 || m > 0

        val density = androidx.compose.ui.platform.LocalDensity.current
        val textMeasurer = androidx.compose.ui.text.rememberTextMeasurer()
        val fontWeight = if (isUrgent) FontWeight.ExtraBold else FontWeight.Bold
        val templateText = when {
            showHours -> "00:00:00"
            showMinutes -> "00:00"
            else -> "00"
        }
        // Keep headroom for the 1.06 * 1.025 urgency heartbeat pulse when <= 15 min (MM:SS / SS).
        val scaleHeadroom = if (showHours) 1.0f else 1.09f

        val digitFontSize = remember(maxWidth, templateText, fontWeight, density.fontScale, scaleHeadroom) {
            if (maxWidth == androidx.compose.ui.unit.Dp.Unspecified) {
                32.sp
            } else {
                val maxWidthPx = with(density) { maxWidth.toPx() } / scaleHeadroom
                val baseWidthPx = textMeasurer.measure(
                    text = templateText,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = SpaceGrotesk,
                        fontWeight = fontWeight,
                        fontSize = 32.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1,
                    softWrap = false
                ).size.width.toFloat()
                if (baseWidthPx > maxWidthPx && baseWidthPx > 0f) {
                    var candidateSp = (32f * (maxWidthPx / baseWidthPx)).coerceIn(12f, 32f)
                    while (candidateSp > 12f) {
                        val measured = textMeasurer.measure(
                            text = templateText,
                            style = androidx.compose.ui.text.TextStyle(
                                fontFamily = SpaceGrotesk,
                                fontWeight = fontWeight,
                                fontSize = candidateSp.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            maxLines = 1,
                            softWrap = false
                        ).size.width
                        if (measured <= maxWidthPx) break
                        candidateSp -= 0.5f
                    }
                    candidateSp.sp
                } else {
                    32.sp
                }
            }
        }

        val digitStyle = androidx.compose.ui.text.TextStyle(
            fontFamily = SpaceGrotesk,
            fontWeight = fontWeight,
            fontSize = digitFontSize,
            fontFeatureSettings = "tnum",
            color = MaterialTheme.colorScheme.onSurface
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.graphicsLayer {
                val totalCountdownScale = urgencyBaseScaleState.value * heartbeatPulseState.value
                scaleX = totalCountdownScale
                scaleY = totalCountdownScale
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
        ) {
            AnimatedVisibility(
                visible = showHours,
                enter = fadeIn(tween(400)) + expandHorizontally(tween(400), expandFrom = Alignment.Start),
                exit = fadeOut(tween(400)) + shrinkHorizontally(tween(400), shrinkTowards = Alignment.Start)
            ) {
                Text(
                    text = "$hoursStr:",
                    style = digitStyle,
                    maxLines = 1,
                    softWrap = false
                )
            }
            AnimatedVisibility(
                visible = showMinutes,
                enter = fadeIn(tween(400)) + expandHorizontally(tween(400), expandFrom = Alignment.Start),
                exit = fadeOut(tween(400)) + shrinkHorizontally(tween(400), shrinkTowards = Alignment.Start)
            ) {
                Text(
                    text = "$minutesStr:",
                    style = digitStyle,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Text(
                text = secondsStr,
                style = digitStyle,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
