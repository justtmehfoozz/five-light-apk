package com.example.data.mushaf

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.text.TextPaint
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.font.FontFamily
import com.example.data.model.AppearanceMode
import com.example.data.model.Surah
import com.example.data.util.QuranData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

enum class MushafLineType {
    AYAH,
    SURAH_NAME,
    BASMALLAH
}

@Immutable
data class MushafWordItem(
    val id: Int,
    val text: String,
    val isAyahEnd: Boolean,
    val surah: Int = 0,
    val ayah: Int = 0
)

@Immutable
data class MushafLine(
    val lineNumber: Int,
    val type: MushafLineType,
    val isCentered: Boolean,
    val words: List<MushafWordItem>,
    val surahNumber: Int?,
    val surah: Surah?
)

@Immutable
data class MushafPageData(
    val pageNumber: Int,
    val lines: List<MushafLine>,
    val headerSurah: Surah?
)

@Immutable
data class SurahFrameAsset(
    val bitmap: Bitmap,
    val isCenterTransparent: Boolean
)

@Immutable
data class MushafSurahIndexItem(
    val surah: Surah,
    val startPage: Int
)

class MushafBundle(
    val totalPages: Int,
    val mushafDir: File,
    val surahTypeface: Typeface,
    val surahFontFamily: FontFamily,
    val surahLigatures: Map<Int, String>,
    val surahIconLigature: String,
    val creditsText: String,
    val surahFrame: SurahFrameAsset?,
    val surahIndex: List<MushafSurahIndexItem>,
    private val surahStartPages: Map<Int, Int>,
    private val ayahStartPages: Map<Int, Int>,
    private val pages: Array<MushafPageData?>,
    val p1Typeface: Typeface,
    val p1FontFamily: FontFamily,
    private val surahHeaderCombinedRatios: Map<Int, Float>
) {
    companion object {
        const val FONT_CACHE_LIMIT = 9
        const val LAYOUT_CACHE_LIMIT = 12
    }

    private data class LayoutCacheKey(
        val pageNumber: Int,
        val config: MushafLayoutConfig
    )

    private val typefaceCacheLock = Any()
    private val typefaceCache = object : LinkedHashMap<Int, Typeface>(FONT_CACHE_LIMIT + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Typeface>?): Boolean {
            return size > FONT_CACHE_LIMIT
        }
    }
    private val fontFamilyCache = object : LinkedHashMap<Int, FontFamily>(FONT_CACHE_LIMIT + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, FontFamily>?): Boolean {
            return size > FONT_CACHE_LIMIT
        }
    }
    private val layoutCacheLock = Any()
    private val layoutCache = object : LinkedHashMap<LayoutCacheKey, MushafPreparedPageLayout>(
        LAYOUT_CACHE_LIMIT + 1,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LayoutCacheKey, MushafPreparedPageLayout>?): Boolean {
            return size > LAYOUT_CACHE_LIMIT
        }
    }
    private val pageMaxLineWidthRatioCache = HashMap<Int, Float>(32)

    /**
     * Precomputed English surah names for pages 1..totalPages so slider ticks
     * never perform repeated page lookups or string allocations.
     */
    val pageSurahNames: Array<String> by lazy {
        Array(totalPages + 1) { pageNum ->
            if (pageNum in 1..totalPages) {
                pages[pageNum]?.headerSurah?.nameEnglish.orEmpty()
            } else {
                ""
            }
        }
    }

    /**
     * Precomputed quarter-Hizb labels for pages 1..totalPages so slider ticks
     * never recompute Juz/Hizb boundaries on the main thread.
     */
    val pageHizbLabels: Array<String> by lazy {
        Array(totalPages + 1) { pageNum ->
            if (pageNum in 1..totalPages) {
                MushafJuzHizbData.hizbQuarterLabelForPage(pages[pageNum])
            } else {
                ""
            }
        }
    }

    fun getPageSurahName(pageNumber: Int): String =
        if (pageNumber in 1..totalPages) pageSurahNames[pageNumber] else ""

    fun getPageHizbLabel(pageNumber: Int): String =
        if (pageNumber in 1..totalPages) pageHizbLabels[pageNumber] else ""

    fun getPage(pageNumber: Int): MushafPageData? {
        if (pageNumber !in 1..totalPages) return null
        return pages[pageNumber]
    }

    fun getSurahStartPage(surahNumber: Int): Int? = surahStartPages[surahNumber]

    fun getAyahStartPage(surahNumber: Int, ayahNumber: Int): Int? {
        val key = (surahNumber shl 16) or ayahNumber
        return ayahStartPages[key]
    }

    fun getSurahLigature(surahNumber: Int): String {
        return surahLigatures[surahNumber]
            ?: String.format(Locale.US, "surah%03d", surahNumber)
    }

    /**
     * Returns the pre-measured (icon + name) ligature width ratio relative to font size,
     * computed once on Dispatchers.IO so surah headers never call Paint.measureText on the main thread.
     */
    fun getSurahHeaderCombinedRatio(surahNumber: Int): Float? = surahHeaderCombinedRatios[surahNumber]

    /**
     * Non-blocking, cache-only font lookup for the main thread during composition.
     * Never performs disk I/O; returns null if the font has not been preloaded yet.
     */
    fun getCachedPageFont(pageNumber: Int): Pair<Typeface, FontFamily>? {
        val safePage = pageNumber.coerceIn(1, totalPages)
        if (safePage == 1) return p1Typeface to p1FontFamily
        synchronized(typefaceCacheLock) {
            val tf = typefaceCache[safePage] ?: return null
            val ff = fontFamilyCache[safePage] ?: FontFamily(tf).also { fontFamilyCache[safePage] = it }
            return tf to ff
        }
    }

    /**
     * Non-blocking, cache-only prepared layout lookup for the main thread during composition.
     */
    fun getCachedPageLayout(pageNumber: Int, config: MushafLayoutConfig): MushafPreparedPageLayout? {
        val safePage = pageNumber.coerceIn(1, totalPages)
        val key = LayoutCacheKey(safePage, config)
        synchronized(layoutCacheLock) {
            return layoutCache[key]
        }
    }

    fun getCachedFontCount(): Int = synchronized(typefaceCacheLock) { typefaceCache.size }

    fun getPageTypeface(pageNumber: Int): Typeface {
        val safePage = pageNumber.coerceIn(1, totalPages)
        if (safePage == 1) return p1Typeface
        synchronized(typefaceCacheLock) {
            typefaceCache[safePage]?.let { return it }
            val loaded = Typeface.createFromFile(File(mushafDir, "fonts/p$safePage.ttf"))
            typefaceCache[safePage] = loaded
            fontFamilyCache[safePage] = FontFamily(loaded)
            return loaded
        }
    }

    fun getPageFontFamily(pageNumber: Int): FontFamily {
        val safePage = pageNumber.coerceIn(1, totalPages)
        if (safePage == 1) return p1FontFamily
        synchronized(typefaceCacheLock) {
            fontFamilyCache[safePage]?.let { return it }
            val tf = getPageTypeface(safePage)
            return fontFamilyCache.getOrPut(safePage) { FontFamily(tf) }
        }
    }

    /**
     * Loads a single page font strictly off the main thread and stores it in the 9-entry LRU cache.
     */
    suspend fun preloadPageFont(pageNumber: Int): Pair<Typeface, FontFamily> = withContext(Dispatchers.IO) {
        val safePage = pageNumber.coerceIn(1, totalPages)
        if (safePage == 1) return@withContext p1Typeface to p1FontFamily
        getCachedPageFont(safePage)?.let { return@withContext it }
        val loaded = Typeface.createFromFile(File(mushafDir, "fonts/p$safePage.ttf"))
        val family = FontFamily(loaded)
        synchronized(typefaceCacheLock) {
            typefaceCache[safePage] = loaded
            fontFamilyCache[safePage] = family
        }
        loaded to family
    }

    /**
     * Loads font (if needed) and computes exact per-word layout + ornament paths off the main thread.
     */
    suspend fun preloadPageLayout(
        pageNumber: Int,
        config: MushafLayoutConfig
    ): MushafPreparedPageLayout? {
        val safePage = pageNumber.coerceIn(1, totalPages)
        getCachedPageLayout(safePage, config)?.let { return it }
        val pageData = getPage(safePage) ?: return null
        val (pageTypeface, _) = preloadPageFont(safePage)
        return withContext(Dispatchers.Default) {
            val key = LayoutCacheKey(safePage, config)
            synchronized(layoutCacheLock) {
                layoutCache[key]?.let { return@withContext it }
            }
            val prepared = computeMushafPageLayout(
                pageData = pageData,
                config = config,
                pageTypeface = pageTypeface,
                p1Typeface = p1Typeface
            )
            synchronized(layoutCacheLock) {
                layoutCache[key] = prepared
            }
            prepared
        }
    }

    /**
     * Preloads [centerPage], 2 pages ahead in the active swipe direction, and 1 page behind
     * (fonts on Dispatchers.IO and, when [layoutConfig] is provided, layouts on Dispatchers.Default).
     */
    suspend fun preloadWindow(
        centerPage: Int,
        direction: Int = 1,
        layoutConfig: MushafLayoutConfig? = null
    ) {
        val safeCenter = centerPage.coerceIn(1, totalPages)
        val offsets = if (direction >= 0) {
            intArrayOf(0, 1, 2, -1)
        } else {
            intArrayOf(0, -1, -2, 1)
        }
        for (offset in offsets) {
            val target = safeCenter + offset
            if (target in 1..totalPages) {
                if (layoutConfig != null) {
                    if (getCachedPageLayout(target, layoutConfig) == null) {
                        preloadPageLayout(target, layoutConfig)
                    }
                } else if (target != 1 && getCachedPageFont(target) == null) {
                    preloadPageFont(target)
                }
            }
        }
    }

    /**
     * Calculates the widest line of THIS specific page using its exact page font (pN.ttf,
     * and p1.ttf for any basmallah line), expressed as a multiple of font size (1f).
     */
    fun getPageMaxLineWidthRatio(pageNumber: Int): Float {
        synchronized(typefaceCacheLock) {
            pageMaxLineWidthRatioCache[pageNumber]?.let { return it }
        }
        val pageData = getPage(pageNumber) ?: return 1f
        val referencePx = 100f
        val pagePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            typeface = getPageTypeface(pageNumber)
            textSize = referencePx
        }
        val basmallahPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            typeface = getPageTypeface(1)
            textSize = referencePx
        }

        val isOpeningPage = pageNumber == 1 || pageNumber == 2
        var maxRatio = 1f
        for (line in pageData.lines) {
            when (line.type) {
                MushafLineType.SURAH_NAME -> continue
                MushafLineType.BASMALLAH -> {
                    var sum = 0f
                    for (word in line.words) {
                        sum += basmallahPaint.measureText(word.text) / referencePx
                    }
                    if (line.words.size > 1) {
                        sum += MushafRepository.CENTERED_WORD_GAP_RATIO * (line.words.size - 1)
                    }
                    if (sum > maxRatio) maxRatio = sum
                }

                MushafLineType.AYAH -> {
                    var sum = 0f
                    for (word in line.words) {
                        sum += pagePaint.measureText(word.text) / referencePx
                    }
                    if (line.words.size > 1) {
                        val gap = if (line.isCentered || isOpeningPage) {
                            MushafRepository.CENTERED_WORD_GAP_RATIO
                        } else {
                            MushafRepository.MIN_SPACE_BETWEEN_GAP_RATIO
                        }
                        sum += gap * (line.words.size - 1)
                    }
                    if (sum > maxRatio) maxRatio = sum
                }
            }
        }

        synchronized(typefaceCacheLock) {
            pageMaxLineWidthRatioCache[pageNumber] = maxRatio
        }
        return maxRatio
    }
}

