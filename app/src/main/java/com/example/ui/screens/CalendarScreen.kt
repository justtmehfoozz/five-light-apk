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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.ui.components.MoonPhaseCompactLine
import com.example.ui.theme.ArabicText
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.ui.unit.Dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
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
    topContentPadding: Dp = 0.dp,
    hazeState: HazeState? = null,
    showAdjustSheet: Boolean = false,
    onDismissAdjustSheet: () -> Unit = {},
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

    // Theme-safe readable accent (#8D6B1E in light mode, light lavender tint in dark mode; never #494556 for text/lines on black)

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
    var expandedEventTitle by rememberSaveable { mutableStateOf<String?>(null) }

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

    val isViewingCurrentMonth = (viewedMonth == hijriDate.monthNumber && viewedYear == hijriDate.year)
    val isSelectedToday = (selectedYear == hijriDate.year && selectedMonth == hijriDate.monthNumber && selectedDay == hijriDate.day)
    val showTodayButton = !(isViewingCurrentMonth && isSelectedToday)

    LazyColumn(
        state = calendarListState,
        contentPadding = PaddingValues(top = topContentPadding, bottom = 140.dp),
        modifier = modifier
            .fillMaxSize()
            .then(if (hazeState != null) Modifier.haze(state = hazeState) else Modifier)
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(32.dp)
    ) {
        // Top Section + Calendar Section grouped so the fixed Today slot stays tight above the month row
        item {
            val adjustmentChipLabel = HijriCalc.formatAdjustmentLabel(hijriAdjustment)
            val heroGregorianLine = remember(islamicDateState.gregorianDate, islamicDateState.isAfterMaghrib) {
                val formatted = islamicDateState.gregorianDate.format(HERO_GREGORIAN_DATE_FMT)
                if (islamicDateState.isAfterMaghrib) "Began at Maghrib \u00B7 $formatted" else formatted
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("hijri_date_card"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (adjustmentChipLabel != null) {
                        Text(
                            text = adjustmentChipLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = SpaceGrotesk,
                                fontSize = 11.sp
                            ),
                            color = Color.semanticMutedText,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(bottom = 4.dp)
                                .testTag("calendar_adjusted_chip")
                        )
                    }

                    ArabicText(
                        text = "${hijriDate.monthArabic} ${hijriDate.year} هـ",
                        fontSize = 15.sp,
                        color = Color.semanticMutedText
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = HijriCalc.formatHijriString(hijriDate),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SerifHeaderFont,
                            fontSize = 32.sp,
                            lineHeight = 38.sp
                        ),
                        color = Color.semanticPrimaryText,
                        textAlign = TextAlign.Center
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
                            color = Color.semanticMutedText,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("hero_gregorian_date_line")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    MoonPhaseCompactLine(moonPhase = liveMoonPhase)

                    // Fixed 48dp slot prevents any layout jump when "Today" fades in or out
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = showTodayButton,
                            enter = fadeIn(tween(if (isReducedMotion) 100 else 200, easing = FastOutSlowInEasing)),
                            exit = fadeOut(tween(if (isReducedMotion) 100 else 180, easing = FastOutSlowInEasing))
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = navigateToToday)
                                    .padding(horizontal = 20.dp)
                                    .testTag("calendar_today_chip"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Today",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = accentTintColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // STEP 3: Calendar (no card border)
                Column(modifier = Modifier.fillMaxWidth()) {
                // Month row: centered "‹  Rajab 1448  ›", info icon at trailing edge
                Box(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 48.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        val interactionSourceLeft = remember { MutableInteractionSource() }
                        val isPressedLeft by interactionSourceLeft.collectIsPressedAsState()
                        val scaleLeft = animateFloatAsState(
                            targetValue = if (isPressedLeft && !isReducedMotion) 0.94f else 1f,
                            animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
                            label = "prev_month_scale"
                        )
                        val tintLeft by animateColorAsState(
                            targetValue = if (isPressedLeft) accentTintColor else Color.semanticPrimaryText,
                            animationSpec = tween(150),
                            label = "prev_month_tint"
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = scaleLeft.value
                                    scaleY = scaleLeft.value
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSourceLeft,
                                    indication = androidx.compose.material3.ripple(bounded = true, radius = 24.dp)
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

                        AnimatedContent(
                            targetState = Pair(viewedMonth, viewedYear),
                            transitionSpec = {
                                val dur = if (isReducedMotion) 100 else 200
                                fadeIn(tween(dur, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(dur, easing = FastOutSlowInEasing))
                            },
                            label = "MonthTitleTransition",
                            modifier = Modifier.weight(1f, fill = false)
                        ) { (month, year) ->
                            Text(
                                text = "${HijriCalc.getMonthNameEn(month)} $year",
                                fontFamily = SpaceGrotesk,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.semanticPrimaryText,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp)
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
                            targetValue = if (isPressedRight) accentTintColor else Color.semanticPrimaryText,
                            animationSpec = tween(150),
                            label = "next_month_tint"
                        )

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = scaleRight.value
                                    scaleY = scaleRight.value
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = interactionSourceRight,
                                    indication = androidx.compose.material3.ripple(bounded = true, radius = 24.dp)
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

                    // Trailing info icon (48dp touch target) opening Calendar key sheet
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { showKeySheet = true }
                            .testTag("calendar_key_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Calendar key",
                            tint = Color.semanticMutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // Small centered Gregorian month range below
                AnimatedContent(
                    targetState = Pair(viewedMonth, viewedYear),
                    transitionSpec = {
                        val dur = if (isReducedMotion) 100 else 200
                        fadeIn(tween(dur, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(dur, easing = FastOutSlowInEasing))
                    },
                    label = "MonthSpanTransition",
                    modifier = Modifier.fillMaxWidth()
                ) { (month, year) ->
                    val gregorianSpan = remember(year, month, hijriDate.method, hijriAdjustment) {
                        HijriCalc.getGregorianSpanForHijriMonth(year, month, hijriDate.method, hijriAdjustment)
                    }
                    Text(
                        text = gregorianSpan,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.sp,
                        color = Color.semanticSecondaryText,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_gregorian_span")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Weekday headers (aligned with 4dp grid gap)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                            fontSize = 12.sp,
                            letterSpacing = 0.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.semanticSecondaryText,
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = fullName },
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // HorizontalPager Month Grid (dynamic 5/6-row height, subtle Friday tint, top dot, bottom underline)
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

        // Daily Reflection (between calendar and Key Islamic Dates, centered, no box)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Daily Reflection",
                    fontFamily = SpaceGrotesk,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = Color.semanticMutedText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "\"Unquestionably, by the remembrance of Allah do hearts find rest.\"",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = SerifHeaderFont,
                        fontSize = 17.sp,
                        lineHeight = 26.sp
                    ),
                    color = Color.semanticPrimaryText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Surah Ar-Ra'd 13:28",
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.sp,
                    color = Color.semanticMutedText,
                    textAlign = TextAlign.Center
                )
            }
        }

        // STEP 5: Key Islamic Dates (compact list with thin dividers, expandable rows, readable text colors)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Key Islamic Dates",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SerifHeaderFont,
                        fontSize = 22.sp
                    ),
                    color = Color.semanticPrimaryText
                )

                Spacer(modifier = Modifier.height(12.dp))

                HijriCalc.KEY_ISLAMIC_EVENTS.forEachIndexed { index, event ->
                    val daysUntil = daysUntilEvents[event.title] ?: 0
                    val isExpanded = expandedEventTitle == event.title
                    IslamicEventRow(
                        event = event,
                        daysUntil = daysUntil,
                        expanded = isExpanded,
                        isReducedMotion = isReducedMotion,
                        onToggleExpand = {
                            expandedEventTitle = if (isExpanded) null else event.title
                        }
                    )
                    if (index < HijriCalc.KEY_ISLAMIC_EVENTS.lastIndex) {
                        HorizontalDivider(
                            color = Color.semanticBorder.copy(alpha = 0.6f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        }
    }

    val popupTransitionState = remember { MutableTransitionState(false) }
    LaunchedEffect(showPopup, popupEvents) {
        popupTransitionState.targetState = showPopup && popupEvents.isNotEmpty()
    }

    if (popupTransitionState.currentState || popupTransitionState.targetState) {
        Popup(
            alignment = Alignment.Center,
            onDismissRequest = {
                showPopup = false
                timerJob?.cancel()
            },
            properties = PopupProperties(focusable = true)
        ) {
            AnimatedVisibility(
                visibleState = popupTransitionState,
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
                                            color = if (isDark) HeroAccentTintDark else Color.semanticPrimaryAccent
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
            onDismiss = onDismissAdjustSheet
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
private fun IslamicEventRow(
    event: IslamicEvent,
    daysUntil: Int,
    expanded: Boolean,
    isReducedMotion: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(event.hijriDay, event.hijriMonthName) {
        "${event.hijriDay} ${event.hijriMonthName.take(3)}"
    }
    val daysColor = if (daysUntil == 0) Color.semanticPrimaryText else Color.semanticSecondaryText

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
            .padding(vertical = 12.dp)
            .testTag("islamic_event_row_${event.hijriMonthNumber}_${event.hijriDay}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = dateLabel,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                color = Color.semanticMutedText,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                modifier = Modifier.width(64.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = event.title,
                fontFamily = SpaceGrotesk,
                fontSize = 15.sp,
                fontWeight = if (daysUntil == 0) FontWeight.SemiBold else FontWeight.Medium,
                color = Color.semanticPrimaryText,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = HijriCalc.formatDaysUntil(daysUntil),
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                fontWeight = if (daysUntil == 0) FontWeight.SemiBold else FontWeight.Normal,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = daysColor,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = if (isReducedMotion) {
                fadeIn(tween(100))
            } else {
                fadeIn(tween(200, easing = FastOutSlowInEasing)) +
                    expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing))
            },
            exit = if (isReducedMotion) {
                fadeOut(tween(100))
            } else {
                fadeOut(tween(160, easing = FastOutSlowInEasing)) +
                    shrinkVertically(animationSpec = tween(200, easing = FastOutSlowInEasing))
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ArabicText(
                    text = event.arabicTitle,
                    fontSize = 18.sp,
                    color = Color.semanticSecondaryText
                )
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        lineHeight = 20.sp
                    ),
                    color = Color.semanticSecondaryText
                )
            }
        }
    }
}
