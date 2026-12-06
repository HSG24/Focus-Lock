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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    onUnlock: () -> Unit = {},
    onUnlockWithDuration: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val lockPalette = remember(palette) { LockPalette.fromFocusTheme(palette) }
    val blockerState by NotificationBlockerRepository.observe(context).collectAsState()
    val haptics = rememberFocusHaptics()

    var stage by remember { mutableStateOf(ManualLockStage.LOCKED) }
    var showSubjectSwitcher by remember { mutableStateOf(false) }
    var quizQuestions by remember { mutableStateOf<List<FocusQuizQuestion>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var userInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var nowMs by remember(sessionStartTimeMs) { mutableLongStateOf(System.currentTimeMillis()) }
    var accumulatedPausedMs by remember(sessionStartTimeMs) { mutableLongStateOf(0L) }
    var pauseStartedAtMs by remember(sessionStartTimeMs) { mutableStateOf<Long?>(null) }
    var finalFocusedMs by remember(sessionStartTimeMs) { mutableStateOf<Long?>(null) }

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

    LaunchedEffect(sessionStartTimeMs, stage) {
        if (stage == ManualLockStage.LOCKED) {
            while (true) {
                val cur = System.currentTimeMillis()
                nowMs = cur
                if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                    val liveElapsed = (cur - sessionStartTimeMs - accumulatedPausedMs).coerceAtLeast(0L)
                    FocusCatEngine.onFocusProgressTick(liveElapsed, dailyGoalPercent)
                }
                delay(1000L)
            }
        }
    }

    val activeReferenceMs = pauseStartedAtMs ?: nowMs
    val elapsedMs = finalFocusedMs ?: (activeReferenceMs - sessionStartTimeMs - accumulatedPausedMs).coerceAtLeast(0L)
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

    val lockedScrollState = rememberScrollState()
    val quizScrollState = rememberScrollState()
    LaunchedEffect(lockedScrollState.value) {
        if (BuildConfig.ENABLE_DYNAMIC_ISLAND && lockedScrollState.value > 0) {
            FocusCatEngine.onSuddenScreenActivity()
        }
    }
    val scrollOffsetProvider = remember(lockedScrollState, quizScrollState) {
        {
            when (stage) {
                ManualLockStage.LOCKED -> lockedScrollState.value.toFloat()
                ManualLockStage.QUIZ -> quizScrollState.value.toFloat()
                ManualLockStage.UNLOCKING -> 0f
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("manual_lock_screen_root")
    ) {
        ThemeBackdropLayer(
            palette = palette,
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
                        dailyGoalPercent = dailyGoalPercent,
                        currentStreak = currentStreak,
                        silencedCount = silencedCount,
                        allowedApps = allowedApps,
                        appLayout = appLayout,
                        minimalPillButtonSizeDp = minimalPillButtonSizeDp,
                        iconCache = iconCache,
                        activeSubject = activeSubject,
                        onOpenSubjectSwitcher = {
                            if (hapticKeypad) haptics.tap()
                            showSubjectSwitcher = true
                        },
                        scrollState = lockedScrollState,
                        onLaunchApp = onLaunchApp,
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
    activeSubject: FocusSubject,
    onOpenSubjectSwitcher: () -> Unit,
    scrollState: androidx.compose.foundation.ScrollState,
    onLaunchApp: (AllowedApp) -> Unit,
    onStartUnlockQuiz: () -> Unit
) {
    val breathTransition = rememberInfiniteTransition(label = "iris_breath")
    val breathScale by breathTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "iris_breath_scale"
    )
    // Gentle 60-second minute sweep on the theme ring for a calm sense of live progress
    val minuteProgress = remember(elapsedSec) {
        val secInMin = (elapsedSec % 60L).toFloat() / 60f
        (0.08f + secInMin * 0.92f).coerceIn(0.08f, 1f)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Borderless Editorial Ambient Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .testTag("manual_lock_header")
            ) {
                Text(
                    text = "$liveClockText · $liveDateText",
                    fontFamily = JetBrainsMono,
                    fontSize = 11.sp,
                    letterSpacing = 0.8.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Focus Mode",
                    fontFamily = palette.displayFont,
                    fontSize = 26.sp,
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
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 2. Unified Sanctuary Monolith Card
            SanctuaryMonolithCard(
                palette = palette,
                cornerRadius = 32.dp,
                contentPaddingHorizontal = 20.dp,
                contentPaddingVertical = 24.dp,
                verticalSpacing = 18.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_lock_monolith_card")
            ) {
                if (showSessionTimer) {
                    ThemedHeroOrbitFrame(
                        modifier = Modifier.size(236.dp),
                        palette = palette
                    ) {
                        ThemedTimerRing(
                            progress = minuteProgress,
                            size = 208.dp,
                            palette = palette
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FocusLockEmblem(
                                    size = 34.dp,
                                    showAmbientGlow = false
                                )
                                Text(
                                    text = formattedElapsed,
                                    fontFamily = palette.numeralFont,
                                    fontSize = if (elapsedSec >= 3600L) 29.sp else 36.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.5).sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.testTag("manual_lock_elapsed_text")
                                )
                                Text(
                                    text = "ELAPSED",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 9.5.sp,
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
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(vertical = 12.dp)
                    ) {
                        FocusLockEmblem(
                            size = 112.dp,
                            showAmbientGlow = true,
                            modifier = Modifier.graphicsLayer {
                                scaleX = breathScale
                                scaleY = breathScale
                            }
                        )
                        Text(
                            text = "STAY PRESENT",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.5.sp,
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val goalAchieved = dailyGoalPercent >= 100
                    SanctuaryBentoTile(
                        icon = if (goalAchieved) Icons.Outlined.CheckCircle else Icons.Outlined.Flag,
                        iconTint = if (goalAchieved) palette.success else palette.primary,
                        value = "$dailyGoalPercent%",
                        valueColor = if (goalAchieved) palette.success else palette.textPrimary,
                        label = "GOAL",
                        scale = 1f,
                        palette = palette,
                        modifier = Modifier.weight(1f)
                    )
                    SanctuaryBentoTile(
                        icon = Icons.Outlined.LocalFireDepartment,
                        iconTint = palette.warning,
                        value = "${currentStreak}d",
                        valueColor = palette.textPrimary,
                        label = "STREAK",
                        scale = 1f,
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
                            scale = 1f,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 3. Matching Companion Essential Apps Tray
            if (allowedApps.isNotEmpty()) {
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = 26.dp,
                    contentPaddingHorizontal = 16.dp,
                    contentPaddingVertical = 14.dp,
                    verticalSpacing = 10.dp,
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
                        layout = appLayout,
                        palette = lockPalette,
                        onAppClick = onLaunchApp,
                        isPreview = false,
                        pillButtonSizeDp = minimalPillButtonSizeDp.coerceIn(
                            FocusSettingsRepository.MIN_PILL_BUTTON_SIZE_DP,
                            FocusSettingsRepository.MAX_PILL_BUTTON_SIZE_DP
                        ),
                        iconCache = iconCache,
                        readFromCacheOnly = false
                    )
                }
            }

            // 4. Tactile Unlock Session Pill Button
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                val unlockInteraction = remember { MutableInteractionSource() }
                val unlockScale = rememberSpringPressScale(unlockInteraction)
                Button(
                    onClick = onStartUnlockQuiz,
                    interactionSource = unlockInteraction,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.24f)),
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
                        .height(56.dp)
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

    // When the centered compact Quiz Cat island is active, clear the entire cat capsule
    // cleanly so there is zero overlap between the cat dock and the progress rail / card rim.
    val catClearanceDp = if (hasQuizJudgeCat) {
        (settingsState.dynamicIslandTopOffsetDp + settingsState.dynamicIslandHeightDp + 84)
            .coerceIn(112, 148).dp
    } else {
        10.dp
    }

    val headerPillRadius = when {
        palette.isNothingDot -> 14.dp
        palette.isSolarAmber -> 12.dp
        else -> 50.dp
    }
    val headerPillBg = if (palette.isLiquidGlass) {
        palette.surface.copy(alpha = 0.78f)
    } else {
        palette.surfaceElevated
    }
    val pulseTransition = rememberInfiniteTransition(label = "quiz_caret_pulse")
    val caretAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quiz_caret_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .testTag("manual_unlock_quiz_stage"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Symmetrical Top Header flanking the centered Quiz Cat island (or showing step bar when off)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val pillShape = RoundedCornerShape(headerPillRadius)
            val pillBorder = palette.border

            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(pillShape)
                    .background(headerPillBg, pillShape)
                    .border(width = 0.9.dp, color = pillBorder, shape = pillShape)
                    .clickable(onClick = onBackToLock)
                    .padding(horizontal = 13.dp, vertical = 8.dp)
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

            if (!hasQuizJudgeCat) {
                Text(
                    text = "UNLOCK CHALLENGE",
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.6.sp,
                    color = palette.textSecondary.copy(alpha = 0.72f),
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(pillShape)
                    .background(headerPillBg, pillShape)
                    .border(width = 0.9.dp, color = palette.primary.copy(alpha = 0.45f), shape = pillShape)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (isCelebratingFinalAnswer) palette.success else palette.primary)
                )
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

        // Scrollable Question Region sitting symmetrically beneath Quiz Cat + segmented step bar
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Spacer(modifier = Modifier.height(catClearanceDp))

            // Symmetrical 10-step Segmented Progress Rail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (stepIdx in 0 until totalQuestions) {
                    val isDone = stepIdx < questionIndex || isCelebratingFinalAnswer
                    val isCurrent = stepIdx == questionIndex && !isCelebratingFinalAnswer
                    val barColor by animateColorAsState(
                        targetValue = when {
                            isDone -> palette.primary
                            isCurrent -> palette.primary.copy(alpha = 0.90f)
                            else -> palette.textSecondary.copy(alpha = 0.16f)
                        },
                        animationSpec = tween(220),
                        label = "quiz_step_$stepIdx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCurrent) 5.dp else 3.5.dp)
                            .clip(CircleShape)
                            .background(barColor)
                    )
                }
            }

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

            // Elevated Symmetrical Question Monolith Card
            AnimatedContent(
                targetState = question,
                transitionSpec = {
                    (fadeIn(tween(210)) + slideInHorizontally(tween(210)) { it / 6 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { -it / 6 })
                },
                label = "quiz_question_card"
            ) { q ->
                val cardCorner = when {
                    palette.isNothingDot -> 24.dp
                    palette.isSolarAmber -> 22.dp
                    else -> 28.dp
                }
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = cardCorner,
                    contentPaddingHorizontal = 18.dp,
                    contentPaddingVertical = 18.dp,
                    verticalSpacing = 12.dp,
                    accentRim = when {
                        isCelebratingFinalAnswer -> palette.success.copy(alpha = 0.8f)
                        errorMessage != null -> palette.error.copy(alpha = 0.85f)
                        else -> palette.borderHighlight
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_question_card")
                ) {
                    // Balanced Category Eyebrow Pill
                    val catShape = RoundedCornerShape(if (palette.isLiquidGlass) 50.dp else 10.dp)
                    Row(
                        modifier = Modifier
                            .clip(catShape)
                            .background(palette.primary.copy(alpha = 0.14f), catShape)
                            .border(0.85.dp, palette.primary.copy(alpha = 0.36f), catShape)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(palette.primary)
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

                    val bulletTokens = remember(q.prompt) {
                        if (q.prompt.contains("•")) {
                            q.prompt.split("•").map { it.trim() }.filter { it.isNotEmpty() }
                        } else {
                            emptyList()
                        }
                    }

                    if (bulletTokens.size >= 2) {
                        // Symmetrical 2-column token grid — eliminates ragged trailing bullets!
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .semantics { contentDescription = q.prompt }
                                .testTag("quiz_question_prompt"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val tokenRows = bulletTokens.chunked(2)
                            tokenRows.forEach { rowTokens ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowTokens.forEach { token ->
                                        val tileRadius = if (palette.isLiquidGlass) 14.dp else 11.dp
                                        val tileShape = RoundedCornerShape(tileRadius)
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 46.dp)
                                                .clip(tileShape)
                                                .background(
                                                    palette.surfaceElevated.copy(alpha = if (palette.isLiquidGlass) 0.72f else 0.94f),
                                                    tileShape
                                                )
                                                .border(0.85.dp, palette.border, tileShape)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = token,
                                                fontFamily = JetBrainsMono,
                                                fontSize = if (token.length > 9) 13.5.sp else 15.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp,
                                                color = palette.textPrimary,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (rowTokens.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = q.prompt,
                                fontFamily = JetBrainsMono,
                                fontSize = if (q.prompt.length > 22) 20.sp else 27.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (q.prompt.length <= 14) 2.2.sp else 0.4.sp,
                                color = palette.textPrimary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_question_prompt")
                            )
                        }
                    }

                    ThemedDivider(palette = palette)

                    // Crisp High-Contrast Answer Input Box with spring shake & inline clear
                    val answerCorner = when {
                        palette.isNothingDot -> 14.dp
                        palette.isSolarAmber -> 12.dp
                        else -> 18.dp
                    }
                    val answerShape = RoundedCornerShape(answerCorner)
                    val targetAnswerBorder = when {
                        isCelebratingFinalAnswer -> palette.success.copy(alpha = 0.95f)
                        errorMessage != null -> palette.error.copy(alpha = 0.92f)
                        userInput.isNotEmpty() -> palette.primary.copy(alpha = 0.88f)
                        else -> palette.border.copy(alpha = 0.95f)
                    }
                    val answerBorder by animateColorAsState(
                        targetValue = targetAnswerBorder,
                        animationSpec = tween(180),
                        label = "quiz_answer_border"
                    )
                    val answerBg = if (palette.isLiquidGlass) {
                        palette.surface.copy(alpha = 0.76f)
                    } else {
                        palette.surfaceElevated
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                            .clip(answerShape)
                            .background(answerBg, answerShape)
                            .border(width = 1.35.dp, color = answerBorder, shape = answerShape)
                            .padding(horizontal = 14.dp)
                            .testTag("quiz_answer_display"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (userInput.isEmpty()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TAP ANSWER BELOW",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 1.8.sp,
                                    color = palette.textSecondary.copy(alpha = 0.68f)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(16.dp)
                                        .background(palette.primary.copy(alpha = caretAlpha))
                                )
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 28.dp)
                            ) {
                                Text(
                                    text = userInput,
                                    fontFamily = JetBrainsMono,
                                    fontSize = if (userInput.length > 10) 19.sp else 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 3.0.sp,
                                    color = if (errorMessage != null) palette.error else palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(start = 4.dp)
                                        .width(2.dp)
                                        .height(20.dp)
                                        .background(palette.primary.copy(alpha = caretAlpha))
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(palette.textSecondary.copy(alpha = 0.14f))
                                    .clickable {
                                        if (hapticKeypad) haptics.tap()
                                        onInputChange("")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Clear answer",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = errorMessage ?: if (autoClearWrongAnswer) {
                            "Answer accurately to advance"
                        } else {
                            "Tap Submit to verify"
                        },
                        fontFamily = palette.bodyFont,
                        fontSize = 12.sp,
                        fontWeight = if (errorMessage != null) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (errorMessage != null) palette.error else palette.textSecondary.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("quiz_feedback_text")
                    )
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
