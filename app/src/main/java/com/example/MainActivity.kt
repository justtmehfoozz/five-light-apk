package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.saveable.rememberSaveable
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.data.reminder.SmartPrayerNotificationManager
import com.example.data.util.LocationHelper
import com.example.ui.screens.LoginBottomSheet
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.EmailVerificationScreen
import com.example.ui.screens.PreLoginPromptScreen
import com.example.ui.screens.SetUpFiveLightScreen
import com.example.ui.screens.SplashScreen
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.RegisterPredictiveBackHandler
import com.example.ui.components.rememberPredictiveBackState
import com.example.data.util.DuaItem
import android.view.KeyEvent
import com.example.ui.components.ExploreSearchScope
import com.example.ui.components.ExpandedQuranPlayerSheet
import com.example.ui.components.BottomScrollEdgeProgressiveBlur
import com.example.ui.components.FiveLightEdgeVignette
import com.example.ui.components.NavItem
import com.example.ui.components.SereneBottomNavBar
import com.example.ui.components.rememberDockSelectorController
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.TasbeehScreen
import com.example.ui.theme.FiveLightTheme
import com.example.ui.util.LocalVolumeKeyDispatcher
import com.example.ui.util.VolumeKeyDispatcher
import com.example.ui.util.VolumeKeyEventListener
import com.example.ui.viewmodel.AppViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch


class MainActivity : ComponentActivity(), VolumeKeyDispatcher {

    private val viewModel: AppViewModel by viewModels()
    private var volumeKeyEventListener: VolumeKeyEventListener? = null

    override fun setVolumeKeyEventListener(listener: VolumeKeyEventListener?) {
        this.volumeKeyEventListener = listener
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            val listener = volumeKeyEventListener
            if (listener != null) {
                val handled = when (event.action) {
                    KeyEvent.ACTION_DOWN -> listener.onVolumeKeyDown(event.keyCode)
                    KeyEvent.ACTION_UP -> listener.onVolumeKeyUp(event.keyCode)
                    else -> false
                }
                if (handled) {
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Pre-warm audio engine for instant Tasbeeh sound playback
        com.example.data.audio.TasbeehAudioPlayer.getInstance(this)


        setContent {
            val activityContext = androidx.compose.ui.platform.LocalContext.current
            var crashLogText by remember { mutableStateOf<String?>(null) }
            androidx.compose.runtime.LaunchedEffect(activityContext) {
                val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.example.util.CrashLogger.getCrashReport(activityContext)
                }
                if (report != null) crashLogText = report
            }

            if (crashLogText != null) {
                FiveLightTheme {
                    CrashReportScreen(
                        crashLogText = crashLogText!!,
                        onDismiss = {
                            com.example.util.CrashLogger.deleteCrashReport(activityContext)
                            crashLogText = null
                        }
                    )
                }
            } else {
                val appearanceMode by viewModel.appearanceMode.collectAsStateWithLifecycle()
                val vibrationEnabled by viewModel.vibrationEnabled.collectAsStateWithLifecycle()
                val dhikrVolumeControlsEnabled by viewModel.dhikrVolumeControlsEnabled.collectAsStateWithLifecycle()

                FiveLightTheme(appearanceMode = appearanceMode) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.activity.compose.LocalActivityResultRegistryOwner provides this@MainActivity,
                    androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr,
                    com.example.ui.theme.LocalVibrationEnabled provides vibrationEnabled,
                    LocalVolumeKeyDispatcher provides this
                ) {
                val coroutineScope = rememberCoroutineScope()
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { NavItem.entries.size })
                val selectorController = rememberDockSelectorController(initialIndex = pagerState.currentPage)
                val currentRoute = selectorController.activeNavItem.value.route
                var openQuranReadingDirectly by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                var targetQuranVerseNumber by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
                var isQuranReadingModeActive by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
                var isAdhkarReaderActive by rememberSaveable { mutableStateOf(false) }
                var showSettingsSheet by remember { mutableStateOf(false) }
                var initialSettingsSubScreen by remember { mutableStateOf(com.example.ui.screens.PreferencesSubScreen.MAIN) }
                var showSearchOverlay by remember { mutableStateOf(false) }
                var dockFifthSlotMode by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("more") }
                var exploreSubRoute by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("main") }

                var targetDuaCategory by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
                var targetDuaId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
                var targetAdhkarTitle by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
                var openAdhkarSessionDirectly by remember { mutableStateOf<com.example.data.model.AdhkarSession?>(null) }
                var targetNameNumber by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Int?>(null) }

                // Top-level tab navigation stack history
                val tabStack = androidx.compose.runtime.saveable.rememberSaveable(
                    saver = androidx.compose.runtime.saveable.listSaver(
                        save = { it.toList() },
                        restore = { androidx.compose.runtime.mutableStateListOf<Int>().apply { addAll(it) } }
                    )
                ) { androidx.compose.runtime.mutableStateListOf(0) }

                androidx.compose.runtime.LaunchedEffect(pagerState) {
                    androidx.compose.runtime.snapshotFlow { pagerState.currentPage to pagerState.currentPageOffsetFraction }
                        .collect { (page, offset) ->
                            if (!selectorController.isDragging.value) {
                                selectorController.syncWithPager(page + offset)
                            }
                        }
                }

                val hapticFeedback = LocalHapticFeedback.current
                var previousPageForHaptic by remember { mutableIntStateOf(pagerState.currentPage) }

                androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
                    val current = pagerState.currentPage
                    if (current != previousPageForHaptic) {
                        previousPageForHaptic = current
                        if (vibrationEnabled) {
                            try {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } catch (_: Exception) {}
                        }
                    }
                    if (current != 4) {
                        showSearchOverlay = false
                    }
                    if (current == 0) {
                        dockFifthSlotMode = "more"
                        tabStack.clear()
                        tabStack.add(0)
                    } else {
                        if (tabStack.contains(current)) {
                            tabStack.remove(current)
                        }
                        tabStack.add(current)
                    }
                }

                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                val loginSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                var showLoginBottomSheet by rememberSaveable { mutableStateOf(false) }
                var authRouteState by rememberSaveable { mutableStateOf("NONE") }
                var pendingVerificationEmail by rememberSaveable { mutableStateOf("") }
                val authPredictiveState = rememberPredictiveBackState()

                val hasSeenAccountPrompt by viewModel.hasSeenAccountPrompt.collectAsStateWithLifecycle()
                val hasSeenFiveLightPrelude by viewModel.hasSeenFiveLightPrelude.collectAsStateWithLifecycle()
                val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
                val isAppUpdateAvailable by viewModel.isAppUpdateAvailable.collectAsStateWithLifecycle()
                val updateState by viewModel.appUpdateManager.updateState.collectAsStateWithLifecycle()
                val showUpdatePopup by viewModel.appUpdateManager.showUpdatePopup.collectAsStateWithLifecycle()
                val canInstallPackages by viewModel.appUpdateManager.canInstallPackagesState.collectAsStateWithLifecycle()
                val targetUpdateVersionCode by viewModel.appUpdateManager.targetVersionCode.collectAsStateWithLifecycle()
                val animatedPillAppearVersionCode by viewModel.appUpdateManager.animatedAppearVersionCode.collectAsStateWithLifecycle()
                val isPlayingAudioGlobal by viewModel.isPlayingAudio.collectAsStateWithLifecycle()
                val guestPermsPrefs = remember(activityContext) {
                    activityContext.getSharedPreferences("fivelight_guest_perms", Context.MODE_PRIVATE)
                }
                var isGuestPermissionDone by remember(currentUser) {
                    mutableStateOf(currentUser != null || guestPermsPrefs.getBoolean("guest_perms_completed", false))
                }
                val setupCompletedEvent by viewModel.setupCompletedEvent.collectAsStateWithLifecycle()
                val isSetupRequired = remember(currentUser, setupCompletedEvent) {
                    val uid = currentUser?.uid.orEmpty().ifBlank { "anonymous_user" }
                    !viewModel.isSetupCompleted(uid)
                }

                // Check intent on launch / resume for update notification click
                androidx.compose.runtime.LaunchedEffect(intent) {
                    if (intent?.getBooleanExtra(com.example.data.updater.UpdateNotificationHelper.EXTRA_OPEN_UPDATES, false) == true) {
                        initialSettingsSubScreen = com.example.ui.screens.PreferencesSubScreen.APP_UPDATES
                        showSettingsSheet = true
                    }
                }

                androidx.compose.runtime.LaunchedEffect(isSetupRequired) {
                    if (isSetupRequired) {
                        showSettingsSheet = false
                    }
                }
                val hazeState = remember { HazeState() }

                androidx.compose.runtime.LaunchedEffect(currentUser, hasSeenFiveLightPrelude, hasSeenAccountPrompt) {
                    val user = currentUser
                    if (user != null && hasSeenFiveLightPrelude && hasSeenAccountPrompt) {
                        val isGoogle = user.providerData.any { it.providerId == "google.com" }
                        if (!user.isEmailVerified && !isGoogle) {
                            pendingVerificationEmail = user.email ?: ""
                            authRouteState = "EMAIL_VERIFICATION"
                        } else {
                            if (authRouteState == "EMAIL_VERIFICATION" || authRouteState == "REGISTER" || authRouteState == "LOGIN_EMAIL") {
                                authRouteState = "NONE"
                                viewModel.setHasSeenAccountPrompt(true)
                            }
                        }
                    }
                }

                RegisterPredictiveBackHandler(
                    enabled = authRouteState != "NONE",
                    backState = authPredictiveState,
                    onBack = {
                        when (authRouteState) {
                            "EMAIL_VERIFICATION" -> {
                                coroutineScope.launch {
                                    viewModel.authRepository.signOut()
                                    authRouteState = "REGISTER"
                                }
                            }
                            "REGISTER", "LOGIN_EMAIL" -> {
                                authRouteState = "NONE"
                                showLoginBottomSheet = true
                            }
                            else -> authRouteState = "NONE"
                        }
                    }
                )

                val playingSurahNumber  = viewModel.playingSurahNumber.collectAsStateWithLifecycle()
                val showPrayerMode  = viewModel.showPrayerMode.collectAsStateWithLifecycle()
                var showExpandedPlayerSheet by remember { mutableStateOf(false) }
                var isScrolledAwayFromActiveVerse by remember { mutableStateOf(false) }
                var jumpToActiveVerseTrigger by remember { androidx.compose.runtime.mutableLongStateOf(0L) }

                val mainPredictiveState = rememberPredictiveBackState()
                val canPopAppLevel = tabStack.size > 1 && !isQuranReadingModeActive && !isAdhkarReaderActive && exploreSubRoute == "main" && showPrayerMode.value == null

                var jumpFromPage by remember { mutableStateOf<Int?>(null) }
                var jumpToPage by remember { mutableStateOf<Int?>(null) }
                val jumpProgress = remember { Animatable(1f) }

                val navigateToPage: (Int) -> Unit = { targetPage ->
                    val from = pagerState.currentPage
                    if (targetPage != from) {
                        coroutineScope.launch {
                            jumpFromPage = from
                            jumpToPage = targetPage
                            jumpProgress.snapTo(0f)
                            pagerState.scrollToPage(targetPage)
                            selectorController.animateToSlot(targetPage)
                            jumpProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
                            )
                            jumpFromPage = null
                            jumpToPage = null
                        }
                    }
                }

                RegisterPredictiveBackHandler(
                    enabled = canPopAppLevel,
                    backState = mainPredictiveState,
                    onBack = {
                        if (tabStack.size > 1) {
                            tabStack.removeAt(tabStack.lastIndex)
                            val prevPage = tabStack.last()
                            navigateToPage(prevPage)
                        }
                    }
                )

                val isAppReady by viewModel.isInitialized.collectAsStateWithLifecycle()
                var splashExitProgress by remember { mutableFloatStateOf(0f) }
                var isSplashFinished by remember { mutableStateOf(false) }

                var activeDailyPopup by remember { mutableStateOf<com.example.ui.screens.DailyPopupContent?>(null) }
                val dailyPopupPredictiveState = rememberPredictiveBackState()
                RegisterPredictiveBackHandler(
                    enabled = activeDailyPopup != null,
                    backState = dailyPopupPredictiveState,
                    onBack = { activeDailyPopup = null }
                )

                var showPrayerJourneyOverlay by remember { mutableStateOf(false) }
                val prayerJourneyPredictiveState = rememberPredictiveBackState()
                RegisterPredictiveBackHandler(
                    enabled = showPrayerJourneyOverlay,
                    backState = prayerJourneyPredictiveState,
                    onBack = { showPrayerJourneyOverlay = false }
                )

                val isPagerSwipeEnabled = !showSearchOverlay && !showSettingsSheet && !showExpandedPlayerSheet &&
                    (showPrayerMode.value == null) && !isQuranReadingModeActive && !isAdhkarReaderActive &&
                    (exploreSubRoute == "main") && (activeDailyPopup == null) && !showPrayerJourneyOverlay

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    LaunchedEffect(isSplashFinished, hasSeenFiveLightPrelude, hasSeenAccountPrompt, isSetupRequired) {
                        if (isSplashFinished && hasSeenFiveLightPrelude && hasSeenAccountPrompt && !isSetupRequired) {
                            viewModel.appUpdateManager.checkForUpdatesIfDue()
                        }
                    }

                    var autoShownUpdateVersionThisSession by remember { mutableStateOf<String?>(null) }

                    LaunchedEffect(
                        isSplashFinished,
                        hasSeenFiveLightPrelude,
                        hasSeenAccountPrompt,
                        isSetupRequired,
                        authRouteState,
                        showLoginBottomSheet,
                        isGuestPermissionDone,
                        pagerState.currentPage,
                        isAdhkarReaderActive,
                        isQuranReadingModeActive,
                        isPlayingAudioGlobal,
                        showExpandedPlayerSheet,
                        showPrayerJourneyOverlay,
                        showSettingsSheet,
                        showSearchOverlay,
                        activeDailyPopup,
                        showPrayerMode.value,
                        exploreSubRoute,
                        targetUpdateVersionCode,
                        updateState
                    ) {
                        val isJustUpdatedPendingRemoval =
                            targetUpdateVersionCode > 0L &&
                            viewModel.appUpdateManager.currentVersionCode >= targetUpdateVersionCode

                        val canAutoShowPopup =
                            isSplashFinished &&
                            hasSeenFiveLightPrelude &&
                            hasSeenAccountPrompt &&
                            !isSetupRequired &&
                            authRouteState == "NONE" &&
                            !showLoginBottomSheet &&
                            isGuestPermissionDone &&
                            !isJustUpdatedPendingRemoval &&
                            pagerState.currentPage == 0 &&
                            !isAdhkarReaderActive &&
                            !isQuranReadingModeActive &&
                            !isPlayingAudioGlobal &&
                            !showExpandedPlayerSheet &&
                            !showPrayerJourneyOverlay &&
                            !showSettingsSheet &&
                            !showSearchOverlay &&
                            activeDailyPopup == null &&
                            showPrayerMode.value == null &&
                            exploreSubRoute == "main" &&
                            !showUpdatePopup

                        val available = updateState as? com.example.data.updater.UpdateState.UpdateAvailable
                        if (canAutoShowPopup && available != null && autoShownUpdateVersionThisSession != available.releaseInfo.versionName) {
                            kotlinx.coroutines.delay(900L)
                            if (viewModel.appUpdateManager.updatePreferences.shouldShowPopupFor(available.releaseInfo.versionName)) {
                                autoShownUpdateVersionThisSession = available.releaseInfo.versionName
                                viewModel.appUpdateManager.openUpdatePopup()
                            }
                        }
                    }

                    if (hasSeenAccountPrompt && !isSetupRequired) {
                        if (currentUser == null) {
                            GuestPermissionOrchestrator(
                                viewModel = viewModel,
                                onCompletionChange = { done -> isGuestPermissionDone = done }
                            )
                        }
                        val appContentAlpha = if (isSplashFinished) 1f else splashExitProgress
                        val appContentScale = if (isSplashFinished) 1f else (0.98f + 0.02f * splashExitProgress)

                        var navBarCompactTarget by remember { mutableFloatStateOf(0f) }

                        val navBarScrollConnection = remember {
                            object : NestedScrollConnection {
                                override fun onPreScroll(
                                    available: Offset,
                                    source: NestedScrollSource
                                ): Offset {
                                    val deltaY = available.y
                                    if (deltaY < -3f) {
                                        navBarCompactTarget = 1f
                                    } else if (deltaY > 3f) {
                                        navBarCompactTarget = 0f
                                    }
                                    return Offset.Zero
                                }
                            }
                        }

                        LaunchedEffect(pagerState.currentPage) {
                            navBarCompactTarget = 0f
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(navBarScrollConnection)
                                .graphicsLayer {
                                    alpha = appContentAlpha
                                    scaleX = appContentScale
                                    scaleY = appContentScale
                                }
                        ) {
                            // Keep fast-changing audio flows as State holders so reading .value inside
                            // provider lambdas only recomposes leaf consumers, never the root Box or pager.
                            val playingSurahNumberState = viewModel.playingSurahNumber.collectAsStateWithLifecycle()
                            val playingVerseNumberState = viewModel.playingVerseNumber.collectAsStateWithLifecycle()
                            val playingVerseState = viewModel.playingVerse.collectAsStateWithLifecycle()
                            val isPlayingAudioState = viewModel.isPlayingAudio.collectAsStateWithLifecycle()
                            val isLoadingAudioState = viewModel.isLoadingAudio.collectAsStateWithLifecycle()
                            val audioProgressState = viewModel.audioProgress.collectAsStateWithLifecycle()

                            val navBarCompactProgress by animateFloatAsState(
                                targetValue = if (showSearchOverlay) 0f else navBarCompactTarget,
                                animationSpec = tween(
                                    durationMillis = 180,
                                    easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
                                ),
                                label = "navBarCompactProgress"
                            )

                            val pagerFlingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )

                    // Measure exact vertical distance from the floating dock's centreline to the bottom screen edge,
                    // plus the bottom margin below the dock so screens can compute exact dock height and margin.
                    var measuredDockCenterToBottomPx by remember { mutableFloatStateOf(-1f) }
                    var measuredDockBottomMarginPx by remember { mutableFloatStateOf(-1f) }
                    val measuredDockHeightPx = if (measuredDockCenterToBottomPx >= 0f && measuredDockBottomMarginPx >= 0f) {
                        ((measuredDockCenterToBottomPx - measuredDockBottomMarginPx) * 2f).coerceAtLeast(0f)
                    } else {
                        -1f
                    }
                    val densityForBottomBlur = androidx.compose.ui.platform.LocalDensity.current
                    val fallbackDockCenterToBottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding() + 24.dp + 30.dp
                    val dockCenterToBottomDp = if (measuredDockCenterToBottomPx >= 0f) {
                        with(densityForBottomBlur) { measuredDockCenterToBottomPx.toDp() }
                    } else {
                        fallbackDockCenterToBottom
                    }

                    // Smooth progressive backdrop blur starting at the dock's vertical centreline and
                    // deepening toward the bottom screen edge. Drawn behind the dock so LiquidGlassSurface
                    // stays completely crisp in the foreground.
                    val isMushafReaderActive = pagerState.currentPage == 4 && exploreSubRoute == "mushaf"
                    BottomScrollEdgeProgressiveBlur(
                        regionHeight = dockCenterToBottomDp,
                        backgroundColor = MaterialTheme.colorScheme.background,
                        enabled = !showSearchOverlay && !isAdhkarReaderActive && !isMushafReaderActive,
                        modifier = Modifier.fillMaxSize()
                    ) {
                    val isDockHiddenForReader =
                        (isAdhkarReaderActive && pagerState.currentPage == 4 && exploreSubRoute == "adhkar") ||
                            isMushafReaderActive
                    val isRootHazeActive = !isDockHiddenForReader || activeDailyPopup != null || showUpdatePopup
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = isPagerSwipeEnabled,
                        flingBehavior = pagerFlingBehavior,
                        modifier = Modifier
                            .fillMaxSize()
                            .clipToBounds()
                            .then(if (isRootHazeActive) Modifier.haze(state = hazeState) else Modifier),
                        beyondViewportPageCount = 1
                    ) { pageIndex ->
                        val isManualJumpActive = jumpFromPage != null && jumpToPage != null
                        val pageOffset = (
                            (pagerState.currentPage - pageIndex) + pagerState.currentPageOffsetFraction
                        )
                        val absOffset = kotlin.math.abs(pageOffset.coerceIn(-1f, 1f))

                        val dynamicZIndex = if (isManualJumpActive) {
                            val from = jumpFromPage
                            val to = jumpToPage
                            val p = jumpProgress.value
                            when (pageIndex) {
                                to -> 1f + p
                                from -> 1f
                                else -> 0f
                            }
                        } else {
                            1f - absOffset
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(dynamicZIndex)
                                .graphicsLayer {
                                    if (isManualJumpActive) {
                                        val from = jumpFromPage
                                        val to = jumpToPage
                                        val p = jumpProgress.value
                                        when (pageIndex) {
                                            to -> {
                                                alpha = p.coerceIn(0f, 1f)
                                                val s = 0.96f + (0.04f * p)
                                                scaleX = s
                                                scaleY = s
                                                translationX = pageOffset * size.width
                                            }
                                            from -> {
                                                alpha = (1f - p).coerceIn(0f, 1f)
                                                val s = 1f - (0.04f * p)
                                                scaleX = s
                                                scaleY = s
                                                translationX = pageOffset * size.width
                                            }
                                            else -> {
                                                alpha = 0f
                                                translationX = 0f
                                            }
                                        }
                                    } else {
                                        alpha = (1f - absOffset).coerceIn(0f, 1f)
                                        val pageScale = 1f - (absOffset * 0.04f)
                                        scaleX = pageScale
                                        scaleY = pageScale
                                        translationX = pageOffset * size.width
                                    }
                                }
                        ) {
                            when (pageIndex) {
                                0 -> {
                                val nextPrayer by viewModel.nextPrayer.collectAsStateWithLifecycle()
                                val prayerTimes by viewModel.prayerTimes.collectAsStateWithLifecycle()
                                val countdownFormatted = viewModel.countdownFormatted.collectAsStateWithLifecycle()
                                val remainingMillis = viewModel.remainingMillis.collectAsStateWithLifecycle()
                                val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
                                val hijriDate by viewModel.hijriDate.collectAsStateWithLifecycle()
                                val islamicDateState by viewModel.islamicDateState.collectAsStateWithLifecycle()
                                val todayLog by viewModel.todayPrayerLog.collectAsStateWithLifecycle()
                                val naflPreferences by viewModel.naflPreferences.collectAsStateWithLifecycle()
                                val naflPrayerItems by viewModel.naflPrayerItems.collectAsStateWithLifecycle()
                                val rightNowItem by viewModel.rightNowItem.collectAsStateWithLifecycle()
                                val contextState by viewModel.contextState.collectAsStateWithLifecycle()
                                val lastReadPosition by viewModel.lastReadPosition.collectAsStateWithLifecycle()
                                val allPrayerLogs by viewModel.allPrayerLogs.collectAsStateWithLifecycle()
                                val qadaCounts by viewModel.qadaCounts.collectAsStateWithLifecycle()
                                val qadaEverAdded by viewModel.qadaEverAdded.collectAsStateWithLifecycle()
                                val homeFeaturesPreferences by viewModel.homeFeaturesPreferences.collectAsStateWithLifecycle()
                                val recentlyReadList by viewModel.recentlyReadList.collectAsStateWithLifecycle()
                                 val prayerJourneyNodes by viewModel.prayerJourneyNodes.collectAsStateWithLifecycle()
                                val dailyReflection by viewModel.dailyReflectionState.collectAsStateWithLifecycle()
                                val quranTranslation by viewModel.quranTranslation.collectAsStateWithLifecycle()
                                val isFriday by viewModel.isFriday.collectAsStateWithLifecycle()
                                val prayerDayTimes by viewModel.prayerDayTimes.collectAsStateWithLifecycle()
                                val prayerDayDateString by viewModel.prayerDayDateString.collectAsStateWithLifecycle()
                                val isPrayerDayFriday by viewModel.isPrayerDayFriday.collectAsStateWithLifecycle()

                                HomeScreen(
                                    nextPrayer = nextPrayer,
                                    prayerTimes = prayerTimes,
                                    prayerDayTimes = prayerDayTimes,
                                    prayerDayDateString = prayerDayDateString,
                                    isPrayerDayFriday = isPrayerDayFriday,
                                    qadaCounts = qadaCounts,
                                    qadaEverAdded = qadaEverAdded,
                                    onUpdateQadaCount = { p, c -> viewModel.updateQadaCount(p, c) },
                                    onMakeUpQadaPrayer = { pName -> viewModel.makeUpQadaPrayer(pName) },
                                    countdownFormatted = countdownFormatted,
                                    remainingMillis = remainingMillis,
                                    selectedCity = selectedCity,
                                    hijriDate = hijriDate,
                                    islamicDateState = islamicDateState,
                                    todayLog = todayLog,
                                    allPrayerLogs = allPrayerLogs,
                                    naflPreferences = naflPreferences,
                                    naflPrayerItems = naflPrayerItems,
                                    rightNowItem = rightNowItem,
                                    contextState = contextState,
                                    lastReadPosition = lastReadPosition,
                                    recentlyReadList = recentlyReadList,
                                    prayerJourneyNodes = prayerJourneyNodes,
                                    dailyReflection = dailyReflection,
                                    selectedTranslation = quranTranslation,
                                    homeFeaturesPreferences = homeFeaturesPreferences,
                                    showPrayerMode = showPrayerMode.value,
                                    isFriday = isFriday,
                                    todayDateString = viewModel.currentDateString.collectAsStateWithLifecycle().value,
                                    onClosePrayerMode = { viewModel.closePrayerMode() },
                                    onNavigateToQuranSurahVerse = { surahNum, verseNum ->
                                        val resolved = com.example.data.util.QuranData.resolveValidReadingPosition(surahNum, verseNum)
                                        if (resolved != null) {
                                            val (surah, safeVerse) = resolved
                                            viewModel.recordRecentlyAccessed(surah.number, safeVerse)
                                            viewModel.selectSurah(surah)
                                            targetQuranVerseNumber = safeVerse
                                            openQuranReadingDirectly = true
                                        }
                                        navigateToPage(NavItem.QURAN.ordinal)
                                    },
                                    onSelectRecentQuranLocation = { surahNum, verseNum ->
                                        val resolved = com.example.data.util.QuranData.resolveValidReadingPosition(surahNum, verseNum)
                                        if (resolved != null) {
                                            val (surah, safeVerse) = resolved
                                            viewModel.recordRecentlyAccessed(surah.number, safeVerse)
                                            viewModel.selectSurah(surah)
                                            targetQuranVerseNumber = safeVerse
                                            openQuranReadingDirectly = true
                                        }
                                        navigateToPage(NavItem.QURAN.ordinal)
                                    },
                                    onTogglePrayer = { pName -> viewModel.togglePrayerCompleted(pName) },
                                    onSetPrayerStatus = { pName, status -> viewModel.setPrayerStatus(prayerName = pName, status = status) },
                                    onSetPrayerStatusWithDate = { pName, dStr, status -> viewModel.setPrayerStatus(prayerName = pName, dateString = dStr, status = status) },
                                    onSavePrayerNote = { pName, dStr, note -> viewModel.savePrayerNote(prayerName = pName, dateString = dStr, note = note) },
                                    onAddPrayerToQada = { pName, dStr -> viewModel.addPrayerToQada(prayerName = pName, dateString = dStr) },
                                    onQuickAccessNavigate = { navItem ->
                                        navigateToPage(navItem.ordinal)
                                    },
                                    onOpenSettings = {
                                        initialSettingsSubScreen = com.example.ui.screens.PreferencesSubScreen.MAIN
                                        showSettingsSheet = true
                                    },
                                    isUpdateAvailable = isAppUpdateAvailable,
                                    targetUpdateVersionCode = targetUpdateVersionCode,
                                    installedVersionCode = viewModel.appUpdateManager.currentVersionCode,
                                    animatedPillAppearVersionCode = animatedPillAppearVersionCode,
                                    isHomeOverlayBlockingHeader = !isSplashFinished ||
                                        !hasSeenFiveLightPrelude ||
                                        !hasSeenAccountPrompt ||
                                        isSetupRequired ||
                                        authRouteState != "NONE" ||
                                        showLoginBottomSheet ||
                                        !isGuestPermissionDone ||
                                        showSettingsSheet,
                                    onOpenUpdatePopup = {
                                        viewModel.appUpdateManager.openUpdatePopup()
                                    },
                                    onPillAppearAnimated = { versionCode ->
                                        viewModel.appUpdateManager.markPillAppearAnimated(versionCode)
                                    },
                                    onPillRemovalFinished = {
                                        viewModel.appUpdateManager.completePillRemoval()
                                    },
                                    isActiveTab = (pagerState.currentPage == 0),
                                    onOpenDailyPopup = { popup -> activeDailyPopup = popup },
                                    onOpenPrayerJourney = { showPrayerJourneyOverlay = true },
                                    onOpenAdhkarSession = { session ->
                                        openAdhkarSessionDirectly = session
                                        exploreSubRoute = "adhkar"
                                        navigateToPage(4)
                                    }
                                )
                            }

                            1 -> {
                                val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
                                val qiblaAngle by viewModel.qiblaAngle.collectAsStateWithLifecycle()
                                val compassHeading by viewModel.compassHeading.collectAsStateWithLifecycle()
                                val isSensorAvailable by viewModel.isSensorAvailable.collectAsStateWithLifecycle()
                                val isAccuracyLow by viewModel.isAccuracyLow.collectAsStateWithLifecycle()
                                val hijriDate by viewModel.hijriDate.collectAsStateWithLifecycle()
                                val isQiblaActive = pagerState.currentPage == 1 && showPrayerMode.value == null

                                QiblaScreen(
                                    cityLocation = selectedCity,
                                    qiblaAngle = qiblaAngle,
                                    compassHeading = compassHeading,
                                    isSensorAvailable = isSensorAvailable,
                                    isAccuracyLow = isAccuracyLow,
                                    appearanceMode = appearanceMode,
                                    hijriDate = hijriDate,
                                    isActive = isQiblaActive,
                                    onStartListening = { viewModel.startCompassListening() },
                                    onStopListening = { viewModel.stopCompassListening() },
                                    onBackClick = {
                                        if (tabStack.size > 1) {
                                            tabStack.removeAt(tabStack.lastIndex)
                                            val prevPage = tabStack.last()
                                            navigateToPage(prevPage)
                                        } else {
                                            navigateToPage(0)
                                        }
                                    }
                                )
                            }

                            2 -> {
                                val searchQuery by viewModel.surahSearchQuery.collectAsStateWithLifecycle()
                                val selectedSurah by viewModel.selectedSurah.collectAsStateWithLifecycle()
                                val surahVerses by viewModel.surahVerses.collectAsStateWithLifecycle()
                                val fontSizeSp by viewModel.fontSizeSp.collectAsStateWithLifecycle()
                                val showEnglishTranslation by viewModel.showEnglishTranslation.collectAsStateWithLifecycle()
                                val quranTranslation by viewModel.quranTranslation.collectAsStateWithLifecycle()
                                val isNightReadingMode by viewModel.isNightReadingMode.collectAsStateWithLifecycle()
                                val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
                                val lastReadPosition by viewModel.lastReadPosition.collectAsStateWithLifecycle()
                                val surahScrollPositions = viewModel.surahScrollPositions.collectAsStateWithLifecycle()

                                val surahPlaybackProgress = viewModel.surahPlaybackProgress.collectAsStateWithLifecycle()
                                val surahDownloadStates by viewModel.surahDownloadStates.collectAsStateWithLifecycle()
                                val completedTickSurahs by viewModel.completedTickSurahs.collectAsStateWithLifecycle()
                                val isBulkDownloadingQuran by viewModel.isBulkDownloadingQuran.collectAsStateWithLifecycle()
                                val bulkDownloadPhase by viewModel.bulkDownloadPhase.collectAsStateWithLifecycle()
                                val bulkDownloadedCount by viewModel.bulkDownloadedCount.collectAsStateWithLifecycle()
                                val bulkDownloadProgress by viewModel.bulkDownloadProgress.collectAsStateWithLifecycle()
                                val bulkDownloadStatusText by viewModel.bulkDownloadStatusText.collectAsStateWithLifecycle()

                                val dailyQuranGoal by viewModel.dailyQuranGoal.collectAsStateWithLifecycle()

                                QuranScreen(
                                    dailyQuranGoal = dailyQuranGoal,
                                    onSetDailyGoal = { viewModel.setDailyQuranGoal(it) },
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { query -> viewModel.setSurahSearchQuery(query) },
                                    selectedSurah = selectedSurah,
                                    verses = surahVerses,
                                    onSelectSurah = { surah -> viewModel.selectSurah(surah) },
                                    fontSizeSp = fontSizeSp,
                                    onFontSizeChange = { sp -> viewModel.setFontSize(sp) },
                                    showEnglishTranslation = showEnglishTranslation,
                                    onToggleEnglish = { viewModel.toggleEnglishTranslation() },
                                    selectedTranslation = quranTranslation,
                                    onSelectTranslation = { viewModel.setQuranTranslation(it) },
                                    isNightReadingMode = isNightReadingMode,
                                    onToggleNightReading = { viewModel.toggleNightReadingMode() },
                                    playingSurahNumberProvider = { playingSurahNumberState.value },
                                    playingVerseNumberProvider = { playingVerseNumberState.value },
                                    isPlayingAudioProvider = { isPlayingAudioState.value },
                                    isLoadingAudioProvider = { isLoadingAudioState.value },
                                    audioProgressProvider = { audioProgressState.value },
                                    surahPlaybackProgress = surahPlaybackProgress,
                                    surahDownloadStates = surahDownloadStates,
                                    completedTickSurahs = completedTickSurahs,
                                    onDownloadSurah = { viewModel.downloadSurahAudio(it) },
                                    onDeleteDownloadedSurah = { viewModel.deleteDownloadedSurahAudio(it) },
                                    isBulkDownloadingQuran = isBulkDownloadingQuran,
                                    bulkDownloadPhase = bulkDownloadPhase,
                                    bulkDownloadedCount = bulkDownloadedCount,
                                    bulkDownloadProgress = bulkDownloadProgress,
                                    bulkDownloadStatusText = bulkDownloadStatusText,
                                    onDownloadAll114Surahs = { viewModel.downloadAll114Surahs() },
                                    onCancelBulkDownload = { viewModel.pauseBulkQuranDownload() },
                                    onPlayVerseAudio = { verse -> viewModel.playVerseAudio(verse) },
                                    onPlaySurah = { surah -> viewModel.playSurah(surah) },
                                    bookmarks = bookmarks,
                                    onToggleBookmark = { verse, isBk -> viewModel.toggleBookmarkVerse(verse, isBk) },
                                    onToggleSurahBookmark = { surah, isBk -> viewModel.toggleBookmarkForSurah(surah, isBk) },
                                    lastReadPosition = lastReadPosition,
                                    surahScrollPositions = surahScrollPositions,
                                    onSaveScrollPosition = { sNum, vIdx ->
                                        viewModel.saveSurahScrollPosition(sNum, vIdx, updateLastRead = false)
                                    },
                                    onSaveReadingPosition = { sNum, vNum, vIdx ->
                                        viewModel.saveSurahScrollPosition(
                                            surahNumber = sNum,
                                            verseIndex = vIdx,
                                            updateLastRead = true,
                                            resolvedVerseNumber = vNum
                                        )
                                    },
                                    onRecordRecentlyAccessed = { sNum, vNum ->
                                        viewModel.recordRecentlyAccessed(sNum, vNum)
                                    },
                                    onGetScrollPosition = { sNum -> viewModel.getSurahScrollPosition(sNum) },
                                    initialOpenReadingView = openQuranReadingDirectly,
                                    onResetInitialReadingView = { openQuranReadingDirectly = false },
                                    initialTargetVerseNumber = targetQuranVerseNumber,
                                    onResetInitialTargetVerse = { targetQuranVerseNumber = 0 },
                                    onScrolledAwayFromActiveVerseChange = { isAway ->
                                        isScrolledAwayFromActiveVerse = isAway
                                    },
                                    jumpToActiveVerseTrigger = jumpToActiveVerseTrigger,
                                    isActiveTab = (pagerState.currentPage == 2),
                                    onReadingModeChange = { isQuranReadingModeActive = it }
                                )
                            }

                            3 -> {
                                val allDhikrs by viewModel.allDhikrs.collectAsStateWithLifecycle()
                                val selectedDhikr by viewModel.selectedDhikr.collectAsStateWithLifecycle()
                                val dhikrCount by viewModel.dhikrCount.collectAsStateWithLifecycle()
                                val dhikrTarget by viewModel.dhikrTarget.collectAsStateWithLifecycle()
                                val allTargets by viewModel.allTargets.collectAsStateWithLifecycle()
                                val dhikrHistory by viewModel.dhikrHistory.collectAsStateWithLifecycle()
                                val lifetimeDhikrCounts by viewModel.lifetimeDhikrCounts.collectAsStateWithLifecycle()
                                val lifetimeDhikrLabels by viewModel.lifetimeDhikrLabels.collectAsStateWithLifecycle()
                                val tasbeehSound by viewModel.tasbeehSound.collectAsStateWithLifecycle()

                                TasbeehScreen(
                                    presets = allDhikrs,
                                    selectedPreset = selectedDhikr,
                                    dhikrCount = dhikrCount,
                                    dhikrTarget = dhikrTarget,
                                    targets = allTargets,
                                    dhikrHistory = dhikrHistory,
                                    lifetimeDhikrCounts = lifetimeDhikrCounts,
                                    lifetimeDhikrLabels = lifetimeDhikrLabels,
                                    selectedTasbeehSound = tasbeehSound,
                                    dhikrVolumeControlsEnabled = dhikrVolumeControlsEnabled,
                                    onToggleVolumeControls = { enabled -> viewModel.setDhikrVolumeControlsEnabled(enabled) },
                                    onSelectPreset = { preset -> viewModel.selectDhikrPreset(preset) },
                                    onReorderPresets = { newOrder -> viewModel.reorderDhikrs(newOrder) },
                                    onDeleteDhikr = { id -> viewModel.deleteDhikr(id) },
                                    onRestoreDefaultDhikrs = { viewModel.restoreDefaultDhikrs() },
                                    onSetTarget = { t -> viewModel.setCustomTarget(t) },
                                    onAddCustomTarget = { t -> viewModel.addCustomTarget(t) },
                                    onIncrement = { viewModel.incrementDhikrCount() },
                                    onDecrement = { viewModel.decrementDhikrCount() },
                                    onReset = { viewModel.resetDhikrCount() },
                                    onAddCustomDhikr = { translit, ar, meaning, target ->
                                        viewModel.addCustomDhikr(translit, ar, meaning, target)
                                    },
                                    onUpdateCustomDhikr = { preset -> viewModel.updateCustomDhikr(preset) },
                                    onDeleteCustomDhikr = { id -> viewModel.deleteDhikr(id) },
                                    onDeleteCustomTarget = { t -> viewModel.deleteCustomTarget(t) },
                                    onToggleVibration = { enabled -> viewModel.setVibrationEnabled(enabled) },
                                    onSelectTasbeehSound = { sound -> viewModel.setTasbeehSound(sound) },
                                    isActiveTab = (pagerState.currentPage == 3 && !showSettingsSheet && !showSearchOverlay)
                                )
                            }

                            4 -> {
                                val hijriDate by viewModel.hijriDate.collectAsStateWithLifecycle()
                                val islamicDateState by viewModel.islamicDateState.collectAsStateWithLifecycle()
                                val customHijriOffset by viewModel.customHijriOffset.collectAsStateWithLifecycle()
                                val hasSavedLocation by viewModel.hasSavedLocation.collectAsStateWithLifecycle()
                                val timeFormat by viewModel.timeFormat.collectAsStateWithLifecycle()
                                val quranTranslation by viewModel.quranTranslation.collectAsStateWithLifecycle()
                                val adhkarState by viewModel.adhkarState.collectAsStateWithLifecycle()

                                ExploreScreen(
                                    hijriDate = hijriDate,
                                    islamicDateState = islamicDateState,
                                    hijriAdjustment = customHijriOffset,
                                    onUpdateHijriAdjustment = { viewModel.setCustomHijriOffset(it) },
                                    hasSavedLocation = hasSavedLocation,
                                    is24Hour = timeFormat.is24Hour,
                                    selectedTranslation = quranTranslation,
                                    onSelectTranslation = { viewModel.setQuranTranslation(it) },
                                    getMaghribMillisForDate = { localDate -> viewModel.getMaghribMillisForDate(localDate) },
                                    activeSubRoute = exploreSubRoute,
                                    onSubRouteChange = { 
                                        exploreSubRoute = it
                                        if (it != "adhkar") {
                                            isAdhkarReaderActive = false
                                        }
                                        if (it == "main") {
                                            targetDuaCategory = null
                                            targetDuaId = null
                                            targetAdhkarTitle = null
                                            targetNameNumber = null
                                        }
                                    },
                                    targetDuaCategory = targetDuaCategory,
                                    targetDuaId = targetDuaId,
                                    targetAdhkarTitle = targetAdhkarTitle,
                                    targetNameNumber = targetNameNumber,
                                    adhkarState = adhkarState,
                                    onEnsureAdhkarFajrReset = { viewModel.ensureAdhkarFajrReset() },
                                    getNextAdhkarFajrMillis = { viewModel.getNextAdhkarFajrMillis() },
                                    onSelectAdhkarSession = { viewModel.selectAdhkarSession(it) },
                                    onSetAdhkarCount = { s, id, c -> viewModel.setAdhkarCount(s, id, c) },
                                    onSetAdhkarIndex = { s, idx -> viewModel.setAdhkarIndex(s, idx) },
                                    onUpdateAdhkarReaderPrefs = { viewModel.updateAdhkarReaderPrefs(it) },
                                    onAdhkarReaderOpenChange = { isOpen -> isAdhkarReaderActive = isOpen },
                                    openAdhkarSessionDirectly = openAdhkarSessionDirectly,
                                    onDirectAdhkarOpenConsumed = { openAdhkarSessionDirectly = null },
                                    isActiveTab = (pagerState.currentPage == 4),
                                    dockHeightPx = measuredDockHeightPx,
                                    dockBottomMarginPx = measuredDockBottomMarginPx
                                )
                            }
                        }
                    }
                    }
                }

                    // Part 3: App-Wide "Last Light" Maghrib Ambient Overlay (isolated so alpha ticks never recompose root Box)
                    val isMushafActiveForGlow = pagerState.currentPage == 4 && exploreSubRoute == "mushaf"
                    MaghribAmbientOverlay(
                        viewModel = viewModel,
                        isMushafActive = isMushafActiveForGlow
                    )

                    val exploreSearchScope = when {
                        pagerState.currentPage == 4 && exploreSubRoute == "dua" -> ExploreSearchScope.DUA_LIBRARY
                        pagerState.currentPage == 4 && exploreSubRoute == "names" -> ExploreSearchScope.NAMES_OF_ALLAH
                        pagerState.currentPage == 4 && exploreSubRoute == "adhkar" -> ExploreSearchScope.DAILY_ADHKAR
                        else -> ExploreSearchScope.GLOBAL_EXPLORE
                    }

                    // Persistent app-wide Top and Bottom Edge Vignette
                    val hideDockForAdhkarReader =
                        (isAdhkarReaderActive && pagerState.currentPage == 4 && exploreSubRoute == "adhkar") ||
                            (pagerState.currentPage == 4 && exploreSubRoute == "mushaf")
                    FiveLightEdgeVignette(
                        showTopVignette = !hideDockForAdhkarReader,
                        showBottomVignette = false
                    )

                    // Floating Dock overlay sitting directly over content (hidden in Adhkar Reader and Mushaf)
                    if (!hideDockForAdhkarReader) {
                    val allDhikrs by viewModel.allDhikrs.collectAsStateWithLifecycle()
                    SereneBottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = { navItem ->
                            navBarCompactTarget = 0f
                            val targetPage = when (navItem.route) {
                                "home" -> 0
                                "qibla" -> 1
                                "quran" -> 2
                                "tasbeeh" -> 3
                                "calendar", "search", "explore" -> 4
                                else -> navItem.ordinal.coerceAtMost(4)
                            }
                            navigateToPage(targetPage)
                        },
                        onExpandNavBar = { navBarCompactTarget = 0f },
                        scrollCompactProgress = navBarCompactProgress,
                        onSpaceBelowDockPxChanged = { belowPx ->
                            if (kotlin.math.abs(measuredDockBottomMarginPx - belowPx) > 0.5f) {
                                measuredDockBottomMarginPx = belowPx
                            }
                        },
                        onDockCenterToBottomPxChanged = { centerToBottomPx ->
                            if (kotlin.math.abs(measuredDockCenterToBottomPx - centerToBottomPx) > 0.5f) {
                                measuredDockCenterToBottomPx = centerToBottomPx
                            }
                        },
                        hazeState = hazeState,
                        pagerFractionProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                        selectorController = selectorController,
                        isPlaybackModeProvider = { playingSurahNumberState.value != null },
                        playingSurahNumberProvider = { playingSurahNumberState.value },
                        playingVerseNumberProvider = { playingVerseNumberState.value },
                        isPlayingProvider = { isPlayingAudioState.value },
                        isLoadingProvider = { isLoadingAudioState.value },
                        isPlayingFlow = viewModel.isPlayingAudio,
                        isLoadingFlow = viewModel.isLoadingAudio,
                        audioProgressProvider = { audioProgressState.value },
                        audioProgressFlow = viewModel.audioProgress,
                        audioDurationMsFlow = viewModel.audioDurationMs,
                        onPlayPause = { viewModel.togglePlayPauseAudio() },
                        onSkipPrevious = { viewModel.playPreviousVerseAudio() },
                        onSkipNext = { viewModel.playNextVerseAudio() },
                        onStopAudio = { viewModel.stopAudio() },
                        onSeekAudio = { viewModel.seekAudioTo(it) },
                        onOpenSearch = {
                            showSearchOverlay = true
                        },
                        isSearchActive = showSearchOverlay,
                        onDismissSearch = { showSearchOverlay = false },
                        searchScope = exploreSearchScope,
                        onSelectSurah = { surah ->
                            showSearchOverlay = false
                            viewModel.recordRecentlyAccessed(surah.number, 1)
                            targetQuranVerseNumber = 1
                            openQuranReadingDirectly = true
                            viewModel.selectSurah(surah)
                            navigateToPage(2)
                        },
                        onSelectDua = { dua ->
                            showSearchOverlay = false
                            val normAr = com.example.data.util.GlobalSearchEngine.normalizeArabic(dua.arabic)
                            val matchedDuaItem = com.example.data.util.DuaData.ALL_DUAS.find {
                                com.example.data.util.GlobalSearchEngine.normalizeArabic(it.arabic) == normAr ||
                                it.translation.contains(dua.translation, ignoreCase = true) ||
                                dua.translation.contains(it.translation, ignoreCase = true)
                            }
                            if (matchedDuaItem != null) {
                                targetDuaCategory = matchedDuaItem.category
                                targetDuaId = matchedDuaItem.id
                            } else {
                                targetDuaCategory = "Daily Life & Home"
                                targetDuaId = null
                            }
                            exploreSubRoute = "dua"
                            navigateToPage(4)
                        },
                        onSelectDuaItem = { duaItem ->
                            showSearchOverlay = false
                            targetDuaCategory = duaItem.category
                            targetDuaId = duaItem.id
                            exploreSubRoute = "dua"
                            navigateToPage(4)
                        },
                        onSelectDhikr = { dhikr ->
                            showSearchOverlay = false
                            viewModel.selectDhikrPreset(dhikr)
                            navigateToPage(3)
                        },
                        onSelectAdhkarItem = { adhkarItem ->
                            showSearchOverlay = false
                            targetAdhkarTitle = adhkarItem.title
                            exploreSubRoute = "adhkar"
                            navigateToPage(4)
                        },
                        onSelectNameOfAllah = { name ->
                            showSearchOverlay = false
                            targetNameNumber = name.number
                            exploreSubRoute = "names"
                            navigateToPage(4)
                        },
                        allDhikrs = allDhikrs,
                        dockFifthSlotMode = dockFifthSlotMode,
                        onFifthSlotMoreTap = {
                            navigateToPage(4)
                        },
                        onExpandPlayer = {
                            showExpandedPlayerSheet = true
                        },
                        isScrolledAwayFromActiveVerse = isScrolledAwayFromActiveVerse && (playingSurahNumberState.value != null) && (playingVerseNumberState.value != null) && !showExpandedPlayerSheet && (currentRoute == "quran" || pagerState.currentPage == 2),
                        onJumpToActiveVerse = {
                            jumpToActiveVerseTrigger = System.currentTimeMillis()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    }

                    activeDailyPopup?.let { popup ->
                        val isPopupDark = MaterialTheme.colorScheme.background.run { (red + green + blue) < 1.5f }
                        com.example.ui.screens.DailyPopupOverlay(
                            popup = popup,
                            hazeState = hazeState,
                            isDark = isPopupDark,
                            onDismiss = { activeDailyPopup = null }
                        )
                    }

                    if (showPrayerJourneyOverlay) {
                        val journeyNodes by viewModel.prayerJourneyNodes.collectAsStateWithLifecycle()
                        val journeyTodayLog by viewModel.todayPrayerLog.collectAsStateWithLifecycle()
                        val journeyTodayDate by viewModel.prayerDayDateString.collectAsStateWithLifecycle()
                        val journeyPrayerTimes by viewModel.prayerTimes.collectAsStateWithLifecycle()
                        val journeyTimeFormat by viewModel.timeFormat.collectAsStateWithLifecycle()
                        com.example.ui.components.PrayerJourneySheet(
                            nodes = journeyNodes,
                            fardPrayers = journeyPrayerTimes,
                            is24Hour = journeyTimeFormat.is24Hour,
                            onTogglePrayer = { pName -> viewModel.togglePrayerCompleted(pName) },
                            onSetPrayerStatus = { pName, status ->
                                viewModel.setPrayerStatus(prayerName = pName, status = status)
                            },
                            onSetPrayerStatusWithDate = { pName, dStr, status ->
                                viewModel.setPrayerStatus(prayerName = pName, dateString = dStr, status = status)
                            },
                            todayPrayerLog = journeyTodayLog,
                            todayDateString = journeyTodayDate,
                            onOpenAdhkarSession = { session ->
                                showPrayerJourneyOverlay = false
                                openAdhkarSessionDirectly = session
                                exploreSubRoute = "adhkar"
                                navigateToPage(4)
                            },
                            onDismiss = { showPrayerJourneyOverlay = false }
                        )
                    }

                    if (showExpandedPlayerSheet) {
                        val activeSurahNumber = playingSurahNumberState.value
                        if (activeSurahNumber != null) {
                        val playingSurah = remember(activeSurahNumber) {
                            com.example.data.util.QuranData.SURAHS_DIRECTORY.find { it.number == activeSurahNumber }
                        }
                        val bookmarkedVerses by viewModel.bookmarks.collectAsStateWithLifecycle()

                        ExpandedQuranPlayerSheet(
                            surah = playingSurah,
                            verseProvider = { playingVerseState.value },
                            currentVerseNumberProvider = { playingVerseNumberState.value },
                            isPlayingProvider = { isPlayingAudioState.value },
                            isLoadingProvider = { isLoadingAudioState.value },
                            isPlayingFlow = viewModel.isPlayingAudio,
                            isLoadingFlow = viewModel.isLoadingAudio,
                            audioProgressFlow = viewModel.audioProgress,
                            audioPositionMsFlow = viewModel.audioPositionMs,
                            audioDurationMsFlow = viewModel.audioDurationMs,
                            isBookmarkedProvider = { 
                                val sNum = playingSurahNumberState.value ?: 0
                                val vNum = playingVerseNumberState.value ?: 0
                                val bk = bookmarkedVerses
                                bk.any { it.surahNumber == sNum && it.verseNumber == vNum }
                            },
                            onPlayPause = { viewModel.togglePlayPauseAudio() },
                            onSkipPrevious = { viewModel.playPreviousVerseAudio() },
                            onSkipNext = { viewModel.playNextVerseAudio() },
                            onSeekAudio = { viewModel.seekAudioTo(it) },
                            onStopAudio = {
                                viewModel.stopAudio()
                                showExpandedPlayerSheet = false
                            },
                            onToggleBookmark = {
                                val curV = viewModel.playingVerse.value
                                if (curV != null) {
                                    viewModel.toggleVerseBookmark(curV)
                                }
                            },
                            onDismiss = { showExpandedPlayerSheet = false }
                        )
                        }
                    }

                    if (showSettingsSheet) {
                        val selectedCity by viewModel.selectedCity.collectAsStateWithLifecycle()
                        val calcMethod by viewModel.calcMethod.collectAsStateWithLifecycle()
                        val madhab by viewModel.madhab.collectAsStateWithLifecycle()
                        val timeFormat by viewModel.timeFormat.collectAsStateWithLifecycle()
                        val tasbeehSound by viewModel.tasbeehSound.collectAsStateWithLifecycle()
                        val naflPreferences by viewModel.naflPreferences.collectAsStateWithLifecycle()
                        val homeFeaturesPreferences by viewModel.homeFeaturesPreferences.collectAsStateWithLifecycle()
                        val hijriDateMethod by viewModel.hijriDateMethod.collectAsStateWithLifecycle()
                        val customHijriOffset by viewModel.customHijriOffset.collectAsStateWithLifecycle()
                        val syncState by viewModel.syncState.collectAsStateWithLifecycle()
                        val lastSyncedTime by viewModel.lastSyncedTime.collectAsStateWithLifecycle()

                        SettingsBottomSheet(
                            sheetState = sheetState,
                            citiesList = viewModel.repository.PREDEFINED_CITIES,
                            selectedCity = selectedCity,
                            onSelectCity = { city -> viewModel.setCity(city) },
                            selectedCalcMethod = calcMethod,
                            onSelectCalcMethod = { method -> viewModel.setCalcMethod(method) },
                            selectedMadhab = madhab,
                            onSelectMadhab = { m -> viewModel.setMadhab(m) },
                            selectedTimeFormat = timeFormat,
                            onSelectTimeFormat = { tf -> viewModel.setTimeFormat(tf) },
                            selectedAppearanceMode = appearanceMode,
                            onSelectAppearanceMode = { mode -> viewModel.setAppearanceMode(mode) },
                            selectedTasbeehSound = tasbeehSound,
                            onSelectTasbeehSound = { s -> viewModel.setTasbeehSound(s) },
                            selectedHijriMethod = hijriDateMethod,
                            onSelectHijriMethod = { m -> viewModel.setHijriDateMethod(m) },
                            customHijriOffset = customHijriOffset,
                            onUpdateCustomHijriOffset = { offset -> viewModel.setCustomHijriOffset(offset) },
                            vibrationEnabled = vibrationEnabled,
                            onToggleVibration = { enabled -> viewModel.setVibrationEnabled(enabled) },
                            dhikrVolumeControlsEnabled = dhikrVolumeControlsEnabled,
                            onToggleDhikrVolumeControls = { enabled -> viewModel.setDhikrVolumeControlsEnabled(enabled) },
                            naflPreferences = naflPreferences,
                            onUpdateNaflPreference = { t, i, d, a -> viewModel.setNaflPreference(t, i, d, a) },
                            homeFeaturesPreferences = homeFeaturesPreferences,
                            onUpdateHomeFeaturesPreference = { cr, rn, tn, no, wo, mo, qm, pj, rr, ql, nc, rf ->
                                viewModel.setHomeFeaturesPreference(cr, rn, tn, no, wo, mo, qm, pj, rr, ql, nc, rf)
                            },
                            onUpdateHomeFeatureOrder = { order -> viewModel.setHomeFeatureOrder(order) },
                            onResetHomeFeatureOrder = { viewModel.resetHomeFeatureOrder() },
                            onUpdateNaflOrder = { order -> viewModel.setNaflOrder(order) },
                            onResetNaflOrder = { viewModel.resetNaflOrder() },
                            currentUser = currentUser,
                            authRepository = viewModel.authRepository,
                            syncState = syncState,
                            lastSyncedTime = lastSyncedTime,
                            onChangePassword = { curr, new -> viewModel.changePassword(curr, new) },
                            onDeleteAccount = { pass -> viewModel.deleteAccount(pass, this@MainActivity) },
                            onOpenLoginSheet = {
                                showSettingsSheet = false
                                showLoginBottomSheet = true
                            },
                            onSignOut = { viewModel.signOut() },
                            isUpdateAvailable = isAppUpdateAvailable,
                            onOpenUpdatePopup = {
                                showSettingsSheet = false
                                viewModel.appUpdateManager.openUpdatePopup()
                            },
                            initialSubScreen = initialSettingsSubScreen,
                            onDismiss = {
                                showSettingsSheet = false
                                initialSettingsSubScreen = com.example.ui.screens.PreferencesSubScreen.MAIN
                            },
                            onSettingsChanged = { viewModel.refreshPrayerTimes() }
                        )
                    }
                    } // end inner Box
                    } // end if (hasSeenAccountPrompt)

                    if (isSplashFinished && (!hasSeenAccountPrompt || authRouteState != "NONE" || isSetupRequired || !hasSeenFiveLightPrelude)) {
                        val currentStartupOverlayState = remember(hasSeenFiveLightPrelude, hasSeenAccountPrompt, authRouteState) {
                            if (!hasSeenFiveLightPrelude) {
                                "PRELUDE"
                            } else if (!hasSeenAccountPrompt && authRouteState == "NONE") {
                                "PRE_LOGIN_PROMPT"
                            } else {
                                "NONE"
                            }
                        }

                        AnimatedContent(
                            targetState = currentStartupOverlayState,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(500, easing = FastOutSlowInEasing)) togetherWith
                                        fadeOut(animationSpec = tween(400, easing = FastOutSlowInEasing))
                            },
                            label = "preludeToAuthTransition"
                        ) { overlayState ->
                            when (overlayState) {
                                "PRELUDE" -> {
                                    com.example.ui.prelude.PreludeScreen(
                                        onComplete = {
                                            viewModel.setHasSeenFiveLightPrelude(true)
                                        },
                                        onSkip = {
                                            viewModel.setHasSeenFiveLightPrelude(true)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                "PRE_LOGIN_PROMPT" -> {
                                    PreLoginPromptScreen(
                                        onLoginOrRegister = {
                                            showLoginBottomSheet = true
                                        },
                                        onContinueAsGuest = {
                                            viewModel.setHasSeenAccountPrompt(true)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    // Empty container when no startup overlay active
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = authRouteState,
                            transitionSpec = {
                                fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) +
                                        slideInVertically(animationSpec = tween(350, easing = FastOutSlowInEasing), initialOffsetY = { it / 12 }) togetherWith
                                        fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing))
                            },
                            label = "authRouteTransition"
                        ) { targetRoute ->
                            when (targetRoute) {
                                "LOGIN_EMAIL" -> {
                                    LoginScreen(
                                        authRepository = viewModel.authRepository,
                                        onBack = {
                                            authRouteState = "NONE"
                                            showLoginBottomSheet = true
                                        },
                                        onAuthSuccess = {
                                            viewModel.setHasSeenAccountPrompt(true)
                                            authRouteState = "NONE"
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(10f)
                                    )
                                }
                                "REGISTER" -> {
                                    RegisterScreen(
                                        authRepository = viewModel.authRepository,
                                        onBack = {
                                            authRouteState = "NONE"
                                            showLoginBottomSheet = true
                                        },
                                        onRegistrationSuccess = { registeredEmail ->
                                            pendingVerificationEmail = registeredEmail
                                            authRouteState = "EMAIL_VERIFICATION"
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(10f)
                                    )
                                }
                                "EMAIL_VERIFICATION" -> {
                                    EmailVerificationScreen(
                                        email = pendingVerificationEmail,
                                        authRepository = viewModel.authRepository,
                                        onBack = {
                                            coroutineScope.launch {
                                                viewModel.authRepository.signOut()
                                                authRouteState = "REGISTER"
                                            }
                                        },
                                        onAuthSuccess = {
                                            viewModel.setHasSeenAccountPrompt(true)
                                            authRouteState = "NONE"
                                        },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .zIndex(10f)
                                    )
                                }
                            }
                        }

                        if (hasSeenFiveLightPrelude && hasSeenAccountPrompt && authRouteState == "NONE" && isSetupRequired && !showLoginBottomSheet) {
                            SetUpFiveLightScreen(
                                viewModel = viewModel,
                                currentUser = currentUser,
                                onSetupComplete = {
                                    val uid = currentUser?.uid.orEmpty().ifBlank { "anonymous_user" }
                                    viewModel.setSetupCompleted(uid, true)
                                    viewModel.setHasSeenAccountPrompt(true)
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(10f)
                            )
                        }
                    }

                    if (showLoginBottomSheet) {
                        LoginBottomSheet(
                            sheetState = loginSheetState,
                            authRepository = viewModel.authRepository,
                            onNavigateToLoginEmail = {
                                showLoginBottomSheet = false
                                authRouteState = "LOGIN_EMAIL"
                            },
                            onNavigateToRegister = {
                                showLoginBottomSheet = false
                                authRouteState = "REGISTER"
                            },
                            onDismiss = { showLoginBottomSheet = false },
                            onAuthSuccess = {
                                viewModel.setHasSeenAccountPrompt(true)
                                showLoginBottomSheet = false
                                authRouteState = "NONE"
                            }
                        )
                    }

                    if (showUpdatePopup) {
                        com.example.ui.components.UpdateAvailableModal(
                            updateState = updateState,
                            currentVersionName = viewModel.appUpdateManager.currentVersionName,
                            currentVersionCode = viewModel.appUpdateManager.currentVersionCode,
                            canInstallPackages = canInstallPackages,
                            hazeState = hazeState,
                            onUpdateNow = { release ->
                                viewModel.appUpdateManager.startDownloadInBackground(release)
                            },
                            onHide = {
                                viewModel.appUpdateManager.hideUpdatePopup()
                            },
                            onRemindMeLater = { release ->
                                viewModel.appUpdateManager.remindMeLater(release)
                            },
                            onInstall = { apkPath ->
                                viewModel.appUpdateManager.requestInstallWithPermissionCheck(apkPath)
                            },
                            onRetryDownload = { release ->
                                if (release != null) {
                                    viewModel.appUpdateManager.startDownloadInBackground(release)
                                } else {
                                    coroutineScope.launch {
                                        viewModel.appUpdateManager.checkForUpdates(force = true)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(30f)
                        )
                    }

                    if (!isSplashFinished) {
                        SplashScreen(
                            isAppReady = isAppReady,
                            onExitProgressChanged = { progress -> splashExitProgress = progress },
                            onSplashFinished = { isSplashFinished = true },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}
}

    override fun onResume() {
        super.onResume()
        viewModel.onAppResume()
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }
}

@Composable
private fun GuestPermissionOrchestrator(
    viewModel: AppViewModel,
    context: Context = LocalContext.current,
    onCompletionChange: (Boolean) -> Unit = {}
) {
    val prefs = remember(context) { context.getSharedPreferences("fivelight_guest_perms", Context.MODE_PRIVATE) }
    var hasCompletedGuestFlow by remember { mutableStateOf(prefs.getBoolean("guest_perms_completed", false)) }

    LaunchedEffect(hasCompletedGuestFlow) {
        onCompletionChange(hasCompletedGuestFlow)
    }

    if (hasCompletedGuestFlow) {
        return
    }

    var currentStep by rememberSaveable { mutableIntStateOf(0) }

    // Launcher 1: Background Delivery
    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        currentStep = 1
    }

    // Launcher 2: Notification Permission
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            val notificationManager = SmartPrayerNotificationManager(context)
            notificationManager.isSmartNotificationsEnabled = true
            notificationManager.isPrayerTimeNotificationsEnabled = true
        }
        currentStep = 2
    }

    // Launcher 3: Location Permission
    val locationScope = rememberCoroutineScope()
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            val loc = LocationHelper.getLastKnownLocation(context)
            if (loc != null) {
                locationScope.launch {
                    val cityLoc = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        LocationHelper.resolveCityLocation(context, loc)
                    }
                    viewModel.autoConfigureFromLocation(cityLoc)
                }
            }
        }
        currentStep = 3
        prefs.edit().putBoolean("guest_perms_completed", true).apply()
        hasCompletedGuestFlow = true
    }

    LaunchedEffect(currentStep) {
        when (currentStep) {
            0 -> {
                val isExempt = SmartPrayerNotificationManager(context).isIgnoringBatteryOptimizations()
                if (isExempt) {
                    currentStep = 1
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        try {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            batteryOptimizationLauncher.launch(intent)
                        } catch (_: Exception) {
                            try {
                                val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                batteryOptimizationLauncher.launch(intent)
                            } catch (_: Exception) {
                                currentStep = 1
                            }
                        }
                    } else {
                        currentStep = 1
                    }
                }
            }
            1 -> {
                val hasNotif = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }
                if (hasNotif) {
                    currentStep = 2
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        currentStep = 2
                    }
                }
            }
            2 -> {
                val hasLoc = LocationHelper.hasLocationPermission(context)
                if (hasLoc) {
                    currentStep = 3
                    prefs.edit().putBoolean("guest_perms_completed", true).apply()
                    hasCompletedGuestFlow = true
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }
            3 -> {
                prefs.edit().putBoolean("guest_perms_completed", true).apply()
                hasCompletedGuestFlow = true
            }
        }
    }
}

