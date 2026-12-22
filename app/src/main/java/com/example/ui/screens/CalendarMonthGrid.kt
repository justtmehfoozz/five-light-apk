package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.HijriDate
import com.example.data.model.HijriDateMethod
import com.example.data.model.IslamicEvent
import com.example.data.util.HijriCalc
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

internal const val CALENDAR_PAGER_COUNT = 2400
internal const val CALENDAR_PAGER_CENTER = CALENDAR_PAGER_COUNT / 2

internal fun hijriMonthIndex(year: Int, month: Int): Int = year * 12 + (month - 1)
internal fun hijriYearFromIndex(index: Int): Int = Math.floorDiv(index, 12)
internal fun hijriMonthFromIndex(index: Int): Int = Math.floorMod(index, 12) + 1

internal fun calendarWeekDays(firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY): List<DayOfWeek> =
    List(7) { offset -> firstDayOfWeek.plus(offset.toLong()) }

internal val CalendarTodaySecondaryDark = Color(0xFFD3D0DE)
internal val CalendarGregorianRingDark = Color(0xFFE4E0F2)

private val CELL_HEIGHT = 50.dp
private val CELL_GAP = 2.dp
private val CELL_CORNER_RADIUS = 14.dp
private val SECONDARY_BOX_WIDTH = 18.dp
private val SECONDARY_BOX_HEIGHT = 14.dp

private val FULL_GREGORIAN_FMT = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)

internal fun monthRowCount(
    year: Int,
    month: Int,
    method: HijriDateMethod,
    adjustmentDays: Int,
    firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY
): Int {
    val daysInMonth = HijriCalc.getDaysInMonth(year, month, method, adjustmentDays)
    val firstGregorian = HijriCalc.hijriToGregorian(year, month, 1, method, adjustmentDays)
    val startWeekday = Math.floorMod(firstGregorian.dayOfWeek.value - firstDayOfWeek.value, 7)
    return ((startWeekday + daysInMonth) + 6) / 7
}

private fun gridHeightForRows(rows: Int): Dp =
    CELL_HEIGHT * rows + CELL_GAP * (rows - 1).coerceAtLeast(0)

@Immutable
internal data class CalendarCellModel(
    val dayNum: Int,
    val row: Int,
    val col: Int,
    val pairedGregorian: LocalDate,
    val fullGregorianLabel: String,
    val hijriLabel: String,
    val gregorianLabel: String,
    val isFirstOfGregorianMonth: Boolean,
    val events: List<IslamicEvent>,
    val isKeyDate: Boolean
)

@Immutable
internal data class CalendarMonthModel(
    val year: Int,
    val month: Int,
    val monthNameEn: String,
    val daysInMonth: Int,
    val startWeekday: Int,
    val rows: Int,
    val cells: List<CalendarCellModel>,
    val dayLookup: Map<Int, CalendarCellModel>
)

