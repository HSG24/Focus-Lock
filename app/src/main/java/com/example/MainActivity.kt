package com.example

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.FocusOnboardingRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusWhatsNewRepository
import com.example.data.FocusXpRepository
import com.example.data.GitHubReleaseInfo
import com.example.data.GitHubUpdater
import com.example.data.NotificationBlockerRepository
import com.example.data.UpdateCheckResult
import com.example.data.UpdateUiState
import com.example.service.DynamicIslandManager
import com.example.service.LivePillManager
import com.example.service.ScheduleAlarmScheduler
import com.example.ui.components.BlockedSummaryBottomSheet
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.PillNavTab
import com.example.ui.components.UpdateBottomSheet
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.WhatsNewBottomSheet
import com.example.ui.screens.BackupRestoreScreen
import com.example.ui.screens.FirstInstallSetupScreen
import com.example.ui.screens.FocusHomeScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.LocalFocusTheme
import com.example.ui.theme.MyApplicationTheme
import com.example.widget.NothingFocusWidgetUpdater
import com.example.worker.DailyXpPenaltyWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

internal val sharedHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
}

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_SHOW_UNLOCK_SUMMARY = "extra_show_unlock_summary"
    }

    private val postNotificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (BuildConfig.ENABLE_LIVE_PILL) {
            LivePillManager.onSettingsChanged(this)
            if (granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
                !LivePillManager.canPostPromotedLiveUpdates(this)
            ) {
                LivePillManager.openNotificationPromotionSettings(this)
            }
        }
    }

    private fun requestLivePillNotificationsPermission() {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !LivePillManager.hasNotificationPermission(this)
        ) {
            postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            LivePillManager.openNotificationPromotionSettings(this)
        }
    }

    fun hasUsageStatsPermission(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun configureHighRefreshRate() {
        runCatching {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }
            var bestRefreshRate = 120f
            if (activeDisplay != null) {
                val currentMode = activeDisplay.mode
                val bestMode = activeDisplay.supportedModes
                    .filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                if (bestMode != null) {
                    bestRefreshRate = bestMode.refreshRate
                    val params = window.attributes
                    if (params.preferredDisplayModeId != bestMode.modeId ||
                        params.preferredRefreshRate != bestMode.refreshRate
                    ) {
                        params.preferredDisplayModeId = bestMode.modeId
                        params.preferredRefreshRate = bestMode.refreshRate
                        window.attributes = params
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.frameRateBoostOnTouchEnabled = true
                window.isFrameRatePowerSavingsBalanced = false
                window.decorView.requestedFrameRate = bestRefreshRate.coerceAtLeast(120f)
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        configureHighRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureHighRefreshRate()
        }
    }

    private fun presentUnlockSummary() {
        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            NotificationBlockerRepository.openLastSummarySheet(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_SHOW_UNLOCK_SUMMARY, false)) {
            intent.removeExtra(EXTRA_SHOW_UNLOCK_SUMMARY)
            presentUnlockSummary()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        configureHighRefreshRate()

        DynamicIslandManager.ensureInitialized(this)
        DynamicIslandManager.onDeviceOrLockUnlocked(this)
        DailyXpPenaltyWorker.scheduleMidnightCheck(this)
        ScheduleAlarmScheduler.syncAllAlarms(this)
        if (intent?.getBooleanExtra(EXTRA_SHOW_UNLOCK_SUMMARY, false) == true) {
            intent?.removeExtra(EXTRA_SHOW_UNLOCK_SUMMARY)
            presentUnlockSummary()
        }

        setContent {
            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current
            val coroutineScope = rememberCoroutineScope()

            val settingsState by FocusSettingsRepository.observe(this).collectAsStateWithLifecycle()
            val blockerState by NotificationBlockerRepository.observe(this).collectAsStateWithLifecycle()
            var showFirstInstallSetup by remember {
                mutableStateOf(FocusOnboardingRepository.shouldShowFirstInstallSetup(this))
            }
            var showShare by remember { mutableStateOf(false) }
            var showBackupRestore by remember { mutableStateOf(false) }

            // Foreground schedule watcher: runs only while Activity is STARTED so backgrounding burns zero wakeups
            LaunchedEffect(lifecycleOwner) {
                lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    while (true) {
                        ScheduleAlarmScheduler.triggerActiveScheduleIfDue(context)
                        DynamicIslandManager.refreshActiveScheduleWarning(context)
                        LivePillManager.refreshActiveScheduleWarning(context)
                        kotlinx.coroutines.delay(1_000L)
                    }
                }
            }
            var shareInitialDateMs by remember { mutableStateOf<Long?>(null) }

            // GitHub In-App Updater state
            var installedVersion by remember { mutableStateOf(GitHubUpdater.getInstalledVersion(context)) }
            var updateState by remember { mutableStateOf<UpdateUiState>(UpdateUiState.Idle) }
            var activeUpdateRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
            var showUpdateSheet by remember { mutableStateOf(false) }
            var awaitingInstallPermission by remember { mutableStateOf(false) }
            var showWhatsNewSheet by remember { mutableStateOf(false) }

            fun startApkDownload(release: GitHubReleaseInfo) {
                if (!GitHubUpdater.canRequestPackageInstalls(context)) {
                    awaitingInstallPermission = true
                    updateState = UpdateUiState.NeedsInstallPermission(release)
                    return
                }
                coroutineScope.launch {
                    updateState = UpdateUiState.Downloading(
                        release = release,
                        progress = 0f,
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes
                    )
                    GitHubUpdater.downloadApk(context, release) { progress, downloaded, total ->
                        updateState = UpdateUiState.Downloading(
                            release = release,
                            progress = progress,
                            downloadedBytes = downloaded,
                            totalBytes = total
                        )
                    }.onSuccess { apkFile ->
                        updateState = UpdateUiState.ReadyToInstall(release, apkFile)
                        GitHubUpdater.launchPackageInstaller(context, apkFile, release.tagName)
                            .onFailure { err ->
                                updateState = UpdateUiState.Error(
                                    message = err.message ?: "Could not open package installer.",
                                    release = release
                                )
                            }
                    }.onFailure { err ->
                        updateState = UpdateUiState.Error(
                            message = err.message ?: "APK download failed. Check your connection.",
                            release = release
                        )
                    }
                }
            }

            fun triggerUpdateCheck(silent: Boolean) {
                if (updateState is UpdateUiState.Checking || updateState is UpdateUiState.Downloading) return
                coroutineScope.launch {
                    val currentVer = GitHubUpdater.getInstalledVersion(context)
                    installedVersion = currentVer
                    if (!silent) {
                        updateState = UpdateUiState.Checking
                    }
                    when (val result = GitHubUpdater.checkForUpdates(currentVer)) {
                        is UpdateCheckResult.Available -> {
                            activeUpdateRelease = result.release
                            updateState = UpdateUiState.UpdateAvailable(result.release)
                            showUpdateSheet = true
                        }
                        is UpdateCheckResult.AlreadyLatest -> {
                            activeUpdateRelease = null
                            updateState = UpdateUiState.UpToDate(result.currentVersion)
                        }
                        is UpdateCheckResult.Failed -> {
                            if (!silent) {
                                updateState = UpdateUiState.Error(result.message)
                            }
                        }
                    }
                }
            }

            // Background startup: update check + What's New check + local-first stats sync + XP/penalty audit
            LaunchedEffect(Unit) {
                FocusStatsRepository.initialize(context)
                val initialVersion = GitHubUpdater.getInstalledVersion(context)
                installedVersion = initialVersion
                if (!showFirstInstallSetup && FocusWhatsNewRepository.shouldShowAutoWhatsNew(context, initialVersion)) {
                    showWhatsNewSheet = true
                }
                triggerUpdateCheck(silent = true)
                coroutineScope.launch(Dispatchers.IO) {
                    val sessions = runCatching {
                        FocusStatsRepository.fetchAuthoritativeSessions(context)
                    }.getOrDefault(FocusStatsRepository.getCachedSessions(context))
                    if (sessions.isNotEmpty()) {
                        val beforeXp = FocusXpRepository.getCurrent(context)
                        FocusXpRepository.syncWithRemoteSessions(
                            context = context,
                            sessions = sessions,
                            dailyGoalMinutes = settingsState.dailyGoalMinutes
                        )
                        val afterXp = FocusXpRepository.getCurrent(context)
                        DynamicIslandManager.evaluateAndEnqueueCelebrations(
                            context = context,
                            before = beforeXp,
                            after = afterXp,
                            dailyGoalMinutes = settingsState.dailyGoalMinutes
                        )
                    } else {
                        FocusXpRepository.evaluateMissedDailyGoals(
                            context = context,
                            dailyGoalMinutes = settingsState.dailyGoalMinutes
                        )
                    }
                    NothingFocusWidgetUpdater.updateAllWidgets(context)
                }
            }

            // Pre-decode app icon masks (or full-color icons when enabled) on Dispatchers.IO
            LaunchedEffect(settingsState.allowedApps, settingsState.useDefaultAppIcons) {
                FocusSettingsRepository.preloadAppIcons(
                    context = context,
                    apps = settingsState.allowedApps,
                    useDefaultIcons = settingsState.useDefaultAppIcons
                )
            }

            // Resume APK download automatically after granting unknown-sources permission
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        configureHighRefreshRate()
                        DynamicIslandManager.ensureInitialized(context)
                        DynamicIslandManager.onDeviceOrLockUnlocked(context)
                        ScheduleAlarmScheduler.syncAllAlarms(context)
                        DynamicIslandManager.refreshActiveScheduleWarning(context)
                        LivePillManager.refreshActiveScheduleWarning(context)
                        val resumedVersion = GitHubUpdater.getInstalledVersion(context)
                        installedVersion = resumedVersion
                        if (!showFirstInstallSetup && FocusWhatsNewRepository.shouldShowAutoWhatsNew(context, resumedVersion)) {
                            showWhatsNewSheet = true
                        }
                        if (awaitingInstallPermission) {
                            awaitingInstallPermission = false
                            val release = activeUpdateRelease
                            if (release != null && GitHubUpdater.canRequestPackageInstalls(context)) {
                                startApkDownload(release)
                            }
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val navTabs = remember {
                listOf(
                    PillNavTab(
                        label = "Focus",
                        selectedIcon = Icons.Filled.Lock,
                        unselectedIcon = Icons.Outlined.Lock,
                        testTag = "nav_home",
                        iconKind = com.example.ui.components.FocusNavIconKind.FOCUS
                    ),
                    PillNavTab(
                        label = "Schedule",
                        selectedIcon = Icons.Filled.Schedule,
                        unselectedIcon = Icons.Outlined.Schedule,
                        testTag = "nav_schedule",
                        iconKind = com.example.ui.components.FocusNavIconKind.SCHEDULE
                    ),
                    PillNavTab(
                        label = "Stats",
                        selectedIcon = Icons.Filled.Assessment,
                        unselectedIcon = Icons.Outlined.Assessment,
                        testTag = "nav_stats",
                        iconKind = com.example.ui.components.FocusNavIconKind.STATS
                    )
                )
            }

            val pagerState = rememberPagerState(initialPage = 0) { navTabs.size }
            var showSettings by remember { mutableStateOf(false) }

            BackHandler(
                enabled = !showFirstInstallSetup && !showShare && !showBackupRestore && (showSettings || pagerState.currentPage != 0)
            ) {
                if (showSettings) {
                    showSettings = false
                } else {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            page = 0,
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
            }

            val onOpenShareStats = remember {
                { dateMs: Long? ->
                    shareInitialDateMs = dateMs
                    showShare = true
                }
            }
            val onCloseShare = remember {
                { showShare = false }
            }
            val onCheckForUpdates = remember {
                { triggerUpdateCheck(silent = false) }
            }
            val onOpenUpdateSheet = remember {
                {
                    if (activeUpdateRelease != null) {
                        showUpdateSheet = true
                    }
                }
            }
            val pagerPositionProvider = remember(pagerState) {
                { pagerState.currentPage + pagerState.currentPageOffsetFraction }
            }
            val haptics = rememberFocusHaptics()
            val isUserDraggingPager by pagerState.interactionSource.collectIsDraggedAsState()
            var tapTargetPage by remember { mutableStateOf<Int?>(null) }
            var sawUserPagerDrag by remember { mutableStateOf(false) }

            LaunchedEffect(isUserDraggingPager) {
                if (isUserDraggingPager) {
                    tapTargetPage = null
                    sawUserPagerDrag = true
                }
            }

            LaunchedEffect(pagerState.isScrollInProgress, isUserDraggingPager) {
                if (!pagerState.isScrollInProgress && !isUserDraggingPager) {
                    sawUserPagerDrag = false
                }
            }

            // Fire strictly 1 haptic per real swipe tab switch (suppressed for tap or nav-bar scrub)
            LaunchedEffect(pagerState) {
                var lastTrackedPage = pagerState.currentPage
                snapshotFlow { pagerState.currentPage }
                    .distinctUntilChanged()
                    .collect { page ->
                        val switched = page != lastTrackedPage
                        lastTrackedPage = page
                        if (switched && sawUserPagerDrag && tapTargetPage == null && !showSettings) {
                            haptics.segment()
                        }
                    }
            }

            val effectiveSelectedTab = tapTargetPage ?: pagerState.currentPage
            val isLivePagerMotion = !showSettings && tapTargetPage == null && pagerState.isScrollInProgress

            val onSelectTab = remember(pagerState, coroutineScope) {
                { targetIndex: Int ->
                    val clampedTarget = targetIndex.coerceIn(0, navTabs.lastIndex)
                    if (showSettings) {
                        coroutineScope.launch {
                            if (pagerState.currentPage != clampedTarget) {
                                pagerState.scrollToPage(clampedTarget)
                            }
                            tapTargetPage = null
                            showSettings = false
                        }
                    } else {
                        val currentEffective = tapTargetPage ?: pagerState.currentPage
                        if (clampedTarget != currentEffective) {
                            tapTargetPage = clampedTarget
                            coroutineScope.launch {
                                try {
                                    pagerState.animateScrollToPage(
                                        page = clampedTarget,
                                        animationSpec = spring(
                                            dampingRatio = 0.86f,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    )
                                } finally {
                                    if (tapTargetPage == clampedTarget) {
                                        tapTargetPage = null
                                    }
                                }
                            }
                        }
                    }
                    Unit
                }
            }

            val onSelectSettings = remember {
                {
                    if (!showSettings) {
                        tapTargetPage = null
                        showSettings = true
                    }
                }
            }

            MyApplicationTheme(appTheme = settingsState.appTheme) {
                val palette = LocalFocusTheme.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(palette.background)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = pagerState,
                            userScrollEnabled = !showSettings,
                            beyondViewportPageCount = 1,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapAnimationSpec = spring(
                                    dampingRatio = 0.85f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ),
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            when (page) {
                                0 -> FocusHomeScreen()
                                1 -> ScheduleScreen(
                                    settingsState = settingsState
                                )
                                else -> StatsScreen(
                                    dailyGoalMinutes = settingsState.dailyGoalMinutes,
                                    onOpenShare = onOpenShareStats
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showSettings,
                            enter = fadeIn(
                                animationSpec = spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            ) + androidx.compose.animation.slideInHorizontally(
                                animationSpec = spring(
                                    dampingRatio = 0.86f,
                                    stiffness = Spring.StiffnessMediumLow
                                ),
                                initialOffsetX = { it / 14 }
                            ),
                            exit = fadeOut(
                                animationSpec = spring(
                                    dampingRatio = 0.90f,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + androidx.compose.animation.slideOutHorizontally(
                                animationSpec = spring(
                                    dampingRatio = 0.90f,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                targetOffsetX = { it / 14 }
                            )
                        ) {
                            SettingsScreen(
                                settingsState = settingsState,
                                installedVersion = installedVersion,
                                updateUiState = updateState,
                                onCheckForUpdates = onCheckForUpdates,
                                onOpenUpdateSheet = onOpenUpdateSheet,
                                onOpenWhatsNew = { showWhatsNewSheet = true },
                                onOpenBackupRestore = { showBackupRestore = true },
                                onRequestPostNotifications = ::requestLivePillNotificationsPermission
                            )
                        }

                        FloatingPillBottomBar(
                            tabs = navTabs,
                            selectedIndex = effectiveSelectedTab,
                            pagerPositionProvider = pagerPositionProvider,
                            onSelectTab = onSelectTab,
                            isSettingsSelected = showSettings,
                            onSelectSettings = onSelectSettings,
                            isPagerDragged = isLivePagerMotion,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }

                    AnimatedVisibility(
                        visible = showShare,
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            initialOffsetY = { it / 6 }
                        ) + fadeIn(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                        exit = slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            targetOffsetY = { it / 6 }
                        ) + fadeOut(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    ) {
                        ShareScreen(
                            settingsState = settingsState,
                            initialDateMs = shareInitialDateMs,
                            onBack = onCloseShare
                        )
                    }

                    val sheetRelease = activeUpdateRelease
                    if (showUpdateSheet && sheetRelease != null) {
                        UpdateBottomSheet(
                            installedVersion = installedVersion,
                            updateState = updateState,
                            release = sheetRelease,
                            onUpdateNow = {
                                if (GitHubUpdater.canRequestPackageInstalls(context)) {
                                    startApkDownload(sheetRelease)
                                } else {
                                    awaitingInstallPermission = true
                                    updateState = UpdateUiState.NeedsInstallPermission(sheetRelease)
                                    GitHubUpdater.openUnknownAppSourcesSettings(context)
                                }
                            },
                            onOpenInstallPermission = {
                                awaitingInstallPermission = true
                                GitHubUpdater.openUnknownAppSourcesSettings(context)
                            },
                            onInstallDownloaded = {
                                val ready = updateState as? UpdateUiState.ReadyToInstall
                                if (ready != null) {
                                    GitHubUpdater.launchPackageInstaller(context, ready.apkFile, sheetRelease.tagName)
                                        .onFailure { err ->
                                            updateState = UpdateUiState.Error(
                                                message = err.message ?: "Could not launch installer.",
                                                release = sheetRelease
                                            )
                                        }
                                } else {
                                    startApkDownload(sheetRelease)
                                }
                            },
                            onDismiss = {
                                showUpdateSheet = false
                            }
                        )
                    }

                    if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER && blockerState.showSummarySheet) {
                        BlockedSummaryBottomSheet(
                            blockerState = blockerState,
                            onDoneClearLog = {
                                NotificationBlockerRepository.clearSummaryLog(context)
                            },
                            onDismiss = {
                                NotificationBlockerRepository.dismissSummarySheet(context)
                            }
                        )
                    }

                    if (showWhatsNewSheet && !showUpdateSheet && !showFirstInstallSetup) {
                        WhatsNewBottomSheet(
                            installedVersion = installedVersion,
                            onDismiss = {
                                showWhatsNewSheet = false
                                FocusWhatsNewRepository.markWhatsNewSeen(
                                    context = context,
                                    installedVersionName = installedVersion
                                )
                            }
                        )
                    }

                    if (showFirstInstallSetup) {
                        FirstInstallSetupScreen(
                            settingsState = settingsState,
                            onOpenRestoreBackup = { showBackupRestore = true },
                            onRequestPostNotifications = ::requestLivePillNotificationsPermission,
                            onCompleteSetup = {
                                FocusOnboardingRepository.markSetupCompleted(context)
                                FocusWhatsNewRepository.markWhatsNewSeen(
                                    context = context,
                                    installedVersionName = installedVersion
                                )
                                showFirstInstallSetup = false
                                if (BuildConfig.ENABLE_LIVE_PILL &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !LivePillManager.hasNotificationPermission(context) &&
                                    settingsState.livePillEnabled
                                ) {
                                    postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = showBackupRestore,
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            initialOffsetY = { it / 6 }
                        ) + fadeIn(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                        exit = slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            targetOffsetY = { it / 6 }
                        ) + fadeOut(
                            animationSpec = spring(
                                dampingRatio = 0.85f,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    ) {
                        BackupRestoreScreen(
                            onBack = { showBackupRestore = false },
                            onRestoreApplied = {
                                if (showFirstInstallSetup) {
                                    FocusOnboardingRepository.markSetupCompleted(context)
                                    FocusWhatsNewRepository.markWhatsNewSeen(
                                        context = context,
                                        installedVersionName = installedVersion
                                    )
                                    showFirstInstallSetup = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Immutable
data class Session(
    val startTime: Long,
    val duration: Long,
    val subjectId: String? = null,
    val subjectName: String? = null,
    val subjectColorHex: Long? = null,
    val segments: List<com.example.data.SessionSubjectSegment> = emptyList()
)

suspend fun fetchAllSessions(): List<Session> {
    return FocusStatsRepository.fetchAuthoritativeSessions()
}

fun isSameDay(timeMillis: Long, calendar: Calendar): Boolean {
    val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
    return cal.get(Calendar.YEAR) == calendar.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == calendar.get(Calendar.DAY_OF_YEAR)
}

fun getFormattedDate(calendar: Calendar): String {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DATE, -1) }

    return when {
        isSameDayCalendar(calendar, today) -> "Today"
        isSameDayCalendar(calendar, yesterday) -> "Yesterday"
        else -> {
            val sdf = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
            sdf.format(calendar.time)
        }
    }
}

fun isSameDayCalendar(cal1: Calendar, cal2: Calendar): Boolean {
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

fun formatDurationMinutes(timeInMs: Long): String {
    val minutes = timeInMs / (1000 * 60)
    val seconds = (timeInMs % (1000 * 60)) / 1000
    return if (minutes > 0) "${minutes}m" else "${seconds}s"
}

fun calculateStreak(allSessions: List<Session>): Int {
    if (allSessions.isEmpty()) return 0
    val uniqueDays = allSessions.map {
        val cal = Calendar.getInstance().apply { timeInMillis = it.startTime }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }.distinct().sortedDescending()

    if (uniqueDays.isEmpty()) return 0

    var streak = 0
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayMs = todayCal.timeInMillis
    val yesterdayMs = todayCal.apply { add(Calendar.DATE, -1) }.timeInMillis

    val latestDay = uniqueDays.first()
    if (latestDay != todayMs && latestDay != yesterdayMs) {
        return 0
    }

    var currentCheck = latestDay
    for (day in uniqueDays) {
        if (day == currentCheck) {
            streak++
            val checkCal = Calendar.getInstance().apply { timeInMillis = currentCheck }
            checkCal.add(Calendar.DATE, -1)
            currentCheck = checkCal.timeInMillis
        } else {
            break
        }
    }
    return streak
}

fun calculateMaxStreak(allSessions: List<Session>): Int {
    if (allSessions.isEmpty()) return 0
    val uniqueDays = allSessions.map {
        val cal = Calendar.getInstance().apply { timeInMillis = it.startTime }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.timeInMillis
    }.distinct().sorted()

    if (uniqueDays.isEmpty()) return 0

    var maxStreak = 1
    var currentStreak = 1

    val calPrev = Calendar.getInstance()
    val calCurr = Calendar.getInstance()

    for (i in 1 until uniqueDays.size) {
        calPrev.timeInMillis = uniqueDays[i - 1]
        calCurr.timeInMillis = uniqueDays[i]

        calPrev.add(Calendar.DATE, 1)
        if (isSameDayCalendar(calPrev, calCurr)) {
            currentStreak++
        } else {
            if (currentStreak > maxStreak) {
                maxStreak = currentStreak
            }
            currentStreak = 1
        }
    }
    if (currentStreak > maxStreak) {
        maxStreak = currentStreak
    }
    return maxStreak
}