object MushafRepository {
    private const val PREFS_NAME = "fivelight_mushaf_qpc_v2_prefs"
    private const val KEY_LAST_PAGE = "last_mushaf_page"
    private const val KEY_THEME_MODE = "mushaf_theme_mode"
    private const val KEY_KEEP_SCREEN_ON = "mushaf_keep_screen_on"
    private const val KEY_SCROLL_DIRECTION = "mushaf_scroll_direction"
    private const val KEY_AYAH_HIGHLIGHTS = "mushaf_ayah_highlights_v1"
    private const val SURAH_FRAME_ASSET = "mushaf/surah_frame.png"

    // Conservative inter-word spacing ratios expressed as multiples of font size.
    const val MIN_SPACE_BETWEEN_GAP_RATIO = 0.08f
    const val CENTERED_WORD_GAP_RATIO = 0.14f

    private val loadMutex = Mutex()

    @Volatile
    private var cachedBundle: MushafBundle? = null

    suspend fun load(context: Context): MushafBundle = withContext(Dispatchers.IO) {
        cachedBundle?.let { return@withContext it }
        loadMutex.withLock {
            cachedBundle?.let { return@withLock it }
            val appContext = context.applicationContext
            if (!MushafDownloader.isComplete(appContext)) {
                throw IllegalStateException("Mushaf files are incomplete.")
            }

            val mushafDir = MushafDownloader.getMushafDir(appContext)
            val wordsDbFile = File(mushafDir, "db/qpc-v2.db")
            val layoutDbFile = File(mushafDir, "db/qpc-v2-15-lines.db")
            val surahFontFile = File(mushafDir, "surah/surah-name-v4.ttf")
            val ligaturesFile = File(mushafDir, "surah/ligatures.json")
            val creditsFile = File(mushafDir, "CREDITS.txt")

            val surahTypeface = Typeface.createFromFile(surahFontFile)
            val surahFontFamily = FontFamily(surahTypeface)
            val p1Typeface = Typeface.createFromFile(File(mushafDir, "fonts/p1.ttf"))
            val p1FontFamily = FontFamily(p1Typeface)
            val creditsText = if (creditsFile.exists()) {
                creditsFile.readText(Charsets.UTF_8).trimEnd()
            } else {
                ""
            }
            val surahLigatures = readLigatures(ligaturesFile)
            val surahFrame = loadSurahFrame(appContext)

            // Note: QUL surah/ligatures.json maps "surah_icon" -> "surah", whereas the actual
            // OpenType GSUB ligature in surah-name-v4.ttf is "surah-icon" (glyph 24).
            val surahIconLigature = "surah-icon"

            // Pre-measure all 114 surah header ligatures once on IO so headers never measure on the main thread.
            val surahHeaderCombinedRatios = HashMap<Int, Float>(114)
            val headerRefPx = 100f
            val headerPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
                typeface = surahTypeface
                textSize = headerRefPx
            }
            val iconRatio = headerPaint.measureText(surahIconLigature) / headerRefPx
            for (s in 1..114) {
                val lig = surahLigatures[s] ?: String.format(Locale.US, "surah%03d", s)
                val nameRatio = headerPaint.measureText(lig) / headerRefPx
                surahHeaderCombinedRatios[s] = (iconRatio + nameRatio).coerceAtLeast(0.5f)
            }

            val wordTable = readAllWords(wordsDbFile)
            val basmallahWords = buildList {
                for (id in 1..4) {
                    if (id in 1..wordTable.maxId && wordTable.texts[id].isNotEmpty()) {
                        add(
                            MushafWordItem(
                                id = id,
                                text = wordTable.texts[id],
                                isAyahEnd = false
                            )
                        )
                    }
                }
            }

            val surahMap = QuranData.SURAHS_DIRECTORY.associateBy { it.number }
            val rawPages = readAllPages(layoutDbFile)
            val totalPages = (rawPages.keys.maxOrNull() ?: MushafDownloader.TOTAL_FONTS)
                .coerceAtMost(MushafDownloader.TOTAL_FONTS)
            val pageArray = arrayOfNulls<MushafPageData>(totalPages + 1)
            val surahStartPages = HashMap<Int, Int>(114)
            val ayahStartPages = HashMap<Int, Int>(6400)

            for (pageNum in 1..totalPages) {
                val rawLines = rawPages[pageNum].orEmpty()
                val isOpeningPage = pageNum == 1 || pageNum == 2
                val resolvedLines = rawLines.map { row ->
                    when (row.lineType) {
                        MushafLineType.AYAH -> {
                            val firstId = row.firstWordId
                            val lastId = row.lastWordId
                            val words = ArrayList<MushafWordItem>(
                                ((lastId ?: 0) - (firstId ?: 0) + 1).coerceAtLeast(0)
                            )
                            if (firstId != null && lastId != null && firstId <= lastId) {
                                for (id in firstId..lastId) {
                                    if (id in 1..wordTable.maxId) {
                                        val wSurah = wordTable.surahs[id].toInt() and 0xFF
                                        val wAyah = wordTable.ayahs[id].toInt() and 0xFFFF
                                        if (wSurah > 0 && wAyah > 0) {
                                            val ayahKey = (wSurah shl 16) or wAyah
                                            if (!ayahStartPages.containsKey(ayahKey)) {
                                                ayahStartPages[ayahKey] = pageNum
                                            }
                                        }
                                        words.add(
                                            MushafWordItem(
                                                id = id,
                                                text = wordTable.texts[id],
                                                isAyahEnd = wordTable.isAyahEnd[id],
                                                surah = wSurah,
                                                ayah = wAyah
                                            )
                                        )
                                    }
                                }
                            }
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.AYAH,
                                isCentered = row.isCentered || isOpeningPage,
                                words = words,
                                surahNumber = null,
                                surah = null
                            )
                        }

                        MushafLineType.BASMALLAH -> {
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.BASMALLAH,
                                isCentered = true,
                                words = basmallahWords,
                                surahNumber = null,
                                surah = null
                            )
                        }

                        MushafLineType.SURAH_NAME -> {
                            val sNum = row.surahNumber
                            if (sNum != null && !surahStartPages.containsKey(sNum)) {
                                surahStartPages[sNum] = pageNum
                            }
                            MushafLine(
                                lineNumber = row.lineNumber,
                                type = MushafLineType.SURAH_NAME,
                                isCentered = true,
                                words = emptyList(),
                                surahNumber = sNum,
                                surah = sNum?.let { surahMap[it] }
                            )
                        }
                    }
                }

