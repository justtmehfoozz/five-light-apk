package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.PrayerLogEntity
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.model.QuranTranslation
import com.example.ui.screens.calculateCurrentPrayerContext
import com.example.ui.theme.QuickChipGrooveColors
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.getPrayerDisplayName

const val REMINDER_LAST_HOUR_MS = 60L * 60L * 1000L
const val REMINDER_CONFIRM_DURATION_MS = 2_000L

data class CurrentPrayerReminderState(
    val prayerName: PrayerName,
    val displayName: String,
    val windowEndMillis: Long,
    val remainingMillis: Long
)

/**
 * Evaluates whether the Hero card's current-prayer reminder line should be visible.
 *
 * Shows only when BOTH are true:
 * - Less than 1 hour remains in the current fard prayer's window (using [calculateCurrentPrayerContext];
 *   Fajr ends at SUNRISE, no window between Sunrise and Dhuhr, Isha runs overnight until Fajr).
 * - That prayer is not marked as prayed.
 */
fun evaluateCurrentPrayerReminder(
    prayerTimes: List<PrayerItem>,
    todayLog: PrayerLogEntity?,
    isFriday: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): CurrentPrayerReminderState? {
    if (prayerTimes.isEmpty()) return null
    val ctx = calculateCurrentPrayerContext(prayerTimes, nowMillis)
    val currentName = ctx.currentPrayerName ?: return null
    if (currentName == PrayerName.SUNRISE) return null

    val remaining = ctx.windowEndMillis - nowMillis
    if (remaining <= 0L || remaining >= REMINDER_LAST_HOUR_MS) return null

    if (todayLog?.isCompleted(currentName) == true) return null

    return CurrentPrayerReminderState(
        prayerName = currentName,
        displayName = getPrayerDisplayName(currentName, isFriday),
        windowEndMillis = ctx.windowEndMillis,
        remainingMillis = remaining
    )
}

/**
 * Returns the localized prompt text for the reminder pill.
 * English is used for [QuranTranslation.ENGLISH] and as fallback for any other language.
 */
fun formatPrayerReminderPrompt(
    prayerDisplayName: String,
    translation: QuranTranslation
): String = when (translation) {
    QuranTranslation.ROMAN_URDU ->
        "$prayerDisplayName ka waqt khatam hone wala hai. Padh li? Tap karke mark karein"
    QuranTranslation.ENGLISH ->
        "$prayerDisplayName time is ending. Prayed it? Tap to mark"
}

/**
 * Returns the localized confirmation text shown for 2 seconds after marking via the reminder pill.
 * English is used for [QuranTranslation.ENGLISH] and as fallback for any other language.
 */
fun formatPrayerReminderConfirmation(
    prayerDisplayName: String,
    translation: QuranTranslation
): String = when (translation) {
    QuranTranslation.ROMAN_URDU ->
        "$prayerDisplayName ki namaz mark ho gayi"
    QuranTranslation.ENGLISH ->
        "$prayerDisplayName marked"
}

/**
 * Full-width calm recessed reminder pill shown at the bottom of the Home prayer clock card.
 * Smoothly expands/collapses (~300ms) with no red, no warning icon, and no blinking.
 */
@Composable
fun HeroPrayerReminderPill(
    visible: Boolean,
    text: String,
    isConfirmed: Boolean,
    colors: QuickChipGrooveColors,
    isDark: Boolean,
    isReducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cornerRadius = 18.dp
    val interactionSource = remember { MutableInteractionSource() }

    AnimatedVisibility(
        visible = visible,
        enter = if (isReducedMotion) {
            fadeIn(animationSpec = tween(durationMillis = 180))
        } else {
            expandVertically(
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top
            ) + fadeIn(animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing))
        },
        exit = if (isReducedMotion) {
            fadeOut(animationSpec = tween(durationMillis = 160))
        } else {
            shrinkVertically(
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top
            ) + fadeOut(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
        },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .neumorphicGrooveFill(
                        fillColor = colors.grooveFill,
                        cornerRadius = cornerRadius
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        enabled = !isConfirmed,
                        onClick = onClick
                    )
                    .semantics(mergeDescendants = true) {
                        role = Role.Button
                    }
                    .testTag("hero_prayer_reminder_pill"),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = Pair(text, isConfirmed),
                    transitionSpec = {
                        fadeIn(tween(200, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                    },
                    label = "hero_reminder_text"
                ) { (displayText, confirmed) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (confirmed) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = colors.icon,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(15.dp)
                            )
                        }
                        Text(
                            text = displayText,
                            fontFamily = SpaceGrotesk,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = if (confirmed) FontWeight.SemiBold else FontWeight.Medium,
                            color = colors.text.copy(alpha = if (confirmed) 0.95f else 0.82f),
                            textAlign = TextAlign.Center,
                            softWrap = true
                        )
                    }
                }

                // Shared recessed groove overlay (exact inner shading + light-only rim).
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .neumorphicGrooveOverlay(
                            colors = colors,
                            isDark = isDark,
                            cornerRadius = cornerRadius
                        )
                )
            }
        }
    }
}
