package com.example.ui.viewmodel

import com.example.ui.theme.semanticPrimaryAccent
import com.example.ui.theme.semanticSuccess
import com.example.ui.theme.semanticError
import com.example.ui.theme.semanticSurface
import com.example.ui.theme.semanticSurfaceElevated
import com.example.ui.theme.semanticPrimaryText
import com.example.ui.theme.semanticMutedText
import com.example.ui.theme.semanticBorder
import com.example.ui.theme.semanticBackground
import com.example.ui.theme.semanticWarning


import com.example.data.auth.AuthRepository
import com.google.firebase.auth.FirebaseUser
import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import com.example.data.audio.BulkDownloadPhase
import com.example.data.audio.QuranAudioRepository
import com.example.data.audio.SurahDownloadStatus
import com.example.data.util.NetworkUtils
import com.example.data.db.AppDatabase
import com.example.data.db.BookmarkEntity
import com.example.data.db.DhikrHistoryEntity
import com.example.data.db.DuaCategoryEntity
import com.example.data.db.DuaCategoryWithDuas
import com.example.data.db.DuaEntity
import com.example.data.db.PrayerLogEntity
import com.example.data.util.DuaData
import com.example.data.model.AppearanceMode
import com.example.data.model.CalcMethod
import com.example.data.model.CityLocation
import com.example.data.model.DhikrPreset
import com.example.data.model.HijriDate
import com.example.data.model.Madhab
import com.example.data.model.PrayerItem
import com.example.data.model.PrayerName
import com.example.data.model.Surah
import com.example.data.model.TimeFormat
import com.example.data.model.Verse
import com.example.data.repository.AppRepository
import com.example.data.util.HijriCalc
import com.example.data.util.QiblaCalc
import com.example.data.util.QuranData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AppViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    private val db = AppDatabase.getDatabase(application)
    val repository = AppRepository(db, application)
    val authRepository: AuthRepository = repository.authRepository ?: AuthRepository.getInstance(application)

    // Account & Auth State
    val currentUser: StateFlow<FirebaseUser?> = authRepository.currentUser
    val hasSeenAccountPrompt: StateFlow<Boolean> = authRepository.hasSeenAccountPrompt
    val hasSeenFiveLightPrelude: StateFlow<Boolean> = authRepository.hasSeenFiveLightPrelude

    // Firestore Synchronization
    val syncManager: com.example.data.sync.FirestoreSyncManager = com.example.data.sync.FirestoreSyncManager.getInstance(
        application,
        repository,
        authRepository
    )
    val syncState: StateFlow<com.example.data.sync.SyncState> = syncManager.syncState
    val lastSyncedTime: StateFlow<Long?> = syncManager.lastSyncedTime

    // App Updates
    val appUpdateManager: com.example.data.updater.AppUpdateManager = com.example.data.updater.AppUpdateManager.getInstance(application)
    val isAppUpdateAvailable: StateFlow<Boolean> = appUpdateManager.updatePreferences.isUpdateAvailable

    fun setHasSeenAccountPrompt(seen: Boolean = true) {
        authRepository.setHasSeenAccountPrompt(seen)
    }

    fun setHasSeenFiveLightPrelude(seen: Boolean = true) {
        authRepository.setHasSeenFiveLightPrelude(seen)
    }

    val setupCompletedEvent: StateFlow<Int> = authRepository.setupCompletedEvent

    fun isSetupCompleted(uid: String): Boolean {
        return authRepository.isSetupCompleted(uid)
    }

    fun setSetupCompleted(uid: String, completed: Boolean = true) {
        authRepository.setSetupCompleted(uid, completed)
    }

    fun signOut() {
        authRepository.signOut()
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        return authRepository.changePassword(currentPassword, newPassword)
    }

    suspend fun sendEmailVerification(): Result<Unit> {
        return authRepository.sendEmailVerification()
    }

    suspend fun reloadUser(): Result<com.google.firebase.auth.FirebaseUser> {
        return authRepository.reloadUser()
    }

    val lastDriveBackupTime: MutableStateFlow<Long> = MutableStateFlow(
        com.example.data.backup.BackupManager.getLastBackupTime(getApplication())
    )

    suspend fun performDriveBackup(): Result<Long> {
        val result = com.example.data.backup.BackupManager.performBackup(
            getApplication(),
            repository,
            authRepository
        )
        if (result.isSuccess) {
            lastDriveBackupTime.value = result.getOrDefault(0L)
        }
        return result
    }

    suspend fun performDriveRestore(onProgress: ((String) -> Unit)? = null): Result<Unit> {
        return com.example.data.backup.BackupManager.performRestore(
            context = getApplication(),
            repository = repository,
            authRepository = authRepository,
            syncManager = syncManager,
            onProgress = onProgress
        )
    }

    suspend fun checkRemoteBackup(): Result<com.example.data.backup.GoogleDriveService.DriveBackupInfo?> {
        val googleAccount = com.example.data.backup.GoogleDriveService.getAuthorizedAccount(getApplication())
            ?: return Result.success(null)
        return com.example.data.backup.BackupManager.checkExistingBackup(getApplication(), googleAccount)
    }

    suspend fun deleteAccount(passwordForReauth: String? = null, activityContext: android.content.Context? = null): Result<Unit> {
        com.example.data.backup.BackupManager.deleteDriveBackup(getApplication(), authRepository)
        return authRepository.deleteAccount(syncManager, passwordForReauth, activityContext)
    }

    // Initialization State
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    // User Preferences
    val selectedCity: StateFlow<CityLocation> = repository.selectedCity
    val calcMethod: StateFlow<CalcMethod> = repository.calcMethod
    val madhab: StateFlow<Madhab> = repository.madhab
    val appearanceMode: StateFlow<AppearanceMode> = repository.appearanceMode
    val timeFormat: StateFlow<TimeFormat> = repository.timeFormat
    val hijriDateMethod: StateFlow<com.example.data.model.HijriDateMethod> = repository.hijriDateMethod
    val customHijriOffset: StateFlow<Int> = repository.customHijriOffset
    val hasSavedLocation: StateFlow<Boolean> = repository.hasSavedLocation
    val tasbeehSound: StateFlow<com.example.data.model.TasbeehSound> = repository.tasbeehSound
    val vibrationEnabled: StateFlow<Boolean> = repository.vibrationEnabled
    val dhikrVolumeControlsEnabled: StateFlow<Boolean> = repository.dhikrVolumeControlsEnabled
    val naflPreferences: StateFlow<com.example.data.model.NaflPreferences> = repository.naflPreferences
    val homeFeaturesPreferences: StateFlow<com.example.data.model.HomeFeaturesPreferences> = repository.homeFeaturesPreferences
    val lastReadPosition: StateFlow<com.example.data.model.QuranLastRead?> = repository.lastReadPosition
    val recentlyReadList: StateFlow<List<com.example.data.model.QuranLastRead>> = repository.recentlyReadList

    val islamicDateRepository: com.example.data.repository.IslamicDateRepository = repository.islamicDateRepository
    val islamicDateState: StateFlow<com.example.data.model.IslamicDateState> = islamicDateRepository.islamicDateState

    // Hijri Calendar (single source of truth mapped from IslamicDateRepository)
    val hijriDate: StateFlow<HijriDate> = islamicDateState
        .map { it.hijriDate }
        .stateIn(viewModelScope, SharingStarted.Eagerly, islamicDateRepository.getCurrentHijriDate())

    // Prayer Mode State
    private val _showPrayerMode = MutableStateFlow<PrayerItem?>(null)
    val showPrayerMode: StateFlow<PrayerItem?> = _showPrayerMode.asStateFlow()

    fun openPrayerMode(prayer: PrayerItem) { _showPrayerMode.value = prayer }
    fun closePrayerMode() { _showPrayerMode.value = null }

    // Date & Prayer Day (calendar date changes at midnight; prayer day changes at Fajr)
    private val _currentDateString = MutableStateFlow(repository.getTodayDateString())
    val currentDateString: StateFlow<String> = _currentDateString.asStateFlow()

    private val _prayerDayDateString = MutableStateFlow(repository.getPrayerDayDateString())
    val prayerDayDateString: StateFlow<String> = _prayerDayDateString.asStateFlow()

    private val _prayerDayTimes = MutableStateFlow(repository.getPrayerDayPrayerTimes())
    val prayerDayTimes: StateFlow<List<PrayerItem>> = _prayerDayTimes.asStateFlow()

    // Weekly Dates & Logs (anchored to the current prayer day's Monday-Sunday week)
    private fun calculateWeekDatesFor(dateString: String): List<String> {
        val anchorDate = try {
            java.time.LocalDate.parse(dateString)
        } catch (_: Exception) {
            java.time.LocalDate.now()
        }
        val daysFromMonday = anchorDate.dayOfWeek.value - java.time.DayOfWeek.MONDAY.value
        val monday = anchorDate.minusDays(daysFromMonday.toLong())
        return (0L..6L).map { monday.plusDays(it).toString() }
    }

    val currentWeekDates: List<String>
        get() = calculateWeekDatesFor(_prayerDayDateString.value)

    @OptIn(ExperimentalCoroutinesApi::class)
    val weeklyPrayerLogs: StateFlow<Map<String, PrayerLogEntity>> = _prayerDayDateString
        .map { calculateWeekDatesFor(it) }
        .distinctUntilChanged()
        .flatMapLatest { dates -> repository.getPrayerLogsForDates(dates) }
        .map { list -> list.associateBy { it.date } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allPrayerLogs: StateFlow<List<PrayerLogEntity>> = repository.getAllPrayerLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _qadaCounts = MutableStateFlow<Map<PrayerName, Int>>(emptyMap())
    val qadaCounts: StateFlow<Map<PrayerName, Int>> = _qadaCounts

    private val _qadaEverAdded = MutableStateFlow<Map<PrayerName, Boolean>>(emptyMap())
    val qadaEverAdded: StateFlow<Map<PrayerName, Boolean>> = _qadaEverAdded

    private val _dailyQuranGoal = MutableStateFlow(0)
    val dailyQuranGoal: StateFlow<Int> = _dailyQuranGoal
    
    fun refreshQadaCounts() {
        val countMap = mutableMapOf<PrayerName, Int>()
        val everMap = mutableMapOf<PrayerName, Boolean>()
        listOf(PrayerName.FAJR, PrayerName.DHUHR, PrayerName.ASR, PrayerName.MAGHRIB, PrayerName.ISHA).forEach {
            val count = repository.getQadaCount(it)
            countMap[it] = count
            val hadEver = repository.hasEverHadQada(it) || count > 0
            everMap[it] = hadEver
        }
        _qadaCounts.value = countMap
        _qadaEverAdded.value = everMap
    }
    
    fun updateQadaCount(prayerName: PrayerName, count: Int) {
        repository.setQadaCount(prayerName, count)
        refreshQadaCounts()
    }
    
    fun setDailyQuranGoal(pages: Int) {
        repository.setDailyQuranGoal(pages)
        _dailyQuranGoal.value = repository.getDailyQuranGoal()
    }

    // Daily Adhkar state & actions
    val adhkarState: StateFlow<com.example.data.model.AdhkarPersistedState> = repository.adhkarState

    fun ensureAdhkarFajrReset() {
        repository.ensureAdhkarFajrReset()
    }

    fun getNextAdhkarFajrMillis(): Long? = repository.getNextAdhkarFajrMillis()

    fun selectAdhkarSession(session: com.example.data.model.AdhkarSession) {
        repository.selectAdhkarSession(session)
    }

    fun setAdhkarCount(
        session: com.example.data.model.AdhkarSession,
        entryId: String,
        count: Int
    ) {
        repository.setAdhkarCount(session, entryId, count)
    }

    fun setAdhkarIndex(
        session: com.example.data.model.AdhkarSession,
        index: Int
    ) {
        repository.setAdhkarIndex(session, index)
    }

    fun updateAdhkarReaderPrefs(prefs: com.example.data.model.AdhkarReaderPrefs) {
        repository.updateAdhkarReaderPrefs(prefs)
    }


    // Nafl & Right Now
    private val _naflPrayerItems = MutableStateFlow<List<com.example.data.model.NaflPrayerItem>>(emptyList())
    val naflPrayerItems: StateFlow<List<com.example.data.model.NaflPrayerItem>> = _naflPrayerItems.asStateFlow()

    private val _rightNowItem = MutableStateFlow<com.example.data.model.RightNowItem?>(null)
    val rightNowItem: StateFlow<com.example.data.model.RightNowItem?> = _rightNowItem.asStateFlow()

    // Prayer Times & Countdown
    private val _prayerTimes = MutableStateFlow<List<PrayerItem>>(emptyList())
    val prayerTimes: StateFlow<List<PrayerItem>> = _prayerTimes.asStateFlow()

    private val _nextPrayer = MutableStateFlow<PrayerItem?>(null)
    val nextPrayer: StateFlow<PrayerItem?> = _nextPrayer.asStateFlow()

    private val _countdownFormatted = MutableStateFlow("00:00:00")
    val countdownFormatted: StateFlow<String> = _countdownFormatted.asStateFlow()

    private val _remainingMillis = MutableStateFlow(0L)
    val remainingMillis: StateFlow<Long> = _remainingMillis.asStateFlow()

    // Part 3: App-Wide "Last Light" Maghrib Ambient Overlay State
    private val _maghribOverlayAlpha = MutableStateFlow(0f)
    val maghribOverlayAlpha: StateFlow<Float> = _maghribOverlayAlpha.asStateFlow()

    // Daily Reflection State (updates deterministically whenever local calendar date changes)
    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyReflectionState: StateFlow<com.example.data.model.DailyReflectionItem> = _currentDateString
        .map { dateStr -> repository.getOrGenerateDailyReflection(dateStr) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            repository.getOrGenerateDailyReflection(repository.getTodayDateString())
        )

    // Current prayer day's log (rolls over at Fajr, not at midnight)
    @OptIn(ExperimentalCoroutinesApi::class)
    val todayPrayerLog: StateFlow<PrayerLogEntity?> = _prayerDayDateString
        .flatMapLatest { date -> repository.getPrayerLogForDateFlow(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _minuteTicker = MutableStateFlow(System.currentTimeMillis() / 60000L)

    // Centralized FiveLight Context State
    val contextState: StateFlow<com.example.data.model.FiveLightContextState> = combine(
        prayerTimes,
        timeFormat,
        hijriDate,
        weeklyPrayerLogs,
        rightNowItem,
        _minuteTicker,
        _prayerDayDateString,
        _prayerDayTimes
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val fard = args[0] as List<com.example.data.model.PrayerItem>
        val tf = args[1] as com.example.data.model.TimeFormat
        val hijri = args[2] as com.example.data.model.HijriDate
        @Suppress("UNCHECKED_CAST")
        val weeklyLogs = args[3] as Map<String, com.example.data.db.PrayerLogEntity>
        val rightNow = args[4] as com.example.data.model.RightNowItem?
        val prayerDayDate = args[6] as String
        @Suppress("UNCHECKED_CAST")
        val pDayTimes = args[7] as List<com.example.data.model.PrayerItem>
        com.example.data.util.FiveLightContextEngine.computeContextState(
            fardPrayers = fard,
            is24Hour = tf.is24Hour,
            hijriDate = hijri,
            weeklyLogsMap = weeklyLogs,
            nowMillis = System.currentTimeMillis(),
            rightNowItem = rightNow,
            prayerDayDateString = prayerDayDate,
            prayerDayPrayers = pDayTimes.ifEmpty { fard }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.example.data.model.FiveLightContextState())

    val isFriday: StateFlow<Boolean> = _currentDateString.map { dateStr ->
        try {
            java.time.LocalDate.parse(dateStr).dayOfWeek == java.time.DayOfWeek.FRIDAY
        } catch (_: Exception) {
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), run {
        try {
            java.time.LocalDate.now().dayOfWeek == java.time.DayOfWeek.FRIDAY
        } catch (_: Exception) {
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
        }
    })

    val isPrayerDayFriday: StateFlow<Boolean> = _prayerDayDateString.map { dateStr ->
        try {
            java.time.LocalDate.parse(dateStr).dayOfWeek == java.time.DayOfWeek.FRIDAY
        } catch (_: Exception) {
            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) == java.util.Calendar.FRIDAY
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), run {
        try {
            java.time.LocalDate.parse(repository.getPrayerDayDateString()).dayOfWeek == java.time.DayOfWeek.FRIDAY
        } catch (_: Exception) {
            false
        }
    })

    val prayerJourneyNodes: StateFlow<List<com.example.data.model.PrayerJourneyNode>> = combine(
        prayerTimes,
        naflPrayerItems,
        allPrayerLogs,
        timeFormat,
        _currentDateString,
        isFriday,
        _minuteTicker
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val fard = args[0] as List<com.example.data.model.PrayerItem>
        @Suppress("UNCHECKED_CAST")
        val nafl = args[1] as List<com.example.data.model.NaflPrayerItem>
        @Suppress("UNCHECKED_CAST")
        val allLogs = args[2] as List<com.example.data.db.PrayerLogEntity>
        val tf = args[3] as com.example.data.model.TimeFormat
        val todayStr = args[4] as String
        val friday = args[5] as Boolean

        val yesterdayStr = try {
            java.time.LocalDate.parse(todayStr).minusDays(1).toString()
        } catch (_: Exception) {
            java.time.LocalDate.now().minusDays(1).toString()
        }
        val calendarTodayLog = allLogs.find { it.date == todayStr }
        val prevNightLog = allLogs.find { it.date == yesterdayStr }

        com.example.data.util.FiveLightContextEngine.computePrayerJourney(
            fardPrayers = fard,
            naflPrayers = nafl,
            todayPrayerLog = calendarTodayLog,
            is24Hour = tf.is24Hour,
            nowMillis = System.currentTimeMillis(),
            previousNightLog = prevNightLog,
            todayDateString = todayStr,
            yesterdayDateString = yesterdayStr,
            isFriday = friday
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Qibla & Sensors
    private val _qiblaAngle = MutableStateFlow(0f)
    val qiblaAngle: StateFlow<Float> = _qiblaAngle.asStateFlow()

    private val _compassHeading = MutableStateFlow(0f)
    val compassHeading: StateFlow<Float> = _compassHeading.asStateFlow()

    private val _isSensorAvailable = MutableStateFlow(true)
    val isSensorAvailable: StateFlow<Boolean> = _isSensorAvailable.asStateFlow()

    private val _isAccuracyLow = MutableStateFlow(false)
    val isAccuracyLow: StateFlow<Boolean> = _isAccuracyLow.asStateFlow()

    private var sensorManager: SensorManager? = null
    private var rotationVectorSensor: Sensor? = null
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false

    // Quran State
    private val _surahSearchQuery = MutableStateFlow("")
    val surahSearchQuery: StateFlow<String> = _surahSearchQuery.asStateFlow()

    private val _selectedSurah = MutableStateFlow<Surah?>(QuranData.SURAHS_DIRECTORY[0])
    val selectedSurah: StateFlow<Surah?> = _selectedSurah.asStateFlow()

    private val _surahVerses = MutableStateFlow<List<Verse>>(emptyList())
    val surahVerses: StateFlow<List<Verse>> = _surahVerses.asStateFlow()

    private val _fontSizeSp = MutableStateFlow(24f)
    val fontSizeSp: StateFlow<Float> = _fontSizeSp.asStateFlow()

    private val _showEnglishTranslation = MutableStateFlow(true)
    val showEnglishTranslation: StateFlow<Boolean> = _showEnglishTranslation.asStateFlow()

    private val _quranTranslation = MutableStateFlow(repository.getQuranTranslation())
    val quranTranslation: StateFlow<com.example.data.model.QuranTranslation> = _quranTranslation.asStateFlow()

    private val _isNightReadingMode = MutableStateFlow(false)
    val isNightReadingMode: StateFlow<Boolean> = _isNightReadingMode.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Audio Playback State
    private var mediaPlayer: MediaPlayer? = null
    @Volatile private var userWantsPlayback: Boolean = false
    private var activePlaybackJob: kotlinx.coroutines.Job? = null
    private var activePlaybackSessionId: Long = 0L
    private val _playingSurahNumber = MutableStateFlow<Int?>(null)
    val playingSurahNumber: StateFlow<Int?> = _playingSurahNumber.asStateFlow()

    private val _playingVerseNumber = MutableStateFlow<Int?>(null)
    val playingVerseNumber: StateFlow<Int?> = _playingVerseNumber.asStateFlow()

    private val _playingVerse = MutableStateFlow<Verse?>(null)
    val playingVerse: StateFlow<Verse?> = _playingVerse.asStateFlow()

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    private val _isLoadingAudio = MutableStateFlow(false)
    val isLoadingAudio: StateFlow<Boolean> = _isLoadingAudio.asStateFlow()

    private val _audioProgress = MutableStateFlow(0f)
    val audioProgress: StateFlow<Float> = _audioProgress.asStateFlow()

    private val _audioPositionMs = MutableStateFlow(0L)
    val audioPositionMs: StateFlow<Long> = _audioPositionMs.asStateFlow()

    private val _audioDurationMs = MutableStateFlow(0L)
    val audioDurationMs: StateFlow<Long> = _audioDurationMs.asStateFlow()

    private val _surahPlaybackProgress = MutableStateFlow<Map<Int, Float>>(repository.getSurahPlaybackProgressMap())
    val surahPlaybackProgress: StateFlow<Map<Int, Float>> = _surahPlaybackProgress.asStateFlow()

    // Quran Audio Download States
    private val downloadPrefs = application.getSharedPreferences("quran_download_state", Context.MODE_PRIVATE)
    private val _surahDownloadStates = MutableStateFlow<Map<Int, SurahDownloadStatus>>(emptyMap())
    val surahDownloadStates: StateFlow<Map<Int, SurahDownloadStatus>> = _surahDownloadStates.asStateFlow()

    // Ephemeral one-shot completion tick IDs (kept for ~2s after live completion, never persisted).
    private val _completedTickSurahs = MutableStateFlow<Set<Int>>(emptySet())
    val completedTickSurahs: StateFlow<Set<Int>> = _completedTickSurahs.asStateFlow()

    private val _isBulkDownloadingQuran = MutableStateFlow(false)
    val isBulkDownloadingQuran: StateFlow<Boolean> = _isBulkDownloadingQuran.asStateFlow()

    private val _bulkDownloadPhase = MutableStateFlow(BulkDownloadPhase.IDLE)
    val bulkDownloadPhase: StateFlow<BulkDownloadPhase> = _bulkDownloadPhase.asStateFlow()

    private val _bulkDownloadedCount = MutableStateFlow(0)
    val bulkDownloadedCount: StateFlow<Int> = _bulkDownloadedCount.asStateFlow()

    private val _bulkDownloadProgress = MutableStateFlow(0f)
    val bulkDownloadProgress: StateFlow<Float> = _bulkDownloadProgress.asStateFlow()

    private val _bulkDownloadStatusText = MutableStateFlow("")
    val bulkDownloadStatusText: StateFlow<String> = _bulkDownloadStatusText.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    private var bulkDownloadJob: Job? = null
    private var activeBulkSurahNumber: Int? = null
    private val singleDownloadJobs = mutableMapOf<Int, Job>()
    private val completionTickJobs = mutableMapOf<Int, Job>()

    private fun updateSurahProgress(surahNumber: Int, progress: Float) {
        val clamped = progress.coerceIn(0f, 1f)
        _surahPlaybackProgress.value = _surahPlaybackProgress.value + (surahNumber to clamped)
        repository.setSurahPlaybackProgress(surahNumber, clamped)
    }

    private fun computeCurrentSurahProgress(surahNumber: Int, verseNumber: Int, intraVerseProgress: Float): Float {
        val totalVerses = QuranData.SURAHS_DIRECTORY.find { it.number == surahNumber }?.versesCount ?: 1
        return ((verseNumber - 1 + intraVerseProgress.coerceIn(0f, 1f)) / totalVerses.toFloat()).coerceIn(0f, 1f)
    }

    private var progressJob: Job? = null
    private var lastPreviousTapTime: Long = 0L

    // Scroll Position Memory per surah
    private val scrollPrefs = application.getSharedPreferences("quran_scroll_memory", Context.MODE_PRIVATE)

    private fun loadAllSurahScrollPositions(): Map<Int, Int> {
        val result = mutableMapOf<Int, Int>()
        val all = scrollPrefs.all
        for ((key, value) in all) {
            if (key.startsWith("surah_") && value is Int) {
                val sNum = key.removePrefix("surah_").toIntOrNull()
                if (sNum != null) {
                    result[sNum] = value
                }
            }
        }
        lastReadPosition.value?.let { lr ->
            if (!result.containsKey(lr.surahNumber)) {
                result[lr.surahNumber] = lr.verseIndex
            }
        }
        return result
    }

    private val _surahScrollPositions = MutableStateFlow<Map<Int, Int>>(loadAllSurahScrollPositions())
    val surahScrollPositions: StateFlow<Map<Int, Int>> = _surahScrollPositions.asStateFlow()

    fun saveSurahScrollPosition(
        surahNumber: Int,
        verseIndex: Int,
        updateLastRead: Boolean = true,
        resolvedVerseNumber: Int? = null
    ) {
        if (surahNumber > 0 && verseIndex >= 0) {
            scrollPrefs.edit().putInt("surah_$surahNumber", verseIndex).apply()
            _surahScrollPositions.value = _surahScrollPositions.value + (surahNumber to verseIndex)
            if (updateLastRead) {
                val surah = QuranData.SURAHS_DIRECTORY.find { it.number == surahNumber }
                if (surah != null) {
                    val verseNum = (resolvedVerseNumber ?: (verseIndex + 1)).coerceIn(1, surah.versesCount)
                    repository.saveLastReadPosition(
                        surahNumber = surahNumber,
                        surahNameEn = surah.nameEnglish,
                        surahNameAr = surah.nameArabic,
                        verseNumber = verseNum,
                        verseIndex = verseIndex
                    )
                }
            }
        }
    }

    fun recordRecentlyAccessed(surahNumber: Int, verseNumber: Int) {
        repository.recordRecentlyAccessed(
            surahNumber = surahNumber,
            verseNumber = verseNumber
        )
    }

    fun getSurahScrollPosition(surahNumber: Int): Int {
        return _surahScrollPositions.value[surahNumber] ?: scrollPrefs.getInt("surah_$surahNumber", 0)
    }

    fun toggleBookmarkForSurah(surah: Surah, isCurrentlyBookmarked: Boolean) {
        viewModelScope.launch {
            if (isCurrentlyBookmarked) {
                val existing = bookmarks.value.filter { it.surahNumber == surah.number }
                existing.forEach { b ->
                    repository.toggleBookmark(
                        surahNumber = b.surahNumber,
                        verseNumber = b.verseNumber,
                        surahNameEn = b.surahNameEnglish,
                        surahNameAr = b.surahNameArabic,
                        textAr = b.verseTextArabic,
                        textEn = b.verseTextTranslation,
                        currentlyBookmarked = true
                    )
                }
            } else {
                val verses = QuranData.getVersesForSurah(getApplication(), surah.number)
                val firstVerse = verses.firstOrNull { it.verseNumber == 1 } ?: verses.firstOrNull()
                if (firstVerse != null) {
                    repository.toggleBookmark(
                        surahNumber = surah.number,
                        verseNumber = firstVerse.verseNumber,
                        surahNameEn = surah.nameEnglish,
                        surahNameAr = surah.nameArabic,
                        textAr = firstVerse.textArabic,
                        textEn = firstVerse.textEnglish,
                        currentlyBookmarked = false
                    )
                }
            }
        }
    }

    fun toggleVerseBookmark(verse: Verse, surah: Surah? = null) {
        viewModelScope.launch {
            val isBookmarked = bookmarks.value.any { it.surahNumber == verse.surahNumber && it.verseNumber == verse.verseNumber }
            val resolvedSurah = surah ?: QuranData.SURAHS_DIRECTORY.find { it.number == verse.surahNumber }
            val nameEn = resolvedSurah?.nameEnglish ?: "Surah ${verse.surahNumber}"
            val nameAr = resolvedSurah?.nameArabic ?: ""
            repository.toggleBookmark(
                surahNumber = verse.surahNumber,
                verseNumber = verse.verseNumber,
                surahNameEn = nameEn,
                surahNameAr = nameAr,
                textAr = verse.textArabic,
                textEn = verse.textEnglish,
                currentlyBookmarked = isBookmarked
            )
        }
    }

    fun playSurah(surah: Surah) {
        selectSurah(surah)
        val firstVerseNum = if (surah.number != 9) 0 else 1
        playVerseByNumber(surah.number, firstVerseNum)
    }

    fun getQuranLensInfo(context: Context, surahNumber: Int, verseNumber: Int): com.example.data.model.QuranLensInfo {
        return QuranData.getQuranLensInfoForVerse(context, surahNumber, verseNumber)
    }

    fun getVerseByKey(verseKey: String): Verse? {
        return QuranData.getVerseByKey(getApplication(), verseKey)
    }

    fun getTranslationByKey(verseKey: String): String? {
        return QuranData.getTranslationByKey(getApplication(), verseKey)
    }

    fun setHomeFeaturesPreference(
        continueReading: Boolean = homeFeaturesPreferences.value.continueReadingEnabled,
        rightNow: Boolean = homeFeaturesPreferences.value.rightNowEnabled,
        tonight: Boolean = homeFeaturesPreferences.value.tonightEnabled,
        nextOpportunity: Boolean = homeFeaturesPreferences.value.nextOpportunityEnabled,
        weeklyOverview: Boolean = homeFeaturesPreferences.value.weeklyOverviewEnabled,
        moments: Boolean = homeFeaturesPreferences.value.momentsEnabled,
        quietMode: Boolean = homeFeaturesPreferences.value.quietModeEnabled,
        prayerJourney: Boolean = homeFeaturesPreferences.value.prayerJourneyEnabled,
        recentlyRead: Boolean = homeFeaturesPreferences.value.recentlyReadEnabled,
        quranLens: Boolean = homeFeaturesPreferences.value.quranLensEnabled,
        nightIsComing: Boolean = homeFeaturesPreferences.value.nightIsComingEnabled,
        reflection: Boolean = homeFeaturesPreferences.value.reflectionEnabled
    ) {
        repository.setHomeFeaturesPreference(
            continueReading = continueReading,
            rightNow = rightNow,
            tonight = tonight,
            nextOpportunity = nextOpportunity,
            weeklyOverview = weeklyOverview,
            moments = moments,
            quietMode = quietMode,
            prayerJourney = prayerJourney,
            recentlyRead = recentlyRead,
            quranLens = quranLens,
            nightIsComing = nightIsComing,
            reflection = reflection
        )
    }

    fun setHomeFeatureOrder(order: List<String>) {
        repository.setHomeFeatureOrder(order)
    }

    fun resetHomeFeatureOrder() {
        repository.resetHomeFeatureOrder()
    }

    // Tasbeeh State
    val customDhikrs: StateFlow<List<DhikrPreset>> = repository.customDhikrs
    val allDhikrs: StateFlow<List<DhikrPreset>> = repository.allDhikrs

    val customTargets: StateFlow<List<Int>> = repository.customTargets
    val allTargets: StateFlow<List<Int>> = kotlinx.coroutines.flow.combine(
        MutableStateFlow(repository.BUILT_IN_TARGETS),
        customTargets
    ) { builtIn, custom ->
        val result = builtIn.toMutableList()
        custom.forEach { c ->
            if (!result.contains(c)) {
                result.add(c)
            }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.Eagerly, repository.BUILT_IN_TARGETS)

    private val _selectedDhikr = MutableStateFlow(repository.DHIKR_PRESETS[0])
    val selectedDhikr: StateFlow<DhikrPreset> = _selectedDhikr.asStateFlow()

    private val _dhikrCount = MutableStateFlow(repository.getSavedDhikrCount(repository.DHIKR_PRESETS[0].id))
    val dhikrCount: StateFlow<Int> = _dhikrCount.asStateFlow()

    private val _dhikrTarget = MutableStateFlow(repository.getSavedDhikrTarget(repository.DHIKR_PRESETS[0].id, repository.DHIKR_PRESETS[0].defaultTarget))
    val dhikrTarget: StateFlow<Int> = _dhikrTarget.asStateFlow()

    val dhikrHistory: StateFlow<List<DhikrHistoryEntity>> = repository.dhikrHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lifetimeDhikrCounts: StateFlow<Map<String, Long>> = repository.lifetimeDhikrCounts
    val lifetimeDhikrLabels: StateFlow<Map<String, String>> = repository.lifetimeDhikrLabels

    // Dua Library (One-to-Many Categories and Duas collections via Room DAO)
    val duaCategoriesWithDuas: StateFlow<List<DuaCategoryWithDuas>> = repository.allCategoriesWithDuas
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDuasFromDb: StateFlow<List<DuaEntity>> = repository.allDuasFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getDuasForCategory(categoryTitleOrId: String): Flow<List<DuaEntity>> {
        return repository.getDuasForCategory(categoryTitleOrId)
    }

    fun getCategoryWithDuas(categoryTitleOrId: String): Flow<DuaCategoryWithDuas?> {
        return repository.getCategoryWithDuas(categoryTitleOrId)
    }

    private var tickerJob: Job? = null

    init {
        refreshPrayerTimes()
        startCountdownTicker()
        initSensors()
        refreshQadaCounts()
        _dailyQuranGoal.value = repository.getDailyQuranGoal()

        val autoBackupFreq = com.example.data.backup.BackupManager.getAutoBackupFrequency(getApplication())
        if (autoBackupFreq != com.example.data.backup.BackupManager.AutoBackupFrequency.OFF) {
            com.example.data.backup.GoogleDriveBackupWorker.schedule(getApplication(), autoBackupFreq)
        }

        // Schedule periodic and startup background update checks
        com.example.data.updater.UpdateCheckWorker.enqueuePeriodic(getApplication())
        com.example.data.updater.UpdateCheckWorker.enqueueOneTime(getApplication(), force = false)

        viewModelScope.launch(Dispatchers.IO) {
            try {
                QuranData.preload(getApplication())
                loadSurahVerses(QuranData.SURAHS_DIRECTORY[0])
                refreshDownloadStates()

                val catEntities = DuaData.CATEGORIES.mapIndexed { index, cat ->
                    DuaCategoryEntity(
                        id = cat.title,
                        title = cat.title,
                        description = cat.description,
                        iconName = "",
                        displayOrder = index
                    )
                }
                val duaEntities = DuaData.ALL_DUAS.mapIndexed { index, dua ->
                    DuaEntity(
                        id = dua.id.ifEmpty { "dua_$index" },
                        categoryId = dua.category,
                        categoryTitle = dua.category,
                        title = dua.title,
                        arabic = dua.arabic,
                        transliteration = dua.transliteration,
                        translation = dua.translation,
                        reference = dua.reference,
                        displayOrder = index
                    )
                }
                repository.ensureDuaDataPopulated(catEntities, duaEntities)
                repository.initializeLifetimeDhikrCountsIfNeeded()
            } finally {
                _isInitialized.value = true
            }
        }
    }


    fun setCity(city: CityLocation) {
        repository.setCity(city)
        refreshPrayerTimes()
    }

    fun autoConfigureFromLocation(city: CityLocation) {
        repository.autoConfigureFromLocation(city)
        refreshPrayerTimes()
    }

    fun setCalcMethod(method: CalcMethod) {
        repository.setCalcMethod(method)
        refreshPrayerTimes()
    }

    fun setMadhab(m: Madhab) {
        repository.setMadhab(m)
        refreshPrayerTimes()
    }

    fun setAppearanceMode(mode: AppearanceMode) {
        repository.setAppearanceMode(mode)
    }

    fun setTimeFormat(format: TimeFormat) {
        repository.setTimeFormat(format)
        refreshPrayerTimes()
    }

    fun setTasbeehSound(sound: com.example.data.model.TasbeehSound) {
        repository.setTasbeehSound(sound)
    }

    fun setNaflPreference(
        tahajjud: Boolean = naflPreferences.value.tahajjudEnabled,
        ishraq: Boolean = naflPreferences.value.ishraqEnabled,
        duha: Boolean = naflPreferences.value.duhaEnabled,
        awwabin: Boolean = naflPreferences.value.awwabinEnabled
    ) {
        repository.setNaflPreference(tahajjud, ishraq, duha, awwabin)
        refreshPrayerTimes()
    }

    fun setNaflOrder(order: List<String>) {
        repository.setNaflOrder(order)
        refreshPrayerTimes()
    }

    fun resetNaflOrder() {
        repository.resetNaflOrder()
        refreshPrayerTimes()
    }

    fun refreshPrayerTimes() {
        val times = repository.getTodayPrayerTimes()
        _prayerTimes.value = times
        val prayerDay = repository.getPrayerDayDateString()
        _prayerDayDateString.value = prayerDay
        _prayerDayTimes.value = repository.getPrayerTimesForDate(prayerDay)

        val next = times.find { it.isNext } ?: times.find { it.name == PrayerName.FAJR }?.let {
            it.copy(isNext = true, timeMillis = it.timeMillis + (24 * 3600 * 1000L))
        }
        _nextPrayer.value = next
        if (next != null) {
            _remainingMillis.value = (next.timeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        }

        refreshHijriDate()

        // Calculate Qibla angle for current city
        val city = selectedCity.value
        _qiblaAngle.value = QiblaCalc.calculateQiblaDirection(city.latitude, city.longitude)

        // Calculate Nafl prayer times & Right Now item
        val is24H = timeFormat.value.is24Hour
        _naflPrayerItems.value = com.example.data.util.NaflCalc.calculateNaflTimes(
            fardPrayers = times,
            preferences = repository.naflPreferences.value,
            is24Hour = is24H
        )
        _rightNowItem.value = com.example.data.util.NaflCalc.calculateRightNowItem(
            fardPrayers = times,
            is24Hour = is24H
        )

        // Reschedule reminders for updated prayer calculation
        try {
            val smartManager = com.example.data.reminder.SmartPrayerNotificationManager(getApplication())
            smartManager.scheduleSmartNotifications(times, _naflPrayerItems.value, repository.getTodayDateString())
        } catch (e: Exception) {
            // Ignore if context/alarm exception
        }
    }

    fun setHijriDateMethod(method: com.example.data.model.HijriDateMethod) {
        repository.setHijriDateMethod(method)
    }

    fun setCustomHijriOffset(offset: Int) {
        repository.setCustomHijriOffset(offset)
    }

    fun getMaghribMillisForDate(localDate: java.time.LocalDate): Long? =
        islamicDateRepository.getMaghribMillisForDate(localDate)

    fun onAppResume() {
        refreshPrayerTimes()
        repository.ensureAdhkarFajrReset()
        islamicDateRepository.onAppResume()
        appUpdateManager.onAppResumed()
        com.example.data.updater.UpdateCheckWorker.enqueueOneTime(getApplication(), force = false)
    }

    fun refreshHijriDate() {
        islamicDateRepository.refresh()
    }

    fun getCurrentGregorianDate() = islamicDateRepository.getCurrentGregorianDate()
    fun getCurrentHijriDate() = islamicDateRepository.getCurrentHijriDate()
    fun getCurrentSunset() = islamicDateRepository.getCurrentSunset()
    fun isAfterMaghrib() = islamicDateRepository.isAfterMaghrib()
    fun getCurrentIslamicDateState() = islamicDateRepository.getCurrentIslamicDateState()

    private var lastTickMillis = System.currentTimeMillis()

    private fun startCountdownTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val currentMinute = now / 60000L
                if (currentMinute != _minuteTicker.value) {
                    _minuteTicker.value = currentMinute
                }
                // Check if calendar date (midnight) or prayer day (Fajr) changed
                val todayDate = repository.getTodayDateString()
                val prayerDayDate = repository.getPrayerDayDateString(now)
                if (todayDate != _currentDateString.value || prayerDayDate != _prayerDayDateString.value) {
                    _currentDateString.value = todayDate
                    _prayerDayDateString.value = prayerDayDate
                    refreshPrayerTimes()
                } else {
                    // Check if any prayer time boundary was crossed since last tick
                    val times = _prayerTimes.value
                    val crossedBoundary = times.any { p ->
                        p.timeMillis in (lastTickMillis + 1)..now
                    }
                    if (crossedBoundary) {
                        refreshPrayerTimes()
                    }
                }
                lastTickMillis = now

                var next = _nextPrayer.value
                if (next != null) {
                    var diffMillis = next.timeMillis - now
                    if (diffMillis < 0) {
                        refreshPrayerTimes()
                        next = _nextPrayer.value
                        diffMillis = if (next != null) {
                            (next.timeMillis - System.currentTimeMillis()).coerceAtLeast(0)
                        } else 0
                    }

                    val safeDiffMillis = diffMillis.coerceAtLeast(0L)
                    _remainingMillis.value = safeDiffMillis

                    val totalSeconds = safeDiffMillis / 1000
                    val hours = totalSeconds / 3600
                    val minutes = (totalSeconds % 3600) / 60
                    val seconds = totalSeconds % 60
                    _countdownFormatted.value = String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
                }

                // Continuously update Right Now item (Nafl status) so real-time window calculations stay precise
                val times = _prayerTimes.value
                if (times.isNotEmpty()) {
                    _rightNowItem.value = com.example.data.util.NaflCalc.calculateRightNowItem(times, timeFormat.value.is24Hour)
                }

                delay(1000)
            }
        }
    }

    fun togglePrayerCompleted(prayerName: PrayerName) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val prayerDayStr = repository.getPrayerDayDateString(now)
            val prayerDayList = if (prayerDayStr == _prayerDayDateString.value && _prayerDayTimes.value.isNotEmpty()) {
                _prayerDayTimes.value
            } else {
                repository.getPrayerTimesForDate(prayerDayStr, now)
            }
            val prayer = prayerDayList.find { it.name == prayerName }
            if (prayer != null && now < prayer.timeMillis) {
                // Do not allow toggling upcoming prayer as completed
                return@launch
            }
            repository.togglePrayerCompleted(prayerName, todayPrayerLog.value, prayerDayStr, now)
        }
    }

    fun setPrayerStatus(
        prayerName: PrayerName,
        dateString: String = repository.getPrayerDayDateString(),
        status: com.example.data.model.PrayerStatus
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val prayerDayStr = repository.getPrayerDayDateString(now)
            if (status == com.example.data.model.PrayerStatus.PRAYED) {
                if (dateString > prayerDayStr) {
                    return@launch
                }
                if (dateString == prayerDayStr) {
                    val prayerDayList = if (prayerDayStr == _prayerDayDateString.value && _prayerDayTimes.value.isNotEmpty()) {
                        _prayerDayTimes.value
                    } else {
                        repository.getPrayerTimesForDate(prayerDayStr, now)
                    }
                    val prayer = prayerDayList.find { it.name == prayerName }
                    if (prayer != null && now < prayer.timeMillis) {
                        // Do not allow setting upcoming prayer as completed
                        return@launch
                    }
                }
            }
            repository.setPrayerStatus(prayerName, dateString, status, now)
            refreshQadaCounts()
        }
    }

    fun makeUpQadaPrayer(prayerName: PrayerName) {
        viewModelScope.launch {
            repository.makeUpQadaPrayer(prayerName)
            refreshQadaCounts()
        }
    }

    fun savePrayerNote(
        prayerName: PrayerName,
        dateString: String = repository.getPrayerDayDateString(),
        note: String?
    ) {
        viewModelScope.launch {
            repository.savePrayerNote(prayerName, dateString, note)
        }
    }

    fun addPrayerToQada(
        prayerName: PrayerName,
        dateString: String = repository.getPrayerDayDateString()
    ) {
        viewModelScope.launch {
            val currentCount = repository.getQadaCount(prayerName)
            updateQadaCount(prayerName, currentCount + 1)
            repository.setPrayerQadaAdded(prayerName, dateString, true)
        }
    }

    // Compass Sensor Management
    private fun initSensors() {
        try {
            sensorManager = getApplication<Application>().getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            rotationVectorSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
            magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

            val hasSensors = rotationVectorSensor != null || (accelerometer != null && magnetometer != null)
            _isSensorAvailable.value = hasSensors
        } catch (_: Exception) {
            _isSensorAvailable.value = false
        }
    }

    private var smoothedHeading = -1f

    fun startCompassListening() {
        smoothedHeading = -1f
        if (_isSensorAvailable.value) {
            if (rotationVectorSensor != null) {
                sensorManager?.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_GAME)
            } else {
                sensorManager?.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                sensorManager?.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    fun stopCompassListening() {
        sensorManager?.unregisterListener(this)
    }

    private fun updateHeading(rawAzimuthDeg: Float) {
        if (smoothedHeading < 0f) {
            smoothedHeading = rawAzimuthDeg
            _compassHeading.value = smoothedHeading
            return
        }

        // Shortest angular difference between raw azimuth and current smoothed heading:
        val shortestDiff = ((rawAzimuthDeg - smoothedHeading + 540f) % 360f) - 180f
        val absDiff = kotlin.math.abs(shortestDiff)

        // Dynamic low-latency filter: instant reaction during motion, calm stability on rest
        val alpha = when {
            absDiff > 12f -> 0.85f  // Large fast turn -> immediate follow-through
            absDiff > 4f  -> 0.65f  // Moderate rotation -> responsive tracking
            absDiff > 1f  -> 0.40f  // Smooth gentle turn
            absDiff > 0.2f -> 0.22f // Micro alignment
            else -> 0f              // Sub-0.2 degree hardware noise threshold
        }

        if (alpha > 0f) {
            smoothedHeading = (smoothedHeading + alpha * shortestDiff + 360f) % 360f
            _compassHeading.value = smoothedHeading
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
            val r = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(r, event.values)
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            var rawAzimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            if (rawAzimuthDeg < 0) rawAzimuthDeg += 360f
            updateHeading(rawAzimuthDeg)
            return
        }

        if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, event.values.size)
            hasGravity = true
        } else if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, event.values.size)
            hasGeomagnetic = true
        }

        if (hasGravity && hasGeomagnetic) {
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)
                var rawAzimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                if (rawAzimuthDeg < 0) rawAzimuthDeg += 360f
                updateHeading(rawAzimuthDeg)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_ROTATION_VECTOR || sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            _isAccuracyLow.value = (accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW || accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE)
        }
    }

    // Quran Methods
    fun setSurahSearchQuery(query: String) {
        _surahSearchQuery.value = query
    }

    fun selectSurah(surah: Surah) {
        if (_selectedSurah.value?.number != surah.number) {
            _surahVerses.value = emptyList()
        }
        _selectedSurah.value = surah
        loadSurahVerses(surah)
    }

    private fun loadSurahVerses(surah: Surah) {
        viewModelScope.launch(Dispatchers.IO) {
            val verses = QuranData.getVersesForSurah(getApplication(), surah.number)
            withContext(Dispatchers.Main) {
                _surahVerses.value = verses
            }
        }
    }

    fun setFontSize(sp: Float) {
        _fontSizeSp.value = sp
    }

    fun toggleEnglishTranslation() {
        _showEnglishTranslation.value = !_showEnglishTranslation.value
    }

    fun setQuranTranslation(translation: com.example.data.model.QuranTranslation) {
        _quranTranslation.value = translation
        repository.setQuranTranslation(translation)
    }

    fun toggleNightReadingMode() {
        _isNightReadingMode.value = !_isNightReadingMode.value
    }

    fun toggleBookmarkVerse(verse: Verse, isBookmarked: Boolean) {
        val surah = selectedSurah.value ?: return
        viewModelScope.launch {
            repository.toggleBookmark(
                surahNumber = verse.surahNumber,
                verseNumber = verse.verseNumber,
                surahNameEn = surah.nameEnglish,
                surahNameAr = surah.nameArabic,
                textAr = verse.textArabic,
                textEn = verse.textEnglish,
                currentlyBookmarked = isBookmarked
            )
        }
    }

    // Audio Player & Offline Download Engine
    private fun persistBulkPhase(phase: BulkDownloadPhase) {
        downloadPrefs.edit().putString("bulk_phase", phase.name).apply()
    }

    private fun triggerCompletionTick(surahNumber: Int) {
        completionTickJobs[surahNumber]?.cancel()
        _completedTickSurahs.value = _completedTickSurahs.value + surahNumber
        completionTickJobs[surahNumber] = viewModelScope.launch {
            delay(2000L)
            _completedTickSurahs.value = _completedTickSurahs.value - surahNumber
            completionTickJobs.remove(surahNumber)
        }
    }

    private fun computeCachedStatus(appCtx: Context, surahNumber: Int, totalVerses: Int): SurahDownloadStatus {
        val cachedCount = QuranAudioRepository.getSurahCachedVerseCount(appCtx, surahNumber, totalVerses)
        return when {
            cachedCount == totalVerses && totalVerses > 0 -> {
                val size = QuranAudioRepository.getSurahDownloadedSizeBytes(appCtx, surahNumber)
                SurahDownloadStatus.Downloaded(size)
            }
            cachedCount > 0 -> SurahDownloadStatus.Paused(cachedCount, totalVerses)
            else -> SurahDownloadStatus.NotDownloaded
        }
    }

    fun refreshDownloadStates() {
        viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            val currentMap = _surahDownloadStates.value
            val newMap = mutableMapOf<Int, SurahDownloadStatus>()
            val allSurahs = QuranData.SURAHS_DIRECTORY
            val totalSurahs = allSurahs.size
            var downloadedCount = 0

            allSurahs.forEach { surah ->
                val isActivelyRunning =
                    singleDownloadJobs[surah.number]?.isActive == true ||
                        (bulkDownloadJob?.isActive == true && activeBulkSurahNumber == surah.number)
                val existing = currentMap[surah.number]
                val status = if (isActivelyRunning && existing is SurahDownloadStatus.Downloading) {
                    existing
                } else {
                    computeCachedStatus(appCtx, surah.number, surah.versesCount)
                }
                if (status is SurahDownloadStatus.Downloaded) {
                    downloadedCount++
                }
                newMap[surah.number] = status
            }

            _surahDownloadStates.value = newMap
            _bulkDownloadedCount.value = downloadedCount

            if (bulkDownloadJob?.isActive != true) {
                val savedPhase = downloadPrefs.getString("bulk_phase", null)?.let {
                    runCatching { BulkDownloadPhase.valueOf(it) }.getOrNull()
                } ?: BulkDownloadPhase.IDLE

                when {
                    totalSurahs > 0 && downloadedCount == totalSurahs -> {
                        _bulkDownloadPhase.value = BulkDownloadPhase.ALL_DOWNLOADED
                        _bulkDownloadProgress.value = 1f
                        _bulkDownloadStatusText.value = "All $totalSurahs Surahs downloaded"
                        persistBulkPhase(BulkDownloadPhase.ALL_DOWNLOADED)
                    }
                    // Clear stale "downloading" state left behind when the app stopped mid-download.
                    savedPhase == BulkDownloadPhase.DOWNLOADING || savedPhase == BulkDownloadPhase.PAUSED -> {
                        _isBulkDownloadingQuran.value = false
                        _bulkDownloadPhase.value = BulkDownloadPhase.PAUSED
                        _bulkDownloadProgress.value = (downloadedCount.toFloat() / totalSurahs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        _bulkDownloadStatusText.value = "Paused · $downloadedCount/$totalSurahs downloaded"
                        persistBulkPhase(BulkDownloadPhase.PAUSED)
                    }
                    savedPhase == BulkDownloadPhase.FAILED -> {
                        _isBulkDownloadingQuran.value = false
                        _bulkDownloadPhase.value = BulkDownloadPhase.FAILED
                        _bulkDownloadProgress.value = (downloadedCount.toFloat() / totalSurahs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        _bulkDownloadStatusText.value = "Download failed · $downloadedCount/$totalSurahs downloaded"
                    }
                    else -> {
                        _isBulkDownloadingQuran.value = false
                        _bulkDownloadPhase.value = BulkDownloadPhase.IDLE
                        _bulkDownloadProgress.value = (downloadedCount.toFloat() / totalSurahs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                        _bulkDownloadStatusText.value = if (downloadedCount > 0) {
                            "$downloadedCount/$totalSurahs Surahs downloaded"
                        } else {
                            "Download all $totalSurahs Surahs for 100% offline playback"
                        }
                    }
                }
            }
        }
    }

    fun downloadSurahAudio(surahNumber: Int) {
        val surah = QuranData.SURAHS_DIRECTORY.find { it.number == surahNumber } ?: return
        if (singleDownloadJobs[surahNumber]?.isActive == true) return
        if (bulkDownloadJob?.isActive == true && activeBulkSurahNumber == surahNumber) return

        singleDownloadJobs[surahNumber] = viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            if (!NetworkUtils.isNetworkAvailable(appCtx)) {
                _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.Error("No internet connection."))
                withContext(Dispatchers.Main) {
                    val msg = "Internet connection required to download Surah ${surah.nameEnglish}."
                    _playbackError.value = msg
                    android.widget.Toast.makeText(appCtx, msg, android.widget.Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            try {
                val initialCached = QuranAudioRepository.getSurahCachedVerseCount(appCtx, surahNumber, surah.versesCount)
                val initialFraction = (initialCached.toFloat() / surah.versesCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                if (initialCached < surah.versesCount) {
                    _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.Downloading(initialFraction, initialCached, surah.versesCount))
                }
                val success = QuranAudioRepository.downloadSurah(
                    context = appCtx,
                    surahNumber = surahNumber,
                    versesCount = surah.versesCount,
                    onProgress = { downloadedVerses, totalVerses, progressFraction ->
                        _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.Downloading(progressFraction, downloadedVerses, totalVerses))
                    }
                )
                if (success) {
                    val size = QuranAudioRepository.getSurahDownloadedSizeBytes(appCtx, surahNumber)
                    if (initialCached < surah.versesCount) {
                        triggerCompletionTick(surahNumber)
                    }
                    _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.Downloaded(size))
                    repository.recordDownloadedAudio(surahNumber = surahNumber, status = "DOWNLOADED", totalVerses = surah.versesCount, downloadedVerses = surah.versesCount, sizeBytes = size)
                    val totalDownloaded = _surahDownloadStates.value.values.count { it is SurahDownloadStatus.Downloaded }
                    _bulkDownloadedCount.value = totalDownloaded
                    if (totalDownloaded == QuranData.SURAHS_DIRECTORY.size) {
                        _bulkDownloadPhase.value = BulkDownloadPhase.ALL_DOWNLOADED
                        _bulkDownloadProgress.value = 1f
                        _bulkDownloadStatusText.value = "All ${QuranData.SURAHS_DIRECTORY.size} Surahs downloaded"
                        persistBulkPhase(BulkDownloadPhase.ALL_DOWNLOADED)
                    }
                } else {
                    _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.Error("Download failed."))
                }
            } catch (e: CancellationException) {
                _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to computeCachedStatus(appCtx, surahNumber, surah.versesCount))
                throw e
            } finally {
                singleDownloadJobs.remove(surahNumber)
            }
        }
    }

    fun deleteDownloadedSurahAudio(surahNumber: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            singleDownloadJobs[surahNumber]?.cancel()
            QuranAudioRepository.deleteDownloadedSurah(appCtx, surahNumber)
            repository.removeDownloadedAudioRecord(surahNumber)
            _completedTickSurahs.value = _completedTickSurahs.value - surahNumber
            _surahDownloadStates.value = _surahDownloadStates.value + (surahNumber to SurahDownloadStatus.NotDownloaded)
            val downloadedCount = _surahDownloadStates.value.values.count { it is SurahDownloadStatus.Downloaded }
            _bulkDownloadedCount.value = downloadedCount
            if (_bulkDownloadPhase.value == BulkDownloadPhase.ALL_DOWNLOADED && downloadedCount < QuranData.SURAHS_DIRECTORY.size) {
                _bulkDownloadPhase.value = BulkDownloadPhase.IDLE
                _bulkDownloadProgress.value = (downloadedCount.toFloat() / QuranData.SURAHS_DIRECTORY.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                _bulkDownloadStatusText.value = if (downloadedCount > 0) {
                    "$downloadedCount/${QuranData.SURAHS_DIRECTORY.size} Surahs downloaded"
                } else {
                    "Download all ${QuranData.SURAHS_DIRECTORY.size} Surahs for 100% offline playback"
                }
                persistBulkPhase(BulkDownloadPhase.IDLE)
            }
        }
    }

    fun downloadAll114Surahs() {
        if (_isBulkDownloadingQuran.value) return
        bulkDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            val allSurahs = QuranData.SURAHS_DIRECTORY
            val totalSurahs = allSurahs.size
            var completedCount = allSurahs.count {
                QuranAudioRepository.isSurahDownloaded(appCtx, it.number, it.versesCount)
            }
            _bulkDownloadedCount.value = completedCount

            if (completedCount == totalSurahs) {
                _isBulkDownloadingQuran.value = false
                _bulkDownloadPhase.value = BulkDownloadPhase.ALL_DOWNLOADED
                _bulkDownloadProgress.value = 1f
                _bulkDownloadStatusText.value = "All $totalSurahs Surahs downloaded"
                persistBulkPhase(BulkDownloadPhase.ALL_DOWNLOADED)
                return@launch
            }

            if (!NetworkUtils.isNetworkAvailable(appCtx)) {
                _isBulkDownloadingQuran.value = false
                _bulkDownloadPhase.value = BulkDownloadPhase.FAILED
                _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
                _bulkDownloadStatusText.value = "Download failed · $completedCount/$totalSurahs downloaded"
                persistBulkPhase(BulkDownloadPhase.FAILED)
                withContext(Dispatchers.Main) {
                    val msg = "Internet connection required for complete Qur'an download."
                    _playbackError.value = msg
                    android.widget.Toast.makeText(appCtx, msg, android.widget.Toast.LENGTH_LONG).show()
                }
                return@launch
            }

            _isBulkDownloadingQuran.value = true
            _bulkDownloadPhase.value = BulkDownloadPhase.DOWNLOADING
            _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
            persistBulkPhase(BulkDownloadPhase.DOWNLOADING)

            try {
                for (surah in allSurahs) {
                    if (!isActive) break
                    if (QuranAudioRepository.isSurahDownloaded(appCtx, surah.number, surah.versesCount)) {
                        val size = QuranAudioRepository.getSurahDownloadedSizeBytes(appCtx, surah.number)
                        _surahDownloadStates.value = _surahDownloadStates.value + (surah.number to SurahDownloadStatus.Downloaded(size))
                        continue
                    }

                    activeBulkSurahNumber = surah.number
                    val initialCached = QuranAudioRepository.getSurahCachedVerseCount(appCtx, surah.number, surah.versesCount)
                    val initialFraction = (initialCached.toFloat() / surah.versesCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    _bulkDownloadStatusText.value = "Downloading ${completedCount + 1}/$totalSurahs · ${surah.nameEnglish}"
                    _surahDownloadStates.value = _surahDownloadStates.value + (surah.number to SurahDownloadStatus.Downloading(initialFraction, initialCached, surah.versesCount))

                    val success = QuranAudioRepository.downloadSurah(
                        context = appCtx,
                        surahNumber = surah.number,
                        versesCount = surah.versesCount,
                        onProgress = { downloadedVerses, totalVerses, progressFraction ->
                            val overall = (completedCount + progressFraction) / totalSurahs.toFloat()
                            _bulkDownloadProgress.value = overall.coerceIn(0f, 1f)
                            _surahDownloadStates.value = _surahDownloadStates.value + (surah.number to SurahDownloadStatus.Downloading(progressFraction, downloadedVerses, totalVerses))
                        }
                    )

                    if (success) {
                        val size = QuranAudioRepository.getSurahDownloadedSizeBytes(appCtx, surah.number)
                        // Turn the ring into a tick for ~2s, then fade out.
                        triggerCompletionTick(surah.number)
                        _surahDownloadStates.value = _surahDownloadStates.value + (surah.number to SurahDownloadStatus.Downloaded(size))
                        repository.recordDownloadedAudio(surah.number, status = "DOWNLOADED", totalVerses = surah.versesCount, downloadedVerses = surah.versesCount, sizeBytes = size)
                        completedCount++
                        _bulkDownloadedCount.value = completedCount
                        _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
                        activeBulkSurahNumber = null
                    } else {
                        _surahDownloadStates.value = _surahDownloadStates.value + (surah.number to SurahDownloadStatus.Error("Download failed."))
                        activeBulkSurahNumber = null
                        _isBulkDownloadingQuran.value = false
                        _bulkDownloadPhase.value = BulkDownloadPhase.FAILED
                        _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
                        _bulkDownloadStatusText.value = "Download failed · $completedCount/$totalSurahs downloaded"
                        persistBulkPhase(BulkDownloadPhase.FAILED)
                        return@launch
                    }
                }

                activeBulkSurahNumber = null
                _isBulkDownloadingQuran.value = false
                if (completedCount == totalSurahs) {
                    _bulkDownloadPhase.value = BulkDownloadPhase.ALL_DOWNLOADED
                    _bulkDownloadProgress.value = 1f
                    _bulkDownloadStatusText.value = "All $totalSurahs Surahs downloaded"
                    persistBulkPhase(BulkDownloadPhase.ALL_DOWNLOADED)
                } else {
                    _bulkDownloadPhase.value = BulkDownloadPhase.PAUSED
                    _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
                    _bulkDownloadStatusText.value = "Paused · $completedCount/$totalSurahs downloaded"
                    persistBulkPhase(BulkDownloadPhase.PAUSED)
                }
            } catch (e: CancellationException) {
                val interruptedSurah = activeBulkSurahNumber
                activeBulkSurahNumber = null
                if (interruptedSurah != null) {
                    val s = allSurahs.find { it.number == interruptedSurah }
                    if (s != null) {
                        _surahDownloadStates.value = _surahDownloadStates.value + (interruptedSurah to computeCachedStatus(appCtx, interruptedSurah, s.versesCount))
                    }
                }
                _isBulkDownloadingQuran.value = false
                _bulkDownloadPhase.value = BulkDownloadPhase.PAUSED
                _bulkDownloadedCount.value = completedCount
                _bulkDownloadProgress.value = (completedCount.toFloat() / totalSurahs.toFloat()).coerceIn(0f, 1f)
                _bulkDownloadStatusText.value = "Paused · $completedCount/$totalSurahs downloaded"
                persistBulkPhase(BulkDownloadPhase.PAUSED)
                throw e
            } finally {
                bulkDownloadJob = null
            }
        }
    }

    fun pauseBulkQuranDownload() {
        val job = bulkDownloadJob
        val interruptedSurah = activeBulkSurahNumber
        bulkDownloadJob = null
        activeBulkSurahNumber = null
        _isBulkDownloadingQuran.value = false
        _bulkDownloadPhase.value = BulkDownloadPhase.PAUSED
        val totalSurahs = QuranData.SURAHS_DIRECTORY.size
        val downloadedCount = _bulkDownloadedCount.value
        _bulkDownloadProgress.value = (downloadedCount.toFloat() / totalSurahs.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        _bulkDownloadStatusText.value = "Paused · $downloadedCount/$totalSurahs downloaded"
        persistBulkPhase(BulkDownloadPhase.PAUSED)
        job?.cancel()
        if (interruptedSurah != null) {
            val surah = QuranData.SURAHS_DIRECTORY.find { it.number == interruptedSurah }
            if (surah != null) {
                viewModelScope.launch(Dispatchers.IO) {
                    val appCtx = getApplication<Application>()
                    _surahDownloadStates.value = _surahDownloadStates.value + (interruptedSurah to computeCachedStatus(appCtx, interruptedSurah, surah.versesCount))
                }
            }
        }
    }

    fun cancelBulkQuranDownload() {
        // Preserve already-downloaded audio so the user can resume anytime.
        pauseBulkQuranDownload()
    }

    fun clearPlaybackError() {
        _playbackError.value = null
    }

    private fun releaseCurrentMediaPlayer() {
        activePlaybackJob?.cancel()
        activePlaybackJob = null
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { player ->
            try { player.setOnPreparedListener(null) } catch (_: Exception) {}
            try { player.setOnCompletionListener(null) } catch (_: Exception) {}
            try { player.setOnErrorListener(null) } catch (_: Exception) {}
            try { player.stop() } catch (_: Exception) {}
            try { player.reset() } catch (_: Exception) {}
            try { player.release() } catch (_: Exception) {}
        }
        mediaPlayer = null
        _audioPositionMs.value = 0L
        _audioDurationMs.value = 0L
    }

    fun playVerseAudio(verse: Verse) {
        if (_playingSurahNumber.value == verse.surahNumber && _playingVerseNumber.value == verse.verseNumber) {
            if (_isPlayingAudio.value || _isLoadingAudio.value || userWantsPlayback) {
                pauseAudio()
            } else {
                userWantsPlayback = true
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        mp.start()
                        _isPlayingAudio.value = true
                        _isLoadingAudio.value = false
                        startProgressTracker()
                    } catch (e: Exception) {
                        reloadAndPlayVerse(verse)
                    }
                } else {
                    reloadAndPlayVerse(verse)
                }
            }
            return
        }

        reloadAndPlayVerse(verse)
    }

    private fun reloadAndPlayVerse(verse: Verse) {
        userWantsPlayback = true
        releaseCurrentMediaPlayer()
        val currentSessionId = ++activePlaybackSessionId

        _playingSurahNumber.value = verse.surahNumber
        _playingVerseNumber.value = verse.verseNumber
        _playingVerse.value = verse
        _audioProgress.value = 0f
        _playbackError.value = null
        _isPlayingAudio.value = false
        _isLoadingAudio.value = true

        val surahProg = computeCurrentSurahProgress(verse.surahNumber, verse.verseNumber, 0f)
        updateSurahProgress(verse.surahNumber, surahProg)

        activePlaybackJob = viewModelScope.launch(Dispatchers.IO) {
            val appCtx = getApplication<Application>()
            val cachedFile = QuranAudioRepository.getVerseAudioFile(appCtx, verse.surahNumber, verse.verseNumber)
            val isLocalAvailable = cachedFile.exists() && cachedFile.length() > 0
            val isNetworkOk = NetworkUtils.isNetworkAvailable(appCtx)

            if (!isLocalAvailable && !isNetworkOk) {
                withContext(Dispatchers.Main) {
                    if (activePlaybackSessionId == currentSessionId) {
                        stopAudio()
                        val surahName = QuranData.SURAHS_DIRECTORY.find { it.number == verse.surahNumber }?.nameEnglish ?: "Surah ${verse.surahNumber}"
                        val msg = "Download required for offline playback. Connect to internet or download $surahName."
                        _playbackError.value = msg
                        android.widget.Toast.makeText(appCtx, msg, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
                return@launch
            }

            val sourcePathOrUrl: String = if (isLocalAvailable) {
                cachedFile.absolutePath
            } else {
                val downloadedFile = QuranAudioRepository.getOrCacheVerseAudioFile(appCtx, verse.surahNumber, verse.verseNumber)
                if (downloadedFile != null && downloadedFile.exists()) {
                    downloadedFile.absolutePath
                } else {
                    QuranAudioRepository.getCanonicalVerseAudioUrl(verse.surahNumber, verse.verseNumber)
                }
            }

            if (!isActive || activePlaybackSessionId != currentSessionId || !userWantsPlayback) {
                return@launch
            }

            var tempPlayer: MediaPlayer? = null
            try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(sourcePathOrUrl)
                }
                tempPlayer = mp

                withContext(Dispatchers.Main) {
                    if (!isActive || activePlaybackSessionId != currentSessionId || !userWantsPlayback) {
                        try { mp.reset() } catch (_: Exception) {}
                        try { mp.release() } catch (_: Exception) {}
                        return@withContext
                    }

                    // Release any previous player instance safely before binding new player
                    mediaPlayer?.let { old ->
                        try { old.setOnPreparedListener(null) } catch (_: Exception) {}
                        try { old.setOnCompletionListener(null) } catch (_: Exception) {}
                        try { old.setOnErrorListener(null) } catch (_: Exception) {}
                        try { old.stop() } catch (_: Exception) {}
                        try { old.reset() } catch (_: Exception) {}
                        try { old.release() } catch (_: Exception) {}
                    }

                    mediaPlayer = mp

                    mp.setOnPreparedListener { preparedMp ->
                        if (activePlaybackSessionId == currentSessionId && mediaPlayer == preparedMp) {
                            if (userWantsPlayback) {
                                try {
                                    preparedMp.start()
                                    _isLoadingAudio.value = false
                                    _isPlayingAudio.value = true
                                    _audioDurationMs.value = preparedMp.duration.toLong()
                                    _audioPositionMs.value = preparedMp.currentPosition.toLong()
                                    startProgressTracker()
                                } catch (e: Exception) {
                                    _isLoadingAudio.value = false
                                    stopAudio()
                                }
                            } else {
                                _isLoadingAudio.value = false
                                _isPlayingAudio.value = false
                                try { preparedMp.pause() } catch (_: Exception) {}
                            }
                        } else {
                            try { preparedMp.reset() } catch (_: Exception) {}
                            try { preparedMp.release() } catch (_: Exception) {}
                        }
                    }

                    mp.setOnInfoListener { _, what, _ ->
                        if (activePlaybackSessionId == currentSessionId) {
                            when (what) {
                                MediaPlayer.MEDIA_INFO_BUFFERING_START -> {
                                    _isLoadingAudio.value = true
                                }
                                MediaPlayer.MEDIA_INFO_BUFFERING_END -> {
                                    _isLoadingAudio.value = false
                                }
                            }
                        }
                        false
                    }

                    mp.setOnSeekCompleteListener { seekedMp ->
                        if (activePlaybackSessionId == currentSessionId && mediaPlayer == seekedMp) {
                            try {
                                val curPos = seekedMp.currentPosition.toLong()
                                val durMs = seekedMp.duration.toLong()
                                _audioPositionMs.value = curPos
                                if (durMs > 0) {
                                    _audioDurationMs.value = durMs
                                    _audioProgress.value = (curPos.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                                }
                            } catch (_: Exception) {}
                        }
                    }

                    mp.setOnCompletionListener { completedMp ->
                        if (activePlaybackSessionId == currentSessionId && mediaPlayer == completedMp) {
                            if (userWantsPlayback) {
                                _audioProgress.value = 0f
                                val nextVerseNum = verse.verseNumber + 1
                                val totalVerses = if (verse.surahNumber == 1) 6 else (QuranData.SURAHS_DIRECTORY.find { it.number == verse.surahNumber }?.versesCount ?: 1)
                                if (nextVerseNum > totalVerses) {
                                    updateSurahProgress(verse.surahNumber, 1.0f)
                                    stopAudio()
                                } else {
                                    playVerseByNumber(verse.surahNumber, nextVerseNum)
                                }
                            } else {
                                _isPlayingAudio.value = false
                                _isLoadingAudio.value = false
                            }
                        } else {
                            try { completedMp.reset() } catch (_: Exception) {}
                            try { completedMp.release() } catch (_: Exception) {}
                        }
                    }

                    mp.setOnErrorListener { errorMp, _, _ ->
                        try { errorMp.reset() } catch (_: Exception) {}
                        try { errorMp.release() } catch (_: Exception) {}

                        if (activePlaybackSessionId == currentSessionId && mediaPlayer == errorMp) {
                            mediaPlayer = null
                            _isLoadingAudio.value = false
                            _isPlayingAudio.value = false
                            _playingSurahNumber.value = null
                            _playingVerseNumber.value = null
                            _playingVerse.value = null
                            _audioProgress.value = 0f
                            progressJob?.cancel()

                            val surahName = QuranData.SURAHS_DIRECTORY.find { it.number == verse.surahNumber }?.nameEnglish ?: "Surah ${verse.surahNumber}"
                            val errMsg = if (!NetworkUtils.isNetworkAvailable(appCtx)) {
                                "Download required for offline playback. Connect to internet or download $surahName."
                            } else {
                                "Unable to play recitation for $surahName. Check connection."
                            }
                            _playbackError.value = errMsg
                            android.os.Handler(android.os.Looper.getMainLooper()).post {
                                android.widget.Toast.makeText(appCtx, errMsg, android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                        true
                    }

                    mp.prepareAsync()
                }
            } catch (e: Exception) {
                tempPlayer?.let {
                    try { it.reset() } catch (_: Exception) {}
                    try { it.release() } catch (_: Exception) {}
                }
                withContext(Dispatchers.Main) {
                    if (activePlaybackSessionId == currentSessionId) {
                        stopAudio()
                        val surahName = QuranData.SURAHS_DIRECTORY.find { it.number == verse.surahNumber }?.nameEnglish ?: "Surah ${verse.surahNumber}"
                        val errMsg = if (!NetworkUtils.isNetworkAvailable(appCtx)) {
                            "Download required for offline playback. Connect to internet or download $surahName."
                        } else {
                            "Unable to play recitation for $surahName."
                        }
                        _playbackError.value = errMsg
                        android.widget.Toast.makeText(appCtx, errMsg, android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun playVerseByNumber(surahNumber: Int, verseNumber: Int) {
        userWantsPlayback = true
        releaseCurrentMediaPlayer()
        val currentSessionId = ++activePlaybackSessionId

        _playingSurahNumber.value = surahNumber
        _playingVerseNumber.value = verseNumber
        _audioProgress.value = 0f
        _isPlayingAudio.value = false
        _isLoadingAudio.value = true

        val initialSurahProg = computeCurrentSurahProgress(surahNumber, verseNumber, 0f)
        updateSurahProgress(surahNumber, initialSurahProg)

        activePlaybackJob = viewModelScope.launch(Dispatchers.IO) {
            val nextVerse: Verse? = if (surahNumber == 1) {
                if (verseNumber == 0) {
                    QuranData.getSurahBismillah(1)
                } else if (verseNumber in 1..6) {
                    val rawVerses = QuranData.getVersesForSurah(getApplication(), 1)
                    if (rawVerses.size >= 7 && verseNumber < rawVerses.size) {
                        val raw = rawVerses[verseNumber]
                        raw.copy(verseNumber = verseNumber, verseKey = "1:$verseNumber")
                    } else {
                        null
                    }
                } else {
                    null
                }
            } else {
                val currentVerses = if (_selectedSurah.value?.number == surahNumber && _surahVerses.value.isNotEmpty()) {
                    _surahVerses.value
                } else {
                    QuranData.getVersesForSurah(getApplication(), surahNumber)
                }
                if (verseNumber == 0) {
                    QuranData.getSurahBismillah(surahNumber)
                } else {
                    currentVerses.find { it.verseNumber == verseNumber }
                }
            }

            withContext(Dispatchers.Main) {
                if (activePlaybackSessionId == currentSessionId && userWantsPlayback) {
                    if (nextVerse != null) {
                        reloadAndPlayVerse(nextVerse)
                    } else {
                        // Reached end of surah
                        updateSurahProgress(surahNumber, 1.0f)
                        stopAudio()
                    }
                }
            }
        }
    }

    fun togglePlayPauseAudio() {
        if (_isPlayingAudio.value || _isLoadingAudio.value || userWantsPlayback) {
            pauseAudio()
        } else {
            userWantsPlayback = true
            val mp = mediaPlayer
            if (mp != null) {
                try {
                    mp.start()
                    _isPlayingAudio.value = true
                    _isLoadingAudio.value = false
                    startProgressTracker()
                } catch (e: Exception) {
                    val sNum = _playingSurahNumber.value ?: _selectedSurah.value?.number ?: 1
                    val minV = if (sNum != 9) 0 else 1
                    val vNum = _playingVerseNumber.value ?: minV
                    playVerseByNumber(sNum, vNum)
                }
            } else {
                val curVerse = _playingVerse.value
                if (curVerse != null && curVerse.surahNumber == (_playingSurahNumber.value ?: 0) && curVerse.verseNumber == (_playingVerseNumber.value ?: -1)) {
                    reloadAndPlayVerse(curVerse)
                } else {
                    val sNum = _playingSurahNumber.value ?: _selectedSurah.value?.number ?: 1
                    val minV = if (sNum != 9) 0 else 1
                    val vNum = _playingVerseNumber.value ?: minV
                    playVerseByNumber(sNum, vNum)
                }
            }
        }
    }

    fun playNextVerseAudio() {
        userWantsPlayback = true
        val sNum = _playingSurahNumber.value ?: _selectedSurah.value?.number ?: 1
        val maxV = if (sNum == 1) 6 else (QuranData.SURAHS_DIRECTORY.find { it.number == sNum }?.versesCount ?: _surahVerses.value.size)
        val currentV = _playingVerseNumber.value ?: 0
        val nextV = currentV + 1
        if (nextV <= maxV) {
            playVerseByNumber(sNum, nextV)
        } else {
            updateSurahProgress(sNum, 1.0f)
            stopAudio()
        }
    }

    fun playPreviousVerseAudio() {
        userWantsPlayback = true
        val sNum = _playingSurahNumber.value ?: _selectedSurah.value?.number ?: 1
        val minV = if (sNum != 9) 0 else 1
        val currentV = _playingVerseNumber.value ?: minV
        val now = System.currentTimeMillis()
        val currentPos = try { mediaPlayer?.currentPosition ?: 0 } catch (e: Exception) { 0 }

        // If played > 3s AND it is the first tap in a sequence, restart current verse
        if (currentPos > 3000 && (now - lastPreviousTapTime) > 1500) {
            try {
                mediaPlayer?.seekTo(0)
                _audioProgress.value = 0f
                val surahProg = computeCurrentSurahProgress(sNum, currentV, 0f)
                updateSurahProgress(sNum, surahProg)
            } catch (e: Exception) {
                playVerseByNumber(sNum, currentV)
            }
        } else {
            val prevV = (currentV - 1).coerceAtLeast(minV)
            playVerseByNumber(sNum, prevV)
        }
        lastPreviousTapTime = now
    }

    fun pauseAudio() {
        userWantsPlayback = false
        _isLoadingAudio.value = false
        _isPlayingAudio.value = false
        progressJob?.cancel()
        mediaPlayer?.let { player ->
            try {
                player.pause()
            } catch (e: Exception) {
                try { player.stop() } catch (_: Exception) {}
            }
        }
    }

    fun stopAudio() {
        userWantsPlayback = false
        releaseCurrentMediaPlayer()
        ++activePlaybackSessionId
        _isLoadingAudio.value = false
        _isPlayingAudio.value = false
        _playingSurahNumber.value = null
        _playingVerseNumber.value = null
        _playingVerse.value = null
        _audioProgress.value = 0f
        _audioPositionMs.value = 0L
        _audioDurationMs.value = 0L
    }

    private var lastMonotonicPositionMs = 0L
    private var lastMonotonicSessionId = 0L

    fun seekAudioTo(progressFraction: Float) {
        val coerced = progressFraction.coerceIn(0f, 1f)
        _audioProgress.value = coerced
        try {
            val mp = mediaPlayer
            if (mp != null && mp.duration > 0) {
                val targetMs = (coerced * mp.duration).toInt()
                lastMonotonicPositionMs = targetMs.toLong()
                mp.seekTo(targetMs)
                _audioPositionMs.value = targetMs.toLong()
                _audioDurationMs.value = mp.duration.toLong()
            }
            val sNum = _playingSurahNumber.value
            val vNum = _playingVerseNumber.value ?: 1
            if (sNum != null) {
                val surahProg = computeCurrentSurahProgress(sNum, vNum, coerced)
                updateSurahProgress(sNum, surahProg)
            }
        } catch (e: Exception) { }
    }

    private var lastSurahProgressUpdateTime = 0L

    private fun startProgressTracker() {
        progressJob?.cancel()
        val currentSessionId = activePlaybackSessionId
        progressJob = viewModelScope.launch {
            while (isActive) {
                try {
                    val mp = mediaPlayer
                    if (mp != null && _isPlayingAudio.value && activePlaybackSessionId == currentSessionId) {
                        val isPlaying = try { mp.isPlaying } catch (e: Exception) { false }
                        val curPos = try { mp.currentPosition.toLong() } catch (e: Exception) { 0L }
                        val durMs = try { mp.duration.toLong() } catch (e: Exception) { 0L }

                        if (durMs > 0) {
                            val targetPos = if (lastMonotonicSessionId != currentSessionId) {
                                lastMonotonicSessionId = currentSessionId
                                curPos
                            } else if (curPos >= lastMonotonicPositionMs) {
                                curPos
                            } else if (lastMonotonicPositionMs - curPos < 1500L) {
                                // Monotonic forward constraint during normal playback:
                                // prevent codec timing jitter from snapping backward
                                lastMonotonicPositionMs
                            } else {
                                // Legitimate seek or loop
                                curPos
                            }
                            lastMonotonicPositionMs = targetPos
                            _audioPositionMs.value = targetPos
                            _audioDurationMs.value = durMs
                            val intraProg = (targetPos.toFloat() / durMs.toFloat()).coerceIn(0f, 1f)
                            _audioProgress.value = intraProg

                            if (isPlaying && _isLoadingAudio.value) {
                                _isLoadingAudio.value = false
                            }

                            val now = System.currentTimeMillis()
                            if (now - lastSurahProgressUpdateTime > 1000) {
                                lastSurahProgressUpdateTime = now
                                val sNum = _playingSurahNumber.value
                                val vNum = _playingVerseNumber.value ?: 1
                                if (sNum != null) {
                                    val surahProg = computeCurrentSurahProgress(sNum, vNum, intraProg)
                                    updateSurahProgress(sNum, surahProg)
                                }
                            }
                        }
                    } else if (mediaPlayer == null || !_isPlayingAudio.value || activePlaybackSessionId != currentSessionId) {
                        break
                    }
                } catch (_: Exception) { }
                delay(50)
            }
        }
    }

    // Tasbeeh Methods
    fun selectDhikrPreset(preset: DhikrPreset) {
        _selectedDhikr.value = preset
        val savedCount = repository.getSavedDhikrCount(preset.id)
        val savedTarget = repository.getSavedDhikrTarget(preset.id, preset.defaultTarget)
        _dhikrCount.value = savedCount
        _dhikrTarget.value = savedTarget
    }

    fun setCustomTarget(target: Int) {
        _dhikrTarget.value = target
        repository.saveDhikrTarget(selectedDhikr.value.id, target)
    }

    fun addCustomTarget(target: Int) {
        repository.addCustomTarget(target)
        setCustomTarget(target)
    }

    fun deleteCustomTarget(target: Int) {
        val wasSelected = _dhikrTarget.value == target
        repository.deleteCustomTarget(target)
        if (wasSelected) {
            val remaining = allTargets.value.filter { it != target }
            val fallback = remaining.firstOrNull() ?: 33
            setCustomTarget(fallback)
        }
    }

    fun incrementDhikrCount() {
        val currentPreset = selectedDhikr.value
        val newCount = _dhikrCount.value + 1
        _dhikrCount.value = newCount
        // Increment lifetime count before saveDhikrCount so a single sync event sends both
        repository.incrementLifetimeDhikrCount(currentPreset, notifySync = false)
        repository.saveDhikrCount(currentPreset.id, newCount)

        if (newCount == _dhikrTarget.value) {
            // Target reached! Record in DB history
            viewModelScope.launch {
                repository.recordDhikrCompletion(currentPreset, newCount, _dhikrTarget.value)
            }
        }
    }

    fun decrementDhikrCount() {
        val current = _dhikrCount.value
        if (current > 0) {
            val newCount = current - 1
            _dhikrCount.value = newCount
            repository.saveDhikrCount(selectedDhikr.value.id, newCount)
        }
    }

    fun resetDhikrCount() {
        _dhikrCount.value = 0
        repository.saveDhikrCount(selectedDhikr.value.id, 0)
    }

    fun addCustomDhikr(transliteration: String, arabicText: String, meaning: String, defaultTarget: Int) {
        val preset = DhikrPreset(
            id = "custom_" + System.currentTimeMillis(),
            nameEnglish = transliteration,
            nameArabic = arabicText,
            translation = meaning,
            defaultTarget = defaultTarget,
            isCustom = true
        )
        repository.addCustomDhikr(preset)
        selectDhikrPreset(preset)
    }

    fun updateCustomDhikr(preset: DhikrPreset) {
        repository.updateCustomDhikr(preset)
        if (_selectedDhikr.value.id == preset.id) {
            _selectedDhikr.value = preset
        }
    }

    fun reorderDhikrs(newOrder: List<DhikrPreset>) {
        if (newOrder.isEmpty()) return
        repository.setAllDhikrs(newOrder)
    }

    fun deleteDhikr(presetId: String) {
        if (allDhikrs.value.size <= 1) return // Last chip protection
        val wasSelected = _selectedDhikr.value.id == presetId
        repository.deleteDhikr(presetId)
        if (wasSelected) {
            val remaining = repository.allDhikrs.value
            val fallback = remaining.firstOrNull() ?: repository.DHIKR_PRESETS[0]
            selectDhikrPreset(fallback)
        }
    }

    fun deleteCustomDhikr(presetId: String) {
        deleteDhikr(presetId)
    }

    fun restoreDefaultDhikrs() {
        val restored = repository.restoreDefaultDhikrs()
        if (restored.none { it.id == _selectedDhikr.value.id }) {
            selectDhikrPreset(restored[0])
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        repository.setVibrationEnabled(enabled)
    }

    fun setDhikrVolumeControlsEnabled(enabled: Boolean) {
        repository.setDhikrVolumeControlsEnabled(enabled)
    }

    override fun onCleared() {
        super.onCleared()
        tickerJob?.cancel()
        sensorManager?.unregisterListener(this)
        releaseCurrentMediaPlayer()
    }
}
