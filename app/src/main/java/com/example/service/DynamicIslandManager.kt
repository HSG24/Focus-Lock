package com.example.service

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Rect
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.example.LockService
import com.example.data.DynamicIslandCoexistenceMode
import com.example.data.FocusSchedule
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.FocusXpRepository
import com.example.data.FocusXpState
import com.example.data.NotificationBlockerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class DynamicIslandCelebrationType {
    RANK_UP,
    DAILY_GOAL,
    STREAK
}

@Immutable
data class DynamicIslandCelebration(
    val id: String,
    val type: DynamicIslandCelebrationType,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val xpDeltaText: String = "",
    val rankTitle: String = "",
    val streakDays: Int = 0,
    val goalPercent: Int = 0
)

@Immutable
data class DynamicIslandScheduleWarning(
    val scheduleId: String,
    val scheduleName: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val warningMinutesBefore: Int
) {
    val occurrenceKey: String get() = "${scheduleId}_${startTimeMs}"
}

@Immutable
data class DynamicIslandEssentialApp(
    val appLabel: String,
    val packageName: String,
    val sessionStartMs: Long,
    val isScheduled: Boolean,
    val scheduledEndMs: Long?,
    val blockedCount: Int = 0
)

enum class ActiveIslandKind {
    NONE,
    ALIGNMENT_GUIDE,
    SETTINGS_PREVIEW,
    ESSENTIAL_APP,
    SCHEDULE_WARNING,
    CELEBRATION,
    NOTIFICATION_SUMMARY
}

@Immutable
data class DynamicIslandUiState(
    val essentialApp: DynamicIslandEssentialApp? = null,
    val scheduleWarning: DynamicIslandScheduleWarning? = null,
    val activeCelebration: DynamicIslandCelebration? = null,
    val pendingCelebrationsCount: Int = 0,
    val notificationSummaryPending: Boolean = false,
    val settingsPreviewActive: Boolean = false,
    val alignmentGuideActive: Boolean = false,
    val alignmentGuideToken: Long = 0L,
    val isExpanded: Boolean = false
) {
    val activeKind: ActiveIslandKind
        get() = when {
            essentialApp != null -> ActiveIslandKind.ESSENTIAL_APP
            alignmentGuideActive -> ActiveIslandKind.ALIGNMENT_GUIDE
            settingsPreviewActive -> ActiveIslandKind.SETTINGS_PREVIEW
            notificationSummaryPending && isExpanded -> ActiveIslandKind.NOTIFICATION_SUMMARY
            activeCelebration != null -> ActiveIslandKind.CELEBRATION
            notificationSummaryPending -> ActiveIslandKind.NOTIFICATION_SUMMARY
            scheduleWarning != null -> ActiveIslandKind.SCHEDULE_WARNING
            else -> ActiveIslandKind.NONE
        }

    val hasVisibleIsland: Boolean
        get() = activeKind != ActiveIslandKind.NONE

    val canExpandOnTap: Boolean
        get() = when (activeKind) {
            ActiveIslandKind.NONE,
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.ESSENTIAL_APP -> false
            ActiveIslandKind.SETTINGS_PREVIEW,
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.NOTIFICATION_SUMMARY -> true
        }
}

/**
 * Coordinates all four Dynamic Island features and persistence across process restarts:
 * 1) Essential App Mode (tap returns directly to Focus Lock screen, never expands)
 * 2) Per-Schedule Countdown Warning (tap expands to Large Island with Start Now)
 * 3) Streak, Daily Goal & Rank-Up Celebrations (deferred until Focus Lock AND phone unlock)
 * 4) Post-Session Notification Summary (stays until user opens Large Island & taps OK)
 */
object DynamicIslandManager {
    private const val PREFS_NAME = "focus_dynamic_island_prefs"
    private const val KEY_NOTIF_SUMMARY_PENDING = "notif_summary_pending"
    private const val KEY_PENDING_CELEBRATIONS = "pending_celebrations_json"
    private const val KEY_DISMISSED_WARNING_KEY = "dismissed_warning_key"
    private const val KEY_LAST_GOAL_CELEBRATED_DATE = "last_goal_celebrated_date"
    private const val KEY_LAST_STREAK_CELEBRATED_DATE = "last_streak_celebrated_date"

