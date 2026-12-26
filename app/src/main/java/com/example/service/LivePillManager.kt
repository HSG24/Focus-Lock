package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.LockService
import com.example.MainActivity
import com.example.data.FocusSchedule
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LivePillScheduleWarningState(
    val scheduleId: String,
    val scheduleName: String,
    val startTimeMs: Long,
    val endTimeMs: Long,
    val warningMinutesBefore: Int,
    val occurrenceDateKey: String = "",
    val alreadyDelayed: Boolean = false
) {
    val occurrenceKey: String get() = "${scheduleId}_$startTimeMs"
}

data class LivePillSessionState(
    val isFocusLockActive: Boolean = false,
    val isInEssentialApp: Boolean = false,
    val essentialAppLabel: String = "",
    val sessionStartMs: Long = 0L,
    val isScheduled: Boolean = false,
    val scheduledEndMs: Long? = null,
    val scheduleName: String = ""
)

/**
 * Native Android 16 (API 36) Promoted Ongoing Notification ("Live Pill") engine for Standard APK.
 *
 * Uses [Notification.ProgressStyle], [Notification.Builder.setRequestPromotedOngoing], and
 * [Notification.Builder.setShortCriticalText] on Android 16+ (falling back cleanly to standard
 * ongoing progress notifications on Android 7–15) without requiring Accessibility or Draw Over
 * status bar overlays.
 */
object LivePillManager {
    private const val CHANNEL_ID = "focus_live_pill_updates"
    private const val NOTIFICATION_ID = 4202
    private const val PREFS_NAME = "focus_live_pill_state"
    private const val KEY_DISMISSED_WARNING_KEY = "dismissed_warning_key"

    const val ACTION_START_SCHEDULE_NOW = "com.example.action.LIVE_PILL_START_NOW"
    const val ACTION_DELAY_SCHEDULE_10M = "com.example.action.LIVE_PILL_DELAY_10M"
    const val ACTION_DISMISS_WARNING = "com.example.action.LIVE_PILL_DISMISS_WARNING"
    const val ACTION_RETURN_TO_LOCK = "com.example.action.LIVE_PILL_RETURN_TO_LOCK"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var screenStateReceiver: BroadcastReceiver? = null
    private var registeredAppContext: Context? = null

