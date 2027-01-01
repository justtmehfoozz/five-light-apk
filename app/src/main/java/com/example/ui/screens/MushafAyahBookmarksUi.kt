package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.db.MushafAyahBookmarkEntity
import com.example.data.db.MushafBookmarkTabEntity
import com.example.data.mushaf.AddTabResult
import com.example.data.mushaf.MushafBookmarkStore
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafVerseContent
import com.example.data.util.QuranData
import com.example.ui.components.fiveLightPopupGlass
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.FiveLightHaptics
import com.example.ui.theme.HeroAccentTintDark
import com.example.ui.theme.LocalVibrationEnabled
import com.example.ui.theme.QuietEmptyState
import com.example.ui.theme.SerifHeaderFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.rememberIsReducedMotion
import com.example.ui.theme.semanticAccentForeground
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticError
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

@Immutable
internal data class MushafAyahRef(
    val surah: Int,
    val ayah: Int
)

/**
 * In-window frosted glass bottom sheet opened on long-pressing any ayah word:
 * - Row of buttons: Bookmark, (Play hidden for now), Share, Copy
 * - Expandable Bookmark tab chips (Recitation, Memorize, Tadabbur, custom tabs, Add more)
 * - "Translation" section showing the ayah's translation from the existing Quran reader
 * - Copy and Share strictly use Unicode Arabic from QuranData (never QPC glyphs)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MushafAyahActionSheet(
    visible: Boolean,
    ayahRef: MushafAyahRef?,
    verseContent: MushafVerseContent?,
    isLoadingVerse: Boolean,
    tabs: List<MushafBookmarkTabEntity>,
    savedTabIds: Set<String>,
    hazeState: HazeState,
    isDark: Boolean,
    onToggleTab: (tabId: String) -> Unit,
    onAddCustomTab: (name: String, colorHex: Long, onResult: (AddTabResult) -> Unit) -> Unit,
    onShare: (MushafVerseContent) -> Unit,
    onCopy: (MushafVerseContent) -> Unit,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder
    val accentFill = Color.semanticPrimaryAccent
    val accentFg = Color.semanticAccentForeground
    val accentTint = if (isDark) HeroAccentTintDark else Color.semanticPrimaryAccent

    var bookmarkExpanded by remember { mutableStateOf(false) }
    var showAddTabForm by remember { mutableStateOf(false) }
    var newTabName by remember { mutableStateOf("") }
    var newTabColorHex by remember { mutableStateOf(MushafBookmarkStore.TAB_COLOR_OPTIONS.first()) }
    var addTabError by remember { mutableStateOf<String?>(null) }
    var copiedNotice by remember { mutableStateOf(false) }

    LaunchedEffect(visible, ayahRef) {
        if (visible) {
            bookmarkExpanded = false
            showAddTabForm = false
            newTabName = ""
            addTabError = null
            copiedNotice = false
        }
    }

    LaunchedEffect(copiedNotice) {
        if (copiedNotice) {
            delay(1800)
            copiedNotice = false
        }
    }

    if (visible) {
        BackHandler {
            when {
                showAddTabForm -> {
                    showAddTabForm = false
                    addTabError = null
                }
                else -> onDismiss()
            }
        }
    }

    val isBookmarkedAnywhere = savedTabIds.isNotEmpty()
    val firstSavedTabColor = remember(tabs, savedTabIds) {
        tabs.firstOrNull { it.id in savedTabIds }?.let { Color(it.colorHex) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(if (isReducedMotion) snap() else tween(180)),
            exit = fadeOut(if (isReducedMotion) snap() else tween(150))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.42f else 0.18f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180))
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .imePadding()
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 560.dp)
                        .fiveLightPopupGlass(
                            hazeState = hazeState,
                            shape = sheetShape,
                            isDark = isDark
                        )
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("mushaf_ayah_sheet")
                ) {
                    // Handle bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(mutedText.copy(alpha = 0.45f))
                        )
                    }

                    // Header: Surah name + Surah:Ayah + close
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val titleText = verseContent?.surahNameEnglish
                                ?: ayahRef?.let { "Surah ${it.surah}" }
                                ?: ""
                            Text(
                                text = titleText,
                                fontFamily = SerifHeaderFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ayahRef != null) {
                                Text(
                                    text = buildString {
                                        append("Ayah ${ayahRef.ayah}")
                                        append(" · ${ayahRef.surah}:${ayahRef.ayah}")
                                        val ar = verseContent?.surahNameArabic.orEmpty()
                                        if (ar.isNotBlank()) {
                                            append(" · $ar")
                                        }
                                    },
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 12.sp,
                                    color = secondaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_ayah_sheet_close")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close ayah menu",
                                tint = primaryText
                            )
                        }
                    }

                    // Action buttons row: Bookmark, (Play hidden for now), Share, Copy
                    val canShareOrCopy = verseContent != null && verseContent.unicodeArabic.isNotBlank()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MushafAyahActionButton(
                            icon = if (isBookmarkedAnywhere) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = "Bookmark",
                            tint = when {
                                bookmarkExpanded -> accentTint
                                firstSavedTabColor != null -> firstSavedTabColor
                                else -> primaryText
                            },
                            isActive = bookmarkExpanded || isBookmarkedAnywhere,
                            activeBg = (firstSavedTabColor ?: accentTint).copy(alpha = if (isDark) 0.18f else 0.12f),
                            borderColor = if (bookmarkExpanded || isBookmarkedAnywhere) {
                                (firstSavedTabColor ?: accentTint).copy(alpha = 0.55f)
                            } else {
                                borderColor.copy(alpha = 0.6f)
                            },
                            enabled = ayahRef != null,
                            testTag = "mushaf_ayah_bookmark_action",
                            onClick = {
                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                bookmarkExpanded = !bookmarkExpanded
                                if (!bookmarkExpanded) {
                                    showAddTabForm = false
                                    addTabError = null
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        // Play button intentionally hidden for now.

                        MushafAyahActionButton(
                            icon = Icons.Outlined.Share,
                            label = "Share",
                            tint = if (canShareOrCopy) primaryText else mutedText,
                            isActive = false,
                            activeBg = Color.Transparent,
                            borderColor = borderColor.copy(alpha = 0.6f),
                            enabled = canShareOrCopy,
                            testTag = "mushaf_ayah_share_action",
                            onClick = {
                                if (verseContent != null && verseContent.unicodeArabic.isNotBlank()) {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    onShare(verseContent)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        MushafAyahActionButton(
                            icon = Icons.Outlined.ContentCopy,
                            label = if (copiedNotice) "Copied" else "Copy",
                            tint = when {
                                copiedNotice -> accentTint
                                canShareOrCopy -> primaryText
                                else -> mutedText
                            },
                            isActive = copiedNotice,
                            activeBg = accentTint.copy(alpha = if (isDark) 0.18f else 0.12f),
                            borderColor = if (copiedNotice) accentTint.copy(alpha = 0.55f) else borderColor.copy(alpha = 0.6f),
                            enabled = canShareOrCopy,
                            testTag = "mushaf_ayah_copy_action",
                            onClick = {
                                if (verseContent != null && verseContent.unicodeArabic.isNotBlank()) {
                                    FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                    onCopy(verseContent)
                                    copiedNotice = true
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Expandable Bookmark Tabs chip row
                    AnimatedVisibility(
                        visible = bookmarkExpanded,
                        enter = if (isReducedMotion) fadeIn(snap()) else expandVertically(tween(200)) + fadeIn(tween(180)),
                        exit = if (isReducedMotion) fadeOut(snap()) else shrinkVertically(tween(180)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tabs.forEach { tab ->
                                    val isSelected = tab.id in savedTabIds
                                    val tabColor = Color(tab.colorHex)
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) {
                                                    tabColor.copy(alpha = if (isDark) 0.26f else 0.16f)
                                                } else {
                                                    Color.semanticControl.copy(alpha = if (isDark) 0.52f else 0.72f)
                                                }
                                            )
                                            .border(
                                                width = if (isSelected) 1.25.dp else 0.75.dp,
                                                color = if (isSelected) tabColor else borderColor.copy(alpha = 0.7f),
                                                shape = CircleShape
                                            )
                                            .clickable {
                                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                                onToggleTab(tab.id)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                            .testTag("mushaf_tab_chip_${tab.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(tabColor)
                                        )
                                        Text(
                                            text = tab.name,
                                            fontFamily = SpaceGrotesk,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = if (isSelected) {
                                                if (isDark) Color.White else primaryText
                                            } else {
                                                primaryText
                                            },
                                            maxLines = 1
                                        )
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Saved in ${tab.name}",
                                                tint = tabColor,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }

                                // "Add more" chip
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clip(CircleShape)
                                        .background(Color.semanticControl.copy(alpha = if (isDark) 0.45f else 0.65f))
                                        .border(
                                            width = 0.75.dp,
                                            color = if (showAddTabForm) accentTint else borderColor.copy(alpha = 0.8f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                            showAddTabForm = !showAddTabForm
                                            addTabError = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                        .testTag("mushaf_tab_add_more_chip"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = accentTint,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add more",
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = primaryText,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Inline "Add more" tab creator
                            AnimatedVisibility(
                                visible = showAddTabForm,
                                enter = if (isReducedMotion) fadeIn(snap()) else expandVertically(tween(180)) + fadeIn(tween(160)),
                                exit = if (isReducedMotion) fadeOut(snap()) else shrinkVertically(tween(160)) + fadeOut(tween(120))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color.semanticControl.copy(alpha = if (isDark) 0.48f else 0.70f))
                                        .border(0.75.dp, borderColor.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                                        .padding(14.dp)
                                        .testTag("mushaf_add_tab_form")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "New bookmark tab",
                                            fontFamily = SpaceGrotesk,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = primaryText
                                        )
                                        Text(
                                            text = "${newTabName.length}/${MushafBookmarkStore.MAX_TAB_NAME_LENGTH}",
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.sp,
                                            color = mutedText,
                                            modifier = Modifier.testTag("mushaf_add_tab_counter")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isDark) Color.Black.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f))
                                            .border(
                                                width = 0.75.dp,
                                                color = if (addTabError != null) Color.semanticError else borderColor,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (newTabName.isEmpty()) {
                                            Text(
                                                text = "e.g. Tafsir, Morning",
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 14.sp,
                                                color = mutedText
                                            )
                                        }
                                        BasicTextField(
                                            value = newTabName,
                                            onValueChange = { input ->
                                                val capped = input.take(MushafBookmarkStore.MAX_TAB_NAME_LENGTH)
                                                newTabName = capped
                                                if (addTabError != null) addTabError = null
                                            },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 14.sp,
                                                color = primaryText
                                            ),
                                            cursorBrush = SolidColor(accentTint),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                            keyboardActions = KeyboardActions(
                                                onDone = {
                                                    onAddCustomTab(newTabName, newTabColorHex) { result ->
                                                        when (result) {
                                                            is AddTabResult.Success -> {
                                                                newTabName = ""
                                                                addTabError = null
                                                                showAddTabForm = false
                                                            }
                                                            is AddTabResult.Error -> {
                                                                addTabError = result.message
                                                            }
                                                        }
                                                    }
                                                }
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("mushaf_add_tab_name_input")
                                        )
                                    }

                                    if (addTabError != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = addTabError.orEmpty(),
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 11.sp,
                                            color = Color.semanticError,
                                            modifier = Modifier.testTag("mushaf_add_tab_error")
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // Colour picker swatches
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        items(MushafBookmarkStore.TAB_COLOR_OPTIONS) { colorHex ->
                                            val swatchColor = Color(colorHex)
                                            val isSelected = colorHex == newTabColorHex
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                                                        newTabColorHex = colorHex
                                                    }
                                                    .testTag("mushaf_add_tab_color_${colorHex.toString(16)}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(swatchColor)
                                                        .then(
                                                            if (isSelected) {
                                                                Modifier.border(2.5.dp, primaryText, CircleShape)
                                                            } else {
                                                                Modifier
                                                            }
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = "Selected color",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                showAddTabForm = false
                                                newTabName = ""
                                                addTabError = null
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(
                                                text = "Cancel",
                                                fontFamily = SpaceGrotesk,
                                                color = secondaryText
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Button(
                                            onClick = {
                                                onAddCustomTab(newTabName, newTabColorHex) { result ->
                                                    when (result) {
                                                        is AddTabResult.Success -> {
                                                            FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                                            newTabName = ""
                                                            addTabError = null
                                                            showAddTabForm = false
                                                        }
                                                        is AddTabResult.Error -> {
                                                            addTabError = result.message
                                                        }
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = accentFill,
                                                contentColor = accentFg
                                            ),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("mushaf_add_tab_submit")
                                        ) {
                                            Text(
                                                text = "Add",
                                                fontFamily = SpaceGrotesk,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    HorizontalDivider(
                        color = borderColor.copy(alpha = 0.35f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )

                    // Translation section (strictly from QuranData in selected language)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Translation",
                                fontFamily = SpaceGrotesk,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = secondaryText
                            )
                            val langLabel = verseContent?.translationLanguage?.displayName
                            if (!langLabel.isNullOrBlank()) {
                                Text(
                                    text = langLabel,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 11.sp,
                                    color = mutedText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        when {
                            isLoadingVerse -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = accentTint,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            verseContent != null && verseContent.translationText.isNotBlank() -> {
                                Text(
                                    text = verseContent.translationText,
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 15.sp,
                                    lineHeight = 23.sp,
                                    color = primaryText,
                                    modifier = Modifier.testTag("mushaf_ayah_translation_text")
                                )
                            }
                            else -> {
                                Text(
                                    text = "Translation unavailable for this ayah.",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 14.sp,
                                    color = mutedText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun MushafAyahActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    isActive: Boolean,
    activeBg: Color,
    borderColor: Color,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (isActive) {
        activeBg
    } else {
        Color.semanticControl.copy(alpha = 0.55f)
    }
    Column(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(0.85.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            color = tint,
            maxLines = 1
        )
    }
}

/**
 * Bookmark Tabs screen opened by the top bar Bookmark icon:
 * - Shows all tabs (Recitation, Memorize, Tadabbur, custom tabs)
 * - Lists saved ayahs in the selected tab: surah name, ayah number, Mushaf page
 * - Tap opens that page with the ayah highlighted
 * - Allows deleting an ayah from that tab
 * - Empty state: "No verses bookmarked yet"
 */
