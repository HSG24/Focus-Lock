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
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.example.LockService
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.NotificationBlockerRepository
import com.example.ui.components.DynamicIslandDimensions
import com.example.ui.components.DynamicIslandExpandedOnlyRoot
import com.example.ui.components.DynamicIslandSmallOnlyRoot
import com.example.ui.components.performDynamicIslandHaptic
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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
data class SmallPillAnchorGeometry(
    val leftDp: Float = 100f,
    val topDp: Float = 10f,
    val widthDp: Float = 157f,
    val heightDp: Float = 34f,
    val expandedTopDp: Float = 52f,
    val screenWidthDp: Float = 390f
)

private enum class ExpandedWindowMode {
    QUIZ_COMPACT_PASS_THROUGH,
    TOP_PASS_THROUGH,
    FULL_SCRIM
}

class DynamicIslandService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    companion object {
        const val ACTION_SYNC = "com.example.action.DYNAMIC_ISLAND_SYNC"
        const val ACTION_STOP = "com.example.action.DYNAMIC_ISLAND_STOP"

        private const val CHANNEL_ID = "focus_dynamic_island_channel"
        private const val NOTIF_ID = 42
        private const val ALIGNMENT_GUIDE_AUTO_HIDE_MS = 4_500L

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var isForegroundStarted: Boolean = false

        @Volatile
        private var activeInstance: DynamicIslandService? = null

        fun requestSafeZOrderRefreshIfCollapsed() {
            activeInstance?.scheduleSafeZOrderRefreshIfCollapsed(delayMs = 240L)
        }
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

    // Dedicated Dual-Window architecture:
    // - smallOverlayContainer ALWAYS lives at (cutoutX, cutoutY) with WRAP_CONTENT — it NEVER jumps to x=0!
    // - expandedOverlayContainer ALWAYS lives at its expanded position — never inherits a stale small-pill buffer!
    private var smallOverlayContainer: SmallPillOverlayContainer? = null
    private var smallComposeView: ComposeView? = null
    private var lastSmallSignature: String? = null

    private var expandedOverlayContainer: FrameLayout? = null
    private var expandedComposeView: ComposeView? = null
    private var lastExpandedSignature: String? = null
    private var lastExpandedMode: ExpandedWindowMode? = null
    private var pendingSmallRemovalJob: Job? = null
    private var pendingExpandedRemovalJob: Job? = null

    private var lastBringToFrontToken: Long = 0L
    private var lastSmallActiveKind: ActiveIslandKind? = null
    private var lastSmallIsExpanded: Boolean = false
    @Volatile
    private var lastCollapsedAtMs: Long = 0L
    private var lastStartId: Int = -1
    private val anchorGeometryFlow = MutableStateFlow(SmallPillAnchorGeometry())
    private val expandedModeFlow = MutableStateFlow(ExpandedWindowMode.FULL_SCRIM)
    private var lastMeasuredSmallBottomDp: Float? = null

    private var observerJob: Job? = null
    private var celebrationAutoHideJob: Job? = null
    private var alignmentGuideAutoHideJob: Job? = null
    private var warningRefreshJob: Job? = null
    private var pendingSettleElevateJob: Job? = null
    private var lastCelebrationKey: String? = null
    private var lastAlignmentGuideToken: Long = -1L
    private var screenStateReceiver: BroadcastReceiver? = null
    private var isScreenInteractiveState by mutableStateOf(true)

    private fun isDeviceInteractive(): Boolean =
        runCatching { (getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive }.getOrNull() ?: true

    private fun transitionLifecycleToResumed() {
        when (lifecycleRegistry.currentState) {
            Lifecycle.State.CREATED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            Lifecycle.State.STARTED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
            }
            else -> Unit
        }
    }

    private fun transitionLifecycleToStopped() {
        when (lifecycleRegistry.currentState) {
            Lifecycle.State.RESUMED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            Lifecycle.State.STARTED -> {
                lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            }
            else -> Unit
        }
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        activeInstance = this
        isRunning = true
        isForegroundStarted = false
        val interactive = isDeviceInteractive()
        isScreenInteractiveState = interactive
        FocusCatEngine.setScreenInteractive(interactive)
        DynamicIslandManager.ensureInitialized(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        registerScreenStateReceiver()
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

        val interactive = isDeviceInteractive()
        isScreenInteractiveState = interactive
        FocusCatEngine.setScreenInteractive(interactive)
        if (interactive) {
            transitionLifecycleToResumed()
        } else {
            transitionLifecycleToStopped()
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
                FocusPowerBlockerAccessibilityService.isConnectedFlow
            ) { islandState, settingsState, _ ->
                islandState to settingsState
            }.collect { (islandState, settingsState) ->
                applyCurrentState(islandState, settingsState)
            }
        }
    }

