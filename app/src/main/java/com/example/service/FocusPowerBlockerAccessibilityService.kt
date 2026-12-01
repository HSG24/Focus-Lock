package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.example.LockService
import com.example.data.FocusSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

class FocusPowerBlockerAccessibilityService : AccessibilityService() {

    @Volatile
    private var lastBlockedTimestampMs: Long = 0L

    @Volatile
    private var lastHomeSnapBackTimestampMs: Long = 0L

    @Volatile
    private var cachedHomePackages: Set<String> = emptySet()

    @Volatile
    private var cachedHomePackagesAtMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeInstance = this
        _isConnectedFlow.value = true
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (activeInstance === this) {
            activeInstance = null
        }
        _isConnectedFlow.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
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
        if (LockService.currentSessionStartTimeMs <= 0L) return

        val eventType = event.eventType
        val pkg = event.packageName?.toString().orEmpty()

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
                val readyToSnap = LockService.hasObservedEssentialAppResume || elapsedSinceMinimize >= 1_200L
                if (readyToSnap && now - lastHomeSnapBackTimestampMs >= 250L) {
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

        /**
         * Inspects live interactive overlay windows to detect whether another Dynamic Island app
         * currently has an active visible island (Hotspot, Music, Charging, Timer, Calls, etc.)
         * at the top of the screen, and returns its exact bottom edge in dp — or null if none is active.
         */
        fun detectOtherActiveIslandBottomDp(
            context: Context,
            ownOverlayScreenRect: Rect?
        ): Float? {
            val service = activeInstance ?: return null
            val windowList = runCatching { service.windows }.getOrNull() ?: return null
            if (windowList.isEmpty()) return null

            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val screenWidthPx = runCatching {
                val wm = service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
                    wm.currentWindowMetrics.bounds.width()
                } else {
                    context.resources.displayMetrics.widthPixels
                }
            }.getOrDefault(context.resources.displayMetrics.widthPixels).coerceAtLeast(1)

            val ownPkg = context.packageName
            val minPillWidthPx = (48f * density).toInt()
            val minPillHeightPx = (18f * density).toInt()
            val maxPillHeightPx = (190f * density).toInt()
            val maxTopPx = (120f * density).toInt()
            val maxBottomPx = (240f * density).toInt()
            val fullWidthThresholdPx = (screenWidthPx * 0.92f).toInt()

            var detectedBottomPx = 0
            val rect = Rect()

            for (win in windowList) {
                val winType = win.type
                if (winType != AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY &&
                    winType != AccessibilityWindowInfo.TYPE_SYSTEM
                ) {
                    continue
                }

                runCatching { win.getBoundsInScreen(rect) }.onFailure { continue }
                if (rect.isEmpty) continue

                // Exclude our own Dynamic Island overlay by screen bounds match
                if (ownOverlayScreenRect != null && !ownOverlayScreenRect.isEmpty) {
                    val sameLeft = abs(rect.left - ownOverlayScreenRect.left) <= (12f * density)
                    val sameTop = abs(rect.top - ownOverlayScreenRect.top) <= (12f * density)
                    val sameWidth = abs(rect.width() - ownOverlayScreenRect.width()) <= (16f * density)
                    val sameHeight = abs(rect.height() - ownOverlayScreenRect.height()) <= (24f * density)
                    if (sameLeft && sameTop && sameWidth && sameHeight) continue
                }

                val root = runCatching { win.root }.getOrNull()
                try {
                    val pkg = root?.packageName?.toString().orEmpty()
                    if (pkg == ownPkg) continue

                    // Skip Android's full-width status bar & full-screen system layers
                    val isFullWidth = rect.width() >= fullWidthThresholdPx
                    if (pkg == "com.android.systemui" && isFullWidth) continue

                    // Case 1: Compact floating island window (e.g. dynamicSpot pill / Hotspot pill)
                    if (!isFullWidth &&
                        rect.width() >= minPillWidthPx &&
                        rect.height() in minPillHeightPx..maxPillHeightPx &&
                        rect.top <= maxTopPx &&
                        rect.bottom in (12f * density).toInt()..maxBottomPx
                    ) {
                        if (rect.bottom > detectedBottomPx) {
                            detectedBottomPx = rect.bottom
                        }
                        continue
                    }

                    // Case 2: Third-party Dynamic Island using a full-width transparent top host
                    // window whose child node draws the active pill.
                    if (winType == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY &&
                        isFullWidth &&
                        pkg != "com.android.systemui" &&
                        rect.top <= maxTopPx &&
                        rect.height() in minPillHeightPx..maxBottomPx &&
                        root != null
                    ) {
                        val childBottom = findVisibleTopPillBottomPx(
                            node = root,
                            minWidthPx = minPillWidthPx,
                            minHeightPx = minPillHeightPx,
                            maxWidthPx = fullWidthThresholdPx,
                            maxTopPx = maxTopPx,
                            maxBottomPx = maxBottomPx,
                            depth = 0
                        )
                        if (childBottom > detectedBottomPx) {
                            detectedBottomPx = childBottom
                        }
                    }
                } finally {
                    @Suppress("DEPRECATION")
                    runCatching { root?.recycle() }
                }
            }

            return if (detectedBottomPx > 0) detectedBottomPx / density else null
        }

        private fun findVisibleTopPillBottomPx(
            node: AccessibilityNodeInfo,
            minWidthPx: Int,
            minHeightPx: Int,
            maxWidthPx: Int,
            maxTopPx: Int,
            maxBottomPx: Int,
            depth: Int
        ): Int {
            if (depth > 5) return 0
            val r = Rect()
            var bestBottom = 0
            if (depth > 0 && node.isVisibleToUser) {
                node.getBoundsInScreen(r)
                if (!r.isEmpty &&
                    r.width() in minWidthPx until maxWidthPx &&
                    r.height() >= minHeightPx &&
                    r.top <= maxTopPx &&
                    r.bottom <= maxBottomPx
                ) {
                    bestBottom = r.bottom
                }
            }
            val count = node.childCount.coerceAtMost(12)
            for (i in 0 until count) {
                val child = node.getChild(i) ?: continue
                val b = try {
                    findVisibleTopPillBottomPx(
                        node = child,
                        minWidthPx = minWidthPx,
                        minHeightPx = minHeightPx,
                        maxWidthPx = maxWidthPx,
                        maxTopPx = maxTopPx,
                        maxBottomPx = maxBottomPx,
                        depth = depth + 1
                    )
                } finally {
                    @Suppress("DEPRECATION")
                    runCatching { child.recycle() }
                }
                if (b > bestBottom) bestBottom = b
            }
            return bestBottom
        }
    }
}
