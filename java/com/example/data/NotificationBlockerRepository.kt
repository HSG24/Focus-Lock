package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class BlockedNotificationItem(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val snippet: String,
    val timestampMs: Long,
    val notificationKey: String = ""
)

@Immutable
data class BlockedAppGroup(
    val packageName: String,
    val appLabel: String,
    val items: List<BlockedNotificationItem>
) {
    val count: Int get() = items.size
}

@Immutable
data class NotificationBlockerState(
    val activeSessionBlocked: List<BlockedNotificationItem> = emptyList(),
    val lastSessionSummary: List<BlockedNotificationItem> = emptyList(),
    val showSummarySheet: Boolean = false,
    val pendingSwatCount: Int = 0
) {
    private val uniqueLastSummary: List<BlockedNotificationItem>
        get() = NotificationBlockerRepository.deduplicateItems(lastSessionSummary)

    val groupedLastSummary: List<BlockedAppGroup>
        get() = uniqueLastSummary
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                BlockedAppGroup(
                    packageName = pkg,
                    appLabel = list.firstOrNull()?.appLabel ?: pkg,
                    items = list.sortedByDescending { it.timestampMs }
                )
            }
            .sortedByDescending { it.count }

    val totalBlockedCount: Int get() = uniqueLastSummary.size

    /**
     * Live blocked count shown on the Focus Lock screen: waits for the expanded Focus Cat to
     * bat away newly arriving notifications, and matches [activeSessionBlocked.size] immediately
     * when the island is collapsed or disabled.
     */
    val displayedActiveBlockedCount: Int
        get() = (activeSessionBlocked.size - pendingSwatCount).coerceAtLeast(0)
}

object NotificationBlockerRepository {
    private const val PREFS_NAME = "focus_blocked_notifications"
    private const val KEY_ACTIVE_ITEMS = "active_blocked_items"
    private const val KEY_SUMMARY_ITEMS = "last_summary_items"
    private const val KEY_SHOW_SHEET = "show_summary_sheet"
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    @Volatile
    private var _state: MutableStateFlow<NotificationBlockerState>? = null

    @Volatile
    private var pendingSwatBuffer: Int = 0

    fun observe(context: Context): StateFlow<NotificationBlockerState> {
        val appContext = context.applicationContext
        _state?.let { return it.asStateFlow() }
        synchronized(this) {
            _state?.let { return it.asStateFlow() }
            val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val flow = MutableStateFlow(readState(prefs))
            _state = flow
            return flow.asStateFlow()
        }
    }

    fun getCurrent(context: Context): NotificationBlockerState {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return readState(prefs)
    }

    @Synchronized
    fun reloadFromPrefs(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _state?.value = readState(prefs)
    }

