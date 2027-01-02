package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuranTranslation
import com.example.data.model.QuranWordInfo
import com.example.data.model.WordLemmaSummary
import com.example.data.model.WordMatchMode
import com.example.data.model.WordOccurrence
import com.example.data.util.QuranData
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.semanticControl
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText

internal val WordExplorerHorizontalPadding = 24.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AyahWordStrip(
    verseTextArabic: String,
    verseWords: List<QuranWordInfo>,
    selectedTokenIndex: Int,
    accentColor: Color,
    isDark: Boolean,
    onSelectWord: (QuranWordInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = remember(verseTextArabic) {
        verseTextArabic.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    }
    val wordsByToken = remember(verseWords) {
        verseWords.associateBy { it.tokenIndex }
    }
    val pillBg = accentColor.copy(alpha = if (isDark) 0.22f else 0.14f)

    if (tokens.isEmpty() && verseWords.isNotEmpty()) {
        // Fallback if verse text is unavailable
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(
                modifier = modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                verseWords.forEach { w ->
                    val isSelected = w.tokenIndex == selectedTokenIndex
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) pillBg else Color.Transparent)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Explore word ${w.exactArabic}"
                            ) { onSelectWord(w) }
                            .semantics {
                                selected = isSelected
                                contentDescription = if (w.meaning.isNotBlank()) {
                                    "${w.exactArabic}, ${w.meaning}"
                                } else {
                                    w.exactArabic
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = w.exactArabic,
                            fontFamily = AmiriFont,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            color = if (isSelected) accentColor else Color.semanticPrimaryText
                        )
                    }
                }
            }
        }
        return
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FlowRow(
            modifier = modifier
                .fillMaxWidth()
                .testTag("word_explorer_ayah_strip"),
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            tokens.forEachIndexed { idx, token ->
                val word = wordsByToken[idx]
                val isSelected = word != null && word.tokenIndex == selectedTokenIndex
                if (word != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) pillBg else Color.Transparent)
                            .clickable(
                                role = Role.Button,
                                onClickLabel = "Explore word ${word.exactArabic}"
                            ) { onSelectWord(word) }
                            .semantics {
                                selected = isSelected
                                contentDescription = if (word.meaning.isNotBlank()) {
                                    "${word.exactArabic}, ${word.meaning}"
                                } else {
                                    word.exactArabic
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("word_explorer_strip_word_$idx")
                    ) {
                        Text(
                            text = token,
                            fontFamily = AmiriFont,
                            fontSize = 20.sp,
                            lineHeight = 32.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) accentColor else Color.semanticPrimaryText
                        )
                    }
                } else {
                    // Pause marks and waqf signs are softly rendered and non-selectable
                    Box(
                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = token,
                            fontFamily = AmiriFont,
                            fontSize = 18.sp,
                            lineHeight = 32.sp,
                            color = Color.semanticMutedText.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun WordGrammarLine(
    root: String,
    lemma: String,
    partOfSpeech: String,
    showPosExplanation: Boolean,
    onTogglePosExplanation: () -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val hasRoot = root.isNotBlank()
    val hasLemma = lemma.isNotBlank()
    val hasPos = partOfSpeech.isNotBlank()
    if (!hasRoot && !hasLemma && !hasPos) return

    val posExplanation = remember(partOfSpeech) {
        QuranData.getPartOfSpeechExplanation(partOfSpeech)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top
        ) {
            if (hasRoot) {
                val spacedRoot = remember(root) { root.toCharArray().joinToString(" ") }
                GrammarMetaColumn(
                    label = "ROOT",
                    value = spacedRoot,
                    isArabic = true,
                    contentDescriptionText = "Root letters $spacedRoot",
                    modifier = Modifier.weight(1f)
                )
            }
            if (hasLemma) {
                GrammarMetaColumn(
                    label = "LEMMA",
                    value = lemma,
                    isArabic = true,
                    contentDescriptionText = "Lemma $lemma",
                    modifier = Modifier.weight(1f)
                )
            }
            if (hasPos) {
                val clickableModifier = if (posExplanation != null) {
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .minimumInteractiveComponentSize()
                        .clickable(role = Role.Button) { onTogglePosExplanation() }
                        .semantics {
                            contentDescription = "Part of speech: $partOfSpeech. Tap for explanation."
                        }
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                        .testTag("word_explorer_pos_button")
                } else {
                    Modifier.weight(1f)
                }
                Column(
                    modifier = clickableModifier,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "PART OF SPEECH",
                        fontFamily = SpaceGrotesk,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = if (showPosExplanation) accentColor else Color.semanticMutedText,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = partOfSpeech,
                        fontFamily = SpaceGrotesk,
                        fontSize = 13.5.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (showPosExplanation) accentColor else Color.semanticPrimaryText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showPosExplanation && posExplanation != null,
            enter = fadeIn(tween(140)) + expandVertically(tween(140)),
            exit = fadeOut(tween(110)) + shrinkVertically(tween(110))
        ) {
            if (posExplanation != null) {
                Text(
                    text = posExplanation,
                    fontFamily = SpaceGrotesk,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = Color.semanticSecondaryText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, start = 8.dp, end = 8.dp)
                        .testTag("word_explorer_pos_explanation")
                )
            }
        }
    }
}

@Composable
private fun GrammarMetaColumn(
    label: String,
    value: String,
    isArabic: Boolean,
    contentDescriptionText: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = contentDescriptionText
        },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
            color = Color.semanticMutedText,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        if (isArabic) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = value,
                    fontFamily = AmiriFont,
                    fontSize = 19.sp,
                    lineHeight = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.semanticPrimaryText,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Text(
                text = value,
                fontFamily = SpaceGrotesk,
                fontSize = 13.5.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                color = Color.semanticPrimaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun RootLemmaChipsRow(
    lemmas: List<WordLemmaSummary>,
    totalRootWordCount: Int,
    selectedLemma: String?,
    accentColor: Color,
    isDark: Boolean,
    onSelectLemma: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (lemmas.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "FORMS OF THIS ROOT",
            fontFamily = SpaceGrotesk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.9.sp,
            color = Color.semanticMutedText,
            modifier = Modifier.padding(horizontal = WordExplorerHorizontalPadding)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = WordExplorerHorizontalPadding),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "__all_root__") {
                LemmaChip(
                    label = "All",
                    count = totalRootWordCount,
                    isArabic = false,
                    isSelected = selectedLemma == null,
                    accentColor = accentColor,
                    isDark = isDark,
                    onClick = { onSelectLemma(null) },
                    modifier = Modifier.testTag("word_explorer_lemma_all")
                )
            }
            items(items = lemmas, key = { it.lemma }) { item ->
                LemmaChip(
                    label = item.lemma,
                    count = item.wordCount,
                    isArabic = true,
                    isSelected = selectedLemma == item.lemma,
                    accentColor = accentColor,
                    isDark = isDark,
                    onClick = { onSelectLemma(item.lemma) },
                    modifier = Modifier.testTag("word_explorer_lemma_${item.lemma}")
                )
            }
        }
    }
}

