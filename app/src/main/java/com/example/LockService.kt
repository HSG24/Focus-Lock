package com.example

import android.animation.ValueAnimator
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.roundToInt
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
import com.example.data.AllowedApp
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubjectRepository
import com.example.data.FocusXpRepository
import com.example.data.LockAppLayout
import com.example.data.NotificationBlockerRepository
import com.example.data.ShareRepository
import com.example.service.DynamicIslandManager
import com.example.service.FocusCatEngine
import com.example.service.LivePillManager
import com.example.service.ScheduleAlarmScheduler
import com.example.ui.components.FocusLockEmblem
import com.example.ui.components.LockAllowedAppsSection
import com.example.ui.components.LockPalette
import com.example.ui.components.ManualLockScreen
import com.example.ui.components.ScheduledLockScreen
import com.example.ui.components.ScheduledSuccessScreen
import com.example.ui.components.ThemedTimerRing
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.performFocusGestureEnd
import com.example.ui.components.performFocusGestureStart
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberSpringPressScale
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.LocalFocusTheme
import com.example.ui.theme.MyApplicationTheme
import com.example.widget.NothingFocusWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

class LockService : Service(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    companion object {
        private const val OVERLAY_PREFS = "focus_lock_overlay_prefs"
        private const val KEY_BUBBLE_X = "floating_bubble_x"
        private const val KEY_BUBBLE_Y = "floating_bubble_y"
        private const val KEY_ACTIVE_SESSION_START = "active_session_start_ms"
        private const val KEY_ACTIVE_SESSION_PIN = "active_session_pin"
        private const val KEY_ACTIVE_IS_SCHEDULED = "active_is_scheduled"
        private const val KEY_ACTIVE_SCHEDULE_ID = "active_schedule_id"
        private const val KEY_ACTIVE_SCHEDULE_NAME = "active_schedule_name"
        private const val KEY_ACTIVE_SCHEDULE_RANGE = "active_schedule_range"
        private const val KEY_ACTIVE_SCHEDULE_END_MS = "active_schedule_end_ms"

        const val ACTION_MAXIMIZE = "MAXIMIZE"
        const val ACTION_MINIMIZE = "MINIMIZE"
        private const val ACTION_SCHEDULE_END = "com.example.action.LOCK_SCHEDULE_END"
        private const val REQ_SCHEDULE_END = 4109
        const val EXTRA_IS_SCHEDULED = "extra_is_scheduled"
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_SCHEDULE_NAME = "extra_schedule_name"
        const val EXTRA_SCHEDULE_TIME_RANGE = "extra_schedule_time_range"
        const val EXTRA_SCHEDULE_END_TIME_MS = "extra_schedule_end_time_ms"
        const val EXTRA_STARTED_EARLY_FROM_WARNING = "extra_started_early_from_warning"

        @Volatile
        var currentSessionStartTimeMs: Long = 0L

        @Volatile
        var isRunning: Boolean = false

        @Volatile
        var isScheduledSession: Boolean = false

        @Volatile
        var isShowingSuccessOverlay: Boolean = false

        @Volatile
        var isMinimizedNow: Boolean = false

        @Volatile
        var minimizeTimestampMs: Long = 0L

        @Volatile
        var hasObservedEssentialAppResume: Boolean = false

        @Volatile
        var currentEssentialAppPackage: String = ""

        fun clampBubblePosition(
            x: Int,
            y: Int,
            viewWidth: Int,
            viewHeight: Int,
            screenWidth: Int,
            screenHeight: Int,
            marginPx: Int
        ): Pair<Int, Int> {
            val safeW = viewWidth.coerceAtLeast(1)
            val safeH = viewHeight.coerceAtLeast(1)
            val maxX = (screenWidth - safeW - marginPx).coerceAtLeast(marginPx)
            val maxY = (screenHeight - safeH - marginPx).coerceAtLeast(marginPx)
            return x.coerceIn(marginPx, maxX) to y.coerceIn(marginPx, maxY)
        }
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceViewModelStore = ViewModelStore()

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = serviceViewModelStore

    private var windowManager: WindowManager? = null
    private var overlayContainer: DraggableOverlayContainer? = null
    private var composeView: ComposeView? = null
    private var currentMinimizedParams: WindowManager.LayoutParams? = null
    private var snapAnimator: ValueAnimator? = null
    private var bubbleX: Int = -1
    private var bubbleY: Int = -1
    private var targetPin: String = ""
    private var startTime: Long = 0
    private var activeScheduleId: String? = null
    private var activeScheduleName: String = "Scheduled Focus"
    private var activeScheduleTimeRange: String = ""
    private var activeScheduleEndTimeMs: Long = 0L
    private var currentEssentialAppLabel: String = "Essential App"

    @Volatile
    private var minimizeTimestamp: Long = 0L

    @Volatile
    private var isMinimizedVolatile: Boolean = false

    @Volatile
    private var isScreenInteractiveVolatile: Boolean = true

    private var isScreenInteractiveState by mutableStateOf(true)
    private var screenStateReceiver: BroadcastReceiver? = null

    private data class ScheduledSuccessPayload(
        val scheduleName: String,
        val durationMs: Long,
        val encouragementMessage: String,
        val isEarlyUnlock: Boolean = false,
        val xpPenalty: Int = 0
    )

    private val isStoppingLock = AtomicBoolean(false)
    private val isHandlingScheduledCompletion = AtomicBoolean(false)
    private val sessionRecorded = AtomicBoolean(false)
    private var pendingHasBlockedNotifications: Boolean = false
    private var waitingForUnlockToShowSuccess: Boolean = false
    private var isMinimizedState = mutableStateOf(false)
    private var isScheduledUiState = mutableStateOf(false)
    private var scheduledSuccessUiState = mutableStateOf<ScheduledSuccessPayload?>(null)
    private var monitorJob: Job? = null
    private var scheduleEndWatchJob: Job? = null
    private var successDismissJob: Job? = null
    private var userPresentReceiver: BroadcastReceiver? = null
    private val serviceJob = SupervisorJob()
    private val scope = CoroutineScope(serviceJob + Dispatchers.IO)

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

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> handleScreenOff()
                    Intent.ACTION_SCREEN_ON -> handleScreenOn()
                }
            }
        }
        screenStateReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    private fun unregisterScreenStateReceiver() {
        screenStateReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        screenStateReceiver = null
    }

    private fun handleScreenOff() {
        isScreenInteractiveVolatile = false
        isScreenInteractiveState = false
        transitionLifecycleToStopped()
        FocusCatEngine.setScreenInteractive(false)
        stopMonitoringForegroundApp()
        scheduleEndWatchJob?.cancel()
        scheduleEndWatchJob = null
        if (isRunning && isScheduledSession && activeScheduleEndTimeMs > 0L) {
            scheduleEndAlarm(activeScheduleEndTimeMs)
        }
    }

    private fun handleScreenOn() {
        isScreenInteractiveVolatile = true
        isScreenInteractiveState = true
        FocusCatEngine.setScreenInteractive(true)
        transitionLifecycleToResumed()
        if (isRunning && isMinimizedVolatile) {
            startMonitoringForegroundApp()
        }
        if (isRunning && isScheduledSession && activeScheduleEndTimeMs > 0L) {
            cancelScheduleEndAlarm()
            if (System.currentTimeMillis() >= activeScheduleEndTimeMs) {
                handleScheduledTimerFinished()
            } else {
                startScheduledEndWatcher()
            }
        }
    }

    private fun buildScheduleEndPendingIntent(flags: Int): PendingIntent {
        val intent = Intent(this, LockService::class.java).apply {
            action = ACTION_SCHEDULE_END
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(this, REQ_SCHEDULE_END, intent, flags)
        } else {
            PendingIntent.getService(this, REQ_SCHEDULE_END, intent, flags)
        }
    }

    private fun scheduleEndAlarm(endTimeMs: Long) {
        if (endTimeMs <= System.currentTimeMillis()) return
        val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = buildScheduleEndPendingIntent(
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMs, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endTimeMs, pi)
            }
        }
    }

    private fun cancelScheduleEndAlarm() {
        val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(this, LockService::class.java).apply {
            action = ACTION_SCHEDULE_END
        }
        val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            PendingIntent.getForegroundService(
                this,
                REQ_SCHEDULE_END,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        } else {
            PendingIntent.getService(
                this,
                REQ_SCHEDULE_END,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
        }
        if (pi != null) {
            runCatching { am.cancel(pi) }
            runCatching { pi.cancel() }
        }
    }

    private fun setMinimized(minimized: Boolean) {
        isMinimizedVolatile = minimized
        isMinimizedNow = minimized
        isMinimizedState.value = minimized
        if (!minimized) {
            hasObservedEssentialAppResume = false
            stopMonitoringForegroundApp()
        } else if (isScreenInteractiveVolatile) {
            startMonitoringForegroundApp()
        }
    }

    private fun persistActiveSession(
        startMs: Long,
        pin: String,
        scheduled: Boolean = isScheduledSession,
        scheduleId: String? = activeScheduleId,
        scheduleName: String = activeScheduleName,
        scheduleRange: String = activeScheduleTimeRange,
        scheduleEndMs: Long = activeScheduleEndTimeMs
    ) {
        getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_ACTIVE_SESSION_START, startMs)
            .putString(KEY_ACTIVE_SESSION_PIN, pin)
            .putBoolean(KEY_ACTIVE_IS_SCHEDULED, scheduled)
            .putString(KEY_ACTIVE_SCHEDULE_ID, scheduleId)
            .putString(KEY_ACTIVE_SCHEDULE_NAME, scheduleName)
            .putString(KEY_ACTIVE_SCHEDULE_RANGE, scheduleRange)
            .putLong(KEY_ACTIVE_SCHEDULE_END_MS, scheduleEndMs)
            .apply()
    }

    private fun clearActiveSession() {
        getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACTIVE_SESSION_START)
            .remove(KEY_ACTIVE_SESSION_PIN)
            .remove(KEY_ACTIVE_IS_SCHEDULED)
            .remove(KEY_ACTIVE_SCHEDULE_ID)
            .remove(KEY_ACTIVE_SCHEDULE_NAME)
            .remove(KEY_ACTIVE_SCHEDULE_RANGE)
            .remove(KEY_ACTIVE_SCHEDULE_END_MS)
            .apply()
    }

    private val transientSystemPackages = setOf(
        "android",
        "com.android.systemui",
        "com.android.intentresolver",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.google.android.packageinstaller",
        "com.lbe.security.miui",
        "com.miui.securitycenter",
        "com.miui.securityadd"
    )

    private fun getHomeLauncherPackages(): Set<String> {
        val homePackages = mutableSetOf<String>()
        try {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            packageManager.queryIntentActivities(homeIntent, 0).forEach { info ->
                info.activityInfo?.packageName?.let { homePackages.add(it) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return homePackages
    }

    private fun getAllowedPackages(): Set<String> {
        val settings = FocusSettingsRepository.getCurrent(this)
        val packages = mutableSetOf<String>()

        for (app in settings.allowedApps) {
            when (app.packageName) {
                FocusSettingsRepository.PRESET_GOOGLE_PKG -> {
                    packages.addAll(FocusSettingsRepository.GOOGLE_PACKAGES)
                }
                FocusSettingsRepository.PRESET_XIAOMI_PKG -> {
                    packages.addAll(FocusSettingsRepository.XIAOMI_PACKAGES)
                }
                FocusSettingsRepository.PRESET_PHONE_PKG -> {
                    packages.addAll(FocusSettingsRepository.PHONE_PACKAGES)
                    try {
                        val telecomManager = getSystemService(Context.TELECOM_SERVICE) as? android.telecom.TelecomManager
                        telecomManager?.defaultDialerPackage?.let { packages.add(it) }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    try {
                        val dialIntent = Intent(Intent.ACTION_DIAL)
                        packageManager.queryIntentActivities(dialIntent, 0).forEach {
                            it.activityInfo?.packageName?.let { pkg -> packages.add(pkg) }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                    try {
                        val callIntent = Intent(Intent.ACTION_CALL_BUTTON)
                        packageManager.queryIntentActivities(callIntent, 0).forEach {
                            it.activityInfo?.packageName?.let { pkg -> packages.add(pkg) }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
                else -> {
                    packages.add(app.packageName)
                    packages.addAll(FocusSettingsRepository.companionPackagesFor(app.packageName))
                    try {
                        packageManager.getLaunchIntentForPackage(app.packageName)
                            ?.resolveActivity(packageManager)
                            ?.packageName
                            ?.let { packages.add(it) }
                    } catch (_: Exception) { }
                    try {
                        val mainIntent = Intent(Intent.ACTION_MAIN).apply {
                            addCategory(Intent.CATEGORY_LAUNCHER)
                            setPackage(app.packageName)
                        }
                        packageManager.queryIntentActivities(mainIntent, 0).forEach { info ->
                            info.activityInfo?.packageName?.let { packages.add(it) }
                            info.activityInfo?.applicationInfo?.packageName?.let { packages.add(it) }
                        }
                    } catch (_: Exception) { }
                }
            }
        }

        return packages
    }

    private fun startMonitoringForegroundApp() {
        if (!isMinimizedVolatile || !isScreenInteractiveVolatile) return
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@launch
            var trackedSessionMinimizeTs = 0L
            var lastQueryTime = 0L
            var sessionAllowedPkg: String? = null
            var firstEssentialResumeTs = 0L
            var pendingHomeDetectedAtMs = 0L
            var lastObservedForegroundPkg: String? = null
            var unauthorizedStreak = 0
            var cachedHomePackages: Set<String> = emptySet()
            var cachedAllowedPackages: Set<String> = emptySet()

            while (isActive && isMinimizedVolatile && isScreenInteractiveVolatile) {
                var pollDelayMs = 400L
                runCatching {
                    if (isMinimizedVolatile) {
                        pollDelayMs = 200L
                        val currentMinimizeTs = minimizeTimestamp
                        if (currentMinimizeTs != trackedSessionMinimizeTs) {
                            trackedSessionMinimizeTs = currentMinimizeTs
                            lastQueryTime = currentMinimizeTs
                            sessionAllowedPkg = null
                            firstEssentialResumeTs = 0L
                            pendingHomeDetectedAtMs = 0L
                            hasObservedEssentialAppResume = false
                            lastObservedForegroundPkg = null
                            unauthorizedStreak = 0
                            cachedHomePackages = getHomeLauncherPackages()
                            cachedAllowedPackages = getAllowedPackages() - cachedHomePackages
                        }

                        val settings = FocusSettingsRepository.getCurrent(this@LockService)
                        val graceMs = settings.appSwitchGraceSeconds * 1000L
                        val now = System.currentTimeMillis()
                        val homePackages = cachedHomePackages

                        val queryStart = minOf(lastQueryTime, now)
                        val events = usageStatsManager.queryEvents(queryStart, now)
                        var latestEventTs = queryStart
                        var instantMaximize = false

                        while (events != null && events.hasNextEvent()) {
                            val event = UsageEvents.Event()
                            events.getNextEvent(event)
                            if (event.timeStamp > latestEventTs) {
                                latestEventTs = event.timeStamp
                            }
                            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                                val pkg = event.packageName
                                if (pkg != null && pkg != packageName && pkg !in transientSystemPackages) {
                                    if (pkg in homePackages) {
                                        if (sessionAllowedPkg != null) {
                                            val settledElapsedMs = if (firstEssentialResumeTs > 0L) {
                                                event.timeStamp - firstEssentialResumeTs
                                            } else {
                                                0L
                                            }
                                            val inColdTrampoline = (event.timeStamp - currentMinimizeTs) < 2_500L &&
                                                settledElapsedMs < 1_800L &&
                                                currentEssentialAppPackage in FocusSettingsRepository.TRAMPOLINE_COLD_START_PACKAGES
                                            lastObservedForegroundPkg = pkg
                                            if (!inColdTrampoline) {
                                                // User already entered the essential app and pressed Home -> snap back immediately!
                                                instantMaximize = true
                                            } else if (pendingHomeDetectedAtMs == 0L) {
                                                pendingHomeDetectedAtMs = now
                                            }
                                        } else if (event.timeStamp >= currentMinimizeTs + 350L) {
                                            lastObservedForegroundPkg = pkg
                                        }
                                    } else {
                                        pendingHomeDetectedAtMs = 0L
                                        if (sessionAllowedPkg == null &&
                                            (event.timeStamp <= currentMinimizeTs + graceMs || pkg in cachedAllowedPackages)
                                        ) {
                                            sessionAllowedPkg = pkg
                                            if (firstEssentialResumeTs == 0L) {
                                                firstEssentialResumeTs = event.timeStamp
                                            }
                                            hasObservedEssentialAppResume = true
                                        }
                                        if (sessionAllowedPkg != null || event.timeStamp >= currentMinimizeTs + 250L) {
                                            lastObservedForegroundPkg = pkg
                                        }
                                    }
                                }
                            }
                        }
                        lastQueryTime = maxOf(lastQueryTime, latestEventTs + 1L)

                        if (pendingHomeDetectedAtMs > 0L &&
                            lastObservedForegroundPkg in homePackages &&
                            now - pendingHomeDetectedAtMs >= 350L
                        ) {
                            instantMaximize = true
                        }

                        if (instantMaximize) {
                            unauthorizedStreak = 0
                            pendingHomeDetectedAtMs = 0L
                            launch(Dispatchers.Main) {
                                if (isMinimizedVolatile) {
                                    setMinimized(false)
                                    updateOverlayState(false)
                                }
                            }
                        } else if (now > currentMinimizeTs + graceMs) {
                            val fgPkg = lastObservedForegroundPkg
                            val isAllowed = fgPkg == null ||
                                fgPkg in cachedAllowedPackages ||
                                fgPkg == sessionAllowedPkg
                            if (!isAllowed) {
                                val isHome = fgPkg in homePackages
                                unauthorizedStreak++
                                if (isHome || unauthorizedStreak >= 2) {
                                    unauthorizedStreak = 0
                                    pendingHomeDetectedAtMs = 0L
                                    launch(Dispatchers.Main) {
                                        if (isMinimizedVolatile) {
                                            setMinimized(false)
                                            updateOverlayState(false)
                                        }
                                    }
                                }
                            } else {
                                unauthorizedStreak = 0
                            }
                        }
                    } else {
                        sessionAllowedPkg = null
                        firstEssentialResumeTs = 0L
                        pendingHomeDetectedAtMs = 0L
                        hasObservedEssentialAppResume = false
                        lastObservedForegroundPkg = null
                        unauthorizedStreak = 0
                        cachedAllowedPackages = emptySet()
                    }
                }
                delay(pollDelayMs)
            }
        }
    }

    private fun stopMonitoringForegroundApp() {
        monitorJob?.cancel()
        monitorJob = null
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        val interactive = isDeviceInteractive()
        isScreenInteractiveVolatile = interactive
        isScreenInteractiveState = interactive
        FocusCatEngine.setScreenInteractive(interactive)
        registerScreenStateReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_SCHEDULE_END) {
            if (isRunning && isScheduledSession && activeScheduleEndTimeMs > 0L && System.currentTimeMillis() >= activeScheduleEndTimeMs) {
                handleScheduledTimerFinished()
            } else if (!isRunning && !isShowingSuccessOverlay) {
                createNotificationChannel()
                val idleNotification = buildServiceNotification(
                    title = "Focus Lock",
                    text = "Finishing scheduled focus session."
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        1,
                        idleNotification,
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                        } else {
                            0
                        }
                    )
                } else {
                    startForeground(1, idleNotification)
                }
                stopSelf()
                return START_NOT_STICKY
            }
            return START_STICKY
        }
        if (action == "MAXIMIZE" || action == "MINIMIZE") {
            if (waitingForUnlockToShowSuccess || scheduledSuccessUiState.value != null) {
                return START_STICKY
            }
            if (overlayContainer == null) {
                if (!isRunning) {
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            if (action == "MAXIMIZE") {
                setMinimized(false)
                updateOverlayState(false)
            } else {
                // Only minimize if not already minimized so launcher activities do not reset
                // minimizeTimestamp or wipe sessionAllowedPkg after launchAllowedApp().
                if (!isMinimizedVolatile) {
                    val now = System.currentTimeMillis()
                    minimizeTimestamp = now
                    minimizeTimestampMs = now
                    hasObservedEssentialAppResume = false
                    setMinimized(true)
                    updateOverlayState(true)
                }
            }
            return START_STICKY
        }

        // If a new lock session starts while waiting for unlock or showing a previous completion screen,
        // cancel the pending completion flow cleanly and start the new session.
        if (waitingForUnlockToShowSuccess || scheduledSuccessUiState.value != null) {
            cancelPendingSuccessFlow()
        }
        val interactive = isDeviceInteractive()
        isScreenInteractiveVolatile = interactive
        isScreenInteractiveState = interactive
        FocusCatEngine.setScreenInteractive(interactive)
        if (isMinimizedVolatile && interactive && monitorJob?.isActive != true) {
            startMonitoringForegroundApp()
        }

        val prefs = getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
        val incomingScheduled = intent?.getBooleanExtra(EXTRA_IS_SCHEDULED, false) == true
        val incomingScheduleId = intent?.getStringExtra(EXTRA_SCHEDULE_ID)
        val startedEarlyFromWarning = intent?.getBooleanExtra(EXTRA_STARTED_EARLY_FROM_WARNING, false) == true

        // Conflict Rule: If a manual OTP session is already active, cancel this scheduled lock for today!
        if (incomingScheduled && isRunning && !isScheduledSession) {
            if (!incomingScheduleId.isNullOrBlank()) {
                FocusScheduleRepository.markSkippedForToday(applicationContext, incomingScheduleId)
            }
            return START_STICKY
        }

        // Do not reset an already-running session for the same schedule (e.g. started early from warning)
        if (incomingScheduled && isRunning && isScheduledSession && !incomingScheduleId.isNullOrBlank() && activeScheduleId == incomingScheduleId) {
            DynamicIslandManager.dismissScheduleWarning(applicationContext, rememberOccurrence = true)
            LivePillManager.dismissScheduleWarning(applicationContext, rememberOccurrence = true)
            return START_STICKY
        }

        // Ignore stale or already-unlocked-early scheduled lock triggers
        if (incomingScheduled && !incomingScheduleId.isNullOrBlank()) {
            val matching = FocusScheduleRepository.getCurrent(applicationContext)
                .schedules
                .firstOrNull { it.id == incomingScheduleId }
            val activeOcc = matching?.let { FocusScheduleRepository.computeNextOccurrence(it) }
            val validOccurrence = matching != null &&
                matching.enabled &&
                (activeOcc?.isCurrentlyActive == true || (startedEarlyFromWarning && activeOcc != null))
            if (!validOccurrence) {
                if (!isRunning && !isShowingSuccessOverlay) {
                    stopSelf()
                }
                return START_NOT_STICKY
            }
        }

        DynamicIslandManager.dismissScheduleWarning(applicationContext, rememberOccurrence = false)
        LivePillManager.dismissScheduleWarning(applicationContext, rememberOccurrence = false)

        if (incomingScheduled) {
            isScheduledSession = true
            isScheduledUiState.value = true
            activeScheduleId = incomingScheduleId
            activeScheduleName = intent?.getStringExtra(EXTRA_SCHEDULE_NAME) ?: "Scheduled Focus"
            activeScheduleTimeRange = intent?.getStringExtra(EXTRA_SCHEDULE_TIME_RANGE) ?: ""
            activeScheduleEndTimeMs = intent?.getLongExtra(EXTRA_SCHEDULE_END_TIME_MS, 0L) ?: 0L
        } else if (intent == null && prefs.getBoolean(KEY_ACTIVE_IS_SCHEDULED, false)) {
            isScheduledSession = true
            isScheduledUiState.value = true
            activeScheduleId = prefs.getString(KEY_ACTIVE_SCHEDULE_ID, null)
            activeScheduleName = prefs.getString(KEY_ACTIVE_SCHEDULE_NAME, null) ?: "Scheduled Focus"
            activeScheduleTimeRange = prefs.getString(KEY_ACTIVE_SCHEDULE_RANGE, null) ?: ""
            activeScheduleEndTimeMs = prefs.getLong(KEY_ACTIVE_SCHEDULE_END_MS, 0L)
        } else if (intent != null && !incomingScheduled) {
            isScheduledSession = false
            isScheduledUiState.value = false
            activeScheduleId = null
        }

        val incomingPin = intent?.getStringExtra("TARGET_PIN") ?: intent?.getStringExtra("PIN")
        if (incomingPin != null) {
            targetPin = incomingPin
        } else if (targetPin.isBlank()) {
            targetPin = prefs.getString(KEY_ACTIVE_SESSION_PIN, null) ?: "000000"
        }

        if (startTime == 0L) {
            val restoredStart = if (intent == null) prefs.getLong(KEY_ACTIVE_SESSION_START, 0L) else 0L
            startTime = if (restoredStart > 0L) restoredStart else System.currentTimeMillis()
            currentSessionStartTimeMs = startTime
            isRunning = true
            isStoppingLock.set(false)
            isHandlingScheduledCompletion.set(false)
            sessionRecorded.set(false)
            pendingHasBlockedNotifications = false
            persistActiveSession(startTime, targetPin)
            if (restoredStart == 0L) {
                val scheduleSubjectId = if (isScheduledSession && !activeScheduleId.isNullOrBlank()) {
                    FocusScheduleRepository.getCurrent(applicationContext)
                        .schedules
                        .firstOrNull { it.id == activeScheduleId }
                        ?.subjectId
                } else {
                    null
                }
                FocusSubjectRepository.startSessionTracking(
                    context = applicationContext,
                    preferredSubjectId = scheduleSubjectId,
                    startTimeMs = startTime
                )
                if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                    NotificationBlockerRepository.startFreshSession(applicationContext)
                }
                NothingFocusWidgetUpdater.scheduleUpdateAll(applicationContext)
                scope.launch {
                    ShareRepository.syncLiveShareOnSessionStart(applicationContext, startTime)
                }
            }
        } else if (incomingPin != null || incomingScheduled) {
            persistActiveSession(startTime, targetPin)
        }

        if (isScheduledSession && activeScheduleEndTimeMs > 0L) {
            scheduleEndAlarm(activeScheduleEndTimeMs)
            if (interactive) {
                startScheduledEndWatcher()
            } else {
                scheduleEndWatchJob?.cancel()
                scheduleEndWatchJob = null
            }
        } else {
            cancelScheduleEndAlarm()
            scheduleEndWatchJob?.cancel()
            scheduleEndWatchJob = null
        }

        createNotificationChannel()
        LivePillManager.onFocusSessionStarted(
            context = applicationContext,
            sessionStartMs = startTime,
            isScheduled = isScheduledSession,
            scheduledEndMs = activeScheduleEndTimeMs.takeIf { it > 0L },
            scheduleName = activeScheduleName
        )
        val notification = buildServiceNotification(
            title = if (isScheduledSession) "Scheduled Focus Active" else "Focus Lock Active",
            text = if (isScheduledSession) {
                "$activeScheduleName · Unlocks automatically when timer finishes."
            } else {
                "Your phone is currently locked for studying."
            }
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                1,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    0
                }
            )
        } else {
            startForeground(1, notification)
        }

        if (interactive) {
            transitionLifecycleToResumed()
        } else {
            transitionLifecycleToStopped()
        }

        showOverlay()

        return START_STICKY
    }

    private fun applyHighRefreshRate(params: WindowManager.LayoutParams) {
        runCatching {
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

    private fun loadOrInitBubblePosition(): Pair<Int, Int> {
        val (screenW, screenH) = getScreenBounds()
        val density = resources.displayMetrics.density
        val marginPx = (12 * density).roundToInt()
        val estimatedW = (180 * density).roundToInt()
        val estimatedH = (56 * density).roundToInt()

        if (bubbleX < 0 || bubbleY < 0) {
            val prefs = getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            bubbleX = prefs.getInt(KEY_BUBBLE_X, -1)
            bubbleY = prefs.getInt(KEY_BUBBLE_Y, -1)
        }
        if (bubbleX < 0 || bubbleY < 0) {
            bubbleX = (screenW - estimatedW - marginPx).coerceAtLeast(marginPx)
            bubbleY = (56 * density).roundToInt()
        }
        val clamped = clampBubblePosition(
            x = bubbleX,
            y = bubbleY,
            viewWidth = (overlayContainer?.width?.takeIf { it > 0 } ?: estimatedW),
            viewHeight = (overlayContainer?.height?.takeIf { it > 0 } ?: estimatedH),
            screenWidth = screenW,
            screenHeight = screenH,
            marginPx = marginPx
        )
        bubbleX = clamped.first
        bubbleY = clamped.second
        return clamped
    }

    private fun saveBubblePosition(x: Int, y: Int) {
        getSharedPreferences(OVERLAY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_BUBBLE_X, x)
            .putInt(KEY_BUBBLE_Y, y)
            .apply()
    }

    private fun updateOverlayState(minimized: Boolean) {
        val container = overlayContainer ?: return
        val cView = composeView ?: return
        val wm = windowManager ?: return

        val settings = FocusSettingsRepository.getCurrent(applicationContext)
        val useDynamicIsland = BuildConfig.ENABLE_DYNAMIC_ISLAND &&
            minimized &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandEssentialAppEnabled &&
            runCatching { Settings.canDrawOverlays(this) }.getOrDefault(false)

        if (BuildConfig.ENABLE_LIVE_PILL) {
            LivePillManager.onEssentialAppChanged(
                context = applicationContext,
                inEssentialApp = minimized,
                appLabel = currentEssentialAppLabel,
                sessionStartMs = if (startTime > 0L) startTime else System.currentTimeMillis(),
                isScheduled = isScheduledSession,
                scheduledEndMs = activeScheduleEndTimeMs.takeIf { it > 0L },
                scheduleName = activeScheduleName
            )
        }

        if (useDynamicIsland) {
            runCatching {
                DynamicIslandManager.showEssentialAppMode(
                    context = applicationContext,
                    appLabel = currentEssentialAppLabel,
                    packageName = currentEssentialAppPackage,
                    sessionStartMs = if (startTime > 0L) startTime else System.currentTimeMillis(),
                    isScheduled = isScheduledSession,
                    scheduledEndMs = activeScheduleEndTimeMs.takeIf { it > 0L },
                    blockedCount = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                        NotificationBlockerRepository.getCurrent(applicationContext).displayedActiveBlockedCount
                    } else {
                        0
                    }
                )
            }
        } else {
            runCatching { DynamicIslandManager.hideEssentialAppMode(applicationContext) }
            if (!minimized && isRunning) {
                runCatching {
                    DynamicIslandManager.onFocusLockVisibilityChanged(
                        context = applicationContext,
                        active = true,
                        bringToFront = true
                    )
                }
            }
        }

        val hideMinimizedOverlay = minimized
        val layoutParams = if (hideMinimizedOverlay) {
            currentMinimizedParams = null
            WindowManager.LayoutParams(
                1,
                1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = 0
                y = 0
            }
        } else if (minimized) {
            val (bx, by) = loadOrInitBubblePosition()
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = bx
                y = by
            }.also { currentMinimizedParams = it }
        } else {
            currentMinimizedParams = null
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_FULLSCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.CENTER
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                applyHighRefreshRate(this)
            }
        }

        val hideSelfView = minimized
        cView.visibility = if (hideSelfView) android.view.View.GONE else android.view.View.VISIBLE
        container.alpha = if (hideSelfView) 0f else 1f
        cView.layoutParams = FrameLayout.LayoutParams(
            when {
                hideSelfView -> 1
                minimized -> FrameLayout.LayoutParams.WRAP_CONTENT
                else -> FrameLayout.LayoutParams.MATCH_PARENT
            },
            when {
                hideSelfView -> 1
                minimized -> FrameLayout.LayoutParams.WRAP_CONTENT
                else -> FrameLayout.LayoutParams.MATCH_PARENT
            }
        )

        @Suppress("DEPRECATION")
        if (minimized) {
            container.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        } else {
            container.systemUiVisibility = (
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                )
        }

        runCatching { wm.updateViewLayout(container, layoutParams) }
    }

    private fun launchAllowedApp(app: AllowedApp) {
        currentEssentialAppLabel = app.label.ifBlank { "Essential App" }
        currentEssentialAppPackage = app.packageName
        val now = System.currentTimeMillis()
        minimizeTimestamp = now
        minimizeTimestampMs = now
        hasObservedEssentialAppResume = false
        setMinimized(true)
        updateOverlayState(true)

        val intent = when (app.packageName) {
            FocusSettingsRepository.PRESET_GOOGLE_PKG -> Intent(this, LensLauncherActivity::class.java)
            FocusSettingsRepository.PRESET_PHONE_PKG -> Intent(this, PhoneLauncherActivity::class.java)
            FocusSettingsRepository.PRESET_XIAOMI_PKG -> Intent(this, XiaomiLauncherActivity::class.java)
            else -> Intent(this, AppLauncherActivity::class.java).apply {
                putExtra(AppLauncherActivity.EXTRA_PACKAGE_NAME, app.packageName)
                putExtra(AppLauncherActivity.EXTRA_APP_LABEL, app.label)
            }
        }.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        startActivity(intent)
    }

    private fun showOverlay() {
        if (overlayContainer != null) return

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val cView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@LockService)
            setViewTreeSavedStateRegistryOwner(this@LockService)
            setViewTreeViewModelStoreOwner(this@LockService)

            setContent {
                val settingsState by FocusSettingsRepository.observe(this@LockService).collectAsState()
                val scheduleState by FocusScheduleRepository.observe(this@LockService).collectAsState()
                val xpState by FocusXpRepository.observe(this@LockService).collectAsState()
                val subjectState by FocusSubjectRepository.observe(this@LockService).collectAsState()
                val iconCache by FocusSettingsRepository.appIconsState.collectAsState()
                val fullColorIconCache by FocusSettingsRepository.fullColorAppIconsState.collectAsState()
                val activeIconCache = if (settingsState.useDefaultAppIcons) fullColorIconCache else iconCache
                MyApplicationTheme(
                    appTheme = settingsState.appTheme,
                    animationsEnabled = isScreenInteractiveState
                ) {
                    val minimized by isMinimizedState
                    val scheduledMode by isScheduledUiState
                    val successPayload by scheduledSuccessUiState

                    if (successPayload != null) {
                        val goalMs = settingsState.dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
                        val dailyPct = ((xpState.todayFocusMs.toFloat() / goalMs.toFloat()) * 100f).toInt().coerceIn(0, 999)
                        ScheduledSuccessScreen(
                            scheduleName = successPayload!!.scheduleName,
                            durationMs = successPayload!!.durationMs,
                            encouragementMessage = successPayload!!.encouragementMessage,
                            dailyGoalPercent = dailyPct,
                            currentStreak = xpState.currentStreak,
                            isEarlyUnlock = successPayload!!.isEarlyUnlock,
                            xpPenalty = successPayload!!.xpPenalty,
                            onDismiss = { stopLock() }
                        )
                    } else if (minimized) {
                        Spacer(modifier = Modifier.size(0.dp))
                    } else if (scheduledMode) {
                        val goalMs = settingsState.dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
                        val dailyPct = ((xpState.todayFocusMs.toFloat() / goalMs.toFloat()) * 100f).toInt().coerceIn(0, 999)
                        LaunchedEffect(settingsState.allowedApps, settingsState.appTheme, settingsState.useDefaultAppIcons) {
                            FocusSettingsRepository.preloadAppIcons(
                                context = this@LockService,
                                apps = settingsState.allowedApps,
                                theme = settingsState.appTheme,
                                useDefaultIcons = settingsState.useDefaultAppIcons
                            )
                        }
                        ScheduledLockScreen(
                            scheduleName = activeScheduleName,
                            timeRangeLabel = activeScheduleTimeRange,
                            startTimeMs = startTime,
                            endTimeMs = activeScheduleEndTimeMs,
                            layoutConfig = scheduleState.layoutConfig,
                            dailyGoalPercent = dailyPct,
                            currentStreak = xpState.currentStreak,
                            allowedApps = settingsState.allowedApps,
                            appLayout = settingsState.lockAppLayout,
                            pillButtonSizeDp = settingsState.minimalPillButtonSizeDp,
                            iconCache = activeIconCache,
                            isPreview = false,
                            quizDifficulty = settingsState.quizDifficulty,
                            hapticKeypad = settingsState.hapticKeypad,
                            autoClearWrongAnswer = settingsState.autoClearWrongPin,
                            activeSubject = subjectState.activeSubject,
                            subjects = subjectState.visibleSubjects,
                            onSelectSubject = { sub ->
                                FocusSubjectRepository.switchSubjectMidSession(this@LockService, sub.id)
                            },
                            onLaunchApp = { app -> launchAllowedApp(app) },
                            onTimerFinished = { handleScheduledTimerFinished() },
                            onEmergencyUnlock = { focusedMs -> handleScheduledEmergencyUnlock(focusedMs) },
                            baseTodayFocusMs = xpState.todayFocusMs,
                            dailyGoalMinutes = settingsState.dailyGoalMinutes,
                            useDefaultAppIcons = settingsState.useDefaultAppIcons
                        )
                    } else {
                        val goalMs = settingsState.dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
                        val dailyPct = ((xpState.todayFocusMs.toFloat() / goalMs.toFloat()) * 100f).toInt().coerceIn(0, 999)
                        LaunchedEffect(settingsState.allowedApps, settingsState.appTheme, settingsState.useDefaultAppIcons) {
                            FocusSettingsRepository.preloadAppIcons(
                                context = this@LockService,
                                apps = settingsState.allowedApps,
                                theme = settingsState.appTheme,
                                useDefaultIcons = settingsState.useDefaultAppIcons
                            )
                        }
                        ManualLockScreen(
                            dailyGoalPercent = dailyPct,
                            currentStreak = xpState.currentStreak,
                            allowedApps = settingsState.allowedApps,
                            appLayout = settingsState.lockAppLayout,
                            minimalPillButtonSizeDp = settingsState.minimalPillButtonSizeDp,
                            showSessionTimer = settingsState.showSessionTimer,
                            hapticKeypad = settingsState.hapticKeypad,
                            autoClearWrongAnswer = settingsState.autoClearWrongPin,
                            quizDifficulty = settingsState.quizDifficulty,
                            sessionStartTimeMs = startTime,
                            iconCache = activeIconCache,
                            activeSubject = subjectState.activeSubject,
                            subjects = subjectState.visibleSubjects,
                            onSelectSubject = { sub ->
                                FocusSubjectRepository.switchSubjectMidSession(this@LockService, sub.id)
                            },
                            onLaunchApp = { app -> launchAllowedApp(app) },
                            onUnlock = { stopLock() },
                            onUnlockWithDuration = { focusedMs -> stopLock(overrideDurationMs = focusedMs) },
                            baseTodayFocusMs = xpState.todayFocusMs,
                            dailyGoalMinutes = settingsState.dailyGoalMinutes,
                            useDefaultAppIcons = settingsState.useDefaultAppIcons
                        )
                    }
                }
            }
        }
        composeView = cView

        val container = DraggableOverlayContainer(this).apply {
            setViewTreeLifecycleOwner(this@LockService)
            setViewTreeSavedStateRegistryOwner(this@LockService)
            setViewTreeViewModelStoreOwner(this@LockService)
            addView(
                cView,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            )
            isFocusableInTouchMode = true
            setOnKeyListener { _, keyCode, _ ->
                keyCode == KeyEvent.KEYCODE_BACK
            }
        }
        overlayContainer = container

        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            applyHighRefreshRate(this)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            cView.requestedFrameRate = 120f
        }
        cView.isFocusableInTouchMode = true
        cView.setOnKeyListener { _, keyCode, _ ->
            keyCode == KeyEvent.KEYCODE_BACK
        }

        @Suppress("DEPRECATION")
        container.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            )

        if (Settings.canDrawOverlays(this)) {
            runCatching { windowManager?.addView(container, layoutParams) }
        }
        runCatching {
            DynamicIslandManager.onFocusLockVisibilityChanged(
                context = applicationContext,
                active = !isMinimizedVolatile,
                inQuiz = false,
                sessionJustStarted = true,
                bringToFront = true
            )
        }
    }

    private inner class DraggableOverlayContainer(context: Context) : FrameLayout(context) {
        private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
        private var downRawX = 0f
        private var downRawY = 0f
        private var startWindowX = 0
        private var startWindowY = 0
        private var isDragging = false

        override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
            if (!isMinimizedState.value) return false
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    snapAnimator?.cancel()
                    downRawX = ev.rawX
                    downRawY = ev.rawY
                    val lp = currentMinimizedParams
                    startWindowX = lp?.x ?: bubbleX
                    startWindowY = lp?.y ?: bubbleY
                    isDragging = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = ev.rawX - downRawX
                    val dy = ev.rawY - downRawY
                    if (hypot(dx.toDouble(), dy.toDouble()) > touchSlop) {
                        isDragging = true
                        performFocusGestureStart()
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isDragging = false
                }
            }
            return false
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (!isMinimizedVolatile) return super.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_MOVE -> {
                    if (isDragging) {
                        val (screenW, screenH) = getScreenBounds()
                        val marginPx = (10 * resources.displayMetrics.density).roundToInt()
                        val rawNewX = startWindowX + (event.rawX - downRawX).roundToInt()
                        val rawNewY = startWindowY + (event.rawY - downRawY).roundToInt()
                        val (clampedX, clampedY) = clampBubblePosition(
                            x = rawNewX,
                            y = rawNewY,
                            viewWidth = width,
                            viewHeight = height,
                            screenWidth = screenW,
                            screenHeight = screenH,
                            marginPx = marginPx
                        )
                        bubbleX = clampedX
                        bubbleY = clampedY
                        currentMinimizedParams?.let { lp ->
                            if (lp.x != clampedX || lp.y != clampedY) {
                                lp.x = clampedX
                                lp.y = clampedY
                                runCatching { windowManager?.updateViewLayout(this, lp) }
                            }
                        }
                        return true
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (isDragging) {
                        isDragging = false
                        val (screenW, _) = getScreenBounds()
                        val marginPx = (10 * resources.displayMetrics.density).roundToInt()
                        val centerX = bubbleX + width / 2
                        val targetEdgeX = if (centerX < screenW / 2) {
                            marginPx
                        } else {
                            (screenW - width - marginPx).coerceAtLeast(marginPx)
                        }
                        val fromX = bubbleX
                        snapAnimator?.cancel()
                        snapAnimator = ValueAnimator.ofInt(fromX, targetEdgeX).apply {
                            duration = 210L
                            interpolator = DecelerateInterpolator()
                            addUpdateListener { anim ->
                                val nextX = anim.animatedValue as Int
                                bubbleX = nextX
                                currentMinimizedParams?.let { lp ->
                                    lp.x = nextX
                                    runCatching { windowManager?.updateViewLayout(this@DraggableOverlayContainer, lp) }
                                }
                            }
                            start()
                        }
                        bubbleX = targetEdgeX
                        saveBubblePosition(targetEdgeX, bubbleY)
                        performFocusGestureEnd()
                        performClick()
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }
    }

    private fun isKeyguardLocked(): Boolean {
        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return km?.isKeyguardLocked == true
    }

    private fun isDeviceLockedOrScreenOff(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val screenOff = pm?.isInteractive == false
        return isKeyguardLocked() || screenOff
    }

    private fun removeOverlayView() {
        runCatching { composeView?.disposeComposition() }
        if (overlayContainer != null) {
            runCatching { windowManager?.removeView(overlayContainer) }
            overlayContainer = null
            composeView = null
        }
    }

    private fun unregisterUnlockReceiver() {
        userPresentReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
        }
        userPresentReceiver = null
    }

    private fun cancelPendingSuccessFlow() {
        unregisterUnlockReceiver()
        successDismissJob?.cancel()
        successDismissJob = null
        waitingForUnlockToShowSuccess = false
        scheduledSuccessUiState.value = null
        isShowingSuccessOverlay = false
        isHandlingScheduledCompletion.set(false)
        sessionRecorded.set(false)
        isStoppingLock.set(false)
        pendingHasBlockedNotifications = false
    }

    private fun startScheduledEndWatcher() {
        scheduleEndWatchJob?.cancel()
        val endMs = activeScheduleEndTimeMs
        if (endMs <= 0L || !isScreenInteractiveVolatile) return
        scheduleEndWatchJob = scope.launch {
            while (isActive && isScreenInteractiveVolatile) {
                val now = System.currentTimeMillis()
                if (now >= endMs) {
                    launch(Dispatchers.Main) {
                        handleScheduledTimerFinished()
                    }
                    break
                }
                delay((endMs - now).coerceIn(250L, 1_000L))
            }
        }
    }

    private fun handleScheduledTimerFinished() {
        if (!isHandlingScheduledCompletion.compareAndSet(false, true)) return

        cancelScheduleEndAlarm()
        scheduleEndWatchJob?.cancel()
        scheduleEndWatchJob = null
        stopMonitoringForegroundApp()

        val completionTimeMs = System.currentTimeMillis()
        val effectiveEndMs = if (activeScheduleEndTimeMs > startTime && startTime > 0L) {
            minOf(completionTimeMs, activeScheduleEndTimeMs)
        } else {
            completionTimeMs
        }
        val finishedScheduleId = activeScheduleId
        val finishedScheduleName = activeScheduleName.ifBlank { "Scheduled Focus" }
        val focusedDurationMs = if (startTime > 0L) {
            (effectiveEndMs - startTime).coerceAtLeast(1_000L)
        } else {
            60_000L
        }

        isShowingSuccessOverlay = true
        finishedScheduleId?.let { id ->
            FocusScheduleRepository.markOneTimeCompleted(applicationContext, id)
        }

        // Persist focus duration, XP, streak, widgets & next alarm immediately at timer completion
        // (not after a potentially long screen-locked wait).
        finalizeSessionDataOnce(effectiveEndMs)

        val payload = ScheduledSuccessPayload(
            scheduleName = finishedScheduleName,
            durationMs = focusedDurationMs,
            encouragementMessage = pickScheduledSuccessMessage(focusedDurationMs)
        )

        if (isDeviceLockedOrScreenOff()) {
            // Remove the strict lock overlay so the user can unlock their phone unimpeded,
            // then show the completion screen immediately after unlock until dismissed.
            DynamicIslandManager.hideEssentialAppMode(applicationContext)
            removeOverlayView()
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.notify(
                    1,
                    buildServiceNotification(
                        title = "Scheduled Focus Complete",
                        text = "$finishedScheduleName finished · Unlock your phone to view your completion message."
                    )
                )
            }
            registerUnlockReceiverForSuccess(payload)
        } else {
            presentSuccessOverlay(payload)
        }
    }

    private fun handleScheduledEmergencyUnlock(focusedDurationMs: Long) {
        if (!isHandlingScheduledCompletion.compareAndSet(false, true)) return

        cancelScheduleEndAlarm()
        scheduleEndWatchJob?.cancel()
        scheduleEndWatchJob = null
        stopMonitoringForegroundApp()

        val nowMs = System.currentTimeMillis()
        val finishedScheduleId = activeScheduleId
        val finishedScheduleName = activeScheduleName.ifBlank { "Scheduled Focus" }
        val recordedDurationMs = focusedDurationMs.coerceAtLeast(1_000L)

        // Prevent any ticker or alarm from re-locking this active schedule window while showing the summary or after dismissal
        isShowingSuccessOverlay = true
        finishedScheduleId?.let { id ->
            FocusScheduleRepository.markActiveOccurrenceEndedEarly(
                context = applicationContext,
                scheduleId = id,
                nowMs = nowMs
            )
        }

        // Persist the elapsed focused time first, then apply the -300 XP early unlock penalty
        finalizeSessionDataOnce(nowMs, overrideDurationMs = recordedDurationMs)
        FocusXpRepository.applyEarlyScheduleUnlockPenalty(
            context = applicationContext,
            scheduleName = finishedScheduleName
        )
        NothingFocusWidgetUpdater.scheduleUpdateAll(applicationContext)

        val payload = ScheduledSuccessPayload(
            scheduleName = finishedScheduleName,
            durationMs = recordedDurationMs,
            encouragementMessage = "You unlocked $finishedScheduleName before its scheduled end time. Your focused time has been saved, and ${FocusXpRepository.EARLY_SCHEDULE_UNLOCK_PENALTY_XP} XP was deducted.",
            isEarlyUnlock = true,
            xpPenalty = FocusXpRepository.EARLY_SCHEDULE_UNLOCK_PENALTY_XP
        )
        presentSuccessOverlay(payload)
    }

    private fun pickScheduledSuccessMessage(durationMs: Long): String {
        val mins = durationMs / 60_000L
        return when {
            mins >= 90L -> "Incredible deep work. You stayed completely locked in for the full block."
            mins >= 45L -> "Strong focus session. You stayed disciplined from start to finish."
            else -> "Well done — you stayed locked in and completed your scheduled focus block."
        }
    }

    private fun registerUnlockReceiverForSuccess(payload: ScheduledSuccessPayload) {
        unregisterUnlockReceiver()
        waitingForUnlockToShowSuccess = true
        val unlockTriggered = AtomicBoolean(false)

        fun onDeviceUnlocked() {
            if (!unlockTriggered.compareAndSet(false, true)) return
            unregisterUnlockReceiver()
            waitingForUnlockToShowSuccess = false
            successDismissJob?.cancel()
            successDismissJob = scope.launch(Dispatchers.Main) {
                // Brief settle so the Android keyguard transition clears before showing the overlay
                delay(180L)
                presentSuccessOverlay(payload)
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_USER_PRESENT -> onDeviceUnlocked()
                    Intent.ACTION_SCREEN_ON -> {
                        if (!isKeyguardLocked()) {
                            onDeviceUnlocked()
                        }
                    }
                }
            }
        }
        userPresentReceiver = receiver

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_EXPORTED)

        // Guard against the race where the user unlocked right between our check and receiver registration
        if (!isDeviceLockedOrScreenOff()) {
            onDeviceUnlocked()
        }
    }

    private fun presentSuccessOverlay(payload: ScheduledSuccessPayload) {
        scheduledSuccessUiState.value = payload
        setMinimized(false)
        // Ensure no small Focus Cat or Quick Return island remains visible on the final Session Complete screen
        DynamicIslandManager.hideEssentialAppMode(applicationContext)
        DynamicIslandManager.onFocusLockVisibilityChanged(
            context = applicationContext,
            active = false,
            inQuiz = false
        )
        LivePillManager.onFocusSessionEnded(applicationContext)

        runCatching {
            val nm = getSystemService(NotificationManager::class.java)
            nm?.notify(
                1,
                buildServiceNotification(
                    title = if (payload.isEarlyUnlock) "Scheduled Lock Ended Early" else "Scheduled Focus Complete",
                    text = if (payload.isEarlyUnlock) {
                        "${payload.scheduleName} unlocked early (-${payload.xpPenalty} XP) · Tap Done to dismiss."
                    } else {
                        "${payload.scheduleName} finished · Tap Done to dismiss."
                    }
                )
            )
        }

        val interactive = isDeviceInteractive()
        isScreenInteractiveVolatile = interactive
        isScreenInteractiveState = interactive
        FocusCatEngine.setScreenInteractive(interactive)

        if (overlayContainer == null) {
            if (interactive) {
                transitionLifecycleToResumed()
            } else {
                transitionLifecycleToStopped()
            }
            showOverlay()
        } else {
            if (!interactive) {
                transitionLifecycleToStopped()
            }
            updateOverlayState(false)
        }

        successDismissJob?.cancel()
        successDismissJob = null
    }

    private fun finalizeSessionDataOnce(endTimeMs: Long, overrideDurationMs: Long? = null): Boolean {
        if (!sessionRecorded.compareAndSet(false, true)) {
            return pendingHasBlockedNotifications
        }

        isRunning = false
        isScheduledSession = false
        isScheduledUiState.value = false
        activeScheduleId = null
        clearActiveSession()

        val capturedStart = startTime
        val duration = when {
            overrideDurationMs != null -> overrideDurationMs.coerceAtLeast(0L)
            capturedStart > 0L -> (endTimeMs - capturedStart).coerceAtLeast(0L)
            else -> 0L
        }
        startTime = 0L
        currentSessionStartTimeMs = 0L
        val appCtx = applicationContext

        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val deliverSummaryViaIsland = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            runCatching { Settings.canDrawOverlays(appCtx) }.getOrDefault(false)
        val hasBlockedNotifications = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            NotificationBlockerRepository.finalizeSessionOnUnlock(
                context = appCtx,
                showInAppSheet = !deliverSummaryViaIsland
            )
        } else {
            false
        }
        pendingHasBlockedNotifications = hasBlockedNotifications

        val finalSubjectData = if (duration > 0L) {
            FocusSubjectRepository.finalizeSessionSegments(
                context = appCtx,
                endTimeMs = endTimeMs,
                totalDurationMs = duration
            )
        } else {
            null
        }

        if (duration > 0L) {
            val beforeXp = FocusXpRepository.getCurrent(appCtx)
            FocusXpRepository.recordCompletedSession(
                context = appCtx,
                sessionStartTimeMs = capturedStart,
                durationMs = duration,
                dailyGoalMinutes = settings.dailyGoalMinutes
            )
            val afterXp = FocusXpRepository.getCurrent(appCtx)
            DynamicIslandManager.evaluateAndEnqueueCelebrations(
                context = appCtx,
                before = beforeXp,
                after = afterXp,
                dailyGoalMinutes = settings.dailyGoalMinutes
            )
            FocusStatsRepository.recordCompletedSession(
                context = appCtx,
                startTimeMs = capturedStart,
                durationMs = duration,
                subjectId = finalSubjectData?.primarySubjectId,
                subjectName = finalSubjectData?.primarySubjectName,
                subjectColorHex = finalSubjectData?.primaryColorHex,
                segments = finalSubjectData?.segments ?: emptyList()
            )

            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { ShareRepository.syncLiveShareOnSessionEnd(appCtx) }
                runCatching { NothingFocusWidgetUpdater.updateAllWidgets(appCtx) }
            }
        } else {
            NothingFocusWidgetUpdater.scheduleUpdateAll(appCtx)
        }

        // Re-arm next upcoming focus schedule cleanly after completion/unlock
        ScheduleAlarmScheduler.syncAllAlarms(
            context = appCtx,
            nowMs = System.currentTimeMillis() + 2_000L,
            triggerIfActiveNow = false
        )

        return hasBlockedNotifications
    }

    private fun stopLock(overrideDurationMs: Long? = null) {
        if (!isStoppingLock.compareAndSet(false, true)) return

        cancelScheduleEndAlarm()
        scheduleEndWatchJob?.cancel()
        scheduleEndWatchJob = null
        successDismissJob?.cancel()
        successDismissJob = null
        unregisterUnlockReceiver()
        waitingForUnlockToShowSuccess = false
        isRunning = false
        isShowingSuccessOverlay = false
        scheduledSuccessUiState.value = null
        snapAnimator?.cancel()
        removeOverlayView()

        val appCtx = applicationContext
        val hasBlockedNotifications = finalizeSessionDataOnce(System.currentTimeMillis(), overrideDurationMs)
        pendingHasBlockedNotifications = false

        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val deliverSummaryViaIsland = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            runCatching { Settings.canDrawOverlays(appCtx) }.getOrDefault(false)

        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER && hasBlockedNotifications && !deliverSummaryViaIsland) {
            runCatching {
                val launchIntent = Intent(appCtx, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_SHOW_UNLOCK_SUMMARY, true)
                }
                startActivity(launchIntent)
            }
        }

        // Single atomic transition: clears Essential App Mode, activates persistent Notification
        // Summary island if applicable, and promotes queued celebrations only when unlocked.
        DynamicIslandManager.onFocusSessionEnded(
            context = appCtx,
            showNotificationSummaryIfAvailable = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
                hasBlockedNotifications &&
                deliverSummaryViaIsland
        )
        LivePillManager.onFocusSessionEnded(appCtx)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        cancelScheduleEndAlarm()
        scheduleEndWatchJob?.cancel()
        successDismissJob?.cancel()
        unregisterScreenStateReceiver()
        unregisterUnlockReceiver()
        waitingForUnlockToShowSuccess = false
        scheduledSuccessUiState.value = null
        isShowingSuccessOverlay = false
        snapAnimator?.cancel()
        isRunning = false
        isScheduledSession = false
        isMinimizedNow = false
        hasObservedEssentialAppResume = false
        currentSessionStartTimeMs = 0L
        DynamicIslandManager.hideEssentialAppMode(applicationContext)
        LivePillManager.onFocusSessionEnded(applicationContext)
        NothingFocusWidgetUpdater.scheduleUpdateAll(applicationContext)
        stopMonitoringForegroundApp()
        scope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        removeOverlayView()
        serviceViewModelStore.clear()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildServiceNotification(title: String, text: String): Notification {
        return Notification.Builder(this, "lock_channel")
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            "lock_channel",
            "Lock Service Channel",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }
}