    private fun desiredExpandedMode(islandState: DynamicIslandUiState): ExpandedWindowMode {
        return when (islandState.activeKind) {
            ActiveIslandKind.QUIZ_CAT -> ExpandedWindowMode.QUIZ_COMPACT_PASS_THROUGH
            else -> ExpandedWindowMode.FULL_SCRIM
        }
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
            removeAllOverlayViews()
            return
        }

        val wantAccessibilityOverlay = FocusPowerBlockerAccessibilityService.activeInstance != null
        val anyAttached = smallOverlayContainer != null || expandedOverlayContainer != null
        val switchedWindowType = anyAttached && usingAccessibilityOverlay != wantAccessibilityOverlay
        val kindChanged = anyAttached && lastSmallActiveKind != islandState.activeKind
        val collapsedBack = anyAttached && lastSmallIsExpanded && !islandState.isEffectivelyExpanded
        val tokenChanged = anyAttached && islandState.bringToFrontToken != lastBringToFrontToken
        lastBringToFrontToken = islandState.bringToFrontToken
        lastSmallActiveKind = islandState.activeKind
        lastSmallIsExpanded = islandState.isEffectivelyExpanded

        if (collapsedBack) {
            lastCollapsedAtMs = System.currentTimeMillis()
        }

        // Never destroy overlays right on collapse; keeping both warm lets eContainer shrink directly
        // into the exact small pill silhouette while sContainer takes over cleanly on the next frame.
        val needsCleanReattach = !islandState.isEffectivelyExpanded &&
            !collapsedBack &&
            (switchedWindowType || tokenChanged || kindChanged)
        if (anyAttached && needsCleanReattach) {
            removeAllOverlayViews()
        }

        if (!islandState.isEffectivelyExpanded) {
            captureSmallPillBottomAnchor(settings)
        }
        anchorGeometryFlow.value = computeAnchorGeometry(settings)

        // Warm Fixed-Coordinate Dual-Window:
        // smallOverlayContainer stays permanently at (windowX, windowY) and NEVER changes x/width;
        // expandedOverlayContainer stays permanently at (0, 0) (or centered for QUIZ_CAT).
        // Both stay attached to WindowManager while visible so transitions never lag or right-shift.
        ensureDualOverlaysAttached(islandState, settings)
        updateDualOverlaysLayout(islandState, settings)

