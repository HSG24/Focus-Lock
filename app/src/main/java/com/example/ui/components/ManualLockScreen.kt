package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import com.example.BuildConfig
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AllowedApp
import com.example.data.FocusQuizEngine
import com.example.data.FocusQuizQuestion
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSubject
import com.example.data.FocusSubjectRepository
import com.example.data.LockAppLayout
import com.example.data.NotificationBlockerRepository
import com.example.data.QuizDifficulty
import com.example.service.DynamicIslandManager
import com.example.service.FocusCatEngine
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class ManualLockStage {
    LOCKED,
    QUIZ,
    UNLOCKING
}

/**
 * Redesigned Manual Focus Lock Screen ("Sanctuary Monolith").
 *
 * Flows seamlessly across three integrated stages inside the same overlay:
 * 1. LOCKED: Serene monolith with live elapsed focus ring / Precision Aperture Iris,
 *    concentric telemetry bento, optional Essential Access tray, and Unlock Session pill.
 * 2. QUIZ: 10-question procedural infinite challenge (zero repeats ever) with a
 *    theme-matched Adaptive Built-In Keypad.
 * 3. UNLOCKING: Smooth Precision Aperture Iris opening animation before releasing lock.
 */
@Composable
fun ManualLockScreen(
    dailyGoalPercent: Int,
    currentStreak: Int,
    allowedApps: List<AllowedApp>,
    appLayout: LockAppLayout,
    minimalPillButtonSizeDp: Int = FocusSettingsRepository.DEFAULT_PILL_BUTTON_SIZE_DP,
    showSessionTimer: Boolean = true,
    hapticKeypad: Boolean = true,
    autoClearWrongAnswer: Boolean = true,
    quizDifficulty: QuizDifficulty = QuizDifficulty.DEFAULT,
    sessionStartTimeMs: Long = System.currentTimeMillis(),
    iconCache: Map<String, ImageBitmap> = emptyMap(),
    activeSubject: FocusSubject = FocusSubjectRepository.GENERAL_SUBJECT,
    subjects: List<FocusSubject> = FocusSubjectRepository.DEFAULT_SUBJECTS,
    onSelectSubject: (FocusSubject) -> Unit = {},
    onLaunchApp: (AllowedApp) -> Unit = {},
    onMoreAppsClick: () -> Unit = {},
    onUnlock: () -> Unit = {},
    onUnlockWithDuration: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
    baseTodayFocusMs: Long = 0L,
    dailyGoalMinutes: Long = 0L,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val lockPalette = remember(palette) { LockPalette.fromFocusTheme(palette) }
    val blockerState by NotificationBlockerRepository.observe(context).collectAsState()
    val haptics = rememberFocusHaptics()

    var stage by remember { mutableStateOf(ManualLockStage.LOCKED) }
    var showSubjectSwitcher by remember { mutableStateOf(false) }
    val moreAppsMorphController = rememberMoreAppsMorphController()
    var quizQuestions by remember { mutableStateOf<List<FocusQuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var userInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var nowMs by remember(sessionStartTimeMs) { mutableLongStateOf(System.currentTimeMillis()) }
    var accumulatedPausedMs by remember(sessionStartTimeMs) { mutableLongStateOf(0L) }
    var pauseStartedAtMs by remember(sessionStartTimeMs) { mutableStateOf<Long?>(null) }
    var finalFocusedMs by remember(sessionStartTimeMs) { mutableStateOf<Long?>(null) }

    fun computeLiveGoalPercent(elapsedSessionMs: Long): Int {
        if (dailyGoalMinutes <= 0L) return dailyGoalPercent
        val goalMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
        return (((baseTodayFocusMs + elapsedSessionMs).toFloat() / goalMs.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 999)
    }

    LaunchedEffect(stage) {
        if (!BuildConfig.ENABLE_DYNAMIC_ISLAND) return@LaunchedEffect
        if (stage == ManualLockStage.UNLOCKING) {
            // Hide Focus Cat completely during the final Session Complete screen
            DynamicIslandManager.onFocusLockVisibilityChanged(
                context = context,
                active = false,
                inQuiz = false
            )
        } else {
            DynamicIslandManager.onUnlockQuizVisibilityChanged(
                context = context,
                inQuiz = stage == ManualLockStage.QUIZ
            )
        }
    }

    LaunchedEffect(sessionStartTimeMs, stage, animationsEnabled, baseTodayFocusMs, dailyGoalMinutes) {
        if (stage == ManualLockStage.LOCKED) {
            val curNow = System.currentTimeMillis()
            nowMs = curNow
            if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                val liveElapsed = (curNow - sessionStartTimeMs - accumulatedPausedMs).coerceAtLeast(0L)
                FocusCatEngine.onFocusProgressTick(liveElapsed, computeLiveGoalPercent(liveElapsed))
            }
            if (!animationsEnabled) return@LaunchedEffect
            while (true) {
                delay(1000L)
                val cur = System.currentTimeMillis()
                nowMs = cur
                if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                    val liveElapsed = (cur - sessionStartTimeMs - accumulatedPausedMs).coerceAtLeast(0L)
                    FocusCatEngine.onFocusProgressTick(liveElapsed, computeLiveGoalPercent(liveElapsed))
                }
            }
        }
    }

    val activeReferenceMs = pauseStartedAtMs ?: nowMs
    val elapsedMs = finalFocusedMs ?: (activeReferenceMs - sessionStartTimeMs - accumulatedPausedMs).coerceAtLeast(0L)
    val liveDailyGoalPercent = computeLiveGoalPercent(elapsedMs)
    val elapsedSec = elapsedMs / 1000L
    val hours = elapsedSec / 3600L
    val mins = (elapsedSec % 3600L) / 60L
    val secs = elapsedSec % 60L
    val formattedElapsed = if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    val liveClockText = remember(nowMs / 30_000L) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMs))
    }
    val liveDateText = remember(nowMs / 3_600_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.US).format(Date(nowMs)).uppercase(Locale.US)
    }
    val silencedCount = blockerState.displayedActiveBlockedCount

    val haloAccent by animateColorAsState(
        targetValue = if (stage == ManualLockStage.UNLOCKING) palette.success else palette.primary,
        animationSpec = tween(420),
        label = "manual_lock_halo_accent"
    )

    val quizScrollState = rememberScrollState()
    val scrollOffsetProvider = remember(quizScrollState) {
        {
            when (stage) {
                ManualLockStage.LOCKED -> 0f
                ManualLockStage.QUIZ -> quizScrollState.value.toFloat()
                ManualLockStage.UNLOCKING -> 0f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .onGloballyPositioned { coords ->
                moreAppsMorphController.rootOriginInRoot = coords.positionInRoot()
                moreAppsMorphController.rootSizePx = Offset(
                    coords.size.width.toFloat(),
                    coords.size.height.toFloat()
                )
            }
            .testTag("manual_lock_screen_root")
    ) {
        ThemeBackdropLayer(
            palette = palette,
            showBottomDecorations = !palette.isNothingDot,
            scrollOffsetProvider = scrollOffsetProvider
        )
        ThemeScenicBackdropOverlay(
            variant = ScenicPageVariant.LOCK,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        SanctuaryAmbientHalo(
            accent = haloAccent,
            alpha = if (stage == ManualLockStage.UNLOCKING) 0.16f else if (palette.isLiquidGlass) 0.085f else 0.11f
        )

        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                    fadeOut(tween(180))
            },
            label = "manual_lock_stage"
        ) { activeStage ->
            when (activeStage) {
                ManualLockStage.LOCKED -> {
                    ManualLockedOverview(
                        palette = palette,
                        lockPalette = lockPalette,
                        liveClockText = liveClockText,
                        liveDateText = liveDateText,
                        formattedElapsed = formattedElapsed,
                        elapsedSec = elapsedSec,
                        showSessionTimer = showSessionTimer,
                        dailyGoalPercent = liveDailyGoalPercent,
                        currentStreak = currentStreak,
                        silencedCount = silencedCount,
                        allowedApps = allowedApps,
                        appLayout = appLayout,
                        minimalPillButtonSizeDp = minimalPillButtonSizeDp,
                        iconCache = iconCache,
                        useDefaultAppIcons = useDefaultAppIcons,
                        activeSubject = activeSubject,
                        moreAppsMorphController = moreAppsMorphController,
                        onOpenSubjectSwitcher = {
                            if (hapticKeypad) haptics.tap()
                            showSubjectSwitcher = true
                        },
                        onLaunchApp = onLaunchApp,
                        onMoreAppsClick = onMoreAppsClick,
                        onStartUnlockQuiz = {
                            if (hapticKeypad) haptics.confirm()
                            showSubjectSwitcher = false
                            if (pauseStartedAtMs == null) {
                                pauseStartedAtMs = System.currentTimeMillis()
                            }
                            if (quizQuestions.isEmpty()) {
                                quizQuestions = FocusQuizEngine.generateQuizSet(
                                    context = context,
                                    count = FocusQuizEngine.QUESTIONS_PER_UNLOCK,
                                    difficulty = quizDifficulty
                                )
                                currentIndex = 0
                            }
                            userInput = ""
                            errorMessage = null
                            stage = ManualLockStage.QUIZ
                        }
                    )
                }

                ManualLockStage.QUIZ -> {
                    val activeQuestion = quizQuestions.getOrNull(currentIndex)
                    if (activeQuestion != null) {
                        ManualUnlockQuizStage(
                            palette = palette,
                            question = activeQuestion,
                            questionIndex = currentIndex,
                            totalQuestions = quizQuestions.size.coerceAtLeast(FocusQuizEngine.QUESTIONS_PER_UNLOCK),
                            userInput = userInput,
                            errorMessage = errorMessage,
                            hapticKeypad = hapticKeypad,
                            autoClearWrongAnswer = autoClearWrongAnswer,
                            scrollState = quizScrollState,
                            onBackToLock = {
                                if (hapticKeypad) haptics.tick()
                                val pausedAt = pauseStartedAtMs
                                if (pausedAt != null) {
                                    accumulatedPausedMs += (System.currentTimeMillis() - pausedAt).coerceAtLeast(0L)
                                    pauseStartedAtMs = null
                                }
                                nowMs = System.currentTimeMillis()
                                userInput = ""
                                errorMessage = null
                                stage = ManualLockStage.LOCKED
                            },
                            onInputChange = { next ->
                                userInput = next
                                if (errorMessage != null) errorMessage = null
                            },
                            onWrongAnswer = {
                                errorMessage = "Not quite — try again"
                                if (autoClearWrongAnswer) {
                                    userInput = ""
                                }
                            },
                            onCorrectAnswer = {
                                errorMessage = null
                                userInput = ""
                                if (currentIndex + 1 >= quizQuestions.size) {
                                    val freezeRef = pauseStartedAtMs ?: System.currentTimeMillis()
                                    finalFocusedMs = (freezeRef - sessionStartTimeMs - accumulatedPausedMs)
                                        .coerceAtLeast(0L)
                                    stage = ManualLockStage.UNLOCKING
                                } else {
                                    currentIndex += 1
                                }
                            }
                        )
                    }
                }

                ManualLockStage.UNLOCKING -> {
                    val frozenDuration = finalFocusedMs ?: elapsedMs
                    ManualUnlockApertureStage(
                        palette = palette,
                        formattedElapsed = formattedElapsed,
                        onAnimationFinished = {
                            if (onUnlockWithDuration != null) {
                                onUnlockWithDuration(frozenDuration)
                            } else {
                                onUnlock()
                            }
                        }
                    )
                }
            }
        }

        InLockSubjectSwitcherOverlay(
            visible = showSubjectSwitcher && stage == ManualLockStage.LOCKED,
            activeSubject = activeSubject,
            subjects = subjects,
            onSelectSubject = { sub ->
                if (hapticKeypad) haptics.confirm()
                onSelectSubject(sub)
                showSubjectSwitcher = false
            },
            onDismiss = { showSubjectSwitcher = false }
        )

        if (stage == ManualLockStage.LOCKED) {
            MoreAppsMorphOverlay(
                controller = moreAppsMorphController,
                palette = palette,
                lockPalette = lockPalette,
                iconCache = iconCache,
                useDefaultAppIcons = useDefaultAppIcons,
                onAppClick = onLaunchApp
            )
        }
    }
}