    private val _uiState = MutableStateFlow(DynamicIslandUiState())
    val uiState: StateFlow<DynamicIslandUiState> = _uiState.asStateFlow()

    private val pendingCelebrations = ArrayDeque<DynamicIslandCelebration>()
    private var initializedFromPrefs = false
    private var alignmentGuideSeq = 0L
    private var lastTapHandledAtMs = 0L

    @Volatile
    internal var serviceStartPending: Boolean = false

    @Synchronized
    fun ensureInitialized(context: Context) {
        val appCtx = context.applicationContext
        if (initializedFromPrefs) return
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val restoredQueue = parseCelebrations(prefs.getString(KEY_PENDING_CELEBRATIONS, "[]"))
        pendingCelebrations.clear()
        pendingCelebrations.addAll(restoredQueue)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val hasSummaryItems = NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
        val notifPending = settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            prefs.getBoolean(KEY_NOTIF_SUMMARY_PENDING, false) &&
            hasSummaryItems
        if (!hasSummaryItems && prefs.getBoolean(KEY_NOTIF_SUMMARY_PENDING, false)) {
            prefs.edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
        }
        initializedFromPrefs = true
        _uiState.value = _uiState.value.copy(
            notificationSummaryPending = notifPending,
            pendingCelebrationsCount = pendingCelebrations.size
        )
    }

    @Synchronized
    fun onMasterEnabledChanged(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (!enabled) {
            val hadUnreadSummary = _uiState.value.notificationSummaryPending ||
                prefs(appCtx).getBoolean(KEY_NOTIF_SUMMARY_PENDING, false)
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
            _uiState.value = DynamicIslandUiState(
                pendingCelebrationsCount = pendingCelebrations.size
            )
            if (hadUnreadSummary && NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()) {
                NotificationBlockerRepository.openLastSummarySheet(appCtx)
            }
            syncServiceLocked(appCtx)
        } else {
            refreshActiveScheduleWarning(appCtx)
            onDeviceOrLockUnlocked(appCtx)
        }
    }

    data class CoexistenceSplitResult(
        val useSplitBubble: Boolean,
        val otherIslandBounds: FocusPowerBlockerAccessibilityService.OtherIslandBounds? = null
    )

    private fun isHotspotActiveFallback(context: Context): Boolean {
        val wifiManager = runCatching {
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        }.getOrNull() ?: return false
        val viaBool = runCatching {
            val method = wifiManager.javaClass.getDeclaredMethod("isWifiApEnabled")
            method.isAccessible = true
            method.invoke(wifiManager) as? Boolean == true
        }.getOrDefault(false)
        if (viaBool) return true
        return runCatching {
            val method = wifiManager.javaClass.getDeclaredMethod("getWifiApState")
            method.isAccessible = true
            val state = method.invoke(wifiManager) as? Int ?: -1
            state == 13 // WifiManager.WIFI_AP_STATE_ENABLED
        }.getOrDefault(false)
    }

    fun isExternalIslandActive(
        context: Context,
        ownOverlayScreenRect: Rect? = null,
        desiredCutoutRect: Rect? = null
    ): Boolean {
        val appCtx = context.applicationContext
        val otherBounds = FocusPowerBlockerAccessibilityService
            .detectOtherActiveIslandBounds(appCtx, ownOverlayScreenRect, desiredCutoutRect)
        if (otherBounds != null) return true

        val audioActive = runCatching {
            val am = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am != null && (
                am.isMusicActive ||
                    am.mode == AudioManager.MODE_IN_CALL ||
                    am.mode == AudioManager.MODE_IN_COMMUNICATION
                )
        }.getOrDefault(false)
        if (audioActive) return true

        if (isHotspotActiveFallback(appCtx)) return true
        return FocusNotificationBlockerService.hasActiveExternalLiveActivity
    }

