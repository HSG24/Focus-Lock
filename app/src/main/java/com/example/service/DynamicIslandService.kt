package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.DynamicIslandCoexistenceMode
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.NotificationBlockerRepository
import com.example.LockService
import com.example.ui.components.DynamicIslandDimensions
import com.example.ui.components.DynamicIslandOverlayRoot
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

class DynamicIslandService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    companion object {
        const val ACTION_SYNC = "com.example.action.DYNAMIC_ISLAND_SYNC"
        const val ACTION_STOP = "com.example.action.DYNAMIC_ISLAND_STOP"

        private const val CHANNEL_ID = "focus_dynamic_island_channel"
        private const val NOTIF_ID = 42
        private const val ALIGNMENT_GUIDE_AUTO_HIDE_MS = 4_500L
        private const val COEXISTENCE_POLL_MS = 250L
        const val COEXISTENCE_STACK_OFFSET_DP = 44

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var isForegroundStarted: Boolean = false
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val _viewModelStore = ViewModelStore()

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = _viewModelStore

    private val serviceJob = SupervisorJob()
    private val mainScope = CoroutineScope(serviceJob + Dispatchers.Main.immediate)

    private var windowManager: WindowManager? = null
    private var attachedWindowManager: WindowManager? = null
    private var usingAccessibilityOverlay: Boolean = false
    private var overlayContainer: IslandOverlayContainer? = null
    private var composeView: ComposeView? = null
    private var lastAppliedSignature: String? = null
    private var lastAppliedExpanded: Boolean? = null
    private var lastStartId: Int = -1
    private var activeSplitResult = DynamicIslandManager.CoexistenceSplitResult(useSplitBubble = false)
    private val isSplitBubbleFlow = MutableStateFlow(false)
    private val expandedAnchorTopDpFlow = MutableStateFlow(52f)
    private var lastMeasuredSmallBottomDp: Float? = null