@Composable
private fun LemmaChip(
    label: String,
    count: Int,
    isArabic: Boolean,
    isSelected: Boolean,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        isSelected -> accentColor.copy(alpha = if (isDark) 0.24f else 0.14f)
        isDark -> Color.semanticControl
        else -> Color.Black.copy(alpha = 0.045f)
    }
    val textColor = if (isSelected) accentColor else Color.semanticPrimaryText
    val countColor = if (isSelected) accentColor.copy(alpha = 0.85f) else Color.semanticMutedText

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick, role = Role.Button)
            .semantics {
                selected = isSelected
                contentDescription = "$label, $count times"
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bgColor)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (isArabic) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = label,
                        fontFamily = AmiriFont,
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor
                    )
                }
            } else {
                Text(
                    text = label,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = textColor
                )
            }
            Text(
                text = count.toString(),
                fontFamily = SpaceGrotesk,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = countColor
            )
        }
    }
}

@Composable
internal fun SurahFrequencyStrip(
    surahWordCounts: List<Int>,
    selectedSurahNumber: Int?,
    activeSurahNumber: Int?,
    accentColor: Color,
    isDark: Boolean,
    onSelectSurah: (Int) -> Unit,
    onPreviewSurahChange: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val maxCount = remember(surahWordCounts) {
        (surahWordCounts.maxOrNull() ?: 1).coerceAtLeast(1)
    }
    val inactiveBarColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.13f)
    val zeroBarColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f)
    val activeFillColor = accentColor

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .pointerInput(surahWordCounts, selectedSurahNumber) {
                detectTapGestures { offset ->
                    if (size.width <= 0) return@detectTapGestures
                    val idx = ((offset.x / size.width.toFloat()) * 114f).toInt().coerceIn(0, 113)
                    val sNum = idx + 1
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPreviewSurahChange(null)
                    onSelectSurah(sNum)
                }
            }
            .pointerInput(surahWordCounts) {
                var lastIdx = -1
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        val idx = ((offset.x / size.width.toFloat()) * 114f).toInt().coerceIn(0, 113)
                        lastIdx = idx
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviewSurahChange(idx + 1)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        if (size.width <= 0) return@detectHorizontalDragGestures
                        val idx = ((change.position.x / size.width.toFloat()) * 114f).toInt().coerceIn(0, 113)
                        if (idx != lastIdx) {
                            lastIdx = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPreviewSurahChange(idx + 1)
                        }
                    },
                    onDragEnd = {
                        if (lastIdx in 0..113) {
                            onSelectSurah(lastIdx + 1)
                        }
                        lastIdx = -1
                        onPreviewSurahChange(null)
                    },
                    onDragCancel = {
                        lastIdx = -1
                        onPreviewSurahChange(null)
                    }
                )
            }
            .semantics {
                contentDescription = "Distribution across 114 surahs. Tap or drag to inspect and filter by surah."
                role = Role.Button
            }
            .testTag("word_explorer_surah_strip"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            val totalBars = 114
            val slotW = size.width / totalBars.toFloat()
            val barW = (slotW * 0.68f).coerceAtLeast(1.2f)
            val gapOffset = (slotW - barW) / 2f
            val h = size.height
            val minNonZeroH = 3.dp.toPx().coerceAtMost(h)
            val zeroH = 1.5.dp.toPx()

            val highlightSurah = activeSurahNumber ?: selectedSurahNumber

            for (i in 0 until totalBars) {
                val count = surahWordCounts.getOrElse(i) { 0 }
                val barH = if (count <= 0) {
                    zeroH
                } else {
                    val ratio = count.toFloat() / maxCount.toFloat()
                    // Gentle sqrt curve so smaller surahs remain visibly readable beside Al-Baqarah
                    val curved = kotlin.math.sqrt(ratio.coerceIn(0f, 1f))
                    (curved * (h - minNonZeroH) + minNonZeroH).coerceAtMost(h)
                }

                val sNum = i + 1
                val barColor = when {
                    count <= 0 -> zeroBarColor
                    highlightSurah == null -> activeFillColor.copy(alpha = if (isDark) 0.72f else 0.78f)
                    highlightSurah == sNum -> activeFillColor
                    else -> inactiveBarColor
                }

                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(x = i * slotW + gapOffset, y = h - barH),
                    size = Size(width = barW, height = barH),
                    cornerRadius = CornerRadius(x = barW / 2f, y = barW / 2f)
                )
            }
        }
    }
}

