package com.example.ui.screens

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.DynamicIslandManager
import com.example.service.FocusNotificationBlockerService
import com.example.service.LivePillManager
import com.example.ui.components.DynamicIslandCalibrationScreen
import com.example.ui.components.DynamicIslandThemeOptionCard
import com.example.ui.components.FocusLockEmblem
import com.example.ui.components.RestrictedSettingsVisualGuideCard
import com.example.ui.components.ThemeMiniArtPreview
import com.example.ui.components.ThemedDivider
import com.example.ui.components.ThemedTimerRing
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberSpringPressScale
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.launch

private const val TOTAL_SETUP_STEPS = 5

private val OnboardingCanvasColor = Color(0xFF06070B)
private val OnboardingCardColor = Color(0xFF0E1017)
private val OnboardingCardBorder = Color.White.copy(alpha = 0.09f)
private val OnboardingSubtleFill = Color.White.copy(alpha = 0.05f)
private val OnboardingTextPrimary = Color(0xFFF5F7FB)
private val OnboardingTextSecondary = Color(0xFF9CA3B2)

/**
 * First-Install Dark Minimalist Onboarding Experience.
 *
 * Designed as a calm, step-by-step dark-mode setup flow with a smooth top progress bar,
 * clean step typography, and card-based permission toggles clearly explaining why each
 * system permission is requested.
 */
