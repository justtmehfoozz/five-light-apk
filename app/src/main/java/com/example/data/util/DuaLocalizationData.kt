package com.example.data.util

import android.content.Context
import android.util.Log
import com.example.data.model.QuranTranslation
import org.json.JSONObject

data class ResolvedDuaContent(
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val reference: String,
    val authenticityGrade: String,
    val benefitOrNotes: String,
    val recommendedCount: String
)

object DuaLocalizationData {

    private const val ASSET_FILE = "dua_library_roman_urdu.json"
    private const val TAG = "DuaLocalizationData"
    private const val THREE_QULS_ID = "prot_4"
    private val THREE_QULS_SURAHS = listOf(112, 113, 114)

    private data class RomanUrduBundle(
        val screenText: Map<String, String>,
        val grades: Map<String, String>,
        val categories: Map<String, Pair<String, String>>,
        val duas: Map<String, List<String>>
    )

    @Volatile
    private var cachedBundle: RomanUrduBundle? = null

    @Synchronized
    private fun ensureLoaded(context: Context): RomanUrduBundle {
        cachedBundle?.let { return it }
        val loaded = try {
            val raw = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)

            val screenTextMap = mutableMapOf<String, String>()
            root.optJSONObject("screen_text")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optString(key, "")
                    if (value.isNotEmpty()) screenTextMap[key] = value
                }
            }

            val gradesMap = mutableMapOf<String, String>()
            root.optJSONObject("grades")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optString(key, "")
                    if (value.isNotEmpty()) gradesMap[key] = value
                }
            }

            val categoriesMap = mutableMapOf<String, Pair<String, String>>()
            root.optJSONObject("categories")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = obj.optJSONArray(key)
                    if (arr != null && arr.length() >= 2) {
                        categoriesMap[key] = arr.optString(0, "") to arr.optString(1, "")
                    }
                }
            }

            val duasMap = mutableMapOf<String, List<String>>()
            root.optJSONObject("duas")?.let { obj ->
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val arr = obj.optJSONArray(key)
                    if (arr != null && arr.length() >= 4) {
                        duasMap[key] = listOf(
                            arr.optString(0, ""),
                            arr.optString(1, ""),
                            arr.optString(2, ""),
                            arr.optString(3, "")
                        )
                    }
                }
            }

            RomanUrduBundle(
                screenText = screenTextMap,
                grades = gradesMap,
                categories = categoriesMap,
                duas = duasMap
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $ASSET_FILE", e)
            RomanUrduBundle(emptyMap(), emptyMap(), emptyMap(), emptyMap())
        }
        cachedBundle = loaded
        return loaded
    }

    fun screenText(context: Context, english: String, translation: QuranTranslation): String {
        if (translation != QuranTranslation.ROMAN_URDU) return english
        val value = ensureLoaded(context).screenText[english]
        return if (!value.isNullOrEmpty()) value else english
    }

    fun savedBookmarksHeader(context: Context, count: Int, translation: QuranTranslation): String {
        return if (translation == QuranTranslation.ROMAN_URDU) {
            val template = ensureLoaded(context).screenText["SAVED BOOKMARKS (n)"]
            if (!template.isNullOrEmpty()) template.replace("(n)", "($count)")
            else "SAVED BOOKMARKS ($count)"
        } else {
            "SAVED BOOKMARKS ($count)"
        }
    }

    fun duaPosition(context: Context, current: Int, total: Int, translation: QuranTranslation): String {
        return if (translation == QuranTranslation.ROMAN_URDU) {
            val template = ensureLoaded(context).screenText["Dua n of m"]
            if (!template.isNullOrEmpty()) template.replace("n", current.toString()).replace("m", total.toString())
            else "Dua $current of $total"
        } else {
            "Dua $current of $total"
        }
    }

    fun referenceLine(context: Context, reference: String, translation: QuranTranslation): String {
        return if (translation == QuranTranslation.ROMAN_URDU) {
            val template = ensureLoaded(context).screenText["Reference: %1\$s"]
            if (!template.isNullOrEmpty()) template.replace("%1\$s", reference)
            else "Reference: $reference"
        } else {
            "Reference: $reference"
        }
    }

    fun grade(context: Context, englishGrade: String, translation: QuranTranslation): String {
        if (translation != QuranTranslation.ROMAN_URDU) return englishGrade
        val value = ensureLoaded(context).grades[englishGrade]
        return if (!value.isNullOrEmpty()) value else englishGrade
    }

    fun categoryTitle(
        context: Context,
        categoryId: String,
        englishTitle: String,
        translation: QuranTranslation
    ): String {
        if (translation != QuranTranslation.ROMAN_URDU) return englishTitle
        val value = ensureLoaded(context).categories[categoryId]?.first
        return if (!value.isNullOrEmpty()) value else englishTitle
    }

    fun categoryDescription(
        context: Context,
        categoryId: String,
        englishDescription: String,
        translation: QuranTranslation
    ): String {
        if (translation != QuranTranslation.ROMAN_URDU) return englishDescription
        val value = ensureLoaded(context).categories[categoryId]?.second
        return if (!value.isNullOrEmpty()) value else englishDescription
    }

    fun resolveThreeQuls(context: Context, translation: QuranTranslation): Pair<String, String> {
        val arabicBlocks = mutableListOf<String>()
        val meaningBlocks = mutableListOf<String>()
        for (surahNum in THREE_QULS_SURAHS) {
            val verses = QuranData.getVersesForSurah(context, surahNum)
            if (verses.isEmpty()) continue
            val surahMeta = QuranData.getSurahById(surahNum)
            val label = if (surahMeta != null) "${surahMeta.nameEnglish} ($surahNum)" else "Surah $surahNum"
            val arabicText = verses.joinToString(" ۝ ") { it.textArabic }
            val meaningText = verses.joinToString(" ") { verse ->
                val localized = verse.translationFor(translation)
                if (localized.isNotBlank()) localized else verse.textEnglish
            }
            arabicBlocks.add(arabicText)
            meaningBlocks.add("$label: $meaningText")
        }
        return arabicBlocks.joinToString("\n\n") to meaningBlocks.joinToString("\n\n")
    }

    fun resolveDua(context: Context, dua: DuaItem, translation: QuranTranslation): ResolvedDuaContent {
        val isRomanUrdu = translation == QuranTranslation.ROMAN_URDU
        val entry = if (isRomanUrdu) ensureLoaded(context).duas[dua.id] else null

        val title = entry?.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: dua.title
        val repetition = entry?.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: dua.recommendedCount.orEmpty()
        val benefit = entry?.getOrNull(3)?.takeIf { it.isNotEmpty() } ?: dua.benefitOrNotes.orEmpty()
        val localizedGrade = grade(context, dua.authenticityGrade, translation)

        val (arabic, meaning) = if (dua.id == THREE_QULS_ID) {
            val (qulsArabic, qulsMeaning) = resolveThreeQuls(context, translation)
            val resolvedArabic = qulsArabic.ifBlank { dua.arabic }
            val resolvedMeaning = qulsMeaning.ifBlank {
                entry?.getOrNull(2)?.takeIf { it.isNotEmpty() } ?: dua.translation
            }
            resolvedArabic to resolvedMeaning
        } else {
            val resolvedMeaning = entry?.getOrNull(2)?.takeIf { it.isNotEmpty() } ?: dua.translation
            dua.arabic to resolvedMeaning
        }

        return ResolvedDuaContent(
            title = title,
            arabic = arabic,
            transliteration = dua.transliteration,
            translation = meaning,
            reference = dua.reference.orEmpty(),
            authenticityGrade = localizedGrade,
            benefitOrNotes = benefit,
            recommendedCount = repetition
        )
    }
}
