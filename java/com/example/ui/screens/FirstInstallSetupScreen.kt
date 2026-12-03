package com.example.ui.screens

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.DynamicIslandManager
import com.example.service.FocusNotificationBlockerService
import com.example.ui.components.DynamicIslandCalibrationScreen
import com.example.ui.components.DynamicIslandThemeOptionCard
import com.example.ui.components.FocusLockEmblem
import com.example.ui.components.SanctuaryMonolithCard
import com.example.ui.components.ThemeMiniArtPreview
import com.example.ui.components.ThemedDivider
import com.example.ui.components.ThemedHeroOrbitFrame
import com.example.ui.components.ThemedProgressSegments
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

/**
 * First-Install Sanctuary Setup experience.
 *
 * Uses its own bespoke **Editorial Dark Spotlight Stage** completely decoupled from
 * main-app backdrops and decorations. Guides brand-new users through welcome/restore,
 * live visual theme selection, daily focus goal calibration, and essential Android permissions.
 */
@Composable
fun FirstInstallSetupScreen(
    settingsState: FocusSettingsState,
    onOpenRestoreBackup: () -> Unit,
    onCompleteSetup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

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
            hasNotificationAccess = FocusNotificationBlockerService.isNotificationListenerEnabled(context)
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
    val scrollOffsetProvider = remember(scrollState) { { scrollState.value.toFloat() } }

    LaunchedEffect(step) {
        scrollState.scrollTo(0)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF040406))
            .testTag("first_install_setup_screen")
    ) {
        SetupEditorialSpotlightBackdrop(
            step = step,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Scrollable top progress bar + center step content
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val stepContentMinHeight = (maxHeight - 52.dp).coerceAtLeast(0.dp)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top progress bar & step navigation (scrolls with page)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (step > 0) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    step -= 1
                                },
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("setup_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Previous step",
                                    tint = palette.textPrimary
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(44.dp))
                        }

                        // Clean editorial progress indicator
                        ThemedProgressSegments(
                            total = TOTAL_SETUP_STEPS,
                            completed = step,
                            activeIndex = step,
                            palette = palette,
                            modifier = Modifier
                                .width(124.dp)
                                .testTag("setup_step_dots")
                        )

                        Text(
                            text = "${step + 1}/$TOTAL_SETUP_STEPS",
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary,
                            modifier = Modifier.width(44.dp),
                            textAlign = TextAlign.End
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = stepContentMinHeight),
                        contentAlignment = Alignment.Center
                    ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (fadeIn(tween(240)) + slideInHorizontally(tween(240)) { if (forward) it / 5 else -it / 5 }) togetherWith
                            (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { if (forward) -it / 5 else it / 5 })
                    },
                    label = "setup_step_content"
                ) { activeStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        when (activeStep) {
                            0 -> SetupWelcomeStep()
                            1 -> SetupThemeStep(
                                selectedTheme = settingsState.appTheme,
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
                            else -> SetupDynamicIslandStep(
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
                        }
                    }
                }
                }
                }
            }

            // Bottom action dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .padding(top = 8.dp),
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
                        containerColor = if (step == 0) Color(0xFFF4F6FA) else palette.primary,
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
                        border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.16f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.03f),
                            contentColor = Color(0xFFEAECEF)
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
                            color = Color(0xFFEAECEF),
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

/**
 * Bespoke Editorial Dark Spotlight Stage exclusive to the Welcome & Setup experience.
 *
 * Renders a serene overhead spotlight cone illuminating the FocusLock emblem stage,
 * delicate concentric aperture rings on Step 0, and a quiet stage horizon rule—completely
 * independent of main-app theme decorations while gently harmonizing its spotlight tone
 * when the user previews themes on Steps 1–3.
 */
