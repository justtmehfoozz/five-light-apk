package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.HijriDate
import com.example.data.model.IslamicDateState
import com.example.data.model.IslamicEvent
import com.example.data.util.HijriCalc
import com.example.ui.components.HijriAdjustmentSegmentedControl
import com.example.ui.theme.ArabicText
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import com.example.ui.theme.semanticSurfaceElevated
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarKeySheet(
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lightGoldAccent = Color.semanticPrimaryAccent
    val accentColor = if (isDark) HeroAccentTintDark else lightGoldAccent
    val todayFillColor = if (isDark) Color.semanticPrimaryAccent else lightGoldAccent.copy(alpha = 0.14f)
    val gregorianRingColor = if (isDark) CalendarGregorianRingDark else lightGoldAccent
    val selectionOutlineColor = if (isDark) HeroAccentTintDark else lightGoldAccent

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.semanticSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(4.dp)
                        .fillMaxWidth(0.1f)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.semanticBorder)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("calendar_key_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Calendar key",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = SerifHeaderFont),
                fontWeight = FontWeight.Bold,
                color = Color.semanticPrimaryText
            )

            // 1. Filled square: Hijri today
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(todayFillColor)
                )
                Text(
                    text = "Filled square: today by the Hijri calendar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.semanticSecondaryText
                )
            }

            // 2. Ring around the small number: Gregorian today
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 22.dp, height = 15.dp)
                            .drawBehind {
                                val strokePx = 1.dp.toPx()
                                val half = strokePx / 2f
                                val r = (size.height - strokePx) / 2f
                                drawRoundRect(
                                    color = gregorianRingColor,
                                    topLeft = Offset(half, half),
                                    size = Size(size.width - strokePx, size.height - strokePx),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(width = strokePx)
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "24",
                            fontFamily = SpaceGrotesk,
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            color = Color.semanticSecondaryText
                        )
                    }
                }
                Text(
                    text = "Ring around the small number: today by the Gregorian calendar",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.semanticSecondaryText
                )
            }

            // 3. Dot at top of cell: Islamic event
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(accentColor)
                    )
                }
                Text(
                    text = "Dot: an Islamic event",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.semanticSecondaryText
                )
            }

            // 4. Outline: selected day
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .drawBehind {
                            val strokePx = 1.5.dp.toPx()
                            val half = strokePx / 2f
                            val r = (8.dp.toPx() - half).coerceAtLeast(0f)
                            drawRoundRect(
                                color = selectionOutlineColor,
                                topLeft = Offset(half, half),
                                size = Size(size.width - strokePx, size.height - strokePx),
                                cornerRadius = CornerRadius(r, r),
                                style = Stroke(width = strokePx)
                            )
                        }
                )
                Text(
                    text = "Outline: selected day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.semanticSecondaryText
                )
            }

            // 5. Underline: first day of a Gregorian month
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 14.dp, height = 2.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(accentColor)
                    )
                }
                Text(
                    text = "Underline: first day of a Gregorian month",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.semanticSecondaryText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarDayDetailSheet(
    hijriYear: Int,
    hijriMonth: Int,
    hijriDay: Int,
    hijriToday: HijriDate,
    islamicDateState: IslamicDateState,
    adjustmentDays: Int,
    events: List<IslamicEvent>,
    hasSavedLocation: Boolean,
    is24Hour: Boolean,
    getMaghribMillisForDate: (LocalDate) -> Long?,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val monthNameEn = remember(hijriMonth) { HijriCalc.getMonthNameEn(hijriMonth) }
    val monthNameAr = remember(hijriMonth) { HijriCalc.getMonthNameAr(hijriMonth) }
    val pairedGregorian = remember(hijriYear, hijriMonth, hijriDay, hijriToday.method, adjustmentDays) {
        HijriCalc.hijriToGregorian(hijriYear, hijriMonth, hijriDay, hijriToday.method, adjustmentDays)
    }
    val previousGregorian = remember(pairedGregorian) { pairedGregorian.minusDays(1) }

    val fullGregorianFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
    }
    val shortDayFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE d MMM", Locale.ENGLISH)
    }
    val timeFormatter = remember(islamicDateState.timeZone, is24Hour) {
        SimpleDateFormat(if (is24Hour) "HH:mm" else "h:mm a", Locale.ENGLISH).apply {
            timeZone = islamicDateState.timeZone
        }
    }

    val beginsMillis = remember(previousGregorian, hasSavedLocation, islamicDateState.cityName, islamicDateState.method) {
        if (hasSavedLocation) getMaghribMillisForDate(previousGregorian) else null
    }
    val endsMillis = remember(pairedGregorian, hasSavedLocation, islamicDateState.cityName, islamicDateState.method) {
        if (hasSavedLocation) getMaghribMillisForDate(pairedGregorian) else null
    }

    val beginsLine = if (beginsMillis != null && beginsMillis > 0L) {
        "Begins: ${previousGregorian.format(shortDayFormatter)}, ${timeFormatter.format(Date(beginsMillis))} (Maghrib)"
    } else {
        "Begins at Maghrib the evening before"
    }
    val endsLine = if (endsMillis != null && endsMillis > 0L) {
        "Ends: ${pairedGregorian.format(shortDayFormatter)}, ${timeFormatter.format(Date(endsMillis))} (Maghrib)"
    } else {
        "Ends at Maghrib on the same day"
    }

    val relativeLabel = remember(hijriYear, hijriMonth, hijriDay, hijriToday, adjustmentDays) {
        HijriCalc.formatRelativeDayLabel(
            targetYear = hijriYear,
            targetMonth = hijriMonth,
            targetDay = hijriDay,
            hijriToday = hijriToday,
            method = hijriToday.method,
            adjustmentDays = adjustmentDays
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.semanticSurface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .height(4.dp)
                        .fillMaxWidth(0.1f)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.semanticBorder)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("calendar_day_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$hijriDay $monthNameEn $hijriYear AH",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SerifHeaderFont),
                        fontWeight = FontWeight.Bold,
                        color = Color.semanticPrimaryText
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    ArabicText(
                        text = "$hijriDay $monthNameAr $hijriYear هـ",
                        fontSize = 20.sp,
                        color = Color.semanticSecondaryText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.semanticPrimaryAccent.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = relativeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = pairedGregorian.format(fullGregorianFormatter),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = Color.semanticPrimaryText
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color.semanticSurfaceElevated,
                border = BorderStroke(1.dp, Color.semanticBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = beginsLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.semanticSecondaryText
                    )
                    Text(
                        text = endsLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.semanticSecondaryText
                    )
                }
            }

            if (events.isNotEmpty()) {
                HorizontalDivider(color = Color.semanticBorder)
                Text(
                    text = if (events.size == 1) "Islamic Observance" else "Islamic Observances",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent
                )
                events.forEach { event ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.semanticSurfaceElevated,
                        border = BorderStroke(1.dp, Color.semanticBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = event.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.semanticPrimaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                ArabicText(
                                    text = event.arabicTitle,
                                    fontSize = 16.sp,
                                    color = if (com.example.ui.theme.isAppInDarkTheme()) Color(0xFFB0B0AA) else Color.semanticPrimaryAccent
                                )
                            }
                            Text(
                                text = event.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.semanticSecondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarAdjustmentSheet(
    currentOffset: Int,
    onSelectOffset: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.semanticSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("calendar_adjustment_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Hijri date adjustment",
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = SerifHeaderFont),
                fontWeight = FontWeight.Bold,
                color = Color.semanticPrimaryText
            )
            Text(
                text = "Shift the calculated Hijri date to match your local moon sighting. Applies across the Home screen, calendar, events, and day details.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.semanticSecondaryText
            )
            HijriAdjustmentSegmentedControl(
                selectedOffset = currentOffset,
                onSelectOffset = onSelectOffset,
                testTagPrefix = "calendar_sheet_hijri_adjust"
            )
        }
    }
}
