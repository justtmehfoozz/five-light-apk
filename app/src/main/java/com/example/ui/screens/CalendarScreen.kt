package com.example.ui.screens

import androidx.compose.ui.res.stringResource
import com.example.R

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


import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.example.data.model.HijriDate
import com.example.data.model.IslamicDateState
import com.example.data.model.IslamicEvent
import com.example.data.repository.IslamicDateRepository
import com.example.data.util.HijriCalc
import com.example.data.util.MoonPhaseCalculator
import com.example.ui.components.MoonPhaseIndicatorRow
import com.example.ui.components.PageHeader
import com.example.ui.theme.ArabicText
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextOverflow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as JavaTimeTextStyle
import kotlin.math.abs

private val HERO_GREGORIAN_DATE_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

@Composable
fun CalendarScreen(
    hijriDate: HijriDate,
    islamicDateState: IslamicDateState = remember(hijriDate) {
        IslamicDateRepository.getInstance().getCurrentIslamicDateState()
    },
    hijriAdjustment: Int = islamicDateState.hijriAdjustment,
    onUpdateHijriAdjustment: (Int) -> Unit = {},
    hasSavedLocation: Boolean = true,
    is24Hour: Boolean = false,
    getMaghribMillisForDate: (LocalDate) -> Long? = { date ->
        IslamicDateRepository.getInstance().getMaghribMillisForDate(date)
    },
    modifier: Modifier = Modifier
) {
    // Real-time astronomical Moon Phase calculated from current date & time, refreshed periodically
    var liveMoonPhase by remember {
        mutableStateOf(MoonPhaseCalculator.calculateMoonPhase(System.currentTimeMillis()))
    }

    // Continuous real-time periodic update while CalendarScreen is active (refreshes every 60 seconds)
    LaunchedEffect(Unit) {
        liveMoonPhase = MoonPhaseCalculator.calculateMoonPhase(System.currentTimeMillis())
        while (true) {
            delay(60_000L)
            liveMoonPhase = MoonPhaseCalculator.calculateMoonPhase(System.currentTimeMillis())
        }
    }

    val todayGregorian = hijriDate.gregorianDateString.ifEmpty {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }

    val cardBg = Color.semanticSurface
    val cardBorder = Color.semanticBorder

    val context = LocalContext.current
    val isReducedMotion = remember(context) {
        try {
            val transitionScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.TRANSITION_ANIMATION_SCALE,
                1.0f
            )
            val animatorScale = android.provider.Settings.Global.getFloat(
                context.contentResolver,
                android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
            transitionScale == 0f || animatorScale == 0f
        } catch (_: Exception) {
            false
        }
    }

    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }

    // Anchor pager center to initial Hijri month; survives configuration changes cleanly
    val baseMonthIndex = rememberSaveable { hijriMonthIndex(hijriDate.year, hijriDate.monthNumber) }
    val pagerState = rememberPagerState(
        initialPage = CALENDAR_PAGER_CENTER,
        pageCount = { CALENDAR_PAGER_COUNT }
    )
    val viewedMonthIndex by remember {
        derivedStateOf { baseMonthIndex + (pagerState.currentPage - CALENDAR_PAGER_CENTER) }
    }
    val viewedMonth by remember { derivedStateOf { hijriMonthFromIndex(viewedMonthIndex) } }
    val viewedYear by remember { derivedStateOf { hijriYearFromIndex(viewedMonthIndex) } }

    // Selected date state (independent from device today)
    var selectedDay by rememberSaveable { mutableIntStateOf(hijriDate.day) }
    var selectedMonth by rememberSaveable { mutableIntStateOf(hijriDate.monthNumber) }
    var selectedYear by rememberSaveable { mutableIntStateOf(hijriDate.year) }

    // Precalculate days until for all key Islamic events using unified method & adjustment
    val daysUntilEvents = remember(hijriDate, hijriAdjustment) {
        HijriCalc.getDaysUntilAllEvents(
            currentHijriDate = hijriDate,
            method = hijriDate.method,
            customOffsetDays = hijriAdjustment
        )
    }

    var showDayDetailSheet by remember { mutableStateOf(false) }
    var showAdjustSheet by remember { mutableStateOf(false) }
    var showKeySheet by remember { mutableStateOf(false) }
    var popupEvents by remember { mutableStateOf<List<IslamicEvent>>(emptyList()) }
    var showPopup by remember { mutableStateOf(false) }
    var timerJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val coroutineScope = rememberCoroutineScope()
    val firstDayOfWeek = DayOfWeek.SUNDAY
    val weekDays = remember(firstDayOfWeek) { calendarWeekDays(firstDayOfWeek) }
    val accentTintColor = if (isDark) HeroAccentTintDark else Color.semanticPrimaryAccent

    LaunchedEffect(pagerState.isScrollInProgress) {
        if (pagerState.isScrollInProgress && showPopup) {
            showPopup = false
            timerJob?.cancel()
        }
    }

    val calendarListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    LazyColumn(
        state = calendarListState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header Section
        item {
            PageHeader(
                title = "Islamic Calendar",
                subtitle = todayGregorian,
                horizontalPadding = 0.dp
            )
        }

        // Hijri Hero Date Card (tune icon + adjusted chip + Gregorian/Maghrib line)
        item {
            val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
            val adjustmentChipLabel = HijriCalc.formatAdjustmentLabel(hijriAdjustment)
            val heroChipBg = if (isDark) Color.semanticControl else Color.semanticSurfaceElevated
            val heroGregorianLine = remember(islamicDateState.gregorianDate, islamicDateState.isAfterMaghrib) {
                val formatted = islamicDateState.gregorianDate.format(HERO_GREGORIAN_DATE_FMT)
                if (islamicDateState.isAfterMaghrib) "Began at Maghrib \u00B7 $formatted" else formatted
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hijri_date_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.semanticSurface),
                border = BorderStroke(1.dp, Color.semanticBorder)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (adjustmentChipLabel != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = heroChipBg,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 16.dp, top = 14.dp)
                        ) {
                            Text(
                                text = adjustmentChipLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                color = Color.semanticSecondaryText,
                                maxLines = 1,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("calendar_adjusted_chip")
                            )
                        }
                    }

                    IconButton(
                        onClick = { showAdjustSheet = true },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .testTag("calendar_adjust_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Hijri date adjustment",
                            tint = Color.semanticMutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ArabicText(
                            text = "${hijriDate.monthArabic} ${hijriDate.year} هـ",
                            fontSize = 30.sp,
                            color = Color.semanticSecondaryText
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = HijriCalc.formatHijriString(hijriDate),
                            style = MaterialTheme.typography.headlineLarge.copy(fontFamily = SerifHeaderFont),
                            color = if (isDark) Color(0xFFFFFFFF) else MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        AnimatedContent(
                            targetState = heroGregorianLine,
                            transitionSpec = {
                                val dur = if (isReducedMotion) 100 else 200
                                fadeIn(tween(dur, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(dur, easing = FastOutSlowInEasing))
                            },
                            label = "hero_gregorian_line_transition"
                        ) { line ->
                            Text(
                                text = line,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                color = Color.semanticSecondaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("hero_gregorian_date_line")
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.semanticPrimaryAccent.copy(alpha = 0.15f)
                        ) {
                            val statusText = if (hijriDate.isAfterMaghrib) "Today • After Maghrib" else "Today"
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.semanticPrimaryAccent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(top = 16.dp, bottom = 14.dp),
                            color = Color.semanticBorder.copy(alpha = 0.6f)
                        )

                        MoonPhaseIndicatorRow(
                            moonPhase = liveMoonPhase,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Hijri Month Grid Card (tight padding, dynamic 5/6-row height, compact header)
        item {
            val navigateToToday: () -> Unit = {
                showPopup = false
                timerJob?.cancel()
                val targetIdx = hijriMonthIndex(hijriDate.year, hijriDate.monthNumber)
                val targetPage = (CALENDAR_PAGER_CENTER + (targetIdx - baseMonthIndex))
                    .coerceIn(0, CALENDAR_PAGER_COUNT - 1)
                selectedDay = hijriDate.day
                selectedMonth = hijriDate.monthNumber
                selectedYear = hijriDate.year
                coroutineScope.launch {
                    val dist = abs(targetPage - pagerState.currentPage)
                    if (dist > 2 && !isReducedMotion) {
                        val adjacent = if (targetPage > pagerState.currentPage) targetPage - 1 else targetPage + 1
                        pagerState.scrollToPage(adjacent)
                    }
                    pagerState.animateScrollToPage(
                        page = targetPage,
                        animationSpec = tween(
                            durationMillis = if (isReducedMotion) 100 else 450,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                border = BorderStroke(1.dp, cardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp)
                ) {
                    val isViewingCurrentMonth = (viewedMonth == hijriDate.monthNumber && viewedYear == hijriDate.year)

                    // Compact header: left-aligned month title + Arabic name, right-aligned (i) & 44dp arrows
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedContent(
                                targetState = Pair(viewedMonth, viewedYear),
                                transitionSpec = {
                                    val dur = if (isReducedMotion) 100 else 200
                                    fadeIn(tween(dur, easing = FastOutSlowInEasing)) togetherWith
                                        fadeOut(tween(dur, easing = FastOutSlowInEasing))
                                },
                                label = "MonthTitleTransition",
                                modifier = Modifier.weight(1f)
                            ) { (month, year) ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "${HijriCalc.getMonthNameEn(month)} $year",
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.semanticPrimaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = HijriCalc.getMonthNameAr(month),
                                        fontSize = 12.sp,
                                        color = Color.semanticMutedText,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable { showKeySheet = true }
                                        .testTag("calendar_key_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "Calendar key",
                                        tint = Color.semanticMutedText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                val interactionSourceLeft = remember { MutableInteractionSource() }
                                val isPressedLeft by interactionSourceLeft.collectIsPressedAsState()
                                val scaleLeft = animateFloatAsState(
                                    targetValue = if (isPressedLeft && !isReducedMotion) 0.94f else 1f,
                                    animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
                                    label = "prev_month_scale"
                                )
                                val tintLeft by animateColorAsState(
                                    targetValue = if (isPressedLeft) accentTintColor else MaterialTheme.colorScheme.onSurface,
                                    animationSpec = tween(150),
                                    label = "prev_month_tint"
                                )

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            scaleX = scaleLeft.value
                                            scaleY = scaleLeft.value
                                        }
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = interactionSourceLeft,
                                            indication = androidx.compose.material3.ripple(bounded = true, radius = 22.dp)
                                        ) {
                                            showPopup = false
                                            timerJob?.cancel()
                                            val targetPage = (pagerState.currentPage - 1).coerceAtLeast(0)
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = targetPage,
                                                    animationSpec = tween(
                                                        durationMillis = if (isReducedMotion) 100 else 320,
                                                        easing = FastOutSlowInEasing
                                                    )
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronLeft,
                                        contentDescription = stringResource(R.string.action_back),
                                        tint = tintLeft,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                val interactionSourceRight = remember { MutableInteractionSource() }
                                val isPressedRight by interactionSourceRight.collectIsPressedAsState()
                                val scaleRight = animateFloatAsState(
                                    targetValue = if (isPressedRight && !isReducedMotion) 0.94f else 1f,
                                    animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
                                    label = "next_month_scale"
                                )
                                val tintRight by animateColorAsState(
                                    targetValue = if (isPressedRight) accentTintColor else MaterialTheme.colorScheme.onSurface,
                                    animationSpec = tween(150),
                                    label = "next_month_tint"
                                )

                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            scaleX = scaleRight.value
                                            scaleY = scaleRight.value
                                        }
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = interactionSourceRight,
                                            indication = androidx.compose.material3.ripple(bounded = true, radius = 22.dp)
                                        ) {
                                            showPopup = false
                                            timerJob?.cancel()
                                            val targetPage = (pagerState.currentPage + 1).coerceAtMost(CALENDAR_PAGER_COUNT - 1)
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(
                                                    page = targetPage,
                                                    animationSpec = tween(
                                                        durationMillis = if (isReducedMotion) 100 else 320,
                                                        easing = FastOutSlowInEasing
                                                    )
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = stringResource(R.string.action_next),
                                        tint = tintRight,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Gregorian span line with Today pill + chevron at trailing end when off-month
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AnimatedContent(
                                targetState = Pair(viewedMonth, viewedYear),
                                transitionSpec = {
                                    val dur = if (isReducedMotion) 100 else 200
                                    fadeIn(tween(dur, easing = FastOutSlowInEasing)) togetherWith
                                        fadeOut(tween(dur, easing = FastOutSlowInEasing))
                                },
                                label = "MonthSpanTransition",
                                modifier = Modifier.weight(1f)
                            ) { (month, year) ->
                                val gregorianSpan = remember(year, month, hijriDate.method, hijriAdjustment) {
                                    HijriCalc.getGregorianSpanForHijriMonth(year, month, hijriDate.method, hijriAdjustment)
                                }
                                Text(
                                    text = gregorianSpan,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    color = Color.semanticMutedText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("calendar_gregorian_span")
                                )
                            }

                            AnimatedVisibility(
                                visible = !isViewingCurrentMonth,
                                enter = if (isReducedMotion) {
                                    fadeIn(tween(100))
                                } else {
                                    fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                                        scaleIn(initialScale = 0.9f, animationSpec = tween(200, easing = FastOutSlowInEasing))
                                },
                                exit = if (isReducedMotion) {
                                    fadeOut(tween(100))
                                } else {
                                    fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                        scaleOut(targetScale = 0.9f, animationSpec = tween(200, easing = FastOutSlowInEasing))
                                }
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = navigateToToday)
                                        .testTag("calendar_today_chip"),
                                    shape = RoundedCornerShape(50),
                                    color = accentTintColor.copy(alpha = if (isDark) 0.16f else 0.12f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                    ) {
                                        Text(
                                            text = "Today",
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = accentTintColor,
                                            maxLines = 1
                                        )
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = accentTintColor,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Weekday headers (uniform muted style — no Friday highlight)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        weekDays.forEach { dayOfWeek ->
                            val shortLetter = remember(dayOfWeek) {
                                dayOfWeek.getDisplayName(JavaTimeTextStyle.NARROW, Locale.ENGLISH)
                            }
                            val fullName = remember(dayOfWeek) {
                                dayOfWeek.getDisplayName(JavaTimeTextStyle.FULL, Locale.ENGLISH)
                            }
                            Text(
                                text = shortLetter,
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.semanticMutedText,
                                modifier = Modifier
                                    .weight(1f)
                                    .semantics { contentDescription = fullName },
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // HorizontalPager Month Grid (dynamic 5/6-row height, draw-phase overlays, staggered row settle)
                    CalendarMonthPager(
                        pagerState = pagerState,
                        baseMonthIndex = baseMonthIndex,
                        initialPage = CALENDAR_PAGER_CENTER,
                        hijriToday = hijriDate,
                        gregorianToday = islamicDateState.gregorianDate,
                        hijriAdjustment = hijriAdjustment,
                        selectedYear = selectedYear,
                        selectedMonth = selectedMonth,
                        selectedDay = selectedDay,
                        isDark = isDark,
                        isReducedMotion = isReducedMotion,
                        firstDayOfWeek = firstDayOfWeek,
                        onDayTap = { year, month, dayNum ->
                            selectedDay = dayNum
                            selectedMonth = month
                            selectedYear = year
                            if (showPopup) {
                                showPopup = false
                                timerJob?.cancel()
                            }
                            showDayDetailSheet = true
                        },
                        onDayLongPress = { year, month, dayNum, events ->
                            selectedDay = dayNum
                            selectedMonth = month
                            selectedYear = year
                            timerJob?.cancel()
                            popupEvents = events
                            showPopup = true
                            timerJob = coroutineScope.launch {
                                delay(3500)
                                showPopup = false
                            }
                        }
                    )
                }
            }
        }

        // Daily Wisdom & Reflection Card
        item {
            val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.semanticSurface),
                border = BorderStroke(1.dp, Color.semanticBorder)
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = Color.semanticPrimaryAccent,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Daily Reflection",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFFFFF)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "\"Unquestionably, by the remembrance of Allah do hearts find rest.\" (Surah Ar-Ra'd 13:28)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = SerifHeaderFont),
                            color = if (isDark) Color.semanticSecondaryText else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Key Islamic Events Header
        item {
            val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
            Text(
                text = "Key Islamic Dates",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = SerifHeaderFont),
                color = Color.semanticPrimaryText
            )
        }

        // Part 1 & Part 5: Events List with Countdown Chips & Ramadan Proximity
        items(HijriCalc.KEY_ISLAMIC_EVENTS, key = { it.title }) { event ->
            val daysUntil = daysUntilEvents[event.title] ?: 0
            IslamicEventCard(
                event = event,
                daysUntil = daysUntil
            )
        }

        item {
            Spacer(modifier = Modifier.height(140.dp))
        }
    }

    if (showPopup && popupEvents.isNotEmpty()) {
        Popup(
            alignment = Alignment.Center,
            onDismissRequest = { 
                showPopup = false
                timerJob?.cancel()
            },
            properties = PopupProperties(focusable = true)
        ) {
            var animatedVisible by remember { mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) {
                animatedVisible = true
            }

            AnimatedVisibility(
                visible = animatedVisible,
                enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)),
                exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(180))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = { 
                                showPopup = false
                                timerJob?.cancel()
                            })
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .padding(28.dp)
                            .border(
                                width = 1.dp,
                                color = Color.semanticBorder,
                                shape = RoundedCornerShape(24.dp)
                            ),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.semanticSurfaceElevated
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            popupEvents.forEachIndexed { index, event ->
                                if (index > 0) {
                                    androidx.compose.material3.HorizontalDivider(
                                        color = Color.semanticBorder
                                    )
                                }
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = event.title,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = Color.semanticPrimaryText,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${event.hijriDay} ${event.hijriMonthName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.semanticSecondaryText,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        ArabicText(
                                            text = event.arabicTitle,
                                            fontSize = 20.sp,
                                            color = if (isDark) Color.semanticPrimaryText else MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = event.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.semanticSecondaryText,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDayDetailSheet) {
        val selectedMonthNameEn = HijriCalc.getMonthNameEn(selectedMonth)
        val eventsForSelected = HijriCalc.KEY_ISLAMIC_EVENTS.filter {
            (it.hijriMonthNumber == selectedMonth || it.hijriMonthName.equals(selectedMonthNameEn, ignoreCase = true)) && it.hijriDay == selectedDay
        }
        CalendarDayDetailSheet(
            hijriYear = selectedYear,
            hijriMonth = selectedMonth,
            hijriDay = selectedDay,
            hijriToday = hijriDate,
            islamicDateState = islamicDateState,
            adjustmentDays = hijriAdjustment,
            events = eventsForSelected,
            hasSavedLocation = hasSavedLocation,
            is24Hour = is24Hour,
            getMaghribMillisForDate = getMaghribMillisForDate,
            onDismiss = { showDayDetailSheet = false }
        )
    }

    if (showAdjustSheet) {
        CalendarAdjustmentSheet(
            currentOffset = hijriAdjustment,
            onSelectOffset = { newOffset ->
                onUpdateHijriAdjustment(newOffset)
            },
            onDismiss = { showAdjustSheet = false }
        )
    }

    if (showKeySheet) {
        CalendarKeySheet(
            isDark = isDark,
            onDismiss = { showKeySheet = false }
        )
    }
}

@Composable
fun IslamicEventCard(
    event: IslamicEvent,
    daysUntil: Int,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }
    val isRamadanBegins = event.title == "Ramadan Begins"
    val isRamadanApproaching = isRamadanBegins && daysUntil in 0..30

    // Continuous proximity intensity for Ramadan: 0f (at 30 days) to 1f (at 0 days)
    val proximityIntensity = if (isRamadanApproaching) {
        ((30 - daysUntil) / 30f).coerceIn(0f, 1f)
    } else {
        0f
    }

    val ramadanGreen = Color.semanticSuccess
    val normalBorderColor = Color.semanticBorder
    val normalCardBg = Color.semanticSurface

    // Part 5.3: Soft green border with continuous proximity intensity
    val cardBorderColor = if (isRamadanApproaching) {
        val borderAlpha = (0.28f + 0.52f * proximityIntensity).coerceIn(0f, 0.85f)
        ramadanGreen.copy(alpha = borderAlpha)
    } else {
        normalBorderColor
    }

    val cardBorderWidth = if (isRamadanApproaching) {
        (1.dp + (0.5.dp * proximityIntensity))
    } else {
        1.dp
    }

    // Part 5.4: Optional subtle background tint
    val bgTintAlpha = if (isRamadanApproaching) {
        (0.02f + 0.05f * proximityIntensity).coerceIn(0f, 0.07f)
    } else {
        0f
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = normalCardBg),
        border = BorderStroke(cardBorderWidth, cardBorderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isRamadanApproaching) {
                        Modifier.background(ramadanGreen.copy(alpha = bgTintAlpha))
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isRamadanApproaching) {
                            ramadanGreen.copy(alpha = 0.12f + (0.08f * proximityIntensity))
                        } else if (isDark) {
                            Color.semanticSurfaceElevated
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${event.hijriDay}",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = SerifHeaderFont),
                                color = if (isRamadanApproaching) {
                                    Color.semanticSuccess
                                } else if (isDark) {
                                    Color.semanticPrimaryText
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            Text(
                                text = event.hijriMonthName.take(3),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isRamadanApproaching) {
                                    Color.semanticSuccess
                                } else if (isDark) {
                                    Color.semanticSecondaryText
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.semanticPrimaryText,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = event.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.semanticSecondaryText
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Right Column: Arabic Title + Part 1 & 5 Countdown Chip
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.Center
                ) {
                    ArabicText(
                        text = event.arabicTitle,
                        fontSize = 18.sp,
                        color = if (isRamadanApproaching) {
                            Color.semanticSuccess
                        } else if (isDark) {
                            Color(0xFFB0B0AA)
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val chipBg = when {
                        isRamadanApproaching -> ramadanGreen.copy(alpha = 0.12f + (0.10f * proximityIntensity))
                        daysUntil == 0 -> if (isDark) Color.semanticPrimaryAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        else -> Color.semanticPrimaryAccent.copy(alpha = 0.08f)
                    }

                    val chipTextColor = when {
                        isRamadanApproaching -> Color.semanticSuccess
                        daysUntil == 0 -> Color.semanticPrimaryAccent
                        else -> Color.semanticPrimaryAccent
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = chipBg
                    ) {
                        Text(
                            text = HijriCalc.formatDaysUntil(daysUntil),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = SpaceGrotesk,
                            fontSize = 11.sp,
                            fontWeight = if (daysUntil == 0 || isRamadanApproaching) FontWeight.SemiBold else FontWeight.Medium,
                            color = chipTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
