package com.example.data.mushaf

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import com.example.data.model.Surah
import com.example.data.util.QuranData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

enum class MushafLineType {
    AYAH,
    SURAH_NAME,
    BASMALLAH
}

@Immutable
data class MushafLine(
    val lineNumber: Int,
    val type: MushafLineType,
    val isCentered: Boolean,
    val words: List<String>,
    val surah: Surah?
)

@Immutable
data class MushafPageData(
    val pageNumber: Int,
    val lines: List<MushafLine>,
    val headerSurah: Surah?
)

class MushafBundle(
    val totalPages: Int,
    val fontFamily: FontFamily,
    val creditsText: String,
    val maxNormalizedLineWidth: Float,
    private val pages: Array<MushafPageData?>
) {
    fun getPage(pageNumber: Int): MushafPageData? {
        if (pageNumber !in 1..totalPages) return null
        return pages[pageNumber]
    }
}

object MushafRepository {
    private const val ASSET_DIR = "mushaf"
    private const val ASSET_ZIP = "mushaf/indopak15-v1.zip"
    private const val TARGET_DIR_NAME = "mushaf"

    private const val FILE_WORDS_DB = "indopak-nastaleeq.db"
    private const val FILE_LAYOUT_DB = "qudratullah-indopak-15-lines.db"
    private const val FILE_FONT = "font.ttf"
    private const val FILE_CREDITS = "CREDITS.txt"
    private const val MARKER_FILE = ".ready_v1"

    private const val PREFS_NAME = "fivelight_mushaf_prefs"
    private const val KEY_LAST_PAGE = "last_mushaf_page"
    private const val KEY_CACHED_MAX_LINE_WIDTH = "max_normalized_line_width"
    private const val KEY_CACHED_WIDTH_SIGNATURE = "max_normalized_line_width_sig"

    // Width estimation constants expressed as ratios of font size (1f).
    // Chosen conservatively so every SpaceBetween and centered line fits without wrapping.
    const val MIN_SPACE_BETWEEN_GAP_RATIO = 0.14f
    const val CENTERED_WORD_GAP_RATIO = 0.18f

    private val ALLOWED_FILES = setOf(
        FILE_WORDS_DB,
        FILE_LAYOUT_DB,
        FILE_FONT,
        FILE_CREDITS
    )

    private val loadMutex = Mutex()

    @Volatile
    private var cachedBundle: MushafBundle? = null

    suspend fun load(context: Context): MushafBundle = withContext(Dispatchers.IO) {
        cachedBundle?.let { return@withContext it }
        loadMutex.withLock {
            cachedBundle?.let { return@withLock it }
            val appContext = context.applicationContext
            val mushafDir = ensureFilesExtracted(appContext)
            val wordsDbFile = File(mushafDir, FILE_WORDS_DB)
            val layoutDbFile = File(mushafDir, FILE_LAYOUT_DB)
            val fontFile = File(mushafDir, FILE_FONT)
            val creditsFile = File(mushafDir, FILE_CREDITS)

            val creditsText = creditsFile.readText(Charsets.UTF_8).trimEnd()
            val typeface = Typeface.createFromFile(fontFile)
            val fontFamily = FontFamily(typeface)

            val (wordTexts, wordSurahs) = readAllWords(wordsDbFile)
            val basmallahWords = buildList {
                for (id in 1..4) {
                    if (id < wordTexts.size && wordTexts[id].isNotEmpty()) {
                        add(wordTexts[id])
                    }
                }
            }

            val surahMap = QuranData.SURAHS_DIRECTORY.associateBy { it.number }
            val rawPages = readAllPages(layoutDbFile)
            val totalPages = rawPages.keys.maxOrNull() ?: 610
            val pageArray = arrayOfNulls<MushafPageData>(totalPages + 1)

            for (pageNum in 1..totalPages) {
                val rawLines = rawPages[pageNum].orEmpty()
                val resolvedLines = rawLines.map { row ->
                    when (row.lineType) {
                        MushafLineType.AYAH -> {
                            val words = ArrayList<String>(
                                ((row.lastWordId ?: 0) - (row.firstWordId ?: 0) + 1).coerceAtLeast(0)
                            )
                            val firstId = row.firstWordId
                            val lastId = row.lastWordId
                            if (firstId != null && lastId != null && firstId <= lastId) {
                                for (id in firstId..lastId) {
                                    if (id in 1 until wordTexts.size) {
                                        words.add(wordTexts[id])
                                    }
                                }
                            }
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.AYAH,
                                isCentered = row.isCentered,
                                words = words,
                                surah = null
                            )
                        }

                        MushafLineType.BASMALLAH -> {
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.BASMALLAH,
                                isCentered = true,
                                words = basmallahWords,
                                surah = null
                            )
                        }

                        MushafLineType.SURAH_NAME -> {
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.SURAH_NAME,
                                isCentered = true,
                                words = emptyList(),
                                surah = row.surahNumber?.let { surahMap[it] }
                            )
                        }
                    }
                }