@Composable
fun FirstInstallSetupScreen(
    settingsState: FocusSettingsState,
    onOpenRestoreBackup: () -> Unit,
    onCompleteSetup: () -> Unit,
    onRequestPostNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    // Pre-warm all theme palettes on first mount so step 0 -> 1 never stalls resolving fonts/colors
    val prewarmedThemePalettes = remember {
        AppVisualTheme.entries.associateWith { FocusThemePalette.from(it) }
    }

    var step by remember { mutableIntStateOf(0) }
    var showDiCalibration by remember { mutableStateOf(false) }
    var hasOverlay by remember { mutableStateOf(false) }
    var hasUsage by remember { mutableStateOf(false) }
    var hasExactAlarm by remember { mutableStateOf(true) }
    var hasNotificationAccess by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        scope.launch {
            hasOverlay = FocusSettingsRepository.canDrawOverlaysAsync(context)
            hasUsage = FocusSettingsRepository.hasUsageStatsPermissionAsync(context)
            hasExactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                am?.canScheduleExactAlarms() == true
            } else {
                true
            }
            hasNotificationAccess = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                FocusNotificationBlockerService.isNotificationListenerEnabled(context)
            } else {
                false
            }
        }
    }

    LaunchedEffect(Unit) { refreshPermissions() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler(enabled = step > 0) {
        haptics.tick()
        step -= 1
    }

    fun launchSafe(intent: Intent) {
        runCatching { context.startActivity(intent) }.onFailure {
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

    val scrollState = rememberScrollState()
    LaunchedEffect(step) {
        scrollState.scrollTo(0)
    }

    val targetProgress = (step + 1).toFloat() / TOTAL_SETUP_STEPS.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "setup_top_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OnboardingCanvasColor)
            .testTag("first_install_setup_screen")
    ) {
        SetupMinimalBackdrop(step = step, palette = palette)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Fixed clean top navigation & animated linear progress bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (step > 0) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(OnboardingSubtleFill, CircleShape)
                                .border(0.75.dp, OnboardingCardBorder, CircleShape)
                                .clickable {
                                    haptics.tick()
                                    step -= 1
                                }
                                .testTag("setup_back_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Previous step",
                                tint = OnboardingTextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(38.dp))
                    }

                    Text(
                        text = "STEP ${step + 1} OF $TOTAL_SETUP_STEPS",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.8.sp,
                        color = OnboardingTextSecondary
                    )

                    if (step in listOf(1, 2, 4)) {
                        Text(
                            text = "Skip",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = OnboardingTextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    if (step < TOTAL_SETUP_STEPS - 1) {
                                        step += 1
                                    } else {
                                        onCompleteSetup()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("setup_skip_button")
                        )
                    } else {
                        Spacer(modifier = Modifier.size(38.dp))
                    }
                }

                // Smooth horizontal top progress track
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.09f))
                        .testTag("setup_step_dots")
                ) {
                    val fillColor = if (step == 0) Color(0xFFF5A623) else palette.primary
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress.coerceIn(0.05f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(fillColor)
                    )
                }
            }

            // Center scrollable content pane
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val minContentHeight = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = minContentHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                val forward = targetState >= initialState
                                (fadeIn(tween(160)) + slideInHorizontally(tween(160)) { if (forward) it / 10 else -it / 10 }) togetherWith
                                    (fadeOut(tween(110)) + slideOutHorizontally(tween(110)) { if (forward) -it / 10 else it / 10 })
                            },
                            label = "setup_step_content"
                        ) { activeStep ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 440.dp)
                                    .padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                when (activeStep) {
                                    0 -> SetupWelcomeStep()
                                    1 -> SetupThemeStep(
                                        selectedTheme = settingsState.appTheme,
                                        prewarmedPalettes = prewarmedThemePalettes,
                                        onSelectTheme = { chosen ->
                                            haptics.tap()
                                            FocusSettingsRepository.setAppTheme(context, chosen)
                                        }
                                    )
                                    2 -> SetupDailyGoalStep(
                                        goalMinutes = settingsState.dailyGoalMinutes,
                                        onSelectGoal = { mins ->
                                            haptics.tick()
                                            FocusSettingsRepository.setDailyGoalMinutes(context, mins)
                                        }
                                    )
                                    3 -> SetupPermissionsStep(
                                        hasOverlay = hasOverlay,
                                        hasUsage = hasUsage,
                                        hasExactAlarm = hasExactAlarm,
                                        hasNotificationAccess = hasNotificationAccess,
                                        onRequestOverlay = {
                                            haptics.tap()
                                            launchSafe(
                                                Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                            )
                                        },
                                        onRequestUsage = {
                                            haptics.tap()
                                            launchSafe(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                                        },
                                        onRequestExactAlarm = {
                                            haptics.tap()
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                                launchSafe(
                                                    Intent(
                                                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                                        Uri.parse("package:${context.packageName}")
                                                    )
                                                )
                                            }
                                        },
                                        onRequestNotification = {
                                            haptics.tap()
                                            launchSafe(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                                        }
                                    )
                                    else -> {
                                        if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                                            SetupDynamicIslandStep(
                                                settingsState = settingsState,
                                                hasOverlay = hasOverlay,
                                                onRequestOverlay = {
                                                    haptics.tap()
                                                    launchSafe(
                                                        Intent(
                                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                            Uri.parse("package:${context.packageName}")
                                                        )
                                                    )
                                                },
                                                onOpenCalibration = {
                                                    haptics.tap()
                                                    if (!settingsState.dynamicIslandEnabled) {
                                                        FocusSettingsRepository.setDynamicIslandEnabled(context, true)
                                                        DynamicIslandManager.onMasterEnabledChanged(context, true)
                                                    }
                                                    showDiCalibration = true
                                                }
                                            )
                                        } else {
                                            SetupLivePillStep(
                                                settingsState = settingsState,
                                                onRequestPostNotifications = {
                                                    haptics.tap()
                                                    onRequestPostNotifications()
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Clean sticky bottom CTA bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val primaryInteraction = remember { MutableInteractionSource() }
                val primaryScale = rememberSpringPressScale(primaryInteraction)

                Button(
                    onClick = {
                        haptics.confirm()
                        if (step < TOTAL_SETUP_STEPS - 1) {
                            step += 1
                        } else {
                            onCompleteSetup()
                        }
                    },
                    interactionSource = primaryInteraction,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == 0) Color(0xFFF5F7FB) else palette.primary,
                        contentColor = if (step == 0) Color(0xFF07080B) else palette.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .graphicsLayer {
                            scaleX = primaryScale
                            scaleY = primaryScale
                        }
                        .testTag(if (step < TOTAL_SETUP_STEPS - 1) "setup_next_button" else "setup_finish_button")
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Get Started"
                            TOTAL_SETUP_STEPS - 1 -> "Enter FocusLock"
                            else -> "Continue"
                        },
                        fontFamily = palette.bodyFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = if (step == TOTAL_SETUP_STEPS - 1) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (step == 0) {
                    OutlinedButton(
                        onClick = {
                            haptics.tap()
                            onOpenRestoreBackup()
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.03f),
                            contentColor = OnboardingTextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("setup_restore_backup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Restore,
                            contentDescription = null,
                            tint = Color(0xFFF5A623),
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Restore Existing Backup",
                            color = OnboardingTextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (showDiCalibration) {
            Dialog(
                onDismissRequest = { showDiCalibration = false },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                DynamicIslandCalibrationScreen(
                    settingsState = settingsState,
                    onDone = { showDiCalibration = false }
                )
            }
        }
    }
}

@Composable
private fun SetupMinimalBackdrop(
    step: Int,
    palette: FocusThemePalette
) {
    val ambientTint by animateColorAsState(
        targetValue = if (step == 0) Color(0xFFF5A623) else palette.primary,
        animationSpec = tween(420),
        label = "setup_ambient_tint"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        drawRect(color = OnboardingCanvasColor)
        val topCenter = Offset(w * 0.5f, h * 0.16f)
        val radius = (maxOf(w, h) * 0.55f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ambientTint.copy(alpha = if (step == 0) 0.085f else 0.065f),
                    ambientTint.copy(alpha = 0.018f),
                    Color.Transparent
                ),
                center = topCenter,
                radius = radius
            ),
            radius = radius,
            center = topCenter
        )
    }
}

@Composable
private fun SetupWelcomeStep() {
    val palette = LocalFocusTheme.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(92.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF0A0A0D))
                .border(1.dp, OnboardingCardBorder, RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "Focus Lock app icon",
                modifier = Modifier.size(86.dp)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Reclaim your attention",
                fontFamily = palette.displayFont,
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                color = OnboardingTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Stay inside essential apps only, track calm deep-work streaks, and keep 100% of your data offline.",
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = OnboardingTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }

    // Minimalist Bento Highlights Stack
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        WelcomeBentoFeatureCard(
            icon = Icons.Outlined.Psychology,
            accent = Color(0xFFF5A623),
            title = "10-Question Mindful Unlock",
            description = "Replace muscle-memory passwords with infinite fresh mental resets."
        )
        WelcomeBentoFeatureCard(
            icon = Icons.Outlined.Schedule,
            accent = Color(0xFF8FB8FF),
            title = "Scheduled Deep Work",
            description = "Lock automatically on your routine and release on time with zero friction."
        )
        WelcomeBentoFeatureCard(
            icon = Icons.Outlined.Shield,
            accent = Color(0xFF4ADE80),
            title = "Zero Cloud · Full Backup",
            description = "Everything lives strictly on your phone. Export or restore in one tap."
        )
    }
}

@Composable
private fun WelcomeBentoFeatureCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(OnboardingCardColor, shape)
            .border(1.dp, OnboardingCardBorder, shape)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.12f))
                .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnboardingTextPrimary
            )
            Text(
                text = description,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
                color = OnboardingTextSecondary
            )
        }
    }
}

