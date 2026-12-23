package com.example.ui.screens

import androidx.compose.ui.res.stringResource
import com.example.R

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.NameOfAllah
import com.example.data.model.NamesOfAllahData
import com.example.data.model.QuranTranslation
import com.example.data.util.NamesOfAllahLocalizationData
import com.example.ui.components.CenteredGlassActionHeader
import com.example.ui.components.TopProgressiveBlurContainer
import com.example.ui.theme.*
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NamesOfAllahScreen(
    onBack: () -> Unit,
    initialNameNumber: Int? = null,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onSelectTranslation: (QuranTranslation) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showTranslationMenu by remember { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background.run { (red * 0.299f + green * 0.587f + blue * 0.114f) < 0.5f }
    val bgColor = MaterialTheme.colorScheme.background
    val textPrimary = if (isDark) Color(0xFFF2F2EE) else Color.semanticPrimaryText
    val textSecondary = if (isDark) Color(0xFFA8A8A2) else Color.semanticSecondaryText
    val accentColor = Color.semanticPrimaryAccent
    val borderStrokeColor = if (isDark) MaterialTheme.colorScheme.outline else Color.semanticBorder

    val initialIndex = remember(initialNameNumber) {
        if (initialNameNumber != null) {
            val match = NamesOfAllahData.NAMES.indexOfFirst { it.number == initialNameNumber }
            if (match >= 0) match else 0
        } else {
            0
        }
    }
    val namesListState = rememberSaveable(saver = LazyListState.Saver) { LazyListState(firstVisibleItemIndex = initialIndex) }

    LaunchedEffect(initialNameNumber) {
        if (initialNameNumber != null) {
            val targetIndex = NamesOfAllahData.NAMES.indexOfFirst { it.number == initialNameNumber }
            if (targetIndex >= 0) {
                namesListState.animateScrollToItem(targetIndex)
            }
        }
    }

    val headerHazeState = remember { HazeState() }
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var measuredHeaderHeight by remember { mutableStateOf<Dp?>(null) }
    val listTopPadding = (measuredHeaderHeight ?: (statusBarTop + 56.dp)) + 8.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("names_of_allah_screen")
    ) {
        // List drawn behind the floating glass header so Haze blurs scrolled cards
        // while TopProgressiveBlurContainer renders the smooth multi-level top blur.
        TopProgressiveBlurContainer(
            anchorHeight = measuredHeaderHeight ?: (statusBarTop + 56.dp),
            backgroundColor = bgColor,
            modifier = Modifier.fillMaxSize()
        ) {
        LazyColumn(
            state = namesListState,
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = listTopPadding,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .haze(state = headerHazeState)
                .background(bgColor)
                .testTag("names_of_allah_list")
        ) {
            items(
                items = NamesOfAllahData.NAMES,
                key = { it.number }
            ) { item ->
                NameOfAllahCard(
                    item = item,
                    selectedTranslation = selectedTranslation,
                    isDark = isDark,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    borderStrokeColor = borderStrokeColor
                )
            }
        }

        }

        // Floating symmetric three-part glass header matching Dua Library: Back | Centred Title | Translation.
        CenteredGlassActionHeader(
            title = stringResource(R.string.explore_names_of_allah),
            hazeState = headerHazeState,
            onBack = onBack,
            trailingIcon = Icons.Outlined.Translate,
            trailingContentDescription = "Translation",
            onTrailingClick = { showTranslationMenu = true },
            titleColor = textPrimary,
            iconTint = textPrimary,
            backContentDescription = stringResource(R.string.action_back),
            backButtonTestTag = "names_of_allah_back_button",
            trailingButtonTestTag = "names_of_allah_translation_btn",
            modifier = Modifier
                .align(Alignment.TopStart)
                .onSizeChanged { size ->
                    measuredHeaderHeight = with(density) { size.height.toDp() }
                }
        )

        // Anchor the translation DropdownMenu directly to the top-right glass button bounds
        // without blocking touches when collapsed.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 8.dp, end = 15.dp)
                .size(48.dp)
        ) {
            DropdownMenu(
                expanded = showTranslationMenu,
                onDismissRequest = { showTranslationMenu = false }
            ) {
                QuranTranslation.entries.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.displayName,
                                fontFamily = SpaceGrotesk,
                                fontWeight = if (option == selectedTranslation) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        trailingIcon = if (option == selectedTranslation) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = accentColor
                                )
                            }
                        } else null,
                        onClick = {
                            onSelectTranslation(option)
                            showTranslationMenu = false
                        },
                        modifier = Modifier.testTag("names_translation_option_${option.id}")
                    )
                }
            }
        }
    }
}

@Composable
fun NameOfAllahCard(
    item: NameOfAllah,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    isDark: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    borderStrokeColor: Color
) {
    val context = LocalContext.current
    val activityOwner = LocalActivityResultRegistryOwner.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val displayMeaning = remember(item, selectedTranslation) {
        NamesOfAllahLocalizationData.resolveMeaning(context, item, selectedTranslation)
    }
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else Color.semanticControl
    val cardBorder = if (isDark) MaterialTheme.colorScheme.outline else borderStrokeColor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .testTag("name_card_${item.number}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorder),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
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
                // Number badge
                Box(
                    modifier = Modifier
                        .size(38.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF2C2C2E).copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    )
                    Text(
                        text = "${item.number}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                // English & Transliteration
                Column {
                    Text(
                        text = item.nameTransliteration,
                        fontFamily = if (isDark) null else SpaceGrotesk,
                        style = if (isDark) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGrotesk, fontSize = 17.sp),
                        fontWeight = if (isDark) FontWeight.SemiBold else FontWeight.Bold,
                        color = if (isDark) Color(0xFFF2F2EE) else textPrimary
                    )
                    if (!isDark) {
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = displayMeaning,
                        fontFamily = if (isDark) null else SpaceGrotesk,
                        style = if (isDark) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium.copy(fontFamily = SpaceGrotesk, fontSize = 13.sp),
                        color = if (isDark) Color(0xFFA8A8A2) else textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Arabic Name & Share Action (Part 2 — 99 Names Share)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.nameArabic,
                    style = ArabicTextStyle.copy(fontSize = 22.sp),
                    color = if (isDark) Color(0xFFB0B0AA) else MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End
                )

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val shareText = "${item.nameTransliteration}\n\n${item.nameArabic}\n\n$displayMeaning"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                            putExtra(Intent.EXTRA_TITLE, item.nameTransliteration)
                        }
                        val shareIntent = Intent.createChooser(sendIntent, "Share Name of Allah")
                        val activity = context.findActivity()
                            ?: (activityOwner as? Activity)
                            ?: view.context.findActivity()
                        try {
                            when {
                                activity != null && !activity.isFinishing && !activity.isDestroyed -> {
                                    activity.startActivity(shareIntent)
                                }
                                activity == null -> {
                                    val appContext = context.applicationContext ?: context
                                    shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    appContext.startActivity(shareIntent)
                                }
                            }
                        } catch (_: ActivityNotFoundException) {
                            // No compatible app available to handle the share intent.
                        } catch (_: Exception) {
                            // Prevent crash if the Activity or context becomes unavailable.
                        }
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("name_share_${item.number}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share ${item.nameTransliteration}",
                        tint = textSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}
