package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.BuildConfig
import com.example.LockService
import com.example.data.FocusSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FocusPowerBlockerAccessibilityService : AccessibilityService() {

    @Volatile
    private var lastBlockedTimestampMs: Long = 0L

    @Volatile
    private var lastHomeSnapBackTimestampMs: Long = 0L

    @Volatile
    private var lastExternalWindowElevateMs: Long = 0L

    @Volatile
    private var cachedHomePackages: Set<String> = emptySet()

    @Volatile
    private var cachedHomePackagesAtMs: Long = 0L

    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingColdHomeCheck: Runnable? = null

    private fun cancelPendingColdHomeCheck() {
        pendingColdHomeCheck?.let { mainHandler.removeCallbacks(it) }
        pendingColdHomeCheck = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        _isConnectedFlow.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        cancelPendingColdHomeCheck()
        if (activeInstance === this) {
            activeInstance = null
        }
        _isConnectedFlow.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        cancelPendingColdHomeCheck()
        if (activeInstance === this) {
            activeInstance = null
        }
        _isConnectedFlow.value = false
        super.onDestroy()
    }

    private fun getCachedHomePackages(): Set<String> {
        val now = System.currentTimeMillis()
        if (cachedHomePackages.isNotEmpty() && now - cachedHomePackagesAtMs < 60_000L) {
            return cachedHomePackages
        }
        val resolved = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            packageManager.queryIntentActivities(homeIntent, 0)
                .mapNotNull { it.activityInfo?.packageName }
                .toSet()
        }.getOrDefault(emptySet())
        cachedHomePackages = resolved
        cachedHomePackagesAtMs = now
        return resolved
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        val eventType = event.eventType
        val pkg = event.packageName?.toString().orEmpty()

        // Extra-features Dynamic Island Z-order protection:
        // When another app window opens (or another accessibility island refreshes on window change),
        // re-elevate our visible collapsed island cleanly so its center cutout remains clickable.
        if (BuildConfig.ENABLE_DYNAMIC_ISLAND &&
            eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            pkg.isNotBlank() &&
            pkg != packageName &&
            DynamicIslandService.isRunning
        ) {
            val now = System.currentTimeMillis()
            if (now - lastExternalWindowElevateMs >= 3_000L) {
                lastExternalWindowElevateMs = now
                DynamicIslandService.requestSafeZOrderRefreshIfCollapsed()
            }
        }

        if (LockService.currentSessionStartTimeMs <= 0L) return

        // Essential app escape protection: if Focus Lock is minimized for an essential app
        // and the user presses Home / switches to the launcher, snap right back to Focus Lock.
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            LockService.isRunning &&
            LockService.isMinimizedNow &&
            pkg.isNotBlank() &&
            pkg != packageName
        ) {
            val homePackages = getCachedHomePackages()
            if (pkg in homePackages) {
                val now = System.currentTimeMillis()
                val elapsedSinceMinimize = now - LockService.minimizeTimestampMs
                val inColdTrampoline = elapsedSinceMinimize < 2_500L &&
                    LockService.currentEssentialAppPackage in FocusSettingsRepository.TRAMPOLINE_COLD_START_PACKAGES
                val readyToSnap = LockService.hasObservedEssentialAppResume || elapsedSinceMinimize >= 1_200L
                if (inColdTrampoline && readyToSnap) {
                    cancelPendingColdHomeCheck()
                    val check = Runnable {
                        if (LockService.isRunning && LockService.isMinimizedNow) {
                            val activePkg = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
                            if (activePkg == null || activePkg in homePackages) {
                                lastHomeSnapBackTimestampMs = System.currentTimeMillis()
                                runCatching {
                                    startService(
                                        Intent(this, LockService::class.java).apply {
                                            action = LockService.ACTION_MAXIMIZE
                                        }
                                    )
                                }
                            }
                        }
                    }
                    pendingColdHomeCheck = check
                    mainHandler.postDelayed(check, 360L)
                    return
                } else if (readyToSnap && now - lastHomeSnapBackTimestampMs >= 250L) {
                    cancelPendingColdHomeCheck()
                    lastHomeSnapBackTimestampMs = now
                    runCatching {
                        startService(
                            Intent(this, LockService::class.java).apply {
                                action = LockService.ACTION_MAXIMIZE
                            }
                        )
                    }
                    return
                }
            } else {
                // Non-home package took focus (e.g. cold-started host after trampoline) -> cancel pending home check
                cancelPendingColdHomeCheck()
            }
        }

        val settings = FocusSettingsRepository.getCurrent(this)
        if (!settings.blockPowerMenuDuringLock) return

        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) {
            return
        }

        if (pkg != "com.android.systemui" && pkg != "android") {
            return
        }

        val className = event.className?.toString().orEmpty()
        val classMatchesPowerMenu = POWER_CLASS_KEYWORDS.any { keyword ->
            className.contains(keyword, ignoreCase = true)
        }

        val eventTextMatches = event.text.any { cs ->
            matchesPowerLabel(cs?.toString())
        }

        val nodeMatches = if (classMatchesPowerMenu || eventTextMatches) {
            true
        } else {
            val root = runCatching { rootInActiveWindow }.getOrNull()
            try {
                root != null && containsPowerMenuNode(root, depth = 0)
            } finally {
                @Suppress("DEPRECATION")
                runCatching { root?.recycle() }
            }
        }

        if (nodeMatches) {
            val now = System.currentTimeMillis()
            if (now - lastBlockedTimestampMs < 250L) return
            lastBlockedTimestampMs = now

            performGlobalAction(GLOBAL_ACTION_BACK)
            performGlobalAction(GLOBAL_ACTION_HOME)

            runCatching {
                val maximizeIntent = Intent(this, LockService::class.java).apply {
                    action = "MAXIMIZE"
                }
                startService(maximizeIntent)
            }
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    private fun containsPowerMenuNode(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (depth > 8) return false

        val text = node.text?.toString()
        val contentDesc = node.contentDescription?.toString()
        if (matchesPowerLabel(text) || matchesPowerLabel(contentDesc)) {
            return true
        }

        val childCount = node.childCount.coerceAtMost(24)
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            val matched = try {
                containsPowerMenuNode(child, depth + 1)
            } finally {
                @Suppress("DEPRECATION")
                runCatching { child.recycle() }
            }
            if (matched) return true
        }
        return false
    }

    companion object {
        @Volatile
        var activeInstance: FocusPowerBlockerAccessibilityService? = null
            private set

        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        private val POWER_CLASS_KEYWORDS = listOf(
            "GlobalActionsDialog",
            "ActionsDialog",
            "GlobalActions",
            "Shutdown",
            "PowerMenu"
        )

        private val POWER_NODE_LABELS = listOf(
            "Power off",
            "Restart",
            "Reboot",
            "Emergency"
        )

        fun matchesPowerLabel(raw: String?): Boolean {
            if (raw.isNullOrBlank()) return false
            return POWER_NODE_LABELS.any { label ->
                raw.contains(label, ignoreCase = true)
            }
        }

        fun isPowerBlockerAccessibilityEnabled(context: Context): Boolean {
            return runCatching {
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ).orEmpty()
                val expected = ComponentName(context, FocusPowerBlockerAccessibilityService::class.java)
                    .flattenToString()
                val shortExpected = ComponentName(context, FocusPowerBlockerAccessibilityService::class.java)
                    .flattenToShortString()
                enabledServices.split(":").any { entry ->
                    entry.equals(expected, ignoreCase = true) ||
                        entry.equals(shortExpected, ignoreCase = true)
                }
            }.getOrDefault(false)
        }
    }
}