@Composable
private fun SetupEditorialSpotlightBackdrop(
    step: Int,
    palette: FocusThemePalette,
    scrollOffsetProvider: () -> Float = { 0f }
) {
    val transition = rememberInfiniteTransition(label = "setup_editorial_spotlight")
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "setup_spotlight_breath"
    )

    val stageTint by animateColorAsState(
        targetValue = when {
            step == 0 -> Color(0xFFDCE5F5)
            palette.isNothingDot -> palette.primary
            palette.isSolarAmber -> palette.primary
            else -> Color(0xFFCEDCF2)
        },
        animationSpec = tween(420),
        label = "setup_stage_tint"
    )

    val apertureVisibility by animateFloatAsState(
        targetValue = if (step == 0) 1f else 0f,
        animationSpec = tween(380),
        label = "setup_aperture_visibility"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Pitch-obsidian architectural base
        drawRect(color = Color(0xFF040406))

        val scrollOffsetPx = scrollOffsetProvider().coerceAtLeast(0f)

        // 1. Soft descending overhead editorial spotlight cone (scrolls with page)
        val conePath = Path().apply {
            moveTo(w * 0.34f, -scrollOffsetPx)
            lineTo(w * 0.66f, -scrollOffsetPx)
            lineTo(w * 0.94f, h * 0.56f - scrollOffsetPx)
            lineTo(w * 0.06f, h * 0.56f - scrollOffsetPx)
            close()
        }
        if (h * 0.56f - scrollOffsetPx > 0f) {
            drawPath(
                path = conePath,
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.085f + breath * 0.022f),
                    0.38f to stageTint.copy(alpha = 0.042f + breath * 0.014f),
                    0.82f to stageTint.copy(alpha = 0.010f),
                    1.0f to Color.Transparent,
                    startY = -scrollOffsetPx,
                    endY = h * 0.56f - scrollOffsetPx
                )
            )
        }

        // 2. Centered radial illumination pool behind the emblem / hero stage
        val stageCenter = Offset(w * 0.5f, h * (if (step == 0) 0.255f else 0.18f) - scrollOffsetPx)
        val poolRadius = (minOf(w, h) * 0.68f).coerceAtLeast(1f)
        if (stageCenter.y + poolRadius > 0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        stageTint.copy(alpha = (if (step == 0) 0.13f else 0.105f) + breath * 0.03f),
                        stageTint.copy(alpha = 0.035f),
                        Color.Transparent
                    ),
                    center = stageCenter,
                    radius = poolRadius
                ),
                radius = poolRadius,
                center = stageCenter
            )
        }

        // Warm subtle solar-eclipse echo right behind the emblem on Step 0 (no concentric rings)
        if (apertureVisibility > 0.01f) {
            val warmRadius = (minOf(w, h) * 0.34f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFF5A623).copy(alpha = (0.085f + breath * 0.025f) * apertureVisibility),
                        Color.Transparent
                    ),
                    center = stageCenter,
                    radius = warmRadius
                ),
                radius = warmRadius,
                center = stageCenter
            )
        }

        // 3. Quiet architectural floor hairline grounding the bottom action dock
        val floorY = h * 0.825f
        drawLine(
            brush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.28f to Color.White.copy(alpha = 0.06f),
                0.50f to stageTint.copy(alpha = 0.14f),
                0.72f to Color.White.copy(alpha = 0.06f),
                1.0f to Color.Transparent
            ),
            start = Offset(w * 0.08f, floorY),
            end = Offset(w * 0.92f, floorY),
            strokeWidth = 0.75.dp.toPx()
        )
    }
}

@Composable
private fun SetupWelcomeStep() {
    val palette = LocalFocusTheme.current
    val welcomeCardShape = remember { RoundedCornerShape(26.dp) }

    Box(
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        FocusLockEmblem(
            size = 124.dp,
            showAmbientGlow = true,
            accentOverride = Color(0xFFF5A623)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "BUILT FOR DEEP FOCUS",
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.4.sp,
            color = Color(0xFFF5A623)
        )
        Text(
            text = "Welcome to FocusLock",
            fontFamily = palette.displayFont,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp,
            color = Color(0xFFF6F7FA),
            textAlign = TextAlign.Center
        )
        Text(
            text = "Quiet the noise, stay locked into what matters, and keep every stat private on your device.",
            fontFamily = palette.bodyFont,
            fontSize = 14.sp,
            lineHeight = 20.5.sp,
            color = Color(0xFFA0A6B4),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 10.dp)
        )
    }

    // Bespoke editorial dark monolith card (clean neutral obsidian, zero main-app theme clutter)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(welcomeCardShape)
            .background(Color(0xD80B0C10), welcomeCardShape)
            .border(
                width = 0.85.dp,
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.16f),
                    0.35f to Color.White.copy(alpha = 0.06f),
                    1.0f to Color.White.copy(alpha = 0.04f)
                ),
                shape = welcomeCardShape
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SetupPillarRow(
            icon = Icons.Outlined.Psychology,
            title = "10-Question Mindful Unlock",
            subtitle = "Infinite non-repeating mental challenges replace passwords"
        )
        SetupEditorialHairline()
        SetupPillarRow(
            icon = Icons.Outlined.Schedule,
            title = "Automated Focus Schedules",
            subtitle = "Lock in automatically on your daily routine and release on time"
        )
        SetupEditorialHairline()
        SetupPillarRow(
            icon = Icons.Outlined.Shield,
            title = "100% On-Device & Portable",
            subtitle = "Zero cloud accounts — export or restore your full archive anytime"
        )
    }
}