@Composable
private fun SetupThemeStep(
    selectedTheme: AppVisualTheme,
    prewarmedPalettes: Map<AppVisualTheme, FocusThemePalette>,
    onSelectTheme: (AppVisualTheme) -> Unit
) {
    val palette = LocalFocusTheme.current

    StepSectionHeader(
        icon = Icons.Outlined.Palette,
        illustrationRes = R.drawable.ill_setup_theme,
        eyebrow = "VISUAL CRAFT",
        title = "Choose Your Atmosphere",
        subtitle = "Every lock card, progress ring, and keypad adapts seamlessly."
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppVisualTheme.entries.forEach { theme ->
            val preview = prewarmedPalettes[theme] ?: remember(theme) { FocusThemePalette.from(theme) }
            val isSelected = theme == selectedTheme
            val cardShape = RoundedCornerShape(22.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusGlassPanel(
                        shape = cardShape,
                        palette = palette,
                        elevated = isSelected,
                        highlightAccent = if (isSelected) preview.primary else null,
                        showOrnaments = false
                    )
                    .clickable { onSelectTheme(theme) }
                    .padding(12.dp)
                    .testTag("setup_theme_${theme.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ThemeMiniArtPreview(
                    theme = theme,
                    isSelected = isSelected,
                    modifier = Modifier
                        .width(90.dp)
                        .height(56.dp)
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = theme.displayName,
                        fontFamily = preview.displayFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = theme.subtitle,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        color = palette.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isSelected) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = "Selected",
                        tint = palette.primary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupDailyGoalStep(
    goalMinutes: Long,
    onSelectGoal: (Long) -> Unit
) {
    val palette = LocalFocusTheme.current
    val presets = remember { listOf(30L, 60L, 120L, 180L, 240L) }
    val formattedGoal = remember(goalMinutes) {
        val h = goalMinutes / 60L
        val m = goalMinutes % 60L
        when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            else -> "${m}m"
        }
    }
    val ringFraction = (goalMinutes.toFloat() / 360f).coerceIn(0.10f, 1f)
    val cardShape = RoundedCornerShape(26.dp)

    StepSectionHeader(
        icon = Icons.Outlined.Schedule,
        illustrationRes = R.drawable.ill_setup_goal,
        eyebrow = "DAILY CADENCE",
        title = "Set Your Daily Goal",
        subtitle = "Pick a comfortable target. You can refine it anytime in Settings."
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OnboardingCardColor, cardShape)
            .border(1.dp, OnboardingCardBorder, cardShape)
            .padding(horizontal = 20.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Box(
            modifier = Modifier.size(164.dp),
            contentAlignment = Alignment.Center
        ) {
            ThemedTimerRing(
                progress = ringFraction,
                size = 164.dp,
                palette = palette,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formattedGoal,
                        fontFamily = palette.displayFont,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "PER DAY",
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        letterSpacing = 1.8.sp,
                        color = palette.primary
                    )
                }
            }
        }

        // Fine stepper
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IconButton(
                onClick = { onSelectGoal((goalMinutes - 15L).coerceAtLeast(15L)) },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OnboardingSubtleFill)
                    .border(0.75.dp, OnboardingCardBorder, CircleShape)
                    .testTag("setup_goal_minus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Decrease goal by 15 minutes",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = "15m steps",
                fontFamily = JetBrainsMono,
                fontSize = 11.5.sp,
                color = palette.textSecondary
            )
            IconButton(
                onClick = { onSelectGoal((goalMinutes + 15L).coerceAtMost(720L)) },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(OnboardingSubtleFill)
                    .border(0.75.dp, OnboardingCardBorder, CircleShape)
                    .testTag("setup_goal_plus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Increase goal by 15 minutes",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Equal-width preset chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            presets.forEach { preset ->
                val active = goalMinutes == preset
                val chipShape = RoundedCornerShape(50)
                val label = if (preset >= 60L) "${preset / 60L}h" else "${preset}m"
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(chipShape)
                        .background(if (active) palette.primary else OnboardingSubtleFill, chipShape)
                        .border(
                            width = 0.75.dp,
                            color = if (active) palette.primary else OnboardingCardBorder,
                            shape = chipShape
                        )
                        .clickable { onSelectGoal(preset) }
                        .testTag("setup_goal_preset_$preset"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontFamily = JetBrainsMono,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) palette.onPrimary else palette.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupPermissionsStep(
    hasOverlay: Boolean,
    hasUsage: Boolean,
    hasExactAlarm: Boolean,
    hasNotificationAccess: Boolean,
    onRequestOverlay: () -> Unit,
    onRequestUsage: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestNotification: () -> Unit
) {
    val requiredGrantedCount = listOf(hasOverlay, hasUsage).count { it }

    StepSectionHeader(
        icon = Icons.Outlined.Shield,
        illustrationRes = R.drawable.ill_setup_shield,
        eyebrow = "SYSTEM GUARDRAILS · $requiredGrantedCount/2 REQUIRED",
        title = "Grant Core Access",
        subtitle = "All checks stay strictly on-device. Toggle any card to open Android settings."
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            RestrictedSettingsVisualGuideCard(defaultExpanded = true)
        }

        SetupPermissionCard(
            icon = Icons.Outlined.Layers,
            title = "Display Over Other Apps",
            explanation = "Required to render your focus lock screen above other apps until your focus session completes.",
            granted = hasOverlay,
            required = true,
            onToggleRequest = onRequestOverlay,
            testTag = "setup_perm_overlay"
        )

        SetupPermissionCard(
            icon = Icons.Outlined.QueryStats,
            title = "Usage Access",
            explanation = "Required to notice if you leave an allowed essential app so FocusLock can return you safely.",
            granted = hasUsage,
            required = true,
            onToggleRequest = onRequestUsage,
            testTag = "setup_perm_usage"
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SetupPermissionCard(
                icon = Icons.Outlined.Alarm,
                title = "Exact Alarms",
                explanation = "Optional — lets scheduled focus blocks lock and release on the exact minute.",
                granted = hasExactAlarm,
                required = false,
                onToggleRequest = onRequestExactAlarm,
                testTag = "setup_perm_alarms"
            )
        }

        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            SetupPermissionCard(
                icon = Icons.Outlined.NotificationsOff,
                title = "Notification Access",
                explanation = "Optional — only used while locked to silence alerts and compile your post-session Notification Summary.",
                granted = hasNotificationAccess,
                required = false,
                onToggleRequest = onRequestNotification,
                testTag = "setup_perm_notifications"
            )
        }
    }
}

@Composable
private fun SetupPermissionCard(
    icon: ImageVector,
    title: String,
    explanation: String,
    granted: Boolean,
    required: Boolean,
    onToggleRequest: () -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    val shape = RoundedCornerShape(22.dp)
    val borderColor by animateColorAsState(
        targetValue = if (granted) palette.success.copy(alpha = 0.45f) else OnboardingCardBorder,
        animationSpec = tween(220),
        label = "perm_card_border"
    )
    val cardBg = if (granted) {
        palette.success.copy(alpha = 0.06f)
    } else {
        OnboardingCardColor
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg, shape)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onToggleRequest)
            .padding(horizontal = 15.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (granted) palette.success.copy(alpha = 0.16f) else palette.primaryContainer
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (granted) Icons.Outlined.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (granted) palette.success else palette.primary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnboardingTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = if (required) "REQUIRED" else "OPTIONAL",
                        fontFamily = JetBrainsMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (granted) {
                            palette.success
                        } else if (required) {
                            palette.primary
                        } else {
                            OnboardingTextSecondary
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (granted) {
                                    palette.success.copy(alpha = 0.14f)
                                } else if (required) {
                                    palette.primary.copy(alpha = 0.14f)
                                } else {
                                    OnboardingSubtleFill
                                }
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            Switch(
                checked = granted,
                onCheckedChange = { onToggleRequest() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = OnboardingCanvasColor,
                    checkedTrackColor = palette.success,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = OnboardingCardBorder
                )
            )
        }

        Text(
            text = explanation,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = OnboardingTextSecondary
        )
    }
}

@Composable
private fun SetupDynamicIslandStep(
    settingsState: FocusSettingsState,
    hasOverlay: Boolean,
    onRequestOverlay: () -> Unit,
    onOpenCalibration: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val islandEnabled = settingsState.dynamicIslandEnabled
    val catEnabled = settingsState.dynamicIslandCatEnabled
    val cardShape = RoundedCornerShape(24.dp)

    StepSectionHeader(
        icon = Icons.Outlined.CenterFocusWeak,
        illustrationRes = R.drawable.ill_setup_island,
        eyebrow = "SMART CUTOUT PILL",
        title = "Dynamic Island Setup",
        subtitle = "Align your live cutout pill and meet your Focus Cat companion."
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OnboardingCardColor, cardShape)
            .border(1.dp, OnboardingCardBorder, cardShape)
            .padding(16.dp)
            .testTag("setup_dynamic_island_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Master toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Enable Dynamic Island",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnboardingTextPrimary
                )
                Text(
                    text = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                        "Live controls, countdowns & missed alerts at your cutout"
                    } else {
                        "Live controls, countdowns & quick return at your cutout"
                    },
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = OnboardingTextSecondary
                )
            }
            Switch(
                checked = islandEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setDynamicIslandEnabled(context, enabled)
                    DynamicIslandManager.onMasterEnabledChanged(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag("setup_di_master_switch")
            )
        }

        ThemedDivider(palette = palette)

        // Focus Cat companion toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Focus Cat Companion",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (islandEnabled) OnboardingTextPrimary else OnboardingTextSecondary
                )
                Text(
                    text = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                        "A live ginger tabby that purrs, swats alerts & judges quizzes"
                    } else {
                        "A live ginger tabby companion that purrs & reacts to quizzes"
                    },
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = OnboardingTextSecondary
                )
            }
            Switch(
                checked = catEnabled,
                enabled = islandEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setDynamicIslandCatEnabled(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        ThemedDivider(palette = palette)

        // Style picker
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "ISLAND STYLE",
                fontFamily = JetBrainsMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.4.sp,
                color = OnboardingTextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DynamicIslandTheme.entries.forEach { theme ->
                    DynamicIslandThemeOptionCard(
                        theme = theme,
                        selected = settingsState.dynamicIslandTheme == theme,
                        enabled = islandEnabled,
                        onSelect = {
                            haptics.tap()
                            FocusSettingsRepository.setDynamicIslandTheme(context, theme)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        ThemedDivider(palette = palette)

        if (hasOverlay) {
            Button(
                onClick = onOpenCalibration,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryContainer,
                    contentColor = palette.primary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("setup_di_customize_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Customize Position & Size",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            OutlinedButton(
                onClick = onRequestOverlay,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = palette.primary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("setup_di_overlay_required_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Allow Overlay to Customize",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    Text(
        text = "You can adjust every island and slider anytime in Settings → Dynamic Island.",
        fontSize = 11.5.sp,
        color = OnboardingTextSecondary.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

@Composable
private fun SetupLivePillStep(
    settingsState: FocusSettingsState,
    onRequestPostNotifications: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val livePillEnabled = settingsState.livePillEnabled
    val cardShape = RoundedCornerShape(24.dp)
    val hasNotifPerm = remember(livePillEnabled) { LivePillManager.hasNotificationPermission(context) }

    StepSectionHeader(
        icon = Icons.Outlined.CenterFocusWeak,
        illustrationRes = R.drawable.ill_setup_island,
        eyebrow = "ANDROID 16 LIVE UPDATES",
        title = "Live Pill Setup",
        subtitle = "Keep live focus & schedule timers visible in your status bar without Accessibility permissions."
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(OnboardingCardColor, cardShape)
            .border(1.dp, OnboardingCardBorder, cardShape)
            .padding(16.dp)
            .testTag("setup_live_pill_card"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Enable Live Pill",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnboardingTextPrimary
                )
                Text(
                    text = "Native Android 16 promoted status-bar timers & schedule alerts",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = OnboardingTextSecondary
                )
            }
            Switch(
                checked = livePillEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setLivePillEnabled(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag("setup_lp_master_switch")
            )
        }

        ThemedDivider(palette = palette)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Essential App Focus Timer",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (livePillEnabled) OnboardingTextPrimary else OnboardingTextSecondary
                )
                Text(
                    text = "Shows ongoing lock timer while inside allowed essential apps",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = OnboardingTextSecondary
                )
            }
            Switch(
                checked = settingsState.livePillEssentialAppTimerEnabled,
                enabled = livePillEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setLivePillEssentialAppTimerEnabled(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        ThemedDivider(palette = palette)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Scheduled Timer & Heads-Up",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (livePillEnabled) OnboardingTextPrimary else OnboardingTextSecondary
                )
                Text(
                    text = "Shows countdown progress before & during scheduled sessions",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = OnboardingTextSecondary
                )
            }
            Switch(
                checked = settingsState.livePillScheduleTimerEnabled,
                enabled = livePillEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setLivePillScheduleTimerEnabled(context, enabled)
                    FocusSettingsRepository.setLivePillScheduleHeadsUpEnabled(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = OnboardingTextSecondary,
                    uncheckedTrackColor = OnboardingSubtleFill,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }

        if (!hasNotifPerm) {
            ThemedDivider(palette = palette)
            Button(
                onClick = onRequestPostNotifications,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primaryContainer,
                    contentColor = palette.primary
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("setup_lp_allow_notif_button")
            ) {
                Text(
                    text = "Allow Live Pill Notifications",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    Text(
        text = "You can customize Live Pill triggers anytime in Settings → Live Pill.",
        fontSize = 11.5.sp,
        color = OnboardingTextSecondary.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

@Composable
private fun StepSectionHeader(
    icon: ImageVector,
    eyebrow: String,
    title: String,
    subtitle: String,
    @DrawableRes illustrationRes: Int? = null
) {
    val palette = LocalFocusTheme.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (illustrationRes != null) 58.dp else 44.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.primaryContainer)
                .border(0.75.dp, palette.primary.copy(alpha = 0.25f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (illustrationRes != null) {
                Image(
                    painter = painterResource(illustrationRes),
                    contentDescription = null,
                    modifier = Modifier.size(46.dp)
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
        Text(
            text = eyebrow,
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.primary
        )
        Text(
            text = title,
            fontFamily = palette.displayFont,
            fontSize = 25.sp,
            fontWeight = FontWeight.Bold,
            color = OnboardingTextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            fontSize = 13.sp,
            lineHeight = 18.5.sp,
            color = OnboardingTextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }
}
