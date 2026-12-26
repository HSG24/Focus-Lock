package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AllowedApp
import com.example.data.FocusQuizEngine
import com.example.data.FocusQuizQuestion
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSubject
import com.example.data.FocusSubjectRepository
import com.example.data.FocusXpRepository
import com.example.data.LockAppLayout
import com.example.data.NotificationBlockerRepository
import com.example.data.QuizDifficulty
import com.example.data.ScheduledLockLayoutConfig
import com.example.service.DynamicIslandManager
import com.example.service.FocusCatEngine
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalAnimationsEnabled
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Redesigned Scheduled Focus Lock Screen.
 *
 * Built around a unified "Sanctuary Monolith" architectural layout:
 * - Borderless editorial ambient header (live status + clock/date + schedule title)
 * - Single cohesive Monolith card housing the theme-adaptive hero ring, integrated
 *   session window progress rail, and concentric 3-column bento telemetry strip
 * - Optional matching Essential Apps companion tray and quiet auto-unlock footer
 *
 * Every container shares concentric corner geometry, top-lit hairline rim lighting,
 * and strictly inherits the active [AppVisualTheme] typography, surfaces, and ring style.
 */
@Composable
fun ScheduledLockScreen(
    @Suppress("UNUSED_PARAMETER") scheduleName: String,
    @Suppress("UNUSED_PARAMETER") timeRangeLabel: String,
    startTimeMs: Long,
    endTimeMs: Long,
    @Suppress("UNUSED_PARAMETER") layoutConfig: ScheduledLockLayoutConfig,
    dailyGoalPercent: Int,
    currentStreak: Int,
    allowedApps: List<AllowedApp>,
    appLayout: LockAppLayout,
    pillButtonSizeDp: Int = FocusSettingsRepository.DEFAULT_PILL_BUTTON_SIZE_DP,
    iconCache: Map<String, ImageBitmap> = emptyMap(),
    isPreview: Boolean = false,
    quizDifficulty: QuizDifficulty = QuizDifficulty.DEFAULT,
    hapticKeypad: Boolean = true,
    autoClearWrongAnswer: Boolean = true,
    activeSubject: FocusSubject = FocusSubjectRepository.GENERAL_SUBJECT,
    subjects: List<FocusSubject> = FocusSubjectRepository.DEFAULT_SUBJECTS,
    onSelectSubject: (FocusSubject) -> Unit = {},
    onLaunchApp: ((AllowedApp) -> Unit)? = null,
    onMoreAppsClick: () -> Unit = {},
    onTimerFinished: (() -> Unit)? = null,
    onEmergencyUnlock: ((elapsedMs: Long) -> Unit)? = null,
    modifier: Modifier = Modifier,
    baseTodayFocusMs: Long = 0L,
    dailyGoalMinutes: Long = 0L,
    useDefaultAppIcons: Boolean = FocusSettingsRepository.observe(LocalContext.current).collectAsState().value.useDefaultAppIcons
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val animationsEnabled = LocalAnimationsEnabled.current
    val haptics = rememberFocusHaptics()
    val lockPalette = remember(palette) { LockPalette.fromFocusTheme(palette) }
    val blockerState by NotificationBlockerRepository.observe(context).collectAsState()

    var showEmergencyQuiz by remember(startTimeMs, endTimeMs) { mutableStateOf(false) }
    var showSubjectSwitcher by remember(startTimeMs, endTimeMs) { mutableStateOf(false) }
    val moreAppsMorphController = rememberMoreAppsMorphController()
    var quizQuestions by remember(startTimeMs, endTimeMs) { mutableStateOf<List<FocusQuizQuestion>>(emptyList()) }
    var currentQuestionIndex by remember(startTimeMs, endTimeMs) { mutableIntStateOf(0) }
    var userInput by remember(startTimeMs, endTimeMs) { mutableStateOf("") }
    var errorMessage by remember(startTimeMs, endTimeMs) { mutableStateOf<String?>(null) }
    var quizFreezeMs by remember(startTimeMs, endTimeMs) { mutableStateOf<Long?>(null) }

    var nowMs by remember(startTimeMs, endTimeMs, isPreview) {
        mutableLongStateOf(
            if (isPreview) startTimeMs + ((endTimeMs - startTimeMs) * 0.34f).toLong()
            else System.currentTimeMillis()
        )
    }

    fun computeLiveGoalPercent(elapsedSessionMs: Long): Int {
        if (dailyGoalMinutes <= 0L || isPreview) return dailyGoalPercent
        val goalMs = dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
        return (((baseTodayFocusMs + elapsedSessionMs).toFloat() / goalMs.toFloat()) * 100f)
            .toInt()
            .coerceIn(0, 999)
    }

    LaunchedEffect(showEmergencyQuiz, isPreview) {
        if (BuildConfig.ENABLE_DYNAMIC_ISLAND && !isPreview) {
            DynamicIslandManager.onUnlockQuizVisibilityChanged(
                context = context,
                inQuiz = showEmergencyQuiz
            )
        }
    }

    LaunchedEffect(endTimeMs, isPreview, animationsEnabled, baseTodayFocusMs, dailyGoalMinutes) {
        if (!isPreview) {
            val curNow = System.currentTimeMillis()
            nowMs = curNow
            if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                val liveElapsed = (curNow - startTimeMs).coerceAtLeast(0L)
                FocusCatEngine.onFocusProgressTick(liveElapsed, computeLiveGoalPercent(liveElapsed))
            }
            if (endTimeMs > 0L && curNow >= endTimeMs) {
                onTimerFinished?.invoke()
                return@LaunchedEffect
            }
            if (!animationsEnabled) return@LaunchedEffect
            while (true) {
                delay(1000L)
                val current = System.currentTimeMillis()
                nowMs = current
                if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                    val liveElapsed = (current - startTimeMs).coerceAtLeast(0L)
                    FocusCatEngine.onFocusProgressTick(liveElapsed, computeLiveGoalPercent(liveElapsed))
                }
                if (endTimeMs > 0L && current >= endTimeMs) {
                    onTimerFinished?.invoke()
                    break
                }
            }
        }
    }

    val totalDurationMs = (endTimeMs - startTimeMs).coerceAtLeast(60_000L)
    val elapsedMs = (nowMs - startTimeMs).coerceIn(0L, totalDurationMs)
    val liveDailyGoalPercent = computeLiveGoalPercent(elapsedMs)
    val remainingMs = (endTimeMs - nowMs).coerceAtLeast(0L)
    val progressFraction = (1f - (remainingMs.toFloat() / totalDurationMs.toFloat())).coerceIn(0f, 1f)
    val elapsedMins = (elapsedMs / 60_000L).coerceAtLeast(0L)

    val startClockText = remember(startTimeMs) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(startTimeMs))
    }
    val endClockText = remember(endTimeMs) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(endTimeMs))
    }
    val liveClockText = remember(nowMs / 30_000L) {
        SimpleDateFormat("h:mm a", Locale.US).format(Date(nowMs))
    }
    val liveDateText = remember(nowMs / 3_600_000L) {
        SimpleDateFormat("EEE, MMM d", Locale.US).format(Date(nowMs)).uppercase(Locale.US)
    }
    val silencedCount = if (isPreview) 3 else blockerState.displayedActiveBlockedCount
    val scale = if (isPreview) 0.68f else 1f

    val totalSec = remainingMs / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    val formattedRemaining = if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
    val percentDone = (progressFraction * 100f).roundToInt().coerceIn(0, 100)

    val quizScrollState = rememberScrollState()
    val scrollOffsetProvider = remember(quizScrollState) {
        {
            if (isPreview) 0f
            else if (showEmergencyQuiz) quizScrollState.value.toFloat()
            else 0f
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
            .testTag(if (isPreview) "scheduled_lock_preview_canvas" else "scheduled_lock_screen_root")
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

        // Soft centered focal aura behind the monolith to anchor depth
        SanctuaryAmbientHalo(
            accent = palette.primary,
            alpha = if (palette.isLiquidGlass) 0.085f else 0.11f
        )

        AnimatedContent(
            targetState = showEmergencyQuiz && !isPreview,
            transitionSpec = {
                (fadeIn(tween(260)) + scaleIn(initialScale = 0.96f, animationSpec = tween(260))) togetherWith
                    fadeOut(tween(180))
            },
            label = "scheduled_lock_stage"
        ) { inQuizStage ->
            if (inQuizStage) {
                val activeQuestion = quizQuestions.getOrNull(currentQuestionIndex)
                if (activeQuestion != null) {
                    ManualUnlockQuizStage(
                        palette = palette,
                        question = activeQuestion,
                        questionIndex = currentQuestionIndex,
                        totalQuestions = quizQuestions.size.coerceAtLeast(FocusQuizEngine.QUESTIONS_PER_UNLOCK),
                        userInput = userInput,
                        errorMessage = errorMessage,
                        hapticKeypad = hapticKeypad,
                        autoClearWrongAnswer = autoClearWrongAnswer,
                        warningBannerText = null,
                        scrollState = quizScrollState,
                        onBackToLock = {
                            if (hapticKeypad) haptics.tick()
                            quizFreezeMs = null
                            userInput = ""
                            errorMessage = null
                            showEmergencyQuiz = false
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
                            if (currentQuestionIndex + 1 >= quizQuestions.size) {
                                val freezeRef = quizFreezeMs ?: System.currentTimeMillis()
                                val focusedElapsedMs = (freezeRef - startTimeMs).coerceAtLeast(1_000L)
                                onEmergencyUnlock?.invoke(focusedElapsedMs)
                            } else {
                                currentQuestionIndex += 1
                            }
                        }
                    )
                }
            } else {
        val settingsState by FocusSettingsRepository.observe(context).collectAsState()
        val statusBarTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val cutoutTopDp = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
        // Always clear the camera cutout even if the overlay window suppresses statusBars insets.
        val cutoutClearanceDp = (cutoutTopDp - statusBarTopDp + 12.dp).coerceAtLeast(0.dp)
        val safeCutoutFloorDp = if (statusBarTopDp <= 0.dp && cutoutTopDp <= 0.dp) 40.dp else cutoutClearanceDp
        val islandClearanceDp = if (isPreview) {
            0.dp
        } else if (BuildConfig.ENABLE_DYNAMIC_ISLAND && settingsState.dynamicIslandEnabled) {
            val islandBottom = (settingsState.dynamicIslandTopOffsetDp + settingsState.dynamicIslandHeightDp + 10).dp
            maxOf(safeCutoutFloorDp, (islandBottom - statusBarTopDp).coerceAtLeast(10.dp))
        } else {
            safeCutoutFloorDp
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPreview) Modifier
                    else Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                )
        ) {
            // Deterministic single-pass layout math for SPLIT_CHIPS (strictly 1..2 rows, max 4 blocks).
            // Zero onSizeChanged feedback loops and zero nested scrolling.
            val chipRowCount = when {
                isPreview || allowedApps.isEmpty() -> 0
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
            val estimatedFooterDp = if (onEmergencyUnlock != null) 86f else 28f
            val numGaps = if (chipRowCount > 0) 3 else 2

            val outerVPad = 14.dp
            val topPad = maxOf(outerVPad, islandClearanceDp)
            val usableHeightDp = (maxHeight.value - topPad.value - outerVPad.value).coerceAtLeast(320f)
            val naturalMonolithDp = 382f

            val monolithScale = if (isPreview) {
                1f
            } else {
                val remainingForMonolithDp = (usableHeightDp - estimatedHeaderDp - estimatedAppsTrayDp - estimatedFooterDp - numGaps * 12f)
                    .coerceAtLeast(160f)
                (remainingForMonolithDp / naturalMonolithDp).coerceIn(0.66f, 1f)
            }
            val contentScale = scale * monolithScale
            val pressure = if (isPreview) 0f else ((1f - monolithScale) / 0.34f).coerceIn(0f, 1f)

            val sectionGap = ((16f - pressure * 6f) * scale).dp
            val headerGap = ((6f - pressure * 3f) * scale).dp
            val clockFontSp = ((11f - pressure * 1.0f) * scale).coerceAtLeast(8f).sp
            val titleFontSp = ((26f - pressure * 4.5f) * scale).coerceAtLeast(16f).sp
            val subjectTopPad = (4f - pressure * 3f).dp
            val monolithPadV = (22f * contentScale).coerceAtLeast(11f).dp
            val monolithPadH = (20f * contentScale).coerceAtLeast(11f).dp
            val monolithGap = (18f * contentScale).coerceAtLeast(8f).dp
            val ringSize = (208f * contentScale).coerceIn(116f, 220f).dp
            val remainingSp = ((if (hours > 0L) 30f else 38f) * contentScale).coerceAtLeast(18f).sp
            val trayPadV = ((14f - pressure * 4f) * scale).coerceAtLeast(8f).dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPreview) {
                        Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    } else {
                        Modifier.padding(start = 22.dp, end = 22.dp, top = topPad, bottom = outerVPad)
                    }
                ),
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
                        .testTag("scheduled_lock_header")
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (!isPreview) {
                        ActiveSubjectSelectorPill(
                            subject = activeSubject,
                            compact = true,
                            onClick = {
                                if (hapticKeypad) haptics.tap()
                                showSubjectSwitcher = true
                            },
                            modifier = Modifier.padding(top = subjectTopPad)
                        )
                    }
                }

                // 2. Unified Sanctuary Monolith Card (scales cleanly with its contents!)
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = (32f * contentScale).coerceAtLeast(20f).dp,
                    contentPaddingHorizontal = monolithPadH,
                    contentPaddingVertical = monolithPadV,
                    verticalSpacing = monolithGap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scheduled_lock_monolith_card")
                ) {
                    // Hero Theme-Adaptive Timer Ring
                    ThemedTimerRing(
                        progress = progressFraction.coerceAtLeast(0.02f),
                        size = ringSize,
                        palette = palette
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((4f * contentScale).coerceAtLeast(2f).dp)
                        ) {
                            Text(
                                text = "REMAINING",
                                fontFamily = JetBrainsMono,
                                fontSize = (9.5f * contentScale).coerceAtLeast(6.5f).sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 1.9.sp,
                                color = palette.textSecondary.copy(alpha = 0.78f)
                            )
                            Text(
                                text = formattedRemaining,
                                fontFamily = palette.numeralFont,
                                fontSize = remainingSp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                color = palette.textPrimary,
                                maxLines = 1,
                                modifier = Modifier.testTag("scheduled_lock_countdown_text")
                            )
                            Text(
                                text = "$percentDone%",
                                fontFamily = JetBrainsMono,
                                fontSize = (11f * contentScale).coerceAtLeast(7.5f).sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.8.sp,
                                color = palette.primary
                            )
                        }
                    }

                    // Minimal inline session window strip (circular ring is the sole progress bar)
                    SessionWindowStrip(
                        startClockText = startClockText,
                        endClockText = endClockText,
                        elapsedMins = elapsedMins,
                        scale = contentScale,
                        palette = palette,
                        modifier = Modifier.fillMaxWidth()
                    )

                    ThemedDivider(palette = palette)

                    // Concentric 3-Tile Bento Telemetry Row (Goal · Streak · Silenced)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scheduled_lock_telemetry_row"),
                        horizontalArrangement = Arrangement.spacedBy((10f * contentScale).coerceAtLeast(6f).dp)
                    ) {
                        val goalAchieved = liveDailyGoalPercent >= 100
                        SanctuaryBentoTile(
                            icon = if (goalAchieved) Icons.Outlined.CheckCircle else Icons.Outlined.Flag,
                            iconTint = if (goalAchieved) palette.success else palette.primary,
                            value = "$liveDailyGoalPercent%",
                            valueColor = if (goalAchieved) palette.success else palette.textPrimary,
                            label = "GOAL",
                            scale = contentScale,
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scheduled_tile_goal")
                        )
                        SanctuaryBentoTile(
                            icon = Icons.Outlined.LocalFireDepartment,
                            iconTint = palette.warning,
                            value = "${currentStreak}d",
                            valueColor = palette.textPrimary,
                            label = "STREAK",
                            scale = contentScale,
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scheduled_tile_streak")
                        )
                        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.NotificationsOff,
                                iconTint = if (silencedCount > 0) palette.primary else palette.textSecondary,
                                value = "$silencedCount",
                                valueColor = palette.textPrimary,
                                label = "SILENCED",
                                scale = contentScale,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scheduled_tile_silenced")
                            )
                        }
                    }
                }

                // 3. Matching Companion Essential Apps Tray (strictly 1..2 rows, max 4 blocks)
                if (allowedApps.isNotEmpty()) {
                    SanctuaryMonolithCard(
                        palette = palette,
                        cornerRadius = (26f * scale).coerceAtLeast(18f).dp,
                        contentPaddingHorizontal = (16f * scale).coerceAtLeast(10f).dp,
                        contentPaddingVertical = trayPadV,
                        verticalSpacing = (10f * scale).coerceAtLeast(6f).dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("scheduled_lock_apps_tray")
                    ) {
                        Text(
                            text = "ESSENTIAL ACCESS",
                            fontFamily = JetBrainsMono,
                            fontSize = (9.5f * scale).coerceAtLeast(6.8f).sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.8.sp,
                            color = palette.textSecondary.copy(alpha = 0.72f)
                        )
                        LockAllowedAppsSection(
                            apps = allowedApps,
                            layout = LockAppLayout.SPLIT_CHIPS,
                            palette = lockPalette,
                            onAppClick = { app -> onLaunchApp?.invoke(app) },
                            morphController = if (isPreview) null else moreAppsMorphController,
                            onMoreClick = onMoreAppsClick,
                            isPreview = isPreview,
                            pillButtonSizeDp = pillButtonSizeDp.coerceIn(
                                FocusSettingsRepository.MIN_PILL_BUTTON_SIZE_DP,
                                FocusSettingsRepository.MAX_PILL_BUTTON_SIZE_DP
                            ),
                            iconCache = iconCache,
                            readFromCacheOnly = isPreview,
                            useDefaultAppIcons = useDefaultAppIcons
                        )
                    }
                }

                // 4. Quiet Borderless Auto-Unlock Caption + Emergency Unlock
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((10f * scale).coerceAtLeast(6f).dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * scale).coerceAtLeast(4f).dp),
                        modifier = Modifier
                            .padding(top = (2f * scale).dp)
                            .testTag("scheduled_lock_unlock_footer")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockClock,
                            contentDescription = null,
                            tint = palette.textSecondary.copy(alpha = 0.65f),
                            modifier = Modifier.size((13f * scale).coerceAtLeast(9f).dp)
                        )
                        Text(
                            text = "Unlocks automatically at $endClockText",
                            fontFamily = JetBrainsMono,
                            fontSize = (11f * scale).coerceAtLeast(7.8f).sp,
                            color = palette.textSecondary.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (!isPreview && onEmergencyUnlock != null) {
                        val emergencyShape = RoundedCornerShape(50)
                        val emergencyInteraction = remember { MutableInteractionSource() }
                        val emergencyScale = rememberSpringPressScale(emergencyInteraction, pressedScale = 0.96f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = emergencyScale
                                    scaleY = emergencyScale
                                }
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(emergencyShape)
                                .focusGlassPanel(
                                    shape = emergencyShape,
                                    palette = palette,
                                    showOrnaments = false
                                )
                                .clickable(
                                    interactionSource = emergencyInteraction,
                                    indication = null
                                ) {
                                    if (hapticKeypad) haptics.tap()
                                    showSubjectSwitcher = false
                                    quizQuestions = FocusQuizEngine.generateQuizSet(
                                        context = context,
                                        count = FocusQuizEngine.QUESTIONS_PER_UNLOCK,
                                        difficulty = quizDifficulty
                                    )
                                    currentQuestionIndex = 0
                                    userInput = ""
                                    errorMessage = null
                                    quizFreezeMs = System.currentTimeMillis()
                                    showEmergencyQuiz = true
                                }
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                                .testTag("scheduled_emergency_unlock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LockOpen,
                                contentDescription = "Emergency Unlock",
                                tint = palette.warning,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Emergency Unlock",
                                fontFamily = palette.bodyFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "-${FocusXpRepository.EARLY_SCHEDULE_UNLOCK_PENALTY_XP} XP",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.warning
                            )
                        }
                    }
                }
            }
        }
        }
            }
        }

        if (!isPreview) {
            InLockSubjectSwitcherOverlay(
                visible = showSubjectSwitcher && !showEmergencyQuiz,
                activeSubject = activeSubject,
                subjects = subjects,
                onSelectSubject = { sub ->
                    if (hapticKeypad) haptics.confirm()
                    onSelectSubject(sub)
                    showSubjectSwitcher = false
                },
                onDismiss = { showSubjectSwitcher = false }
            )

            if (!showEmergencyQuiz) {
                MoreAppsMorphOverlay(
                    controller = moreAppsMorphController,
                    palette = palette,
                    lockPalette = lockPalette,
                    iconCache = iconCache,
                    useDefaultAppIcons = useDefaultAppIcons,
                    onAppClick = { app -> onLaunchApp?.invoke(app) }
                )
            }
        }
    }
}