                val firstLine = rawLines.firstOrNull()
                val headerSurahNum = when {
                    firstLine?.lineType == MushafLineType.SURAH_NAME && firstLine.surahNumber != null ->
                        firstLine.surahNumber
                    else -> {
                        val firstAyah = rawLines.firstOrNull {
                            it.lineType == MushafLineType.AYAH && it.firstWordId != null
                        }
                        val firstWordId = firstAyah?.firstWordId
                        if (firstWordId != null && firstWordId in 1..wordTable.maxId) {
                            wordTable.surahs[firstWordId].toInt() and 0xFF
                        } else {
                            rawLines.firstNotNullOfOrNull { it.surahNumber }
                        }
                    }
                }

                pageArray[pageNum] = MushafPageData(
                    pageNumber = pageNum,
                    lines = resolvedLines,
                    headerSurah = headerSurahNum?.let { surahMap[it] }
                )
            }

            val surahIndex = (1..114).mapNotNull { num ->
                val surah = surahMap[num] ?: return@mapNotNull null
                val startPage = surahStartPages[num] ?: return@mapNotNull null
                MushafSurahIndexItem(surah = surah, startPage = startPage)
            }

            MushafBundle(
                totalPages = totalPages,
                mushafDir = mushafDir,
                surahTypeface = surahTypeface,
                surahFontFamily = surahFontFamily,
                surahLigatures = surahLigatures,
                surahIconLigature = surahIconLigature,
                creditsText = creditsText,
                surahFrame = surahFrame,
                surahIndex = surahIndex,
                surahStartPages = surahStartPages,
                ayahStartPages = ayahStartPages,
                pages = pageArray,
                p1Typeface = p1Typeface,
                p1FontFamily = p1FontFamily,
                surahHeaderCombinedRatios = surahHeaderCombinedRatios
            ).also { cachedBundle = it }
        }
    }

    fun getLastPage(context: Context, totalPages: Int = MushafDownloader.TOTAL_FONTS): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_LAST_PAGE, 1).coerceIn(1, totalPages.coerceAtLeast(1))
    }

    fun saveLastPage(context: Context, pageNumber: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_LAST_PAGE, pageNumber.coerceAtLeast(1)).apply()
    }

    fun getThemeMode(context: Context): AppearanceMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return when (prefs.getString(KEY_THEME_MODE, "system")?.lowercase(Locale.US)) {
            "light" -> AppearanceMode.LIGHT
            "dark" -> AppearanceMode.DARK
            else -> AppearanceMode.SYSTEM
        }
    }

    fun saveThemeMode(context: Context, mode: AppearanceMode) {
        val value = when (mode) {
            AppearanceMode.LIGHT -> "light"
            AppearanceMode.DARK -> "dark"
            AppearanceMode.SYSTEM -> "system"
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, value).apply()
    }

    fun getKeepScreenOn(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_KEEP_SCREEN_ON, false)
    }

    fun saveKeepScreenOn(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, enabled).apply()
    }

    /**
     * Persists reader scroll direction ("horizontal" | "vertical") in the existing Mushaf preferences.
     */
    fun getScrollDirection(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return when (prefs.getString(KEY_SCROLL_DIRECTION, "horizontal")?.lowercase(Locale.US)) {
            "vertical" -> "vertical"
            else -> "horizontal"
        }
    }

    fun saveScrollDirection(context: Context, direction: String) {
        val normalized = if (direction.equals("vertical", ignoreCase = true)) "vertical" else "horizontal"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SCROLL_DIRECTION, normalized).apply()
    }

    /**
     * Persists ayah highlight colours by "surah:ayah" -> colourId in existing local storage
     * (fivelight_mushaf_qpc_v2_prefs), surviving app restarts without schema changes.
     */
    fun getAyahHighlights(context: Context): Map<String, String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_AYAH_HIGHLIGHTS, null).orEmpty()
        if (raw.isBlank()) return emptyMap()
        return runCatching {
            val json = JSONObject(raw)
            val result = HashMap<String, String>(json.length())
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = json.optString(key, "").trim()
                if (value.isNotEmpty() && value != "none") {
                    result[key] = value
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun saveAyahHighlight(
        context: Context,
        surahNumber: Int,
        ayahNumber: Int,
        colorId: String?
    ): Map<String, String> {
        val updated = HashMap(getAyahHighlights(context))
        val key = "$surahNumber:$ayahNumber"
        if (colorId.isNullOrBlank() || colorId == "none") {
            updated.remove(key)
        } else {
            updated[key] = colorId
        }
        val json = JSONObject()
        updated.forEach { (k, v) -> json.put(k, v) }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_AYAH_HIGHLIGHTS, json.toString()).apply()
        return updated
    }

    private fun readLigatures(ligaturesFile: File): Map<Int, String> {
        if (!ligaturesFile.exists()) return emptyMap()
        return runCatching {
            val json = JSONObject(ligaturesFile.readText(Charsets.UTF_8))
            val result = HashMap<Int, String>(114)
            for (s in 1..114) {
                val key = "surah-$s"
                if (json.has(key)) {
                    result[s] = json.getString(key)
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun loadSurahFrame(context: Context): SurahFrameAsset? {
        return runCatching {
            val opts = BitmapFactory.Options().apply {
                // Downsample 6400x800 PNG to 1600x200 (~1.2 MB instead of ~20.5 MB) while staying crisp.
                inSampleSize = 4
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val rawBitmap = context.assets.open(SURAH_FRAME_ASSET).use { stream ->
                BitmapFactory.decodeStream(stream, null, opts)
            } ?: return@runCatching null

            val bitmap = trimTransparentPadding(rawBitmap, alphaThreshold = 8)
            if (bitmap !== rawBitmap) {
                rawBitmap.recycle()
            }

            val centerAlpha = AndroidColor.alpha(bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
            SurahFrameAsset(
                bitmap = bitmap,
                isCenterTransparent = centerAlpha < 40
            )
        }.getOrNull()
    }

    private fun trimTransparentPadding(source: Bitmap, alphaThreshold: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= 0 || h <= 0) return source
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        var minX = w
        var minY = h
        var maxX = -1
        var maxY = -1

        for (y in 0 until h) {
            val rowOffset = y * w
            for (x in 0 until w) {
                val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
                if (alpha > alphaThreshold) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxX < minX || maxY < minY) return source
        val trimW = maxX - minX + 1
        val trimH = maxY - minY + 1
        if (trimW == w && trimH == h) return source
        return Bitmap.createBitmap(source, minX, minY, trimW, trimH)
    }

    private class WordTable(
        val maxId: Int,
        val texts: Array<String>,
        val surahs: ByteArray,
        val ayahs: ShortArray,
        val isAyahEnd: BooleanArray
    )

    private fun readAllWords(dbFile: File): WordTable {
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
            val ayahs = ShortArray(maxId + 1)
            val maxWordIdByAyah = HashMap<Int, Int>(6400)

            it.rawQuery("SELECT id, surah, ayah, text FROM words ORDER BY id ASC", null).use { c ->
                val idIdx = c.getColumnIndexOrThrow("id")
                val surahIdx = c.getColumnIndexOrThrow("surah")
                val ayahIdx = c.getColumnIndexOrThrow("ayah")
                val textIdx = c.getColumnIndexOrThrow("text")

                while (c.moveToNext()) {
                    val id = c.getIntOrNull(idIdx) ?: continue
                    if (id !in 1..maxId) continue
                    val surah = c.getIntOrNull(surahIdx) ?: 0
                    val ayah = c.getIntOrNull(ayahIdx) ?: 0
                    val rawText = if (c.isNull(textIdx)) "" else c.getString(textIdx)
                    // Store glyph text verbatim without altering or normalizing.
                    texts[id] = rawText
                    surahs[id] = surah.toByte()
                    ayahs[id] = ayah.toShort()

                    if (surah > 0 && ayah > 0) {
                        val key = (surah shl 16) or ayah
                        val prev = maxWordIdByAyah[key]
                        if (prev == null || id > prev) {
                            maxWordIdByAyah[key] = id
                        }
                    }
                }
            }

            val isAyahEnd = BooleanArray(maxId + 1)
            for (endId in maxWordIdByAyah.values) {
                if (endId in 1..maxId) {
                    isAyahEnd[endId] = true
                }
            }

            WordTable(
                maxId = maxId,
                texts = texts,
                surahs = surahs,
                ayahs = ayahs,
                isAyahEnd = isAyahEnd
            )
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
                    val lineType = when (c.getString(typeIdx)?.trim()?.lowercase(Locale.US)) {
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
}

/**
 * Safe integer parser for SQLite columns where unused values are stored as empty string ('').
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