        // Persistent white calibration screen keeps the black alignment guide on screen continuously;
        // transient quick-adjustments auto-hide after ALIGNMENT_GUIDE_AUTO_HIDE_MS.
        if (islandState.alignmentGuideActive && !islandState.calibrationPersistent) {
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

        // Celebration auto-dismiss timer (paused if expanded)
        val activeKind = islandState.activeKind
        val celebration = islandState.activeCelebration
        if (activeKind == ActiveIslandKind.CELEBRATION && celebration != null && !islandState.isEffectivelyExpanded) {
            val key = "${celebration.id}:${settings.dynamicIslandCelebrationDurationSec}"
            if (lastCelebrationKey != key || celebrationAutoHideJob?.isActive != true) {
                lastCelebrationKey = key
                celebrationAutoHideJob?.cancel()
                val durationMs = settings.dynamicIslandCelebrationDurationSec.coerceIn(3, 15) * 1000L
                celebrationAutoHideJob = mainScope.launch {
                    delay(durationMs)
                    val latest = DynamicIslandManager.uiState.value
                    if (!latest.isEffectivelyExpanded && latest.activeCelebration?.id == celebration.id) {
                        DynamicIslandManager.dismissActiveCelebration(
                            context = this@DynamicIslandService,
                            expectedCelebrationId = celebration.id
                        )
                    }
                }
            }
        } else {
            lastCelebrationKey = null
            celebrationAutoHideJob?.cancel()
            celebrationAutoHideJob = null
        }

        // Schedule warning auto-expiry & exact-second lock trigger (paused while display is off)
        if (islandState.scheduleWarning != null && isScreenInteractiveState) {
            if (warningRefreshJob?.isActive != true) {
                warningRefreshJob = mainScope.launch {
                    while (isActive && isScreenInteractiveState) {
                        delay(1_000L)
                        if (!isScreenInteractiveState) break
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

    private fun resolveOverlayWindowManager(): Pair<WindowManager, Boolean>? {
        val a11yService = FocusPowerBlockerAccessibilityService.activeInstance
        if (a11yService != null) {
            val a11yWm = runCatching {
                a11yService.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            }.getOrNull()
            if (a11yWm != null) return a11yWm to true
        }
        val fallbackWm = windowManager ?: return null
        if (runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)) {
            return fallbackWm to false
        }
        return null
    }

    private fun buildSmallSignature(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState,
        expandedActive: Boolean
    ): String {
        val isGuide = islandState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE
        return "SMALL|${islandState.activeKind.name}|$isGuide|$expandedActive|$usingAccessibilityOverlay|${settings.dynamicIslandOffsetXFraction}|${settings.dynamicIslandTopOffsetDp}|${settings.dynamicIslandScale}|${settings.dynamicIslandHeightDp}"
    }

    private fun buildExpandedSignature(
        settings: FocusSettingsState,
        mode: ExpandedWindowMode?,
        expandedActive: Boolean
    ): String {
        return "EXP|$expandedActive|$mode|$usingAccessibilityOverlay|${settings.dynamicIslandTopOffsetDp}|${settings.dynamicIslandHeightDp}"
    }

    private fun ensureDualOverlaysAttached(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ) {
        if (smallOverlayContainer != null && expandedOverlayContainer != null) return
        val resolved = resolveOverlayWindowManager() ?: return
        val wm = attachedWindowManager ?: resolved.first
        val isA11y = if (attachedWindowManager != null) usingAccessibilityOverlay else resolved.second

        if (smallOverlayContainer == null) {
            val sView = ComposeView(this).apply {
                isHapticFeedbackEnabled = true
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(this@DynamicIslandService)
                setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
                setViewTreeViewModelStoreOwner(this@DynamicIslandService)
                setContent {
                    val uiState by DynamicIslandManager.uiState.collectAsState()
                    val currentSettings by FocusSettingsRepository.observe(this@DynamicIslandService).collectAsState()
                    val blockerState by NotificationBlockerRepository.observe(this@DynamicIslandService).collectAsState()
                    val catState by FocusCatEngine.state.collectAsState()

                    MyApplicationTheme(
                        appTheme = currentSettings.appTheme,
                        animationsEnabled = isScreenInteractiveState
                    ) {
                        DynamicIslandSmallOnlyRoot(
                            uiState = uiState,
                            settings = currentSettings,
                            blockerState = blockerState,
                            catState = catState,
                            onIslandClick = {
                                DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                            },
                            onReturnToLock = {
                                DynamicIslandManager.returnToFocusLockScreen(this@DynamicIslandService)
                            }
                        )
                    }
                }
            }
            val sContainer = SmallPillOverlayContainer(this).apply {
                isHapticFeedbackEnabled = true
                visibility = if (islandState.isEffectivelyExpanded) View.INVISIBLE else View.VISIBLE
                setViewTreeLifecycleOwner(this@DynamicIslandService)
                setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
                setViewTreeViewModelStoreOwner(this@DynamicIslandService)
                addView(
                    sView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT
                    )
                )
            }
            val sParams = buildSmallWindowParams(
                islandState = islandState,
                settings = settings,
                useAccessibilityType = isA11y,
                forceNotTouchable = islandState.isEffectivelyExpanded
            )
            val sAttached = runCatching {
                wm.addView(sContainer, sParams)
                attachedWindowManager = wm
                usingAccessibilityOverlay = isA11y
                true
            }.getOrDefault(false)
            if (sAttached) {
                smallOverlayContainer = sContainer
                smallComposeView = sView
                lastSmallSignature = buildSmallSignature(
                    islandState = islandState,
                    settings = settings,
                    expandedActive = islandState.isEffectivelyExpanded
                )
            }
        }

        if (expandedOverlayContainer == null) {
            val eView = ComposeView(this).apply {
                isHapticFeedbackEnabled = true
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                setViewTreeLifecycleOwner(this@DynamicIslandService)
                setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
                setViewTreeViewModelStoreOwner(this@DynamicIslandService)
                setContent {
                    val uiState by DynamicIslandManager.uiState.collectAsState()
                    val currentSettings by FocusSettingsRepository.observe(this@DynamicIslandService).collectAsState()
                    val blockerState by NotificationBlockerRepository.observe(this@DynamicIslandService).collectAsState()
                    val catState by FocusCatEngine.state.collectAsState()
                    val anchorGeometry by anchorGeometryFlow.collectAsState()
                    val activeMode by expandedModeFlow.collectAsState()

                    MyApplicationTheme(
                        appTheme = currentSettings.appTheme,
                        animationsEnabled = isScreenInteractiveState
                    ) {
                        DynamicIslandExpandedOnlyRoot(
                            uiState = uiState,
                            settings = currentSettings,
                            blockerState = blockerState,
                            catState = catState,
                            anchorGeometry = anchorGeometry,
                            isPassThroughTopWindow = activeMode != ExpandedWindowMode.FULL_SCRIM,
                            onSwipeCollapse = {
                                DynamicIslandManager.collapseFromSwipe(this@DynamicIslandService)
                            },
                            onOutsideClick = {
                                DynamicIslandManager.handleOutsideScrimClick(this@DynamicIslandService)
                            },
                            onStartScheduleNow = {
                                DynamicIslandManager.triggerStartScheduleEarlyFromWarning(this@DynamicIslandService)
                            },
                            onDelayScheduleTenMin = {
                                DynamicIslandManager.delayScheduleWarningByTenMinutes(this@DynamicIslandService)
                            },
                            onDismissNotificationSummary = {
                                DynamicIslandManager.dismissNotificationSummary(this@DynamicIslandService)
                            },
                            onDismissCelebration = {
                                DynamicIslandManager.dismissActiveCelebration(this@DynamicIslandService)
                            },
                            onReturnToLock = {
                                DynamicIslandManager.returnToFocusLockScreen(this@DynamicIslandService)
                            },
                            onPetCat = { normX ->
                                FocusCatEngine.onPetted(this@DynamicIslandService, normX)
                            },
                            onFeedCat = {
                                FocusCatEngine.dropFoodBowl(this@DynamicIslandService)
                            },
                            onSendButterflies = {
                                FocusCatEngine.sendButterflies(this@DynamicIslandService)
                            },
                            onSendBubbles = {
                                FocusCatEngine.sendBubbles(this@DynamicIslandService)
                            },
                            onTouchCat = { zone, normX, isDrag ->
                                FocusCatEngine.onCatTouched(this@DynamicIslandService, zone, normX, isDrag)
                            },
                            onReleaseCatTouch = {
                                FocusCatEngine.onTouchReleased()
                            }
                        )
                    }
                }
            }
            val expanded = islandState.isEffectivelyExpanded
            val mode = desiredExpandedMode(islandState)
            expandedModeFlow.value = mode
            val (childW, childH) = if (expanded) expandedChildDims(mode) else (0 to 0)
            val eContainer = FrameLayout(this).apply {
                isHapticFeedbackEnabled = true
                visibility = if (expanded) View.VISIBLE else View.GONE
                setViewTreeLifecycleOwner(this@DynamicIslandService)
                setViewTreeSavedStateRegistryOwner(this@DynamicIslandService)
                setViewTreeViewModelStoreOwner(this@DynamicIslandService)
                addView(eView, FrameLayout.LayoutParams(childW, childH))
            }
            val eParams = buildExpandedWindowParams(
                mode = mode,
                useAccessibilityType = isA11y,
                forceHidden = !expanded
            )
            val eAttached = runCatching {
                wm.addView(eContainer, eParams)
                attachedWindowManager = wm
                usingAccessibilityOverlay = isA11y
                true
            }.getOrDefault(false)
            if (eAttached) {
                expandedOverlayContainer = eContainer
                expandedComposeView = eView
                lastExpandedSignature = buildExpandedSignature(
                    settings = settings,
                    mode = if (expanded) mode else null,
                    expandedActive = expanded
                )
                lastExpandedMode = if (expanded) mode else null
            }
        }
    }

    private fun runAfterNextPreDraw(
        targetView: View,
        fallbackMs: Long,
        onReady: () -> Unit
    ): Job {
        var executed = false
        val listenerHolder = arrayOfNulls<ViewTreeObserver.OnPreDrawListener>(1)
        val listener = ViewTreeObserver.OnPreDrawListener {
            if (!executed) {
                executed = true
                targetView.post {
                    runCatching {
                        if (targetView.viewTreeObserver.isAlive) {
                            listenerHolder[0]?.let { targetView.viewTreeObserver.removeOnPreDrawListener(it) }
                        }
                    }
                    onReady()
                }
            }
            true
        }
        listenerHolder[0] = listener
        if (targetView.viewTreeObserver.isAlive) {
            targetView.viewTreeObserver.addOnPreDrawListener(listener)
            targetView.invalidate()
        }
        return mainScope.launch {
            delay(fallbackMs)
            if (!executed) {
                executed = true
                runCatching {
                    if (targetView.viewTreeObserver.isAlive) {
                        targetView.viewTreeObserver.removeOnPreDrawListener(listener)
                    }
                }
                onReady()
            }
        }
    }

    private fun updateDualOverlaysLayout(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState
    ) {
        val wm = attachedWindowManager ?: windowManager ?: return
        val sContainer = smallOverlayContainer ?: return
        val eContainer = expandedOverlayContainer
        val eView = expandedComposeView

        val expanded = islandState.isEffectivelyExpanded
        val mode = desiredExpandedMode(islandState)
        if (expanded) {
            expandedModeFlow.value = mode
        }

        val sSig = buildSmallSignature(
            islandState = islandState,
            settings = settings,
            expandedActive = expanded
        )
        val eSig = buildExpandedSignature(
            settings = settings,
            mode = if (expanded) mode else null,
            expandedActive = expanded
        )
        if (sSig == lastSmallSignature && eSig == lastExpandedSignature) return

        val smallWasChanged = sSig != lastSmallSignature
        val expandedWasChanged = eSig != lastExpandedSignature
        lastSmallSignature = sSig
        lastExpandedSignature = eSig

        if (expanded) {
            pendingExpandedRemovalJob?.cancel()
            pendingExpandedRemovalJob = null

            // Make small pill non-touchable at its SAME fixed (windowX, windowY), wait 1 expanded frame before hiding it.
            if (smallWasChanged) {
                val sParams = buildSmallWindowParams(
                    islandState = islandState,
                    settings = settings,
                    useAccessibilityType = usingAccessibilityOverlay,
                    forceNotTouchable = true
                )
                runCatching { wm.updateViewLayout(sContainer, sParams) }
            }

            if (eContainer != null && eView != null && expandedWasChanged) {
                val (childW, childH) = expandedChildDims(mode)
                val curLp = eView.layoutParams
                if (curLp == null || curLp.width != childW || curLp.height != childH) {
                    eView.layoutParams = FrameLayout.LayoutParams(childW, childH)
                }
                lastExpandedMode = mode
                if (eContainer.visibility != View.VISIBLE) {
                    eContainer.visibility = View.VISIBLE
                }
                val eParams = buildExpandedWindowParams(
                    mode = mode,
                    useAccessibilityType = usingAccessibilityOverlay,
                    forceHidden = false
                )
                runCatching { wm.updateViewLayout(eContainer, eParams) }

                pendingSmallRemovalJob?.cancel()
                pendingSmallRemovalJob = runAfterNextPreDraw(eContainer, fallbackMs = 36L) {
                    if (DynamicIslandManager.uiState.value.isEffectivelyExpanded) {
                        sContainer.visibility = View.INVISIBLE
                    }
                }
            } else {
                sContainer.visibility = View.INVISIBLE
            }
        } else {
            pendingSmallRemovalJob?.cancel()
            pendingSmallRemovalJob = null

            // Restore small pill at its permanent fixed (windowX, windowY) first — NEVER changes x or width!
            if (sContainer.visibility != View.VISIBLE) {
                sContainer.visibility = View.VISIBLE
            }
            if (smallWasChanged) {
                val sParams = buildSmallWindowParams(
                    islandState = islandState,
                    settings = settings,
                    useAccessibilityType = usingAccessibilityOverlay,
                    forceNotTouchable = false
                )
                runCatching { wm.updateViewLayout(sContainer, sParams) }
            }

            if (eContainer != null && eView != null && expandedWasChanged) {
                // Immediately release touch blocking on expanded window, then hide after small pill preDraw.
                val touchThroughParams = buildExpandedWindowParams(
                    mode = lastExpandedMode ?: mode,
                    useAccessibilityType = usingAccessibilityOverlay,
                    forceHidden = false,
                    forceNotTouchable = true
                )
                runCatching { wm.updateViewLayout(eContainer, touchThroughParams) }

                pendingExpandedRemovalJob?.cancel()
                pendingExpandedRemovalJob = runAfterNextPreDraw(sContainer, fallbackMs = 24L) {
                    if (!DynamicIslandManager.uiState.value.isEffectivelyExpanded) {
                        lastExpandedMode = null
                        eContainer.visibility = View.GONE
                        eView.layoutParams = FrameLayout.LayoutParams(0, 0)
                        val hiddenParams = buildExpandedWindowParams(
                            mode = mode,
                            useAccessibilityType = usingAccessibilityOverlay,
                            forceHidden = true
                        )
                        runCatching { wm.updateViewLayout(eContainer, hiddenParams) }
                    }
                }
            }
        }
    }

    private fun expandedChildDims(mode: ExpandedWindowMode): Pair<Int, Int> {
        return when (mode) {
            ExpandedWindowMode.QUIZ_COMPACT_PASS_THROUGH ->
                FrameLayout.LayoutParams.WRAP_CONTENT to FrameLayout.LayoutParams.WRAP_CONTENT
            ExpandedWindowMode.TOP_PASS_THROUGH ->
                FrameLayout.LayoutParams.MATCH_PARENT to FrameLayout.LayoutParams.WRAP_CONTENT
            ExpandedWindowMode.FULL_SCRIM ->
                FrameLayout.LayoutParams.MATCH_PARENT to FrameLayout.LayoutParams.MATCH_PARENT
        }
    }

    private fun overlayWindowType(useAccessibilityType: Boolean): Int {
        return if (useAccessibilityType) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    private fun buildSmallWindowParams(
        islandState: DynamicIslandUiState,
        settings: FocusSettingsState,
        useAccessibilityType: Boolean,
        forceNotTouchable: Boolean = false
    ): WindowManager.LayoutParams {
        val (screenW, _) = getScreenBounds()
        val density = resources.displayMetrics.density
        val screenWidthDp = (screenW / density).coerceAtLeast(300f)
        val isGuide = islandState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE
        val apronHPx = if (isGuide) 0f else DynamicIslandDimensions.SMALL_TOUCH_APRON_H_DP * density
        val marginPx = 8f * density
        val pillWidthDp = DynamicIslandDimensions.pillWidthDp(settings.dynamicIslandScale, screenWidthDp)
        val pillWidthPx = pillWidthDp * density
        val centerStartX = (screenW - pillWidthPx) * 0.5f
        val availableShift = (centerStartX - marginPx).coerceAtLeast(0f)
        val visibleStartX = (centerStartX + settings.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * availableShift)
            .coerceIn(marginPx, (screenW - pillWidthPx - marginPx).coerceAtLeast(marginPx))

        val windowX = (visibleStartX - apronHPx).roundToInt().coerceAtLeast(0)
        val windowY = (settings.dynamicIslandTopOffsetDp * density).roundToInt()

        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        if (isGuide || forceNotTouchable) {
            flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(useAccessibilityType),
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = windowX
            y = windowY
        }
        applyCutoutAndRefresh(params)
        return params
    }

    private fun buildExpandedWindowParams(
        mode: ExpandedWindowMode,
        useAccessibilityType: Boolean,
        forceHidden: Boolean = false,
        forceNotTouchable: Boolean = false
    ): WindowManager.LayoutParams {
        val type = overlayWindowType(useAccessibilityType)
        if (forceHidden) {
            val hiddenParams = WindowManager.LayoutParams(
                0,
                0,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
            applyCutoutAndRefresh(hiddenParams)
            return hiddenParams
        }
        val touchFlag = if (forceNotTouchable) WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE else 0
        val params = when (mode) {
            ExpandedWindowMode.QUIZ_COMPACT_PASS_THROUGH -> {
                // Tightly wrapped centered window ONLY around the compact Quiz Judge cat!
                WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        touchFlag,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    x = 0
                    y = 0
                }
            }
            ExpandedWindowMode.TOP_PASS_THROUGH -> {
                // Non-blocking top window for Focus Cat so Focus Lock below stays 100% interactive
                WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        touchFlag,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = 0
                    y = 0
                }
            }
            ExpandedWindowMode.FULL_SCRIM -> {
                WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                        touchFlag,
                    PixelFormat.TRANSLUCENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    x = 0
                    y = 0
                }
            }
        }
        applyCutoutAndRefresh(params)
        return params
    }

    private fun applyCutoutAndRefresh(params: WindowManager.LayoutParams) {
        params.windowAnimations = 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            params.fitInsetsTypes = 0
            params.fitInsetsSides = 0
            params.isFitInsetsIgnoringVisibility = true
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        applyHighRefreshRate(params)
    }

    private fun computeAnchorGeometry(settings: FocusSettingsState): SmallPillAnchorGeometry {
        val (screenW, _) = getScreenBounds()
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val screenWidthDp = (screenW / density).coerceAtLeast(300f)
        val pillWidthDp = DynamicIslandDimensions.pillWidthDp(settings.dynamicIslandScale, screenWidthDp)
        val pillHeightDp = DynamicIslandDimensions.pillHeightDp(settings.dynamicIslandHeightDp)
        val marginDp = 8f
        val centerStartDp = (screenWidthDp - pillWidthDp) * 0.5f
        val availableShiftDp = (centerStartDp - marginDp).coerceAtLeast(0f)
        val leftDp = (centerStartDp + settings.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * availableShiftDp)
            .coerceIn(marginDp, (screenWidthDp - pillWidthDp - marginDp).coerceAtLeast(marginDp))
        val topDp = settings.dynamicIslandTopOffsetDp.toFloat()
        val expandedTopDp = computeExpandedAnchorTopDp(settings)
        return SmallPillAnchorGeometry(
            leftDp = leftDp,
            topDp = topDp,
            widthDp = pillWidthDp,
            heightDp = pillHeightDp,
            expandedTopDp = expandedTopDp,
            screenWidthDp = screenWidthDp
        )
    }

    private fun captureSmallPillBottomAnchor(settings: FocusSettingsState) {
        val container = smallOverlayContainer ?: return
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
        return (max(smallBottom, cutoutBottom) + 6f).coerceIn(34f, 132f)
    }

    /**
     * Native FrameLayout wrapper on the compact Small Island pill supporting:
     * - Direct pass-through of taps to ComposeView (`SmallDynamicIslandPill`) for reliable clicks & press feedback
     * - Smooth swipe-down interception across ALL expandable islands (including Quick Return & non-lock islands)
     * - Android Q+ system gesture exclusion + generous apron fallback so SystemUI status bar doesn't drop touches
     */
    private inner class SmallPillOverlayContainer(context: Context) : FrameLayout(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
        private val maxTapDistancePx = touchSlop * 4.0f
        private val swipeInterceptSlopPx = touchSlop.coerceAtLeast(10f)
        private val swipeDownThresholdPx = (22f * resources.displayMetrics.density).coerceAtLeast(touchSlop * 2.0f)
        private var downX = 0f
        private var downY = 0f
        private var downTimeMs = 0L
        private var trackingSmallGesture = false
        private var gestureConsumed = false

        override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
            super.onLayout(changed, left, top, right, bottom)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val w = right - left
                val h = bottom - top
                val isSmall = !DynamicIslandManager.uiState.value.isEffectivelyExpanded
                systemGestureExclusionRects = if (isSmall && w > 0 && h > 0) {
                    listOf(Rect(0, 0, w, h))
                } else {
                    emptyList()
                }
            }
        }

        private fun isInteractiveSmallIsland(): Boolean {
            val state = DynamicIslandManager.uiState.value
            return !state.isEffectivelyExpanded &&
                state.activeKind != ActiveIslandKind.NONE &&
                state.activeKind != ActiveIslandKind.ALIGNMENT_GUIDE
        }

        private fun canSwipeExpandCurrent(): Boolean {
            val kind = DynamicIslandManager.uiState.value.activeKind
            return kind == ActiveIslandKind.FOCUS_CAT ||
                kind == ActiveIslandKind.ESSENTIAL_APP ||
                kind == ActiveIslandKind.SCHEDULE_WARNING ||
                kind == ActiveIslandKind.NOTIFICATION_SUMMARY ||
                kind == ActiveIslandKind.CELEBRATION ||
                kind == ActiveIslandKind.SETTINGS_PREVIEW
        }

        private fun prepareAnchorBeforeExpand() {
            val curSettings = FocusSettingsRepository.getCurrent(this@DynamicIslandService)
            captureSmallPillBottomAnchor(curSettings)
            anchorGeometryFlow.value = computeAnchorGeometry(curSettings)
        }

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (!isInteractiveSmallIsland()) {
                trackingSmallGesture = false
                return false
            }
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    // Let ComposeView handle normal taps cleanly (including press feedback); only intercept if swiping down!
                    startSmallGesture(ev)
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!trackingSmallGesture || gestureConsumed) return false
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    if (canSwipeExpandCurrent() && dy >= swipeInterceptSlopPx && dy > abs(dx) * 1.1f) {
                        if (dy >= swipeDownThresholdPx) {
                            gestureConsumed = true
                            trackingSmallGesture = false
                            prepareAnchorBeforeExpand()
                            performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                            DynamicIslandManager.expandFromSwipe(this@DynamicIslandService)
                        }
                        return true
                    }
                    return false
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (trackingSmallGesture && !gestureConsumed) {
                        val dt = System.currentTimeMillis() - downTimeMs
                        val dx = ev.rawX - downX
                        val dy = ev.rawY - downY
                        val dist = hypot(dx.toDouble(), dy.toDouble())
                        if (dist <= maxTapDistancePx && dt in 15L..450L) {
                            gestureConsumed = true
                            trackingSmallGesture = false
                            prepareAnchorBeforeExpand()
                            performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                            DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                        }
                    }
                    trackingSmallGesture = false
                    gestureConsumed = false
                    return false
                }
                MotionEvent.ACTION_UP -> {
                    trackingSmallGesture = false
                    return false
                }
            }
            return false
        }

        private fun startSmallGesture(ev: MotionEvent) {
            downX = ev.rawX
            downY = ev.rawY
            downTimeMs = System.currentTimeMillis()
            trackingSmallGesture = true
            gestureConsumed = false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!isInteractiveSmallIsland()) {
                trackingSmallGesture = false
                return super.onTouchEvent(event)
            }
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startSmallGesture(event)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (!trackingSmallGesture || gestureConsumed) return true
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (canSwipeExpandCurrent() && dy >= swipeDownThresholdPx && dy > abs(dx) * 1.1f) {
                        gestureConsumed = true
                        trackingSmallGesture = false
                        prepareAnchorBeforeExpand()
                        performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                        DynamicIslandManager.expandFromSwipe(this@DynamicIslandService)
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (trackingSmallGesture && !gestureConsumed) {
                        trackingSmallGesture = false
                        gestureConsumed = true
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        val dist = hypot(dx.toDouble(), dy.toDouble())
                        if (canSwipeExpandCurrent() && dy >= swipeDownThresholdPx && dy > abs(dx)) {
                            prepareAnchorBeforeExpand()
                            performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                            DynamicIslandManager.expandFromSwipe(this@DynamicIslandService)
                            return true
                        }
                        if (dist <= maxTapDistancePx) {
                            prepareAnchorBeforeExpand()
                            performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                            DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                            performClick()
                            return true
                        }
                    }
                    trackingSmallGesture = false
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (trackingSmallGesture && !gestureConsumed) {
                        val dt = System.currentTimeMillis() - downTimeMs
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        val dist = hypot(dx.toDouble(), dy.toDouble())
                        if (dist <= maxTapDistancePx && dt in 15L..450L) {
                            gestureConsumed = true
                            trackingSmallGesture = false
                            prepareAnchorBeforeExpand()
                            performDynamicIslandHaptic(this, context, HapticFeedbackConstants.KEYBOARD_TAP)
                            DynamicIslandManager.toggleExpandedOnIslandClick(this@DynamicIslandService)
                            performClick()
                            return true
                        }
                    }
                    trackingSmallGesture = false
                    gestureConsumed = false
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

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        // Pause cat simulation, warning refresh, lifecycle, and Compose animations while display is off.
                        isScreenInteractiveState = false
                        FocusCatEngine.setScreenInteractive(false)
                        warningRefreshJob?.cancel()
                        warningRefreshJob = null
                        pendingSettleElevateJob?.cancel()
                        pendingSettleElevateJob = null
                        transitionLifecycleToStopped()
                    }
                    Intent.ACTION_SCREEN_ON,
                    Intent.ACTION_USER_PRESENT -> {
                        isScreenInteractiveState = true
                        FocusCatEngine.setScreenInteractive(true)
                        transitionLifecycleToResumed()
                        if (LockService.isRunning && !LockService.isMinimizedNow) {
                            FocusCatEngine.onSuddenScreenActivity()
                        } else if (!LockService.isRunning && !LockService.isShowingSuccessOverlay) {
                            DynamicIslandManager.onDeviceOrLockUnlocked(this@DynamicIslandService)
                            DynamicIslandManager.refreshActiveScheduleWarning(this@DynamicIslandService)
                        }
                        applyCurrentState(
                            DynamicIslandManager.uiState.value,
                            FocusSettingsRepository.getCurrent(this@DynamicIslandService)
                        )
                        scheduleSafeZOrderRefreshIfCollapsed(delayMs = 280L)
                    }
                }
            }
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        screenStateReceiver = receiver
    }

    private fun unregisterScreenStateReceiver() {
        screenStateReceiver?.let { runCatching { unregisterReceiver(it) } }
        screenStateReceiver = null
    }

    private fun scheduleSafeZOrderRefreshIfCollapsed(delayMs: Long = 240L) {
        pendingSettleElevateJob?.cancel()
        pendingSettleElevateJob = mainScope.launch {
            delay(delayMs)
            if (!isRunning) return@launch
            if (System.currentTimeMillis() - lastCollapsedAtMs < 1_500L) return@launch
            val islandState = DynamicIslandManager.uiState.value
            if (!islandState.hasVisibleIsland || islandState.isEffectivelyExpanded) return@launch
            val settings = FocusSettingsRepository.getCurrent(this@DynamicIslandService)
            removeAllOverlayViews()
            applyCurrentState(islandState, settings)
        }
    }

    private fun removeSmallOverlayView() {
        pendingSettleElevateJob?.cancel()
        pendingSettleElevateJob = null
        pendingSmallRemovalJob?.cancel()
        pendingSmallRemovalJob = null
        lastSmallSignature = null
        lastSmallActiveKind = null
        smallComposeView?.let { runCatching { it.disposeComposition() } }
        val wm = attachedWindowManager ?: windowManager
        smallOverlayContainer?.let { container ->
            runCatching { wm?.removeViewImmediate(container) }
        }
        smallOverlayContainer = null
        smallComposeView = null
    }

    private fun removeExpandedOverlayView() {
        pendingExpandedRemovalJob?.cancel()
        pendingExpandedRemovalJob = null
        lastExpandedSignature = null
        lastExpandedMode = null
        expandedComposeView?.let { runCatching { it.disposeComposition() } }
        val wm = attachedWindowManager ?: windowManager
        expandedOverlayContainer?.let { container ->
            runCatching { wm?.removeViewImmediate(container) }
        }
        expandedOverlayContainer = null
        expandedComposeView = null
    }

    private fun removeAllOverlayViews() {
        removeSmallOverlayView()
        removeExpandedOverlayView()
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
        alignmentGuideAutoHideJob?.cancel()
        alignmentGuideAutoHideJob = null
        celebrationAutoHideJob?.cancel()
        celebrationAutoHideJob = null
        warningRefreshJob?.cancel()
        warningRefreshJob = null
        observerJob?.cancel()
        observerJob = null
        removeAllOverlayViews()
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
        if (activeInstance === this) {
            activeInstance = null
        }
        isRunning = false
        isForegroundStarted = false
        DynamicIslandManager.serviceStartPending = false
        unregisterScreenStateReceiver()
        pendingSettleElevateJob?.cancel()
        pendingSettleElevateJob = null
        alignmentGuideAutoHideJob?.cancel()
        celebrationAutoHideJob?.cancel()
        warningRefreshJob?.cancel()
        observerJob?.cancel()
        serviceJob.cancel()
        mainScope.cancel()
        removeAllOverlayViews()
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
