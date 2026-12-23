package com.example.service

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.example.LockService
import com.example.data.AllowedApp
import com.example.data.FocusSchedule
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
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
    val warningMinutesBefore: Int,
    val occurrenceDateKey: String = "",
    val alreadyDelayed: Boolean = false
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
    FOCUS_CAT,
    QUIZ_CAT,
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
    val calibrationPersistent: Boolean = false,
    val alignmentGuideToken: Long = 0L,
    val focusLockActive: Boolean = false,
    val inUnlockQuiz: Boolean = false,
    val focusCatEnabled: Boolean = true,
    val bringToFrontToken: Long = 0L,
    val isExpanded: Boolean = false
) {
    val activeKind: ActiveIslandKind
        get() = when {
            calibrationPersistent || alignmentGuideActive -> ActiveIslandKind.ALIGNMENT_GUIDE
            essentialApp != null -> ActiveIslandKind.ESSENTIAL_APP
            inUnlockQuiz && focusCatEnabled -> ActiveIslandKind.QUIZ_CAT
            focusLockActive && focusCatEnabled -> ActiveIslandKind.FOCUS_CAT
            settingsPreviewActive -> ActiveIslandKind.SETTINGS_PREVIEW
            activeCelebration != null -> ActiveIslandKind.CELEBRATION
            notificationSummaryPending && pendingCelebrationsCount == 0 -> ActiveIslandKind.NOTIFICATION_SUMMARY
            scheduleWarning != null -> ActiveIslandKind.SCHEDULE_WARNING
            else -> ActiveIslandKind.NONE
        }

    val hasVisibleIsland: Boolean
        get() = activeKind != ActiveIslandKind.NONE

    val isEffectivelyExpanded: Boolean
        get() = activeKind == ActiveIslandKind.QUIZ_CAT || (isExpanded && canExpand)

    val canExpand: Boolean
        get() = when (activeKind) {
            ActiveIslandKind.NONE,
            ActiveIslandKind.ALIGNMENT_GUIDE -> false
            ActiveIslandKind.FOCUS_CAT,
            ActiveIslandKind.QUIZ_CAT,
            ActiveIslandKind.ESSENTIAL_APP,
            ActiveIslandKind.SETTINGS_PREVIEW,
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.NOTIFICATION_SUMMARY -> true
        }

    val canExpandOnTap: Boolean
        get() = when (activeKind) {
            ActiveIslandKind.NONE,
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.QUIZ_CAT -> false
            ActiveIslandKind.FOCUS_CAT,
            ActiveIslandKind.ESSENTIAL_APP,
            ActiveIslandKind.SETTINGS_PREVIEW,
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.NOTIFICATION_SUMMARY -> true
        }

    val canCollapse: Boolean
        get() = activeKind != ActiveIslandKind.QUIZ_CAT
}

