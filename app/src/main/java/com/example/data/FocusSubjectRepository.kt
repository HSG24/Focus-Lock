package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@Immutable
data class FocusSubject(
    val id: String,
    val name: String,
    val colorHex: Long,
    val iconKey: String = "bolt",
    val dailyTargetMinutes: Long = 0L,
    val archived: Boolean = false
) {
    val color: Color get() = Color(colorHex)
}

@Immutable
data class SessionSubjectSegment(
    val subjectId: String,
    val subjectName: String,
    val colorHex: Long,
    val startTimeMs: Long,
    val durationMs: Long
) {
    val color: Color get() = Color(colorHex)
}

@Immutable
data class FinalizedSubjectData(
    val primarySubjectId: String,
    val primarySubjectName: String,
    val primaryColorHex: Long,
    val segments: List<SessionSubjectSegment>
)

@Immutable
data class FocusSubjectsState(
    val subjects: List<FocusSubject> = FocusSubjectRepository.DEFAULT_SUBJECTS,
    val activeSubjectId: String = FocusSubjectRepository.DEFAULT_SUBJECT_ID,
    val activeSessionSegments: List<SessionSubjectSegment> = emptyList(),
    val currentSegmentStartedAtMs: Long = 0L
) {
    val visibleSubjects: List<FocusSubject>
        get() = subjects.filter { !it.archived }

    val activeSubject: FocusSubject
        get() = subjects.firstOrNull { it.id == activeSubjectId }
            ?: visibleSubjects.firstOrNull()
            ?: FocusSubjectRepository.GENERAL_SUBJECT
}

object FocusSubjectRepository {
    const val PREFS_NAME = "focus_subjects_prefs"
    private const val KEY_SUBJECTS = "subjects_json"
    private const val KEY_ACTIVE_SUBJECT_ID = "active_subject_id"
    private const val KEY_ACTIVE_SEGMENTS = "active_session_segments_json"
    private const val KEY_SEGMENT_STARTED_AT = "current_segment_started_at_ms"

    const val GENERAL_SUBJECT_ID = "sub_general"
    const val DEFAULT_SUBJECT_ID = "sub_deep_work"

    val SUBJECT_COLOR_SWATCHES: List<Long> = listOf(
        0xFFFF4D5A, // Crimson Coral
        0xFF38BDF8, // Luminous Cyan
        0xFF34D399, // Emerald Mint
        0xFFFBBF24, // Solar Amber
        0xFFA78BFA, // Violet
        0xFFFB7185, // Rose
        0xFF2DD4BF, // Teal
        0xFF94A3B8  // Neutral Slate
    )

    val SUBJECT_ICON_KEYS: List<String> = listOf(
        "bolt",
        "school",
        "code",
        "menu_book",
        "edit_note",
        "calculate",
        "science",
        "palette",
        "work",
        "layers"
    )

    val GENERAL_SUBJECT = FocusSubject(
        id = GENERAL_SUBJECT_ID,
        name = "General",
        colorHex = 0xFF94A3B8,
        iconKey = "layers",
        dailyTargetMinutes = 0L,
        archived = false
    )

    val DEFAULT_SUBJECTS: List<FocusSubject> = listOf(
        FocusSubject(
            id = "sub_deep_work",
            name = "Deep Work",
            colorHex = 0xFFFF4D5A,
            iconKey = "bolt"
        ),
        FocusSubject(
            id = "sub_study",
            name = "Study",
            colorHex = 0xFF38BDF8,
            iconKey = "school"
        ),
        FocusSubject(
            id = "sub_coding",
            name = "Coding",
            colorHex = 0xFF34D399,
            iconKey = "code"
        ),
        FocusSubject(
            id = "sub_reading",
            name = "Reading",
            colorHex = 0xFFFBBF24,
            iconKey = "menu_book"
        ),
        FocusSubject(
            id = "sub_practice",
            name = "Practice",
            colorHex = 0xFFA78BFA,
            iconKey = "edit_note"
        ),
        GENERAL_SUBJECT
    )

    @Volatile
    private var _state: MutableStateFlow<FocusSubjectsState>? = null
    private val lock = Any()

    fun observe(context: Context): StateFlow<FocusSubjectsState> {
        val appCtx = context.applicationContext
        _state?.let { return it.asStateFlow() }
        synchronized(lock) {
            _state?.let { return it.asStateFlow() }
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val initial = readState(prefs)
            val flow = MutableStateFlow(initial)
            _state = flow
            return flow.asStateFlow()
        }
    }

    fun getCurrent(context: Context): FocusSubjectsState {
        return observe(context).value
    }

