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
        val eventType = event.eventType

        // Notify Dynamic Island immediately whenever top-level overlay windows appear/resize/disappear
        if (eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED ||
            eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
        ) {
            _windowsChangedTickFlow.value = _windowsChangedTickFlow.value + 1L
        }

        if (LockService.currentSessionStartTimeMs <= 0L) return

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

    data class OtherIslandBounds(
        val leftPx: Int,
        val topPx: Int,
        val rightPx: Int,
        val bottomPx: Int
    ) {
        val widthPx: Int get() = (rightPx - leftPx).coerceAtLeast(0)
        val heightPx: Int get() = (bottomPx - topPx).coerceAtLeast(0)
    }

    companion object {
        @Volatile
        var activeInstance: FocusPowerBlockerAccessibilityService? = null
            private set

        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        private val _windowsChangedTickFlow = MutableStateFlow(0L)
        val windowsChangedTickFlow: StateFlow<Long> = _windowsChangedTickFlow.asStateFlow()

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
         * Inspects live third-party overlay windows to detect whether another Dynamic Island app
         * currently has an ACTIVE visible island (Hotspot, Music, Charging, Timer, Calls, etc.)
         * in the status-bar cutout band, returning its exact screen bounds — or null when idle.
         *
         * Strictly filters out:
         * - Focus Lock's own overlay window
         * - SystemUI, Android framework, and rootless/blank-package OEM system layers
         * - Idle empty camera-hole black dots (width < 72dp without active visible content)
         * - Tall containers or lower-screen floating widgets outside the status-bar band
         */
        fun detectOtherActiveIslandBounds(
            context: Context,
            ownOverlayScreenRect: Rect?,
            desiredCutoutRect: Rect? = null
        ): OtherIslandBounds? {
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
            val minActiveWidthPx = (72f * density).toInt()
            val clearlyExpandedWidthPx = (96f * density).toInt()
            val maxActiveWidthPx = (screenWidthPx * 0.84f).toInt()
            val minPillHeightPx = (20f * density).toInt()
            val maxPillHeightPx = (68f * density).toInt()
            val minTopPx = (-12f * density).toInt()
            val maxTopPx = (56f * density).toInt()
            val maxBottomPx = (96f * density).toInt()
            val fullWidthThresholdPx = (screenWidthPx * 0.90f).toInt()

            val targetZone = desiredCutoutRect?.takeIf { !it.isEmpty }?.let { r ->
                val padX = (8f * density).toInt()
                val padY = (12f * density).toInt()
                Rect(r.left - padX, r.top - padY, r.right + padX, r.bottom + padY)
            }

            fun overlapsDesiredPosition(candidate: Rect): Boolean {
                if (targetZone == null) return true
                return Rect.intersects(targetZone, candidate)
            }

            var bestBounds: OtherIslandBounds? = null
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
                    val sameLeft = abs(rect.left - ownOverlayScreenRect.left) <= (14f * density)
                    val sameTop = abs(rect.top - ownOverlayScreenRect.top) <= (14f * density)
                    val sameWidth = abs(rect.width() - ownOverlayScreenRect.width()) <= (18f * density)
                    val sameHeight = abs(rect.height() - ownOverlayScreenRect.height()) <= (24f * density)
                    if (sameLeft && sameTop && sameWidth && sameHeight) continue
                }

                val root = runCatching { win.root }.getOrNull()
                try {
                    val pkg = root?.packageName?.toString().orEmpty()
                    // TYPE_SYSTEM must belong to a real non-system third-party package;
                    // TYPE_ACCESSIBILITY_OVERLAY is exclusively third-party accessibility apps.
                    if (pkg == ownPkg ||
                        pkg == "android" ||
                        pkg == "com.android.systemui" ||
                        pkg.startsWith("com.android.systemui.")
                    ) {
                        continue
                    }
                    if (winType == AccessibilityWindowInfo.TYPE_SYSTEM && pkg.isBlank()) {
                        continue
                    }

                    val isFullWidth = rect.width() >= fullWidthThresholdPx

                    // Case 1: Compact floating island window from a third-party island app
                    if (!isFullWidth &&
                        rect.width() in minActiveWidthPx..maxActiveWidthPx &&
                        rect.height() in minPillHeightPx..maxPillHeightPx &&
                        rect.top in minTopPx..maxTopPx &&
                        rect.bottom in minPillHeightPx..maxBottomPx &&
                        overlapsDesiredPosition(rect)
                    ) {
                        val centerX = rect.centerX()
                        val inTopCenterBand = centerX in (screenWidthPx * 0.14f).toInt()..(screenWidthPx * 0.86f).toInt()
                        val hasContent = root != null && hasActiveVisibleContent(root, depth = 0)
                        if (inTopCenterBand &&
                            (rect.width() >= clearlyExpandedWidthPx || hasContent)
                        ) {
                            val candidate = OtherIslandBounds(rect.left, rect.top, rect.right, rect.bottom)
                            if (bestBounds == null || candidate.widthPx > bestBounds.widthPx) {
                                bestBounds = candidate
                            }
                        }
                        continue
                    }

                    // Case 2: Third-party Dynamic Island using a full-width transparent top host
                    // window whose child node draws the active pill.
                    if (winType == AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY &&
                        isFullWidth &&
                        root != null &&
                        rect.top in minTopPx..maxTopPx &&
                        rect.height() in minPillHeightPx..(maxBottomPx * 2)
                    ) {
                        val childBounds = findVisibleActiveTopPillBounds(
                            node = root,
                            minWidthPx = minActiveWidthPx,
                            clearlyExpandedWidthPx = clearlyExpandedWidthPx,
                            maxWidthPx = maxActiveWidthPx,
                            minHeightPx = minPillHeightPx,
                            maxHeightPx = maxPillHeightPx,
                            minTopPx = minTopPx,
                            maxTopPx = maxTopPx,
                            maxBottomPx = maxBottomPx,
                            screenWidthPx = screenWidthPx,
                            targetZone = targetZone,
                            depth = 0
                        )
                        if (childBounds != null &&
                            (bestBounds == null || childBounds.widthPx > bestBounds.widthPx)
                        ) {
                            bestBounds = childBounds
                        }
                    }
                } finally {
                    @Suppress("DEPRECATION")
                    runCatching { root?.recycle() }
                }
            }

            return bestBounds
        }

        private fun hasActiveVisibleContent(node: AccessibilityNodeInfo, depth: Int): Boolean {
            if (depth > 4) return false
            if (!node.isVisibleToUser) return false
            if (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()) {
                return true
            }
            val count = node.childCount.coerceAtMost(10)
            var visibleChildren = 0
            for (i in 0 until count) {
                val child = node.getChild(i) ?: continue
                val found = try {
                    if (child.isVisibleToUser) {
                        val cr = Rect()
                        child.getBoundsInScreen(cr)
                        if (cr.width() > 4 && cr.height() > 4) {
                            visibleChildren++
                        }
                    }
                    hasActiveVisibleContent(child, depth + 1)
                } finally {
                    @Suppress("DEPRECATION")
                    runCatching { child.recycle() }
                }
                if (found) return true
            }
            return visibleChildren >= 2
        }

        private fun findVisibleActiveTopPillBounds(
            node: AccessibilityNodeInfo,
            minWidthPx: Int,
            clearlyExpandedWidthPx: Int,
            maxWidthPx: Int,
            minHeightPx: Int,
            maxHeightPx: Int,
            minTopPx: Int,
            maxTopPx: Int,
            maxBottomPx: Int,
            screenWidthPx: Int,
            targetZone: Rect?,
            depth: Int
        ): OtherIslandBounds? {
            if (depth > 5) return null
            val r = Rect()
            var best: OtherIslandBounds? = null
            if (depth > 0 && node.isVisibleToUser) {
                node.getBoundsInScreen(r)
                val centerX = r.centerX()
                val inCenterBand = centerX in (screenWidthPx * 0.14f).toInt()..(screenWidthPx * 0.86f).toInt()
                val overlapsTarget = targetZone == null || Rect.intersects(targetZone, r)
                if (!r.isEmpty &&
                    inCenterBand &&
                    overlapsTarget &&
                    r.width() in minWidthPx..maxWidthPx &&
                    r.height() in minHeightPx..maxHeightPx &&
                    r.top in minTopPx..maxTopPx &&
                    r.bottom <= maxBottomPx &&
                    (r.width() >= clearlyExpandedWidthPx || hasActiveVisibleContent(node, depth = 0))
                ) {
                    best = OtherIslandBounds(r.left, r.top, r.right, r.bottom)
                }
            }
            val count = node.childCount.coerceAtMost(12)
            for (i in 0 until count) {
                val child = node.getChild(i) ?: continue
                val found = try {
                    findVisibleActiveTopPillBounds(
                        node = child,
                        minWidthPx = minWidthPx,
                        clearlyExpandedWidthPx = clearlyExpandedWidthPx,
                        maxWidthPx = maxWidthPx,
                        minHeightPx = minHeightPx,
                        maxHeightPx = maxHeightPx,
                        minTopPx = minTopPx,
                        maxTopPx = maxTopPx,
                        maxBottomPx = maxBottomPx,
                        screenWidthPx = screenWidthPx,
                        targetZone = targetZone,
                        depth = depth + 1
                    )
                } finally {
                    @Suppress("DEPRECATION")
                    runCatching { child.recycle() }
                }
                if (found != null && (best == null || found.widthPx > best.widthPx)) {
                    best = found
                }
            }
            return best
        }
    }
}