    @Synchronized
    fun startFreshSession(context: Context) {
        pendingSwatBuffer = 0
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_ACTIVE_ITEMS, "[]")
            .apply()
        _state?.value = readState(prefs)
    }

    @Synchronized
    fun releaseOneSwattedNotification() {
        if (pendingSwatBuffer <= 0) return
        pendingSwatBuffer = (pendingSwatBuffer - 1).coerceAtLeast(0)
        _state?.let { flow ->
            flow.value = flow.value.copy(pendingSwatCount = pendingSwatBuffer)
        }
    }

    @Synchronized
    fun flushPendingSwatCounts() {
        if (pendingSwatBuffer == 0) return
        pendingSwatBuffer = 0
        _state?.let { flow ->
            flow.value = flow.value.copy(pendingSwatCount = 0)
        }
    }

    internal fun normalizeForDedup(value: String): String {
        return value.trim().replace(MULTI_SPACE_REGEX, " ").lowercase()
    }

    internal fun contentSignature(packageName: String, title: String, snippet: String): String {
        return "${packageName.trim().lowercase()}|${normalizeForDedup(title)}|${normalizeForDedup(snippet)}"
    }

    fun deduplicateItems(items: List<BlockedNotificationItem>): List<BlockedNotificationItem> {
        if (items.size <= 1) return items
        val seenSignatures = HashSet<String>(items.size)
        val result = ArrayList<BlockedNotificationItem>(items.size)
        for (item in items.sortedByDescending { it.timestampMs }) {
            val sig = contentSignature(item.packageName, item.title, item.snippet)
            if (seenSignatures.add(sig)) {
                result.add(item)
            }
        }
        return result
    }

    @Synchronized
    fun recordBlockedNotification(
        context: Context,
        packageName: String,
        appLabel: String,
        title: String,
        snippet: String,
        timestampMs: Long = System.currentTimeMillis(),
        notificationKey: String = "",
        isOngoingOrProgress: Boolean = false
    ) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val active = parseItems(prefs.getString(KEY_ACTIVE_ITEMS, "[]")).toMutableList()
        val resolvedAppLabel = appLabel.ifBlank { packageName }.trim()
        val resolvedTitle = title.ifBlank { resolvedAppLabel }.trim()
        val resolvedSnippet = snippet.trim().take(160)
        val incomingSignature = contentSignature(packageName, resolvedTitle, resolvedSnippet)

        val existingIndex = active.indexOfFirst { existing ->
            contentSignature(existing.packageName, existing.title, existing.snippet) == incomingSignature ||
                (isOngoingOrProgress && notificationKey.isNotBlank() && existing.notificationKey == notificationKey)
        }

        if (existingIndex >= 0) {
            val existing = active.removeAt(existingIndex)
            val updated = existing.copy(
                appLabel = resolvedAppLabel,
                title = resolvedTitle,
                snippet = resolvedSnippet,
                timestampMs = maxOf(existing.timestampMs, timestampMs),
                notificationKey = notificationKey.ifBlank { existing.notificationKey }
            )
            active.add(0, updated)
        } else {
            val item = BlockedNotificationItem(
                id = UUID.randomUUID().toString(),
                packageName = packageName,
                appLabel = resolvedAppLabel,
                title = resolvedTitle,
                snippet = resolvedSnippet,
                timestampMs = timestampMs,
                notificationKey = notificationKey
            )
            active.add(0, item)
        }

        val isNewUnique = existingIndex < 0
        val holdForCatSwat = isNewUnique &&
            runCatching { com.example.service.DynamicIslandManager.shouldHoldBlockedCountForCatSwat() }
                .getOrDefault(false)
        if (holdForCatSwat) {
            pendingSwatBuffer = (pendingSwatBuffer + 1).coerceAtMost(active.size)
        }

        prefs.edit()
            .putString(KEY_ACTIVE_ITEMS, serializeItems(active.take(250)))
            .apply()
        _state?.value = readState(prefs)

        if (isNewUnique) {
            runCatching {
                com.example.service.DynamicIslandManager.onNotificationBlockedDuringFocus(
                    context = context.applicationContext,
                    heldForSwat = holdForCatSwat
                )
            }
        }
    }

    /**
     * Finalizes the current lock session's blocked notifications log.
     * Returns true if any notifications were intercepted and the summary sheet should open.
     */
    @Synchronized
    fun finalizeSessionOnUnlock(
        context: Context,
        showInAppSheet: Boolean = true
    ): Boolean {
        pendingSwatBuffer = 0
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val active = deduplicateItems(parseItems(prefs.getString(KEY_ACTIVE_ITEMS, "[]")))
        if (active.isEmpty()) {
            prefs.edit()
                .putString(KEY_ACTIVE_ITEMS, "[]")
                .putBoolean(KEY_SHOW_SHEET, false)
                .apply()
            _state?.value = readState(prefs)
            return false
        }

        prefs.edit()
            .putString(KEY_SUMMARY_ITEMS, serializeItems(active))
            .putString(KEY_ACTIVE_ITEMS, "[]")
            .putBoolean(KEY_SHOW_SHEET, showInAppSheet)
            .apply()
        _state?.value = readState(prefs)
        return true
    }

    @Synchronized
    fun openLastSummarySheet(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = parseItems(prefs.getString(KEY_SUMMARY_ITEMS, "[]"))
        if (existing.isNotEmpty()) {
            prefs.edit().putBoolean(KEY_SHOW_SHEET, true).apply()
            _state?.value = readState(prefs)
        }
    }

    @Synchronized
    fun dismissSummarySheet(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_SHOW_SHEET, false).apply()
        _state?.value = readState(prefs)
    }

    @Synchronized
    fun clearSummaryLog(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_SUMMARY_ITEMS, "[]")
            .putBoolean(KEY_SHOW_SHEET, false)
            .apply()
        _state?.value = readState(prefs)
    }

    private fun readState(prefs: SharedPreferences): NotificationBlockerState {
        val active = parseItems(prefs.getString(KEY_ACTIVE_ITEMS, "[]"))
        val safePending = pendingSwatBuffer.coerceIn(0, active.size)
        return NotificationBlockerState(
            activeSessionBlocked = active,
            lastSessionSummary = parseItems(prefs.getString(KEY_SUMMARY_ITEMS, "[]")),
            showSummarySheet = prefs.getBoolean(KEY_SHOW_SHEET, false),
            pendingSwatCount = safePending
        )
    }

    private fun parseItems(raw: String?): List<BlockedNotificationItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        BlockedNotificationItem(
                            id = obj.optString("id"),
                            packageName = obj.optString("packageName"),
                            appLabel = obj.optString("appLabel"),
                            title = obj.optString("title"),
                            snippet = obj.optString("snippet"),
                            timestampMs = obj.optLong("timestampMs", 0L),
                            notificationKey = obj.optString("notificationKey", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeItems(items: List<BlockedNotificationItem>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("packageName", item.packageName)
                    put("appLabel", item.appLabel)
                    put("title", item.title)
                    put("snippet", item.snippet)
                    put("timestampMs", item.timestampMs)
                    if (item.notificationKey.isNotBlank()) {
                        put("notificationKey", item.notificationKey)
                    }
                }
            )
        }
        return arr.toString()
    }
}