    fun reloadFromPrefs(context: Context) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val reloaded = readState(prefs)
            if (_state != null) {
                _state!!.value = reloaded
            } else {
                _state = MutableStateFlow(reloaded)
            }
        }
    }

    fun findSubject(context: Context, subjectId: String?): FocusSubject {
        val state = getCurrent(context)
        if (subjectId.isNullOrBlank()) return state.activeSubject
        return state.subjects.firstOrNull { it.id == subjectId } ?: state.activeSubject
    }

    fun selectActiveSubject(context: Context, subjectId: String) {
        mutate(context) { cur ->
            val exists = cur.subjects.any { it.id == subjectId && !it.archived }
            if (!exists) cur else cur.copy(activeSubjectId = subjectId)
        }
    }

    fun upsertSubject(
        context: Context,
        id: String? = null,
        name: String,
        colorHex: Long,
        iconKey: String = "bolt",
        dailyTargetMinutes: Long = 0L
    ): FocusSubject {
        val trimmed = name.trim().take(24)
        require(trimmed.isNotEmpty()) { "Subject name cannot be empty" }
        val resolvedId = id?.takeIf { it.isNotBlank() } ?: "sub_${UUID.randomUUID().toString().take(8)}"
        val safeTarget = dailyTargetMinutes.coerceIn(0L, 720L)
        val newSubject = FocusSubject(
            id = resolvedId,
            name = trimmed,
            colorHex = colorHex,
            iconKey = iconKey.ifBlank { "bolt" },
            dailyTargetMinutes = safeTarget,
            archived = false
        )
        mutate(context) { cur ->
            val idx = cur.subjects.indexOfFirst { it.id == resolvedId }
            val updated = if (idx >= 0) {
                cur.subjects.toMutableList().apply { set(idx, newSubject) }
            } else {
                // Keep General at the end when adding new custom subjects
                val nonGeneral = cur.subjects.filter { it.id != GENERAL_SUBJECT_ID }
                val general = cur.subjects.firstOrNull { it.id == GENERAL_SUBJECT_ID } ?: GENERAL_SUBJECT
                nonGeneral + newSubject + general
            }
            cur.copy(
                subjects = updated,
                activeSubjectId = newSubject.id
            )
        }
        return newSubject
    }

    fun archiveOrDeleteSubject(context: Context, subjectId: String) {
        if (subjectId == GENERAL_SUBJECT_ID) return
        mutate(context) { cur ->
            val remaining = cur.subjects.filterNot { it.id == subjectId }
                .ifEmpty { listOf(GENERAL_SUBJECT) }
            val nextActive = if (cur.activeSubjectId == subjectId) {
                remaining.firstOrNull { !it.archived }?.id ?: GENERAL_SUBJECT_ID
            } else {
                cur.activeSubjectId
            }
            cur.copy(
                subjects = remaining,
                activeSubjectId = nextActive
            )
        }
    }

    fun startSessionTracking(
        context: Context,
        preferredSubjectId: String? = null,
        startTimeMs: Long = System.currentTimeMillis()
    ) {
        mutate(context) { cur ->
            val targetId = preferredSubjectId?.takeIf { sid ->
                cur.subjects.any { it.id == sid && !it.archived }
            } ?: cur.activeSubjectId.takeIf { sid ->
                cur.subjects.any { it.id == sid && !it.archived }
            } ?: cur.visibleSubjects.firstOrNull()?.id ?: GENERAL_SUBJECT_ID
            cur.copy(
                activeSubjectId = targetId,
                activeSessionSegments = emptyList(),
                currentSegmentStartedAtMs = startTimeMs
            )
        }
    }

    /**
     * Switches the active work/subject cleanly mid-session while attributing elapsed focus time
     * up to [nowMs] directly to the outgoing subject segment.
     */
    fun switchSubjectMidSession(
        context: Context,
        nextSubjectId: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        mutate(context) { cur ->
            val nextSub = cur.subjects.firstOrNull { it.id == nextSubjectId && !it.archived } ?: return@mutate cur
            if (cur.activeSubjectId == nextSub.id) return@mutate cur

            val prevSub = cur.subjects.firstOrNull { it.id == cur.activeSubjectId } ?: cur.activeSubject
            val segStart = cur.currentSegmentStartedAtMs
            val updatedSegments = if (segStart > 0L && nowMs > segStart) {
                appendOrCoalesceSegment(
                    existing = cur.activeSessionSegments,
                    segment = SessionSubjectSegment(
                        subjectId = prevSub.id,
                        subjectName = prevSub.name,
                        colorHex = prevSub.colorHex,
                        startTimeMs = segStart,
                        durationMs = (nowMs - segStart).coerceAtLeast(1_000L)
                    )
                )
            } else {
                cur.activeSessionSegments
            }

            cur.copy(
                activeSubjectId = nextSub.id,
                activeSessionSegments = updatedSegments,
                currentSegmentStartedAtMs = nowMs
            )
        }
    }

    /**
     * Finalizes the active focus session's subject segments at session unlock/completion.
     * Guarantees the sum of all returned segment durations equals [totalDurationMs] exactly,
     * preserving proportional time even when quiz unlock paused the timer.
     */
    fun finalizeSessionSegments(
        context: Context,
        endTimeMs: Long,
        totalDurationMs: Long
    ): FinalizedSubjectData {
        val safeTotal = totalDurationMs.coerceAtLeast(0L)
        var result = FinalizedSubjectData(
            primarySubjectId = GENERAL_SUBJECT.id,
            primarySubjectName = GENERAL_SUBJECT.name,
            primaryColorHex = GENERAL_SUBJECT.colorHex,
            segments = emptyList()
        )

        mutate(context) { cur ->
            val activeSub = cur.activeSubject
            val segStart = cur.currentSegmentStartedAtMs
            val openSegment = if (segStart > 0L && endTimeMs > segStart) {
                SessionSubjectSegment(
                    subjectId = activeSub.id,
                    subjectName = activeSub.name,
                    colorHex = activeSub.colorHex,
                    startTimeMs = segStart,
                    durationMs = (endTimeMs - segStart).coerceAtLeast(1_000L)
                )
            } else {
                null
            }

            val rawSegments = if (openSegment != null) {
                appendOrCoalesceSegment(cur.activeSessionSegments, openSegment)
            } else {
                cur.activeSessionSegments
            }

            val normalizedSegments = normalizeSegmentsToDuration(
                segments = rawSegments,
                fallbackSubject = activeSub,
                sessionStartMs = (endTimeMs - safeTotal).coerceAtLeast(1L),
                totalDurationMs = safeTotal
            )

            val dominantBySubject = normalizedSegments
                .groupBy { it.subjectId }
                .mapValues { (_, list) -> list.sumOf { it.durationMs } to list.first() }
                .maxByOrNull { it.value.first }
                ?.value
                ?.second

            val primary = dominantBySubject?.let { seg ->
                FinalizedSubjectData(
                    primarySubjectId = seg.subjectId,
                    primarySubjectName = seg.subjectName,
                    primaryColorHex = seg.colorHex,
                    segments = normalizedSegments
                )
            } ?: FinalizedSubjectData(
                primarySubjectId = activeSub.id,
                primarySubjectName = activeSub.name,
                primaryColorHex = activeSub.colorHex,
                segments = normalizedSegments
            )

            result = primary
            cur.copy(
                activeSessionSegments = emptyList(),
                currentSegmentStartedAtMs = 0L
            )
        }

        return result
    }

    private fun normalizeSegmentsToDuration(
        segments: List<SessionSubjectSegment>,
        fallbackSubject: FocusSubject,
        sessionStartMs: Long,
        totalDurationMs: Long
    ): List<SessionSubjectSegment> {
        if (totalDurationMs <= 0L) return emptyList()
        val positive = segments.filter { it.durationMs > 0L }
        if (positive.isEmpty()) {
            return listOf(
                SessionSubjectSegment(
                    subjectId = fallbackSubject.id,
                    subjectName = fallbackSubject.name,
                    colorHex = fallbackSubject.colorHex,
                    startTimeMs = sessionStartMs,
                    durationMs = totalDurationMs
                )
            )
        }
        val rawSum = positive.sumOf { it.durationMs }.coerceAtLeast(1L)
        if (rawSum == totalDurationMs) return positive

        // Largest-remainder exact scaling so segment totals always match totalDurationMs
        var assignedSum = 0L
        val scaled = ArrayList<SessionSubjectSegment>(positive.size)
        val remainders = DoubleArray(positive.size)
        val ratio = totalDurationMs.toDouble() / rawSum.toDouble()

        for (i in positive.indices) {
            val exact = positive[i].durationMs * ratio
            val floorVal = exact.toLong()
            assignedSum += floorVal
            remainders[i] = exact - floorVal
            scaled.add(positive[i].copy(durationMs = floorVal))
        }

        var leftover = (totalDurationMs - assignedSum).toInt().coerceAtLeast(0)
        if (leftover > 0) {
            val order = remainders.indices.sortedByDescending { remainders[it] }
            for (idx in order) {
                if (leftover <= 0) break
                scaled[idx] = scaled[idx].copy(durationMs = scaled[idx].durationMs + 1L)
                leftover--
            }
        }

        return scaled.filter { it.durationMs > 0L }
    }

    private fun appendOrCoalesceSegment(
        existing: List<SessionSubjectSegment>,
        segment: SessionSubjectSegment
    ): List<SessionSubjectSegment> {
        if (segment.durationMs <= 0L) return existing
        val last = existing.lastOrNull()
        return if (last != null && last.subjectId == segment.subjectId) {
            existing.dropLast(1) + last.copy(durationMs = last.durationMs + segment.durationMs)
        } else {
            existing + segment
        }
    }

    private inline fun mutate(
        context: Context,
        transform: (FocusSubjectsState) -> FocusSubjectsState
    ) {
        val appCtx = context.applicationContext
        observe(appCtx)
        synchronized(lock) {
            val current = _state?.value ?: FocusSubjectsState()
            val updated = transform(current)
            _state?.value = updated
            writeState(appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE), updated)
        }
    }

    private fun readState(prefs: SharedPreferences): FocusSubjectsState {
        val subjects = parseSubjects(prefs.getString(KEY_SUBJECTS, null)).ifEmpty { DEFAULT_SUBJECTS }
        val activeId = prefs.getString(KEY_ACTIVE_SUBJECT_ID, null)
            ?.takeIf { id -> subjects.any { it.id == id && !it.archived } }
            ?: subjects.firstOrNull { !it.archived }?.id
            ?: GENERAL_SUBJECT_ID
        val segments = parseSegments(prefs.getString(KEY_ACTIVE_SEGMENTS, null))
        val startedAt = prefs.getLong(KEY_SEGMENT_STARTED_AT, 0L)
        return FocusSubjectsState(
            subjects = subjects,
            activeSubjectId = activeId,
            activeSessionSegments = segments,
            currentSegmentStartedAtMs = startedAt
        )
    }

    private fun writeState(prefs: SharedPreferences, state: FocusSubjectsState) {
        prefs.edit()
            .putString(KEY_SUBJECTS, serializeSubjects(state.subjects))
            .putString(KEY_ACTIVE_SUBJECT_ID, state.activeSubjectId)
            .putString(KEY_ACTIVE_SEGMENTS, serializeSegments(state.activeSessionSegments))
            .putLong(KEY_SEGMENT_STARTED_AT, state.currentSegmentStartedAtMs)
            .apply()
    }

    private fun parseSubjects(raw: String?): List<FocusSubject> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id").ifBlank { continue }
                    val name = o.optString("name").ifBlank { continue }
                    add(
                        FocusSubject(
                            id = id,
                            name = name,
                            colorHex = o.optLong("colorHex", 0xFF38BDF8L),
                            iconKey = o.optString("iconKey", "bolt").ifBlank { "bolt" },
                            dailyTargetMinutes = o.optLong("dailyTargetMinutes", 0L).coerceAtLeast(0L),
                            archived = o.optBoolean("archived", false)
                        )
                    )
                }
            }
            if (list.none { it.id == GENERAL_SUBJECT_ID }) list + GENERAL_SUBJECT else list
        }.getOrDefault(emptyList())
    }

    private fun serializeSubjects(subjects: List<FocusSubject>): String {
        val arr = JSONArray()
        for (s in subjects) {
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("colorHex", s.colorHex)
                    put("iconKey", s.iconKey)
                    put("dailyTargetMinutes", s.dailyTargetMinutes)
                    put("archived", s.archived)
                }
            )
        }
        return arr.toString()
    }

    fun parseSegments(raw: String?): List<SessionSubjectSegment> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            parseSegmentsArray(JSONArray(raw))
        }.getOrDefault(emptyList())
    }

    fun parseSegmentsArray(arr: JSONArray?): List<SessionSubjectSegment> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val sid = o.optString("subjectId").ifBlank { GENERAL_SUBJECT_ID }
                val sname = o.optString("subjectName").ifBlank { GENERAL_SUBJECT.name }
                val dur = o.optLong("durationMs", 0L)
                if (dur > 0L) {
                    add(
                        SessionSubjectSegment(
                            subjectId = sid,
                            subjectName = sname,
                            colorHex = o.optLong("colorHex", GENERAL_SUBJECT.colorHex),
                            startTimeMs = o.optLong("startTimeMs", 0L),
                            durationMs = dur
                        )
                    )
                }
            }
        }
    }

    fun serializeSegments(segments: List<SessionSubjectSegment>): String {
        return serializeSegmentsArray(segments).toString()
    }

    fun serializeSegmentsArray(segments: List<SessionSubjectSegment>): JSONArray {
        val arr = JSONArray()
        for (seg in segments) {
            arr.put(
                JSONObject().apply {
                    put("subjectId", seg.subjectId)
                    put("subjectName", seg.subjectName)
                    put("colorHex", seg.colorHex)
                    put("startTimeMs", seg.startTimeMs)
                    put("durationMs", seg.durationMs)
                }
            )
        }
        return arr
    }
}
