package com.example.data.repository

import android.content.Context
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.DhikrHistoryEntity
import com.example.data.db.DuaCategoryEntity
import com.example.data.db.DuaCategoryWithDuas
import com.example.data.db.DuaEntity
import com.example.data.db.PrayerLogEntity
import com.example.data.model.AppearanceMode
import com.example.data.model.CalcMethod
import com.example.data.model.CityLocation
import com.example.data.model.DhikrPreset
import com.example.data.model.Madhab
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.model.TimeFormat
import com.example.data.util.PrayerCalc
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppRepository(
    private val db: AppDatabase,
    context: Context? = null
) {
    private val appContext = context?.applicationContext
    private val prefs = context?.getSharedPreferences("fivelight_prefs", Context.MODE_PRIVATE)
    val authRepository: com.example.data.auth.AuthRepository? = appContext?.let { com.example.data.auth.AuthRepository.getInstance(it) }
    var syncManager: com.example.data.sync.FirestoreSyncManager? = null

    val PREDEFINED_CITIES = listOf(
        // Indian locations
        CityLocation("Mumbai", "India", 19.0760, 72.8777, 5.5, CalcMethod.KARACHI),
        CityLocation("Bhiwandi", "India", 19.2812, 73.0483, 5.5, CalcMethod.KARACHI),
        CityLocation("Thane", "India", 19.2183, 72.9781, 5.5, CalcMethod.KARACHI),
        CityLocation("Delhi", "India", 28.6139, 77.2090, 5.5, CalcMethod.KARACHI),
        CityLocation("Kolkata", "India", 22.5726, 88.3639, 5.5, CalcMethod.KARACHI),
        CityLocation("Hyderabad", "India", 17.3850, 78.4867, 5.5, CalcMethod.KARACHI),
        CityLocation("Bengaluru", "India", 12.9716, 77.5946, 5.5, CalcMethod.KARACHI),
        CityLocation("India", "Asia/Kolkata", 20.5937, 78.9629, 5.5, CalcMethod.KARACHI),

        // Global locations
        CityLocation("Mecca", "Saudi Arabia", 21.3891, 39.8579, 3.0, CalcMethod.UMM_AL_QURA),
        CityLocation("Medina", "Saudi Arabia", 24.5247, 39.5692, 3.0, CalcMethod.UMM_AL_QURA),
        CityLocation("Istanbul", "Turkey", 41.0082, 28.9784, 3.0, CalcMethod.MWL),
        CityLocation("London", "United Kingdom", 51.5074, -0.1278, 0.0, CalcMethod.MWL),
        CityLocation("New York", "USA", 40.7128, -74.0060, -5.0, CalcMethod.ISNA),
        CityLocation("Cairo", "Egypt", 30.0444, 31.2357, 2.0, CalcMethod.EGYPTIAN),
        CityLocation("Dubai", "UAE", 25.2048, 55.2708, 4.0, CalcMethod.MWL),
        CityLocation("Jakarta", "Indonesia", -6.2088, 106.8456, 7.0, CalcMethod.SINGAPORE),
        CityLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, 8.0, CalcMethod.SINGAPORE),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832, -5.0, CalcMethod.ISNA),
        CityLocation("Sydney", "Australia", -33.8688, 151.2093, 10.0, CalcMethod.MWL),
        CityLocation("Singapore", "Singapore", 1.3521, 103.8198, 8.0, CalcMethod.SINGAPORE),
        CityLocation("Karachi", "Pakistan", 24.8607, 67.0011, 5.0, CalcMethod.KARACHI),
        CityLocation("Berlin", "Germany", 52.5200, 13.4050, 1.0, CalcMethod.MWL),
        CityLocation("Los Angeles", "USA", 34.0522, -118.2437, -8.0, CalcMethod.ISNA)
    )

    val DHIKR_PRESETS = listOf(
        DhikrPreset("subhanallah", "SubhanAllah", "سُبْحَانَ اللَّهِ", "Glory be to Allah", 33),
        DhikrPreset("alhamdulillah", "Alhamdulillah", "الْحَمْدُ لِلَّهِ", "Praise be to Allah", 33),
        DhikrPreset("allahuakbar", "Allahu Akbar", "اللَّهُ أَكْبَرُ", "Allah is the Greatest", 33),
        DhikrPreset("astaghfirullah", "Astaghfirullah", "أَسْتَغْفِرُ اللَّهَ", "I seek forgiveness from Allah", 100),
        DhikrPreset("lailahaillallah", "La ilaha illallah", "لَا إِلَٰهَ إِلَّا اللَّهُ", "There is no god but Allah", 100),
        DhikrPreset("salawat", "Salawat upon Prophet", "اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "O Allah, send blessings upon Muhammad", 100)
    )

    // Downloaded Audio Repository Methods
    val allDownloadedAudio: Flow<List<com.example.data.db.DownloadedAudioEntity>> = db.downloadedAudioDao().getAllDownloadedAudio()

    suspend fun recordDownloadedAudio(
        surahNumber: Int,
        reciterId: String = "ar.alafasy",
        status: String,
        totalVerses: Int,
        downloadedVerses: Int,
        sizeBytes: Long
    ) {
        db.downloadedAudioDao().insertOrUpdate(
            com.example.data.db.DownloadedAudioEntity(
                surahNumber = surahNumber,
                reciterId = reciterId,
                status = status,
                totalVerses = totalVerses,
                downloadedVerses = downloadedVerses,
                sizeBytes = sizeBytes
            )
        )
    }

    suspend fun removeDownloadedAudioRecord(surahNumber: Int, reciterId: String = "ar.alafasy") {
        db.downloadedAudioDao().deleteAudio(surahNumber, reciterId)
    }

    suspend fun clearAllDownloadedAudioRecords(reciterId: String = "ar.alafasy") {
        db.downloadedAudioDao().deleteAllAudio(reciterId)
    }

    private val savedCityName = prefs?.getString("selected_city_name", null)
    private val _hasSavedLocation = MutableStateFlow(!savedCityName.isNullOrBlank())
    val hasSavedLocation: StateFlow<Boolean> = _hasSavedLocation
    private val initialCity = PREDEFINED_CITIES.find { it.cityName == savedCityName } ?: PREDEFINED_CITIES[0]
    private val _selectedCity = MutableStateFlow(initialCity)
    val selectedCity: StateFlow<CityLocation> = _selectedCity

    private val savedCalcMethod = prefs?.getString("calc_method", null)
    private val initialCalcMethod = CalcMethod.entries.find { it.name == savedCalcMethod } ?: initialCity.defaultCalcMethod
    private val _calcMethod = MutableStateFlow(initialCalcMethod)
    val calcMethod: StateFlow<CalcMethod> = _calcMethod

    private val savedMadhab = prefs?.getString("madhab", null)
    private val initialMadhab = Madhab.entries.find { it.name == savedMadhab } ?: Madhab.STANDARD
    private val _madhab = MutableStateFlow(initialMadhab)
    val madhab: StateFlow<Madhab> = _madhab

    private val savedAppearance = prefs?.getString("appearance_mode", null)
    private val initialAppearance = AppearanceMode.entries.find { it.name == savedAppearance } ?: AppearanceMode.SYSTEM
    private val _appearanceMode = MutableStateFlow(initialAppearance)
    val appearanceMode: StateFlow<AppearanceMode> = _appearanceMode

    private val savedTimeFormat = prefs?.getString("time_format", null)
    private val initialTimeFormat = TimeFormat.fromName(savedTimeFormat)
    private val _timeFormat = MutableStateFlow(initialTimeFormat)
    val timeFormat: StateFlow<TimeFormat> = _timeFormat

    private val savedTasbeehSoundId = prefs?.getString("tasbeeh_sound", null)
    private val _tasbeehSound = MutableStateFlow(com.example.data.model.TasbeehSound.fromId(savedTasbeehSoundId))
    val tasbeehSound: StateFlow<com.example.data.model.TasbeehSound> = _tasbeehSound

    private val savedVibrationEnabled = prefs?.getBoolean("vibration_enabled", true) ?: true
    private val _vibrationEnabled = MutableStateFlow(savedVibrationEnabled)
    val vibrationEnabled: StateFlow<Boolean> = _vibrationEnabled

    private val savedDhikrVolumeControlsEnabled = prefs?.getBoolean("dhikr_volume_controls_enabled", true) ?: true
    private val _dhikrVolumeControlsEnabled = MutableStateFlow(savedDhikrVolumeControlsEnabled)
    val dhikrVolumeControlsEnabled: StateFlow<Boolean> = _dhikrVolumeControlsEnabled

    private val savedHijriMethod = prefs?.getString("hijri_date_method", null)
    private val initialHijriMethod = com.example.data.model.HijriDateMethod.entries.find { it.name == savedHijriMethod }
        ?: com.example.data.model.HijriDateMethod.REGIONAL_INDIA
    private val _hijriDateMethod = MutableStateFlow(initialHijriMethod)
    val hijriDateMethod: StateFlow<com.example.data.model.HijriDateMethod> = _hijriDateMethod

    private val savedCustomHijriOffset = prefs?.getInt("custom_hijri_offset", 0) ?: 0
    private val _customHijriOffset = MutableStateFlow(savedCustomHijriOffset)
    val customHijriOffset: StateFlow<Int> = _customHijriOffset

    val islamicDateRepository: IslamicDateRepository = IslamicDateRepository.getInstance(context).apply {
        updateLocation(_selectedCity.value)
        updateCalcMethod(_calcMethod.value)
        updateHijriMethod(_hijriDateMethod.value)
        updateCustomOffset(_customHijriOffset.value)
    }

    private val savedNaflOrderStr = prefs?.getString("nafl_prayer_order", null)
    private val initialNaflOrder = if (!savedNaflOrderStr.isNullOrEmpty()) {
        val parsed = savedNaflOrderStr.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val missing = com.example.data.model.NaflPreferences.DEFAULT_NAFL_ORDER.filter { !parsed.contains(it) }
        parsed + missing
    } else {
        com.example.data.model.NaflPreferences.DEFAULT_NAFL_ORDER
    }

    private val initialNaflPrefs = com.example.data.model.NaflPreferences(
        tahajjudEnabled = prefs?.getBoolean("nafl_tahajjud_enabled", false) ?: false,
        ishraqEnabled = prefs?.getBoolean("nafl_ishraq_enabled", false) ?: false,
        duhaEnabled = prefs?.getBoolean("nafl_duha_enabled", false) ?: false,
        awwabinEnabled = prefs?.getBoolean("nafl_awwabin_enabled", false) ?: false,
        naflOrder = initialNaflOrder
    )
    private val _naflPreferences = MutableStateFlow(initialNaflPrefs)
    val naflPreferences: StateFlow<com.example.data.model.NaflPreferences> = _naflPreferences

    // Home Features Preferences
    private val savedFeatureOrderStr = prefs?.getString("home_feature_order", null)
    private val initialFeatureOrder = if (!savedFeatureOrderStr.isNullOrEmpty()) {
        val parsed = savedFeatureOrderStr.split(",")
            .map { it.trim().uppercase() }
            .filter { com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER.contains(it) }
        val missing = com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER.filter { !parsed.contains(it) }
        parsed + missing
    } else {
        com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER
    }

    private val initialHomeFeatures = com.example.data.model.HomeFeaturesPreferences(
        continueReadingEnabled = prefs?.getBoolean("feat_continue_reading", true) ?: true,
        rightNowEnabled = prefs?.getBoolean("feat_right_now", true) ?: true,
        tonightEnabled = prefs?.getBoolean("feat_tonight", true) ?: true,
        nextOpportunityEnabled = prefs?.getBoolean("feat_next_opportunity", true) ?: true,
        weeklyOverviewEnabled = prefs?.getBoolean("feat_weekly_overview", true) ?: true,
        momentsEnabled = prefs?.getBoolean("feat_moments", true) ?: true,
        quietModeEnabled = prefs?.getBoolean("feat_quiet_mode", false) ?: false,
        prayerJourneyEnabled = prefs?.getBoolean("feat_prayer_journey", true) ?: true,
        recentlyReadEnabled = prefs?.getBoolean("feat_recently_read", true) ?: true,
        quranLensEnabled = prefs?.getBoolean("feat_quran_lens", true) ?: true,
        nightIsComingEnabled = prefs?.getBoolean("feat_night_is_coming", true) ?: true,
        reflectionEnabled = prefs?.getBoolean("feat_reflection", true) ?: true,
        featureOrder = initialFeatureOrder
    )
    private val _homeFeaturesPreferences = MutableStateFlow(initialHomeFeatures)
    val homeFeaturesPreferences: StateFlow<com.example.data.model.HomeFeaturesPreferences> = _homeFeaturesPreferences

    // Daily Reflection State & Used History Persistence
    private val _dailyReflectionState = MutableStateFlow<com.example.data.model.DailyReflectionItem?>(null)
    val dailyReflectionState: StateFlow<com.example.data.model.DailyReflectionItem?> = _dailyReflectionState

    // Daily Adhkar State (counts & positions per session, reader preferences, Fajr reset)
    private val _adhkarState = MutableStateFlow(
        com.example.data.model.AdhkarPersistedState.fromJsonString(
            prefs?.getString(KEY_ADHKAR_STATE_JSON, null)
        )
    )
    val adhkarState: StateFlow<com.example.data.model.AdhkarPersistedState> = _adhkarState

    private fun getFajrMillisForDate(date: java.time.LocalDate): Long? {
        val city = _selectedCity.value
        val tz = islamicDateRepository.getTimeZone()
        val zoneId = try { tz.toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val noonMillis = date.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val times = PrayerCalc.calculatePrayerTimes(
            latitude = city.latitude,
            longitude = city.longitude,
            date = Date(noonMillis),
            method = _calcMethod.value,
            madhab = _madhab.value,
            timeZoneOffsetHours = city.timezoneOffsetHours,
            updateActiveTimeZone = false
        )
        return times.find { it.name == PrayerName.FAJR }?.timeMillis
    }

    fun getCurrentAdhkarFajrCycleKey(nowMillis: Long = System.currentTimeMillis()): String {
        val tz = islamicDateRepository.getTimeZone()
        val zoneId = try { tz.toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayFajr = getFajrMillisForDate(today)
        val cycleDate = if (todayFajr != null && nowMillis < todayFajr) today.minusDays(1) else today
        return cycleDate.toString()
    }

    fun getNextAdhkarFajrMillis(nowMillis: Long = System.currentTimeMillis()): Long? {
        val tz = islamicDateRepository.getTimeZone()
        val zoneId = try { tz.toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayFajr = getFajrMillisForDate(today)
        return if (todayFajr != null && nowMillis < todayFajr) {
            todayFajr
        } else {
            getFajrMillisForDate(today.plusDays(1))
        }
    }

    fun getAdhkarStateJson(): String = _adhkarState.value.toJsonString()

    private fun saveAdhkarState(
        updated: com.example.data.model.AdhkarPersistedState,
        notifySync: Boolean = true
    ) {
        val now = System.currentTimeMillis()
        val stamped = updated.copy(updatedAt = now)
        _adhkarState.value = stamped
        val editor = prefs?.edit()?.putString(KEY_ADHKAR_STATE_JSON, stamped.toJsonString())
        if (notifySync) {
            editor?.putLong("preferences_updated_at", now)
        }
        editor?.apply()
        if (notifySync && syncManager?.isSyncingFromRemote?.get() != true) {
            syncManager?.notifyPreferencesChanged()
        }
    }

    fun ensureAdhkarFajrReset(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cycleKey = getCurrentAdhkarFajrCycleKey(nowMillis)
        val current = _adhkarState.value
        if (current.cycleKey != cycleKey) {
            val reset = current.copy(
                cycleKey = cycleKey,
                morning = com.example.data.model.AdhkarSessionProgress(),
                evening = com.example.data.model.AdhkarSessionProgress()
            )
            val notify = current.cycleKey.isNotEmpty()
            saveAdhkarState(reset, notifySync = notify)
            return true
        }
        return false
    }

    fun selectAdhkarSession(session: com.example.data.model.AdhkarSession) {
        ensureAdhkarFajrReset()
        val current = _adhkarState.value
        if (current.lastSelectedSession == session) return
        saveAdhkarState(current.copy(lastSelectedSession = session))
    }

    fun setAdhkarCount(
        session: com.example.data.model.AdhkarSession,
        entryId: String,
        count: Int
    ) {
        ensureAdhkarFajrReset()
        val current = _adhkarState.value
        val sessionProgress = current.progressFor(session)
        val clamped = count.coerceAtLeast(0)
        if (sessionProgress.counts[entryId] == clamped) return
        val newCounts = sessionProgress.counts.toMutableMap().apply { put(entryId, clamped) }
        saveAdhkarState(current.withProgress(session, sessionProgress.copy(counts = newCounts)))
    }

    fun setAdhkarIndex(
        session: com.example.data.model.AdhkarSession,
        index: Int
    ) {
        ensureAdhkarFajrReset()
        val current = _adhkarState.value
        val sessionProgress = current.progressFor(session)
        val clamped = index.coerceAtLeast(0)
        if (sessionProgress.currentIndex == clamped) return
        saveAdhkarState(current.withProgress(session, sessionProgress.copy(currentIndex = clamped)))
    }

    fun updateAdhkarReaderPrefs(readerPrefs: com.example.data.model.AdhkarReaderPrefs) {
        val current = _adhkarState.value
        if (current.readerPrefs == readerPrefs) return
        saveAdhkarState(current.copy(readerPrefs = readerPrefs))
    }

    fun getOrGenerateDailyReflection(todayDateStr: String = getTodayDateString()): com.example.data.model.DailyReflectionItem {
        val rawCachedDate = prefs?.getString("daily_reflection_date", null)
        val rawCachedId = prefs?.getString("daily_reflection_id", null)
        val cachedId = if (rawCachedId == "HADITH_BUKHARI_6011") "HADITH_BUKHARI_6018" else rawCachedId

        if (rawCachedId == "HADITH_BUKHARI_6011") {
            prefs?.edit()?.putString("daily_reflection_id", cachedId)?.apply()
        }

        if (rawCachedDate == todayDateStr && !cachedId.isNullOrEmpty()) {
            val cachedItem = com.example.data.util.VerifiedReflectionPool.verifiedSources.find { it.id == cachedId }
            if (cachedItem != null) {
                if (_dailyReflectionState.value != cachedItem) {
                    _dailyReflectionState.value = cachedItem
                }
                return cachedItem
            }
        }

        // Need new daily selection for todayDateStr
        val historyRaw = prefs?.getString("daily_reflection_history", "") ?: ""
        val rawHistoryList = if (historyRaw.isNotBlank()) historyRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() } else emptyList()
        val historyList = rawHistoryList
            .map { if (it == "HADITH_BUKHARI_6011") "HADITH_BUKHARI_6018" else it }
            .distinct()
        if (historyList != rawHistoryList) {
            prefs?.edit()?.putString("daily_reflection_history", historyList.joinToString(","))?.apply()
        }

        val allPool = com.example.data.util.VerifiedReflectionPool.verifiedSources
        val eligible = allPool.filter { !historyList.contains(it.id) }

        val selected: com.example.data.model.DailyReflectionItem
        val newHistory: List<String>

        if (eligible.isNotEmpty()) {
            selected = eligible.first()
            newHistory = historyList + selected.id
        } else {
            // Safe exhaustion handling: pool exhausted, begin a new cycle with all sources eligible
            selected = allPool.first()
            newHistory = listOf(selected.id)
        }

        prefs?.edit()
            ?.putString("daily_reflection_date", todayDateStr)
            ?.putString("daily_reflection_id", selected.id)
            ?.putString("daily_reflection_history", newHistory.joinToString(","))
            ?.apply()

        _dailyReflectionState.value = selected
        return selected
    }

    private fun normalizeReadingLocation(
        surahNumber: Int,
        surahNameEnglish: String,
        surahNameArabic: String,
        verseNumber: Int,
        verseIndex: Int,
        timestamp: Long
    ): com.example.data.model.QuranLastRead? {
        val (surah, safeVerse) = com.example.data.util.QuranData.resolveValidReadingPosition(surahNumber, verseNumber)
            ?: return null
        val safeIndex = if (verseIndex in 0 until surah.versesCount) verseIndex else (safeVerse - 1).coerceAtLeast(0)
        return com.example.data.model.QuranLastRead(
            surahNumber = surah.number,
            surahNameEnglish = surahNameEnglish.ifBlank { surah.nameEnglish },
            surahNameArabic = surahNameArabic.ifBlank { surah.nameArabic },
            verseNumber = safeVerse,
            verseIndex = safeIndex,
            timestamp = timestamp
        )
    }

    private fun deduplicateAndCapRecent(list: List<com.example.data.model.QuranLastRead>): List<com.example.data.model.QuranLastRead> {
        val bySurah = LinkedHashMap<Int, Pair<Int, com.example.data.model.QuranLastRead>>()
        list.forEachIndexed { index, raw ->
            val valid = normalizeReadingLocation(
                surahNumber = raw.surahNumber,
                surahNameEnglish = raw.surahNameEnglish,
                surahNameArabic = raw.surahNameArabic,
                verseNumber = raw.verseNumber,
                verseIndex = raw.verseIndex,
                timestamp = raw.timestamp
            ) ?: return@forEachIndexed
            val existing = bySurah[valid.surahNumber]
            if (existing == null || valid.timestamp > existing.second.timestamp) {
                bySurah[valid.surahNumber] = index to valid
            }
        }
        return bySurah.values
            .sortedWith(
                compareByDescending<Pair<Int, com.example.data.model.QuranLastRead>> { it.second.timestamp }
                    .thenBy { it.first }
            )
            .map { it.second }
            .take(MAX_RECENTLY_READ_COUNT)
    }

    private fun migrateAlFatihahPrefsIfNeeded() {
        val p = prefs ?: return
        if (p.getBoolean("al_fatihah_ayah_offset_migrated_v1", false)) return
        val editor = p.edit()

        val lastSurah = p.getInt("last_read_surah", -1)
        if (lastSurah == 1) {
            val oldVerse = p.getInt("last_read_verse", 1)
            if (oldVerse in 0..6) {
                val newVerse = if (oldVerse == 0) 1 else (oldVerse + 1).coerceAtMost(7)
                editor.putInt("last_read_verse", newVerse)
                editor.putInt("last_read_verse_index", (newVerse - 1).coerceIn(0, 6))
            }
        }

        val recentJson = p.getString("recently_read_json", null)
        if (!recentJson.isNullOrBlank()) {
            try {
                val array = org.json.JSONArray(recentJson)
                var hasCanonicalSeven = false
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    if (obj.optInt("surahNumber", -1) == 1 && obj.optInt("verseNumber", 1) == 7) {
                        hasCanonicalSeven = true
                        break
                    }
                }
                if (!hasCanonicalSeven) {
                    var changed = false
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        if (obj.optInt("surahNumber", -1) == 1) {
                            val oldVerse = obj.optInt("verseNumber", 1)
                            if (oldVerse in 0..6) {
                                val newVerse = if (oldVerse == 0) 1 else (oldVerse + 1).coerceAtMost(7)
                                obj.put("verseNumber", newVerse)
                                obj.put("verseIndex", (newVerse - 1).coerceIn(0, 6))
                                changed = true
                            }
                        }
                    }
                    if (changed) {
                        editor.putString("recently_read_json", array.toString())
                    }
                }
            } catch (_: Exception) {
            }
        }

        appContext?.getSharedPreferences("quran_scroll_memory", Context.MODE_PRIVATE)?.let { scrollPrefs ->
            if (scrollPrefs.contains("surah_1")) {
                val oldIdx = scrollPrefs.getInt("surah_1", 0)
                if (oldIdx in 0..5) {
                    scrollPrefs.edit().putInt("surah_1", oldIdx + 1).apply()
                }
            }
        }

        editor.putBoolean("al_fatihah_ayah_offset_migrated_v1", true).apply()
    }

    suspend fun migrateAlFatihahBookmarksIfNeeded() {
        val p = prefs ?: return
        if (p.getBoolean("al_fatihah_bookmarks_migrated_v1", false)) return
        val ctx = appContext
        try {
            // Migrate cached surah_1 audio filenames (old verse_1.mp3 held 001002.mp3, etc.)
            if (ctx != null) {
                val dir = com.example.data.audio.QuranAudioRepository.getAudioDirectory(ctx, surahNumber = 1)
                if (dir.exists()) {
                    for (v in 6 downTo 1) {
                        val oldFile = java.io.File(dir, "verse_$v.mp3")
                        val newFile = java.io.File(dir, "verse_${v + 1}.mp3")
                        if (oldFile.exists() && !newFile.exists()) {
                            oldFile.renameTo(newFile)
                        }
                    }
                    val v0 = java.io.File(dir, "verse_0.mp3")
                    val v1 = java.io.File(dir, "verse_1.mp3")
                    if (v0.exists() && !v1.exists()) {
                        v0.renameTo(v1)
                    }
                }
            }

            // Migrate quran_bookmarks rows for Surah 1 (+1), skipping Mushaf canonical entries
            val fatihahRows = db.bookmarkDao().getBookmarksForSurahDirect(1)
            val alreadyCanonical = fatihahRows.any { it.verseNumber == 7 }
            if (!alreadyCanonical && fatihahRows.isNotEmpty()) {
                val existingTargets = HashSet<Int>()
                val sortedDesc = fatihahRows.sortedByDescending { it.verseNumber }
                for (row in sortedDesc) {
                    val oldV = row.verseNumber
                    val isFromMushaf = db.mushafBookmarkDao().countTabsForAyah(1, oldV) > 0
                    if (isFromMushaf || oldV !in 0..6) {
                        existingTargets.add(oldV)
                        continue
                    }
                    val newV = if (oldV == 0) 1 else (oldV + 1).coerceAtMost(7)
                    if (existingTargets.contains(newV)) {
                        // Avoid duplicate active rows targeting the same canonical ayah
                        db.bookmarkDao().removeBookmark(1, oldV)
                        continue
                    }
                    val canonicalVerse = ctx?.let { com.example.data.util.QuranData.getVerse(it, 1, newV) }
                    db.bookmarkDao().addBookmark(
                        row.copy(
                            verseNumber = newV,
                            verseTextArabic = canonicalVerse?.textArabic ?: row.verseTextArabic,
                            verseTextTranslation = canonicalVerse?.textEnglish ?: row.verseTextTranslation,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    existingTargets.add(newV)
                }
            }
            p.edit().putBoolean("al_fatihah_bookmarks_migrated_v1", true).apply()
        } catch (e: Exception) {
            android.util.Log.e("AppRepository", "Al-Fatihah bookmark migration failed", e)
        }
    }

    // Quran Last Read Position (validated against QuranData)
    private val initialLastRead: com.example.data.model.QuranLastRead? = run {
        migrateAlFatihahPrefsIfNeeded()
        val surahNum = prefs?.getInt("last_read_surah", -1) ?: -1
        if (surahNum > 0) {
            normalizeReadingLocation(
                surahNumber = surahNum,
                surahNameEnglish = prefs?.getString("last_read_surah_en", "") ?: "",
                surahNameArabic = prefs?.getString("last_read_surah_ar", "") ?: "",
                verseNumber = prefs?.getInt("last_read_verse", 1) ?: 1,
                verseIndex = prefs?.getInt("last_read_verse_index", 0) ?: 0,
                timestamp = prefs?.getLong("last_read_timestamp", System.currentTimeMillis()) ?: System.currentTimeMillis()
            )
        } else null
    }
    private val _lastReadPosition = MutableStateFlow<com.example.data.model.QuranLastRead?>(initialLastRead)
    val lastReadPosition: StateFlow<com.example.data.model.QuranLastRead?> = _lastReadPosition

    // Recently Accessed Surahs History (up to 5 unique Surahs, newest first)
    private val _recentlyReadList = MutableStateFlow<List<com.example.data.model.QuranLastRead>>(loadRecentlyReadFromPrefs())
    val recentlyReadList: StateFlow<List<com.example.data.model.QuranLastRead>> = _recentlyReadList

    private fun loadRecentlyReadFromPrefs(): List<com.example.data.model.QuranLastRead> {
        val jsonString = prefs?.getString("recently_read_json", null) ?: return initialLastRead?.let { listOf(it) } ?: emptyList()
        return try {
            val array = org.json.JSONArray(jsonString)
            val list = mutableListOf<com.example.data.model.QuranLastRead>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    com.example.data.model.QuranLastRead(
                        surahNumber = obj.optInt("surahNumber", -1),
                        surahNameEnglish = obj.optString("surahNameEnglish", ""),
                        surahNameArabic = obj.optString("surahNameArabic", ""),
                        verseNumber = obj.optInt("verseNumber", 1),
                        verseIndex = obj.optInt("verseIndex", 0),
                        timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                    )
                )
            }
            val migrated = deduplicateAndCapRecent(list)
            if (migrated != list) {
                saveRecentlyReadToPrefs(migrated)
            }
            migrated
        } catch (e: Exception) {
            initialLastRead?.let { listOf(it) } ?: emptyList()
        }
    }

    private fun saveRecentlyReadToPrefs(list: List<com.example.data.model.QuranLastRead>) {
        val array = org.json.JSONArray()
        list.take(MAX_RECENTLY_READ_COUNT).forEach { item ->
            val obj = org.json.JSONObject()
            obj.put("surahNumber", item.surahNumber)
            obj.put("surahNameEnglish", item.surahNameEnglish)
            obj.put("surahNameArabic", item.surahNameArabic)
            obj.put("verseNumber", item.verseNumber)
            obj.put("verseIndex", item.verseIndex)
            obj.put("timestamp", item.timestamp)
            array.put(obj)
        }
        prefs?.edit()?.putString("recently_read_json", array.toString())?.apply()
    }

    // Custom Dhikrs Persistence
    private val _customDhikrs = MutableStateFlow<List<DhikrPreset>>(loadCustomDhikrs())
    val customDhikrs: StateFlow<List<DhikrPreset>> = _customDhikrs

    // All Dhikrs (Ordered & Persistent)
    private val _allDhikrs = MutableStateFlow<List<DhikrPreset>>(loadAllDhikrs())
    val allDhikrs: StateFlow<List<DhikrPreset>> = _allDhikrs

    private fun loadCustomDhikrs(): List<DhikrPreset> {
        val jsonString = prefs?.getString("custom_dhikrs_json", null) ?: return emptyList()
        return try {
            val jsonArray = org.json.JSONArray(jsonString)
            val list = mutableListOf<DhikrPreset>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    DhikrPreset(
                        id = obj.getString("id"),
                        nameEnglish = obj.getString("nameEnglish"),
                        nameArabic = obj.optString("nameArabic", ""),
                        translation = obj.optString("translation", ""),
                        defaultTarget = obj.optInt("defaultTarget", 33),
                        isCustom = true
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveCustomDhikrsToPrefs(list: List<DhikrPreset>) {
        val jsonArray = org.json.JSONArray()
        list.forEach { preset ->
            val obj = org.json.JSONObject()
            obj.put("id", preset.id)
            obj.put("nameEnglish", preset.nameEnglish)
            obj.put("nameArabic", preset.nameArabic)
            obj.put("translation", preset.translation)
            obj.put("defaultTarget", preset.defaultTarget)
            jsonArray.put(obj)
        }
        prefs?.edit()?.putString("custom_dhikrs_json", jsonArray.toString())?.apply()
    }

    private fun loadAllDhikrs(): List<DhikrPreset> {
        val jsonString = prefs?.getString("all_dhikrs_json", null)
        if (jsonString != null) {
            try {
                val jsonArray = org.json.JSONArray(jsonString)
                val list = mutableListOf<DhikrPreset>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        DhikrPreset(
                            id = obj.getString("id"),
                            nameEnglish = obj.getString("nameEnglish"),
                            nameArabic = obj.optString("nameArabic", ""),
                            translation = obj.optString("translation", ""),
                            defaultTarget = obj.optInt("defaultTarget", 33),
                            isCustom = obj.optBoolean("isCustom", false)
                        )
                    )
                }
                if (list.isNotEmpty()) {
                    return list
                }
            } catch (_: Exception) { }
        }
        val custom = loadCustomDhikrs()
        return DHIKR_PRESETS + custom
    }

    private fun saveAllDhikrsToPrefs(list: List<DhikrPreset>) {
        val jsonArray = org.json.JSONArray()
        list.forEach { preset ->
            val obj = org.json.JSONObject()
            obj.put("id", preset.id)
            obj.put("nameEnglish", preset.nameEnglish)
            obj.put("nameArabic", preset.nameArabic)
            obj.put("translation", preset.translation)
            obj.put("defaultTarget", preset.defaultTarget)
            obj.put("isCustom", preset.isCustom)
            jsonArray.put(obj)
        }
        prefs?.edit()?.putString("all_dhikrs_json", jsonArray.toString())
            ?.putLong("tasbeeh_updated_at", System.currentTimeMillis())
            ?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    fun setAllDhikrs(list: List<DhikrPreset>) {
        if (list.isEmpty()) return
        _allDhikrs.value = list
        saveAllDhikrsToPrefs(list)
    }

    fun restoreDefaultDhikrs(): List<DhikrPreset> {
        _allDhikrs.value = DHIKR_PRESETS
        saveAllDhikrsToPrefs(DHIKR_PRESETS)
        return DHIKR_PRESETS
    }

    fun addCustomDhikr(preset: DhikrPreset) {
        val updatedCustom = _customDhikrs.value + preset
        _customDhikrs.value = updatedCustom
        saveCustomDhikrsToPrefs(updatedCustom)

        val updatedAll = _allDhikrs.value + preset
        _allDhikrs.value = updatedAll
        saveAllDhikrsToPrefs(updatedAll)
    }

    // Lifetime Dhikr Totals (Monotonic, separate from session history)
    private val lifetimeInitMutex = Mutex()
    private val _lifetimeDhikrCounts = MutableStateFlow<Map<String, Long>>(loadLifetimeDhikrCounts())
    val lifetimeDhikrCounts: StateFlow<Map<String, Long>> = _lifetimeDhikrCounts

    private val _lifetimeDhikrLabels = MutableStateFlow<Map<String, String>>(loadLifetimeDhikrLabels())
    val lifetimeDhikrLabels: StateFlow<Map<String, String>> = _lifetimeDhikrLabels

    private fun loadLifetimeDhikrCounts(): Map<String, Long> {
        val jsonString = prefs?.getString(KEY_LIFETIME_DHIKR_COUNTS_JSON, null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(jsonString)
            val map = linkedMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.optLong(key, 0L)
                if (key.isNotBlank() && value > 0L) {
                    map[key] = value
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveLifetimeDhikrCountsToPrefs(counts: Map<String, Long>) {
        val obj = org.json.JSONObject()
        counts.forEach { (key, value) ->
            if (key.isNotBlank() && value > 0L) {
                obj.put(key, value)
            }
        }
        prefs?.edit()?.putString(KEY_LIFETIME_DHIKR_COUNTS_JSON, obj.toString())?.apply()
    }

    private fun loadLifetimeDhikrLabels(): Map<String, String> {
        val jsonString = prefs?.getString(KEY_LIFETIME_DHIKR_LABELS_JSON, null) ?: return emptyMap()
        return try {
            val obj = org.json.JSONObject(jsonString)
            val map = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val label = obj.optString(key, "").trim()
                if (key.isNotBlank() && label.isNotEmpty()) {
                    map[key] = label
                }
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun saveLifetimeDhikrLabelsToPrefs(labels: Map<String, String>) {
        val obj = org.json.JSONObject()
        labels.forEach { (key, label) ->
            if (key.isNotBlank() && label.isNotBlank()) {
                obj.put(key, label.trim())
            }
        }
        prefs?.edit()?.putString(KEY_LIFETIME_DHIKR_LABELS_JSON, obj.toString())?.apply()
    }

    fun isLifetimeDhikrInitialized(): Boolean {
        return prefs?.getBoolean(KEY_LIFETIME_DHIKR_INITIALIZED, false) ?: false
    }

    fun incrementLifetimeDhikrCount(preset: DhikrPreset, notifySync: Boolean = true) {
        val currentCounts = _lifetimeDhikrCounts.value.toMutableMap()
        currentCounts[preset.id] = (currentCounts[preset.id] ?: 0L) + 1L
        _lifetimeDhikrCounts.value = currentCounts
        saveLifetimeDhikrCountsToPrefs(currentCounts)

        if (preset.nameEnglish.isNotBlank()) {
            val currentLabels = _lifetimeDhikrLabels.value
            if (currentLabels[preset.id] != preset.nameEnglish.trim()) {
                val updatedLabels = currentLabels.toMutableMap()
                updatedLabels[preset.id] = preset.nameEnglish.trim()
                _lifetimeDhikrLabels.value = updatedLabels
                saveLifetimeDhikrLabelsToPrefs(updatedLabels)
            }
        }

        if (notifySync) {
            prefs?.edit()?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
            if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
        }
    }

    private fun resolveLifetimeKeyForHistoryName(dhikrName: String): String {
        val trimmed = dhikrName.trim()
        if (trimmed.isEmpty()) return "legacy_dhikr"
        DHIKR_PRESETS.firstOrNull { it.nameEnglish.equals(trimmed, ignoreCase = true) }?.let { return it.id }
        _customDhikrs.value.firstOrNull { it.nameEnglish.equals(trimmed, ignoreCase = true) }?.let { return it.id }
        _allDhikrs.value.firstOrNull { it.nameEnglish.equals(trimmed, ignoreCase = true) }?.let { return it.id }
        val normalized = trimmed
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return if (normalized.isNotEmpty()) "legacy_$normalized" else "legacy_dhikr"
    }

    /**
     * One-time initialization of persistent lifetime counts from all saved Tasbeeh history
     * rows (without the 50-row UI query limit) plus any current unfinished active counts.
     * Avoids double counting rounds that already reached target (since active count stays at
     * target when a completion row is written to dhikr_history).
     */
    suspend fun initializeLifetimeDhikrCountsIfNeeded() = lifetimeInitMutex.withLock {
        if (isLifetimeDhikrInitialized()) return@withLock

        val history = db.dhikrHistoryDao().getAllDhikrHistoryDirect()
        val computedCounts = linkedMapOf<String, Long>()
        val computedLabels = _lifetimeDhikrLabels.value.toMutableMap()
        val historyByKey = mutableMapOf<String, MutableList<DhikrHistoryEntity>>()

        // 1. Seed from all completed history sessions in Room (no 50-row cap)
        for (entry in history) {
            val completed = entry.countCompleted.toLong()
            if (completed <= 0L) continue
            val key = resolveLifetimeKeyForHistoryName(entry.dhikrName)
            computedCounts[key] = (computedCounts[key] ?: 0L) + completed
            historyByKey.getOrPut(key) { mutableListOf() }.add(entry)
            if (!computedLabels.containsKey(key) && entry.dhikrName.isNotBlank()) {
                val presetName = (DHIKR_PRESETS + _customDhikrs.value).firstOrNull { it.id == key }?.nameEnglish
                computedLabels[key] = presetName ?: entry.dhikrName.trim()
            }
        }

        // 2. Add unfinished active counts without double counting completed target rounds
        val candidatePresets = (DHIKR_PRESETS + _customDhikrs.value + _allDhikrs.value).distinctBy { it.id }
        for (preset in candidatePresets) {
            val activeCount = getSavedDhikrCount(preset.id)
            if (activeCount <= 0) continue

            val target = getSavedDhikrTarget(preset.id, preset.defaultTarget)
            val keyHistory = historyByKey[preset.id].orEmpty()
            val latest = keyHistory.maxByOrNull { it.timestamp }
            val hasMatchingCompletion = target > 0 && keyHistory.any {
                it.countCompleted == target && it.target == target
            }

            val unfinished = when {
                // Sitting at target right after auto-logging completion -> already in history
                target > 0 && activeCount == target && hasMatchingCompletion -> 0
                // Tapped beyond target after auto-logging completion -> only count extra taps
                target > 0 && activeCount > target && latest != null && latest.countCompleted == target && latest.target == target -> {
                    activeCount - target
                }
                // Completed previously at an older target and then changed target higher -> avoid re-counting exact match
                latest != null && activeCount == latest.countCompleted && latest.target < target && latest.countCompleted == latest.target -> 0
                else -> activeCount
            }

            if (unfinished > 0) {
                computedCounts[preset.id] = (computedCounts[preset.id] ?: 0L) + unfinished.toLong()
                if (preset.nameEnglish.isNotBlank()) {
                    computedLabels[preset.id] = preset.nameEnglish.trim()
                }
            }
        }

        // 3. Merge via max with any already-present values so this can never reduce or double count
        val mergedCounts = _lifetimeDhikrCounts.value.toMutableMap()
        for ((key, value) in computedCounts) {
            if (value > 0L) {
                val existing = mergedCounts[key] ?: 0L
                mergedCounts[key] = maxOf(existing, value)
            }
        }

        val hadNewTotals = mergedCounts != _lifetimeDhikrCounts.value
        _lifetimeDhikrCounts.value = mergedCounts
        _lifetimeDhikrLabels.value = computedLabels
        saveLifetimeDhikrCountsToPrefs(mergedCounts)
        saveLifetimeDhikrLabelsToPrefs(computedLabels)

        val editor = prefs?.edit()?.putBoolean(KEY_LIFETIME_DHIKR_INITIALIZED, true)
        if (hadNewTotals) {
            editor?.putLong("tasbeeh_updated_at", System.currentTimeMillis())
        }
        editor?.apply()

        if (hadNewTotals && syncManager?.isSyncingFromRemote?.get() != true) {
            syncManager?.notifyTasbeehStateChanged()
        }
    }

    /**
     * Merges remote or backup lifetime counts using per-dhikr max so syncing two devices
     * or restoring a backup can never double count or reduce any total.
     * Returns true if the local lifetime state changed.
     */
    fun mergeLifetimeDhikrFromRemote(
        remoteCounts: Map<String, Long>,
        remoteLabels: Map<String, String> = emptyMap(),
        preferRemoteLabels: Boolean = false
    ): Boolean {
        if (remoteCounts.isEmpty() && remoteLabels.isEmpty()) return false

        var changed = false
        val mergedCounts = _lifetimeDhikrCounts.value.toMutableMap()
        for ((key, remoteValue) in remoteCounts) {
            if (key.isBlank() || remoteValue <= 0L) continue
            val localValue = mergedCounts[key] ?: 0L
            if (remoteValue > localValue) {
                mergedCounts[key] = remoteValue
                changed = true
            }
        }

        val mergedLabels = _lifetimeDhikrLabels.value.toMutableMap()
        for ((key, remoteLabel) in remoteLabels) {
            val trimmed = remoteLabel.trim()
            if (key.isBlank() || trimmed.isEmpty()) continue
            val existing = mergedLabels[key]
            if (existing.isNullOrBlank() || (preferRemoteLabels && existing != trimmed)) {
                mergedLabels[key] = trimmed
                changed = true
            }
        }

        if (changed) {
            _lifetimeDhikrCounts.value = mergedCounts
            _lifetimeDhikrLabels.value = mergedLabels
            saveLifetimeDhikrCountsToPrefs(mergedCounts)
            saveLifetimeDhikrLabelsToPrefs(mergedLabels)
        }

        // If remote/backup supplied lifetime counts, mark initialized so a later init
        // pass will not add restored history sessions a second time.
        if (remoteCounts.isNotEmpty() && !isLifetimeDhikrInitialized()) {
            prefs?.edit()?.putBoolean(KEY_LIFETIME_DHIKR_INITIALIZED, true)?.apply()
        }

        return changed
    }

    fun updateCustomDhikr(preset: DhikrPreset) {
        val updatedCustom = _customDhikrs.value.map { if (it.id == preset.id) preset else it }
        _customDhikrs.value = updatedCustom
        saveCustomDhikrsToPrefs(updatedCustom)

        val updatedAll = _allDhikrs.value.map { if (it.id == preset.id) preset else it }
        _allDhikrs.value = updatedAll
        saveAllDhikrsToPrefs(updatedAll)

        // Keep lifetime breakdown label in sync if this dhikr already has a lifetime count
        if ((_lifetimeDhikrCounts.value[preset.id] ?: 0L) > 0L && preset.nameEnglish.isNotBlank()) {
            val updatedLabels = _lifetimeDhikrLabels.value.toMutableMap()
            updatedLabels[preset.id] = preset.nameEnglish.trim()
            _lifetimeDhikrLabels.value = updatedLabels
            saveLifetimeDhikrLabelsToPrefs(updatedLabels)
        }
    }

    fun deleteDhikr(presetId: String) {
        if (_allDhikrs.value.size <= 1) return // Last chip protection

        // Preserve label before removal so lifetime breakdown still shows deleted custom dhikr
        val deletedPreset = _allDhikrs.value.firstOrNull { it.id == presetId }
            ?: _customDhikrs.value.firstOrNull { it.id == presetId }
        if (deletedPreset != null && (_lifetimeDhikrCounts.value[presetId] ?: 0L) > 0L && deletedPreset.nameEnglish.isNotBlank()) {
            val updatedLabels = _lifetimeDhikrLabels.value.toMutableMap()
            updatedLabels[presetId] = deletedPreset.nameEnglish.trim()
            _lifetimeDhikrLabels.value = updatedLabels
            saveLifetimeDhikrLabelsToPrefs(updatedLabels)
        }

        val updatedAll = _allDhikrs.value.filterNot { it.id == presetId }
        _allDhikrs.value = updatedAll
        saveAllDhikrsToPrefs(updatedAll)

        val updatedCustom = _customDhikrs.value.filterNot { it.id == presetId }
        if (updatedCustom.size != _customDhikrs.value.size) {
            _customDhikrs.value = updatedCustom
            saveCustomDhikrsToPrefs(updatedCustom)
        }

        // Note: intentionally do NOT remove lifetime counts or labels for presetId.
        prefs?.edit()?.remove("dhikr_count_$presetId")?.remove("dhikr_target_$presetId")
            ?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    fun deleteCustomDhikr(presetId: String) {
        deleteDhikr(presetId)
    }

    // Custom Targets Persistence
    val BUILT_IN_TARGETS = listOf(33, 99, 100)
    private val _customTargets = MutableStateFlow<List<Int>>(loadCustomTargets())
    val customTargets: StateFlow<List<Int>> = _customTargets

    private fun loadCustomTargets(): List<Int> {
        val jsonString = prefs?.getString("custom_targets_json", null) ?: return emptyList()
        return try {
            val jsonArray = org.json.JSONArray(jsonString)
            val list = mutableListOf<Int>()
            for (i in 0 until jsonArray.length()) {
                val target = jsonArray.getInt(i)
                if (target > 0 && !BUILT_IN_TARGETS.contains(target) && !list.contains(target)) {
                    list.add(target)
                }
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveCustomTargetsToPrefs(list: List<Int>) {
        val jsonArray = org.json.JSONArray()
        list.forEach { jsonArray.put(it) }
        prefs?.edit()?.putString("custom_targets_json", jsonArray.toString())?.apply()
    }

    fun addCustomTarget(target: Int) {
        if (target <= 0 || BUILT_IN_TARGETS.contains(target) || _customTargets.value.contains(target)) return
        val updated = _customTargets.value + target
        _customTargets.value = updated
        saveCustomTargetsToPrefs(updated)
        prefs?.edit()?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    fun deleteCustomTarget(target: Int) {
        if (BUILT_IN_TARGETS.contains(target)) return
        val updated = _customTargets.value.filterNot { it == target }
        _customTargets.value = updated
        saveCustomTargetsToPrefs(updated)
        prefs?.edit()?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    // Per-Dhikr Count & Target Persistence
    fun getSavedDhikrCount(presetId: String): Int {
        return prefs?.getInt("dhikr_count_$presetId", 0) ?: 0
    }

    fun getDhikrCount(presetId: String): Int {
        return getSavedDhikrCount(presetId)
    }

    fun saveDhikrCount(presetId: String, count: Int) {
        prefs?.edit()?.putInt("dhikr_count_$presetId", count)
            ?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    fun getSavedDhikrTarget(presetId: String, defaultTarget: Int): Int {
        return prefs?.getInt("dhikr_target_$presetId", defaultTarget) ?: defaultTarget
    }

    fun getDhikrTarget(presetId: String): Int {
        return getSavedDhikrTarget(presetId, 33)
    }

    fun saveDhikrTarget(presetId: String, target: Int) {
        prefs?.edit()?.putInt("dhikr_target_$presetId", target)
            ?.putLong("tasbeeh_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyTasbeehStateChanged()
    }

    fun setCity(city: CityLocation) {
        _selectedCity.value = city
        _hasSavedLocation.value = true
        prefs?.edit()?.putString("selected_city_name", city.cityName)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        islamicDateRepository.updateLocation(city)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun autoConfigureFromLocation(city: CityLocation) {
        setCity(city)
        val regionalDefaults = com.example.data.util.LocationHelper.determineRegionalPrayerSettings(city)
        setCalcMethod(regionalDefaults.calcMethod)
        setHijriDateMethod(regionalDefaults.hijriDateMethod)
        setMadhab(regionalDefaults.madhab)
    }

    fun setCalcMethod(method: CalcMethod) {
        _calcMethod.value = method
        prefs?.edit()?.putString("calc_method", method.name)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        islamicDateRepository.updateCalcMethod(method)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setMadhab(m: Madhab) {
        _madhab.value = m
        prefs?.edit()?.putString("madhab", m.name)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        _appearanceMode.value = mode
        prefs?.edit()?.putString("appearance_mode", mode.name)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setTimeFormat(format: TimeFormat) {
        _timeFormat.value = format
        prefs?.edit()?.putString("time_format", format.name)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setTasbeehSound(sound: com.example.data.model.TasbeehSound) {
        _tasbeehSound.value = sound
        prefs?.edit()?.putString("tasbeeh_sound", sound.id)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _vibrationEnabled.value = enabled
        prefs?.edit()?.putBoolean("vibration_enabled", enabled)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setDhikrVolumeControlsEnabled(enabled: Boolean) {
        _dhikrVolumeControlsEnabled.value = enabled
        prefs?.edit()?.putBoolean("dhikr_volume_controls_enabled", enabled)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setHijriDateMethod(method: com.example.data.model.HijriDateMethod) {
        _hijriDateMethod.value = method
        prefs?.edit()?.putString("hijri_date_method", method.name)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        islamicDateRepository.updateHijriMethod(method)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setCustomHijriOffset(offset: Int) {
        _customHijriOffset.value = offset
        prefs?.edit()?.putInt("custom_hijri_offset", offset)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        islamicDateRepository.updateCustomOffset(offset)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setNaflPreference(
        tahajjud: Boolean = _naflPreferences.value.tahajjudEnabled,
        ishraq: Boolean = _naflPreferences.value.ishraqEnabled,
        duha: Boolean = _naflPreferences.value.duhaEnabled,
        awwabin: Boolean = _naflPreferences.value.awwabinEnabled
    ) {
        val updated = com.example.data.model.NaflPreferences(
            tahajjudEnabled = tahajjud,
            ishraqEnabled = ishraq,
            duhaEnabled = duha,
            awwabinEnabled = awwabin,
            naflOrder = _naflPreferences.value.naflOrder
        )
        _naflPreferences.value = updated
        prefs?.edit()
            ?.putBoolean("nafl_tahajjud_enabled", tahajjud)
            ?.putBoolean("nafl_ishraq_enabled", ishraq)
            ?.putBoolean("nafl_duha_enabled", duha)
            ?.putBoolean("nafl_awwabin_enabled", awwabin)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())
            ?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setNaflOrder(newOrder: List<String>) {
        val updated = _naflPreferences.value.copy(naflOrder = newOrder)
        _naflPreferences.value = updated
        prefs?.edit()?.putString("nafl_prayer_order", newOrder.joinToString(","))
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun resetNaflOrder() {
        setNaflOrder(com.example.data.model.NaflPreferences.DEFAULT_NAFL_ORDER)
    }

    fun getTodayPrayerTimes(): List<PrayerItem> {
        val city = _selectedCity.value
        return PrayerCalc.calculatePrayerTimes(
            latitude = city.latitude,
            longitude = city.longitude,
            date = Date(),
            method = _calcMethod.value,
            madhab = _madhab.value,
            timeZoneOffsetHours = city.timezoneOffsetHours,
            is24Hour = _timeFormat.value.is24Hour
        )
    }

    fun setHomeFeaturesPreference(
        continueReading: Boolean = _homeFeaturesPreferences.value.continueReadingEnabled,
        rightNow: Boolean = _homeFeaturesPreferences.value.rightNowEnabled,
        tonight: Boolean = _homeFeaturesPreferences.value.tonightEnabled,
        nextOpportunity: Boolean = _homeFeaturesPreferences.value.nextOpportunityEnabled,
        weeklyOverview: Boolean = _homeFeaturesPreferences.value.weeklyOverviewEnabled,
        moments: Boolean = _homeFeaturesPreferences.value.momentsEnabled,
        quietMode: Boolean = _homeFeaturesPreferences.value.quietModeEnabled,
        prayerJourney: Boolean = _homeFeaturesPreferences.value.prayerJourneyEnabled,
        recentlyRead: Boolean = _homeFeaturesPreferences.value.recentlyReadEnabled,
        quranLens: Boolean = _homeFeaturesPreferences.value.quranLensEnabled,
        nightIsComing: Boolean = _homeFeaturesPreferences.value.nightIsComingEnabled,
        reflection: Boolean = _homeFeaturesPreferences.value.reflectionEnabled
    ) {
        val updated = com.example.data.model.HomeFeaturesPreferences(
            continueReadingEnabled = continueReading,
            rightNowEnabled = rightNow,
            tonightEnabled = tonight,
            nextOpportunityEnabled = nextOpportunity,
            weeklyOverviewEnabled = weeklyOverview,
            momentsEnabled = moments,
            quietModeEnabled = quietMode,
            prayerJourneyEnabled = prayerJourney,
            recentlyReadEnabled = recentlyRead,
            quranLensEnabled = quranLens,
            nightIsComingEnabled = nightIsComing,
            reflectionEnabled = reflection,
            featureOrder = _homeFeaturesPreferences.value.featureOrder
        )
        _homeFeaturesPreferences.value = updated
        prefs?.edit()
            ?.putBoolean("feat_continue_reading", continueReading)
            ?.putBoolean("feat_right_now", rightNow)
            ?.putBoolean("feat_tonight", tonight)
            ?.putBoolean("feat_next_opportunity", nextOpportunity)
            ?.putBoolean("feat_weekly_overview", weeklyOverview)
            ?.putBoolean("feat_moments", moments)
            ?.putBoolean("feat_quiet_mode", quietMode)
            ?.putBoolean("feat_prayer_journey", prayerJourney)
            ?.putBoolean("feat_recently_read", recentlyRead)
            ?.putBoolean("feat_quran_lens", quranLens)
            ?.putBoolean("feat_night_is_coming", nightIsComing)
            ?.putBoolean("feat_reflection", reflection)
            ?.putLong("preferences_updated_at", System.currentTimeMillis())
            ?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun setHomeFeatureOrder(newOrder: List<String>) {
        val validOrder = newOrder.map { it.uppercase() }
            .filter { com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER.contains(it) }
        val missing = com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER.filter { !validOrder.contains(it) }
        val finalOrder = validOrder + missing
        val updated = _homeFeaturesPreferences.value.copy(featureOrder = finalOrder)
        _homeFeaturesPreferences.value = updated
        prefs?.edit()?.putString("home_feature_order", finalOrder.joinToString(","))
            ?.putLong("preferences_updated_at", System.currentTimeMillis())?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPreferencesChanged()
    }

    fun resetHomeFeatureOrder() {
        setHomeFeatureOrder(com.example.data.model.HomeFeaturesPreferences.DEFAULT_FEATURE_ORDER)
    }

    /**
     * Records a recently accessed Surah (with its meaningful Ayah metadata) in the capped
     * 5-Surah history WITHOUT overwriting the user's saved last reading position.
     * Reopening a Surah already in history updates its timestamp/Ayah and moves it to index 0.
     */
    fun recordRecentlyAccessed(
        surahNumber: Int,
        verseNumber: Int,
        verseIndex: Int = (verseNumber - 1).coerceAtLeast(0)
    ) {
        val currentList = _recentlyReadList.value
        val maxExistingTimestamp = currentList.maxOfOrNull { it.timestamp } ?: 0L
        val now = maxOf(System.currentTimeMillis(), maxExistingTimestamp + 1L)
        val entry = normalizeReadingLocation(
            surahNumber = surahNumber,
            surahNameEnglish = "",
            surahNameArabic = "",
            verseNumber = verseNumber,
            verseIndex = verseIndex,
            timestamp = now
        ) ?: return

        val trimmed = deduplicateAndCapRecent(
            listOf(entry) + currentList.filterNot { it.surahNumber == entry.surahNumber }
        )
        _recentlyReadList.value = trimmed
        saveRecentlyReadToPrefs(trimmed)
        prefs?.edit()?.putLong("quran_progress_updated_at", now)?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyQuranProgressChanged()
    }

    fun saveLastReadPosition(
        surahNumber: Int,
        surahNameEn: String,
        surahNameAr: String,
        verseNumber: Int,
        verseIndex: Int
    ) {
        val now = System.currentTimeMillis()
        val lastRead = normalizeReadingLocation(
            surahNumber = surahNumber,
            surahNameEnglish = surahNameEn,
            surahNameArabic = surahNameAr,
            verseNumber = verseNumber,
            verseIndex = verseIndex,
            timestamp = now
        ) ?: return
        _lastReadPosition.value = lastRead

        // Never generate new history chips from scroll/automatic reading-position saves.
        // Only update the Ayah metadata of an existing Surah entry in place.
        val currentList = _recentlyReadList.value
        val existingIndex = currentList.indexOfFirst { it.surahNumber == lastRead.surahNumber }
        if (existingIndex >= 0) {
            val existing = currentList[existingIndex]
            if (existing.verseNumber != lastRead.verseNumber || existing.verseIndex != lastRead.verseIndex) {
                val updatedList = currentList.toMutableList().apply {
                    this[existingIndex] = existing.copy(
                        surahNameEnglish = lastRead.surahNameEnglish,
                        surahNameArabic = lastRead.surahNameArabic,
                        verseNumber = lastRead.verseNumber,
                        verseIndex = lastRead.verseIndex
                    )
                }
                val trimmed = deduplicateAndCapRecent(updatedList)
                _recentlyReadList.value = trimmed
                saveRecentlyReadToPrefs(trimmed)
            }
        }

        prefs?.edit()
            ?.putInt("last_read_surah", lastRead.surahNumber)
            ?.putString("last_read_surah_en", lastRead.surahNameEnglish)
            ?.putString("last_read_surah_ar", lastRead.surahNameArabic)
            ?.putInt("last_read_verse", lastRead.verseNumber)
            ?.putInt("last_read_verse_index", lastRead.verseIndex)
            ?.putLong("last_read_timestamp", lastRead.timestamp)
            ?.putLong("quran_progress_updated_at", now)
            ?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyQuranProgressChanged()
    }

    fun getPrayerLogsForDates(dates: List<String>): Flow<List<PrayerLogEntity>> {
        return db.prayerLogDao().getPrayerLogsForDates(dates)
    }
    // Qada Persistence
    fun getQadaCount(prayerName: com.example.data.model.PrayerName): Int {
        return prefs?.getInt("qada_${prayerName.name}", 0) ?: 0
    }

    fun getQadaTimestamp(prayerName: com.example.data.model.PrayerName): Long {
        return prefs?.getLong("qada_timestamp_${prayerName.name}", 0L) ?: 0L
    }

    fun setQadaCount(prayerName: com.example.data.model.PrayerName, count: Int) {
        val safeCount = Math.max(0, count)
        val now = System.currentTimeMillis()
        val editor = prefs?.edit()
        editor?.putInt("qada_${prayerName.name}", safeCount)
        editor?.putLong("qada_timestamp_${prayerName.name}", now)
        if (safeCount > 0) {
            editor?.putBoolean("qada_ever_added_${prayerName.name}", true)
        }
        editor?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyQadaChanged(prayerName)
    }

    fun hasEverHadQada(prayerName: com.example.data.model.PrayerName): Boolean {
        return prefs?.getBoolean("qada_ever_added_${prayerName.name}", false) ?: false
    }

    fun setHasEverHadQada(prayerName: com.example.data.model.PrayerName, everAdded: Boolean) {
        prefs?.edit()?.putBoolean("qada_ever_added_${prayerName.name}", everAdded)
            ?.putLong("qada_timestamp_${prayerName.name}", System.currentTimeMillis())
            ?.apply()
    }
    
    // Quran Goal Persistence
    fun getDailyQuranGoal(): Int {
        return prefs?.getInt("daily_quran_goal", 0) ?: 0
    }
    
    fun setDailyQuranGoal(pages: Int) {
        val safePages = Math.max(0, pages)
        val now = System.currentTimeMillis()
        prefs?.edit()?.putInt("daily_quran_goal", safePages)
            ?.putLong("quran_progress_updated_at", now)?.apply()
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyQuranProgressChanged()
    }

    // Quran Translation Preference (English / Roman Urdu)
    fun getQuranTranslation(): com.example.data.model.QuranTranslation {
        val saved = prefs?.getString("quran_translation", null)
        return com.example.data.model.QuranTranslation.fromId(saved)
    }

    fun setQuranTranslation(translation: com.example.data.model.QuranTranslation) {
        prefs?.edit()?.putString("quran_translation", translation.id)?.apply()
    }

    // Surah Playback Progress Persistence
    fun getSurahPlaybackProgressMap(): Map<Int, Float> {
        val result = mutableMapOf<Int, Float>()
        val all = prefs?.all ?: emptyMap()
        for ((key, value) in all) {
            if (key.startsWith("surah_audio_prog_")) {
                val sNum = key.removePrefix("surah_audio_prog_").toIntOrNull()
                val prog = when (value) {
                    is Float -> value
                    is Double -> value.toFloat()
                    is Int -> value.toFloat()
                    is String -> value.toFloatOrNull() ?: 0f
                    else -> 0f
                }
                if (sNum != null && prog > 0f) {
                    result[sNum] = prog
                }
            }
        }
        return result
    }

    fun setSurahPlaybackProgress(surahNumber: Int, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        prefs?.edit()?.putFloat("surah_audio_prog_$surahNumber", clamped)?.apply()
    }

    fun getAllPrayerLogs(): kotlinx.coroutines.flow.Flow<List<com.example.data.db.PrayerLogEntity>> {
        return db.prayerLogDao().getAllPrayerLogs()
    }


    // Room DB integrations
    fun getTodayDateString(): String {
        val city = _selectedCity.value
        val offsetMillis = (city.timezoneOffsetHours * 3600000).toInt()
        val offsetHours = offsetMillis / 3600000
        val offsetMins = Math.abs((offsetMillis / 60000) % 60)
        val tzId = String.format(java.util.Locale.US, "GMT%+03d:%02d", offsetHours, offsetMins)
        val cityTz = java.util.SimpleTimeZone(offsetMillis, tzId)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        sdf.timeZone = cityTz
        return sdf.format(Date())
    }

    private fun getCityTimeZone(): java.util.TimeZone {
        val city = _selectedCity.value
        val offsetMillis = (city.timezoneOffsetHours * 3600000).toInt()
        val offsetHours = offsetMillis / 3600000
        val offsetMins = Math.abs((offsetMillis / 60000) % 60)
        val tzId = String.format(java.util.Locale.US, "GMT%+03d:%02d", offsetHours, offsetMins)
        return java.util.SimpleTimeZone(offsetMillis, tzId)
    }

    private fun getFajrMillisForCityDate(date: java.time.LocalDate): Long? {
        val city = _selectedCity.value
        val zoneId = try { getCityTimeZone().toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val noonMillis = date.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        val times = PrayerCalc.calculatePrayerTimes(
            latitude = city.latitude,
            longitude = city.longitude,
            date = Date(noonMillis),
            method = _calcMethod.value,
            madhab = _madhab.value,
            timeZoneOffsetHours = city.timezoneOffsetHours,
            updateActiveTimeZone = false
        )
        return times.find { it.name == PrayerName.FAJR }?.timeMillis
    }

    /**
     * Returns the current prayer day date ("yyyy-MM-dd") in the selected city's timezone.
     * The prayer day rolls over at Fajr, not at midnight: if [nowMillis] is before today's
     * Fajr, yesterday's date is returned; otherwise today's date is returned.
     */
    fun getPrayerDayDateString(nowMillis: Long = System.currentTimeMillis()): String {
        val cityTz = getCityTimeZone()
        val zoneId = try { cityTz.toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val todayFajr = getFajrMillisForCityDate(today)
        val prayerDay = if (todayFajr != null && nowMillis < todayFajr) today.minusDays(1) else today
        return prayerDay.toString()
    }

    /**
     * Calculates prayer times for a specific "yyyy-MM-dd" date in the selected city's timezone
     * without mutating [PrayerCalc.activeTimeZone].
     */
    fun getPrayerTimesForDate(
        dateString: String,
        nowMillis: Long = System.currentTimeMillis()
    ): List<PrayerItem> {
        val city = _selectedCity.value
        val cityTz = getCityTimeZone()
        val zoneId = try { cityTz.toZoneId() } catch (_: Exception) { java.time.ZoneId.systemDefault() }
        val targetDate = try {
            java.time.LocalDate.parse(dateString)
        } catch (_: Exception) {
            java.time.Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        }
        val noonMillis = targetDate.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        return PrayerCalc.calculatePrayerTimes(
            latitude = city.latitude,
            longitude = city.longitude,
            date = Date(noonMillis),
            method = _calcMethod.value,
            madhab = _madhab.value,
            timeZoneOffsetHours = city.timezoneOffsetHours,
            is24Hour = _timeFormat.value.is24Hour,
            updateActiveTimeZone = false
        )
    }

    fun getPrayerDayPrayerTimes(nowMillis: Long = System.currentTimeMillis()): List<PrayerItem> {
        return getPrayerTimesForDate(getPrayerDayDateString(nowMillis), nowMillis)
    }

    private val prayerLogMutex = Mutex()

    fun getPrayerLogForToday(): Flow<PrayerLogEntity?> {
        return db.prayerLogDao().getPrayerLogForDate(getPrayerDayDateString())
    }

    fun getPrayerLogForDateFlow(dateString: String): Flow<PrayerLogEntity?> {
        return db.prayerLogDao().getPrayerLogForDate(dateString)
    }

    suspend fun getPrayerLogForDateDirect(dateString: String): PrayerLogEntity? {
        return db.prayerLogDao().getPrayerLogForDateDirect(dateString)
    }

    suspend fun savePrayerNote(
        prayerName: PrayerName,
        dateString: String = getPrayerDayDateString(),
        note: String?
    ): Boolean = prayerLogMutex.withLock {
        if (prayerName == PrayerName.SUNRISE) return@withLock false
        val existing = db.prayerLogDao().getPrayerLogForDateDirect(dateString) ?: PrayerLogEntity(date = dateString)
        val now = System.currentTimeMillis()
        val updated = existing.withNote(prayerName, note).copy(updatedAt = now, isDeleted = false)
        db.prayerLogDao().insertOrUpdatePrayerLog(updated)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPrayerLogChanged(updated)
        return@withLock true
    }

    suspend fun setPrayerQadaAdded(
        prayerName: PrayerName,
        dateString: String = getPrayerDayDateString(),
        added: Boolean
    ): Boolean = prayerLogMutex.withLock {
        if (prayerName == PrayerName.SUNRISE) return@withLock false
        val existing = db.prayerLogDao().getPrayerLogForDateDirect(dateString) ?: PrayerLogEntity(date = dateString)
        val now = System.currentTimeMillis()
        val updated = existing.withQadaAdded(prayerName, added).copy(updatedAt = now, isDeleted = false)
        db.prayerLogDao().insertOrUpdatePrayerLog(updated)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPrayerLogChanged(updated)
        return@withLock true
    }

    suspend fun setPrayerStatus(
        prayerName: PrayerName,
        dateString: String = getPrayerDayDateString(),
        status: com.example.data.model.PrayerStatus,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = prayerLogMutex.withLock {
        if (prayerName == PrayerName.SUNRISE) return@withLock false

        val prayerDayDate = getPrayerDayDateString(nowMillis)
        if (status == com.example.data.model.PrayerStatus.PRAYED) {
            if (dateString > prayerDayDate) {
                return@withLock false
            }
            if (dateString == prayerDayDate) {
                val prayerDayTimes = getPrayerTimesForDate(prayerDayDate, nowMillis)
                val prayer = prayerDayTimes.find { it.name == prayerName }
                if (prayer != null && nowMillis < prayer.timeMillis) {
                    // Do not allow marking upcoming prayer as completed
                    return@withLock false
                }
            }
        }

        val existing = db.prayerLogDao().getPrayerLogForDateDirect(dateString) ?: PrayerLogEntity(date = dateString)
        val wasQadaAdded = existing.isQadaAdded(prayerName)
        val isCompleted = status == com.example.data.model.PrayerStatus.PRAYED
        val isMissed = status == com.example.data.model.PrayerStatus.MISSED
        val now = System.currentTimeMillis()

        val updated = when (prayerName) {
            PrayerName.FAJR -> existing.copy(
                fajrCompleted = isCompleted,
                fajrMissed = isMissed,
                fajrQadaAdded = if (isCompleted) false else existing.fajrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.DHUHR -> existing.copy(
                dhuhrCompleted = isCompleted,
                dhuhrMissed = isMissed,
                dhuhrQadaAdded = if (isCompleted) false else existing.dhuhrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.ASR -> existing.copy(
                asrCompleted = isCompleted,
                asrMissed = isMissed,
                asrQadaAdded = if (isCompleted) false else existing.asrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.MAGHRIB -> existing.copy(
                maghribCompleted = isCompleted,
                maghribMissed = isMissed,
                maghribQadaAdded = if (isCompleted) false else existing.maghribQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.ISHA -> existing.copy(
                ishaCompleted = isCompleted,
                ishaMissed = isMissed,
                ishaQadaAdded = if (isCompleted) false else existing.ishaQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.SUNRISE -> existing
        }
        db.prayerLogDao().insertOrUpdatePrayerLog(updated)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPrayerLogChanged(updated)

        appContext?.let { ctx ->
            if (isCompleted) {
                try {
                    val smartManager = com.example.data.reminder.SmartPrayerNotificationManager(ctx)
                    smartManager.onPrayerCompletedInApp(prayerName, dateString)
                } catch (_: Exception) {}
            } else if (isMissed) {
                try {
                    val smartManager = com.example.data.reminder.SmartPrayerNotificationManager(ctx)
                    smartManager.cancelFollowUpAlarm(prayerName, dateString)
                    smartManager.cancelPrayerNotification(prayerName, dateString)
                } catch (_: Exception) {}
            }
        }

        if (isCompleted && wasQadaAdded) {
            val currentCount = getQadaCount(prayerName)
            if (currentCount > 0) {
                setQadaCount(prayerName, currentCount - 1)
            }
        }
        return@withLock true
    }

    suspend fun makeUpQadaPrayer(prayerName: PrayerName): Boolean = prayerLogMutex.withLock {
        if (prayerName == PrayerName.SUNRISE) return@withLock false

        val currentCount = getQadaCount(prayerName)
        if (currentCount <= 0) return@withLock false

        // 1. Decrement Qada count
        val newCount = (currentCount - 1).coerceAtLeast(0)
        setQadaCount(prayerName, newCount)

        // 2. Identify the originating missed prayer record in Room DB (FIFO: oldest first)
        val allLogsAsc = db.prayerLogDao().getAllPrayerLogsDirectAsc()

        // Prioritize finding the oldest record where this prayer was marked missed and explicitly added to Qada
        val explicitTarget = allLogsAsc.firstOrNull {
            it.isMissed(prayerName) && it.isQadaAdded(prayerName) && !it.isCompleted(prayerName)
        }

        // Fallback: oldest record where this prayer is missed and not completed
        val fallbackTarget = if (explicitTarget == null) {
            allLogsAsc.firstOrNull { it.isMissed(prayerName) && !it.isCompleted(prayerName) }
        } else null

        val targetLog = explicitTarget ?: fallbackTarget

        if (targetLog != null) {
            val now = System.currentTimeMillis()
            val updated = when (prayerName) {
                PrayerName.FAJR -> targetLog.copy(fajrCompleted = true, fajrMissed = false, fajrQadaAdded = false, updatedAt = now, isDeleted = false)
                PrayerName.DHUHR -> targetLog.copy(dhuhrCompleted = true, dhuhrMissed = false, dhuhrQadaAdded = false, updatedAt = now, isDeleted = false)
                PrayerName.ASR -> targetLog.copy(asrCompleted = true, asrMissed = false, asrQadaAdded = false, updatedAt = now, isDeleted = false)
                PrayerName.MAGHRIB -> targetLog.copy(maghribCompleted = true, maghribMissed = false, maghribQadaAdded = false, updatedAt = now, isDeleted = false)
                PrayerName.ISHA -> targetLog.copy(ishaCompleted = true, ishaMissed = false, ishaQadaAdded = false, updatedAt = now, isDeleted = false)
                PrayerName.SUNRISE -> targetLog
            }
            db.prayerLogDao().insertOrUpdatePrayerLog(updated)
            if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPrayerLogChanged(updated)
        }

        return@withLock true
    }

    suspend fun setPrayerCompleted(
        prayerName: PrayerName,
        dateString: String = getPrayerDayDateString(),
        completed: Boolean
    ): Boolean {
        val status = if (completed) com.example.data.model.PrayerStatus.PRAYED else com.example.data.model.PrayerStatus.NEEDS_INPUT
        return setPrayerStatus(prayerName, dateString, status)
    }

    suspend fun togglePrayerCompleted(
        prayerName: PrayerName,
        currentLog: PrayerLogEntity? = null,
        dateString: String = getPrayerDayDateString(),
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = prayerLogMutex.withLock {
        if (prayerName == PrayerName.SUNRISE) return@withLock false

        val date = dateString
        // Always read direct from DB inside lock to ensure fresh state and prevent rapid-tap race conditions
        val existing = db.prayerLogDao().getPrayerLogForDateDirect(date) ?: PrayerLogEntity(date = date)
        val isCurrentlyCompleted = existing.isCompleted(prayerName)

        val targetStatus = if (isCurrentlyCompleted) {
            com.example.data.model.PrayerStatus.NEEDS_INPUT
        } else {
            com.example.data.model.PrayerStatus.PRAYED
        }

        val prayerDayDate = getPrayerDayDateString(nowMillis)
        if (targetStatus == com.example.data.model.PrayerStatus.PRAYED) {
            if (date > prayerDayDate) {
                return@withLock false
            }
            if (date == prayerDayDate) {
                val prayerDayTimes = getPrayerTimesForDate(prayerDayDate, nowMillis)
                val prayer = prayerDayTimes.find { it.name == prayerName }
                if (prayer != null && nowMillis < prayer.timeMillis) {
                    // Do not allow marking upcoming prayer as completed
                    return@withLock false
                }
            }
        }

        val wasQadaAdded = existing.isQadaAdded(prayerName)
        val isCompleted = targetStatus == com.example.data.model.PrayerStatus.PRAYED
        val isMissed = targetStatus == com.example.data.model.PrayerStatus.MISSED
        val now = System.currentTimeMillis()

        val updated = when (prayerName) {
            PrayerName.FAJR -> existing.copy(
                fajrCompleted = isCompleted,
                fajrMissed = isMissed,
                fajrQadaAdded = if (isCompleted) false else existing.fajrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.DHUHR -> existing.copy(
                dhuhrCompleted = isCompleted,
                dhuhrMissed = isMissed,
                dhuhrQadaAdded = if (isCompleted) false else existing.dhuhrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.ASR -> existing.copy(
                asrCompleted = isCompleted,
                asrMissed = isMissed,
                asrQadaAdded = if (isCompleted) false else existing.asrQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.MAGHRIB -> existing.copy(
                maghribCompleted = isCompleted,
                maghribMissed = isMissed,
                maghribQadaAdded = if (isCompleted) false else existing.maghribQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.ISHA -> existing.copy(
                ishaCompleted = isCompleted,
                ishaMissed = isMissed,
                ishaQadaAdded = if (isCompleted) false else existing.ishaQadaAdded,
                updatedAt = now,
                isDeleted = false
            )
            PrayerName.SUNRISE -> existing
        }
        db.prayerLogDao().insertOrUpdatePrayerLog(updated)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyPrayerLogChanged(updated)

        if (isCompleted && wasQadaAdded) {
            val currentCount = getQadaCount(prayerName)
            if (currentCount > 0) {
                setQadaCount(prayerName, currentCount - 1)
            }
        }
        return@withLock true
    }

    // Dhikr History
    val dhikrHistory: Flow<List<DhikrHistoryEntity>> = db.dhikrHistoryDao().getAllDhikrHistory()

    suspend fun recordDhikrCompletion(dhikrPreset: DhikrPreset, count: Int, target: Int) {
        val entity = DhikrHistoryEntity(
            dhikrName = dhikrPreset.nameEnglish,
            arabicText = dhikrPreset.nameArabic,
            countCompleted = count,
            target = target,
            syncId = java.util.UUID.randomUUID().toString()
        )
        db.dhikrHistoryDao().insertDhikrHistory(entity)
        if (syncManager?.isSyncingFromRemote?.get() != true) syncManager?.notifyDhikrHistoryAdded(entity)
    }

    // Quran Bookmarks
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().getAllBookmarks()

    fun isBookmarked(surahNumber: Int, verseNumber: Int): Flow<Boolean> {
        return db.bookmarkDao().isBookmarked(surahNumber, verseNumber)
    }

    suspend fun toggleBookmark(
        surahNumber: Int,
        verseNumber: Int,
        surahNameEn: String,
        surahNameAr: String,
        textAr: String,
        textEn: String,
        currentlyBookmarked: Boolean
    ) {
        val now = System.currentTimeMillis()
        if (currentlyBookmarked) {
            db.bookmarkDao().markBookmarkDeleted(surahNumber, verseNumber, now)
            val deleted = db.bookmarkDao().getBookmarkByVerse(surahNumber, verseNumber)
            if (deleted != null && syncManager?.isSyncingFromRemote?.get() != true) {
                syncManager?.notifyBookmarkChanged(deleted)
            }
        } else {
            val existing = db.bookmarkDao().getBookmarkByVerse(surahNumber, verseNumber)
            val bookmark = BookmarkEntity(
                id = existing?.id ?: 0,
                surahNumber = surahNumber,
                verseNumber = verseNumber,
                surahNameEnglish = surahNameEn,
                surahNameArabic = surahNameAr,
                verseTextArabic = textAr,
                verseTextTranslation = textEn,
                timestamp = now,
                updatedAt = now,
                isDeleted = false
            )
            db.bookmarkDao().addBookmark(bookmark)
            if (syncManager?.isSyncingFromRemote?.get() != true) {
                syncManager?.notifyBookmarkChanged(bookmark)
            }
        }
    }

    // Dua Library DAO Integration (One-to-Many Collections)
    val allCategoriesWithDuas: Flow<List<DuaCategoryWithDuas>> = db.duaDao().getCategoriesWithDuas()
    val allDuasFlow: Flow<List<DuaEntity>> = db.duaDao().getAllDuas()
    val allCategoriesFlow: Flow<List<DuaCategoryEntity>> = db.duaDao().getAllCategories()

    fun getDuasForCategory(categoryIdOrTitle: String): Flow<List<DuaEntity>> {
        return db.duaDao().getDuasByCategory(categoryIdOrTitle)
    }

    fun getCategoryWithDuas(categoryIdOrTitle: String): Flow<DuaCategoryWithDuas?> {
        return db.duaDao().getCategoryWithDuas(categoryIdOrTitle)
    }

    suspend fun getDuasForCategoryDirect(categoryIdOrTitle: String): List<DuaEntity> {
        return db.duaDao().getDuasByCategoryDirect(categoryIdOrTitle)
    }

    suspend fun ensureDuaDataPopulated(
        categories: List<DuaCategoryEntity>,
        duas: List<DuaEntity>
    ) {
        if (db.duaDao().getCategoryCount() == 0 || db.duaDao().getDuaCount() == 0) {
            db.duaDao().insertCategories(categories)
            db.duaDao().insertDuas(duas)
        }
    }

    // =========================================================================
    // SYNC MANAGER SUPPORT METHODS (LOCAL PERSISTENCE LAYER FOR CLOUD SYNC)
    // =========================================================================

    fun getPreferencesTimestamp(): Long = prefs?.getLong("preferences_updated_at", 0L) ?: 0L
    fun getQuranProgressTimestamp(): Long = prefs?.getLong("quran_progress_updated_at", 0L) ?: 0L
    fun getTasbeehStateTimestamp(): Long = prefs?.getLong("tasbeeh_updated_at", 0L) ?: 0L

    suspend fun getAllRawPrayerLogsDirect(): List<PrayerLogEntity> = db.prayerLogDao().getAllRawPrayerLogsDirect()
    suspend fun getRawPrayerLogForDateDirect(date: String): PrayerLogEntity? = db.prayerLogDao().getRawPrayerLogForDateDirect(date)

    suspend fun applyPrayerLogFromRemote(log: PrayerLogEntity) {
        db.prayerLogDao().insertOrUpdatePrayerLog(log)
    }

    suspend fun getAllRawBookmarksDirect(): List<BookmarkEntity> = db.bookmarkDao().getAllRawBookmarksDirect()
    suspend fun getRawBookmarkDirect(surah: Int, verse: Int): BookmarkEntity? = db.bookmarkDao().getBookmarkByVerse(surah, verse)

    suspend fun applyBookmarkFromRemote(bookmark: BookmarkEntity) {
        val existing = db.bookmarkDao().getBookmarkByVerse(bookmark.surahNumber, bookmark.verseNumber)
        val entity = bookmark.copy(id = existing?.id ?: 0)
        db.bookmarkDao().addBookmark(entity)
    }

    suspend fun getAllDhikrHistoryDirect(): List<DhikrHistoryEntity> = db.dhikrHistoryDao().getAllDhikrHistoryDirect()
    suspend fun getDhikrHistoryBySyncId(syncId: String): DhikrHistoryEntity? = db.dhikrHistoryDao().getDhikrHistoryBySyncId(syncId)

    suspend fun applyDhikrHistoryFromRemote(entry: DhikrHistoryEntity) {
        val existing = db.dhikrHistoryDao().getDhikrHistoryBySyncId(entry.syncId)
        if (existing == null) {
            db.dhikrHistoryDao().insertDhikrHistory(entry.copy(id = 0))
        }
    }

    fun applyQadaFromRemote(prayerName: PrayerName, count: Int, everAdded: Boolean, timestamp: Long) {
        val editor = prefs?.edit()
        editor?.putInt("qada_${prayerName.name}", count)
        editor?.putBoolean("qada_ever_added_${prayerName.name}", everAdded)
        editor?.putLong("qada_timestamp_${prayerName.name}", timestamp)
        editor?.apply()
    }

    fun applyQuranProgressFromRemote(
        lastRead: com.example.data.model.QuranLastRead?,
        recentlyRead: List<com.example.data.model.QuranLastRead>,
        dailyGoal: Int,
        timestamp: Long
    ) {
        val validLastRead = lastRead?.let {
            normalizeReadingLocation(
                surahNumber = it.surahNumber,
                surahNameEnglish = it.surahNameEnglish,
                surahNameArabic = it.surahNameArabic,
                verseNumber = it.verseNumber,
                verseIndex = it.verseIndex,
                timestamp = it.timestamp
            )
        }
        val validRecent = deduplicateAndCapRecent(recentlyRead)
        _lastReadPosition.value = validLastRead
        _recentlyReadList.value = validRecent
        saveRecentlyReadToPrefs(validRecent)
        val editor = prefs?.edit()
        if (validLastRead != null) {
            editor?.putInt("last_read_surah", validLastRead.surahNumber)
                ?.putString("last_read_surah_en", validLastRead.surahNameEnglish)
                ?.putString("last_read_surah_ar", validLastRead.surahNameArabic)
                ?.putInt("last_read_verse", validLastRead.verseNumber)
                ?.putInt("last_read_verse_index", validLastRead.verseIndex)
                ?.putLong("last_read_timestamp", validLastRead.timestamp)
        }
        editor?.putInt("daily_quran_goal", dailyGoal)
        editor?.putLong("quran_progress_updated_at", timestamp)
        editor?.apply()
    }

    fun applyTasbeehStateFromRemote(
        customPresets: List<DhikrPreset>,
        customTargets: List<Int>,
        activeCounts: Map<String, Int>,
        activeTargets: Map<String, Int>,
        timestamp: Long,
        lifetimeCounts: Map<String, Long> = emptyMap(),
        lifetimeLabels: Map<String, String> = emptyMap()
    ) {
        // Merge custom presets (union by ID)
        val currentPresets = _customDhikrs.value.associateBy { it.id }.toMutableMap()
        for (p in customPresets) {
            currentPresets[p.id] = p
        }
        val mergedPresets = currentPresets.values.toList()
        _customDhikrs.value = mergedPresets
        saveCustomDhikrsToPrefs(mergedPresets)

        // Merge custom targets (union)
        val mergedTargets = (_customTargets.value + customTargets).distinct().filter { !BUILT_IN_TARGETS.contains(it) }
        _customTargets.value = mergedTargets
        saveCustomTargetsToPrefs(mergedTargets)

        // Merge monotonic lifetime counts via per-dhikr max (never double counts or reduces)
        if (lifetimeCounts.isNotEmpty() || lifetimeLabels.isNotEmpty()) {
            mergeLifetimeDhikrFromRemote(lifetimeCounts, lifetimeLabels)
        }

        // Apply counts and targets
        val editor = prefs?.edit()
        for ((k, v) in activeCounts) {
            editor?.putInt("dhikr_count_$k", v)
        }
        for ((k, v) in activeTargets) {
            editor?.putInt("dhikr_target_$k", v)
        }
        editor?.putLong("tasbeeh_updated_at", timestamp)
        editor?.apply()
    }

    fun applyPreferencesFromRemote(map: Map<String, Any?>, timestamp: Long) {
        val editor = prefs?.edit()

        (map["calcMethod"] as? String)?.let { name ->
            try {
                val method = CalcMethod.valueOf(name)
                _calcMethod.value = method
                editor?.putString("calc_method", name)
                islamicDateRepository.updateCalcMethod(method)
            } catch (_: Exception) {}
        }

        (map["madhab"] as? String)?.let { name ->
            try {
                val m = Madhab.valueOf(name)
                _madhab.value = m
                editor?.putString("madhab", name)
            } catch (_: Exception) {}
        }

        (map["appearanceMode"] as? String)?.let { name ->
            try {
                val mode = AppearanceMode.valueOf(name)
                _appearanceMode.value = mode
                editor?.putString("appearance_mode", name)
            } catch (_: Exception) {}
        }

        (map["timeFormat"] as? String)?.let { name ->
            try {
                val fmt = TimeFormat.valueOf(name)
                _timeFormat.value = fmt
                editor?.putString("time_format", name)
            } catch (_: Exception) {}
        }

        (map["hijriDateMethod"] as? String)?.let { name ->
            try {
                val hMethod = com.example.data.model.HijriDateMethod.valueOf(name)
                _hijriDateMethod.value = hMethod
                editor?.putString("hijri_date_method", name)
                islamicDateRepository.updateHijriMethod(hMethod)
            } catch (_: Exception) {}
        }

        (map["customHijriOffset"] as? Number)?.let { offset ->
            _customHijriOffset.value = offset.toInt()
            editor?.putInt("custom_hijri_offset", offset.toInt())
            islamicDateRepository.updateCustomOffset(offset.toInt())
        }

        (map["tasbeehSound"] as? String)?.let { soundId ->
            com.example.data.model.TasbeehSound.values().find { it.id == soundId }?.let { sound ->
                _tasbeehSound.value = sound
                editor?.putString("tasbeeh_sound", soundId)
            }
        }

        (map["vibrationEnabled"] as? Boolean)?.let { vib ->
            _vibrationEnabled.value = vib
            editor?.putBoolean("vibration_enabled", vib)
        }

        (map["dhikrVolumeControlsEnabled"] as? Boolean)?.let { volEnabled ->
            _dhikrVolumeControlsEnabled.value = volEnabled
            editor?.putBoolean("dhikr_volume_controls_enabled", volEnabled)
        }

        (map["homeFeatureOrder"] as? String)?.let { orderStr ->
            if (orderStr.isNotBlank()) {
                val order = orderStr.split(",")
                _homeFeaturesPreferences.value = _homeFeaturesPreferences.value.copy(featureOrder = order)
                editor?.putString("home_feature_order", orderStr)
            }
        }

        (map["selectedCity"] as? String)?.let { cityName ->
            if (cityName.isNotBlank()) {
                PREDEFINED_CITIES.find { it.cityName.equals(cityName, ignoreCase = true) }?.let { city ->
                    _selectedCity.value = city
                    _hasSavedLocation.value = true
                    editor?.putString("selected_city_name", city.cityName)
                    islamicDateRepository.updateLocation(city)
                }
            }
        }

        (map["bookmarkedDuaIds"] as? String)?.let { jsonStr ->
            try {
                val arr = org.json.JSONArray(jsonStr)
                val set = mutableSetOf<String>()
                for (i in 0 until arr.length()) set.add(arr.getString(i))
                appContext?.getSharedPreferences("dua_bookmarks_prefs", android.content.Context.MODE_PRIVATE)
                    ?.edit()?.putStringSet("bookmarked_dua_ids", set)?.apply()
            } catch (_: Exception) {}
        }

        // Apply notification settings via SmartPrayerNotificationManager
        appContext?.let { ctx ->
            try {
                val smart = com.example.data.reminder.SmartPrayerNotificationManager(ctx)
                (map["notificationsSmartEnabled"] as? Boolean)?.let { smart.isSmartNotificationsEnabled = it }
                (map["notificationsPrayerTimeEnabled"] as? Boolean)?.let { smart.isPrayerTimeNotificationsEnabled = it }
                (map["notificationsPreReminderMins"] as? Number)?.let { mins ->
                    com.example.data.reminder.PrePrayerReminderOffset.values().find { it.minutes == mins.toInt() }?.let {
                        smart.preReminderOffset = it
                    }
                }
                (map["notificationsContextualEnabled"] as? Boolean)?.let { smart.isContextualRemindersEnabled = it }
                (map["notificationsNaflEnabled"] as? Boolean)?.let { smart.isNaflOpportunitiesEnabled = it }
                (map["notificationsPrayerTogglesJson"] as? String)?.let { jsonStr ->
                    try {
                        val obj = org.json.JSONObject(jsonStr)
                        for (key in listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")) {
                            if (obj.has(key)) {
                                smart.setPrayerEnabled(key, obj.getBoolean(key))
                            }
                        }
                    } catch (_: Exception) {}
                }
            } catch (_: Exception) {}
        }

        (map["adhkarStateJson"] as? String)?.let { jsonStr ->
            try {
                val remote = com.example.data.model.AdhkarPersistedState.fromJsonString(jsonStr)
                val local = _adhkarState.value
                val currentCycleKey = getCurrentAdhkarFajrCycleKey()
                if (remote.updatedAt > local.updatedAt) {
                    val effective = if (remote.cycleKey != currentCycleKey) {
                        remote.copy(
                            cycleKey = currentCycleKey,
                            morning = com.example.data.model.AdhkarSessionProgress(),
                            evening = com.example.data.model.AdhkarSessionProgress()
                        )
                    } else {
                        remote
                    }
                    _adhkarState.value = effective
                    editor?.putString(KEY_ADHKAR_STATE_JSON, effective.toJsonString())
                }
            } catch (_: Exception) {}
        }

        editor?.putLong("preferences_updated_at", timestamp)
        editor?.apply()
    }

    companion object {
        const val MAX_RECENTLY_READ_COUNT = 5
        private const val KEY_ADHKAR_STATE_JSON = "adhkar_state_json"
        private const val KEY_LIFETIME_DHIKR_COUNTS_JSON = "lifetime_dhikr_counts_json"
        private const val KEY_LIFETIME_DHIKR_LABELS_JSON = "lifetime_dhikr_labels_json"
        private const val KEY_LIFETIME_DHIKR_INITIALIZED = "tasbeeh_lifetime_initialized"

        @Volatile
        private var INSTANCE: AppRepository? = null

        fun getInstance(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                val db = AppDatabase.getDatabase(context)
                val instance = AppRepository(db, context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
