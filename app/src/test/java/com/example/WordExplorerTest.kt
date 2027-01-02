package com.example

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.QuranAudioRepository
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.model.WordMatchMode
import com.example.data.repository.AppRepository
import com.example.data.util.QuranData
import com.example.ui.components.WordExplorerBottomSheet
import com.example.ui.theme.FiveLightTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class WordExplorerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        QuranData.preloadWordExplorer(context)
    }

    @Test
    fun testEveryWordOfAlFatihahMatchesVerseAndAudio() {
        assertNull(QuranData.getSurahBismillah(1))
        val fatihah = QuranData.getVersesForSurah(context, 1)
        assertEquals(7, fatihah.size)

        for (v in fatihah) {
            val expectedUrl = "https://everyayah.com/data/Alafasy_128kbps/00100${v.verseNumber}.mp3"
            assertEquals(expectedUrl, QuranAudioRepository.getCanonicalVerseAudioUrl(1, v.verseNumber))

            val tokens = v.textArabic.trim().split(Regex("\\s+"))
            val words = QuranData.getWordsForVerse(context, 1, v.verseNumber)
            assertEquals("Word count mismatch for 1:${v.verseNumber}", tokens.size, words.size)

            words.forEach { word ->
                val lookedUp = QuranData.getWordInfo(context, 1, v.verseNumber, word.tokenIndex)
                assertNotNull(lookedUp)
                assertEquals(word.exactArabic, lookedUp?.exactArabic)
                assertEquals(v.verseNumber, lookedUp?.verseNumber)
            }
        }
    }

    @Test
    fun testLaCountsShowBothWordAndAyahCounts() {
        val laWord = QuranData.getWordInfo(context, 2, 2, 2) // لَا in 2:2
        assertNotNull(laWord)
        assertEquals("لَا", laWord!!.exactArabic)

        val stats = QuranData.getStatsForLemma(context, laWord.lemma)
        assertNotNull(stats)
        assertEquals(1738, stats!!.wordCount)
        assertEquals(1284, stats.ayahCount)
        assertEquals(
            "1738 times in 1284 ayahs",
            QuranData.formatOccurrenceCountLine(stats.wordCount, stats.ayahCount)
        )
    }

    @Test
    fun testRootlessLemmalessWordsUseExactNormalizedCountAndNeverZero() {
        // Baqarah 2:1 الٓمٓ (no root, no lemma, Quranic Initials)
        val alm = QuranData.getWordInfo(context, 2, 1, 0)
        assertNotNull(alm)
        assertEquals("", alm!!.root)
        assertEquals("", alm.lemma)
        assertEquals("Quranic Initials", alm.partOfSpeech)

        val almData = QuranData.getWordExplorerData(context, alm)
        assertEquals(WordMatchMode.EXACT, almData.mode)
        assertEquals(6, almData.totalWordCount)
        assertEquals(6, almData.totalAyahCount)
        assertEquals(
            listOf("2:1", "3:1", "29:1", "30:1", "31:1", "32:1"),
            almData.occurrences.map { "${it.surahNumber}:${it.verseNumber}" }
        )
        assertEquals(
            "6 times in 6 ayahs",
            QuranData.formatOccurrenceCountLine(almData.totalWordCount, almData.totalAyahCount)
        )
        assertTrue(almData.rootLemmas.isEmpty())

        // True hapax: Al-A'raf 7:1 الٓمٓصٓ
        val alms = QuranData.getWordInfo(context, 7, 1, 0)
        assertNotNull(alms)
        val almsData = QuranData.getWordExplorerData(context, alms!!)
        assertEquals(1, almsData.totalWordCount)
        assertEquals(1, almsData.totalAyahCount)
        assertEquals(
            "Appears once in the Quran",
            QuranData.formatOccurrenceCountLine(almsData.totalWordCount, almsData.totalAyahCount)
        )
    }

    @Test
    fun testLongAyah2_282AndEveryPosHasExplanation() {
        val v282 = QuranData.getVerse(context, 2, 282)
        assertNotNull(v282)
        val tokens = v282!!.textArabic.trim().split(Regex("\\s+"))
        val words = QuranData.getWordsForVerse(context, 2, 282)
        assertEquals(144, tokens.size)
        assertEquals(128, words.size)

        // Verify every non-empty POS across the dataset has a fixed one-line explanation
        val jsonStr = context.assets.open("quran_word_explorer.json").bufferedReader().use { it.readText() }
        val vObj = org.json.JSONObject(jsonStr).getJSONObject("v")
        val seenPos = HashSet<String>()
        val keys = vObj.keys()
        while (keys.hasNext()) {
            val arr = vObj.getJSONArray(keys.next())
            for (i in 0 until arr.length()) {
                val pos = arr.getJSONArray(i).getString(6)
                if (pos.isNotBlank()) seenPos.add(pos)
            }
        }
        for (pos in seenPos) {
            val explanation = QuranData.getPartOfSpeechExplanation(pos)
            assertTrue("Missing POS explanation for '$pos'", !explanation.isNullOrBlank())
        }
    }

    @Test
    fun testOneTimeAlFatihahMigrationShiftsOnceAndNeverDoubleShifts() = runBlocking {
        val prefs = context.getSharedPreferences("fivelight_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear()
            .putInt("last_read_surah", 1)
            .putInt("last_read_verse", 2)
            .putInt("last_read_verse_index", 1)
            .putString(
                "recently_read_json",
                """[{"surahNumber":1,"surahNameEnglish":"Al-Fatihah","surahNameArabic":"الفاتحة","verseNumber":6,"verseIndex":5,"timestamp":1000}]"""
            )
            .commit()

        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            db.bookmarkDao().addBookmark(
                BookmarkEntity(
                    surahNumber = 1,
                    verseNumber = 2,
                    surahNameEnglish = "Al-Fatihah",
                    surahNameArabic = "الفاتحة",
                    verseTextArabic = "old",
                    verseTextTranslation = "old"
                )
            )

            val repo = AppRepository(db, context)
            repo.migrateAlFatihahBookmarksIfNeeded()

            assertEquals(3, repo.lastReadPosition.value?.verseNumber)
            assertEquals(7, repo.recentlyReadList.value.first().verseNumber)
            val bmsAfterFirst = db.bookmarkDao().getBookmarksForSurahDirect(1)
            assertEquals(1, bmsAfterFirst.size)
            assertEquals(3, bmsAfterFirst.first().verseNumber)

            // Re-running migration must NOT shift again
            val repo2 = AppRepository(db, context)
            repo2.migrateAlFatihahBookmarksIfNeeded()
            assertEquals(3, repo2.lastReadPosition.value?.verseNumber)
            assertEquals(7, repo2.recentlyReadList.value.first().verseNumber)
            assertEquals(3, db.bookmarkDao().getBookmarksForSurahDirect(1).first().verseNumber)
        } finally {
            db.close()
        }
    }

    @Test
    fun testWordExplorerSheetRendersAndNavigatesInDarkAndLightModes() {
        val word = QuranData.getWordInfo(context, 1, 2, 0)!! // ٱلْحَمْدُ
        var navigated: Pair<Int, Int>? = null

        composeTestRule.setContent {
            FiveLightTheme(appearanceMode = com.example.data.model.AppearanceMode.DARK) {
                WordExplorerBottomSheet(
                    wordInfo = word,
                    onNavigateToVerse = { s, v -> navigated = s to v },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("word_explorer_bottom_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Al-Fatihah · Ayah 2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_explorer_pos_button").performClick()
        composeTestRule.onNodeWithTag("word_explorer_pos_explanation").assertIsDisplayed()
        composeTestRule.onNodeWithTag("word_explorer_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("word_explorer_occ_1_2"))
        composeTestRule.onNodeWithTag("word_explorer_occ_1_2").performClick()
        assertEquals(1 to 2, navigated)
    }

    @Test
    fun testWordExplorerSheetLightModeBaqarahRootless() {
        val alm = QuranData.getWordInfo(context, 2, 1, 0)!! // الٓمٓ
        composeTestRule.setContent {
            FiveLightTheme(appearanceMode = com.example.data.model.AppearanceMode.LIGHT) {
                WordExplorerBottomSheet(
                    wordInfo = alm,
                    onNavigateToVerse = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Al-Baqarah · Ayah 1").assertIsDisplayed()
        composeTestRule.onNodeWithText("6 times in 6 ayahs").assertIsDisplayed()
    }
}
