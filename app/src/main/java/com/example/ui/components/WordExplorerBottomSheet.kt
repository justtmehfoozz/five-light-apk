package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.QuranTranslation
import com.example.data.model.QuranWordInfo
import com.example.data.model.WordExplorerData
import com.example.data.util.QuranData
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.adhkarAccentDarkTint
import com.example.ui.theme.isAppInDarkTheme
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SHEET_INITIAL_FRACTION = 0.70f
private const val SHEET_EXPANDED_FRACTION = 1.0f

@Composable
fun WordExplorerBottomSheet(
    wordInfo: QuranWordInfo,
    selectedTranslation: QuranTranslation = QuranTranslation.ENGLISH,
    onNavigateToVerse: (surahNumber: Int, verseNumber: Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val isDark = isAppInDarkTheme()

    val sheetBg = if (isDark) Color(0xFF17161D) else Color.semanticSurface
    val accentColor = if (isDark) Color.adhkarAccentDarkTint else Color.semanticPrimaryAccent
    val dividerColor = Color.semanticBorder.copy(alpha = if (isDark) 0.35f else 0.55f)

    // Sheet height fraction animation: opens at 70%, drags smoothly to 100%, or down to dismiss
    val sheetFraction = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        sheetFraction.animateTo(
            targetValue = SHEET_INITIAL_FRACTION,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = 400f)
        )
    }

    fun dismissWithAnimation() {
        if (isDismissing) return
        isDismissing = true
        coroutineScope.launch {
            sheetFraction.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 180)
            )
            onDismiss()
        }
    }

    fun settleSheet(velocityY: Float) {
        if (isDismissing) return
        val current = sheetFraction.value
        when {
            velocityY > 1200f && current <= SHEET_INITIAL_FRACTION + 0.08f -> dismissWithAnimation()
            velocityY > 1200f -> coroutineScope.launch {
                sheetFraction.animateTo(
                    SHEET_INITIAL_FRACTION,
                    spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            velocityY < -1000f -> coroutineScope.launch {
                sheetFraction.animateTo(
                    SHEET_EXPANDED_FRACTION,
                    spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            current < 0.42f -> dismissWithAnimation()
            current > 0.84f -> coroutineScope.launch {
                sheetFraction.animateTo(
                    SHEET_EXPANDED_FRACTION,
                    spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                )
            }
            else -> coroutineScope.launch {
                sheetFraction.animateTo(
                    SHEET_INITIAL_FRACTION,
                    spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
                )
            }
        }
    }

    // Track currently selected word (switches via ayah strip tap or RTL hero swipe)
    var currentWord by remember(wordInfo.surahNumber, wordInfo.verseNumber, wordInfo.tokenIndex) {
        mutableStateOf(wordInfo)
    }

    // Track whether the global offline Word Explorer index is ready
    var indexReady by remember { mutableStateOf(QuranData.isWordExplorerLoaded()) }
    LaunchedEffect(Unit) {
        if (!indexReady) {
            withContext(Dispatchers.IO) {
                QuranData.preloadWordExplorer(context)
            }
            indexReady = true
        }
    }

    // Current ayah words and Arabic text
    val verseWords = remember(currentWord.surahNumber, currentWord.verseNumber, indexReady) {
        if (indexReady) {
            QuranData.getWordsForVerse(context, currentWord.surahNumber, currentWord.verseNumber)
        } else {
            listOf(currentWord)
        }
    }
    val verseTextArabic = remember(currentWord.surahNumber, currentWord.verseNumber, indexReady) {
        if (indexReady) {
            QuranData.getVerse(context, currentWord.surahNumber, currentWord.verseNumber)?.textArabic.orEmpty()
        } else {
            ""
        }
    }
    val surahMeta = remember(currentWord.surahNumber) {
        QuranData.getSurahById(currentWord.surahNumber)
    }

    val currentWordPosInAyah = remember(verseWords, currentWord.tokenIndex) {
        verseWords.indexOfFirst { it.tokenIndex == currentWord.tokenIndex }.takeIf { it >= 0 } ?: 0
    }

    // Filters and transient UI state — reset whenever the selected word changes
    var selectedLemmaFilter by remember(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        mutableStateOf(
            if (currentWord.root.isNotBlank() && currentWord.lemma.isNotBlank()) currentWord.lemma else null
        )
    }
    var selectedSurahFilter by remember(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        mutableStateOf<Int?>(null)
    }
    var previewSurahNumber by remember(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        mutableStateOf<Int?>(null)
    }
    var showPosExplanation by remember(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        mutableStateOf(false)
    }
    var copyConfirmed by remember(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        mutableStateOf(false)
    }

    LaunchedEffect(copyConfirmed) {
        if (copyConfirmed) {
            delay(1800)
            copyConfirmed = false
        }
    }

    // Resolve cached query result cleanly; compute off-main-thread only if not yet cached
    val explorerData = remember(currentWord, selectedLemmaFilter, indexReady) {
        if (indexReady) {
            QuranData.getWordExplorerData(context, currentWord, selectedLemmaFilter)
        } else {
            null
        }
    }

    // Filtered occurrences for selected surah (if any)
    val filteredOccurrences = remember(explorerData, selectedSurahFilter) {
        val all = explorerData?.occurrences ?: emptyList()
        if (selectedSurahFilter != null) {
            all.filter { it.surahNumber == selectedSurahFilter }
        } else {
            all
        }
    }

    // Per-surah word count for active surah filter / preview
    val activeFilterSurahMeta = remember(selectedSurahFilter) {
        selectedSurahFilter?.let { QuranData.getSurahById(it) }
    }
    val previewSurahMeta = remember(previewSurahNumber) {
        previewSurahNumber?.let { QuranData.getSurahById(it) }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(currentWord.surahNumber, currentWord.verseNumber, currentWord.tokenIndex) {
        listState.scrollToItem(0)
    }

    fun selectWord(next: QuranWordInfo) {
        if (next.tokenIndex == currentWord.tokenIndex &&
            next.surahNumber == currentWord.surahNumber &&
            next.verseNumber == currentWord.verseNumber
        ) {
            return
        }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        currentWord = next
    }

    Dialog(
        onDismissRequest = { dismissWithAnimation() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .testTag("word_explorer_bottom_sheet")
        ) {
            val containerHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }
            val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

            // Nested scroll connection so dragging the LazyColumn expands 70% -> 100%,
            // and pulling down at scroll top collapses 100% -> 70% -> dismisses.
            val sheetNestedScroll = remember(containerHeightPx) {
                object : NestedScrollConnection {
                    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                        val deltaFraction = -available.y / containerHeightPx
                        if (deltaFraction > 0f && sheetFraction.value < SHEET_EXPANDED_FRACTION) {
                            val target = (sheetFraction.value + deltaFraction).coerceIn(0f, SHEET_EXPANDED_FRACTION)
                            coroutineScope.launch { sheetFraction.snapTo(target) }
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }

                    override fun onPostScroll(
                        consumed: Offset,
                        available: Offset,
                        source: NestedScrollSource
                    ): Offset {
                        if (available.y > 0f && source == NestedScrollSource.UserInput) {
                            val deltaFraction = -available.y / containerHeightPx
                            val target = (sheetFraction.value + deltaFraction).coerceIn(0f, SHEET_EXPANDED_FRACTION)
                            coroutineScope.launch { sheetFraction.snapTo(target) }
                            return Offset(0f, available.y)
                        }
                        return Offset.Zero
                    }

                    override suspend fun onPreFling(available: Velocity): Velocity {
                        val isAtTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                        if (sheetFraction.value < SHEET_EXPANDED_FRACTION || (isAtTop && available.y > 800f)) {
                            settleSheet(available.y)
                            return available
                        }
                        return Velocity.Zero
                    }
                }
            }

            // Scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val scrimRatio = (sheetFraction.value / SHEET_INITIAL_FRACTION).coerceIn(0f, 1f)
                        alpha = scrimRatio * (if (isDark) 0.62f else 0.45f)
                    }
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { dismissWithAnimation() }
            )

            // Bottom Sheet Surface
            val currentFrac = sheetFraction.value
            val expandProgress = ((currentFrac - SHEET_INITIAL_FRACTION) / (SHEET_EXPANDED_FRACTION - SHEET_INITIAL_FRACTION))
                .coerceIn(0f, 1f)
            val topCornerRadius = (28f - 16f * expandProgress).dp
            val dynamicTopInset = statusBarTopDp * expandProgress

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(maxHeight * currentFrac.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius))
                    .background(sheetBg)
                    .nestedScroll(sheetNestedScroll)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = dynamicTopInset)
                ) {
                    // Draggable handle + header area
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(containerHeightPx) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        val deltaFraction = -dragAmount / containerHeightPx
                                        val next = (sheetFraction.value + deltaFraction).coerceIn(0f, SHEET_EXPANDED_FRACTION)
                                        coroutineScope.launch { sheetFraction.snapTo(next) }
                                    },
                                    onDragEnd = { settleSheet(0f) },
                                    onDragCancel = { settleSheet(0f) }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp, bottom = 2.dp)
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color.semanticSecondaryText.copy(alpha = 0.28f))
                        )

                        // 1. Minimal header: Surah · Ayah small & muted, close button right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = WordExplorerHorizontalPadding, end = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val headerLabel = buildString {
                                if (surahMeta != null) {
                                    append(surahMeta.nameEnglish)
                                } else {
                                    append("Surah ${currentWord.surahNumber}")
                                }
                                if (currentWord.verseNumber > 0) {
                                    append(" · Ayah ")
                                    append(currentWord.verseNumber)
                                }
                            }
                            Text(
                                text = headerLabel,
                                fontFamily = SpaceGrotesk,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.semanticMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("word_explorer_header_ref")
                            )

                            IconButton(
                                onClick = { dismissWithAnimation() },
                                modifier = Modifier.testTag("word_explorer_close_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close Word Explorer",
                                    tint = Color.semanticSecondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Single unified LazyColumn (no nested list, no 300dp height cap)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("word_explorer_list"),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        // 2. Ayah Strip
                        item(key = "ayah_strip") {
                            Spacer(modifier = Modifier.height(6.dp))
                            AyahWordStrip(
                                verseTextArabic = verseTextArabic,
                                verseWords = verseWords,
                                selectedTokenIndex = currentWord.tokenIndex,
                                accentColor = accentColor,
                                isDark = isDark,
                                onSelectWord = ::selectWord,
                                modifier = Modifier.padding(horizontal = WordExplorerHorizontalPadding)
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // 3. Hero (48sp Arabic, transliteration, meaning, RTL swipe left/right)
                        item(key = "hero") {
                            var dragDeltaX by remember(currentWord) { mutableFloatStateOf(0f) }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(verseWords, currentWordPosInAyah) {
                                        if (verseWords.size <= 1) return@pointerInput
                                        val thresholdPx = 56.dp.toPx()
                                        detectHorizontalDragGestures(
                                            onHorizontalDrag = { change, dragAmount ->
                                                change.consume()
                                                dragDeltaX = (dragDeltaX + dragAmount).coerceIn(-thresholdPx * 1.4f, thresholdPx * 1.4f)
                                            },
                                            onDragEnd = {
                                                // RTL navigation: swipe right -> next word (to the left in Arabic),
                                                // swipe left -> previous word (to the right in Arabic)
                                                if (dragDeltaX > thresholdPx && currentWordPosInAyah < verseWords.lastIndex) {
                                                    selectWord(verseWords[currentWordPosInAyah + 1])
                                                } else if (dragDeltaX < -thresholdPx && currentWordPosInAyah > 0) {
                                                    selectWord(verseWords[currentWordPosInAyah - 1])
                                                }
                                                dragDeltaX = 0f
                                            },
                                            onDragCancel = { dragDeltaX = 0f }
                                        )
                                    }
                                    .semantics {
                                        contentDescription = buildString {
                                            append("Selected word ${currentWord.exactArabic}")
                                            if (currentWord.transliteration.isNotBlank()) append(", ${currentWord.transliteration}")
                                            if (currentWord.meaning.isNotBlank()) append(", ${currentWord.meaning}")
                                            if (verseWords.size > 1) append(". Swipe left or right to switch words.")
                                        }
                                    }
                                    .testTag("word_explorer_hero")
                            ) {
                                AnimatedContent(
                                    targetState = currentWord,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(150))
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateContentSize(animationSpec = tween(150)),
                                    label = "word_explorer_hero_fade"
                                ) { word ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .graphicsLayer {
                                                translationX = dragDeltaX * 0.35f
                                            }
                                            .padding(horizontal = WordExplorerHorizontalPadding),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = word.exactArabic,
                                                fontFamily = AmiriFont,
                                                fontSize = 48.sp,
                                                lineHeight = 68.sp,
                                                color = Color.semanticPrimaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 68.dp)
                                            )
                                        }

                                        if (word.transliteration.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = word.transliteration,
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = accentColor,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        if (word.meaning.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = word.meaning,
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 14.sp,
                                                lineHeight = 20.sp,
                                                color = Color.semanticSecondaryText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        if (verseWords.size > 1) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Word ${currentWordPosInAyah + 1} of ${verseWords.size}",
                                                fontFamily = SpaceGrotesk,
                                                fontSize = 11.5.sp,
                                                color = Color.semanticMutedText,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.testTag("word_explorer_word_counter")
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // 4. Grammar Line (ROOT spaced, LEMMA, PART OF SPEECH — missing fields hidden)
                        val hasGrammar = currentWord.root.isNotBlank() ||
                            currentWord.lemma.isNotBlank() ||
                            currentWord.partOfSpeech.isNotBlank()
                        if (hasGrammar) {
                            item(key = "grammar") {
                                WordGrammarLine(
                                    root = currentWord.root,
                                    lemma = currentWord.lemma,
                                    partOfSpeech = currentWord.partOfSpeech,
                                    showPosExplanation = showPosExplanation,
                                    onTogglePosExplanation = { showPosExplanation = !showPosExplanation },
                                    accentColor = accentColor,
                                    modifier = Modifier.padding(horizontal = WordExplorerHorizontalPadding)
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }

                        // 5. Forms of this root (hidden when no root)
                        val rootLemmas = explorerData?.rootLemmas.orEmpty()
                        if (currentWord.root.isNotBlank() && rootLemmas.isNotEmpty()) {
                            item(key = "root_forms") {
                                val totalRootWords = remember(currentWord.root, indexReady) {
                                    QuranData.getStatsForRoot(context, currentWord.root)?.wordCount
                                        ?: rootLemmas.sumOf { it.wordCount }
                                }
                                RootLemmaChipsRow(
                                    lemmas = rootLemmas,
                                    totalRootWordCount = totalRootWords,
                                    selectedLemma = selectedLemmaFilter,
                                    accentColor = accentColor,
                                    isDark = isDark,
                                    onSelectLemma = { newFilter ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedLemmaFilter = newFilter
                                    }
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }

                        // 6. Across the Quran: count line + slim 114-bar frequency strip
                        item(key = "across_quran") {
                            val data = explorerData
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = WordExplorerHorizontalPadding)
                            ) {
                                Text(
                                    text = "ACROSS THE QURAN",
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.9.sp,
                                    color = Color.semanticMutedText
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                if (data == null) {
                                    Text(
                                        text = "Loading occurrences…",
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 14.sp,
                                        color = Color.semanticMutedText
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.semanticBorder.copy(alpha = 0.14f))
                                    )
                                } else {
                                    val inspectedSurah = previewSurahMeta ?: activeFilterSurahMeta
                                    val countLine = if (inspectedSurah != null) {
                                        val sCount = data.surahWordCounts.getOrElse(inspectedSurah.number - 1) { 0 }
                                        val sAyahCount = data.occurrences.count { it.surahNumber == inspectedSurah.number }
                                        if (sCount <= 0) {
                                            "${inspectedSurah.number}. ${inspectedSurah.nameEnglish} · None"
                                        } else {
                                            "${inspectedSurah.number}. ${inspectedSurah.nameEnglish} · ${QuranData.formatOccurrenceCountLine(sCount, sAyahCount)}"
                                        }
                                    } else {
                                        QuranData.formatOccurrenceCountLine(data.totalWordCount, data.totalAyahCount)
                                    }

                                    Text(
                                        text = countLine,
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.semanticPrimaryText,
                                        modifier = Modifier.testTag("word_explorer_count_line")
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    SurahFrequencyStrip(
                                        surahWordCounts = data.surahWordCounts,
                                        selectedSurahNumber = selectedSurahFilter,
                                        activeSurahNumber = previewSurahNumber,
                                        accentColor = accentColor,
                                        isDark = isDark,
                                        onSelectSurah = { tappedSurah ->
                                            selectedSurahFilter = if (selectedSurahFilter == tappedSurah) null else tappedSurah
                                        },
                                        onPreviewSurahChange = { previewSurahNumber = it }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(24.dp))
                        }

                        // Thin divider separating summary from occurrences list
                        item(key = "occurrences_divider") {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = WordExplorerHorizontalPadding),
                                color = dividerColor,
                                thickness = 0.75.dp
                            )
                        }

                        // 7. Filter indicator header at top of occurrences list (when filtered)
                        val hasSurahFilter = selectedSurahFilter != null
                        val hasLemmaFilterOnRoot = currentWord.root.isNotBlank() && selectedLemmaFilter != null
                        if (hasSurahFilter || hasLemmaFilterOnRoot) {
                            item(key = "filter_bar") {
                                val filterParts = buildList {
                                    if (hasLemmaFilterOnRoot) add("Form $selectedLemmaFilter")
                                    if (activeFilterSurahMeta != null) add(activeFilterSurahMeta.nameEnglish)
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = WordExplorerHorizontalPadding, end = 12.dp, top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Showing: ${filterParts.joinToString(" · ")}",
                                        fontFamily = SpaceGrotesk,
                                        fontSize = 12.5.sp,
                                        color = Color.semanticSecondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(role = Role.Button) {
                                                selectedSurahFilter = null
                                                selectedLemmaFilter = null
                                            }
                                            .padding(horizontal = 12.dp)
                                            .testTag("word_explorer_clear_filter"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Clear",
                                            fontFamily = SpaceGrotesk,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        )
                                    }
                                }
                            }
                        }

                        // Occurrence rows
                        val activeData = explorerData
                        if (activeData != null && filteredOccurrences.isEmpty()) {
                            item(key = "empty_filtered") {
                                Text(
                                    text = if (activeFilterSurahMeta != null) {
                                        "No occurrences in ${activeFilterSurahMeta.nameEnglish}."
                                    } else {
                                        "No matching occurrences found."
                                    },
                                    fontFamily = SpaceGrotesk,
                                    fontSize = 13.5.sp,
                                    color = Color.semanticMutedText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = WordExplorerHorizontalPadding, vertical = 28.dp)
                                )
                            }
                        } else if (activeData != null) {
                            itemsIndexed(
                                items = filteredOccurrences,
                                key = { _, occ -> "${occ.surahNumber}:${occ.verseNumber}" },
                                contentType = { _, _ -> "occurrence_row" }
                            ) { index, occ ->
                                val isCurrentVerse = occ.surahNumber == currentWord.surahNumber &&
                                    occ.verseNumber == currentWord.verseNumber
                                WordExplorerOccurrenceRow(
                                    occurrence = occ,
                                    matchMode = activeData.mode,
                                    matchKey = activeData.matchKey,
                                    isCurrentVerse = isCurrentVerse,
                                    selectedTranslation = selectedTranslation,
                                    accentColor = accentColor,
                                    isDark = isDark,
                                    onClick = {
                                        onNavigateToVerse(occ.surahNumber, occ.verseNumber)
                                        dismissWithAnimation()
                                    }
                                )
                                if (index < filteredOccurrences.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = WordExplorerHorizontalPadding),
                                        color = dividerColor.copy(alpha = if (isDark) 0.45f else 0.55f),
                                        thickness = 0.5.dp
                                    )
                                }
                            }
                        }

                        item(key = "list_end_spacer") {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // Bottom Copy Action (pinned calmly above navigation bar insets)
                    HorizontalDivider(color = dividerColor, thickness = 0.75.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(sheetBg)
                            .navigationBarsPadding()
                            .padding(horizontal = WordExplorerHorizontalPadding, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val copyPayload = remember(currentWord, surahMeta) {
                            buildString {
                                append(currentWord.exactArabic)
                                if (currentWord.transliteration.isNotBlank()) {
                                    append("\n")
                                    append(currentWord.transliteration)
                                }
                                if (currentWord.meaning.isNotBlank()) {
                                    append("\n")
                                    append(currentWord.meaning)
                                }
                                val refName = surahMeta?.nameEnglish ?: "Surah ${currentWord.surahNumber}"
                                if (currentWord.verseNumber > 0) {
                                    append("\n")
                                    append("$refName ${currentWord.surahNumber}:${currentWord.verseNumber}")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) {
                                    clipboardManager.setText(AnnotatedString(copyPayload))
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    copyConfirmed = true
                                }
                                .semantics {
                                    contentDescription = "Copy word, transliteration, meaning, and reference"
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("word_explorer_copy_button"),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (copyConfirmed) Icons.Default.Check else Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = if (copyConfirmed) accentColor else Color.semanticSecondaryText,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (copyConfirmed) "Copied" else "Copy word & reference",
                                fontFamily = SpaceGrotesk,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (copyConfirmed) accentColor else Color.semanticPrimaryText
                            )
                        }
                    }
                }
            }
        }
    }
}
