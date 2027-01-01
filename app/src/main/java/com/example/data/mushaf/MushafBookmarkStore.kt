package com.example.data.mushaf

import android.content.Context
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.MushafAyahBookmarkEntity
import com.example.data.db.MushafBookmarkTabEntity
import com.example.data.model.QuranTranslation
import com.example.data.util.QuranData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

sealed interface AddTabResult {
    data class Success(val tab: MushafBookmarkTabEntity) : AddTabResult
    data class Error(val message: String) : AddTabResult
}

data class MushafVerseContent(
    val surahNumber: Int,
    val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val unicodeArabic: String,
    val translationText: String,
    val translationLanguage: QuranTranslation
)

object MushafBookmarkStore {
    const val MAX_TAB_NAME_LENGTH = 15

    private const val APP_PREFS_NAME = "fivelight_prefs"
    private const val KEY_QURAN_TRANSLATION = "quran_translation"

    // Default tabs: Recitation (green), Memorize (amber), Tadabbur (pink)
    val DEFAULT_TABS: List<MushafBookmarkTabEntity> = listOf(
        MushafBookmarkTabEntity(
            id = "recitation",
            name = "Recitation",
            colorHex = 0xFF248A3DL,
            sortOrder = 0,
            isDefault = true
        ),
        MushafBookmarkTabEntity(
            id = "memorize",
            name = "Memorize",
            colorHex = 0xFFD9822EL,
            sortOrder = 1,
            isDefault = true
        ),
        MushafBookmarkTabEntity(
            id = "tadabbur",
            name = "Tadabbur",
            colorHex = 0xFFC85A82L,
            sortOrder = 2,
            isDefault = true
        )
    )

    // Curated colour palette for custom bookmark tabs
    val TAB_COLOR_OPTIONS: List<Long> = listOf(
        0xFF248A3DL, // Green
        0xFFD9822EL, // Amber
        0xFFC85A82L, // Pink
        0xFF3B82F6L, // Blue
        0xFF7C5CD6L, // Violet
        0xFF0E8A8AL, // Teal
        0xFF8D6B1EL, // Gold
        0xFFC65345L  // Terracotta
    )

    fun observeTabs(context: Context): Flow<List<MushafBookmarkTabEntity>> {
        return AppDatabase.getDatabase(context.applicationContext).mushafBookmarkDao().observeTabs()
    }

    fun observeAllAyahBookmarks(context: Context): Flow<List<MushafAyahBookmarkEntity>> {
        return AppDatabase.getDatabase(context.applicationContext).mushafBookmarkDao().observeAllAyahBookmarks()
    }

