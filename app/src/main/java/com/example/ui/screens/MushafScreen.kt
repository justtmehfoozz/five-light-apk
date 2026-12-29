package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.mushaf.MushafBundle
import com.example.data.mushaf.MushafLine
import com.example.data.mushaf.MushafLineType
import com.example.data.mushaf.MushafPageData
import com.example.data.mushaf.MushafRepository
import com.example.ui.theme.AmiriFont
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticSecondaryText
import com.example.ui.theme.semanticSurface
import kotlinx.coroutines.flow.distinctUntilChanged

private sealed interface MushafLoadState {
    data object Loading : MushafLoadState
    data class Ready(val bundle: MushafBundle, val initialPage: Int) : MushafLoadState
    data class Error(val message: String) : MushafLoadState
}

@Composable
fun MushafScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadState by remember { mutableStateOf<MushafLoadState>(MushafLoadState.Loading) }

    LaunchedEffect(context) {
        loadState = try {
            val bundle = MushafRepository.load(context)
            val savedPage = MushafRepository.getLastPage(context, bundle.totalPages)
            MushafLoadState.Ready(bundle = bundle, initialPage = savedPage)
        } catch (e: Exception) {
            MushafLoadState.Error(e.message ?: "Unable to load Mushaf files.")
        }
    }

    val bgColor = MaterialTheme.colorScheme.background
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("mushaf_screen")
    ) {
        when (val state = loadState) {
            MushafLoadState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = Color.semanticPrimaryAccent,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Loading Mushaf…",
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        color = secondaryText
                    )
                }
            }

            is MushafLoadState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Mushaf Unavailable",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = primaryText
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.message,
                        fontFamily = SpaceGrotesk,
                        fontSize = 14.sp,
                        color = secondaryText,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("mushaf_error_back_button")
                    ) {
                        Text(
                            text = "Go Back",
                            fontFamily = SpaceGrotesk,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.semanticPrimaryAccent
                        )
                    }
                }
            }

            is MushafLoadState.Ready -> {
                MushafReaderContent(
                    bundle = state.bundle,
                    initialPage = state.initialPage,
                    onBack = onBack
                )
            }
        }
    }
}

@Composable
private fun MushafReaderContent(
    bundle: MushafBundle,
    initialPage: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = Color.semanticPrimaryText
    val secondaryText = Color.semanticSecondaryText
    val mutedText = Color.semanticMutedText
    val accentColor = Color.semanticPrimaryAccent
    val borderColor = Color.semanticBorder
    val surfaceColor = Color.semanticSurface

    var showCreditsDialog by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(
        initialPage = (initialPage - 1).coerceIn(0, bundle.totalPages - 1),
        pageCount = { bundle.totalPages }
    )

    // Persist the last viewed page whenever the user settles on a page.
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage + 1 }
            .distinctUntilChanged()
            .collect { pageNumber ->
                MushafRepository.saveLastPage(context, pageNumber)
            }
    }

    val currentPageNumber = pagerState.currentPage + 1
    val currentPageData = bundle.getPage(currentPageNumber)
    val headerSurah = currentPageData?.headerSurah

    val pageHorizontalPadding = 12.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar (keeps standard LTR chrome so Back stays on the left)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("mushaf_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = primaryText
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = headerSurah?.nameEnglish ?: "Mushaf",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (headerSurah != null) {
                        Text(
                            text = headerSurah.nameArabic,
                            fontFamily = AmiriFont,
                            fontSize = 13.sp,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                TextButton(
                    onClick = { showCreditsDialog = true },
                    modifier = Modifier.testTag("mushaf_credits_button")
                ) {
                    Text(
                        text = "Credits",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = accentColor
                    )
                }
            }
        }

        HorizontalDivider(color = borderColor.copy(alpha = 0.5f), thickness = 0.75.dp)

        // Single font size computed across ALL 610 pages so the widest line fits without wrapping.
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val contentWidthPx = with(density) {
                (maxWidth - pageHorizontalPadding * 2).toPx().coerceAtLeast(1f)
            }
            val contentHeight = maxHeight

            val globalFontSizePx = remember(contentWidthPx, bundle.maxNormalizedLineWidth) {
                // 0.96 safety factor accounts for Nastaleeq glyph side-bearings and sub-pixel rounding.
                (contentWidthPx / bundle.maxNormalizedLineWidth) * 0.96f
            }
            val pageFontSize: TextUnit = with(density) { globalFontSizePx.toSp() }
            val centeredWordGap: Dp = with(density) {
                (globalFontSizePx * MushafRepository.CENTERED_WORD_GAP_RATIO).toDp()
            }

            // Right-to-left HorizontalPager across all 610 pages (swipe left-to-right moves 1 -> 2 -> ... -> 610).
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    key = { index -> index + 1 },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mushaf_pager")
                ) { pageIndex ->
                    val pageData = bundle.getPage(pageIndex + 1)
                    if (pageData != null) {
                        MushafPageView(
                            pageData = pageData,
                            mushafFontFamily = bundle.fontFamily,
                            fontSize = pageFontSize,
                            centeredWordGap = centeredWordGap,
                            horizontalPadding = pageHorizontalPadding,
                            availableHeight = contentHeight,
                            wordColor = primaryText,
                            surahBannerBg = surfaceColor,
                            surahBannerBorder = borderColor,
                            surahBannerText = primaryText,
                            surahBannerSecondary = secondaryText
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = borderColor.copy(alpha = 0.5f), thickness = 0.75.dp)

        // Bottom page number indicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$currentPageNumber",
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = mutedText,
                modifier = Modifier.testTag("mushaf_page_number")
            )
        }
    }

    if (showCreditsDialog) {
        AlertDialog(
            onDismissRequest = { showCreditsDialog = false },
            containerColor = surfaceColor,
            title = {
                Text(
                    text = "Credits",
                    fontFamily = SpaceGrotesk,
                    fontWeight = FontWeight.Bold,
                    color = primaryText
                )
            },
            text = {
                Text(
                    text = bundle.creditsText,
                    fontFamily = SpaceGrotesk,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = secondaryText
                )
            },
            confirmButton = {
                TextButton(onClick = { showCreditsDialog = false }) {
                    Text(
                        text = "Close",
                        fontFamily = SpaceGrotesk,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                }
            },
            modifier = Modifier.testTag("mushaf_credits_dialog")
        )
    }
}

