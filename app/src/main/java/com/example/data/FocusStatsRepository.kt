package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.Session
import com.example.calculateMaxStreak
import com.example.calculateStreak
import com.example.isSameDay
import com.example.isSameDayCalendar
import com.example.widget.NothingFocusWidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.focusStatsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "focus_stats_datastore"
)

enum class StatsTimeframe(val label: String) {
    DAY("DAY"),
    WEEK("WEEK"),
    MONTH("MONTH")
}

enum class StatsSyncStatus {
    SYNCED,
    SYNCING,
    OFFLINE_CACHED
}

@Immutable
data class CachedSessionRecord(
    val id: String,
    val startTime: Long,
    val duration: Long,
    val subjectId: String? = null,
    val subjectName: String? = null,
    val subjectColorHex: Long? = null,
    val segments: List<SessionSubjectSegment> = emptyList()
) {
    fun toSession(): Session = Session(
        startTime = startTime,
        duration = duration,
        subjectId = subjectId,
        subjectName = subjectName,
        subjectColorHex = subjectColorHex,
        segments = segments
    )
}

@Immutable
data class SubjectChartSlice(
    val subjectId: String,
    val subjectName: String,
    val colorHex: Long,
    val durationMs: Long
)

@Immutable
data class SubjectBreakdownItem(
    val subjectId: String,
    val subjectName: String,
    val colorHex: Long,
    val iconKey: String,
    val totalMs: Long,
    val shareFraction: Float,
    val sessionCount: Int,
    val dailyTargetMinutes: Long = 0L
)

@Immutable
data class TimeOfDayDistribution(
    val morningMs: Long = 0L,
    val afternoonMs: Long = 0L,
    val eveningMs: Long = 0L,
    val nightMs: Long = 0L
) {
    val totalMs: Long get() = morningMs + afternoonMs + eveningMs + nightMs
}

@Immutable
data class FocusStatsState(
    val sessions: List<Session> = emptyList(),
    val syncStatus: StatsSyncStatus = StatsSyncStatus.SYNCED,
    val pendingUploadCount: Int = 0,
    val lastSyncedAtMs: Long = 0L,
    val isInitialLoadComplete: Boolean = false
)

@Immutable
data class StatsChartBucket(
    val index: Int,
    val axisLabel: String,
    val tooltipTitle: String,
    val durationMs: Long,
    val sessionCount: Int,
    val isCurrentPeriod: Boolean = false,
    val subjectStacks: List<SubjectChartSlice> = emptyList()
)

@Immutable
data class WeekStripDay(
    val dayLetter: String,
    val dayNumber: String,
    val calendarMillis: Long,
    val isSelected: Boolean,
    val isToday: Boolean,
    val isFuture: Boolean,
    val hasFocusData: Boolean
)

@Immutable
data class StatsPeriodReport(
    val timeframe: StatsTimeframe,
    val headerDateLabel: String,
    val totalFocusMs: Long,
    val sessionCount: Int,
    val avgSessionMs: Long,
    val longestSessionMs: Long,
    val currentStreak: Int,
    val maxStreak: Int,
    val goalTargetMs: Long,
    val dailyTargetMs: Long,
    val progressFraction: Float,
    val progressPercent: Int,
    val remainingToGoalMs: Long,
    val isGoalMet: Boolean,
    val canStepForward: Boolean,
    val isCurrentPeriod: Boolean,
    val chartBuckets: List<StatsChartBucket>,
    val weekStrip: List<WeekStripDay>,
    val selectedSubjectId: String? = null,
    val previousPeriodTotalMs: Long = 0L,
    val deltaPercent: Int? = null,
    val peakWindowLabel: String = "—",
    val activeDaysInPeriod: Int = 0,
    val subjectBreakdown: List<SubjectBreakdownItem> = emptyList(),
    val timeOfDay: TimeOfDayDistribution = TimeOfDayDistribution(),
    val recentPeriodSessions: List<Session> = emptyList()
)

@Immutable
data class MonthClippedWeek(
    val startDay: Int,
    val endDay: Int,
    val startCal: Calendar,
    val endCal: Calendar,
    val endExclusiveCal: Calendar,
    val dayCount: Int
)

@Immutable
data class HeatmapDayCell(
    val calendarMillis: Long,
    val dateLabel: String,
    val dayOfMonth: Int,
    val durationMs: Long,
    val sessionCount: Int,
    val intensityLevel: Int,
    val isToday: Boolean,
    val isFuture: Boolean,
    val isGoalMet: Boolean,
    val topSubjectName: String? = null,
    val topSubjectColorHex: Long? = null
)

@Immutable
data class HeatmapWeekColumn(
    val monthLabel: String?,
    val days: List<HeatmapDayCell>
)

@Immutable
data class FocusHeatmapData(
    val weeks: List<HeatmapWeekColumn>,
    val activeDaysCount: Int,
    val goalMetDaysCount: Int,
    val totalFocusMs: Long,
    val currentStreak: Int,
    val maxStreak: Int,
    val windowWeeks: Int
)

object FocusStatsRepository {
    private const val PREFS_NAME = "focus_stats_cache"
    private const val KEY_CACHED_SESSIONS = "cached_sessions_json"
    private const val KEY_PENDING_SESSIONS = "pending_sessions_json"
    private const val KEY_DAILY_TOTALS = "daily_totals_json"
    private const val KEY_HOURLY_TOTALS = "hourly_totals_json"
    private const val KEY_CACHED_STREAK = "cached_current_streak"
    private const val KEY_CACHED_MAX_STREAK = "cached_max_streak"
    private const val KEY_LAST_SYNCED_MS = "last_synced_ms"

    private val DS_CACHED_SESSIONS = stringPreferencesKey(KEY_CACHED_SESSIONS)
    private val DS_PENDING_SESSIONS = stringPreferencesKey(KEY_PENDING_SESSIONS)
    private val DS_DAILY_TOTALS = stringPreferencesKey(KEY_DAILY_TOTALS)
    private val DS_HOURLY_TOTALS = stringPreferencesKey(KEY_HOURLY_TOTALS)
    private val DS_STREAK = intPreferencesKey(KEY_CACHED_STREAK)
    private val DS_MAX_STREAK = intPreferencesKey(KEY_CACHED_MAX_STREAK)

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cacheLock = Any()

    @Volatile
    private var appContextRef: Context? = null

    @Volatile
    private var _state: MutableStateFlow<FocusStatsState>? = null

    fun initialize(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureFlowHydrated(appCtx)
    }

    fun observe(context: Context): StateFlow<FocusStatsState> {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        val flow = ensureFlowHydrated(appCtx)
        return flow.asStateFlow()
    }