    suspend fun ensureDefaultTabs(context: Context) = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getDatabase(context.applicationContext).mushafBookmarkDao()
        if (dao.getTabsDirect().isEmpty()) {
            val now = System.currentTimeMillis()
            dao.insertTabs(DEFAULT_TABS.map { it.copy(createdAt = now) })
        }
    }

    fun getSelectedTranslation(context: Context): QuranTranslation {
        val prefs = context.applicationContext.getSharedPreferences(APP_PREFS_NAME, Context.MODE_PRIVATE)
        return QuranTranslation.fromId(prefs.getString(KEY_QURAN_TRANSLATION, null))
    }

    /**
     * Loads the Unicode Arabic text and selected-language translation strictly from the existing
     * Quran reader's data source (QuranData), matched by surah:ayah. Never uses QPC glyph codes.
     */
    suspend fun loadVerseContent(
        context: Context,
        surahNumber: Int,
        ayahNumber: Int
    ): MushafVerseContent = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val translationLang = getSelectedTranslation(appContext)
        val surahMeta = QuranData.SURAHS_DIRECTORY.firstOrNull { it.number == surahNumber }
        val verse = QuranData.getVerse(appContext, surahNumber, ayahNumber)
        val translation = QuranData.getTranslation(appContext, surahNumber, ayahNumber, translationLang)
            ?.takeIf { it.isNotBlank() }
            ?: verse?.translationFor(translationLang).orEmpty()

        MushafVerseContent(
            surahNumber = surahNumber,
            ayahNumber = ayahNumber,
            surahNameEnglish = surahMeta?.nameEnglish ?: "Surah $surahNumber",
            surahNameArabic = surahMeta?.nameArabic.orEmpty(),
            unicodeArabic = verse?.textArabic.orEmpty(),
            translationText = translation,
            translationLanguage = translationLang
        )
    }

    /**
     * Matches QuranScreen.kt's exact Copy / Share text format using Unicode Arabic only.
     */
    fun formatVerseCopyShareText(content: MushafVerseContent): String {
        return buildString {
            append(content.unicodeArabic)
            if (content.translationText.isNotBlank()) {
                append("\n\n")
                append(content.translationText)
            }
            append("\n\n— Surah ")
            append(content.surahNameEnglish)
            append(" (")
            append(content.surahNumber)
            append(":")
            append(content.ayahNumber)
            append(")")
        }
    }

    /**
     * Toggles saving/removing (surah:ayah) inside the specified tab.
     * Also keeps the existing `quran_bookmarks` table in the same Room database (`fivelight_db`)
     * updated with Unicode Arabic & translation so the existing backup captures the saved ayah.
     */
    suspend fun toggleAyahInTab(
        context: Context,
        tabId: String,
        surahNumber: Int,
        ayahNumber: Int
    ): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val db = AppDatabase.getDatabase(appContext)
        val mushafDao = db.mushafBookmarkDao()
        val existing = mushafDao.getAyahBookmark(tabId, surahNumber, ayahNumber)
        val now = System.currentTimeMillis()

        if (existing != null) {
            mushafDao.deleteAyahBookmark(tabId, surahNumber, ayahNumber)
            if (mushafDao.countTabsForAyah(surahNumber, ayahNumber) == 0) {
                db.bookmarkDao().markBookmarkDeleted(surahNumber, ayahNumber, now)
            }
            false
        } else {
            mushafDao.upsertAyahBookmark(
                MushafAyahBookmarkEntity(
                    tabId = tabId,
                    surahNumber = surahNumber,
                    ayahNumber = ayahNumber,
                    savedAt = now
                )
            )
            syncVerseIntoQuranBookmarks(appContext, db, surahNumber, ayahNumber, now)
            true
        }
    }

    suspend fun removeAyahFromTab(
        context: Context,
        tabId: String,
        surahNumber: Int,
        ayahNumber: Int
    ) = withContext(Dispatchers.IO) {
        val db = AppDatabase.getDatabase(context.applicationContext)
        val mushafDao = db.mushafBookmarkDao()
        mushafDao.deleteAyahBookmark(tabId, surahNumber, ayahNumber)
        if (mushafDao.countTabsForAyah(surahNumber, ayahNumber) == 0) {
            db.bookmarkDao().markBookmarkDeleted(surahNumber, ayahNumber, System.currentTimeMillis())
        }
    }

    suspend fun addCustomTab(
        context: Context,
        rawName: String,
        colorHex: Long
    ): AddTabResult = withContext(Dispatchers.IO) {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) {
            return@withContext AddTabResult.Error("Tab name cannot be empty.")
        }
        if (trimmed.length > MAX_TAB_NAME_LENGTH) {
            return@withContext AddTabResult.Error("Max $MAX_TAB_NAME_LENGTH characters.")
        }
        val dao = AppDatabase.getDatabase(context.applicationContext).mushafBookmarkDao()
        val existingTabs = dao.getTabsDirect()
        val normalizedNew = trimmed.lowercase(Locale.US)
        if (existingTabs.any { it.name.trim().lowercase(Locale.US) == normalizedNew }) {
            return@withContext AddTabResult.Error("A tab with that name already exists.")
        }

        val nextOrder = (existingTabs.maxOfOrNull { it.sortOrder } ?: -1) + 1
        val entity = MushafBookmarkTabEntity(
            id = "custom_${UUID.randomUUID()}",
            name = trimmed,
            colorHex = colorHex,
            sortOrder = nextOrder,
            isDefault = false,
            createdAt = System.currentTimeMillis()
        )
        dao.insertTab(entity)
        AddTabResult.Success(entity)
    }

    private suspend fun syncVerseIntoQuranBookmarks(
        context: Context,
        db: AppDatabase,
        surahNumber: Int,
        ayahNumber: Int,
        now: Long
    ) {
        val content = loadVerseContent(context, surahNumber, ayahNumber)
        val existing = db.bookmarkDao().getBookmarkByVerse(surahNumber, ayahNumber)
        db.bookmarkDao().addBookmark(
            BookmarkEntity(
                id = existing?.id ?: 0L,
                surahNumber = surahNumber,
                verseNumber = ayahNumber,
                surahNameEnglish = content.surahNameEnglish,
                surahNameArabic = content.surahNameArabic,
                verseTextArabic = content.unicodeArabic,
                verseTextTranslation = content.translationText,
                timestamp = now,
                updatedAt = now,
                isDeleted = false
            )
        )
    }
}
