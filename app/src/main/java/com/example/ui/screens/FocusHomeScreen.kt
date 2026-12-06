package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.LockService
import com.example.MainActivity
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubjectRepository
import com.example.data.FocusXpRepository
import com.example.isSameDay
import com.example.ui.components.ActiveSubjectSelectorPill
import com.example.ui.components.FocusLockEmblem
import com.example.ui.components.RankXpBottomSheet
import com.example.ui.components.RollingMetricText
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.SubjectQuickPickerSheet
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.ThemedHeroOrbitFrame
import com.example.ui.components.ThemedTimerRing
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberSpringPressScale
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import com.example.widget.NothingFocusWidgetUpdater
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FocusHomeScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberFocusHaptics()
    val palette = LocalFocusTheme.current
    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    val settingsState by FocusSettingsRepository.observe(context).collectAsStateWithLifecycle()
    val xpState by FocusXpRepository.observe(context).collectAsStateWithLifecycle()
    val subjectState by FocusSubjectRepository.observe(context).collectAsStateWithLifecycle()
    val statsState by FocusStatsRepository.observe(context).collectAsStateWithLifecycle()
    val scheduleState by FocusScheduleRepository.observe(context).collectAsStateWithLifecycle()

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRankSheet by remember { mutableStateOf(false) }
    var showSubjectSheet by remember { mutableStateOf(false) }

    val activeSubject = subjectState.activeSubject
    val visibleSubjects = subjectState.visibleSubjects
    val todayPerSubjectMs = remember(statsState.sessions, subjectState.subjects) {
        val todayCal = Calendar.getInstance()
        val map = HashMap<String, Long>()
        for (s in statsState.sessions) {
            if (!isSameDay(s.startTime, todayCal)) continue
            for (seg in FocusStatsRepository.resolveEffectiveSegments(s, subjectState.subjects)) {
                map[seg.subjectId] = (map[seg.subjectId] ?: 0L) + seg.durationMs
            }
        }
        map
    }
    val activeSubjectTodayMs = todayPerSubjectMs[activeSubject.id] ?: 0L
    val nextUpcoming = remember(scheduleState.schedules) {
        FocusScheduleRepository.findNextUpcomingWindow(scheduleState.schedules)
    }

    var permissionsChecked by remember { mutableStateOf(false) }
    var hasOverlayPermission by remember { mutableStateOf(true) }
    var hasUsagePermission by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        hasOverlayPermission = FocusSettingsRepository.canDrawOverlaysAsync(context)
        hasUsagePermission = FocusSettingsRepository.hasUsageStatsPermissionAsync(context)
        permissionsChecked = true
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    hasOverlayPermission = FocusSettingsRepository.canDrawOverlaysAsync(context)
                    hasUsagePermission = FocusSettingsRepository.hasUsageStatsPermissionAsync(context)
                    permissionsChecked = true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionsReady = hasOverlayPermission && hasUsagePermission
    val goalMs = settingsState.dailyGoalMinutes.coerceAtLeast(1L) * 60_000L
    val goalProgress = (xpState.todayFocusMs.toFloat() / goalMs.toFloat()).coerceIn(0f, 1f)
    val animatedRingProgress by animateFloatAsState(
        targetValue = if (goalProgress > 0f) goalProgress else 0.04f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessLow),
        label = "home_goal_ring_progress"
    )
    val goalMet = xpState.todayFocusMs >= goalMs
    val todayFormatted = remember(xpState.todayFocusMs) {
        if (xpState.todayFocusMs > 0L) {
            FocusStatsRepository.formatDurationShort(xpState.todayFocusMs)
        } else {
            "0m"
        }
    }
    val goalFormatted = remember(settingsState.dailyGoalMinutes) {
        val mins = settingsState.dailyGoalMinutes.coerceAtLeast(1L)
        val h = mins / 60L
        val m = mins % 60L
        when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            else -> "${m}m"
        }
    }

    fun launchSafeSettings(intent: Intent) {
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}")
                    )
                )
            }
        }
    }

    fun startFocusAction() {
        if (isLoading) return
        val mainActivity = context as? MainActivity
        if (!Settings.canDrawOverlays(context)) {
            haptics.tap()
            launchSafeSettings(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                )
            )
            return
        }
        if (mainActivity?.hasUsageStatsPermission(context) == false) {
            haptics.tap()
            launchSafeSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            return
        }

        haptics.confirm()
        errorMessage = null
        val serviceIntent = Intent(context, LockService::class.java)
        ContextCompat.startForegroundService(context, serviceIntent)
        NothingFocusWidgetUpdater.scheduleUpdateAll(context)
        (context as? ComponentActivity)?.moveTaskToBack(true)
    }

    val scrollState = rememberScrollState()
    val scrollOffsetProvider = remember(scrollState) { { scrollState.value.toFloat() } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
    ) {
        ThemeBackdropLayer(
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )
        ThemeScenicBackdropOverlay(
            variant = ScenicPageVariant.HOME,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val heroMinHeight = (maxHeight - 80.dp).coerceAtLeast(0.dp)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
            ) {
                // Balanced, airy header with upcoming schedule status chip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FocusLockEmblem(
                            size = 24.dp,
                            showAmbientGlow = false
                        )
                        Text(
                            text = "FOCUS LOCK",
                            fontFamily = palette.displayFont,
                            fontSize = 15.sp,
                            letterSpacing = 1.6.sp,
                            color = palette.textPrimary
                        )
                    }

                    if (nextUpcoming != null) {
                        val deltaMins = ((nextUpcoming.startTimeMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(0L)
                        val nextText = if (nextUpcoming.isCurrentlyActive) {
                            "LIVE · ${nextUpcoming.schedule.name}"
                        } else if (deltaMins < 60L) {
                            "NEXT ${deltaMins}m"
                        } else {
                            "NEXT ${deltaMins / 60L}h"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(palette.surfaceElevated)
                                .border(0.75.dp, palette.borderHighlight.copy(alpha = 0.48f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = if (nextUpcoming.isCurrentlyActive) palette.success else palette.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = nextText,
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Centered serene hero sanctuary + Subject Picker + Telemetry + Rank/XP Bar + CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = heroMinHeight)
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 110.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 410.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Active Work / Subject Pill right above the focus dial (1-tap choose/manage)
                        ActiveSubjectSelectorPill(
                            subject = activeSubject,
                            todaySubjectMs = activeSubjectTodayMs,
                            compact = false,
                            onClick = { showSubjectSheet = true }
                        )

                        // Sculpted Theme Orbit Frame + Progress Halo + Animated Rolling Readout
                        ThemedHeroOrbitFrame(
                            modifier = Modifier.size(246.dp),
                            palette = palette
                        ) {
                            ThemedTimerRing(
                                progress = animatedRingProgress,
                                size = 214.dp,
                                palette = palette
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "TODAY",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 2.0.sp,
                                        color = palette.textSecondary.copy(alpha = 0.78f)
                                    )
                                    RollingMetricText(
                                        text = todayFormatted,
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = palette.numeralFont,
                                            fontSize = 40.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = (-0.5).sp
                                        ),
                                        color = palette.textPrimary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                (if (goalMet) palette.success else palette.primary).copy(alpha = 0.14f)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = if (goalMet) "GOAL MET" else "${(goalProgress * 100).toInt()}% OF $goalFormatted",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.8.sp,
                                            color = if (goalMet) palette.success else palette.primary
                                        )
                                    }
                                }
                            }
                        }

                        // Compact Horizontal Subject Quick-Switch Strip (fast 1-tap swap on Home)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleSubjects.forEach { sub ->
                                val isCurrent = sub.id == activeSubject.id
                                val subColor = remember(sub.colorHex) { Color(sub.colorHex) }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isCurrent) subColor.copy(alpha = 0.18f)
                                            else palette.surfaceElevated.copy(alpha = 0.72f)
                                        )
                                        .border(
                                            0.8.dp,
                                            if (isCurrent) subColor else palette.border.copy(alpha = 0.7f),
                                            RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            haptics.tick()
                                            FocusSubjectRepository.selectActiveSubject(context, sub.id)
                                        }
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = subjectIconForKey(sub.iconKey),
                                        contentDescription = null,
                                        tint = if (isCurrent) subColor else palette.textSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = sub.name,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (isCurrent) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Compact 2-Column Telemetry Strip: Streak & Remaining Goal
                        val tileShape = remember { RoundedCornerShape(20.dp) }
                        val streakUnit = if (xpState.currentStreak == 1) "day" else "days"
                        val remainingMs = (goalMs - xpState.todayFocusMs).coerceAtLeast(0L)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .focusGlassPanel(shape = tileShape, palette = palette, showOrnaments = false)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(palette.warning.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (xpState.currentStreak > 0) Icons.Outlined.LocalFireDepartment else Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        tint = palette.warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${xpState.currentStreak} $streakUnit",
                                        fontFamily = palette.numeralFont,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.textPrimary
                                    )
                                    val bestStreak = remember(xpState.currentStreak, statsState.sessions) {
                                        maxOf(xpState.currentStreak, com.example.calculateMaxStreak(statsState.sessions))
                                    }
                                    Text(
                                        text = "Best ${bestStreak}d streak",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 9.5.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .focusGlassPanel(shape = tileShape, palette = palette, showOrnaments = false)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background((if (goalMet) palette.success else palette.info).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Flag,
                                        contentDescription = null,
                                        tint = if (goalMet) palette.success else palette.info,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (goalMet) "Complete" else FocusStatsRepository.formatDurationShort(remainingMs),
                                        fontFamily = palette.numeralFont,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (goalMet) palette.success else palette.textPrimary
                                    )
                                    Text(
                                        text = "Daily goal $goalFormatted",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 9.5.sp,
                                        color = palette.textSecondary
                                    )
                                }
                            }
                        }

                        // Redesigned Full-Width Rank & XP Bar Card
                        val rankInteraction = remember { MutableInteractionSource() }
                        val isRankPressed by rankInteraction.collectIsPressedAsState()
                        val rankScale = rememberSpringPressScale(rankInteraction, pressedScale = 0.97f)
                        val rankProgress by animateFloatAsState(
                            targetValue = xpState.progressToNextRank.coerceIn(0f, 1f),
                            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                            label = "home_bento_xp_progress"
                        )
                        val nextRank = remember(xpState.totalXp) { xpState.rank.nextRank() }
                        val xpCardShape = remember { RoundedCornerShape(22.dp) }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = rankScale
                                    scaleY = rankScale
                                }
                                .focusGlassPanel(
                                    shape = xpCardShape,
                                    palette = palette,
                                    elevated = true,
                                    isPressed = isRankPressed,
                                    highlightAccent = palette.primary.copy(alpha = 0.35f),
                                    showOrnaments = false
                                )
                                .clickable(
                                    interactionSource = rankInteraction,
                                    indication = null
                                ) {
                                    haptics.tap()
                                    showRankSheet = true
                                }
                                .padding(horizontal = 16.dp, vertical = 13.dp)
                                .testTag("home_rank_xp_pill"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary.copy(alpha = 0.16f))
                                            .border(0.75.dp, palette.primary.copy(alpha = 0.45f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = null,
                                            tint = palette.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = xpState.rank.title.uppercase(Locale.US),
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.1.sp,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = if (nextRank != null) {
                                                "${xpState.xpToNextRank} XP to ${nextRank.title}"
                                            } else {
                                                "Maximum rank mastered"
                                            },
                                            fontSize = 10.5.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${xpState.totalXp} XP",
                                        fontFamily = palette.numeralFont,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = "Open rank ladder",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.background.copy(alpha = 0.65f))
                                    .border(0.6.dp, palette.border.copy(alpha = 0.6f), RoundedCornerShape(50))
                            ) {
                                if (rankProgress > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(rankProgress.coerceAtLeast(0.04f))
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    colors = listOf(palette.primaryDeep, palette.primary, palette.primarySecondary)
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        // Signature Interactive Slide-or-Tap Focus Pill
                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(62.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = palette.primary
                                )
                            }
                        } else {
                            SlideOrTapFocusPill(
                                permissionsReady = permissionsReady,
                                onTrigger = { startFocusAction() }
                            )
                        }

                        // Only show permission notice when actually missing
                        AnimatedVisibility(
                            visible = permissionsChecked && !permissionsReady,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .focusGlassPanel(
                                        shape = RoundedCornerShape(50),
                                        palette = palette
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = palette.primary
                                )
                                Text(
                                    text = "Overlay & usage permissions required to lock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.sp,
                                    color = palette.textPrimary.copy(alpha = 0.88f)
                                )
                            }
                        }

                        if (errorMessage != null) {
                            Text(
                                text = errorMessage!!,
                                color = palette.primary,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showRankSheet) {
            RankXpBottomSheet(
                xpState = xpState,
                dailyGoalMinutes = settingsState.dailyGoalMinutes,
                onDismiss = { showRankSheet = false }
            )
        }

        if (showSubjectSheet) {
            SubjectQuickPickerSheet(
                subjects = visibleSubjects,
                activeSubjectId = activeSubject.id,
                todayPerSubjectMs = todayPerSubjectMs,
                onSelectSubject = { selected ->
                    FocusSubjectRepository.selectActiveSubject(context, selected.id)
                },
                onDismiss = { showSubjectSheet = false }
            )
        }
    }
}