/**
 * Unified Sanctuary Completion Screen shown when a scheduled focus timer finishes.
 * Stays visible until the user explicitly taps the Done button to dismiss it.
 */
@Composable
fun ScheduledSuccessScreen(
    scheduleName: String,
    durationMs: Long,
    encouragementMessage: String = "Well done — you stayed locked in and finished your focus block.",
    dailyGoalPercent: Int? = null,
    currentStreak: Int? = null,
    isEarlyUnlock: Boolean = false,
    xpPenalty: Int = 0,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val statusAccent = if (isEarlyUnlock) palette.warning else palette.success

    val durationShort = remember(durationMs) {
        val totalSeconds = (durationMs / 1000L).coerceAtLeast(1L)
        val totalMinutes = totalSeconds / 60L
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        when {
            hours > 0L && mins > 0L -> "${hours}h ${mins}m"
            hours > 0L -> "${hours}h"
            totalMinutes > 0L -> "${totalMinutes}m"
            else -> "${totalSeconds}s"
        }
    }

    val scrollState = rememberScrollState()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("scheduled_success_screen")
    ) {
        ThemeBackdropLayer(
            palette = palette,
            scrollOffsetProvider = { scrollState.value.toFloat() }
        )

        SanctuaryAmbientHalo(
            accent = statusAccent,
            alpha = if (palette.isLiquidGlass) 0.09f else 0.12f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 22.dp, vertical = 24.dp),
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
                // Borderless Ambient Status Eyebrow matching ScheduledLockScreen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPulseDot(
                        color = statusAccent,
                        scale = 1f
                    )
                    Text(
                        text = if (isEarlyUnlock) "UNLOCKED EARLY" else "SESSION COMPLETE",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp,
                        color = statusAccent
                    )
                }

                // Unified Completion Monolith Card
                SanctuaryMonolithCard(
                    palette = palette,
                    cornerRadius = 32.dp,
                    contentPaddingHorizontal = 22.dp,
                    contentPaddingVertical = 28.dp,
                    verticalSpacing = 20.dp,
                    accentRim = statusAccent,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Theme-Adaptive Completion Halo Emblem
                    CompletionHaloEmblem(
                        palette = palette,
                        accentColor = statusAccent,
                        isEarlyUnlock = isEarlyUnlock
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isEarlyUnlock) {
                                "Ended Before Schedule"
                            } else {
                                scheduleName.ifBlank { "Scheduled Focus" }
                            },
                            fontFamily = palette.displayFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = encouragementMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = palette.bodyFont,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .testTag("scheduled_success_message")
                        )
                    }

                    ThemedDivider(palette = palette)

                    // Integrated Concentric Bento Recap Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SanctuaryBentoTile(
                            icon = Icons.Outlined.Schedule,
                            iconTint = palette.primary,
                            value = durationShort,
                            valueColor = palette.textPrimary,
                            label = "FOCUSED",
                            scale = 1f,
                            palette = palette,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scheduled_success_duration_tile")
                        )
                        if (isEarlyUnlock && xpPenalty > 0) {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.WarningAmber,
                                iconTint = palette.error,
                                value = "-$xpPenalty XP",
                                valueColor = palette.error,
                                label = "PENALTY",
                                scale = 1f,
                                palette = palette,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("scheduled_success_penalty_tile")
                            )
                        } else if (dailyGoalPercent != null) {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.CheckCircle,
                                iconTint = palette.success,
                                value = "$dailyGoalPercent%",
                                valueColor = if (dailyGoalPercent >= 100) palette.success else palette.textPrimary,
                                label = "GOAL",
                                scale = 1f,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.CheckCircle,
                                iconTint = palette.success,
                                value = "Done",
                                valueColor = palette.success,
                                label = "STATUS",
                                scale = 1f,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (isEarlyUnlock && dailyGoalPercent != null) {
                            SanctuaryBentoTile(
                                icon = Icons.Outlined.Flag,
                                iconTint = if (dailyGoalPercent >= 100) palette.success else palette.primary,
                                value = "$dailyGoalPercent%",
                                valueColor = if (dailyGoalPercent >= 100) palette.success else palette.textPrimary,
                                label = "GOAL",
                                scale = 1f,
                                palette = palette,
                                modifier = Modifier.weight(1f)
                            )
                        } else if (currentStreak != null) {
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
                        }
                    }

                    // Manual Dismiss Action Button (replaces 3-second auto-removal)
                    val dismissInteraction = remember { MutableInteractionSource() }
                    val dismissScale = rememberSpringPressScale(dismissInteraction)
                    Button(
                        onClick = {
                            haptics.confirm()
                            onDismiss()
                        },
                        interactionSource = dismissInteraction,
                        shape = RoundedCornerShape(50),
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
                            .height(52.dp)
                            .graphicsLayer {
                                scaleX = dismissScale
                                scaleY = dismissScale
                            }
                            .testTag("scheduled_success_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Done",
                            fontFamily = palette.bodyFont,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.2.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SanctuaryAmbientHalo(
    accent: Color,
    alpha: Float
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithCache {
                val center = Offset(size.width / 2f, size.height * 0.42f)
                val radius = (minOf(size.width, size.height) * 0.62f).coerceAtLeast(1f)
                val brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = alpha),
                        accent.copy(alpha = alpha * 0.28f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                )
                onDrawBehind {
                    drawCircle(brush = brush, radius = radius, center = center)
                }
            }
    )
}