@Composable
private fun SetupEditorialHairline() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    0.0f to Color.Transparent,
                    0.20f to Color.White.copy(alpha = 0.08f),
                    0.50f to Color.White.copy(alpha = 0.11f),
                    0.80f to Color.White.copy(alpha = 0.08f),
                    1.0f to Color.Transparent
                )
            )
    )
}

@Composable
private fun SetupPillarRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    val palette = LocalFocusTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.06f))
                .border(0.75.dp, Color.White.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF5A623),
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = palette.bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFF3F5F9)
            )
            Text(
                text = subtitle,
                fontFamily = palette.bodyFont,
                fontSize = 12.sp,
                lineHeight = 16.5.sp,
                color = Color(0xFF98A0AE)
            )
        }
    }
}

@Composable
private fun SetupThemeStep(
    selectedTheme: AppVisualTheme,
    onSelectTheme: (AppVisualTheme) -> Unit
) {
    val palette = LocalFocusTheme.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Palette,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "CHOOSE YOUR ATMOSPHERE",
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.primary
        )
        Text(
            text = "Select Visual Theme",
            fontFamily = palette.displayFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = "Every lock screen, ring, and keypad adapts to your chosen craft.",
            fontSize = 13.5.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppVisualTheme.entries.forEach { theme ->
            val preview = remember(theme) { FocusThemePalette.from(theme) }
            val isSelected = theme == selectedTheme
            val cardShape = RoundedCornerShape(24.dp)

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
                        .width(92.dp)
                        .height(58.dp)
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = theme.displayName,
                            fontFamily = preview.displayFont,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = theme.badgeTag,
                            fontFamily = JetBrainsMono,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = preview.primary
                        )
                    }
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
                        modifier = Modifier.size(22.dp)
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "DAILY CADENCE",
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.primary
        )
        Text(
            text = "Set Your Daily Goal",
            fontFamily = palette.displayFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = "You can refine this anytime in Settings.",
            fontSize = 13.5.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }

    SanctuaryMonolithCard(
        palette = palette,
        cornerRadius = 30.dp,
        contentPaddingHorizontal = 20.dp,
        contentPaddingVertical = 22.dp,
        verticalSpacing = 18.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        ThemedHeroOrbitFrame(
            modifier = Modifier.size(204.dp),
            palette = palette
        ) {
            ThemedTimerRing(
                progress = ringFraction,
                size = 176.dp,
                palette = palette
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formattedGoal,
                        fontFamily = palette.numeralFont,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        modifier = Modifier.testTag("setup_goal_value_text")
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
                    .testTag("setup_goal_minus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Decrease goal by 15 minutes",
                    tint = palette.textPrimary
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
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceElevated)
                    .testTag("setup_goal_plus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Increase goal by 15 minutes",
                    tint = palette.textPrimary
                )
            }
        }

        // Quick preset chips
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
                        .height(40.dp)
                        .clip(chipShape)
                        .background(if (active) palette.primary else palette.background.copy(alpha = 0.5f), chipShape)
                        .border(
                            width = 0.75.dp,
                            color = if (active) palette.primary else palette.borderHighlight.copy(alpha = 0.5f),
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
    val palette = LocalFocusTheme.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "SYSTEM GUARDRAILS",
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.primary
        )
        Text(
            text = "Essential Permissions",
            fontFamily = palette.displayFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = "Grant Overlay & Usage Access so FocusLock can hold your focus screen reliably.",
            fontSize = 13.5.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }

    SanctuaryMonolithCard(
        palette = palette,
        cornerRadius = 28.dp,
        contentPaddingHorizontal = 16.dp,
        contentPaddingVertical = 16.dp,
        verticalSpacing = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        SetupPermissionRow(
            icon = Icons.Outlined.Layers,
            title = "Display Over Other Apps",
            subtitle = "Required to show the focus lock screen",
            granted = hasOverlay,
            required = true,
            onGrant = onRequestOverlay,
            testTag = "setup_perm_overlay"
        )
        ThemedDivider(palette = palette)
        SetupPermissionRow(
            icon = Icons.Outlined.QueryStats,
            title = "Usage Access",
            subtitle = "Required to detect non-allowed app switches",
            granted = hasUsage,
            required = true,
            onGrant = onRequestUsage,
            testTag = "setup_perm_usage"
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ThemedDivider(palette = palette)
            SetupPermissionRow(
                icon = Icons.Outlined.Alarm,
                title = "Exact Alarms",
                subtitle = "Starts scheduled focus locks on the exact minute",
                granted = hasExactAlarm,
                required = false,
                onGrant = onRequestExactAlarm,
                testTag = "setup_perm_alarms"
            )
        }
        ThemedDivider(palette = palette)
        SetupPermissionRow(
            icon = Icons.Outlined.NotificationsOff,
            title = "Notification Shield",
            subtitle = "Optional — silences distracting alerts while locked",
            granted = hasNotificationAccess,
            required = false,
            onGrant = onRequestNotification,
            testTag = "setup_perm_notifications"
        )
    }
}