    private var observerJob: Job? = null
    private var celebrationAutoHideJob: Job? = null
    private var alignmentGuideAutoHideJob: Job? = null
    private var warningRefreshJob: Job? = null
    private var coexistenceWatchJob: Job? = null
    private var lastCelebrationKey: String? = null
    private var lastAlignmentGuideToken: Long = -1L
    private var unlockReceiver: BroadcastReceiver? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        isRunning = true
        isForegroundStarted = false
        DynamicIslandManager.ensureInitialized(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        registerUnlockReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        createNotificationChannel()
        val notification = buildServiceNotification()
        val promoted = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIF_ID,
                    notification,
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    } else {
                        0
                    }
                )
            } else {
                startForeground(NOTIF_ID, notification)
            }
            true
        }.getOrDefault(false)

        DynamicIslandManager.serviceStartPending = false
        isForegroundStarted = promoted
        if (!promoted) {
            shutdownService(force = true)
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_STOP) {
            shutdownService(force = true)
            return START_NOT_STICKY
        }

        DynamicIslandManager.ensureInitialized(this)
        if (!canAttachAnyOverlay()) {
            shutdownService(force = true)
            return START_NOT_STICKY
        }

        if (lifecycleRegistry.currentState == Lifecycle.State.CREATED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        startStateObservers()
        applyCurrentState(
            DynamicIslandManager.uiState.value,
            FocusSettingsRepository.getCurrent(this)
        )
        return START_STICKY
    }

    private fun canAttachAnyOverlay(): Boolean {
        return FocusPowerBlockerAccessibilityService.activeInstance != null ||
            runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)
    }

    private fun startStateObservers() {
        if (observerJob?.isActive == true) return
        observerJob = mainScope.launch {
            combine(
                DynamicIslandManager.uiState,
                FocusSettingsRepository.observe(this@DynamicIslandService),
                FocusPowerBlockerAccessibilityService.isConnectedFlow,
                FocusPowerBlockerAccessibilityService.windowsChangedTickFlow
            ) { islandState, settingsState, _, _ ->
                islandState to settingsState
            }.collect { (islandState, settingsState) ->
                applyCurrentState(islandState, settingsState)
            }
        }
    }

    private fun getOwnOverlayScreenRect(): Rect? {
        val container = overlayContainer ?: return null
        if (!container.isAttachedToWindow || container.width <= 0 || container.height <= 0) return null
        val loc = IntArray(2)
        return runCatching {
            container.getLocationOnScreen(loc)
            Rect(loc[0], loc[1], loc[0] + container.width, loc[1] + container.height)
        }.getOrNull()
    }

    /**
     * Exact screen rectangle where Focus Lock's normal full-width pill wants to sit at the
     * user's configured Horizontal/Vertical/Width/Height position.
     */
    private fun getDesiredNormalCutoutScreenRect(settings: FocusSettingsState): Rect {
        val (screenW, _) = getScreenBounds()
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val screenWidthDp = (screenW / density).coerceAtLeast(300f)
        val pillWidthPx = DynamicIslandDimensions.pillWidthDp(settings.dynamicIslandScale, screenWidthDp) * density
        val pillHeightPx = DynamicIslandDimensions.pillHeightDp(settings.dynamicIslandHeightDp) * density
        val marginPx = 8f * density
        val centerStartX = (screenW - pillWidthPx) * 0.5f
        val availableShift = (centerStartX - marginPx).coerceAtLeast(0f)
        val leftPx = (centerStartX + settings.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * availableShift)
            .coerceIn(marginPx, (screenW - pillWidthPx - marginPx).coerceAtLeast(marginPx))
            .roundToInt()

        // Use live screen Y if currently attached (same Y row whether normal or split!)
        val ownRect = getOwnOverlayScreenRect()
        val topPx = ownRect?.top
            ?: (settings.dynamicIslandTopOffsetDp * density).roundToInt().coerceAtLeast(0)
        return Rect(
            leftPx,
            topPx,
            leftPx + pillWidthPx.roundToInt(),
            topPx + pillHeightPx.roundToInt()
        )
    }

    private fun evaluateCurrentSplit(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ): DynamicIslandManager.CoexistenceSplitResult {
        if (islandState.alignmentGuideActive) {
            return if (settings.dynamicIslandCoexistenceMode == DynamicIslandCoexistenceMode.ALWAYS_BELOW) {
                DynamicIslandManager.CoexistenceSplitResult(useSplitBubble = true)
            } else {
                DynamicIslandManager.CoexistenceSplitResult(useSplitBubble = false)
            }
        }
        return DynamicIslandManager.evaluateCoexistenceSplit(
            context = this,
            settings = settings,
            ownOverlayScreenRect = getOwnOverlayScreenRect(),
            desiredCutoutRect = getDesiredNormalCutoutScreenRect(settings)
        )
    }

    private fun applyCurrentState(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ) {
        if (!canAttachAnyOverlay() || (!islandState.hasVisibleIsland && islandState.pendingCelebrationsCount == 0)) {
            shutdownService(force = false)
            return
        }

        if (!islandState.hasVisibleIsland) {
            removeOverlayView()
            coexistenceWatchJob?.cancel()
            coexistenceWatchJob = null
            return
        }

        // If Accessibility service connected or disconnected while attached, seamlessly upgrade or
        // fall back the WindowManager layer so cutout clicks work above the Android status bar.
        val wantAccessibilityOverlay = FocusPowerBlockerAccessibilityService.activeInstance != null
        if (overlayContainer != null && usingAccessibilityOverlay != wantAccessibilityOverlay) {
            removeOverlayView()
        }

        activeSplitResult = evaluateCurrentSplit(islandState, settings)
        isSplitBubbleFlow.value = activeSplitResult.useSplitBubble

        if (!islandState.isExpanded) {
            captureSmallPillBottomAnchor(settings)
        }
        expandedAnchorTopDpFlow.value = computeExpandedAnchorTopDp(settings)
        ensureOverlayAttached(islandState, settings)
        updateWindowLayoutParams(islandState, settings)

        // Watch external hotspot/media/other-island activity in AUTO_STACK or ALWAYS_BELOW mode
        // so Focus Lock detaches horizontally into a sleek iOS Side Satellite Bubble beside any
        // active island and snaps straight back to center the moment it disappears.
        val shouldPollCoexistence = !islandState.isExpanded &&
            (settings.dynamicIslandCoexistenceMode == DynamicIslandCoexistenceMode.AUTO_STACK ||
                settings.dynamicIslandCoexistenceMode == DynamicIslandCoexistenceMode.ALWAYS_BELOW)
        if (shouldPollCoexistence) {
            if (coexistenceWatchJob?.isActive != true) {
                coexistenceWatchJob = mainScope.launch {
                    while (isActive) {
                        delay(COEXISTENCE_POLL_MS)
                        val curSettings = FocusSettingsRepository.getCurrent(this@DynamicIslandService)
                        val curState = DynamicIslandManager.uiState.value
                        if (!curState.hasVisibleIsland || curState.isExpanded) continue
                        val nextSplit = evaluateCurrentSplit(curState, curSettings)
                        val splitChanged = nextSplit.useSplitBubble != activeSplitResult.useSplitBubble ||
                            ((nextSplit.otherIslandBounds?.rightPx ?: -1) / 6) != ((activeSplitResult.otherIslandBounds?.rightPx ?: -1) / 6) ||
                            ((nextSplit.otherIslandBounds?.leftPx ?: -1) / 6) != ((activeSplitResult.otherIslandBounds?.leftPx ?: -1) / 6)
                        if (splitChanged) {
                            activeSplitResult = nextSplit
                            isSplitBubbleFlow.value = nextSplit.useSplitBubble
                            updateWindowLayoutParams(curState, curSettings)
                            captureSmallPillBottomAnchor(curSettings)
                            expandedAnchorTopDpFlow.value = computeExpandedAnchorTopDp(curSettings)
                        }
                    }
                }
            }
        } else {
            coexistenceWatchJob?.cancel()
            coexistenceWatchJob = null
        }

        // Auto-hide white-with-black-outline alignment guide shortly after user stops adjusting
        if (islandState.alignmentGuideActive) {
            if (lastAlignmentGuideToken != islandState.alignmentGuideToken || alignmentGuideAutoHideJob?.isActive != true) {
                lastAlignmentGuideToken = islandState.alignmentGuideToken
                alignmentGuideAutoHideJob?.cancel()
                alignmentGuideAutoHideJob = mainScope.launch {
                    delay(ALIGNMENT_GUIDE_AUTO_HIDE_MS)
                    DynamicIslandManager.hideAlignmentGuide(this@DynamicIslandService)
                }
            }
        } else {
            lastAlignmentGuideToken = -1L
            alignmentGuideAutoHideJob?.cancel()
            alignmentGuideAutoHideJob = null
        }

        // Celebration auto-dismiss timer (paused if user tapped to expand into Large Island)
        val activeKind = islandState.activeKind
        val celebration = islandState.activeCelebration
        if (activeKind == ActiveIslandKind.CELEBRATION && celebration != null && !islandState.isExpanded) {
            val key = "${celebration.id}:${settings.dynamicIslandCelebrationDurationSec}"
            if (lastCelebrationKey != key || celebrationAutoHideJob?.isActive != true) {
                lastCelebrationKey = key
                celebrationAutoHideJob?.cancel()
                val durationMs = settings.dynamicIslandCelebrationDurationSec.coerceIn(3, 15) * 1000L
                celebrationAutoHideJob = mainScope.launch {
                    delay(durationMs)
                    DynamicIslandManager.dismissActiveCelebration(this@DynamicIslandService)
                }
            }
        } else {
            lastCelebrationKey = null
            celebrationAutoHideJob?.cancel()
            celebrationAutoHideJob = null
        }

        // Schedule warning auto-expiry & exact-second lock trigger when countdown reaches 0
        if (islandState.scheduleWarning != null) {
            if (warningRefreshJob?.isActive != true) {
                warningRefreshJob = mainScope.launch {
                    while (isActive) {
                        delay(1_000L)
                        ScheduleAlarmScheduler.triggerActiveScheduleIfDue(this@DynamicIslandService)
                        DynamicIslandManager.refreshActiveScheduleWarning(this@DynamicIslandService)
                        if (DynamicIslandManager.uiState.value.scheduleWarning == null) break
                    }
                }
            }
        } else {
            warningRefreshJob?.cancel()
            warningRefreshJob = null
        }
    }

    private fun buildLayoutSignature(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ): String {
        val isGuide = !islandState.isExpanded && islandState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE
        val split = activeSplitResult.useSplitBubble
        val otherLeftBucket = (activeSplitResult.otherIslandBounds?.leftPx ?: -1) / 6
        val otherRightBucket = (activeSplitResult.otherIslandBounds?.rightPx ?: -1) / 6
        return "${islandState.isExpanded}|${islandState.activeKind}|$isGuide|$usingAccessibilityOverlay|$split|$otherLeftBucket|$otherRightBucket|${settings.dynamicIslandOffsetXFraction}|${settings.dynamicIslandTopOffsetDp}|${settings.dynamicIslandScale}|${settings.dynamicIslandHeightDp}"
    }

    private fun ensureOverlayAttached(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ) {
        if (overlayContainer != null) return
        val fallbackWm = windowManager ?: return

        val cView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@DynamicIslandService)
            setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
            setViewTreeViewModelStoreOwner(this@DynamicIslandService)
            setContent {
                val uiState by DynamicIslandManager.uiState.collectAsState()
                val currentSettings by FocusSettingsRepository.observe(this@DynamicIslandService).collectAsState()
                val blockerState by NotificationBlockerRepository.observe(this@DynamicIslandService).collectAsState()
                val expandedAnchorTopDp by expandedAnchorTopDpFlow.collectAsState()
                val isSplitBubble by isSplitBubbleFlow.collectAsState()

                MyApplicationTheme(appTheme = currentSettings.appTheme) {
                    DynamicIslandOverlayRoot(
                        uiState = uiState,
                        settings = currentSettings,
                        blockerState = blockerState,
                        expandedTopAnchorDp = expandedAnchorTopDp,
                        isSplitBubble = isSplitBubble,
                        onIslandClick = {
                            DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                        },
                        onOutsideClick = {
                            DynamicIslandManager.handleOutsideScrimClick(this@DynamicIslandService)
                        },
                        onStartScheduleNow = {
                            DynamicIslandManager.triggerStartScheduleEarlyFromWarning(this@DynamicIslandService)
                        },
                        onDismissNotificationSummary = {
                            DynamicIslandManager.dismissNotificationSummary(this@DynamicIslandService)
                        },
                        onDismissCelebration = {
                            DynamicIslandManager.dismissActiveCelebration(this@DynamicIslandService)
                        },
                        onReturnToLock = {
                            DynamicIslandManager.returnToFocusLockScreen(this@DynamicIslandService)
                        }
                    )
                }
            }
        }

        // CRITICAL: Attach ViewTree owners on the WindowManager root container as well as ComposeView
        // because Jetpack Compose's WindowRecomposer resolves LifecycleOwner from the window root view.
        val container = IslandOverlayContainer(this).apply {
            setViewTreeLifecycleOwner(this@DynamicIslandService)
            setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
            setViewTreeViewModelStoreOwner(this@DynamicIslandService)
            addView(
                cView,
                FrameLayout.LayoutParams(
                    if (islandState.isExpanded) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT,
                    if (islandState.isExpanded) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }

        // Prefer TYPE_ACCESSIBILITY_OVERLAY via the live AccessibilityService WindowManager so the
        // Dynamic Island sits ABOVE SystemUI's Status Bar and receives 100% of cutout taps.
        val a11yService = FocusPowerBlockerAccessibilityService.activeInstance
        var attached = false
        if (a11yService != null) {
            val a11yWm = runCatching {
                a11yService.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            }.getOrNull()
            if (a11yWm != null) {
                val a11yParams = buildWindowParams(islandState, settings, useAccessibilityType = true)
                attached = runCatching {
                    a11yWm.addView(container, a11yParams)
                    attachedWindowManager = a11yWm
                    usingAccessibilityOverlay = true
                    true
                }.getOrDefault(false)
            }
        }

        if (!attached && runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)) {
            val appOverlayParams = buildWindowParams(islandState, settings, useAccessibilityType = false)
            attached = runCatching {
                fallbackWm.addView(container, appOverlayParams)
                attachedWindowManager = fallbackWm
                usingAccessibilityOverlay = false
                true
            }.getOrDefault(false)
        }

        if (attached) {
            overlayContainer = container
            composeView = cView
            lastAppliedSignature = buildLayoutSignature(islandState, settings)
            lastAppliedExpanded = islandState.isExpanded
        }
    }

    private fun updateWindowLayoutParams(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ) {
        val container = overlayContainer ?: return
        val cView = composeView ?: return
        val wm = attachedWindowManager ?: windowManager ?: return

        val sig = buildLayoutSignature(islandState, settings)
        if (sig == lastAppliedSignature) return
        lastAppliedSignature = sig

        val params = buildWindowParams(islandState, settings, useAccessibilityType = usingAccessibilityOverlay)
        if (lastAppliedExpanded != islandState.isExpanded) {
            lastAppliedExpanded = islandState.isExpanded
            cView.layoutParams = FrameLayout.LayoutParams(
                if (islandState.isExpanded) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT,
                if (islandState.isExpanded) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        runCatching {
            wm.updateViewLayout(container, params)
        }
    }

    private fun buildWindowParams(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState,
        useAccessibilityType: Boolean
    ): WindowManager.LayoutParams {
        val (screenW, _) = getScreenBounds()
        val density = resources.displayMetrics.density
        val screenWidthDp = (screenW / density).coerceAtLeast(300f)
        val overlayType = if (useAccessibilityType) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = if (islandState.isExpanded) {
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
        } else {
            val isGuide = islandState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE
            val isSplit = activeSplitResult.useSplitBubble
            val apronHPx = if (isGuide) 0f else DynamicIslandDimensions.SMALL_TOUCH_APRON_H_DP * density
            val marginPx = 8f * density

            val visibleStartX = if (isSplit) {
                val bubbleWidthDp = DynamicIslandDimensions.splitBubbleWidthDp(
                    islandState.activeKind,
                    settings.dynamicIslandHeightDp
                )
                val bubbleWidthPx = bubbleWidthDp * density
                val gapPx = 8f * density
                val maxStartX = (screenW - bubbleWidthPx - marginPx).coerceAtLeast(marginPx)
                val otherBounds = activeSplitResult.otherIslandBounds
                if (otherBounds != null) {
                    val rightCandidate = otherBounds.rightPx + gapPx
                    val leftCandidate = otherBounds.leftPx - bubbleWidthPx - gapPx
                    when {
                        rightCandidate <= maxStartX -> rightCandidate
                        leftCandidate >= marginPx -> leftCandidate
                        else -> rightCandidate.coerceIn(marginPx, maxStartX)
                    }
                } else {
                    // Dock neatly beside the centered cutout pill on the exact same row
                    val normalPillWidthPx = DynamicIslandDimensions.pillWidthDp(
                        settings.dynamicIslandScale,
                        screenWidthDp
                    ) * density
                    val refWidthPx = max(normalPillWidthPx, 152f * density)
                    val refCenterStartX = (screenW - refWidthPx) * 0.5f
                    val refShift = (refCenterStartX - marginPx).coerceAtLeast(0f)
                    val refLeftX = (refCenterStartX + settings.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * refShift)
                        .coerceIn(marginPx, (screenW - refWidthPx - marginPx).coerceAtLeast(marginPx))
                    val refRightX = refLeftX + refWidthPx
                    val preferLeft = settings.dynamicIslandOffsetXFraction > 0.25f
                    val rightCandidate = refRightX + gapPx
                    val leftCandidate = refLeftX - bubbleWidthPx - gapPx
                    if (preferLeft) {
                        if (leftCandidate >= marginPx) leftCandidate else rightCandidate.coerceIn(marginPx, maxStartX)
                    } else {
                        if (rightCandidate <= maxStartX) rightCandidate else leftCandidate.coerceIn(marginPx, maxStartX)
                    }
                }
            } else {
                val pillWidthDp = DynamicIslandDimensions.pillWidthDp(settings.dynamicIslandScale, screenWidthDp)
                val pillWidthPx = pillWidthDp * density
                val centerStartX = (screenW - pillWidthPx) * 0.5f
                val availableShift = (centerStartX - marginPx).coerceAtLeast(0f)
                (centerStartX + settings.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * availableShift)
                    .coerceIn(marginPx, (screenW - pillWidthPx - marginPx).coerceAtLeast(marginPx))
            }

            val windowX = (visibleStartX - apronHPx).roundToInt().coerceAtLeast(0)
            // ALWAYS stays on the exact status-bar cutout row — zero vertical screen bloat!
            val windowY = (settings.dynamicIslandTopOffsetDp * density).roundToInt()

            var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            if (isGuide) {
                flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            }
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                flags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = windowX
                y = windowY
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params.fitInsetsTypes = 0
            params.fitInsetsSides = 0
            params.isFitInsetsIgnoringVisibility = true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        applyHighRefreshRate(params)
        return params
    }

    private fun captureSmallPillBottomAnchor(settings: FocusSettingsState) {
        val container = overlayContainer ?: return
        if (!container.isAttachedToWindow) return
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val loc = IntArray(2)
        runCatching {
            container.getLocationOnScreen(loc)
            val topScreenDp = loc[1] / density
            val pillHeightDp = DynamicIslandDimensions.pillHeightDp(settings.dynamicIslandHeightDp)
            lastMeasuredSmallBottomDp = topScreenDp + pillHeightDp
        }
    }

    private fun getHardwareCutoutBottomDp(): Float {
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val wm = windowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val cutoutBottomPx = runCatching {
                wm.currentWindowMetrics.windowInsets.displayCutout?.boundingRectTop?.bottom ?: 0
            }.getOrDefault(0)
            if (cutoutBottomPx > 0) {
                return cutoutBottomPx / density
            }
        }
        val statusBarResId = resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarPx = if (statusBarResId > 0) resources.getDimensionPixelSize(statusBarResId) else 0
        return if (statusBarPx > 0) (statusBarPx / density) else 34f
    }

    private fun computeExpandedAnchorTopDp(settings: FocusSettingsState): Float {
        val cutoutBottom = getHardwareCutoutBottomDp()
        val pillHeightDp = DynamicIslandDimensions.pillHeightDp(settings.dynamicIslandHeightDp)
        val fallbackBottom = (settings.dynamicIslandTopOffsetDp + pillHeightDp)
            .coerceAtLeast(cutoutBottom)
        val smallBottom = lastMeasuredSmallBottomDp ?: fallbackBottom
        return (max(smallBottom, cutoutBottom) + 10f).coerceIn(36f, 140f)
    }

    /**
     * Native FrameLayout wrapper that claims the full tap gesture on the compact Small Island pill
     * so every interactive island (Notification Summary, Schedule Timer, Essential App Mode,
     * Celebrations, Live Preview) responds reliably on first tap, while forwarding all expanded
     * Large Island gestures directly to Compose.
     */
    private inner class IslandOverlayContainer(context: Context) : FrameLayout(context) {
        private val maxTapDistancePx = ViewConfiguration.get(context).scaledTouchSlop * 2.5f
        private var downX = 0f
        private var downY = 0f
        private var downTimeMs = 0L
        private var trackingSmallTap = false

        private fun isInteractiveSmallIsland(): Boolean {
            val state = DynamicIslandManager.uiState.value
            return !state.isExpanded &&
                state.activeKind != ActiveIslandKind.NONE &&
                state.activeKind != ActiveIslandKind.ALIGNMENT_GUIDE
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (!isInteractiveSmallIsland()) {
                trackingSmallTap = false
                return false
            }
            if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
                downX = ev.rawX
                downY = ev.rawY
                downTimeMs = System.currentTimeMillis()
                trackingSmallTap = true
                return true
            }
            return false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!isInteractiveSmallIsland()) {
                trackingSmallTap = false
                return super.onTouchEvent(event)
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    downTimeMs = System.currentTimeMillis()
                    trackingSmallTap = true
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (trackingSmallTap) {
                        trackingSmallTap = false
                        val dist = hypot((event.rawX - downX).toDouble(), (event.rawY - downY).toDouble())
                        val dt = System.currentTimeMillis() - downTimeMs
                        if (dist <= maxTapDistancePx && dt <= 700L) {
                            val curSettings = FocusSettingsRepository.getCurrent(this@DynamicIslandService)
                            captureSmallPillBottomAnchor(curSettings)
                            expandedAnchorTopDpFlow.value = computeExpandedAnchorTopDp(curSettings)
                            runCatching { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }
                            DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                            performClick()
                            return true
                        }
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    trackingSmallTap = false
                    return false
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    private fun applyHighRefreshRate(params: WindowManager.LayoutParams) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val dm = getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val display = dm?.getDisplay(Display.DEFAULT_DISPLAY) ?: return
                val currentMode = display.mode
                val bestMode = display.supportedModes
                    .filter {
                        it.physicalWidth == currentMode.physicalWidth &&
                            it.physicalHeight == currentMode.physicalHeight
                    }
                    .maxByOrNull { it.refreshRate }
                    ?: display.supportedModes.maxByOrNull { it.refreshRate }
                if (bestMode != null) {
                    params.preferredDisplayModeId = bestMode.modeId
                    params.preferredRefreshRate = bestMode.refreshRate
                }
            }
        }
    }

    private fun getScreenBounds(): Pair<Int, Int> {
        val wm = windowManager ?: return 1080 to 2400
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.currentWindowMetrics.bounds
            bounds.width().coerceAtLeast(1) to bounds.height().coerceAtLeast(1)
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay?.getRealMetrics(dm)
            (dm.widthPixels.takeIf { it > 0 } ?: 1080) to (dm.heightPixels.takeIf { it > 0 } ?: 2400)
        }
    }

    private fun registerUnlockReceiver() {
        if (unlockReceiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (!LockService.isRunning && !LockService.isShowingSuccessOverlay) {
                    DynamicIslandManager.onDeviceOrLockUnlocked(this@DynamicIslandService)
                    DynamicIslandManager.refreshActiveScheduleWarning(this@DynamicIslandService)
                }
            }
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        unlockReceiver = receiver
    }

    private fun unregisterUnlockReceiver() {
        unlockReceiver?.let { runCatching { unregisterReceiver(it) } }
        unlockReceiver = null
    }

    private fun removeOverlayView() {
        lastAppliedSignature = null
        lastAppliedExpanded = null
        composeView?.let { runCatching { it.disposeComposition() } }
        val wm = attachedWindowManager ?: windowManager
        overlayContainer?.let { container ->
            runCatching { wm?.removeViewImmediate(container) }
        }
        overlayContainer = null
        composeView = null
        attachedWindowManager = null
        usingAccessibilityOverlay = false
    }

    private fun shutdownService(force: Boolean) {
        if (!force) {
            val latest = DynamicIslandManager.uiState.value
            if (latest.hasVisibleIsland || latest.pendingCelebrationsCount > 0) {
                return
            }
        }
        coexistenceWatchJob?.cancel()
        coexistenceWatchJob = null
        alignmentGuideAutoHideJob?.cancel()
        alignmentGuideAutoHideJob = null
        celebrationAutoHideJob?.cancel()
        celebrationAutoHideJob = null
        warningRefreshJob?.cancel()
        warningRefreshJob = null
        observerJob?.cancel()
        observerJob = null
        removeOverlayView()
        isForegroundStarted = false
        DynamicIslandManager.serviceStartPending = false
        @Suppress("DEPRECATION")
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                stopForeground(true)
            }
        }
        if (lastStartId > 0) {
            stopSelfResult(lastStartId)
        } else {
            stopSelf()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        isRunning = false
        isForegroundStarted = false
        DynamicIslandManager.serviceStartPending = false
        unregisterUnlockReceiver()
        coexistenceWatchJob?.cancel()
        alignmentGuideAutoHideJob?.cancel()
        celebrationAutoHideJob?.cancel()
        warningRefreshJob?.cancel()
        observerJob?.cancel()
        serviceJob.cancel()
        mainScope.cancel()
        removeOverlayView()
        _viewModelStore.clear()
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED &&
            lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)
        ) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Dynamic Island",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                setShowBadge(false)
                description = "Displays the Focus Lock Dynamic Island near the camera cutout."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildServiceNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        return builder
            .setContentTitle("Focus Lock Island")
            .setContentText("Dynamic Island is active near your status bar.")
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setOngoing(true)
            .build()
    }
}