@Composable
internal fun MushafBookmarkTabsSheet(
    visible: Boolean,
    bundle: MushafBundle,
    tabs: List<MushafBookmarkTabEntity>,
    allBookmarks: List<MushafAyahBookmarkEntity>,
    hazeState: HazeState,
    isDark: Boolean,
    onOpenAyah: (surah: Int, ayah: Int, page: Int) -> Unit,
    onDeleteAyah: (tabId: String, surah: Int, ayah: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isReducedMotion = rememberIsReducedMotion()
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val vibrationEnabled = LocalVibrationEnabled.current

    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val borderColor = Color.semanticBorder

    var selectedTabId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tabs, visible) {
        if (visible && (selectedTabId == null || tabs.none { it.id == selectedTabId })) {
            selectedTabId = tabs.firstOrNull()?.id
        }
    }

    val activeTab = tabs.firstOrNull { it.id == selectedTabId } ?: tabs.firstOrNull()
    val activeTabColor = activeTab?.let { Color(it.colorHex) } ?: if (isDark) HeroAccentTintDark else Color.semanticPrimaryAccent
    val surahMap = remember { QuranData.SURAHS_DIRECTORY.associateBy { it.number } }
    val countByTab = remember(allBookmarks) {
        allBookmarks.groupingBy { it.tabId }.eachCount()
    }
    val activeBookmarks = remember(allBookmarks, activeTab?.id) {
        val tabId = activeTab?.id ?: return@remember emptyList()
        allBookmarks.filter { it.tabId == tabId }
    }

    if (visible) {
        BackHandler(onBack = onDismiss)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(if (isReducedMotion) snap() else tween(200)),
            exit = fadeOut(if (isReducedMotion) snap() else tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDark) 0.56f else 0.30f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = if (isReducedMotion) {
                fadeIn(snap())
            } else {
                slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(200))
            },
            exit = if (isReducedMotion) {
                fadeOut(snap())
            } else {
                slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(160))
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.80f)
                        .fiveLightPopupGlass(
                            hazeState = hazeState,
                            shape = sheetShape,
                            isDark = isDark
                        )
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("mushaf_bookmark_tabs_sheet")
                ) {
                    // Handle bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(mutedText.copy(alpha = 0.45f))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Bookmarks",
                            fontFamily = SerifHeaderFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = primaryText
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("mushaf_bookmark_tabs_close")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close bookmarks",
                                tint = primaryText
                            )
                        }
                    }

                    // Tab selector bar
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(items = tabs, key = { it.id }) { tab ->
                            val isSelected = tab.id == activeTab?.id
                            val tabColor = Color(tab.colorHex)
                            val count = countByTab[tab.id] ?: 0
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) {
                                            tabColor.copy(alpha = if (isDark) 0.28f else 0.16f)
                                        } else {
                                            Color.semanticControl.copy(alpha = if (isDark) 0.48f else 0.68f)
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.25.dp else 0.75.dp,
                                        color = if (isSelected) tabColor else borderColor.copy(alpha = 0.7f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        FiveLightHaptics.performSoftTick(view, haptic, vibrationEnabled)
                                        selectedTabId = tab.id
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("mushaf_bookmarks_tab_${tab.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(tabColor)
                                )
                                Text(
                                    text = tab.name,
                                    fontFamily = SpaceGrotesk,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = primaryText,
                                    maxLines = 1
                                )
                                if (count > 0) {
                                    Text(
                                        text = "$count",
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp,
                                        color = if (isSelected) tabColor else mutedText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(
                        color = borderColor.copy(alpha = 0.30f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (activeBookmarks.isEmpty()) {
                        QuietEmptyState(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkBorder,
                                        contentDescription = null,
                                        tint = mutedText,
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "No verses bookmarked yet",
                                        fontFamily = SpaceGrotesk,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.sp,
                                        color = primaryText,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.testTag("mushaf_bookmarks_empty_state")
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Long press any word on a page to save an ayah here.",
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 13.sp,
                                        color = secondaryText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            items(
                                items = activeBookmarks,
                                key = { "${it.tabId}_${it.surahNumber}_${it.ayahNumber}" }
                            ) { entry ->
                                val surah = surahMap[entry.surahNumber]
                                val pageNum = bundle.getAyahStartPage(entry.surahNumber, entry.ayahNumber) ?: 1

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mushaf_ayah_bookmark_row_${entry.surahNumber}_${entry.ayahNumber}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                                onOpenAyah(entry.surahNumber, entry.ayahNumber, pageNum)
                                            }
                                            .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(activeTabColor.copy(alpha = if (isDark) 0.20f else 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Bookmark,
                                                contentDescription = null,
                                                tint = activeTabColor,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = surah?.nameEnglish ?: "Surah ${entry.surahNumber}",
                                                fontFamily = SpaceGrotesk,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 15.sp,
                                                color = primaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Ayah ${entry.ayahNumber} · Page $pageNum",
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 12.sp,
                                                color = secondaryText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (surah != null) {
                                            Text(
                                                text = surah.nameArabic,
                                                fontFamily = AmiriFont,
                                                fontSize = 17.sp,
                                                color = primaryText,
                                                maxLines = 1,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                FiveLightHaptics.performLightTap(view, haptic, vibrationEnabled)
                                                onDeleteAyah(entry.tabId, entry.surahNumber, entry.ayahNumber)
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("mushaf_ayah_bookmark_delete_${entry.surahNumber}_${entry.ayahNumber}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete bookmark for ${entry.surahNumber}:${entry.ayahNumber}",
                                                tint = mutedText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    HorizontalDivider(
                                        color = borderColor.copy(alpha = 0.28f),
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(horizontal = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