@Composable
private fun ManualLockedOverview(
    palette: FocusThemePalette,
    lockPalette: LockPalette,
    liveClockText: String,
    liveDateText: String,
    formattedElapsed: String,
    elapsedSec: Long,
    showSessionTimer: Boolean,
    dailyGoalPercent: Int,
    currentStreak: Int,
    silencedCount: Int,
    allowedApps: List<AllowedApp>,
    appLayout: LockAppLayout,
    minimalPillButtonSizeDp: Int,
    iconCache: Map<String, ImageBitmap>,
    useDefaultAppIcons: Boolean,
    activeSubject: FocusSubject,
    moreAppsMorphController: MoreAppsMorphController,
    onOpenSubjectSwitcher: () -> Unit,
    onLaunchApp: (AllowedApp) -> Unit,
    onMoreAppsClick: () -> Unit,
    onStartUnlockQuiz: () -> Unit
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val breathScale = if (animationsEnabled) {
        val breathTransition = rememberInfiniteTransition(label = "iris_breath")
        val anim by breathTransition.animateFloat(
            initialValue = 0.97f,
            targetValue = 1.03f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "iris_breath_scale"
        )
        anim
    } else {
        1f
    }
    // Gentle 60-second minute sweep on the theme ring for a calm sense of live progress
    val minuteProgress = remember(elapsedSec) {
        val secInMin = (elapsedSec % 60L).toFloat() / 60f
        (0.08f + secInMin * 0.92f).coerceIn(0.08f, 1f)
    }

    val context = LocalContext.current
    val settingsState by FocusSettingsRepository.observe(context).collectAsState()
    val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTopDp = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    // Always clear the camera cutout even if the overlay window suppresses statusBars insets.
    val cutoutClearanceDp = (cutoutTopDp - statusBarTopDp + 12.dp).coerceAtLeast(0.dp)
    val safeCutoutFloorDp = if (statusBarTopDp <= 0.dp && cutoutTopDp <= 0.dp) 40.dp else cutoutClearanceDp
    val islandClearanceDp = if (BuildConfig.ENABLE_DYNAMIC_ISLAND && settingsState.dynamicIslandEnabled) {
        val islandBottom = (settingsState.dynamicIslandTopOffsetDp + settingsState.dynamicIslandHeightDp + 10).dp
        maxOf(safeCutoutFloorDp, (islandBottom - statusBarTopDp).coerceAtLeast(10.dp))
    } else {
        safeCutoutFloorDp
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val availableHeightDp = maxHeight.value
        // Deterministic single-pass layout math for SPLIT_CHIPS (strictly 1..2 rows, max 4 blocks).
        // Zero onSizeChanged feedback loops and zero nested scrolling.
        val chipRowCount = when {
            allowedApps.isEmpty() -> 0
            allowedApps.size <= 2 -> 1
            else -> 2
        }
        val appsContentHeightDp = when (chipRowCount) {
            0 -> 0f
            1 -> 44f
            else -> 96f
        }
        val estimatedHeaderDp = 96f
        val estimatedAppsTrayDp = if (chipRowCount == 0) 0f else appsContentHeightDp + 14f + 10f + 28f
        val estimatedFooterDp = 84f
        val numGaps = if (chipRowCount > 0) 3 else 2

        val outerVPad = 14.dp
        val topPad = maxOf(outerVPad, islandClearanceDp)
        val usableHeightDp = (availableHeightDp - topPad.value - outerVPad.value).coerceAtLeast(320f)
        val naturalMonolithDp = if (showSessionTimer) 356f else 252f
        val remainingForMonolithDp = (usableHeightDp - estimatedHeaderDp - estimatedAppsTrayDp - estimatedFooterDp - numGaps * 12f)
            .coerceAtLeast(160f)
        val monolithScale = (remainingForMonolithDp / naturalMonolithDp).coerceIn(0.66f, 1f)
        val pressure = ((1f - monolithScale) / 0.34f).coerceIn(0f, 1f)

        val sectionGap = (16f - pressure * 6f).dp
        val headerGap = (6f - pressure * 3f).dp
        val clockFontSp = (11f - pressure * 1.0f).sp
        val titleFontSp = (26f - pressure * 4.5f).sp
        val subjectTopPad = (4f - pressure * 3f).dp
        val monolithPadV = (24f * monolithScale).coerceAtLeast(12f).dp
        val monolithPadH = (20f * monolithScale).coerceAtLeast(12f).dp
        val monolithGap = (18f * monolithScale).coerceAtLeast(8f).dp
        val orbitSize = (236f * monolithScale).coerceAtLeast(156f).dp
        val ringSize = (208f * monolithScale).coerceAtLeast(138f).dp
        val elapsedSp = if (elapsedSec >= 3600L) (29f * monolithScale).coerceAtLeast(20f).sp else (36f * monolithScale).coerceAtLeast(24f).sp
        val trayPadV = (14f - pressure * 4f).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 22.dp, end = 22.dp, top = topPad, bottom = outerVPad),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(sectionGap)
            ) {
                // 1. Borderless Editorial Ambient Header
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(headerGap),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .testTag("manual_lock_header")
                ) {
                    Text(
                        text = "$liveClockText · $liveDateText",
                        fontFamily = JetBrainsMono,
                        fontSize = clockFontSp,
                        letterSpacing = 0.8.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = "Focus Mode",
                        fontFamily = palette.displayFont,
                        fontSize = titleFontSp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )

                    ActiveSubjectSelectorPill(
                        subject = activeSubject,
                        compact = true,
                        onClick = onOpenSubjectSwitcher,
                        modifier = Modifier.padding(top = subjectTopPad)
                    )
                }

                // 2. Unified Sanctuary Monolith Card (scales cleanly with its contents!)
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = (32f * monolithScale).coerceAtLeast(22f).dp,
                    contentPaddingHorizontal = monolithPadH,
                    contentPaddingVertical = monolithPadV,
                    verticalSpacing = monolithGap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_lock_monolith_card")
                ) {
                    if (showSessionTimer) {
                        ThemedHeroOrbitFrame(
                            modifier = Modifier.size(orbitSize),
                            palette = palette
                        ) {
                            ThemedTimerRing(
                                progress = minuteProgress,
                                size = ringSize,
                                palette = palette
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy((4f * monolithScale).coerceAtLeast(2f).dp)
                                ) {
                                    FocusLockEmblem(
                                        size = (34f * monolithScale).coerceAtLeast(22f).dp,
                                        showAmbientGlow = false
                                    )
                                    Text(
                                        text = formattedElapsed,
                                        fontFamily = palette.numeralFont,
                                        fontSize = elapsedSp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.testTag("manual_lock_elapsed_text")
                                    )
                                    Text(
                                        text = "ELAPSED",
                                        fontFamily = JetBrainsMono,
                                        fontSize = (9.5f * monolithScale).coerceAtLeast(7f).sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 1.9.sp,
                                        color = palette.primary
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((10f * monolithScale).coerceAtLeast(5f).dp),
                            modifier = Modifier.padding(vertical = (12f * monolithScale).coerceAtLeast(4f).dp)
                        ) {
                            FocusLockEmblem(
                                size = (112f * monolithScale).coerceAtLeast(72f).dp,
                                showAmbientGlow = true,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = breathScale
                                    scaleY = breathScale
                                }
                            )
                            Text(
                                text = "STAY PRESENT",
                                fontFamily = JetBrainsMono,
                                fontSize = (10.5f * monolithScale).coerceAtLeast(8f).sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 2.2.sp,
                                color = palette.primary
                            )
                        }
                    }

                    ThemedDivider(palette = palette)

                    // Concentric 3-Tile Bento Telemetry Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_lock_telemetry_row"),
                        horizontalArrangement = Arrangement.spacedBy((10f * monolithScale).coerceAtLeast(6f).dp)
                    ) {
                        val goalAchieved = dailyGoalPercent >= 100
                        SanctuaryBentoTile(
                            icon = if (goalAchieved) Icons.Outlined.CheckCircle else Icons.Outlined.Flag,
                            iconTint = if (goalAchieved) palette.success else palette.primary,
                            value = "$dailyGoalPercent%",
                            valueColor = if (goalAchieved) palette.success else palette.textPrimary,
                            label = "GOAL",
                            scale = monolithScale,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        SanctuaryBentoTile(
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconTint = palette.warning,
                            value = "${currentStreak}d",
                            valueColor = palette.textPrimary,
                            label = "STREAK",
                            scale = monolithScale,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.NotificationsOff,
                                iconTint = if (silencedCount > 0) palette.primary else palette.textSecondary,
                                value = "$silencedCount",
                                valueColor = palette.textPrimary,
                                label = "SILENCED",
                                scale = monolithScale,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 3. Matching Companion Essential Apps Tray (strictly 1..2 rows, max 4 blocks)
                if (allowedApps.isNotEmpty()) {
                    SanctuaryMonolithCard(
                        palette = palette,
                        cornerRadius = 26.dp,
                        contentPaddingHorizontal = 16.dp,
                        contentPaddingVertical = trayPadV,
                        verticalSpacing = (10f - pressure * 2f).dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("manual_lock_apps_tray")
                    ) {
                        Text(
                            text = "ESSENTIAL ACCESS",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.8.sp,
                            color = palette.textSecondary.copy(alpha = 0.72f)
                        )
                        LockAllowedAppsSection(
                            apps = allowedApps,
                            layout = LockAppLayout.SPLIT_CHIPS,
                            palette = lockPalette,
                            onAppClick = onLaunchApp,
                            morphController = moreAppsMorphController,
                            onMoreClick = onMoreAppsClick,
                            isPreview = false,
                            pillButtonSizeDp = minimalPillButtonSizeDp.coerceIn(
                                FocusSettingsRepository.MIN_PILL_BUTTON_SIZE_DP,
                                FocusSettingsRepository.MAX_PILL_BUTTON_SIZE_DP
                            ),
                            iconCache = iconCache,
                            readFromCacheOnly = false,
                            useDefaultAppIcons = useDefaultAppIcons
                        )
                    }
                }

                // 4. Tactile Unlock Session Pill Button
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((8f - pressure * 2f).dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = (4f - pressure * 2f).dp)
                ) {
                    val unlockInteraction = remember { MutableInteractionSource() }
                    val unlockScale = rememberSpringPressScale(unlockInteraction)
                    Button(
                        onClick = onStartUnlockQuiz,
                        interactionSource = unlockInteraction,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(
                            0.9.dp,
                            if (palette.isNothingDot) palette.primarySecondary.copy(alpha = 0.32f) else Color.White.copy(alpha = 0.24f)
                        ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 0.dp,
                            pressedElevation = 0.dp
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((56f - pressure * 6f).dp)
                            .graphicsLayer {
                                scaleX = unlockScale
                                scaleY = unlockScale
                            }
                            .testTag("manual_lock_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Unlock Session",
                            fontFamily = palette.bodyFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp
                        )
                    }

                    Text(
                        text = "COMPLETE 10 QUICK CHALLENGES TO UNLOCK",
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.4.sp,
                        color = palette.textSecondary.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
internal fun ManualUnlockQuizStage(
    palette: FocusThemePalette,
    question: FocusQuizQuestion,
    questionIndex: Int,
    totalQuestions: Int,
    userInput: String,
    errorMessage: String?,
    hapticKeypad: Boolean,
    autoClearWrongAnswer: Boolean,
    onBackToLock: () -> Unit,
    onInputChange: (String) -> Unit,
    onWrongAnswer: () -> Unit,
    onCorrectAnswer: () -> Unit,
    warningBannerText: String? = null,
    scrollState: ScrollState = rememberScrollState()
) {
    val context = LocalContext.current
    val settingsState by FocusSettingsRepository.observe(context).collectAsState()
    val hasQuizJudgeCat = BuildConfig.ENABLE_DYNAMIC_ISLAND &&
        settingsState.dynamicIslandEnabled &&
        settingsState.dynamicIslandCatEnabled
    val haptics = rememberFocusHaptics()
    val scope = rememberCoroutineScope()
    val shakeOffset = remember { Animatable(0f) }
    var isCelebratingFinalAnswer by remember(questionIndex) { mutableStateOf(false) }
    var showPassFeedback by remember(questionIndex) { mutableStateOf(false) }

    fun triggerWrongFeedback() {
        if (isCelebratingFinalAnswer) return
        if (hapticKeypad) haptics.reject()
        if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
            FocusCatEngine.onQuizAnswerWrong()
        }
        onWrongAnswer()
        scope.launch {
            shakeOffset.snapTo(0f)
            val offsets = listOf(-14f, 14f, -10f, 10f, -5f, 0f)
            for (target in offsets) {
                shakeOffset.animateTo(target, animationSpec = tween(42))
            }
        }
    }

    fun submitAnswer() {
        if (userInput.isBlank() || isCelebratingFinalAnswer) return
        if (FocusQuizEngine.checkAnswer(question, userInput)) {
            showPassFeedback = true
            if (hapticKeypad) haptics.confirm()
            if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                FocusCatEngine.onQuizAnswerCorrect(context)
            }
            if (questionIndex + 1 >= totalQuestions && hasQuizJudgeCat) {
                // Let the cat's final joyful celebration animation play completely before Session Complete!
                isCelebratingFinalAnswer = true
                scope.launch {
                    delay(1_450L)
                    onCorrectAnswer()
                }
            } else {
                onCorrectAnswer()
            }
        } else {
            triggerWrongFeedback()
        }
    }

    // When the centered compact Quiz Cat island is active, the top-left & top-right corners
    // beside the cat are 100% open & tappable! Pin `← Lock` and `1 / 10` cleanly at the very top
    // flanking the cat, then place the progress track & question card neatly right underneath the cat.
    val catClearanceDp = if (hasQuizJudgeCat) {
        val catBottomFromTop = (settingsState.dynamicIslandTopOffsetDp + settingsState.dynamicIslandHeightDp + 4)
            .coerceIn(32, 84) + 140
        (catBottomFromTop - 72 + 12).coerceIn(124, 168).dp
    } else {
        8.dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
            .testTag("manual_unlock_quiz_stage"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Header pinned right at the top of the screen (flanking the centered Quiz Cat island!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val pillShape = RoundedCornerShape(50)

            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .focusGlassPanel(shape = pillShape, palette = palette, elevated = true, showOrnaments = false)
                    .clickable(onClick = onBackToLock)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("quiz_back_to_lock_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Return to lock screen",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Lock",
                    fontFamily = palette.bodyFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .focusGlassPanel(
                        shape = pillShape,
                        palette = palette,
                        elevated = true,
                        highlightAccent = if (palette.isLiquidGlass) null else palette.primary,
                        showOrnaments = false
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${questionIndex + 1}/$totalQuestions",
                    fontFamily = JetBrainsMono,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = palette.textPrimary,
                    modifier = Modifier.testTag("quiz_progress_counter")
                )
            }
        }

        // Scrollable Question Region sitting cleanly beneath the compact Quiz Cat
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(catClearanceDp))

            if (!warningBannerText.isNullOrBlank()) {
                val warnShape = RoundedCornerShape(50)
                Box(
                    modifier = Modifier
                        .clip(warnShape)
                        .background(palette.warning.copy(alpha = 0.16f), warnShape)
                        .border(0.85.dp, palette.warning.copy(alpha = 0.42f), warnShape)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("quiz_warning_banner")
                ) {
                    Text(
                        text = warningBannerText,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.warning,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Elevated Question Monolith Card
            AnimatedContent(
                targetState = question,
                transitionSpec = {
                    (fadeIn(tween(210)) + slideInHorizontally(tween(210)) { it / 6 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 6 })
                },
                label = "quiz_question_card"
            ) { q ->
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = 28.dp,
                    contentPaddingHorizontal = 20.dp,
                    contentPaddingVertical = 20.dp,
                    verticalSpacing = 12.dp,
                    accentRim = if (errorMessage != null) palette.error else palette.borderHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_question_card")
                ) {
                    // Category eyebrow pill with layered SVG micro-badge
                    val badgeRes = remember(q.category) {
                        when {
                            q.category.contains("Unscramble", ignoreCase = true) -> R.drawable.ic_quiz_badge_unscramble
                            q.category.contains("Math", ignoreCase = true) ||
                                q.category.contains("Number", ignoreCase = true) ||
                                q.category.contains("Quick X", ignoreCase = true) -> R.drawable.ic_quiz_badge_math
                            q.category.contains("Odd", ignoreCase = true) -> R.drawable.ic_quiz_badge_odd
                            else -> R.drawable.ic_quiz_badge_logic
                        }
                    }
                    val catShape = RoundedCornerShape(50)
                    Row(
                        modifier = Modifier
                            .clip(catShape)
                            .background(palette.primary.copy(alpha = 0.16f), catShape)
                            .border(0.85.dp, palette.primary.copy(alpha = 0.42f), catShape)
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = badgeRes),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = q.category.uppercase(Locale.US),
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.6.sp,
                            color = palette.primary
                        )
                    }

                    Text(
                        text = q.hint,
                        fontFamily = palette.bodyFont,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textSecondary.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("quiz_question_hint")
                    )

                    Text(
                        text = q.prompt,
                        fontFamily = JetBrainsMono,
                        fontSize = if (q.prompt.length > 22) 20.sp else 26.sp,
                        lineHeight = 32.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (q.prompt.length <= 14) 2.2.sp else 0.4.sp,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .testTag("quiz_question_prompt")
                    )

                    ThemedDivider(palette = palette)

                    // Crisp High-Contrast Answer Input Box (with spring shake on wrong answer)
                    val answerShape = RoundedCornerShape(18.dp)
                    val answerBorder = when {
                        errorMessage != null -> palette.error.copy(alpha = 0.92f)
                        userInput.isNotEmpty() -> palette.primary.copy(alpha = 0.88f)
                        palette.isLiquidGlass -> Color.White.copy(alpha = 0.22f)
                        else -> palette.borderHighlight
                    }
                    val answerBg = if (palette.isLiquidGlass) {
                        Color(0xC204060A)
                    } else {
                        palette.surface
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .clip(answerShape)
                            .background(answerBg, answerShape)
                            .border(width = 1.35.dp, color = answerBorder, shape = answerShape)
                            .padding(horizontal = 16.dp)
                            .testTag("quiz_answer_display"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (userInput.isEmpty()) {
                            Text(
                                text = "TAP ANSWER BELOW",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.8.sp,
                                color = palette.textSecondary.copy(alpha = 0.72f)
                            )
                        } else {
                            Text(
                                text = userInput,
                                fontFamily = JetBrainsMono,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 3.2.sp,
                                color = if (errorMessage != null) palette.error else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (showPassFeedback) {
                            androidx.compose.foundation.Image(
                                painter = painterResource(id = R.drawable.ic_quiz_feedback_pass),
                                contentDescription = "Correct",
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (errorMessage != null) {
                            androidx.compose.foundation.Image(
                                painter = painterResource(id = R.drawable.ic_quiz_feedback_fail),
                                contentDescription = "Incorrect",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = when {
                                showPassFeedback -> "Verified · Advancing"
                                errorMessage != null -> errorMessage
                                autoClearWrongAnswer -> "Answer accurately to advance"
                                else -> "Tap Submit to verify"
                            },
                            fontFamily = palette.bodyFont,
                            fontSize = 12.sp,
                            fontWeight = if (errorMessage != null || showPassFeedback) FontWeight.SemiBold else FontWeight.Medium,
                            color = when {
                                showPassFeedback -> palette.success
                                errorMessage != null -> palette.error
                                else -> palette.textSecondary.copy(alpha = 0.80f)
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("quiz_feedback_text")
                        )
                    }
                }
            }
        }

        // Docked Adaptive Built-In Keypad
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(top = 10.dp)
        ) {
            QuizAdaptiveKeypad(
                inputMode = question.inputMode,
                canSubmit = userInput.isNotBlank(),
                hapticEnabled = hapticKeypad,
                palette = palette,
                onChar = { ch ->
                    if (userInput.length < 14) {
                        onInputChange(userInput + ch)
                    }
                },
                onBackspace = {
                    if (userInput.isNotEmpty()) {
                        onInputChange(userInput.dropLast(1))
                    }
                },
                onClear = {
                    if (userInput.isNotEmpty()) {
                        onInputChange("")
                    }
                },
                onSubmit = { submitAnswer() }
            )
        }
    }
}

@Composable
private fun ManualUnlockApertureStage(
    palette: FocusThemePalette,
    formattedElapsed: String,
    onAnimationFinished: () -> Unit
) {
    val haptics = rememberFocusHaptics()
    var triggered by remember { mutableStateOf(false) }
    var secondsRemaining by remember { mutableIntStateOf(5) }
    val countdownProgress = remember { Animatable(1f) }

    val openProgress by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "unlock_emblem_open_progress"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (triggered) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMediumLow),
        label = "unlock_card_scale"
    )
    val textAlpha by animateFloatAsState(
        targetValue = if (triggered) 1f else 0f,
        animationSpec = tween(durationMillis = 480, delayMillis = 160),
        label = "unlock_text_alpha"
    )

    LaunchedEffect(Unit) {
        haptics.confirm()
        delay(80L)
        triggered = true
        launch {
            countdownProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 4920, easing = androidx.compose.animation.core.LinearEasing)
            )
        }
        for (sec in 5 downTo 1) {
            secondsRemaining = sec
            delay(if (sec == 5) 920L else 1000L)
        }
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("manual_unlock_animation_stage"),
        contentAlignment = Alignment.Center
    ) {
        SanctuaryMonolithCard(
            palette = palette,
            cornerRadius = 34.dp,
            contentPaddingHorizontal = 26.dp,
            contentPaddingVertical = 34.dp,
            verticalSpacing = 18.dp,
            accentRim = palette.success,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .graphicsLayer {
                    scaleX = cardScale
                    scaleY = cardScale
                }
        ) {
            FocusLockEmblem(
                size = 128.dp,
                showAmbientGlow = true,
                openProgress = openProgress,
                accentOverride = palette.success
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.graphicsLayer { alpha = textAlpha }
            ) {
                Text(
                    text = "SESSION UNLOCKED",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.2.sp,
                    color = palette.success
                )
                Text(
                    text = "You're All Set",
                    fontFamily = palette.displayFont,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = "Focused for $formattedElapsed",
                    fontFamily = JetBrainsMono,
                    fontSize = 12.5.sp,
                    color = palette.textSecondary
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = textAlpha }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.borderHighlight.copy(alpha = 0.35f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(countdownProgress.value.coerceIn(0f, 1f))
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.success)
                    )
                }
                Text(
                    text = "Closing in ${secondsRemaining}s",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = palette.textSecondary.copy(alpha = 0.72f),
                    modifier = Modifier.testTag("manual_unlock_countdown_text")
                )
            }
        }
    }
}