@Composable
fun LockScreen(
    @Suppress("UNUSED_PARAMETER") targetPin: String = "",
    onLaunchGoogleLens: () -> Unit = {},
    onLaunchPhone: () -> Unit = {},
    onLaunchXiaomiHome: () -> Unit = {},
    onUnlock: () -> Unit,
    allowedApps: List<AllowedApp> = FocusSettingsRepository.DEFAULT_ALLOWED_APPS,
    layout: LockAppLayout = LockAppLayout.PILL_ROW,
    minimalPillButtonSizeDp: Int = FocusSettingsRepository.DEFAULT_PILL_BUTTON_SIZE_DP,
    showSessionTimer: Boolean = true,
    hapticKeypad: Boolean = true,
    autoClearWrongPin: Boolean = true,
    sessionStartTimeMs: Long = System.currentTimeMillis(),
    onLaunchApp: ((AllowedApp) -> Unit)? = null
) {
    val context = LocalContext.current
    val iconCache by FocusSettingsRepository.appIconsState.collectAsState()
    LaunchedEffect(allowedApps) {
        FocusSettingsRepository.preloadAppIcons(context, allowedApps)
    }

    ManualLockScreen(
        dailyGoalPercent = 0,
        currentStreak = 0,
        allowedApps = allowedApps,
        appLayout = layout,
        minimalPillButtonSizeDp = minimalPillButtonSizeDp,
        showSessionTimer = showSessionTimer,
        hapticKeypad = hapticKeypad,
        autoClearWrongAnswer = autoClearWrongPin,
        sessionStartTimeMs = if (sessionStartTimeMs > 0L) sessionStartTimeMs else System.currentTimeMillis(),
        iconCache = iconCache,
        onLaunchApp = { app ->
            if (onLaunchApp != null) {
                onLaunchApp(app)
            } else {
                when (app.packageName) {
                    FocusSettingsRepository.PRESET_GOOGLE_PKG -> onLaunchGoogleLens()
                    FocusSettingsRepository.PRESET_PHONE_PKG -> onLaunchPhone()
                    FocusSettingsRepository.PRESET_XIAOMI_PKG -> onLaunchXiaomiHome()
                }
            }
        },
        onUnlock = onUnlock
    )
}