@Composable
private fun CrashReportScreen(
    crashLogText: String,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            androidx.compose.material3.Text(
                text = "App Crash Report",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
            ) {
                androidx.compose.material3.Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("Crash Trace", crashLogText)
                        clipboard.setPrimaryClip(clip)
                        android.widget.Toast.makeText(context, "Copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    androidx.compose.material3.Text("Copy")
                }
                androidx.compose.material3.Button(
                    onClick = onDismiss,
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    androidx.compose.material3.Text("Dismiss")
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(0xFF17161D), shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                    .padding(12.dp)
            ) {
                val scrollState = androidx.compose.foundation.rememberScrollState()
                SelectionContainer {
                    androidx.compose.material3.Text(
                        text = crashLogText,
                        style = androidx.compose.ui.text.TextStyle(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFFF8F8F2)
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    )
                }
            }
        }
    }
}

@Composable
private fun MaghribAmbientOverlay(
    viewModel: AppViewModel,
    isMushafActive: Boolean
) {
    if (isMushafActive) return
    val maghribOverlayAlpha by viewModel.maghribOverlayAlpha.collectAsStateWithLifecycle()
    val animatedMaghribAlphaState = animateFloatAsState(
        targetValue = maghribOverlayAlpha,
        animationSpec = tween(durationMillis = 1000),
        label = "maghrib_ambient_alpha"
    )
    val shouldDraw by remember {
        androidx.compose.runtime.derivedStateOf { animatedMaghribAlphaState.value > 0.0005f }
    }
    if (shouldDraw) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = animatedMaghribAlphaState.value
                    val topGlow = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFB14D6B).copy(alpha = alpha),
                            Color(0xFFB14D6B).copy(alpha = alpha * 0.35f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, 0f),
                        radius = size.width * 0.95f
                    )
                    drawRect(brush = topGlow)
                }
        )
    }
}