    fun evaluateCoexistenceSplit(
        context: Context,
        settings: FocusSettingsState,
        ownOverlayScreenRect: Rect? = null,
        desiredCutoutRect: Rect? = null
    ): CoexistenceSplitResult {
        return when (settings.dynamicIslandCoexistenceMode) {
            DynamicIslandCoexistenceMode.CUTOUT -> CoexistenceSplitResult(useSplitBubble = false)
            DynamicIslandCoexistenceMode.ALWAYS_BELOW -> {
                val bounds = FocusPowerBlockerAccessibilityService
                    .detectOtherActiveIslandBounds(
                        context.applicationContext,
                        ownOverlayScreenRect,
                        desiredCutoutRect
                    )
                CoexistenceSplitResult(useSplitBubble = true, otherIslandBounds = bounds)
            }
            DynamicIslandCoexistenceMode.AUTO_STACK -> {
                val appCtx = context.applicationContext
                val detectedBounds = FocusPowerBlockerAccessibilityService
                    .detectOtherActiveIslandBounds(appCtx, ownOverlayScreenRect, desiredCutoutRect)
                if (detectedBounds != null) {
                    CoexistenceSplitResult(
                        useSplitBubble = true,
                        otherIslandBounds = detectedBounds
                    )
                } else if (isExternalIslandActive(appCtx, ownOverlayScreenRect, desiredCutoutRect)) {
                    CoexistenceSplitResult(
                        useSplitBubble = true,
                        otherIslandBounds = null
                    )
                } else {
                    CoexistenceSplitResult(useSplitBubble = false)
                }
            }
        }
    }

    fun shouldStackBelowCutout(
        context: Context,
        settings: FocusSettingsState,
        ownOverlayScreenRect: Rect? = null,
        desiredCutoutRect: Rect? = null
    ): Boolean {
        return evaluateCoexistenceSplit(context, settings, ownOverlayScreenRect, desiredCutoutRect).useSplitBubble
    }