private fun buildMonthModel(
    year: Int,
    month: Int,
    method: HijriDateMethod,
    adjustmentDays: Int,
    firstDayOfWeek: DayOfWeek
): CalendarMonthModel {
    val monthNameEn = HijriCalc.getMonthNameEn(month)
    val daysInMonth = HijriCalc.getDaysInMonth(year, month, method, adjustmentDays)
    val firstGregorian = HijriCalc.hijriToGregorian(year, month, 1, method, adjustmentDays)
    val startWeekday = Math.floorMod(firstGregorian.dayOfWeek.value - firstDayOfWeek.value, 7)
    val rows = ((startWeekday + daysInMonth) + 6) / 7
    val eventsByDay = (1..daysInMonth).associateWith { day ->
        HijriCalc.KEY_ISLAMIC_EVENTS.filter {
            (it.hijriMonthNumber == month || it.hijriMonthName.equals(monthNameEn, ignoreCase = true)) &&
                it.hijriDay == day
        }
    }

    val cells = ArrayList<CalendarCellModel>(daysInMonth)
    val dayLookup = HashMap<Int, CalendarCellModel>(daysInMonth)

    for (dayNum in 1..daysInMonth) {
        val cellIndex = startWeekday + dayNum - 1
        val row = cellIndex / 7
        val col = cellIndex % 7
        val pairedG = HijriCalc.hijriToGregorian(year, month, dayNum, method, adjustmentDays)
        val isFirst = pairedG.dayOfMonth == 1
        val events = eventsByDay[dayNum] ?: emptyList()
        val model = CalendarCellModel(
            dayNum = dayNum,
            row = row,
            col = col,
            pairedGregorian = pairedG,
            fullGregorianLabel = pairedG.format(FULL_GREGORIAN_FMT),
            hijriLabel = "$dayNum",
            gregorianLabel = "${pairedG.dayOfMonth}",
            isFirstOfGregorianMonth = isFirst,
            events = events,
            isKeyDate = events.isNotEmpty()
        )
        cells.add(model)
        dayLookup[dayNum] = model
    }

    return CalendarMonthModel(
        year = year,
        month = month,
        monthNameEn = monthNameEn,
        daysInMonth = daysInMonth,
        startWeekday = startWeekday,
        rows = rows,
        cells = cells,
        dayLookup = dayLookup
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CalendarMonthPager(
    pagerState: PagerState,
    baseMonthIndex: Int,
    initialPage: Int,
    hijriToday: HijriDate,
    gregorianToday: LocalDate,
    hijriAdjustment: Int,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    isDark: Boolean,
    isReducedMotion: Boolean,
    firstDayOfWeek: DayOfWeek = DayOfWeek.SUNDAY,
    onDayTap: (year: Int, month: Int, day: Int) -> Unit,
    onDayLongPress: (year: Int, month: Int, day: Int, events: List<IslamicEvent>) -> Unit,
    modifier: Modifier = Modifier
) {
    val lightGoldAccent = Color.semanticPrimaryAccent
    val accentColor = if (isDark) HeroAccentTintDark else lightGoldAccent
    val todayFillColor = if (isDark) Color.semanticPrimaryAccent else lightGoldAccent.copy(alpha = 0.16f)
    val onTodayPrimaryColor = if (isDark) Color.White else Color.semanticPrimaryText
    val onTodaySecondaryColor = if (isDark) CalendarTodaySecondaryDark else Color.semanticPrimaryText.copy(alpha = 0.72f)
    val onTodayAccentColor = if (isDark) CalendarGregorianRingDark else lightGoldAccent
    val selectionOutlineColor = if (isDark) Color.White.copy(alpha = 0.90f) else Color.semanticPrimaryText.copy(alpha = 0.85f)
    val gregorianRingColor = if (isDark) CalendarGregorianRingDark else lightGoldAccent
    val primaryBaseTextColor = if (isDark) Color.semanticPrimaryText else MaterialTheme.colorScheme.onSurface
    val secondaryBaseTextColor = Color.semanticSecondaryText

    // Match grid height strictly to actual row count (5 or 6).
    // While dragging, use the larger row count of the visible pages so nothing clips.
    val targetRows by remember(baseMonthIndex, hijriToday.method, hijriAdjustment, firstDayOfWeek) {
        derivedStateOf {
            if (pagerState.isScrollInProgress) {
                val visible = pagerState.layoutInfo.visiblePagesInfo
                if (visible.isNotEmpty()) {
                    visible.maxOf { info ->
                        val idx = baseMonthIndex + (info.index - CALENDAR_PAGER_CENTER)
                        monthRowCount(
                            year = hijriYearFromIndex(idx),
                            month = hijriMonthFromIndex(idx),
                            method = hijriToday.method,
                            adjustmentDays = hijriAdjustment,
                            firstDayOfWeek = firstDayOfWeek
                        )
                    }
                } else {
                    val idx = baseMonthIndex + (pagerState.currentPage - CALENDAR_PAGER_CENTER)
                    monthRowCount(
                        hijriYearFromIndex(idx),
                        hijriMonthFromIndex(idx),
                        hijriToday.method,
                        hijriAdjustment,
                        firstDayOfWeek
                    )
                }
            } else {
                val idx = baseMonthIndex + (pagerState.settledPage - CALENDAR_PAGER_CENTER)
                monthRowCount(
                    hijriYearFromIndex(idx),
                    hijriMonthFromIndex(idx),
                    hijriToday.method,
                    hijriAdjustment,
                    firstDayOfWeek
                )
            }
        }
    }

    val targetHeight = gridHeightForRows(targetRows)
    val initialRows = remember(initialPage, baseMonthIndex, hijriToday.method, hijriAdjustment, firstDayOfWeek) {
        val idx = baseMonthIndex + (initialPage - CALENDAR_PAGER_CENTER)
        monthRowCount(
            hijriYearFromIndex(idx),
            hijriMonthFromIndex(idx),
            hijriToday.method,
            hijriAdjustment,
            firstDayOfWeek
        )
    }
    val pagerHeight = remember { Animatable(gridHeightForRows(initialRows), Dp.VectorConverter) }

    LaunchedEffect(targetHeight, pagerState.isScrollInProgress, isReducedMotion) {
        if (isReducedMotion) {
            pagerHeight.snapTo(targetHeight)
        } else if (pagerState.isScrollInProgress && targetHeight > pagerHeight.value) {
            pagerHeight.snapTo(targetHeight)
        } else {
            pagerHeight.animateTo(
                targetValue = targetHeight,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
            )
        }
    }

    HorizontalPager(
        state = pagerState,
        beyondViewportPageCount = 1,
        modifier = modifier
            .fillMaxWidth()
            .height(pagerHeight.value),
        verticalAlignment = Alignment.Top
    ) { page ->
        val monthIdx = baseMonthIndex + (page - CALENDAR_PAGER_CENTER)
        val year = hijriYearFromIndex(monthIdx)
        val month = hijriMonthFromIndex(monthIdx)

        // Continuous zIndex so hidden pages never stay on top or snap mid-drag
        val continuousZ by remember(page) {
            derivedStateOf { 1f - abs(pagerState.getOffsetDistanceInPages(page)).coerceIn(0f, 1f) }
        }

        // Track row entrance strictly per page; initial page starts fully settled (no launch animation)
        val rowEntrance = remember(page) { Animatable(if (page == initialPage) 1f else 0f) }
        LaunchedEffect(pagerState.settledPage, page, isReducedMotion) {
            val offsetDist = abs(pagerState.getOffsetDistanceInPages(page))
            if (pagerState.settledPage == page) {
                if (rowEntrance.value < 1f) {
                    if (isReducedMotion) {
                        rowEntrance.snapTo(1f)
                    } else {
                        rowEntrance.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 250, easing = LinearEasing)
                        )
                    }
                }
            } else if (offsetDist >= 0.99f) {
                rowEntrance.snapTo(0f)
            }
        }

        val monthModel = remember(year, month, hijriToday.method, hijriAdjustment, firstDayOfWeek) {
            buildMonthModel(year, month, hijriToday.method, hijriAdjustment, firstDayOfWeek)
        }

        CalendarMonthPage(
            monthModel = monthModel,
            page = page,
            pagerState = pagerState,
            hijriToday = hijriToday,
            gregorianToday = gregorianToday,
            selectedYear = selectedYear,
            selectedMonth = selectedMonth,
            selectedDay = selectedDay,
            rowEntrance = rowEntrance,
            isReducedMotion = isReducedMotion,
            accentColor = accentColor,
            todayFillColor = todayFillColor,
            onTodayPrimaryColor = onTodayPrimaryColor,
            onTodaySecondaryColor = onTodaySecondaryColor,
            onTodayAccentColor = onTodayAccentColor,
            selectionOutlineColor = selectionOutlineColor,
            gregorianRingColor = gregorianRingColor,
            primaryBaseTextColor = primaryBaseTextColor,
            secondaryBaseTextColor = secondaryBaseTextColor,
            onDayTap = onDayTap,
            onDayLongPress = onDayLongPress,
            modifier = Modifier.zIndex(continuousZ)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalendarMonthPage(
    monthModel: CalendarMonthModel,
    page: Int,
    pagerState: PagerState,
    hijriToday: HijriDate,
    gregorianToday: LocalDate,
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    rowEntrance: Animatable<Float, *>,
    isReducedMotion: Boolean,
    accentColor: Color,
    todayFillColor: Color,
    onTodayPrimaryColor: Color,
    onTodaySecondaryColor: Color,
    onTodayAccentColor: Color,
    selectionOutlineColor: Color,
    gregorianRingColor: Color,
    primaryBaseTextColor: Color,
    secondaryBaseTextColor: Color,
    onDayTap: (year: Int, month: Int, day: Int) -> Unit,
    onDayLongPress: (year: Int, month: Int, day: Int, events: List<IslamicEvent>) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val rowHeightPx = with(density) { CELL_HEIGHT.toPx() }
    val cellGapPx = with(density) { CELL_GAP.toPx() }
    val cornerRadiusPx = with(density) { CELL_CORNER_RADIUS.toPx() }
    val cornerRadius = remember(cornerRadiusPx) { CornerRadius(cornerRadiusPx, cornerRadiusPx) }
    val risePx = with(density) { 8.dp.toPx() }
    val selectionStrokePx = with(density) { 1.5.dp.toPx() }
    val eventStrokePx = with(density) { 1.25.dp.toPx() }
    val eventSelectedInsetPx = with(density) { 3.dp.toPx() }
    val eventDashEffect = remember(density) {
        val dash = with(density) { 4.dp.toPx() }
        PathEffect.dashPathEffect(floatArrayOf(dash, dash), 0f)
    }

    val todayCell = if (hijriToday.year == monthModel.year && hijriToday.monthNumber == monthModel.month) {
        monthModel.dayLookup[hijriToday.day]
    } else null

    val selectedCell = if (selectedYear == monthModel.year && selectedMonth == monthModel.month) {
        monthModel.dayLookup[selectedDay]
    } else null

    val glideSpring = remember {
        spring<Float>(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow)
    }

    val pageHeight = gridHeightForRows(monthModel.rows)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(pageHeight)
    ) {
        val cellWidthPx = ((constraints.maxWidth.toFloat() - cellGapPx * 6f) / 7f).coerceAtLeast(0f)

        fun cellLeftX(col: Int): Float = col * (cellWidthPx + cellGapPx)
        fun cellTopY(row: Int): Float = row * (rowHeightPx + cellGapPx)

        // Single grid-level Hijri-today filled rounded-rectangle overlay
        val todayX = remember { Animatable(todayCell?.let { cellLeftX(it.col) } ?: 0f) }
        val todayY = remember { Animatable(todayCell?.let { cellTopY(it.row) } ?: 0f) }
        val todayAlpha = remember { Animatable(if (todayCell != null) 1f else 0f) }
        var hasInitializedToday by remember { mutableStateOf(false) }

        LaunchedEffect(todayCell?.dayNum, cellWidthPx, isReducedMotion) {
            if (cellWidthPx <= 0f) return@LaunchedEffect
            if (todayCell != null) {
                val tx = cellLeftX(todayCell.col)
                val ty = cellTopY(todayCell.row)
                if (!hasInitializedToday || todayAlpha.value < 0.05f || isReducedMotion) {
                    todayX.snapTo(tx)
                    todayY.snapTo(ty)
                    if (!hasInitializedToday || isReducedMotion) {
                        todayAlpha.snapTo(1f)
                    } else {
                        todayAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing))
                    }
                } else {
                    launch { todayX.animateTo(tx, glideSpring) }
                    launch { todayY.animateTo(ty, glideSpring) }
                    launch { todayAlpha.animateTo(1f, tween(150, easing = FastOutSlowInEasing)) }
                }
            } else {
                if (!hasInitializedToday || isReducedMotion) {
                    todayAlpha.snapTo(0f)
                } else {
                    todayAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                }
            }
            hasInitializedToday = true
        }

        // Single grid-level Selection solid outline overlay (no fill)
        val selectedX = remember { Animatable(selectedCell?.let { cellLeftX(it.col) } ?: 0f) }
        val selectedY = remember { Animatable(selectedCell?.let { cellTopY(it.row) } ?: 0f) }
        val selectedAlpha = remember { Animatable(if (selectedCell != null) 1f else 0f) }
        var hasInitializedSelected by remember { mutableStateOf(false) }

        LaunchedEffect(selectedCell?.dayNum, cellWidthPx, isReducedMotion) {
            if (cellWidthPx <= 0f) return@LaunchedEffect
            if (selectedCell != null) {
                val sx = cellLeftX(selectedCell.col)
                val sy = cellTopY(selectedCell.row)
                if (!hasInitializedSelected || selectedAlpha.value < 0.05f || isReducedMotion) {
                    selectedX.snapTo(sx)
                    selectedY.snapTo(sy)
                    if (!hasInitializedSelected || isReducedMotion) {
                        selectedAlpha.snapTo(1f)
                    } else {
                        selectedAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
                    }
                } else {
                    launch { selectedX.animateTo(sx, glideSpring) }
                    launch { selectedY.animateTo(sy, glideSpring) }
                    launch { selectedAlpha.animateTo(1f, tween(140, easing = FastOutSlowInEasing)) }
                }
            } else {
                if (!hasInitializedSelected || isReducedMotion) {
                    selectedAlpha.snapTo(0f)
                } else {
                    selectedAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing))
                }
            }
            hasInitializedSelected = true
        }

        // Layer 1: Single filled Hijri-today rounded-rectangle overlay (glides smoothly, incl. at Maghrib)
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val alpha = todayAlpha.value
                    if (alpha > 0.005f && cellWidthPx > 0f) {
                        drawRoundRect(
                            color = todayFillColor.copy(alpha = todayFillColor.alpha * alpha),
                            topLeft = Offset(todayX.value, todayY.value),
                            size = Size(cellWidthPx, rowHeightPx),
                            cornerRadius = cornerRadius
                        )
                    }
                }
        )

        // Layer 2: Dashed outlines for Islamic event cells (inset 3dp when also selected)
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    if (cellWidthPx <= 0f) return@drawBehind
                    val halfEventStroke = eventStrokePx / 2f
                    val eventStroke = Stroke(width = eventStrokePx, pathEffect = eventDashEffect)
                    monthModel.cells.forEach { cell ->
                        if (cell.isKeyDate) {
                            val isCellSelected = selectedCell?.dayNum == cell.dayNum
                            val extraInset = if (isCellSelected) eventSelectedInsetPx else 0f
                            val inset = extraInset + halfEventStroke
                            val r = (cornerRadiusPx - inset).coerceAtLeast(0f)
                            val color = if (todayCell?.dayNum == cell.dayNum) onTodayAccentColor else accentColor
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(cellLeftX(cell.col) + inset, cellTopY(cell.row) + inset),
                                size = Size(
                                    (cellWidthPx - inset * 2f).coerceAtLeast(0f),
                                    (rowHeightPx - inset * 2f).coerceAtLeast(0f)
                                ),
                                cornerRadius = CornerRadius(r, r),
                                style = eventStroke
                            )
                        }
                    }
                }
        )

        // Layer 3: Single solid selection outline overlay (glides smoothly on top of today fill)
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val alpha = selectedAlpha.value
                    if (alpha > 0.005f && cellWidthPx > 0f) {
                        val halfStroke = selectionStrokePx / 2f
                        val r = (cornerRadiusPx - halfStroke).coerceAtLeast(0f)
                        drawRoundRect(
                            color = selectionOutlineColor.copy(alpha = selectionOutlineColor.alpha * alpha),
                            topLeft = Offset(selectedX.value + halfStroke, selectedY.value + halfStroke),
                            size = Size(
                                (cellWidthPx - selectionStrokePx).coerceAtLeast(0f),
                                (rowHeightPx - selectionStrokePx).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(r, r),
                            style = Stroke(width = selectionStrokePx)
                        )
                    }
                }
        )

        // Layer 4: Numbers, fixed 18x14dp Gregorian box with pill ring cross-fade, and first-of-month underline
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(CELL_GAP)
        ) {
            for (row in 0 until monthModel.rows) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CELL_HEIGHT)
                        .graphicsLayer {
                            if (isReducedMotion) {
                                alpha = 1f
                                translationY = 0f
                            } else {
                                val r = row.coerceAtMost(5)
                                val start = (r * 35f) / 250f
                                val span = 75f / 250f
                                val raw = ((rowEntrance.value - start) / span).coerceIn(0f, 1f)
                                val settledT = FastOutSlowInEasing.transform(raw)
                                val isSettlingOrSettled = rowEntrance.value > 0.001f
                                if (isSettlingOrSettled) {
                                    alpha = 0.65f + 0.35f * settledT
                                    translationY = (1f - settledT) * risePx
                                } else {
                                    // Neighboring page while dragging: clearly visible, slight rise queued
                                    alpha = 0.65f
                                    translationY = risePx
                                }
                            }
                        },
                    horizontalArrangement = Arrangement.spacedBy(CELL_GAP),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (col in 0..6) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - monthModel.startWeekday + 1
                        val cell = if (cellIndex >= monthModel.startWeekday && dayNum in 1..monthModel.daysInMonth) {
                            monthModel.dayLookup[dayNum]
                        } else null

                        if (cell != null) {
                            val isHijriToday = todayCell?.dayNum == cell.dayNum
                            val isGregorianToday = cell.pairedGregorian == gregorianToday

                            CalendarDayCellContent(
                                cell = cell,
                                month = monthModel.month,
                                monthNameEn = monthModel.monthNameEn,
                                year = monthModel.year,
                                isHijriToday = isHijriToday,
                                isGregorianToday = isGregorianToday,
                                isSelected = selectedCell?.dayNum == cell.dayNum,
                                isReducedMotion = isReducedMotion,
                                primaryBaseColor = primaryBaseTextColor,
                                secondaryBaseColor = secondaryBaseTextColor,
                                accentColor = accentColor,
                                onTodayPrimaryColor = onTodayPrimaryColor,
                                onTodaySecondaryColor = onTodaySecondaryColor,
                                onTodayAccentColor = onTodayAccentColor,
                                gregorianRingColor = gregorianRingColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(CELL_HEIGHT)
                                    .pointerInput(monthModel.year, monthModel.month, cell.dayNum, page) {
                                        detectTapGestures(
                                            onTap = {
                                                // Guard against hidden/off-center pages intercepting taps
                                                if (abs(pagerState.getOffsetDistanceInPages(page)) < 0.15f) {
                                                    onDayTap(monthModel.year, monthModel.month, cell.dayNum)
                                                }
                                            },
                                            onLongPress = {
                                                if (abs(pagerState.getOffsetDistanceInPages(page)) < 0.15f && cell.events.isNotEmpty()) {
                                                    onDayLongPress(monthModel.year, monthModel.month, cell.dayNum, cell.events)
                                                }
                                            }
                                        )
                                    }
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDayCellContent(
    cell: CalendarCellModel,
    month: Int,
    monthNameEn: String,
    year: Int,
    isHijriToday: Boolean,
    isGregorianToday: Boolean,
    isSelected: Boolean,
    isReducedMotion: Boolean,
    primaryBaseColor: Color,
    secondaryBaseColor: Color,
    accentColor: Color,
    onTodayPrimaryColor: Color,
    onTodaySecondaryColor: Color,
    onTodayAccentColor: Color,
    gregorianRingColor: Color,
    modifier: Modifier = Modifier
) {
    // 300ms cross-fade for Gregorian-today ring at midnight (read strictly in draw phase)
    val gregorianRingAlphaState = animateFloatAsState(
        targetValue = if (isGregorianToday) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isReducedMotion) 100 else 300,
            easing = FastOutSlowInEasing
        ),
        label = "gregorian_ring_alpha"
    )

    val eventNames = remember(cell.events) {
        if (cell.events.isNotEmpty()) cell.events.joinToString(", ") { it.title } else null
    }
    val cellDescription = remember(
        cell.fullGregorianLabel,
        cell.dayNum,
        monthNameEn,
        year,
        isHijriToday,
        isGregorianToday,
        eventNames
    ) {
        buildString {
            append(cell.fullGregorianLabel)
            append(", ${cell.dayNum} $monthNameEn $year")
            if (isHijriToday) append(", today")
            if (isGregorianToday) append(", Gregorian today")
            if (eventNames != null) append(", event: $eventNames")
        }
    }

    val hijriTextStyle = remember {
        TextStyle(
            fontFamily = SpaceGrotesk,
            fontSize = 17.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Normal,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }
    val gregorianTextStyle = remember(cell.isFirstOfGregorianMonth) {
        TextStyle(
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontWeight = if (cell.isFirstOfGregorianMonth) FontWeight.Medium else FontWeight.Normal,
            fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false)
        )
    }

    val primaryColor = if (isHijriToday) onTodayPrimaryColor else primaryBaseColor
    val effectiveAccentColor = if (isHijriToday) onTodayAccentColor else accentColor
    val secondaryColor = when {
        cell.isFirstOfGregorianMonth -> effectiveAccentColor
        isHijriToday -> onTodaySecondaryColor
        else -> secondaryBaseColor
    }
    val effectiveRingColor = if (isHijriToday) onTodayAccentColor else gregorianRingColor

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(CELL_CORNER_RADIUS))
            .semantics {
                contentDescription = cellDescription
                selected = isSelected
            }
            .testTag("calendar_day_${year}_${month}_${cell.dayNum}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(bottom = 3.dp)
        ) {
            BasicText(
                text = cell.hijriLabel,
                maxLines = 1,
                softWrap = false,
                style = hijriTextStyle,
                color = { primaryColor }
            )

            // Fixed 18dp x 14dp box reserved in EVERY cell so spacing never shifts with the ring
            Box(
                modifier = Modifier
                    .size(width = SECONDARY_BOX_WIDTH, height = SECONDARY_BOX_HEIGHT)
                    .drawBehind {
                        val a = gregorianRingAlphaState.value
                        if (a > 0.005f) {
                            val strokePx = 1.dp.toPx()
                            val half = strokePx / 2f
                            val pillRadius = (size.height - strokePx) / 2f
                            drawRoundRect(
                                color = effectiveRingColor.copy(alpha = a),
                                topLeft = Offset(half, half),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = CornerRadius(pillRadius, pillRadius),
                                style = Stroke(width = strokePx)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = cell.gregorianLabel,
                    maxLines = 1,
                    softWrap = false,
                    style = gregorianTextStyle,
                    color = { secondaryColor }
                )
            }
        }

        // Short 12dp x 2dp rounded accent underline for the 1st of a Gregorian month
        if (cell.isFirstOfGregorianMonth) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(width = 12.dp, height = 2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(effectiveAccentColor)
            )
        }
    }
}