    fun getCachedSessions(context: Context): List<Session> {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = parseRecords(prefs.getString(KEY_CACHED_SESSIONS, "[]"))
        val pending = parseRecords(prefs.getString(KEY_PENDING_SESSIONS, "[]"))
        return mergeSessionRecords(cached, pending).map { it.toSession() }
    }

    fun getAllSessionRecords(context: Context): List<CachedSessionRecord> {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val cached = parseRecords(prefs.getString(KEY_CACHED_SESSIONS, "[]"))
        val pending = parseRecords(prefs.getString(KEY_PENDING_SESSIONS, "[]"))
        return mergeSessionRecords(cached, pending)
    }

    fun refreshNow(context: Context) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        synchronized(cacheLock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cached = parseRecords(prefs.getString(KEY_CACHED_SESSIONS, "[]"))
            val pending = parseRecords(prefs.getString(KEY_PENDING_SESSIONS, "[]"))
            val merged = mergeSessionRecords(cached, pending)
            if (pending.isNotEmpty()) {
                val now = System.currentTimeMillis()
                persistToPrefsAndMirrorAsync(
                    appCtx = appCtx,
                    prefs = prefs,
                    cached = merged,
                    pending = emptyList(),
                    merged = merged,
                    lastSyncedMs = now
                )
            }
            val lastUpdated = prefs.getLong(KEY_LAST_SYNCED_MS, System.currentTimeMillis())
            ensureFlowHydrated(appCtx).value = FocusStatsState(
                sessions = merged.map { it.toSession() },
                syncStatus = StatsSyncStatus.SYNCED,
                pendingUploadCount = 0,
                lastSyncedAtMs = lastUpdated,
                isInitialLoadComplete = true
            )
        }
    }

    suspend fun fetchAuthoritativeSessions(context: Context? = appContextRef): List<Session> {
        val ctx = context?.applicationContext ?: appContextRef ?: return emptyList()
        ensureFlowHydrated(ctx)
        return getCachedSessions(ctx)
    }

    fun recordCompletedSession(
        context: Context,
        startTimeMs: Long,
        durationMs: Long,
        subjectId: String? = null,
        subjectName: String? = null,
        subjectColorHex: Long? = null,
        segments: List<SessionSubjectSegment> = emptyList()
    ) {
        if (startTimeMs <= 0L || durationMs <= 0L) return
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureFlowHydrated(appCtx)

        val recordId = "loc_${startTimeMs}_${durationMs}"
        val newRecord = CachedSessionRecord(
            id = recordId,
            startTime = startTimeMs,
            duration = durationMs,
            subjectId = subjectId,
            subjectName = subjectName,
            subjectColorHex = subjectColorHex,
            segments = segments
        )

        synchronized(cacheLock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cached = parseRecords(prefs.getString(KEY_CACHED_SESSIONS, "[]"))
            val legacyPending = parseRecords(prefs.getString(KEY_PENDING_SESSIONS, "[]"))
            val mergedExisting = mergeSessionRecords(cached, legacyPending).toMutableList()
            if (mergedExisting.none { it.id == recordId || (it.startTime == startTimeMs && it.duration == durationMs) }) {
                mergedExisting.add(newRecord)
            }
            val sorted = mergedExisting.sortedBy { it.startTime }
            val now = System.currentTimeMillis()
            persistToPrefsAndMirrorAsync(
                appCtx = appCtx,
                prefs = prefs,
                cached = sorted,
                pending = emptyList(),
                merged = sorted,
                lastSyncedMs = now
            )
            emitState(sorted, now)
        }
        NothingFocusWidgetUpdater.scheduleUpdateAll(appCtx)
    }

    fun replaceAllSessions(
        context: Context,
        records: List<CachedSessionRecord>
    ) {
        val appCtx = context.applicationContext
        appContextRef = appCtx
        ensureFlowHydrated(appCtx)
        val clean = mergeSessionRecords(records, emptyList())
        val now = System.currentTimeMillis()
        synchronized(cacheLock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            persistToPrefsAndMirrorAsync(
                appCtx = appCtx,
                prefs = prefs,
                cached = clean,
                pending = emptyList(),
                merged = clean,
                lastSyncedMs = now
            )
            emitState(clean, now)
        }
    }

    private fun ensureFlowHydrated(appCtx: Context): MutableStateFlow<FocusStatsState> {
        _state?.let { return it }
        synchronized(cacheLock) {
            _state?.let { return it }
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cached = parseRecords(prefs.getString(KEY_CACHED_SESSIONS, "[]"))
            val legacyPending = parseRecords(prefs.getString(KEY_PENDING_SESSIONS, "[]"))
            val merged = mergeSessionRecords(cached, legacyPending)
            val lastUpdated = prefs.getLong(KEY_LAST_SYNCED_MS, System.currentTimeMillis())
            if (legacyPending.isNotEmpty()) {
                persistToPrefsAndMirrorAsync(
                    appCtx = appCtx,
                    prefs = prefs,
                    cached = merged,
                    pending = emptyList(),
                    merged = merged,
                    lastSyncedMs = lastUpdated
                )
            }
            val initial = FocusStatsState(
                sessions = merged.map { it.toSession() },
                syncStatus = StatsSyncStatus.SYNCED,
                pendingUploadCount = 0,
                lastSyncedAtMs = lastUpdated,
                isInitialLoadComplete = true
            )
            val flow = MutableStateFlow(initial)
            _state = flow
            return flow
        }
    }

    private fun emitState(
        merged: List<CachedSessionRecord>,
        lastUpdatedMs: Long
    ) {
        val flow = _state ?: return
        flow.value = FocusStatsState(
            sessions = merged.map { it.toSession() },
            syncStatus = StatsSyncStatus.SYNCED,
            pendingUploadCount = 0,
            lastSyncedAtMs = lastUpdatedMs,
            isInitialLoadComplete = true
        )
    }

    private fun persistToPrefsAndMirrorAsync(
        appCtx: Context,
        prefs: SharedPreferences,
        cached: List<CachedSessionRecord>,
        pending: List<CachedSessionRecord>,
        merged: List<CachedSessionRecord>,
        lastSyncedMs: Long
    ) {
        val cachedJson = serializeRecords(cached)
        val pendingJson = serializeRecords(pending)
        val mergedSessions = merged.map { it.toSession() }
        val dailyTotalsJson = serializeDailyTotals(mergedSessions)
        val hourlyTotalsJson = serializeHourlyTotals(mergedSessions)
        val currentStreak = calculateStreak(mergedSessions)
        val maxStreak = calculateMaxStreak(mergedSessions)

        prefs.edit()
            .putString(KEY_CACHED_SESSIONS, cachedJson)
            .putString(KEY_PENDING_SESSIONS, pendingJson)
            .putString(KEY_DAILY_TOTALS, dailyTotalsJson)
            .putString(KEY_HOURLY_TOTALS, hourlyTotalsJson)
            .putInt(KEY_CACHED_STREAK, currentStreak)
            .putInt(KEY_CACHED_MAX_STREAK, maxStreak)
            .putLong(KEY_LAST_SYNCED_MS, lastSyncedMs)
            .apply()

        repoScope.launch {
            runCatching {
                appCtx.focusStatsDataStore.edit { ds ->
                    ds[DS_CACHED_SESSIONS] = cachedJson
                    ds[DS_PENDING_SESSIONS] = pendingJson
                    ds[DS_DAILY_TOTALS] = dailyTotalsJson
                    ds[DS_HOURLY_TOTALS] = hourlyTotalsJson
                    ds[DS_STREAK] = currentStreak
                    ds[DS_MAX_STREAK] = maxStreak
                }
            }
        }
    }

    private fun mergeSessionRecords(
        cached: List<CachedSessionRecord>,
        pending: List<CachedSessionRecord>
    ): List<CachedSessionRecord> {
        val byKey = LinkedHashMap<String, CachedSessionRecord>(cached.size + pending.size)
        val seenPairs = HashSet<Pair<Long, Long>>(cached.size + pending.size)
        for (item in cached) {
            if (item.startTime > 0L && item.duration > 0L) {
                if (seenPairs.add(item.startTime to item.duration)) {
                    byKey[item.id] = item
                }
            }
        }
        for (item in pending) {
            if (item.startTime > 0L && item.duration > 0L) {
                if (!byKey.containsKey(item.id) && seenPairs.add(item.startTime to item.duration)) {
                    byKey[item.id] = item
                }
            }
        }
        return byKey.values.sortedBy { it.startTime }
    }

    private fun parseRecords(raw: String?): List<CachedSessionRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val startTime = obj.optLong("startTime", 0L)
                    val duration = obj.optLong("duration", 0L)
                    if (id.isNotBlank() && startTime > 0L && duration > 0L) {
                        val subId = obj.optString("subjectId", "").takeIf { it.isNotBlank() }
                        val subName = obj.optString("subjectName", "").takeIf { it.isNotBlank() }
                        val subColor = if (obj.has("subjectColorHex")) obj.optLong("subjectColorHex") else null
                        val segments = FocusSubjectRepository.parseSegmentsArray(obj.optJSONArray("segments"))
                        add(
                            CachedSessionRecord(
                                id = id,
                                startTime = startTime,
                                duration = duration,
                                subjectId = subId,
                                subjectName = subName,
                                subjectColorHex = subColor,
                                segments = segments
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun serializeRecords(list: List<CachedSessionRecord>): String {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("startTime", item.startTime)
                    put("duration", item.duration)
                    if (!item.subjectId.isNullOrBlank()) put("subjectId", item.subjectId)
                    if (!item.subjectName.isNullOrBlank()) put("subjectName", item.subjectName)
                    if (item.subjectColorHex != null) put("subjectColorHex", item.subjectColorHex)
                    if (item.segments.isNotEmpty()) {
                        put("segments", FocusSubjectRepository.serializeSegmentsArray(item.segments))
                    }
                }
            )
        }
        return arr.toString()
    }

    private fun serializeDailyTotals(sessions: List<Session>): String {
        val grouped = sessions.groupBy { FocusXpRepository.dateKeyForMs(it.startTime) }
            .mapValues { (_, items) -> items.sumOf { it.duration } }
        val obj = JSONObject()
        for ((k, v) in grouped) {
            obj.put(k, v)
        }
        return obj.toString()
    }

    private fun serializeHourlyTotals(sessions: List<Session>): String {
        val grouped = HashMap<String, Long>()
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("yyyy-MM-dd_HH", Locale.US)
        for (s in sessions) {
            cal.timeInMillis = s.startTime
            val key = sdf.format(Date(cal.timeInMillis))
            grouped[key] = (grouped[key] ?: 0L) + s.duration
        }
        val obj = JSONObject()
        for ((k, v) in grouped) {
            obj.put(k, v)
        }
        return obj.toString()
    }

    // -------------------------------------------------------------------------
    // Period Aggregation & Infographic Chart Bucketing (Day 24h / Week / Month)
    // -------------------------------------------------------------------------

    fun resolveEffectiveSegments(
        session: Session,
        knownSubjects: List<FocusSubject> = emptyList()
    ): List<SessionSubjectSegment> {
        if (session.segments.isNotEmpty()) {
            return session.segments.map { seg ->
                val live = knownSubjects.firstOrNull { it.id == seg.subjectId }
                if (live != null) {
                    seg.copy(subjectName = live.name, colorHex = live.colorHex)
                } else {
                    seg
                }
            }
        }
        val sid = session.subjectId ?: FocusSubjectRepository.GENERAL_SUBJECT_ID
        val live = knownSubjects.firstOrNull { it.id == sid }
        val sname = live?.name ?: session.subjectName ?: FocusSubjectRepository.GENERAL_SUBJECT.name
        val scolor = live?.colorHex ?: session.subjectColorHex ?: FocusSubjectRepository.GENERAL_SUBJECT.colorHex
        return listOf(
            SessionSubjectSegment(
                subjectId = sid,
                subjectName = sname,
                colorHex = scolor,
                startTimeMs = session.startTime,
                durationMs = session.duration
            )
        )
    }

    private fun filterSessionsBySubject(
        sessions: List<Session>,
        subjectFilterId: String?,
        knownSubjects: List<FocusSubject>
    ): List<Session> {
        if (subjectFilterId.isNullOrBlank()) return sessions
        return sessions.mapNotNull { session ->
            val segs = resolveEffectiveSegments(session, knownSubjects)
                .filter { it.subjectId == subjectFilterId && it.durationMs > 0L }
            if (segs.isEmpty()) {
                null
            } else {
                val matchedDuration = segs.sumOf { it.durationMs }
                val first = segs.first()
                Session(
                    startTime = first.startTimeMs.takeIf { it > 0L } ?: session.startTime,
                    duration = matchedDuration,
                    subjectId = first.subjectId,
                    subjectName = first.subjectName,
                    subjectColorHex = first.colorHex,
                    segments = segs
                )
            }
        }
    }

    private fun computeSubjectBreakdown(
        periodSessions: List<Session>,
        knownSubjects: List<FocusSubject>
    ): List<SubjectBreakdownItem> {
        if (periodSessions.isEmpty()) return emptyList()
        data class Acc(
            val name: String,
            val colorHex: Long,
            val iconKey: String,
            val dailyTarget: Long,
            var totalMs: Long = 0L,
            val sessionKeys: HashSet<Long> = HashSet()
        )
        val map = LinkedHashMap<String, Acc>()
        var grandTotal = 0L
        for (session in periodSessions) {
            val segs = resolveEffectiveSegments(session, knownSubjects)
            for (seg in segs) {
                if (seg.durationMs <= 0L) continue
                grandTotal += seg.durationMs
                val sub = knownSubjects.firstOrNull { it.id == seg.subjectId }
                val acc = map.getOrPut(seg.subjectId) {
                    Acc(
                        name = sub?.name ?: seg.subjectName,
                        colorHex = sub?.colorHex ?: seg.colorHex,
                        iconKey = sub?.iconKey ?: "bolt",
                        dailyTarget = sub?.dailyTargetMinutes ?: 0L
                    )
                }
                acc.totalMs += seg.durationMs
                acc.sessionKeys.add(session.startTime)
            }
        }
        val safeTotal = grandTotal.coerceAtLeast(1L).toFloat()
        return map.entries
            .sortedByDescending { it.value.totalMs }
            .map { (id, acc) ->
                SubjectBreakdownItem(
                    subjectId = id,
                    subjectName = acc.name,
                    colorHex = acc.colorHex,
                    iconKey = acc.iconKey,
                    totalMs = acc.totalMs,
                    shareFraction = (acc.totalMs.toFloat() / safeTotal).coerceIn(0f, 1f),
                    sessionCount = acc.sessionKeys.size,
                    dailyTargetMinutes = acc.dailyTarget
                )
            }
    }

    private fun computeSubjectStacksForSessions(
        bucketSessions: List<Session>,
        knownSubjects: List<FocusSubject>
    ): List<SubjectChartSlice> {
        if (bucketSessions.isEmpty()) return emptyList()
        val totals = LinkedHashMap<String, SubjectChartSlice>()
        for (s in bucketSessions) {
            for (seg in resolveEffectiveSegments(s, knownSubjects)) {
                if (seg.durationMs <= 0L) continue
                val existing = totals[seg.subjectId]
                totals[seg.subjectId] = if (existing == null) {
                    SubjectChartSlice(seg.subjectId, seg.subjectName, seg.colorHex, seg.durationMs)
                } else {
                    existing.copy(durationMs = existing.durationMs + seg.durationMs)
                }
            }
        }
        return totals.values.sortedByDescending { it.durationMs }
    }

    private fun computeTimeOfDayDistribution(sessions: List<Session>): TimeOfDayDistribution {
        var morning = 0L
        var afternoon = 0L
        var evening = 0L
        var night = 0L
        val cal = Calendar.getInstance()
        for (s in sessions) {
            if (s.duration <= 0L) continue
            cal.timeInMillis = s.startTime
            when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 5..11 -> morning += s.duration
                in 12..16 -> afternoon += s.duration
                in 17..20 -> evening += s.duration
                else -> night += s.duration
            }
        }
        return TimeOfDayDistribution(
            morningMs = morning,
            afternoonMs = afternoon,
            eveningMs = evening,
            nightMs = night
        )
    }

    private fun computePeakHourLabel(
        sessions: List<Session>,
        periodStartMs: Long,
        periodEndMs: Long
    ): String {
        if (sessions.isEmpty() || periodEndMs <= periodStartMs) return "—"
        val hourly = LongArray(24)
        val cal = Calendar.getInstance()

        fun accumulateInterval(rawStartMs: Long, rawEndMs: Long) {
            val startMs = maxOf(rawStartMs, periodStartMs)
            val endMs = minOf(rawEndMs, periodEndMs)
            if (endMs <= startMs) return
            var cursorMs = startMs
            while (cursorMs < endMs) {
                cal.timeInMillis = cursorMs
                val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                val nextHourCal = (cal.clone() as Calendar).apply {
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.HOUR_OF_DAY, 1)
                }
                val sliceEnd = minOf(endMs, nextHourCal.timeInMillis.coerceAtLeast(cursorMs + 1L))
                val slice = (sliceEnd - cursorMs).coerceAtLeast(0L)
                hourly[hour] += slice
                cursorMs = sliceEnd
            }
        }

        for (s in sessions) {
            if (s.segments.isNotEmpty()) {
                var fallbackCursorMs = s.startTime
                for (seg in s.segments) {
                    if (seg.durationMs <= 0L) continue
                    val segStart = if (seg.startTimeMs > 0L) seg.startTimeMs else fallbackCursorMs
                    if (segStart > 0L) {
                        accumulateInterval(segStart, segStart + seg.durationMs)
                        fallbackCursorMs = maxOf(fallbackCursorMs, segStart + seg.durationMs)
                    }
                }
            } else if (s.startTime > 0L && s.duration > 0L) {
                accumulateInterval(s.startTime, s.startTime + s.duration)
            }
        }
        val bestHour = hourly.indices.maxByOrNull { hourly[it] } ?: return "—"
        if (hourly[bestHour] <= 0L) return "—"
        return "${formatHourCompact(bestHour)}–${formatHourCompact((bestHour + 1) % 24)}"
    }

    private fun computeDeltaPercent(currentMs: Long, previousMs: Long): Int? {
        if (previousMs <= 0L) return if (currentMs > 0L) 100 else null
        return (((currentMs - previousMs).toFloat() / previousMs.toFloat()) * 100f).toInt()
            .coerceIn(-99, 999)
    }

    fun buildPeriodReport(
        sessions: List<Session>,
        timeframe: StatsTimeframe,
        selectedDate: Calendar,
        dailyGoalMinutes: Long,
        nowCal: Calendar = Calendar.getInstance(),
        subjectFilterId: String? = null,
        knownSubjects: List<FocusSubject> = emptyList()
    ): StatsPeriodReport {
        val safeGoalMinutes = dailyGoalMinutes.coerceAtLeast(1L)
        val dailyTargetMs = safeGoalMinutes * 60_000L
        val filteredSessions = filterSessionsBySubject(sessions, subjectFilterId, knownSubjects)
        val currentStreak = calculateStreak(filteredSessions)
        val maxStreak = calculateMaxStreak(filteredSessions)

        val todayStart = startOfDayCalendar(nowCal)
        val weekStrip = buildWeekStrip(filteredSessions, selectedDate, todayStart)

        return when (timeframe) {
            StatsTimeframe.DAY -> buildDayReport(
                allSessions = sessions,
                sessions = filteredSessions,
                selectedDate = selectedDate,
                todayStart = todayStart,
                dailyTargetMs = dailyTargetMs,
                currentStreak = currentStreak,
                maxStreak = maxStreak,
                weekStrip = weekStrip,
                subjectFilterId = subjectFilterId,
                knownSubjects = knownSubjects
            )
            StatsTimeframe.WEEK -> buildWeekReport(
                allSessions = sessions,
                sessions = filteredSessions,
                selectedDate = selectedDate,
                todayStart = todayStart,
                dailyTargetMs = dailyTargetMs,
                currentStreak = currentStreak,
                maxStreak = maxStreak,
                weekStrip = weekStrip,
                subjectFilterId = subjectFilterId,
                knownSubjects = knownSubjects
            )
            StatsTimeframe.MONTH -> buildMonthReport(
                allSessions = sessions,
                sessions = filteredSessions,
                selectedDate = selectedDate,
                todayStart = todayStart,
                dailyTargetMs = dailyTargetMs,
                currentStreak = currentStreak,
                maxStreak = maxStreak,
                weekStrip = weekStrip,
                subjectFilterId = subjectFilterId,
                knownSubjects = knownSubjects
            )
        }
    }

    private fun buildDayReport(
        allSessions: List<Session>,
        sessions: List<Session>,
        selectedDate: Calendar,
        todayStart: Calendar,
        dailyTargetMs: Long,
        currentStreak: Int,
        maxStreak: Int,
        weekStrip: List<WeekStripDay>,
        subjectFilterId: String?,
        knownSubjects: List<FocusSubject>
    ): StatsPeriodReport {
        val dayStart = startOfDayCalendar(selectedDate)
        val dayStartMs = dayStart.timeInMillis
        val dayEndMs = (dayStart.clone() as Calendar).apply { add(Calendar.DATE, 1) }.timeInMillis
        val prevDayStart = (dayStart.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val unfilteredDaySessions = allSessions.filter { isSameDay(it.startTime, dayStart) }
        val daySessions = sessions.filter { isSameDay(it.startTime, dayStart) }
        val prevDaySessions = sessions.filter { isSameDay(it.startTime, prevDayStart) }
        val totalMs = daySessions.sumOf { it.duration }
        val prevTotalMs = prevDaySessions.sumOf { it.duration }
        val count = daySessions.size
        val avgMs = if (count > 0) totalMs / count else 0L
        val longestMs = daySessions.maxOfOrNull { it.duration } ?: 0L

        val hourDurations = LongArray(24)
        val hourCounts = IntArray(24)
        val hourSubjectMap = Array(24) { LinkedHashMap<String, SubjectChartSlice>() }
        val cal = Calendar.getInstance()

        for (session in daySessions) {
            cal.timeInMillis = session.startTime
            val startHour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
            hourCounts[startHour]++

            var fallbackCursorMs = session.startTime
            for (seg in resolveEffectiveSegments(session, knownSubjects)) {
                if (seg.durationMs <= 0L) continue
                val segRawStart = if (seg.startTimeMs > 0L) seg.startTimeMs else fallbackCursorMs
                if (segRawStart <= 0L) continue
                val segRawEnd = segRawStart + seg.durationMs
                fallbackCursorMs = maxOf(fallbackCursorMs, segRawEnd)

                val startMs = maxOf(segRawStart, dayStartMs)
                val endMs = minOf(segRawEnd, dayEndMs)
                if (endMs <= startMs) continue

                var cursorMs = startMs
                while (cursorMs < endMs) {
                    cal.timeInMillis = cursorMs
                    val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    val nextHourCal = (cal.clone() as Calendar).apply {
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                        add(Calendar.HOUR_OF_DAY, 1)
                    }
                    val sliceEnd = minOf(endMs, nextHourCal.timeInMillis.coerceAtLeast(cursorMs + 1L))
                    val slice = (sliceEnd - cursorMs).coerceAtLeast(0L)
                    if (slice > 0L) {
                        hourDurations[hour] += slice
                        val map = hourSubjectMap[hour]
                        val prev = map[seg.subjectId]
                        map[seg.subjectId] = if (prev == null) {
                            SubjectChartSlice(seg.subjectId, seg.subjectName, seg.colorHex, slice)
                        } else {
                            prev.copy(durationMs = prev.durationMs + slice)
                        }
                    }
                    cursorMs = sliceEnd
                }
            }
        }

        val currentHour = if (isSameDayCalendar(dayStart, todayStart)) {
            Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        } else {
            -1
        }

        val buckets = (0 until 24).map { hour ->
            val axisLabel = when (hour) {
                0 -> "12AM"
                6 -> "6AM"
                12 -> "12PM"
                18 -> "6PM"
                23 -> "12AM"
                else -> ""
            }
            val startLabel = formatHourCompact(hour)
            val endLabel = formatHourCompact((hour + 1) % 24)
            StatsChartBucket(
                index = hour,
                axisLabel = axisLabel,
                tooltipTitle = "$startLabel – $endLabel",
                durationMs = hourDurations[hour],
                sessionCount = hourCounts[hour],
                isCurrentPeriod = hour == currentHour,
                subjectStacks = hourSubjectMap[hour].values.sortedByDescending { it.durationMs }
            )
        }

        val yesterdayStart = (todayStart.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val dateText = SimpleDateFormat("EEE, MMM d", Locale.US).format(dayStart.time)
            .uppercase(Locale.US)
        val headerLabel = when {
            isSameDayCalendar(dayStart, todayStart) -> "TODAY • $dateText"
            isSameDayCalendar(dayStart, yesterdayStart) -> "YESTERDAY • $dateText"
            else -> SimpleDateFormat("EEE, MMM d, yyyy", Locale.US).format(dayStart.time)
                .uppercase(Locale.US)
        }

        val progressFraction = (totalMs.toFloat() / dailyTargetMs.toFloat()).coerceIn(0f, 1f)
        val progressPercent = ((totalMs.toFloat() / dailyTargetMs.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 999)
        val remainingMs = (dailyTargetMs - totalMs).coerceAtLeast(0L)
        val isToday = isSameDayCalendar(dayStart, todayStart)

        return StatsPeriodReport(
            timeframe = StatsTimeframe.DAY,
            headerDateLabel = headerLabel,
            totalFocusMs = totalMs,
            sessionCount = count,
            avgSessionMs = avgMs,
            longestSessionMs = longestMs,
            currentStreak = currentStreak,
            maxStreak = maxStreak,
            goalTargetMs = dailyTargetMs,
            dailyTargetMs = dailyTargetMs,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            remainingToGoalMs = remainingMs,
            isGoalMet = totalMs >= dailyTargetMs,
            canStepForward = dayStart.before(todayStart),
            isCurrentPeriod = isToday,
            chartBuckets = buckets,
            weekStrip = weekStrip,
            selectedSubjectId = subjectFilterId,
            previousPeriodTotalMs = prevTotalMs,
            deltaPercent = computeDeltaPercent(totalMs, prevTotalMs),
            peakWindowLabel = computePeakHourLabel(
                sessions = daySessions,
                periodStartMs = dayStart.timeInMillis,
                periodEndMs = dayEndMs
            ),
            activeDaysInPeriod = if (totalMs > 0L) 1 else 0,
            subjectBreakdown = computeSubjectBreakdown(unfilteredDaySessions, knownSubjects),
            timeOfDay = computeTimeOfDayDistribution(daySessions),
            recentPeriodSessions = daySessions.sortedByDescending { it.startTime }.take(8)
        )
    }

    private fun buildWeekReport(
        allSessions: List<Session>,
        sessions: List<Session>,
        selectedDate: Calendar,
        todayStart: Calendar,
        dailyTargetMs: Long,
        currentStreak: Int,
        maxStreak: Int,
        weekStrip: List<WeekStripDay>,
        subjectFilterId: String?,
        knownSubjects: List<FocusSubject>
    ): StatsPeriodReport {
        val slice = findMonthClippedWeek(selectedDate)
        val currentSlice = findMonthClippedWeek(todayStart)
        val prevDayCal = (slice.startCal.clone() as Calendar).apply { add(Calendar.DATE, -1) }
        val prevSlice = findMonthClippedWeek(prevDayCal)

        val unfilteredWeekSessions = allSessions.filter {
            it.startTime >= slice.startCal.timeInMillis && it.startTime < slice.endExclusiveCal.timeInMillis
        }
        val weekSessions = sessions.filter {
            it.startTime >= slice.startCal.timeInMillis && it.startTime < slice.endExclusiveCal.timeInMillis
        }
        val prevWeekSessions = sessions.filter {
            it.startTime >= prevSlice.startCal.timeInMillis && it.startTime < prevSlice.endExclusiveCal.timeInMillis
        }
        val totalMs = weekSessions.sumOf { it.duration }
        val prevTotalMs = prevWeekSessions.sumOf { it.duration }
        val count = weekSessions.size
        val avgMs = if (count > 0) totalMs / count else 0L
        val longestMs = weekSessions.maxOfOrNull { it.duration } ?: 0L

        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US)
        val tooltipDateFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val buckets = (0 until slice.dayCount).mapNotNull { offset ->
            val dayCal = (slice.startCal.clone() as Calendar).apply { add(Calendar.DATE, offset) }
            if (dayCal.after(todayStart)) {
                null
            } else {
                val daySessions = weekSessions.filter { isSameDay(it.startTime, dayCal) }
                val dayMs = daySessions.sumOf { it.duration }
                StatsChartBucket(
                    index = offset,
                    axisLabel = "${dayLabelFmt.format(dayCal.time).take(3)}\n${dayCal.get(Calendar.DAY_OF_MONTH)}",
                    tooltipTitle = tooltipDateFmt.format(dayCal.time),
                    durationMs = dayMs,
                    sessionCount = daySessions.size,
                    isCurrentPeriod = isSameDayCalendar(dayCal, todayStart),
                    subjectStacks = computeSubjectStacksForSessions(daySessions, knownSubjects)
                )
            }
        }.mapIndexed { idx, bucket -> bucket.copy(index = idx) }

        val isCurrentWeek = isSameDayCalendar(slice.startCal, currentSlice.startCal)
        val headerLabel = if (isCurrentWeek) {
            "CURRENT WEEK"
        } else if (slice.startDay == slice.endDay) {
            SimpleDateFormat("MMM d, yyyy", Locale.US).format(slice.startCal.time).uppercase(Locale.US)
        } else {
            val startStr = SimpleDateFormat("MMM d", Locale.US).format(slice.startCal.time).uppercase(Locale.US)
            val endStr = SimpleDateFormat("MMM d, yyyy", Locale.US).format(slice.endCal.time).uppercase(Locale.US)
            "$startStr – $endStr"
        }

        val weekTargetMs = dailyTargetMs * slice.dayCount.toLong()
        val progressFraction = (totalMs.toFloat() / weekTargetMs.toFloat()).coerceIn(0f, 1f)
        val progressPercent = ((totalMs.toFloat() / weekTargetMs.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 999)
        val remainingMs = (weekTargetMs - totalMs).coerceAtLeast(0L)
        val activeDays = buckets.count { it.durationMs > 0L }

        return StatsPeriodReport(
            timeframe = StatsTimeframe.WEEK,
            headerDateLabel = headerLabel,
            totalFocusMs = totalMs,
            sessionCount = count,
            avgSessionMs = avgMs,
            longestSessionMs = longestMs,
            currentStreak = currentStreak,
            maxStreak = maxStreak,
            goalTargetMs = weekTargetMs,
            dailyTargetMs = dailyTargetMs,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            remainingToGoalMs = remainingMs,
            isGoalMet = totalMs >= weekTargetMs,
            canStepForward = slice.startCal.before(currentSlice.startCal),
            isCurrentPeriod = isCurrentWeek,
            chartBuckets = buckets,
            weekStrip = weekStrip,
            selectedSubjectId = subjectFilterId,
            previousPeriodTotalMs = prevTotalMs,
            deltaPercent = computeDeltaPercent(totalMs, prevTotalMs),
            peakWindowLabel = computePeakHourLabel(
                sessions = weekSessions,
                periodStartMs = slice.startCal.timeInMillis,
                periodEndMs = slice.endExclusiveCal.timeInMillis
            ),
            activeDaysInPeriod = activeDays,
            subjectBreakdown = computeSubjectBreakdown(unfilteredWeekSessions, knownSubjects),
            timeOfDay = computeTimeOfDayDistribution(weekSessions),
            recentPeriodSessions = weekSessions.sortedByDescending { it.startTime }.take(8)
        )
    }

    private fun buildMonthReport(
        allSessions: List<Session>,
        sessions: List<Session>,
        selectedDate: Calendar,
        todayStart: Calendar,
        dailyTargetMs: Long,
        currentStreak: Int,
        maxStreak: Int,
        weekStrip: List<WeekStripDay>,
        subjectFilterId: String?,
        knownSubjects: List<FocusSubject>
    ): StatsPeriodReport {
        val monthStart = startOfMonthCalendar(selectedDate)
        val nextMonthStart = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        val prevMonthStart = (monthStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
        val currentMonthStart = startOfMonthCalendar(todayStart)
        val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)

        val unfilteredMonthSessions = allSessions.filter {
            it.startTime >= monthStart.timeInMillis && it.startTime < nextMonthStart.timeInMillis
        }
        val monthSessions = sessions.filter {
            it.startTime >= monthStart.timeInMillis && it.startTime < nextMonthStart.timeInMillis
        }
        val prevMonthSessions = sessions.filter {
            it.startTime >= prevMonthStart.timeInMillis && it.startTime < monthStart.timeInMillis
        }
        val totalMs = monthSessions.sumOf { it.duration }
        val prevTotalMs = prevMonthSessions.sumOf { it.duration }
        val count = monthSessions.size
        val avgMs = if (count > 0) totalMs / count else 0L
        val longestMs = monthSessions.maxOfOrNull { it.duration } ?: 0L

        val tooltipDateFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val buckets = (1..daysInMonth).mapNotNull { dayOfMonth ->
            val dayCal = (monthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, dayOfMonth)
            }
            if (dayCal.after(todayStart)) {
                null
            } else {
                val daySessions = monthSessions.filter { isSameDay(it.startTime, dayCal) }
                val dayMs = daySessions.sumOf { it.duration }
                StatsChartBucket(
                    index = dayOfMonth - 1,
                    axisLabel = "$dayOfMonth",
                    tooltipTitle = tooltipDateFmt.format(dayCal.time),
                    durationMs = dayMs,
                    sessionCount = daySessions.size,
                    isCurrentPeriod = isSameDayCalendar(dayCal, todayStart),
                    subjectStacks = computeSubjectStacksForSessions(daySessions, knownSubjects)
                )
            }
        }

        val headerLabel = SimpleDateFormat("MMMM yyyy", Locale.US).format(monthStart.time)
            .uppercase(Locale.US)
        val monthTargetMs = dailyTargetMs * daysInMonth.toLong()
        val progressFraction = (totalMs.toFloat() / monthTargetMs.toFloat()).coerceIn(0f, 1f)
        val progressPercent = ((totalMs.toFloat() / monthTargetMs.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 999)
        val remainingMs = (monthTargetMs - totalMs).coerceAtLeast(0L)
        val activeDays = buckets.count { it.durationMs > 0L }

        return StatsPeriodReport(
            timeframe = StatsTimeframe.MONTH,
            headerDateLabel = headerLabel,
            totalFocusMs = totalMs,
            sessionCount = count,
            avgSessionMs = avgMs,
            longestSessionMs = longestMs,
            currentStreak = currentStreak,
            maxStreak = maxStreak,
            goalTargetMs = monthTargetMs,
            dailyTargetMs = dailyTargetMs,
            progressFraction = progressFraction,
            progressPercent = progressPercent,
            remainingToGoalMs = remainingMs,
            isGoalMet = totalMs >= monthTargetMs,
            canStepForward = monthStart.before(currentMonthStart),
            isCurrentPeriod = isSameDayCalendar(monthStart, currentMonthStart),
            chartBuckets = buckets,
            weekStrip = weekStrip,
            selectedSubjectId = subjectFilterId,
            previousPeriodTotalMs = prevTotalMs,
            deltaPercent = computeDeltaPercent(totalMs, prevTotalMs),
            peakWindowLabel = computePeakHourLabel(
                sessions = monthSessions,
                periodStartMs = monthStart.timeInMillis,
                periodEndMs = nextMonthStart.timeInMillis
            ),
            activeDaysInPeriod = activeDays,
            subjectBreakdown = computeSubjectBreakdown(unfilteredMonthSessions, knownSubjects),
            timeOfDay = computeTimeOfDayDistribution(monthSessions),
            recentPeriodSessions = monthSessions.sortedByDescending { it.startTime }.take(8)
        )
    }

    private fun buildWeekStrip(
        sessions: List<Session>,
        selectedDate: Calendar,
        todayStart: Calendar
    ): List<WeekStripDay> {
        val monday = startOfMondayWeekCalendar(selectedDate)
        val letters = listOf("M", "T", "W", "T", "F", "S", "S")
        return (0 until 7).map { offset ->
            val dayCal = (monday.clone() as Calendar).apply { add(Calendar.DATE, offset) }
            val hasFocus = sessions.any { isSameDay(it.startTime, dayCal) }
            WeekStripDay(
                dayLetter = letters[offset],
                dayNumber = dayCal.get(Calendar.DAY_OF_MONTH).toString(),
                calendarMillis = dayCal.timeInMillis,
                isSelected = isSameDayCalendar(dayCal, selectedDate),
                isToday = isSameDayCalendar(dayCal, todayStart),
                isFuture = dayCal.after(todayStart) && !isSameDayCalendar(dayCal, todayStart),
                hasFocusData = hasFocus
            )
        }
    }

    fun startOfDayCalendar(source: Calendar): Calendar {
        return (source.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun startOfMondayWeekCalendar(source: Calendar): Calendar {
        val cal = startOfDayCalendar(source)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val daysFromMonday = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
        cal.add(Calendar.DATE, -daysFromMonday)
        return cal
    }

    fun startOfMonthCalendar(source: Calendar): Calendar {
        return startOfDayCalendar(source).apply {
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }

    fun getMonthClippedWeeks(anchor: Calendar): List<MonthClippedWeek> {
        val monthStart = startOfMonthCalendar(anchor)
        val daysInMonth = monthStart.getActualMaximum(Calendar.DAY_OF_MONTH)
        val result = mutableListOf<MonthClippedWeek>()
        var cursorDay = 1
        while (cursorDay <= daysInMonth) {
            val startCal = (monthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, cursorDay)
            }
            val daysUntilSunday = when (startCal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> 6
                Calendar.TUESDAY -> 5
                Calendar.WEDNESDAY -> 4
                Calendar.THURSDAY -> 3
                Calendar.FRIDAY -> 2
                Calendar.SATURDAY -> 1
                Calendar.SUNDAY -> 0
                else -> 0
            }
            val endDay = minOf(cursorDay + daysUntilSunday, daysInMonth)
            val endCal = (monthStart.clone() as Calendar).apply {
                set(Calendar.DAY_OF_MONTH, endDay)
            }
            val endExclusiveCal = (endCal.clone() as Calendar).apply {
                add(Calendar.DATE, 1)
            }
            result.add(
                MonthClippedWeek(
                    startDay = cursorDay,
                    endDay = endDay,
                    startCal = startCal,
                    endCal = endCal,
                    endExclusiveCal = endExclusiveCal,
                    dayCount = (endDay - cursorDay + 1)
                )
            )
            cursorDay = endDay + 1
        }
        return result
    }

    fun findMonthClippedWeek(date: Calendar): MonthClippedWeek {
        val dayOfMonth = date.get(Calendar.DAY_OF_MONTH)
        val weeks = getMonthClippedWeeks(date)
        return weeks.firstOrNull { dayOfMonth in it.startDay..it.endDay } ?: weeks.first()
    }

    fun stepMonthClippedWeekBackward(selectedDate: Calendar): Calendar {
        val slice = findMonthClippedWeek(selectedDate)
        return (slice.startCal.clone() as Calendar).apply { add(Calendar.DATE, -1) }
    }

    fun stepMonthClippedWeekForward(
        selectedDate: Calendar,
        nowCal: Calendar = Calendar.getInstance()
    ): Calendar {
        val todayStart = startOfDayCalendar(nowCal)
        val slice = findMonthClippedWeek(selectedDate)
        val candidate = (slice.endCal.clone() as Calendar).apply { add(Calendar.DATE, 1) }
        return if (candidate.after(todayStart)) todayStart else candidate
    }

    private fun formatHourCompact(hour24: Int): String {
        return when {
            hour24 == 0 -> "12 AM"
            hour24 < 12 -> "$hour24 AM"
            hour24 == 12 -> "12 PM"
            else -> "${hour24 - 12} PM"
        }
    }

    fun formatDurationHero(ms: Long): String {
        if (ms <= 0L) return "0s"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatDurationShort(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalMinutes = ms / 60_000L
        val hours = totalMinutes / 60L
        val remMins = totalMinutes % 60L
        return when {
            hours > 0 && remMins > 0 -> "${hours}h ${remMins}m"
            hours > 0 -> "${hours}h"
            totalMinutes > 0 -> "${totalMinutes}m"
            else -> "${(ms / 1000L).coerceAtLeast(1L)}s"
        }
    }

    /**
     * Builds a Monday-aligned rolling [weeksCount]-week focus consistency heatmap ending
     * on the current week, scaling each day's intensity (0..4) against [dailyGoalMinutes].
     */
    fun buildHeatmapData(
        sessions: List<Session>,
        dailyGoalMinutes: Long,
        weeksCount: Int = 14,
        nowCal: Calendar = Calendar.getInstance(),
        subjectFilterId: String? = null,
        knownSubjects: List<FocusSubject> = emptyList()
    ): FocusHeatmapData {
        val safeWeeks = weeksCount.coerceIn(4, 26)
        val dailyTargetMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
        val effectiveSessions = filterSessionsBySubject(sessions, subjectFilterId, knownSubjects)
        val todayStart = startOfDayCalendar(nowCal)
        val currentWeekMonday = startOfMondayWeekCalendar(todayStart)
        val startMonday = (currentWeekMonday.clone() as Calendar).apply {
            add(Calendar.DATE, -((safeWeeks - 1) * 7))
        }

        val dayTotals = HashMap<String, Long>()
        val dayCounts = HashMap<String, Int>()
        val daySubjectTotals = HashMap<String, MutableMap<String, Pair<String, Long>>>()
        val daySubjectColors = HashMap<String, Long>()
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dateLabelFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val monthFmt = SimpleDateFormat("MMM", Locale.US)

        for (session in effectiveSessions) {
            if (session.startTime <= 0L || session.duration <= 0L) continue
            val key = keyFmt.format(Date(session.startTime))
            dayTotals[key] = (dayTotals[key] ?: 0L) + session.duration
            dayCounts[key] = (dayCounts[key] ?: 0) + 1
            val subMap = daySubjectTotals.getOrPut(key) { HashMap() }
            for (seg in resolveEffectiveSegments(session, knownSubjects)) {
                if (seg.durationMs <= 0L) continue
                daySubjectColors[seg.subjectId] = seg.colorHex
                val cur = subMap[seg.subjectId]
                subMap[seg.subjectId] = seg.subjectName to ((cur?.second ?: 0L) + seg.durationMs)
            }
        }

        val weeks = ArrayList<HeatmapWeekColumn>(safeWeeks)
        var activeDays = 0
        var goalMetDays = 0
        var totalWindowMs = 0L
        var lastLabeledMonth = -1

        for (weekIdx in 0 until safeWeeks) {
            val weekStart = (startMonday.clone() as Calendar).apply {
                add(Calendar.DATE, weekIdx * 7)
            }
            var monthLabel: String? = null
            val days = ArrayList<HeatmapDayCell>(7)

            for (dayOffset in 0 until 7) {
                val dayCal = (weekStart.clone() as Calendar).apply {
                    add(Calendar.DATE, dayOffset)
                }
                val dayMonth = dayCal.get(Calendar.MONTH)
                val dayOfMonth = dayCal.get(Calendar.DAY_OF_MONTH)
                if (monthLabel == null) {
                    if (weekIdx == 0 && dayOffset == 0) {
                        monthLabel = monthFmt.format(dayCal.time)
                        lastLabeledMonth = dayMonth
                    } else if (dayOfMonth == 1 && dayMonth != lastLabeledMonth) {
                        monthLabel = monthFmt.format(dayCal.time)
                        lastLabeledMonth = dayMonth
                    }
                }

                val isToday = isSameDayCalendar(dayCal, todayStart)
                val isFuture = dayCal.after(todayStart) && !isToday
                val key = keyFmt.format(dayCal.time)
                val durationMs = if (isFuture) 0L else (dayTotals[key] ?: 0L)
                val count = if (isFuture) 0 else (dayCounts[key] ?: 0)
                val topSubEntry = if (isFuture) null else daySubjectTotals[key]?.maxByOrNull { it.value.second }
                val ratio = if (durationMs > 0L) {
                    durationMs.toFloat() / dailyTargetMs.toFloat()
                } else {
                    0f
                }
                val isGoalMet = !isFuture && durationMs >= dailyTargetMs
                val level = when {
                    isFuture || durationMs <= 0L -> 0
                    isGoalMet -> 4
                    ratio >= 0.70f -> 3
                    ratio >= 0.35f -> 2
                    else -> 1
                }

                if (!isFuture && durationMs > 0L) {
                    activeDays++
                    totalWindowMs += durationMs
                }
                if (isGoalMet) {
                    goalMetDays++
                }

                days.add(
                    HeatmapDayCell(
                        calendarMillis = dayCal.timeInMillis,
                        dateLabel = dateLabelFmt.format(dayCal.time),
                        dayOfMonth = dayOfMonth,
                        durationMs = durationMs,
                        sessionCount = count,
                        intensityLevel = level,
                        isToday = isToday,
                        isFuture = isFuture,
                        isGoalMet = isGoalMet,
                        topSubjectName = topSubEntry?.value?.first,
                        topSubjectColorHex = topSubEntry?.key?.let { daySubjectColors[it] }
                    )
                )
            }

            weeks.add(
                HeatmapWeekColumn(
                    monthLabel = monthLabel,
                    days = days
                )
            )
        }

        return FocusHeatmapData(
            weeks = weeks,
            activeDaysCount = activeDays,
            goalMetDaysCount = goalMetDays,
            totalFocusMs = totalWindowMs,
            currentStreak = calculateStreak(sessions),
            maxStreak = calculateMaxStreak(sessions),
            windowWeeks = safeWeeks
        )
    }
}