@Composable
private fun SetupPermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    required: Boolean,
    onGrant: () -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    val pillShape = RoundedCornerShape(50)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (granted) palette.success.copy(alpha = 0.16f) else palette.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (granted) Icons.Outlined.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) palette.success else palette.primary,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (required && !granted) {
                    Text(
                        text = "REQUIRED",
                        fontFamily = JetBrainsMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary
                    )
                }
            }
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                maxLines = 2
            )
        }

        if (granted) {
            Text(
                text = "Active",
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.success,
                modifier = Modifier
                    .clip(pillShape)
                    .background(palette.success.copy(alpha = 0.14f), pillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(palette.primary, pillShape)
                    .clickable(onClick = onGrant)
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Allow",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onPrimary
                )
            }
        }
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

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.CenterFocusWeak,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "SMART CAMERA PILL",
            fontFamily = JetBrainsMono,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.8.sp,
            color = palette.primary
        )
        Text(
            text = "Dynamic Island Setup",
            fontFamily = palette.displayFont,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Line up the floating pill with your camera cutout and meet your Focus Cat companion.",
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center
        )
    }

    SanctuaryMonolithCard(
        palette = palette,
        cornerRadius = 28.dp,
        contentPaddingHorizontal = 16.dp,
        contentPaddingVertical = 16.dp,
        verticalSpacing = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("setup_dynamic_island_card")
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
                    color = palette.textPrimary
                )
                Text(
                    text = "Live controls, countdowns & missed alerts at your cutout",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = palette.textSecondary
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
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceElevated,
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
                    color = if (islandEnabled) palette.textPrimary else palette.textSecondary
                )
                Text(
                    text = "A live ginger tabby that purrs, swats alerts & judges unlock quizzes",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = palette.textSecondary
                )
            }
            Switch(
                checked = catEnabled,
                enabled = islandEnabled,
                onCheckedChange = { enabled ->
                    haptics.toggle(enabled)
                    FocusSettingsRepository.setDynamicIslandCatEnabled(context, enabled)
                    DynamicIslandManager.onCatEnabledChanged(context, enabled)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceElevated,
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag("setup_di_cat_switch")
            )
        }

        ThemedDivider(palette = palette)

        // Style picker (Dot vs Material You)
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
                color = palette.textSecondary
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

        // Direct Customize Position & Size button (opens white calibration studio)
        if (hasOverlay) {
            Button(
                onClick = onOpenCalibration,
                shape = RoundedCornerShape(18.dp),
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
                shape = RoundedCornerShape(18.dp),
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
        color = palette.textSecondary.copy(alpha = 0.85f),
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}