@Composable
internal fun StatusPulseDot(
    color: Color,
    scale: Float = 1f
) {
    Box(
        modifier = Modifier
            .size((12f * scale).coerceAtLeast(8f).dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size((5.5f * scale).coerceAtLeast(3.8f).dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
internal fun SanctuaryMonolithCard(
    palette: FocusThemePalette,
    cornerRadius: Dp,
    contentPaddingHorizontal: Dp,
    contentPaddingVertical: Dp,
    verticalSpacing: Dp,
    accentRim: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rimTopColor = accentRim?.copy(alpha = 0.34f) ?: palette.borderHighlight.copy(
        alpha = if (palette.isLiquidGlass) 0.34f else 0.48f
    )
    val rimMidColor = palette.border.copy(alpha = if (palette.isLiquidGlass) 0.16f else 0.34f)
    val rimBrush = remember(rimTopColor, rimMidColor) {
        Brush.verticalGradient(
            0.0f to rimTopColor,
            0.45f to rimMidColor,
            1.0f to Color.Transparent
        )
    }

    Column(
        modifier = modifier
            .focusGlassPanel(
                shape = shape,
                palette = palette,
                elevated = true,
                highlightAccent = accentRim?.copy(alpha = 0.45f)
            )
            .then(
                if (palette.isLiquidGlass) Modifier
                else Modifier.border(width = 0.75.dp, brush = rimBrush, shape = shape)
            )
            .padding(horizontal = contentPaddingHorizontal, vertical = contentPaddingVertical),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

@Composable
internal fun SanctuaryBentoTile(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    valueColor: Color,
    label: String,
    scale: Float,
    palette: FocusThemePalette,
    modifier: Modifier = Modifier
) {
    val tileShape = remember(scale) {
        RoundedCornerShape((20f * scale).coerceAtLeast(13f).dp)
    }
    val fill = when {
        palette.isLiquidGlass -> Color(0x6606080E)
        palette.isNothingDot -> palette.surface
        else -> palette.background.copy(alpha = 0.44f)
    }
    val strokeColor = if (palette.isLiquidGlass) {
        palette.border.copy(alpha = 0.24f)
    } else if (palette.isNothingDot) {
        palette.border.copy(alpha = 0.90f)
    } else {
        palette.border.copy(alpha = 0.62f)
    }

    Column(
        modifier = modifier
            .then(
                if (palette.isLiquidGlass) {
                    Modifier.focusGlassPanel(
                        shape = tileShape,
                        palette = palette,
                        elevated = false,
                        showOrnaments = false
                    )
                } else {
                    Modifier
                        .clip(tileShape)
                        .background(fill, tileShape)
                        .border(width = 0.75.dp, color = strokeColor, shape = tileShape)
                }
            )
            .padding(
                horizontal = (8f * scale).coerceAtLeast(5f).dp,
                vertical = (12f * scale).coerceAtLeast(7f).dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((4f * scale).coerceAtLeast(2f).dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size((15f * scale).coerceAtLeast(10f).dp)
        )
        Text(
            text = value,
            fontFamily = palette.numeralFont,
            fontSize = (16.5f * scale).coerceAtLeast(10.5f).sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = (9f * scale).coerceAtLeast(6.5f).sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.1.sp,
            color = palette.textSecondary.copy(alpha = 0.82f),
            maxLines = 1
        )
    }
}

@Composable
private fun SessionWindowStrip(
    startClockText: String,
    endClockText: String,
    elapsedMins: Long,
    scale: Float,
    palette: FocusThemePalette,
    modifier: Modifier = Modifier
) {
    val pillShape = remember(scale) { RoundedCornerShape(50) }
    val fill = when {
        palette.isLiquidGlass -> Color(0x5206080E)
        palette.isNothingDot -> palette.surface
        else -> palette.background.copy(alpha = 0.42f)
    }
    val borderColor = if (palette.isLiquidGlass) {
        palette.border.copy(alpha = 0.24f)
    } else if (palette.isNothingDot) {
        palette.border.copy(alpha = 0.90f)
    } else {
        palette.border.copy(alpha = 0.56f)
    }

    Row(
        modifier = modifier
            .then(
                if (palette.isLiquidGlass) {
                    Modifier.focusGlassPanel(
                        shape = pillShape,
                        palette = palette,
                        elevated = false,
                        showOrnaments = false
                    )
                } else {
                    Modifier
                        .clip(pillShape)
                        .background(fill, pillShape)
                        .border(width = 0.75.dp, color = borderColor, shape = pillShape)
                }
            )
            .padding(
                horizontal = (14f * scale).coerceAtLeast(9f).dp,
                vertical = (8f * scale).coerceAtLeast(5f).dp
            )
            .testTag("scheduled_lock_window_rail"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$startClockText → $endClockText",
            fontFamily = JetBrainsMono,
            fontSize = (10.5f * scale).coerceAtLeast(7.5f).sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${elapsedMins}m in",
            fontFamily = JetBrainsMono,
            fontSize = (10f * scale).coerceAtLeast(7f).sp,
            fontWeight = FontWeight.Medium,
            color = palette.primary,
            maxLines = 1
        )
    }
}

@Composable
private fun CompletionHaloEmblem(
    palette: FocusThemePalette,
    accentColor: Color = palette.success,
    isEarlyUnlock: Boolean = false
) {
    Box(
        modifier = Modifier.size(96.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension * 0.46f

            when (palette.theme) {
                AppVisualTheme.NOTHING_DOT -> {
                    val dots = 24
                    for (i in 0 until dots) {
                        val rad = (-90.0 + (360.0 / dots) * i) * PI / 180.0
                        val x = cx + (outerR * cos(rad)).toFloat()
                        val y = cy + (outerR * sin(rad)).toFloat()
                        drawCircle(
                            color = accentColor.copy(alpha = if (i % 2 == 0) 0.78f else 0.30f),
                            radius = if (i % 2 == 0) 2.3.dp.toPx() else 1.4.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }

                AppVisualTheme.SOLAR_AMBER -> {
                    val ticks = 24
                    for (i in 0 until ticks) {
                        val rad = (-90.0 + (360.0 / ticks) * i) * PI / 180.0
                        val isMajor = i % 3 == 0
                        val inner = outerR - if (isMajor) 4.dp.toPx() else 2.dp.toPx()
                        val outer = outerR + if (isMajor) 2.dp.toPx() else 1.dp.toPx()
                        drawLine(
                            color = accentColor.copy(alpha = if (isMajor) 0.78f else 0.32f),
                            start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
                            end = Offset(cx + (outer * cos(rad)).toFloat(), cy + (outer * sin(rad)).toFloat()),
                            strokeWidth = if (isMajor) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                AppVisualTheme.LIQUID_GLASS -> {
                    drawCircle(
                        color = accentColor.copy(alpha = 0.14f),
                        radius = outerR,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                accentColor.copy(alpha = 0.25f),
                                accentColor.copy(alpha = 0.78f),
                                accentColor.copy(alpha = 0.25f)
                            )
                        ),
                        radius = outerR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.75.dp.toPx())
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(accentColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isEarlyUnlock) Icons.Outlined.LockOpen else Icons.Filled.Check,
                contentDescription = if (isEarlyUnlock) "Unlocked early" else "Session complete",
                tint = palette.background,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