                // Header surah: use the surah_name line if present at the top, otherwise derive
                // from the first word's surah column on that page.
                val firstLine = rawLines.firstOrNull()
                val headerSurahNumber = when {
                    firstLine?.lineType == MushafLineType.SURAH_NAME && firstLine.surahNumber != null ->
                        firstLine.surahNumber
                    else -> {
                        val firstAyah = rawLines.firstOrNull {
                            it.lineType == MushafLineType.AYAH && it.firstWordId != null
                        }
                        val firstId = firstAyah?.firstWordId
                        if (firstId != null && firstId in 1 until wordSurahs.size) {
                            wordSurahs[firstId].toInt() and 0xFF
                        } else {
                            rawLines.firstNotNullOfOrNull { it.surahNumber }
                        }
                    }
                }

                pageArray[pageNum] = MushafPageData(
                    pageNumber = pageNum,
                    lines = resolvedLines,
                    headerSurah = headerSurahNumber?.let { surahMap[it] }
                )
            }

            val maxNormalizedLineWidth = resolveMaxNormalizedLineWidth(
                context = appContext,
                signature = "${fontFile.length()}_${wordsDbFile.length()}_${layoutDbFile.length()}_v1",
                typeface = typeface,
                wordTexts = wordTexts,
                rawPages = rawPages
            )

            MushafBundle(
                totalPages = totalPages,
                fontFamily = fontFamily,
                creditsText = creditsText,
                maxNormalizedLineWidth = maxNormalizedLineWidth,
                pages = pageArray
            ).also { cachedBundle = it }
        }
    }

    fun getLastPage(context: Context, totalPages: Int = 610): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_LAST_PAGE, 1).coerceIn(1, totalPages.coerceAtLeast(1))
    }

    fun saveLastPage(context: Context, pageNumber: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_LAST_PAGE, pageNumber.coerceAtLeast(1)).apply()
    }

    /**
     * Ensures the 4 exact Mushaf files exist in internal storage without modifying anything
     * inside app/src/main/assets/mushaf/. Prefers loose files if present, otherwise extracts
     * them once from assets/mushaf/indopak15-v1.zip using a strict filename allowlist.
     */
    private fun ensureFilesExtracted(context: Context): File {
        val dir = File(context.filesDir, TARGET_DIR_NAME)
        val marker = File(dir, MARKER_FILE)
        val allPresent = marker.exists() && ALLOWED_FILES.all { File(dir, it).let { f -> f.exists() && f.length() > 0L } }
        if (allPresent) return dir

        if (!dir.exists() && !dir.mkdirs()) {
            throw IllegalStateException("Could not create Mushaf storage directory.")
        }

        val assetManager = context.assets
        val rootEntries = assetManager.list(ASSET_DIR).orEmpty().toSet()
        val hasLooseAssets = ALLOWED_FILES.all { it in rootEntries }

        if (hasLooseAssets) {
            for (name in ALLOWED_FILES) {
                val dest = File(dir, name)
                val tmp = File(dir, "$name.tmp")
                assetManager.open("$ASSET_DIR/$name").use { input ->
                    FileOutputStream(tmp).use { output ->
                        input.copyTo(output)
                    }
                }
                if (dest.exists()) dest.delete()
                if (!tmp.renameTo(dest)) {
                    throw IllegalStateException("Failed to finalize Mushaf file: $name")
                }
            }
        } else {
            val extracted = mutableSetOf<String>()
            assetManager.open(ASSET_ZIP).use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val safeName = entry.name.substringAfterLast('/')
                        if (!entry.isDirectory && safeName in ALLOWED_FILES) {
                            val dest = File(dir, safeName)
                            val tmp = File(dir, "$safeName.tmp")
                            FileOutputStream(tmp).use { output ->
                                zis.copyTo(output)
                            }
                            if (dest.exists()) dest.delete()
                            if (!tmp.renameTo(dest)) {
                                throw IllegalStateException("Failed to extract Mushaf file: $safeName")
                            }
                            extracted.add(safeName)
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
            val missing = ALLOWED_FILES - extracted
            if (missing.isNotEmpty()) {
                throw IllegalStateException("Missing Mushaf files in $ASSET_ZIP: ${missing.joinToString()}")
            }
        }

        marker.writeText("ok", Charsets.UTF_8)
        return dir
    }

    private fun readAllWords(dbFile: File): Pair<Array<String>, ByteArray> {
        val db = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        return db.use {
            val maxId = it.rawQuery("SELECT MAX(id) FROM words", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            val texts = Array(maxId + 1) { "" }
            val surahs = ByteArray(maxId + 1)
            it.rawQuery("SELECT id, surah, text FROM words ORDER BY id ASC", null).use { c ->
                val idIdx = c.getColumnIndexOrThrow("id")
                val surahIdx = c.getColumnIndexOrThrow("surah")
                val textIdx = c.getColumnIndexOrThrow("text")
                while (c.moveToNext()) {
                    val id = c.getIntOrNull(idIdx) ?: continue
                    if (id !in 1..maxId) continue
                    val surah = c.getIntOrNull(surahIdx) ?: 0
                    val rawText = if (c.isNull(textIdx)) "" else c.getString(textIdx)
                    // Store word text verbatim: never trim, normalize, or alter Arabic characters.
                    texts[id] = rawText
                    surahs[id] = surah.toByte()
                }
            }
            texts to surahs
        }
    }

    private data class RawPageLine(
        val lineNumber: Int,
        val lineType: MushafLineType,
        val isCentered: Boolean,
        val firstWordId: Int?,
        val lastWordId: Int?,
        val surahNumber: Int?
    )

    private fun readAllPages(dbFile: File): Map<Int, List<RawPageLine>> {
        val db = SQLiteDatabase.openDatabase(
            dbFile.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY
        )
        return db.use {
            val grouped = linkedMapOf<Int, MutableList<RawPageLine>>()
            it.rawQuery(
                """
                SELECT page_number, line_number, line_type, is_centered,
                       first_word_id, last_word_id, surah_number
                FROM pages
                ORDER BY page_number ASC, line_number ASC
                """.trimIndent(),
                null
            ).use { c ->
                val pageIdx = c.getColumnIndexOrThrow("page_number")
                val lineIdx = c.getColumnIndexOrThrow("line_number")
                val typeIdx = c.getColumnIndexOrThrow("line_type")
                val centeredIdx = c.getColumnIndexOrThrow("is_centered")
                val firstIdx = c.getColumnIndexOrThrow("first_word_id")
                val lastIdx = c.getColumnIndexOrThrow("last_word_id")
                val surahIdx = c.getColumnIndexOrThrow("surah_number")

                while (c.moveToNext()) {
                    val pageNumber = c.getIntOrNull(pageIdx) ?: continue
                    val lineNumber = c.getIntOrNull(lineIdx) ?: continue
                    val lineType = when (c.getString(typeIdx)?.trim()?.lowercase()) {
                        "surah_name" -> MushafLineType.SURAH_NAME
                        "basmallah" -> MushafLineType.BASMALLAH
                        else -> MushafLineType.AYAH
                    }
                    val isCentered = (c.getIntOrNull(centeredIdx) ?: 0) == 1
                    val firstWordId = c.getIntOrNull(firstIdx)
                    val lastWordId = c.getIntOrNull(lastIdx)
                    val surahNumber = c.getIntOrNull(surahIdx)

                    grouped.getOrPut(pageNumber) { mutableListOf() }.add(
                        RawPageLine(
                            lineNumber = lineNumber,
                            lineType = lineType,
                            isCentered = isCentered,
                            firstWordId = firstWordId,
                            lastWordId = lastWordId,
                            surahNumber = surahNumber
                        )
                    )
                }
            }
            grouped
        }
    }

    /**
     * Measures every word once at a reference size of 100px, then scans all lines across all
     * 610 pages to find the widest line expressed as a multiple of font size. Cached in prefs.
     */
    private fun resolveMaxNormalizedLineWidth(
        context: Context,
        signature: String,
        typeface: Typeface,
        wordTexts: Array<String>,
        rawPages: Map<Int, List<RawPageLine>>
    ): Float {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_CACHED_WIDTH_SIGNATURE, null) == signature) {
            val cached = prefs.getFloat(KEY_CACHED_MAX_LINE_WIDTH, -1f)
            if (cached > 1f) return cached
        }

        val referencePx = 100f
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = referencePx
        }
        val normalizedWordWidths = FloatArray(wordTexts.size)
        for (id in 1 until wordTexts.size) {
            val text = wordTexts[id]
            if (text.isNotEmpty()) {
                normalizedWordWidths[id] = paint.measureText(text) / referencePx
            }
        }

        var maxLineRatio = 1f
        // Include basmallah (word IDs 1..4) in width check as well.
        var basmallahSum = 0f
        for (id in 1..4) {
            if (id < normalizedWordWidths.size) basmallahSum += normalizedWordWidths[id]
        }
        basmallahSum += CENTERED_WORD_GAP_RATIO * 3f
        if (basmallahSum > maxLineRatio) maxLineRatio = basmallahSum

        for (lines in rawPages.values) {
            for (line in lines) {
                if (line.lineType != MushafLineType.AYAH) continue
                val first = line.firstWordId ?: continue
                val last = line.lastWordId ?: continue
                if (first > last) continue

                var sum = 0f
                var count = 0
                for (id in first..last) {
                    if (id in 1 until normalizedWordWidths.size) {
                        sum += normalizedWordWidths[id]
                        count++
                    }
                }
                if (count > 1) {
                    val gapRatio = if (line.isCentered) {
                        CENTERED_WORD_GAP_RATIO
                    } else {
                        MIN_SPACE_BETWEEN_GAP_RATIO
                    }
                    sum += gapRatio * (count - 1)
                }
                if (sum > maxLineRatio) {
                    maxLineRatio = sum
                }
            }
        }

        prefs.edit()
            .putString(KEY_CACHED_WIDTH_SIGNATURE, signature)
            .putFloat(KEY_CACHED_MAX_LINE_WIDTH, maxLineRatio)
            .apply()

        return maxLineRatio
    }
}

/**
 * Safe integer reader for SQLite columns where unused values are stored as empty string ('').
 */
private fun Cursor.getIntOrNull(columnIndex: Int): Int? {
    if (columnIndex < 0 || isNull(columnIndex)) return null
    return when (getType(columnIndex)) {
        Cursor.FIELD_TYPE_INTEGER -> getInt(columnIndex)
        Cursor.FIELD_TYPE_STRING -> getString(columnIndex)?.trim()?.takeIf { it.isNotEmpty() }?.toIntOrNull()
        Cursor.FIELD_TYPE_FLOAT -> getDouble(columnIndex).toInt()
        else -> null
    }
}