    @Synchronized
    fun showEssentialAppMode(
        context: Context,
        appLabel: String,
        packageName: String,
        sessionStartMs: Long,
        isScheduled: Boolean,
        scheduledEndMs: Long?,
        blockedCount: Int
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandEnabled || !settings.dynamicIslandEssentialAppEnabled) {
            hideEssentialAppMode(appCtx)
            return
        }
        val cleanLabel = appLabel.trim().ifBlank { "Essential App" }
        _uiState.value = _uiState.value.copy(
            essentialApp = DynamicIslandEssentialApp(
                appLabel = cleanLabel,
                packageName = packageName,
                sessionStartMs = sessionStartMs,
                isScheduled = isScheduled,
                scheduledEndMs = scheduledEndMs,
                blockedCount = blockedCount
            ),
            isExpanded = false
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun hideEssentialAppMode(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (_uiState.value.essentialApp == null) return
        _uiState.value = _uiState.value.copy(essentialApp = null)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showScheduleWarning(
        context: Context,
        schedule: FocusSchedule,
        startTimeMs: Long,
        endTimeMs: Long
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandEnabled ||
            !settings.dynamicIslandScheduleWarningEnabled ||
            schedule.warningMinutesBefore <= 0
        ) {
            return
        }
        val nowMs = System.currentTimeMillis()
        if (nowMs >= startTimeMs) return
        // Do not cover active full-screen Focus Lock sessions with a warning
        if (LockService.isRunning) return

        val occurrenceKey = "${schedule.id}_${startTimeMs}"
        val dismissedKey = prefs(appCtx).getString(KEY_DISMISSED_WARNING_KEY, null)
        if (dismissedKey == occurrenceKey) return

        val nextWarning = DynamicIslandScheduleWarning(
            scheduleId = schedule.id,
            scheduleName = schedule.name,
            startTimeMs = startTimeMs,
            endTimeMs = endTimeMs,
            warningMinutesBefore = schedule.warningMinutesBefore
        )
        val currentWarning = _uiState.value.scheduleWarning
        if (currentWarning == nextWarning && DynamicIslandService.isRunning) {
            return
        }

        _uiState.value = _uiState.value.copy(scheduleWarning = nextWarning)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun refreshActiveScheduleWarning(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val existing = _uiState.value.scheduleWarning
        if (!settings.dynamicIslandEnabled ||
            !settings.dynamicIslandScheduleWarningEnabled ||
            LockService.isRunning
        ) {
            if (existing != null) {
                _uiState.value = _uiState.value.copy(
                    scheduleWarning = null,
                    isExpanded = if (_uiState.value.activeKind == ActiveIslandKind.SCHEDULE_WARNING) false else _uiState.value.isExpanded
                )
                syncServiceLocked(appCtx)
            }
            return
        }

        val schedules = FocusScheduleRepository.getCurrent(appCtx).schedules
        val nextWarnWindow = schedules
            .mapNotNull { FocusScheduleRepository.computeNextOccurrence(it, nowMs) }
            .filter { !it.isCurrentlyActive && it.startTimeMs > nowMs && it.schedule.warningMinutesBefore > 0 }
            .minByOrNull { it.startTimeMs }

        if (nextWarnWindow == null) {
            if (existing != null) {
                _uiState.value = _uiState.value.copy(
                    scheduleWarning = null,
                    isExpanded = if (_uiState.value.activeKind == ActiveIslandKind.SCHEDULE_WARNING) false else _uiState.value.isExpanded
                )
                syncServiceLocked(appCtx)
            }
            return
        }

        val warningLeadMs = nextWarnWindow.schedule.warningMinutesBefore * 60_000L
        val warningTriggerMs = nextWarnWindow.startTimeMs - warningLeadMs
        if (nowMs in warningTriggerMs until nextWarnWindow.startTimeMs) {
            showScheduleWarning(
                context = appCtx,
                schedule = nextWarnWindow.schedule,
                startTimeMs = nextWarnWindow.startTimeMs,
                endTimeMs = nextWarnWindow.endTimeMs
            )
        } else if (existing != null) {
            _uiState.value = _uiState.value.copy(
                scheduleWarning = null,
                isExpanded = if (_uiState.value.activeKind == ActiveIslandKind.SCHEDULE_WARNING) false else _uiState.value.isExpanded
            )
            syncServiceLocked(appCtx)
        }
    }

    @Synchronized
    fun dismissScheduleWarning(context: Context, rememberOccurrence: Boolean = false) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value.scheduleWarning ?: return
        if (rememberOccurrence) {
            prefs(appCtx).edit().putString(KEY_DISMISSED_WARNING_KEY, current.occurrenceKey).apply()
        }
        val wasWarningActive = _uiState.value.activeKind == ActiveIslandKind.SCHEDULE_WARNING
        _uiState.value = _uiState.value.copy(
            scheduleWarning = null,
            isExpanded = if (wasWarningActive) false else _uiState.value.isExpanded
        )
        syncServiceLocked(appCtx)
    }

    /**
     * Compares [before] and [after] XP states right after a session completes or stats sync.
     * Enqueues rank-ups, daily goal completions, and streak milestones.
     * If Focus Lock is still active or the device screen/keyguard is locked, the celebration is
     * held safely until the user unlocks!
     */
    @Synchronized
    fun evaluateAndEnqueueCelebrations(
        context: Context,
        before: FocusXpState,
        after: FocusXpState,
        dailyGoalMinutes: Long
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandEnabled || !settings.dynamicIslandCelebrationEnabled) return

        val prefs = prefs(appCtx)
        val todayKey = FocusXpRepository.dateKeyForMs(System.currentTimeMillis())
        val goalMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
        val newlyQueued = mutableListOf<DynamicIslandCelebration>()

        if (after.rank.minXp > before.rank.minXp) {
            newlyQueued.add(
                DynamicIslandCelebration(
                    id = UUID.randomUUID().toString(),
                    type = DynamicIslandCelebrationType.RANK_UP,
                    title = "Rank Up: ${after.rank.title}",
                    subtitle = "Promoted from ${before.rank.title} (${after.rank.badgeCode})",
                    badgeText = after.rank.badgeCode,
                    xpDeltaText = "${after.totalXp} XP",
                    rankTitle = after.rank.title,
                    streakDays = after.currentStreak,
                    goalPercent = ((after.todayFocusMs * 100L) / goalMs).toInt().coerceIn(0, 999)
                )
            )
        }

        val lastGoalDate = prefs.getString(KEY_LAST_GOAL_CELEBRATED_DATE, null)
        if (lastGoalDate != todayKey && before.todayFocusMs < goalMs && after.todayFocusMs >= goalMs) {
            prefs.edit().putString(KEY_LAST_GOAL_CELEBRATED_DATE, todayKey).apply()
            newlyQueued.add(
                DynamicIslandCelebration(
                    id = UUID.randomUUID().toString(),
                    type = DynamicIslandCelebrationType.DAILY_GOAL,
                    title = "Daily Goal Complete!",
                    subtitle = "Reached ${formatGoalDuration(dailyGoalMinutes)} focus target",
                    badgeText = "100% GOAL",
                    xpDeltaText = "+${FocusXpRepository.DAILY_GOAL_BONUS_XP} XP",
                    rankTitle = after.rank.title,
                    streakDays = after.currentStreak,
                    goalPercent = 100
                )
            )
        }

        val lastStreakDate = prefs.getString(KEY_LAST_STREAK_CELEBRATED_DATE, null)
        if (lastStreakDate != todayKey && after.currentStreak > before.currentStreak && after.currentStreak >= 1) {
            prefs.edit().putString(KEY_LAST_STREAK_CELEBRATED_DATE, todayKey).apply()
            val milestoneBadge = when {
                after.currentStreak >= 30 -> "30D+ LEGEND"
                after.currentStreak >= 14 -> "2WK STREAK"
                after.currentStreak >= 7 -> "7D MILESTONE"
                else -> "${after.currentStreak}D STREAK"
            }
            val title = if (after.currentStreak == 1) {
                "Focus Streak Started!"
            } else {
                "${after.currentStreak}-Day Streak!"
            }
            newlyQueued.add(
                DynamicIslandCelebration(
                    id = UUID.randomUUID().toString(),
                    type = DynamicIslandCelebrationType.STREAK,
                    title = title,
                    subtitle = "Kept your momentum alive for ${after.currentStreak} ${if (after.currentStreak == 1) "day" else "days"}",
                    badgeText = milestoneBadge,
                    xpDeltaText = "${after.totalXp} XP",
                    rankTitle = after.rank.title,
                    streakDays = after.currentStreak,
                    goalPercent = ((after.todayFocusMs * 100L) / goalMs).toInt().coerceIn(0, 999)
                )
            )
        }

        if (newlyQueued.isEmpty()) return

        for (item in newlyQueued) {
            pendingCelebrations.addLast(item)
        }
        persistCelebrationQueueLocked(appCtx)
        promoteNextCelebrationIfUnlockedLocked(appCtx)
        syncServiceLocked(appCtx)
    }