@Composable
internal fun WordExplorerOccurrenceRow(
    occurrence: WordOccurrence,
    matchMode: WordMatchMode,
    matchKey: String,
    isCurrentVerse: Boolean,
    selectedTranslation: QuranTranslation,
    accentColor: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val verseWords = remember(occurrence.surahNumber, occurrence.verseNumber) {
        QuranData.getWordsForVerse(context, occurrence.surahNumber, occurrence.verseNumber)
    }

    val annotatedArabic = remember(occurrence.textArabic, verseWords, matchMode, matchKey, accentColor) {
        buildHighlightedArabicVerse(
            textArabic = occurrence.textArabic,
            verseWords = verseWords,
            matchMode = matchMode,
            matchKey = matchKey,
            highlightColor = accentColor
        )
    }

    val translation = occurrence.translationFor(selectedTranslation)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick, role = Role.Button, onClickLabel = "Open ${occurrence.surahNameEnglish} ${occurrence.surahNumber}:${occurrence.verseNumber}")
            .padding(horizontal = WordExplorerHorizontalPadding, vertical = 14.dp)
            .testTag("word_explorer_occ_${occurrence.surahNumber}_${occurrence.verseNumber}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${occurrence.surahNameEnglish} ${occurrence.surahNumber}:${occurrence.verseNumber}",
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isCurrentVerse) accentColor else Color.semanticPrimaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCurrentVerse) {
                    Text(
                        text = "Current",
                        fontFamily = SpaceGrotesk,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = accentColor
                    )
                }
            }
            Text(
                text = "Open",
                fontFamily = SpaceGrotesk,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) Color.semanticMutedText else accentColor
            )
        }

        if (occurrence.textArabic.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = annotatedArabic,
                    fontFamily = AmiriFont,
                    fontSize = 19.sp,
                    lineHeight = 31.sp,
                    color = Color.semanticPrimaryText,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (translation.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = translation,
                fontFamily = SpaceGrotesk,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Color.semanticSecondaryText,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

internal fun buildHighlightedArabicVerse(
    textArabic: String,
    verseWords: List<QuranWordInfo>,
    matchMode: WordMatchMode,
    matchKey: String,
    highlightColor: Color
): AnnotatedString {
    val tokens = textArabic.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    val wordsByToken = verseWords.associateBy { it.tokenIndex }

    return buildAnnotatedString {
        tokens.forEachIndexed { index, token ->
            val word = wordsByToken[index]
            val isMatch = when (matchMode) {
                WordMatchMode.ROOT -> word != null && word.root == matchKey
                WordMatchMode.LEMMA -> word != null && word.lemma == matchKey
                WordMatchMode.EXACT -> {
                    val wordKey = if (word != null) {
                        QuranData.normalizeArabicForWordMatch(word.exactArabic, word.partOfSpeech)
                    } else {
                        QuranData.normalizeArabic(token)
                    }
                    wordKey == matchKey
                }
            }

            if (isMatch) {
                pushStyle(
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                append(token)
                pop()
            } else {
                append(token)
            }

            if (index < tokens.size - 1) {
                append(" ")
            }
        }
    }
}