    private fun isDeviceInteractive(appCtx: Context): Boolean =
        runCatching { (appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isInteractive }
            .getOrNull() ?: true

    private fun ensureScreenReceiverRegistered(appCtx: Context) {
        if (screenStateReceiver != null) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val targetCtx = context?.applicationContext ?: registeredAppContext ?: return
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        synchronized(this@LivePillManager) {
                            tickerJob?.cancel()
                            tickerJob = null
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        synchronized(this@LivePillManager) {
                            if (sessionState.isFocusLockActive) {
                                syncNotificationLocked(targetCtx)
                            } else {
                                refreshActiveScheduleWarning(targetCtx)
                            }
                        }
                    }
                }
            }
        }
        runCatching {
            ContextCompat.registerReceiver(appCtx, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
            screenStateReceiver = receiver
            registeredAppContext = appCtx
        }
    }

    private fun unregisterScreenReceiverIfNeeded() {
        val receiver = screenStateReceiver ?: return
        val ctx = registeredAppContext
        screenStateReceiver = null
        registeredAppContext = null
        if (ctx != null) {
            runCatching { ctx.unregisterReceiver(receiver) }
        }
    }

    @Volatile
    private var sessionState = LivePillSessionState()

    @Volatile
    private var warningState: LivePillScheduleWarningState? = null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canPostPromotedLiveUpdates(context: Context): Boolean {
        if (!hasNotificationPermission(context)) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return false
            return runCatching { nm.canPostPromotedNotifications() }.getOrDefault(false)
        }
        return true
    }

    fun openNotificationPromotionSettings(context: Context) {
        val appCtx = context.applicationContext
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, appCtx.packageName)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, appCtx.packageName)
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${appCtx.packageName}")
            )
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { appCtx.startActivity(intent) }.onFailure {
            runCatching {
                appCtx.startActivity(
                    Intent(
                        Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    ).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, appCtx.packageName)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }

    @Synchronized
    fun onFocusSessionStarted(
        context: Context,
        sessionStartMs: Long,
        isScheduled: Boolean,
        scheduledEndMs: Long?,
        scheduleName: String = ""
    ) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        sessionState = LivePillSessionState(
            isFocusLockActive = true,
            isInEssentialApp = false,
            essentialAppLabel = "",
            sessionStartMs = sessionStartMs,
            isScheduled = isScheduled,
            scheduledEndMs = scheduledEndMs,
            scheduleName = scheduleName
        )
        warningState = null
        syncNotificationLocked(appCtx)
    }

    @Synchronized
    fun onEssentialAppChanged(
        context: Context,
        inEssentialApp: Boolean,
        appLabel: String = "",
        sessionStartMs: Long = sessionState.sessionStartMs,
        isScheduled: Boolean = sessionState.isScheduled,
        scheduledEndMs: Long? = sessionState.scheduledEndMs,
        scheduleName: String = sessionState.scheduleName
    ) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        sessionState = sessionState.copy(
            isFocusLockActive = true,
            isInEssentialApp = inEssentialApp,
            essentialAppLabel = appLabel,
            sessionStartMs = if (sessionStartMs > 0L) sessionStartMs else System.currentTimeMillis(),
            isScheduled = isScheduled,
            scheduledEndMs = scheduledEndMs,
            scheduleName = scheduleName
        )
        syncNotificationLocked(appCtx)
    }

    @Synchronized
    fun onFocusSessionEnded(context: Context) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        sessionState = LivePillSessionState()
        syncNotificationLocked(appCtx)
        refreshActiveScheduleWarning(appCtx)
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
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.livePillEnabled || !settings.livePillScheduleHeadsUpEnabled || schedule.warningMinutesBefore <= 0) {
            return
        }
        val now = System.currentTimeMillis()
        if (now >= startTimeMs) return
        val occurrenceKey = "${schedule.id}_$startTimeMs"
        val dismissedKey = prefs(appCtx).getString(KEY_DISMISSED_WARNING_KEY, null)
        if (dismissedKey == occurrenceKey) return

        warningState = LivePillScheduleWarningState(
            scheduleId = schedule.id,
            scheduleName = schedule.name.ifBlank { "Scheduled Focus" },
            startTimeMs = startTimeMs,
            endTimeMs = endTimeMs,
            warningMinutesBefore = schedule.warningMinutesBefore,
            occurrenceDateKey = occurrenceDateKey.ifBlank { FocusScheduleRepository.todayDateKey(startTimeMs) },
            alreadyDelayed = alreadyDelayed
        )
        syncNotificationLocked(appCtx)
    }

    @Synchronized
    fun refreshActiveScheduleWarning(context: Context, nowMs: Long = System.currentTimeMillis()) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.livePillEnabled) {
            if (warningState != null) {
                warningState = null
                syncNotificationLocked(appCtx)
            }
            return
        }

        val current = warningState
        if (current != null && nowMs >= current.startTimeMs) {
            warningState = null
        }

        if (sessionState.isFocusLockActive) {
            if (warningState != null) {
                warningState = null
            }
            syncNotificationLocked(appCtx)
            return
        }

        if (!settings.livePillScheduleHeadsUpEnabled) {
            if (warningState != null) {
                warningState = null
                syncNotificationLocked(appCtx)
            }
            return
        }

        val nextOccurrence = FocusScheduleRepository.getCurrent(appCtx).schedules
            .mapNotNull { FocusScheduleRepository.computeNextOccurrence(it, nowMs) }
            .filter { !it.isCurrentlyActive && it.startTimeMs > nowMs && it.schedule.warningMinutesBefore > 0 }
            .minByOrNull { it.startTimeMs }

        if (nextOccurrence != null) {
            val triggerMs = nextOccurrence.startTimeMs - nextOccurrence.schedule.warningMinutesBefore * 60_000L
            if (nowMs in triggerMs until nextOccurrence.startTimeMs) {
                val occKey = "${nextOccurrence.schedule.id}_${nextOccurrence.startTimeMs}"
                val dismissedKey = prefs(appCtx).getString(KEY_DISMISSED_WARNING_KEY, null)
                if (dismissedKey != occKey) {
                    warningState = LivePillScheduleWarningState(
                        scheduleId = nextOccurrence.schedule.id,
                        scheduleName = nextOccurrence.schedule.name.ifBlank { "Scheduled Focus" },
                        startTimeMs = nextOccurrence.startTimeMs,
                        endTimeMs = nextOccurrence.endTimeMs,
                        warningMinutesBefore = nextOccurrence.schedule.warningMinutesBefore,
                        occurrenceDateKey = nextOccurrence.occurrenceDateKey,
                        alreadyDelayed = nextOccurrence.isDelayed
                    )
                }
            } else if (warningState != null && warningState?.startTimeMs != nextOccurrence.startTimeMs) {
                warningState = null
            }
        } else {
            warningState = null
        }

        syncNotificationLocked(appCtx)
    }

    @Synchronized
    fun dismissScheduleWarning(context: Context, rememberOccurrence: Boolean) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val current = warningState
        if (rememberOccurrence && current != null) {
            prefs(appCtx).edit().putString(KEY_DISMISSED_WARNING_KEY, current.occurrenceKey).apply()
        }
        warningState = null
        syncNotificationLocked(appCtx)
    }

    @Synchronized
    fun triggerStartScheduleNow(context: Context) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val w = warningState
        if (w == null) {
            cancelNotificationAndTicker(appCtx)
            return
        }
        warningState = null
        cancelNotificationAndTicker(appCtx)
        val started = ScheduleAlarmScheduler.startScheduledLockEarlyFromWarning(
            context = appCtx,
            scheduleId = w.scheduleId
        )
        if (!started && LockService.isRunning) {
            val intent = Intent(appCtx, LockService::class.java).apply {
                action = LockService.ACTION_MAXIMIZE
            }
            runCatching { appCtx.startService(intent) }
        }
    }

    @Synchronized
    fun delayScheduleWarningByTenMinutes(context: Context) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val w = warningState ?: return
        if (w.alreadyDelayed) return
        val occKey = w.occurrenceDateKey.ifBlank { FocusScheduleRepository.todayDateKey(w.startTimeMs) }
        val applied = FocusScheduleRepository.delayOccurrenceByMinutes(
            context = appCtx,
            scheduleId = w.scheduleId,
            occurrenceDateKey = occKey,
            delayMinutes = 10
        )
        if (!applied) return
        warningState = null
        cancelNotificationAndTicker(appCtx)
        ScheduleAlarmScheduler.syncAllAlarms(appCtx, triggerIfActiveNow = false)
        refreshActiveScheduleWarning(appCtx)
    }

    @Synchronized
    fun onSettingsChanged(context: Context) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.livePillEnabled) {
            warningState = null
            cancelNotificationAndTicker(appCtx)
            return
        }
        refreshActiveScheduleWarning(appCtx)
        syncNotificationLocked(appCtx)
    }

    private fun syncNotificationLocked(appCtx: Context) {
        if (!BuildConfig.ENABLE_LIVE_PILL) {
            cancelNotificationAndTicker(appCtx)
            return
        }
        val settings = FocusSettingsRepository.getCurrent(appCtx)
        if (!settings.livePillEnabled || !hasNotificationPermission(appCtx)) {
            cancelNotificationAndTicker(appCtx)
            return
        }

        val shouldShowSessionPill = shouldShowActiveSessionPill(settings)
        val shouldShowWarningPill = !sessionState.isFocusLockActive &&
            warningState != null &&
            settings.livePillScheduleHeadsUpEnabled

        if (!shouldShowSessionPill && !shouldShowWarningPill) {
            cancelNotificationAndTicker(appCtx)
            return
        }

        postCurrentNotification(appCtx, settings)
        ensureScreenReceiverRegistered(appCtx)
        if (isDeviceInteractive(appCtx)) {
            ensureTickerRunning(appCtx)
        } else {
            tickerJob?.cancel()
            tickerJob = null
        }
    }

    private fun shouldShowActiveSessionPill(settings: FocusSettingsState): Boolean {
        if (!sessionState.isFocusLockActive) return false
        if (sessionState.isInEssentialApp && settings.livePillEssentialAppTimerEnabled) return true
        if (sessionState.isScheduled && settings.livePillScheduleTimerEnabled) return true
        return false
    }

    private fun ensureTickerRunning(appCtx: Context) {
        if (!isDeviceInteractive(appCtx)) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                if (!isDeviceInteractive(appCtx)) {
                    tickerJob = null
                    break
                }
                delay(1_000L)
                if (!isDeviceInteractive(appCtx)) {
                    tickerJob = null
                    break
                }
                val settings = FocusSettingsRepository.getCurrent(appCtx)
                if (!settings.livePillEnabled || !hasNotificationPermission(appCtx)) {
                    cancelNotificationAndTicker(appCtx)
                    break
                }
                val now = System.currentTimeMillis()
                val w = warningState
                if (w != null && now >= w.startTimeMs) {
                    warningState = null
                    ScheduleAlarmScheduler.triggerActiveScheduleIfDue(appCtx, now)
                }
                if (!shouldShowActiveSessionPill(settings) && warningState == null) {
                    cancelNotificationAndTicker(appCtx)
                    break
                }
                postCurrentNotification(appCtx, settings, now)
            }
        }
    }

    private fun cancelNotificationAndTicker(appCtx: Context) {
        tickerJob?.cancel()
        tickerJob = null
        unregisterScreenReceiverIfNeeded()
        val nm = appCtx.getSystemService(NotificationManager::class.java)
        runCatching { nm?.cancel(NOTIFICATION_ID) }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null || existing.importance < NotificationManager.IMPORTANCE_LOW) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Live Pill Status",
                    // Must not be IMPORTANCE_MIN so Android 16 promotes Live Updates cleanly
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Shows live focus timers and schedule countdowns as an Android 16 Live Pill."
                    setSound(null, null)
                    enableVibration(false)
                    setShowBadge(false)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    private fun postCurrentNotification(
        appCtx: Context,
        settings: FocusSettingsState,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val nm = appCtx.getSystemService(NotificationManager::class.java) ?: return
        ensureChannel(nm)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(appCtx, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(appCtx)
        }

        val session = sessionState
        val warning = warningState

        val shortText: String
        val title: String
        val bodyText: String
        val progressPercent: Int
        val contentPendingIntent: PendingIntent

        if (session.isFocusLockActive && shouldShowActiveSessionPill(settings)) {
            if (session.isScheduled && (session.scheduledEndMs ?: 0L) > nowMs) {
                val endMs = session.scheduledEndMs ?: nowMs
                val startMs = session.sessionStartMs.takeIf { it > 0L && it < endMs } ?: (endMs - 3_600_000L)
                val totalMs = (endMs - startMs).coerceAtLeast(1_000L)
                val remainingMs = (endMs - nowMs).coerceAtLeast(0L)
                val elapsedMs = (nowMs - startMs).coerceIn(0L, totalMs)
                progressPercent = ((elapsedMs * 100L) / totalMs).toInt().coerceIn(0, 100)
                shortText = formatCompactChipDuration(remainingMs)
                val endClock = SimpleDateFormat("h:mm a", Locale.US).format(Date(endMs))
                if (session.isInEssentialApp) {
                    val label = session.essentialAppLabel.ifBlank { "Essential App" }
                    title = "Focus Lock · $label"
                    bodyText = "${formatReadableDuration(remainingMs)} left (ends $endClock) · Tap to return"
                } else {
                    title = session.scheduleName.ifBlank { "Scheduled Focus Lock" }
                    bodyText = "${formatReadableDuration(remainingMs)} remaining · Ends $endClock"
                }
            } else {
                val elapsedMs = (nowMs - session.sessionStartMs).coerceAtLeast(0L)
                val goalMs = (settings.dailyGoalMinutes.coerceAtLeast(5L) * 60_000L)
                progressPercent = ((elapsedMs * 100L) / goalMs).toInt().coerceIn(2, 100)
                shortText = formatCompactChipDuration(elapsedMs)
                val label = session.essentialAppLabel.ifBlank { "Essential App" }
                title = if (session.isInEssentialApp) "Focusing · $label" else "Focus Lock Active"
                bodyText = "${formatReadableDuration(elapsedMs)} elapsed · Tap to return to Focus Lock"
            }

            val returnIntent = Intent(appCtx, LivePillActionReceiver::class.java).apply {
                action = ACTION_RETURN_TO_LOCK
            }
            contentPendingIntent = PendingIntent.getBroadcast(
                appCtx,
                101,
                returnIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (session.isInEssentialApp) {
                val returnAction = Notification.Action.Builder(
                    null,
                    "Return to Lock",
                    contentPendingIntent
                ).build()
                builder.addAction(returnAction)
            }
        } else if (warning != null && settings.livePillScheduleHeadsUpEnabled) {
            val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
            val totalWarnMs = (warning.warningMinutesBefore.coerceAtLeast(1) * 60_000L)
            val progressedMs = (totalWarnMs - remainingMs).coerceIn(0L, totalWarnMs)
            progressPercent = ((progressedMs * 100L) / totalWarnMs).toInt().coerceIn(0, 100)
            shortText = "In ${formatCompactChipDuration(remainingMs)}"
            val startClock = SimpleDateFormat("h:mm a", Locale.US).format(Date(warning.startTimeMs))
            title = "${warning.scheduleName} starts soon"
            bodyText = "Locks at $startClock · ${formatReadableDuration(remainingMs)} remaining"

            val openAppIntent = Intent(appCtx, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            contentPendingIntent = PendingIntent.getActivity(
                appCtx,
                102,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val startNowPi = PendingIntent.getBroadcast(
                appCtx,
                103,
                Intent(appCtx, LivePillActionReceiver::class.java).apply {
                    action = ACTION_START_SCHEDULE_NOW
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(Notification.Action.Builder(null, "Start Now", startNowPi).build())

            if (!warning.alreadyDelayed) {
                val delayPi = PendingIntent.getBroadcast(
                    appCtx,
                    104,
                    Intent(appCtx, LivePillActionReceiver::class.java).apply {
                        action = ACTION_DELAY_SCHEDULE_10M
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(Notification.Action.Builder(null, "Delay 10m", delayPi).build())
            }
        } else {
            cancelNotificationAndTicker(appCtx)
            return
        }

        builder
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(title)
            .setContentText(bodyText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(Notification.CATEGORY_PROGRESS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(contentPendingIntent)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            builder
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(shortText.take(7))
                .setStyle(
                    Notification.ProgressStyle()
                        .setProgress(progressPercent)
                        .setProgressSegments(listOf(Notification.ProgressStyle.Segment(100)))
                )
        } else {
            builder.setProgress(100, progressPercent, false)
        }

        val notification = builder.build()
        runCatching { nm.notify(NOTIFICATION_ID, notification) }
    }

    private fun formatCompactChipDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h${mins}m"
            mins >= 10L -> "${mins}m"
            else -> String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    private fun formatReadableDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return when {
            hours > 0L -> "${hours}h ${mins}m"
            mins > 0L -> "${mins}m ${secs}s"
            else -> "${secs}s"
        }
    }
}

class LivePillActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!BuildConfig.ENABLE_LIVE_PILL) return
        val appCtx = context.applicationContext
        when (intent.action) {
            LivePillManager.ACTION_RETURN_TO_LOCK -> {
                if (LockService.isRunning) {
                    val lockIntent = Intent(appCtx, LockService::class.java).apply {
                        action = LockService.ACTION_MAXIMIZE
                    }
                    runCatching { appCtx.startService(lockIntent) }
                } else {
                    val openIntent = Intent(appCtx, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    }
                    runCatching { appCtx.startActivity(openIntent) }
                }
            }
            LivePillManager.ACTION_START_SCHEDULE_NOW -> {
                LivePillManager.triggerStartScheduleNow(appCtx)
            }
            LivePillManager.ACTION_DELAY_SCHEDULE_10M -> {
                LivePillManager.delayScheduleWarningByTenMinutes(appCtx)
            }
            LivePillManager.ACTION_DISMISS_WARNING -> {
                LivePillManager.dismissScheduleWarning(appCtx, rememberOccurrence = true)
            }
        }
    }
}