    /**
     * Atomically transitions Dynamic Island state when a Focus Lock session ends so we never
     * stop-then-restart the service (which previously could race and drop the Notification Summary).
     */
    @Synchronized
    fun onFocusSessionEnded(
        context: Context,
        showNotificationSummaryIfAvailable: Boolean
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)

        val shouldShowSummary = showNotificationSummaryIfAvailable &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()

        val nextNotifPending = if (shouldShowSummary) {
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, true).apply()
            true
        } else {
            _uiState.value.notificationSummaryPending
        }

        _uiState.value = _uiState.value.copy(
            essentialApp = null,
            notificationSummaryPending = nextNotifPending,
            isExpanded = false
        )

        if (settings.dynamicIslandEnabled && settings.dynamicIslandCelebrationEnabled) {
            promoteNextCelebrationIfUnlockedLocked(appCtx)
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onDeviceOrLockUnlocked(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandEnabled) {
            syncServiceLocked(appCtx)
            return
        }
        if (!settings.dynamicIslandCelebrationEnabled && pendingCelebrations.isNotEmpty()) {
            pendingCelebrations.clear()
            persistCelebrationQueueLocked(appCtx)
        }
        // Restore persistent Notification Summary if unread and not dismissed via OK yet
        val persistedNotifPending = settings.dynamicIslandNotificationSummaryEnabled &&
            prefs(appCtx).getBoolean(KEY_NOTIF_SUMMARY_PENDING, false) &&
            NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
        if (persistedNotifPending && !_uiState.value.notificationSummaryPending) {
            _uiState.value = _uiState.value.copy(notificationSummaryPending = true)
        }
        promoteNextCelebrationIfUnlockedLocked(appCtx)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun dismissActiveCelebration(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val wasCelebration = _uiState.value.activeKind == ActiveIslandKind.CELEBRATION
        _uiState.value = _uiState.value.copy(
            activeCelebration = null,
            isExpanded = if (wasCelebration) false else _uiState.value.isExpanded
        )
        promoteNextCelebrationIfUnlockedLocked(appCtx)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showNotificationSummary(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandEnabled || !settings.dynamicIslandNotificationSummaryEnabled) return
        val hasItems = NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
        if (!hasItems) return

        prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, true).apply()
        _uiState.value = _uiState.value.copy(notificationSummaryPending = true)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun dismissNotificationSummary(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
        val wasNotif = _uiState.value.activeKind == ActiveIslandKind.NOTIFICATION_SUMMARY
        _uiState.value = _uiState.value.copy(
            notificationSummaryPending = false,
            isExpanded = if (wasNotif) false else _uiState.value.isExpanded
        )
        NotificationBlockerRepository.dismissSummarySheet(appCtx)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onNotificationSummarySettingChanged(context: Context, enabled: Boolean) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (!enabled && _uiState.value.notificationSummaryPending) {
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
            _uiState.value = _uiState.value.copy(
                notificationSummaryPending = false,
                isExpanded = if (_uiState.value.activeKind == ActiveIslandKind.NOTIFICATION_SUMMARY) false else _uiState.value.isExpanded
            )
            // Hand back any unread summary to the in-app sheet so nothing is lost
            NotificationBlockerRepository.openLastSummarySheet(appCtx)
            syncServiceLocked(appCtx)
        }
    }

    @Synchronized
    fun showAlignmentGuide(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        alignmentGuideSeq += 1L
        _uiState.value = _uiState.value.copy(
            alignmentGuideActive = true,
            alignmentGuideToken = alignmentGuideSeq,
            isExpanded = false
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun hideAlignmentGuide(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (!_uiState.value.alignmentGuideActive) return
        _uiState.value = _uiState.value.copy(alignmentGuideActive = false)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showSettingsPreview(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        _uiState.value = _uiState.value.copy(
            alignmentGuideActive = false,
            settingsPreviewActive = true,
            isExpanded = false
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun hideSettingsPreview(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (!current.settingsPreviewActive && !current.alignmentGuideActive) return
        val wasPreview = current.activeKind == ActiveIslandKind.SETTINGS_PREVIEW
        _uiState.value = current.copy(
            alignmentGuideActive = false,
            settingsPreviewActive = false,
            isExpanded = if (wasPreview) false else current.isExpanded
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun toggleExpandedOnIslandClick(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastTapHandledAtMs < 240L) return
        lastTapHandledAtMs = now

        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        when (current.activeKind) {
            ActiveIslandKind.ESSENTIAL_APP -> {
                returnToFocusLockScreen(appCtx)
            }
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.NOTIFICATION_SUMMARY,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.SETTINGS_PREVIEW -> {
                _uiState.value = current.copy(isExpanded = !current.isExpanded)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.NONE -> Unit
        }
    }

    @Synchronized
    fun handleOutsideScrimClick(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (!current.isExpanded) return
        when (current.activeKind) {
            ActiveIslandKind.CELEBRATION -> {
                dismissActiveCelebration(appCtx)
            }
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.NOTIFICATION_SUMMARY,
            ActiveIslandKind.SETTINGS_PREVIEW -> {
                _uiState.value = current.copy(isExpanded = false)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.ESSENTIAL_APP,
            ActiveIslandKind.NONE -> {
                _uiState.value = current.copy(isExpanded = false)
                syncServiceLocked(appCtx)
            }
        }
    }

    fun returnToFocusLockScreen(context: Context) {
        val appCtx = context.applicationContext
        if (LockService.isRunning) {
            val intent = Intent(appCtx, LockService::class.java).apply {
                action = LockService.ACTION_MAXIMIZE
            }
            runCatching { appCtx.startService(intent) }
        } else {
            hideEssentialAppMode(appCtx)
        }
    }

    fun triggerStartScheduleEarlyFromWarning(context: Context) {
        val appCtx = context.applicationContext
        val warning = _uiState.value.scheduleWarning ?: return
        dismissScheduleWarning(appCtx, rememberOccurrence = true)
        ScheduleAlarmScheduler.startScheduledLockEarlyFromWarning(appCtx, warning.scheduleId)
    }

    fun isDeviceUnlockedAndInteractive(context: Context): Boolean {
        val appCtx = context.applicationContext
        if (LockService.isRunning || LockService.isShowingSuccessOverlay) return false
        val power = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (power != null && !power.isInteractive) return false
        val km = appCtx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (km != null && km.isKeyguardLocked) return false
        return true
    }

    private fun promoteNextCelebrationIfUnlockedLocked(appCtx: Context) {
        if (_uiState.value.activeCelebration != null) return
        if (pendingCelebrations.isEmpty()) return
        if (!isDeviceUnlockedAndInteractive(appCtx)) {
            _uiState.value = _uiState.value.copy(pendingCelebrationsCount = pendingCelebrations.size)
            return
        }
        val next = pendingCelebrations.removeFirst()
        persistCelebrationQueueLocked(appCtx)
        _uiState.value = _uiState.value.copy(
            activeCelebration = next,
            pendingCelebrationsCount = pendingCelebrations.size
        )
    }

    private fun syncServiceLocked(appCtx: Context) {
        val current = _uiState.value
        val needsWaitingListener = pendingCelebrations.isNotEmpty()
        val shouldKeepServiceAlive = current.hasVisibleIsland || needsWaitingListener
        val canDraw = runCatching { Settings.canDrawOverlays(appCtx) }.getOrDefault(false) ||
            FocusPowerBlockerAccessibilityService.activeInstance != null

        if (!canDraw || !shouldKeepServiceAlive) {
            // Only stop immediately once startForeground() has completed; otherwise the pending
            // onStartCommand() will call startForeground() first and immediately shut down cleanly.
            if (DynamicIslandService.isRunning && DynamicIslandService.isForegroundStarted && !serviceStartPending) {
                runCatching {
                    appCtx.stopService(Intent(appCtx, DynamicIslandService::class.java))
                }
            }
            return
        }

        // If the foreground service is already running and observing uiState, it reacts immediately.
        if (DynamicIslandService.isRunning && DynamicIslandService.isForegroundStarted) {
            return
        }

        val intent = Intent(appCtx, DynamicIslandService::class.java).apply {
            action = DynamicIslandService.ACTION_SYNC
        }
        serviceStartPending = true
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                appCtx.startForegroundService(intent)
            } else {
                appCtx.startService(intent)
            }
            true
        }.getOrElse {
            runCatching {
                appCtx.startService(intent)
                true
            }.getOrDefault(false)
        }
        if (!started) {
            serviceStartPending = false
        }
    }

    private fun prefs(appCtx: Context): SharedPreferences {
        return appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private fun formatGoalDuration(goalMinutes: Long): String {
        val safe = goalMinutes.coerceAtLeast(1L)
        val hours = safe / 60L
        val mins = safe % 60L
        return when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            else -> "${mins}m"
        }
    }

    private fun persistCelebrationQueueLocked(appCtx: Context) {
        val arr = JSONArray()
        for (c in pendingCelebrations) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("type", c.type.name)
                    put("title", c.title)
                    put("subtitle", c.subtitle)
                    put("badgeText", c.badgeText)
                    put("xpDeltaText", c.xpDeltaText)
                    put("rankTitle", c.rankTitle)
                    put("streakDays", c.streakDays)
                    put("goalPercent", c.goalPercent)
                }
            )
        }
        prefs(appCtx).edit().putString(KEY_PENDING_CELEBRATIONS, arr.toString()).apply()
    }

    private fun parseCelebrations(raw: String?): List<DynamicIslandCelebration> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val type = runCatching {
                        DynamicIslandCelebrationType.valueOf(o.optString("type"))
                    }.getOrNull() ?: continue
                    add(
                        DynamicIslandCelebration(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            type = type,
                            title = o.optString("title"),
                            subtitle = o.optString("subtitle"),
                            badgeText = o.optString("badgeText"),
                            xpDeltaText = o.optString("xpDeltaText"),
                            rankTitle = o.optString("rankTitle"),
                            streakDays = o.optInt("streakDays", 0),
                            goalPercent = o.optInt("goalPercent", 0)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