/**
 * Coordinates all five Dynamic Island modules and persistence across process restarts:
 * 1) Focus Cat (live Ginger Tabby companion on Focus Lock + auto-expanded Unlock Quiz Judge)
 * 2) Quick Return (Essential App Mode — tap returns to lock, long-press/swipe expands app switcher)
 * 3) Session Heads-Up (Schedule Countdown — expands with Start Now & one-time Delay 10 min)
 * 4) Focus Wins (Streak, Daily Goal & Rank-Up celebrations deferred until unlocked)
 * 5) Missed Alerts (Blocked notification summary — stays until dismissed via OK)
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
    private var bringToFrontSeq = 0L
    private var lastTapHandledAtMs = 0L

    @Volatile
    internal var serviceStartPending: Boolean = false

    @Synchronized
    fun ensureInitialized(context: Context) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        if (initializedFromPrefs) return
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val restoredQueue = parseCelebrations(prefs.getString(KEY_PENDING_CELEBRATIONS, "[]"))
        pendingCelebrations.clear()
        pendingCelebrations.addAll(restoredQueue)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandCelebrationEnabled && pendingCelebrations.isNotEmpty()) {
            pendingCelebrations.clear()
            persistCelebrationQueueLocked(appCtx)
        }
        val hasSummaryItems = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
        } else {
            false
        }
        val notifPending = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            prefs.getBoolean(KEY_NOTIF_SUMMARY_PENDING, false) &&
            hasSummaryItems
        if (!hasSummaryItems && prefs.getBoolean(KEY_NOTIF_SUMMARY_PENDING, false)) {
            prefs.edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
        }
        initializedFromPrefs = true
        _uiState.value = _uiState.value.copy(
            notificationSummaryPending = notifPending,
            pendingCelebrationsCount = pendingCelebrations.size,
            focusCatEnabled = settings.dynamicIslandEnabled && settings.dynamicIslandCatEnabled
        )
    }

    @Synchronized
    fun onMasterEnabledChanged(context: Context, enabled: Boolean) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!enabled) {
            val hadUnreadSummary = _uiState.value.notificationSummaryPending ||
                prefs(appCtx).getBoolean(KEY_NOTIF_SUMMARY_PENDING, false)
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
            FocusCatEngine.stopIfIdle()
            _uiState.value = DynamicIslandUiState(
                pendingCelebrationsCount = pendingCelebrations.size,
                focusLockActive = _uiState.value.focusLockActive,
                inUnlockQuiz = _uiState.value.inUnlockQuiz,
                focusCatEnabled = false
            )
            if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
                hadUnreadSummary &&
                NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
            ) {
                NotificationBlockerRepository.openLastSummarySheet(appCtx)
            }
            syncServiceLocked(appCtx)
        } else {
            _uiState.value = _uiState.value.copy(
                focusCatEnabled = settings.dynamicIslandCatEnabled
            )
            if (_uiState.value.focusLockActive && settings.dynamicIslandCatEnabled) {
                FocusCatEngine.ensureRunning()
            }
            refreshActiveScheduleWarning(appCtx)
            onDeviceOrLockUnlocked(appCtx)
            syncServiceLocked(appCtx)
        }
    }

    @Synchronized
    fun onCatEnabledChanged(context: Context, enabled: Boolean) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val effective = settings.dynamicIslandEnabled && enabled
        val current = _uiState.value
        val wasCat = current.activeKind == ActiveIslandKind.FOCUS_CAT || current.activeKind == ActiveIslandKind.QUIZ_CAT
        _uiState.value = current.copy(
            focusCatEnabled = effective,
            isExpanded = if (!effective && wasCat) false else current.isExpanded
        )
        if (!effective) {
            FocusCatEngine.stopIfIdle()
        } else if (current.focusLockActive || current.inUnlockQuiz || current.essentialApp != null) {
            FocusCatEngine.onModeChanged(
                expanded = _uiState.value.isEffectivelyExpanded,
                inQuiz = current.inUnlockQuiz,
                inEssentialApp = current.essentialApp != null
            )
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onFocusLockVisibilityChanged(
        context: Context,
        active: Boolean,
        inQuiz: Boolean = false,
        sessionJustStarted: Boolean = false,
        bringToFront: Boolean = false
    ) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val catEnabled = settings.dynamicIslandEnabled && settings.dynamicIslandCatEnabled
        if (bringToFront) {
            bringToFrontSeq += 1L
        }
        val current = _uiState.value
        val nextExpanded = when {
            inQuiz && catEnabled -> true
            !active -> false
            else -> current.isExpanded && current.activeKind == ActiveIslandKind.FOCUS_CAT
        }
        _uiState.value = current.copy(
            focusLockActive = active,
            inUnlockQuiz = if (active) inQuiz else false,
            focusCatEnabled = catEnabled,
            bringToFrontToken = bringToFrontSeq,
            isExpanded = nextExpanded
        )
        if (catEnabled && active) {
            if (sessionJustStarted) {
                FocusCatEngine.onSessionStarted()
            }
            FocusCatEngine.onModeChanged(
                expanded = nextExpanded,
                inQuiz = inQuiz,
                inEssentialApp = false
            )
        } else if (!active && current.essentialApp == null) {
            FocusCatEngine.stopIfIdle()
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onUnlockQuizVisibilityChanged(context: Context, inQuiz: Boolean) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val catEnabled = settings.dynamicIslandEnabled && settings.dynamicIslandCatEnabled
        val current = _uiState.value
        if (current.inUnlockQuiz == inQuiz && current.focusCatEnabled == catEnabled) return

        val nextExpanded = if (inQuiz && catEnabled) true else false
        _uiState.value = current.copy(
            inUnlockQuiz = inQuiz,
            focusCatEnabled = catEnabled,
            isExpanded = nextExpanded
        )
        if (catEnabled && (current.focusLockActive || inQuiz)) {
            FocusCatEngine.onModeChanged(
                expanded = nextExpanded,
                inQuiz = inQuiz,
                inEssentialApp = false
            )
        }
        syncServiceLocked(appCtx)
    }

    /**
     * Returns true ONLY when the Focus Cat is actively expanded on the Focus Lock screen
     * (so blocked notification increments wait for the exact paw-swat moment).
     */
    fun shouldHoldBlockedCountForCatSwat(): Boolean {
        val s = _uiState.value
        return s.activeKind == ActiveIslandKind.FOCUS_CAT &&
            s.isExpanded &&
            !s.inUnlockQuiz &&
            s.focusCatEnabled &&
            DynamicIslandService.isRunning
    }

    fun onNotificationBlockedDuringFocus(context: Context, heldForSwat: Boolean) {
        if (!BuildConfig.ENABLE_NOTIFICATION_BLOCKER) return
        val s = _uiState.value
        if (!s.focusCatEnabled || !s.focusLockActive || s.inUnlockQuiz) {
            if (heldForSwat) {
                NotificationBlockerRepository.releaseOneSwattedNotification()
            }
            return
        }
        FocusCatEngine.enqueueNotificationSwat(heldForSwat)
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
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        val catEnabled = settings.dynamicIslandEnabled && settings.dynamicIslandCatEnabled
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
            focusCatEnabled = catEnabled,
            isExpanded = false
        )
        if (catEnabled) {
            FocusCatEngine.onModeChanged(expanded = false, inQuiz = false, inEssentialApp = true)
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun hideEssentialAppMode(context: Context) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (current.essentialApp == null) return
        val wasEssential = current.activeKind == ActiveIslandKind.ESSENTIAL_APP
        _uiState.value = current.copy(
            essentialApp = null,
            isExpanded = if (wasEssential) false else current.isExpanded
        )
        if (current.focusCatEnabled) {
            if (current.focusLockActive) {
                FocusCatEngine.onModeChanged(
                    expanded = _uiState.value.isEffectivelyExpanded,
                    inQuiz = current.inUnlockQuiz,
                    inEssentialApp = false
                )
            } else {
                FocusCatEngine.stopIfIdle()
            }
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showScheduleWarning(
        context: Context,
        schedule: FocusSchedule,
        startTimeMs: Long,
        endTimeMs: Long,
        occurrenceDateKey: String = "",
        alreadyDelayed: Boolean = false
    ) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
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
        if (LockService.isRunning) return

        val occurrenceKey = "${schedule.id}_${startTimeMs}"
        val dismissedKey = prefs(appCtx).getString(KEY_DISMISSED_WARNING_KEY, null)
        if (dismissedKey == occurrenceKey) return

        val nextWarning = DynamicIslandScheduleWarning(
            scheduleId = schedule.id,
            scheduleName = schedule.name,
            startTimeMs = startTimeMs,
            endTimeMs = endTimeMs,
            warningMinutesBefore = schedule.warningMinutesBefore,
            occurrenceDateKey = occurrenceDateKey,
            alreadyDelayed = alreadyDelayed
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
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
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
                endTimeMs = nextWarnWindow.endTimeMs,
                occurrenceDateKey = nextWarnWindow.occurrenceDateKey,
                alreadyDelayed = nextWarnWindow.isDelayed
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
     * Strictly ONE-TIME 10-minute delay for the current upcoming schedule occurrence.
     * Once delayed, the delayed occurrence returns with alreadyDelayed = true and no Delay button.
     */
    fun delayScheduleWarningByTenMinutes(context: Context) {
        val appCtx = context.applicationContext
        val warning = _uiState.value.scheduleWarning ?: return
        if (warning.alreadyDelayed) return

        val dateKey = warning.occurrenceDateKey.ifBlank {
            FocusXpRepository.dateKeyForMs(warning.startTimeMs)
        }
        val applied = FocusScheduleRepository.delayOccurrenceByMinutes(
            context = appCtx,
            scheduleId = warning.scheduleId,
            occurrenceDateKey = dateKey,
            delayMinutes = 10
        )
        if (!applied) return

        dismissScheduleWarning(appCtx, rememberOccurrence = false)
        ScheduleAlarmScheduler.syncAllAlarms(appCtx, triggerIfActiveNow = false)
        refreshActiveScheduleWarning(appCtx)
    }

    @Synchronized
    fun evaluateAndEnqueueCelebrations(
        context: Context,
        before: FocusXpState,
        after: FocusXpState,
        dailyGoalMinutes: Long
    ) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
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

    @Synchronized
    fun onFocusSessionEnded(
        context: Context,
        showNotificationSummaryIfAvailable: Boolean
    ) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        FocusCatEngine.stopIfIdle()

        val shouldShowSummary = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
            showNotificationSummaryIfAvailable &&
            settings.dynamicIslandEnabled &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()

        val nextNotifPending = if (shouldShowSummary) {
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, true).apply()
            true
        } else {
            _uiState.value.notificationSummaryPending
        }

        if (!settings.dynamicIslandCelebrationEnabled && pendingCelebrations.isNotEmpty()) {
            pendingCelebrations.clear()
            persistCelebrationQueueLocked(appCtx)
        }

        val canPromoteNow = settings.dynamicIslandEnabled &&
            settings.dynamicIslandCelebrationEnabled &&
            _uiState.value.activeCelebration == null &&
            pendingCelebrations.isNotEmpty() &&
            isDeviceUnlockedAndInteractive(appCtx)
        val promotedCelebration = if (canPromoteNow) {
            val next = pendingCelebrations.removeFirst()
            persistCelebrationQueueLocked(appCtx)
            next
        } else {
            _uiState.value.activeCelebration
        }

        _uiState.value = _uiState.value.copy(
            essentialApp = null,
            focusLockActive = false,
            inUnlockQuiz = false,
            activeCelebration = promotedCelebration,
            pendingCelebrationsCount = pendingCelebrations.size,
            notificationSummaryPending = nextNotifPending,
            isExpanded = false
        )

        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onDeviceOrLockUnlocked(context: Context) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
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
        val persistedNotifPending = BuildConfig.ENABLE_NOTIFICATION_BLOCKER &&
            settings.dynamicIslandNotificationSummaryEnabled &&
            prefs(appCtx).getBoolean(KEY_NOTIF_SUMMARY_PENDING, false) &&
            NotificationBlockerRepository.getCurrent(appCtx).lastSessionSummary.isNotEmpty()
        if (persistedNotifPending && !_uiState.value.notificationSummaryPending) {
            _uiState.value = _uiState.value.copy(notificationSummaryPending = true)
        }
        promoteNextCelebrationIfUnlockedLocked(appCtx)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun dismissActiveCelebration(
        context: Context,
        expectedCelebrationId: String? = null
    ) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        val active = current.activeCelebration ?: return
        if (expectedCelebrationId != null && active.id != expectedCelebrationId) return
        val wasCelebration = current.activeKind == ActiveIslandKind.CELEBRATION
        _uiState.value = current.copy(
            activeCelebration = null,
            isExpanded = if (wasCelebration) false else current.isExpanded
        )
        promoteNextCelebrationIfUnlockedLocked(appCtx)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showNotificationSummary(context: Context) {
        if (!BuildConfig.ENABLE_NOTIFICATION_BLOCKER) return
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
        // Clear log identically to the in-app "Done" button so unread alerts never linger in-app!
        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            NotificationBlockerRepository.clearSummaryLog(appCtx)
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun onNotificationSummarySettingChanged(context: Context, enabled: Boolean) {
        if (!BuildConfig.ENABLE_NOTIFICATION_BLOCKER) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        if (!enabled && _uiState.value.notificationSummaryPending) {
            prefs(appCtx).edit().putBoolean(KEY_NOTIF_SUMMARY_PENDING, false).apply()
            _uiState.value = _uiState.value.copy(
                notificationSummaryPending = false,
                isExpanded = if (_uiState.value.activeKind == ActiveIslandKind.NOTIFICATION_SUMMARY) false else _uiState.value.isExpanded
            )
            NotificationBlockerRepository.openLastSummarySheet(appCtx)
            syncServiceLocked(appCtx)
        }
    }

    @Synchronized
    fun setPersistentCalibrationMode(context: Context, active: Boolean) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        alignmentGuideSeq += 1L
        _uiState.value = _uiState.value.copy(
            calibrationPersistent = active,
            alignmentGuideActive = active,
            alignmentGuideToken = alignmentGuideSeq,
            isExpanded = false
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showAlignmentGuide(context: Context) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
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
        if (_uiState.value.calibrationPersistent) return
        if (!_uiState.value.alignmentGuideActive) return
        _uiState.value = _uiState.value.copy(alignmentGuideActive = false)
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun showSettingsPreview(context: Context) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        _uiState.value = _uiState.value.copy(
            calibrationPersistent = false,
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
        if (!current.settingsPreviewActive && !current.alignmentGuideActive && !current.calibrationPersistent) return
        val wasPreview = current.activeKind == ActiveIslandKind.SETTINGS_PREVIEW
        _uiState.value = current.copy(
            calibrationPersistent = false,
            alignmentGuideActive = false,
            settingsPreviewActive = false,
            isExpanded = if (wasPreview) false else current.isExpanded
        )
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun expandFromSwipe(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (current.isEffectivelyExpanded) return
        when (current.activeKind) {
            ActiveIslandKind.FOCUS_CAT -> {
                _uiState.value = current.copy(isExpanded = true)
                FocusCatEngine.onModeChanged(expanded = true, inQuiz = false, inEssentialApp = false)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.ESSENTIAL_APP -> {
                _uiState.value = current.copy(isExpanded = true)
                FocusCatEngine.onModeChanged(expanded = true, inQuiz = false, inEssentialApp = true)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.NOTIFICATION_SUMMARY,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.SETTINGS_PREVIEW -> {
                _uiState.value = current.copy(isExpanded = true)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.QUIZ_CAT,
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.NONE -> Unit
        }
    }

    @Synchronized
    fun collapseFromSwipe(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (!current.canCollapse || !current.isExpanded) return
        _uiState.value = current.copy(isExpanded = false)
        when (current.activeKind) {
            ActiveIslandKind.FOCUS_CAT ->
                FocusCatEngine.onModeChanged(expanded = false, inQuiz = false, inEssentialApp = false)
            ActiveIslandKind.ESSENTIAL_APP ->
                FocusCatEngine.onModeChanged(expanded = false, inQuiz = false, inEssentialApp = true)
            else -> Unit
        }
        syncServiceLocked(appCtx)
    }

    @Synchronized
    fun toggleExpandedOnIslandClick(context: Context) {
        val now = System.currentTimeMillis()
        if (now - lastTapHandledAtMs < 200L) return
        lastTapHandledAtMs = now

        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        when (current.activeKind) {
            ActiveIslandKind.ESSENTIAL_APP -> {
                val nextExpanded = !current.isExpanded
                _uiState.value = current.copy(isExpanded = nextExpanded)
                FocusCatEngine.onModeChanged(expanded = nextExpanded, inQuiz = false, inEssentialApp = true)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.FOCUS_CAT -> {
                val nextExpanded = !current.isExpanded
                _uiState.value = current.copy(isExpanded = nextExpanded)
                FocusCatEngine.onModeChanged(expanded = nextExpanded, inQuiz = false, inEssentialApp = false)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.NOTIFICATION_SUMMARY,
            ActiveIslandKind.CELEBRATION,
            ActiveIslandKind.SETTINGS_PREVIEW -> {
                _uiState.value = current.copy(isExpanded = !current.isExpanded)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.QUIZ_CAT,
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.NONE -> Unit
        }
    }

    @Synchronized
    fun handleOutsideScrimClick(context: Context) {
        val appCtx = context.applicationContext
        ensureInitialized(appCtx)
        val current = _uiState.value
        if (!current.isExpanded || !current.canCollapse) return
        when (current.activeKind) {
            ActiveIslandKind.CELEBRATION -> {
                dismissActiveCelebration(appCtx)
            }
            ActiveIslandKind.FOCUS_CAT -> {
                _uiState.value = current.copy(isExpanded = false)
                FocusCatEngine.onModeChanged(expanded = false, inQuiz = false, inEssentialApp = false)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.ESSENTIAL_APP -> {
                _uiState.value = current.copy(isExpanded = false)
                FocusCatEngine.onModeChanged(expanded = false, inQuiz = false, inEssentialApp = true)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.SCHEDULE_WARNING,
            ActiveIslandKind.NOTIFICATION_SUMMARY,
            ActiveIslandKind.SETTINGS_PREVIEW -> {
                _uiState.value = current.copy(isExpanded = false)
                syncServiceLocked(appCtx)
            }
            ActiveIslandKind.QUIZ_CAT,
            ActiveIslandKind.ALIGNMENT_GUIDE,
            ActiveIslandKind.NONE -> Unit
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
        if (pendingCelebrations.isEmpty()) {
            if (_uiState.value.pendingCelebrationsCount != 0) {
                _uiState.value = _uiState.value.copy(pendingCelebrationsCount = 0)
            }
            return
        }
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.dynamicIslandCelebrationEnabled) {
            pendingCelebrations.clear()
            persistCelebrationQueueLocked(appCtx)
            _uiState.value = _uiState.value.copy(pendingCelebrationsCount = 0)
            return
        }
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
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return
        val current = _uiState.value
        val needsWaitingListener = pendingCelebrations.isNotEmpty()
        val shouldKeepServiceAlive = current.hasVisibleIsland || needsWaitingListener
        val canDraw = runCatching { Settings.canDrawOverlays(appCtx) }.getOrDefault(false) ||
            FocusPowerBlockerAccessibilityService.activeInstance != null

        if (!canDraw || !shouldKeepServiceAlive) {
            if (DynamicIslandService.isRunning && DynamicIslandService.isForegroundStarted && !serviceStartPending) {
                runCatching {
                    appCtx.stopService(Intent(appCtx, DynamicIslandService::class.java))
                }
            }
            return
        }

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