@Composable
private fun MushafPageView(
    pageData: MushafPageData,
    mushafFontFamily: FontFamily,
    fontSize: TextUnit,
    centeredWordGap: Dp,
    horizontalPadding: Dp,
    availableHeight: Dp,
    wordColor: Color,
    surahBannerBg: Color,
    surahBannerBorder: Color,
    surahBannerText: Color,
    surahBannerSecondary: Color
) {
    // Pages 1 & 2 have 8 lines and page 610 has 10 lines; all others have 15 lines.
    val isShortPage = pageData.lines.size < 15
    val verticalPadding = if (isShortPage) 20.dp else 10.dp
    val lineArrangement = if (isShortPage) {
        Arrangement.spacedBy(
            space = ((availableHeight - verticalPadding * 2) / 22f).coerceIn(8.dp, 18.dp),
            alignment = Alignment.CenterVertically
        )
    } else {
        Arrangement.SpaceEvenly
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        verticalArrangement = lineArrangement,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        pageData.lines.forEach { line ->
            when (line.type) {
                MushafLineType.SURAH_NAME -> {
                    MushafSurahNameBanner(
                        line = line,
                        backgroundColor = surahBannerBg,
                        borderColor = surahBannerBorder,
                        primaryText = surahBannerText,
                        secondaryText = surahBannerSecondary
                    )
                }

                MushafLineType.BASMALLAH,
                MushafLineType.AYAH -> {
                    MushafWordLine(
                        line = line,
                        mushafFontFamily = mushafFontFamily,
                        fontSize = fontSize,
                        centeredWordGap = centeredWordGap,
                        wordColor = wordColor
                    )
                }
            }
        }
    }
}

@Composable
private fun MushafWordLine(
    line: MushafLine,
    mushafFontFamily: FontFamily,
    fontSize: TextUnit,
    centeredWordGap: Dp,
    wordColor: Color
) {
    val arrangement = if (line.isCentered) {
        Arrangement.spacedBy(centeredWordGap, Alignment.CenterHorizontally)
    } else {
        Arrangement.SpaceBetween
    }

    // Explicit RTL Row with separate Text per word; never wrap.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            line.words.forEach { wordText ->
                Text(
                    text = wordText,
                    fontFamily = mushafFontFamily,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.9f,
                    color = wordColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible
                )
            }
        }
    }
}

@Composable
private fun MushafSurahNameBanner(
    line: MushafLine,
    backgroundColor: Color,
    borderColor: Color,
    primaryText: Color,
    secondaryText: Color
) {
    val surah = line.surah ?: return
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor, shape)
            .border(width = 0.75.dp, color = borderColor, shape = shape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
        ) {
            Text(
                text = surah.nameEnglish,
                fontFamily = SpaceGrotesk,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = secondaryText,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = surah.nameArabic,
                fontFamily = AmiriFont,
                fontSize = 17.sp,
                color = primaryText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
