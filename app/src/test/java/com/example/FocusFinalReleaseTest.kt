package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.BackupValidationResult
import com.example.data.DynamicIslandTheme
import com.example.data.FocusBackupManager
import com.example.data.FocusOnboardingRepository
import com.example.data.FocusQuizEngine
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubjectRepository
import com.example.data.FocusWhatsNewCatalog
import com.example.data.FocusXpRepository
import com.example.data.LockAppLayout
import com.example.data.QuizDifficulty
import com.example.data.ScheduleRepeatMode
import com.example.data.SessionSubjectSegment
import com.example.data.StatsTimeframe
import com.example.service.ActiveIslandKind
import com.example.service.DynamicIslandManager
import com.example.ui.components.DynamicIslandDimensions
import com.example.ui.components.LockAppsTrayMetrics
import com.example.ui.theme.AppVisualTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FocusFinalReleaseTest {

    @Test
    fun quizEngine_generatesTenUniqueNonRepeatingQuestionsAcrossBatches() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FocusQuizEngine.replaceAskedSignatures(context, emptyList())

        val batch1 = FocusQuizEngine.generateQuizSet(context, count = 10, random = Random(42))
        val batch2 = FocusQuizEngine.generateQuizSet(context, count = 10, random = Random(42))

        assertEquals(10, batch1.size)
        assertEquals(10, batch2.size)

        val allSignatures = (batch1 + batch2).map { it.signature }
        assertEquals(20, allSignatures.distinct().size)

        // Every generated question accepts its own canonical answer case-insensitively
        for (q in batch1 + batch2) {
            assertTrue(FocusQuizEngine.checkAnswer(q, q.acceptedAnswers.first()))
            assertTrue(FocusQuizEngine.checkAnswer(q, "  ${q.acceptedAnswers.first().lowercase()}  "))
            assertFalse(FocusQuizEngine.checkAnswer(q, "___DEFINITELY_WRONG___"))
        }
    }

    @Test
    fun backupManager_roundTripsSettingsStatsXpSchedulesAndQuizMemory() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        // Populate state across repositories
        FocusSettingsRepository.setAppTheme(context, AppVisualTheme.SOLAR_AMBER)
        FocusSettingsRepository.setLockAppLayout(context, LockAppLayout.PILL_ROW)
        FocusSettingsRepository.setMinimalPillButtonSizeDp(context, 34)
        FocusSettingsRepository.setDailyGoalMinutes(context, 150L)

        val sessionStart = System.currentTimeMillis() - 3_600_000L
        FocusStatsRepository.recordCompletedSession(context, sessionStart, 1_800_000L)
        FocusXpRepository.recordCompletedSession(context, sessionStart, 1_800_000L, 150L)

        val schedule = FocusScheduleRepository.createNewSchedule(
            name = "Morning Deep Work",
            startHour = 8,
            startMinute = 30,
            endHour = 10,
            endMinute = 0,
            repeatMode = ScheduleRepeatMode.WEEKDAYS,
            customDays = emptySet(),
            warningMinutesBefore = 15
        )
        FocusScheduleRepository.addOrUpdateSchedule(context, schedule)
        FocusQuizEngine.generateQuizSet(context, count = 5, random = Random(7))

        val exportedJson = FocusBackupManager.exportToJson(context)
        val validation = FocusBackupManager.validateBackupJson(exportedJson)
        assertTrue(validation is BackupValidationResult.Valid)
        val valid = validation as BackupValidationResult.Valid
        assertEquals(1, valid.summary.sessionCount)
        assertEquals(1, valid.summary.scheduleCount)
        assertEquals(5, valid.summary.quizHistoryCount)

        // Mutate state away, then restore from JSON
        FocusSettingsRepository.setAppTheme(context, AppVisualTheme.NOTHING_DOT)
        FocusSettingsRepository.setDailyGoalMinutes(context, 60L)
        FocusStatsRepository.replaceAllSessions(context, emptyList())
        FocusQuizEngine.replaceAskedSignatures(context, emptyList())

        val applyResult = FocusBackupManager.applyValidatedBackup(context, valid.summary)
        assertTrue(applyResult.isSuccess)

        val restoredSettings = FocusSettingsRepository.getCurrent(context)
        assertEquals(AppVisualTheme.SOLAR_AMBER, restoredSettings.appTheme)
        assertEquals(34, restoredSettings.minimalPillButtonSizeDp)
        assertEquals(150L, restoredSettings.dailyGoalMinutes)
        assertEquals(1, FocusStatsRepository.getCachedSessions(context).size)
        val restoredSchedule = FocusScheduleRepository.getCurrent(context).schedules.firstOrNull()
        assertEquals(15, restoredSchedule?.warningMinutesBefore)
        assertEquals(5, FocusQuizEngine.getAskedCount(context))
    }

    @Test
    fun onboarding_showsOnFreshInstallAndSkipsOnExistingFootprint() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertTrue(FocusOnboardingRepository.shouldShowFirstInstallSetup(context))

        // Mid-setup edits (like choosing a goal during setup) keep setup active until finished
        FocusSettingsRepository.setDailyGoalMinutes(context, 180L)
        FocusOnboardingRepository.markSetupCompleted(context)
        assertFalse(FocusOnboardingRepository.shouldShowFirstInstallSetup(context))
    }

    @Test
    fun quizEngine_supportsEasyDefaultAndHardDifficultiesAndPersistsSetting() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(QuizDifficulty.DEFAULT, FocusSettingsRepository.getCurrent(context).quizDifficulty)

        FocusSettingsRepository.setQuizDifficulty(context, QuizDifficulty.HARD)
        assertEquals(QuizDifficulty.HARD, FocusSettingsRepository.getCurrent(context).quizDifficulty)

        FocusSettingsRepository.setQuizDifficulty(context, QuizDifficulty.EASY)
        assertEquals(QuizDifficulty.EASY, FocusSettingsRepository.getCurrent(context).quizDifficulty)

        for (difficulty in QuizDifficulty.entries) {
            FocusQuizEngine.replaceAskedSignatures(context, emptyList())
            val batch = FocusQuizEngine.generateQuizSet(
                context = context,
                count = 15,
                random = Random(99),
                difficulty = difficulty
            )
            assertEquals(15, batch.size)
            assertEquals(15, batch.map { it.signature }.distinct().size)
            for (q in batch) {
                assertTrue(FocusQuizEngine.checkAnswer(q, q.acceptedAnswers.first()))
            }
        }
    }

    @Test
    fun whatsNew_containsLatestHighlightsInRelease40() {
        assertEquals(40, FocusWhatsNewCatalog.CURRENT_RELEASE_ID)
        assertEquals(1, FocusWhatsNewCatalog.releases.size)
        val release = FocusWhatsNewCatalog.releases.first()
        assertEquals(40, release.releaseId)
        assertEquals("", release.summary)
        val items = release.items
        assertTrue(items.size >= 10)
        assertTrue(items.all { it.description.isEmpty() })
        assertTrue(items.any { it.title.contains("obsidian", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("Glass", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("multiple allowed apps", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("default app icons", ignoreCase = true) })
        assertTrue(items.none { it.title.contains("Redesigned the Dot theme", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("Share recap", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("peak focus time", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("daily goal %", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("solid-color squares", ignoreCase = true) })
        assertTrue(items.any { it.title.contains("battery", ignoreCase = true) })
    }

    @Test
    fun dynamicIslandSettings_persistAndClampCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val initial = FocusSettingsRepository.getCurrent(context)
        assertEquals(BuildConfig.ENABLE_DYNAMIC_ISLAND, initial.dynamicIslandEnabled)
        assertEquals(DynamicIslandTheme.DOT, initial.dynamicIslandTheme)
        assertEquals(FocusSettingsRepository.DEFAULT_DI_SCALE, initial.dynamicIslandScale, 0.001f)
        assertEquals(BuildConfig.ENABLE_DYNAMIC_ISLAND, initial.dynamicIslandCatEnabled)
        assertTrue(initial.dynamicIslandEssentialAppEnabled)
        assertTrue(initial.dynamicIslandScheduleWarningEnabled)
        assertTrue(initial.dynamicIslandCelebrationEnabled)
        assertEquals(BuildConfig.ENABLE_NOTIFICATION_BLOCKER, initial.dynamicIslandNotificationSummaryEnabled)
        assertEquals(BuildConfig.ENABLE_LIVE_PILL, initial.livePillEnabled)

        FocusSettingsRepository.setDynamicIslandCatEnabled(context, false)
        assertFalse(FocusSettingsRepository.getCurrent(context).dynamicIslandCatEnabled)
        FocusSettingsRepository.setDynamicIslandCatEnabled(context, true)
        assertEquals(BuildConfig.ENABLE_DYNAMIC_ISLAND, FocusSettingsRepository.getCurrent(context).dynamicIslandCatEnabled)

        FocusSettingsRepository.setDynamicIslandEnabled(context, false)
        assertFalse(FocusSettingsRepository.getCurrent(context).dynamicIslandEnabled)
        FocusSettingsRepository.setDynamicIslandEnabled(context, true)

        FocusSettingsRepository.setDynamicIslandTheme(context, DynamicIslandTheme.MATERIAL_YOU)
        FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, 1.8f)
        FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, 99)
        FocusSettingsRepository.setDynamicIslandScale(context, 2.5f)
        FocusSettingsRepository.setDynamicIslandCelebrationDurationSec(context, 25)
        FocusSettingsRepository.setDynamicIslandEssentialAppEnabled(context, false)
        FocusSettingsRepository.setDynamicIslandNotificationSummaryEnabled(context, false)

        val updated = FocusSettingsRepository.getCurrent(context)
        assertEquals(DynamicIslandTheme.MATERIAL_YOU, updated.dynamicIslandTheme)
        assertEquals(1.0f, updated.dynamicIslandOffsetXFraction, 0.001f)
        assertEquals(FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP, updated.dynamicIslandTopOffsetDp)
        assertEquals(FocusSettingsRepository.MAX_DI_SCALE, updated.dynamicIslandScale, 0.001f)
        assertEquals(1.0f, updated.dynamicIslandScale, 0.001f)
        assertEquals(FocusSettingsRepository.MAX_DI_CELEBRATION_SEC, updated.dynamicIslandCelebrationDurationSec)
        assertFalse(updated.dynamicIslandEssentialAppEnabled)
        assertFalse(updated.dynamicIslandNotificationSummaryEnabled)

        FocusSettingsRepository.setDynamicIslandScale(context, 0.1f)
        assertEquals(0.50f, FocusSettingsRepository.getCurrent(context).dynamicIslandScale, 0.001f)

        // Independent vertical reach (-60..+60dp) and height (28..46dp, default 34dp)
        FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, -80)
        assertEquals(
            FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
            FocusSettingsRepository.getCurrent(context).dynamicIslandTopOffsetDp
        )
        FocusSettingsRepository.setDynamicIslandHeightDp(context, 42)
        assertEquals(42, FocusSettingsRepository.getCurrent(context).dynamicIslandHeightDp)
        FocusSettingsRepository.setDynamicIslandHeightDp(context, 10)
        assertEquals(
            FocusSettingsRepository.MIN_DI_HEIGHT_DP,
            FocusSettingsRepository.getCurrent(context).dynamicIslandHeightDp
        )

        // Compact dimensions: width 122dp..192dp, height 28dp..46dp
        assertEquals(122f, DynamicIslandDimensions.pillWidthDp(0.50f, 412f), 0.01f)
        assertEquals(192f, DynamicIslandDimensions.pillWidthDp(1.00f, 412f), 0.01f)
        assertEquals(28f, DynamicIslandDimensions.pillHeightDp(20), 0.01f)
        assertEquals(34f, DynamicIslandDimensions.pillHeightDp(34), 0.01f)
        assertEquals(46f, DynamicIslandDimensions.pillHeightDp(60), 0.01f)

        // Schedule countdown warning lead time clamping (1..30 min) and propagation
        val sched = FocusScheduleRepository.createNewSchedule(
            name = "Evening Study",
            startHour = 20,
            startMinute = 0,
            endHour = 21,
            endMinute = 0,
            repeatMode = ScheduleRepeatMode.DAILY,
            customDays = emptySet(),
            warningMinutesBefore = 10
        )
        FocusScheduleRepository.addOrUpdateSchedule(context, sched)
        FocusSettingsRepository.setDynamicIslandScheduleWarningMinutes(context, 0)
        assertEquals(
            FocusSettingsRepository.MIN_DI_SCHEDULE_WARNING_MIN,
            FocusSettingsRepository.getCurrent(context).dynamicIslandScheduleWarningMinutes
        )
        FocusSettingsRepository.setDynamicIslandScheduleWarningMinutes(context, 2)
        assertEquals(2, FocusSettingsRepository.getCurrent(context).dynamicIslandScheduleWarningMinutes)
        assertEquals(
            2,
            FocusScheduleRepository.getCurrent(context).schedules.first { it.id == sched.id }.warningMinutesBefore
        )
    }

    @Test
    fun dynamicIslandManager_alignmentGuideTakesPriorityAndClearsCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FocusSettingsRepository.setDynamicIslandEnabled(context, true)
        DynamicIslandManager.hideSettingsPreview(context)
        DynamicIslandManager.showSettingsPreview(context)
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) {
            assertEquals(ActiveIslandKind.NONE, DynamicIslandManager.uiState.value.activeKind)
            return
        }
        assertEquals(ActiveIslandKind.SETTINGS_PREVIEW, DynamicIslandManager.uiState.value.activeKind)

        DynamicIslandManager.showAlignmentGuide(context)
        assertTrue(DynamicIslandManager.uiState.value.alignmentGuideActive)
        assertEquals(ActiveIslandKind.ALIGNMENT_GUIDE, DynamicIslandManager.uiState.value.activeKind)
        assertFalse(DynamicIslandManager.uiState.value.canExpandOnTap)

        DynamicIslandManager.hideAlignmentGuide(context)
        assertFalse(DynamicIslandManager.uiState.value.alignmentGuideActive)
        assertEquals(ActiveIslandKind.SETTINGS_PREVIEW, DynamicIslandManager.uiState.value.activeKind)

        DynamicIslandManager.hideSettingsPreview(context)
        assertEquals(ActiveIslandKind.NONE, DynamicIslandManager.uiState.value.activeKind)
    }

    @Test
    fun lockTrayMetrics_matchesPhoneAndTabletConstraints() {
        // 360dp phone: min(360 - 44, 400) - 32 = 284dp
        assertEquals(284f, LockAppsTrayMetrics.computeLockTrayContentWidthDp(360f), 0.01f)
        // 412dp Pixel phone: min(412 - 44, 400) - 32 = 336dp
        assertEquals(336f, LockAppsTrayMetrics.computeLockTrayContentWidthDp(412f), 0.01f)
        // 800dp tablet: min(800 - 44, 400) - 32 = 368dp
        assertEquals(368f, LockAppsTrayMetrics.computeLockTrayContentWidthDp(800f), 0.01f)
    }

    @Test
    fun subjectRepository_midSessionSwitchingConservesTotalDurationExactly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences(FocusSubjectRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        FocusSubjectRepository.reloadFromPrefs(context)
        // Default list contains only General (no prefilled presets)
        val initialSubjects = FocusSubjectRepository.getCurrent(context).subjects
        assertEquals(1, initialSubjects.size)
        assertEquals(FocusSubjectRepository.GENERAL_SUBJECT_ID, initialSubjects.first().id)

        val studySub = FocusSubjectRepository.upsertSubject(
            context = context,
            name = "Study",
            colorHex = 0xFF38BDF8L,
            iconKey = "school"
        )
        val codingSub = FocusSubjectRepository.upsertSubject(
            context = context,
            name = "Coding",
            colorHex = 0xFF34D399L,
            iconKey = "code"
        )

        val start = 1_700_000_000_000L
        FocusSubjectRepository.startSessionTracking(
            context = context,
            preferredSubjectId = studySub.id,
            startTimeMs = start
        )
        // Switch 20s later to Coding
        FocusSubjectRepository.switchSubjectMidSession(
            context = context,
            nextSubjectId = codingSub.id,
            nowMs = start + 20_000L
        )
        // Finalize 30s after start (Total active focus with quiz pause adjustment = 25s)
        val finalized = FocusSubjectRepository.finalizeSessionSegments(
            context = context,
            endTimeMs = start + 30_000L,
            totalDurationMs = 25_000L
        )
        assertEquals(2, finalized.segments.size)
        assertEquals(25_000L, finalized.segments.sumOf { it.durationMs })
        // 20/30 of 25_000 = 16_667ms -> Study was dominant
        assertEquals(studySub.id, finalized.primarySubjectId)
    }

    @Test
    fun statsRepository_filtersMultiSubjectSessionsAndSchedulesBindSubjectId() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val studySub = FocusSubjectRepository.upsertSubject(context, name = "Study", colorHex = 0xFF38BDF8L, iconKey = "school")
        val codingSub = FocusSubjectRepository.upsertSubject(context, name = "Coding", colorHex = 0xFF34D399L, iconKey = "code")
        val knownSubjects = FocusSubjectRepository.getCurrent(context).subjects

        val nov20 = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.NOVEMBER, 20, 10, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val baseMs = nov20.timeInMillis
        val segmentedSession = Session(
            startTime = baseMs,
            duration = 60L * 60_000L,
            subjectId = studySub.id,
            subjectName = "Study",
            subjectColorHex = 0xFF38BDF8,
            segments = listOf(
                SessionSubjectSegment(studySub.id, "Study", 0xFF38BDF8, baseMs, 40L * 60_000L),
                SessionSubjectSegment(codingSub.id, "Coding", 0xFF34D399, baseMs + 40L * 60_000L, 20L * 60_000L)
            )
        )

        val codingFiltered = FocusStatsRepository.buildPeriodReport(
            sessions = listOf(segmentedSession),
            timeframe = StatsTimeframe.DAY,
            selectedDate = nov20,
            dailyGoalMinutes = 120L,
            nowCal = nov20,
            subjectFilterId = codingSub.id,
            knownSubjects = knownSubjects
        )
        assertEquals(20L * 60_000L, codingFiltered.totalFocusMs)
        assertEquals(2, codingFiltered.subjectBreakdown.size)
        assertEquals(20L * 60_000L, codingFiltered.timeOfDay.morningMs)
        assertEquals(40L * 60_000L, codingFiltered.subjectBreakdown.first { it.subjectId == studySub.id }.totalMs)

        val boundSched = FocusScheduleRepository.createNewSchedule(
            name = "Morning Coding",
            startHour = 9,
            startMinute = 0,
            endHour = 10,
            endMinute = 0,
            repeatMode = ScheduleRepeatMode.DAILY,
            customDays = emptySet(),
            warningMinutesBefore = 5,
            subjectId = codingSub.id
        )
        FocusScheduleRepository.addOrUpdateSchedule(context, boundSched)
        val persisted = FocusScheduleRepository.getCurrent(context).schedules.first { it.id == boundSched.id }
        assertEquals(codingSub.id, persisted.subjectId)
    }

    @Test
    fun focusSettings_geminiColdLaunchCompanionsIncludeGoogleSearchHost() {
        val companions = FocusSettingsRepository.companionPackagesFor("com.google.android.apps.bard")
        assertTrue("com.google.android.googlequicksearchbox" in companions)
        assertTrue("com.google.android.apps.bard" in companions)
        val reverseCompanions = FocusSettingsRepository.companionPackagesFor("com.google.android.googlequicksearchbox")
        assertTrue("com.google.android.apps.bard" in reverseCompanions)
    }
}