/**
 * Tactile minimal pill supporting both 1-tap launch and horizontal slide-to-lock
 * with progressive detent haptics along the track.
 */
@Composable
private fun SlideOrTapFocusPill(
    permissionsReady: Boolean,
    onTrigger: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentOnTrigger by rememberUpdatedState(onTrigger)

    val thumbSizeDp = 48.dp
    val trackPaddingDp = 5.dp
    val pillShape = RoundedCornerShape(50)
    val offsetX = remember { Animatable(0f) }
    var lastDetentBucket by remember { mutableIntStateOf(0) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.97f)
    var isDraggingThumb by remember { mutableStateOf(false) }

    val sliderTrackModifier = when {
        palette.isLiquidGlass -> Modifier.focusGlassPanel(
            shape = pillShape,
            palette = palette,
            elevated = true,
            isPressed = isPressed || isDraggingThumb,
            shimmer = false,
            showOrnaments = false
        )
        palette.isNothingDot -> Modifier
            .clip(pillShape)
            .background(Color(0xFF0D0D12), pillShape)
            .drawWithCache {
                val strokeW = 0.9.dp.toPx()
                val dotR = 1.dp.toPx()
                val step = 7.dp.toPx()
                onDrawWithContent {
                    // Subtle Nothing dotted guide rail across right half of slider track
                    val y = size.height / 2f
                    var x = size.width * 0.72f
                    while (x < size.width - 16.dp.toPx()) {
                        drawCircle(
                            color = palette.textPrimary.copy(alpha = 0.14f),
                            radius = dotR,
                            center = Offset(x, y)
                        )
                        x += step
                    }
                    drawContent()
                    drawRoundRect(
                        color = palette.borderHighlight.copy(alpha = 0.72f),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = strokeW)
                    )
                }
            }
        else -> Modifier
            .clip(pillShape)
            .background(Color(0xFF13100B), pillShape)
            .drawWithCache {
                val strokeW = 0.9.dp.toPx()
                onDrawWithContent {
                    // Subtle chronograph millimeter tick marks along bottom edge
                    val tickStep = 9.dp.toPx()
                    var x = 62.dp.toPx()
                    var idx = 0
                    while (x < size.width - 20.dp.toPx()) {
                        val isMaj = idx % 4 == 0
                        val h = if (isMaj) 5.dp.toPx() else 2.5.dp.toPx()
                        drawLine(
                            color = palette.primary.copy(alpha = if (isMaj) 0.24f else 0.11f),
                            start = Offset(x, size.height - 2.dp.toPx()),
                            end = Offset(x, size.height - 2.dp.toPx() - h),
                            strokeWidth = 0.85.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        x += tickStep
                        idx++
                    }
                    drawContent()
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to palette.primary.copy(alpha = 0.36f),
                            0.4f to palette.borderHighlight.copy(alpha = 0.52f),
                            1.0f to palette.border.copy(alpha = 0.75f)
                        ),
                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                        style = Stroke(width = strokeW)
                    )
                }
            }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(sliderTrackModifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { currentOnTrigger() }
            )
            .testTag("start_focus_button")
    ) {
        val trackWidthPx = with(density) { maxWidth.toPx() }
        val thumbSizePx = with(density) { thumbSizeDp.toPx() }
        val padPx = with(density) { trackPaddingDp.toPx() }
        val maxDragPx = (trackWidthPx - thumbSizePx - padPx * 2f).coerceAtLeast(1f)
        val fraction = (offsetX.value / maxDragPx).coerceIn(0f, 1f)

        // Subtle glowing fill trailing behind the sliding thumb
        if (fraction > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.18f, 1f))
                    .height(58.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.22f),
                                palette.primary.copy(alpha = 0.06f)
                            )
                        )
                    )
            )
        }

        // Centered subtle prompt label that gently fades as you slide
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 32.dp, end = 16.dp)
                .graphicsLayer { alpha = (1f - fraction * 1.4f).coerceIn(0f, 1f) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (permissionsReady) "Slide or tap to focus" else "Grant permission",
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(15.dp)
            )
        }

        // Draggable primary lock thumb with crisp dimensional rim
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = trackPaddingDp)
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .then(
                    if (palette.isLiquidGlass) {
                        Modifier
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF56CCF2), Color(0xFF38BDF8))
                                ),
                                CircleShape
                            )
                            .border(0.95.dp, Color(0xFFE0F2FE).copy(alpha = 0.85f), CircleShape)
                    } else {
                        Modifier
                            .background(palette.primary, CircleShape)
                            .border(0.85.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                    }
                )
                .pointerInput(maxDragPx) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            isDraggingThumb = true
                            lastDetentBucket = 0
                            haptics.gestureStart()
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val next = (offsetX.value + dragAmount).coerceIn(0f, maxDragPx)
                            val nextFrac = next / maxDragPx
                            val bucket = when {
                                nextFrac >= 0.82f -> 3
                                nextFrac >= 0.55f -> 2
                                nextFrac >= 0.28f -> 1
                                else -> 0
                            }
                            if (bucket != lastDetentBucket) {
                                lastDetentBucket = bucket
                                if (bucket == 3) haptics.segment() else haptics.tick()
                            }
                            scope.launch {
                                offsetX.snapTo(next)
                            }
                        },
                        onDragEnd = {
                            isDraggingThumb = false
                            val triggered = offsetX.value >= maxDragPx * 0.78f
                            scope.launch {
                                if (triggered) {
                                    offsetX.animateTo(
                                        maxDragPx,
                                        spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                                    )
                                    currentOnTrigger()
                                    offsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                } else {
                                    haptics.gestureEnd()
                                    offsetX.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            isDraggingThumb = false
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
                                )
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = "Start Focus Mode",
                tint = palette.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
