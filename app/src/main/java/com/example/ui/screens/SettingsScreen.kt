package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import com.example.BuildConfig
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AllowedApp
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.FocusSubjectRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusXpRepository
import com.example.data.InstalledAppInfo
import com.example.data.NotificationBlockerRepository
import com.example.data.QuizDifficulty
import com.example.data.UpdateUiState
import com.example.service.FocusNotificationBlockerService
import com.example.service.FocusPowerBlockerAccessibilityService
import com.example.service.LivePillManager
import com.example.service.ScheduleAlarmScheduler
import com.example.ui.components.AllowedAppIconBadge
import com.example.ui.components.CompactThemeStrip
import com.example.ui.components.DynamicIslandCalibrationScreen
import com.example.ui.components.DynamicIslandStudioSubPage
import com.example.ui.components.LivePillStudioSubPage
import com.example.ui.components.RestrictedSettingsVisualGuideCard
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.ElasticMorphingSegmentedPill
import com.example.ui.components.ElasticPillSegment
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.SettingsActionButton
import com.example.ui.components.SettingsButtonStyle
import com.example.ui.components.SettingsNavRow
import com.example.ui.components.SettingsSubPageHeader
import com.example.ui.components.SubjectQuickPickerSheet
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.ThemedDivider
import com.example.ui.components.ThemedSettingsSectionCard
import com.example.ui.components.ThemedSettingsSwitchRow
import com.example.ui.components.WhatsNewBottomSheet
import com.example.ui.components.WidgetStudioSubPage
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.obsidianGlassRim
import com.example.ui.components.performClockTickHaptic
import com.example.ui.components.performKeyTapHaptic
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberSpringPressScale
import com.example.ui.components.subjectIconForKey
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.launch

private enum class SettingsSubPage {
    HUB,
    WIDGET_STUDIO,
    DYNAMIC_ISLAND,
    LIVE_PILL,
    APPS_AND_LAYOUT,
    LOCK_BEHAVIOR,
    PERMISSIONS
}

@Composable
fun SettingsScreen(
    settingsState: FocusSettingsState,
    installedVersion: String,
    updateUiState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onOpenWhatsNew: (() -> Unit)? = null,
    onOpenBackupRestore: (() -> Unit)? = null,
    onRequestPostNotifications: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = rememberFocusHaptics()
    val palette = LocalFocusTheme.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val iconCache by FocusSettingsRepository.appIconsState.collectAsStateWithLifecycle()
    val fullColorIconCache by FocusSettingsRepository.fullColorAppIconsState.collectAsStateWithLifecycle()
    val xpState by FocusXpRepository.observe(context).collectAsStateWithLifecycle()
    val subjectState by FocusSubjectRepository.observe(context).collectAsStateWithLifecycle()
    val statsState by FocusStatsRepository.observe(context).collectAsStateWithLifecycle()
    val blockerState by NotificationBlockerRepository.observe(context).collectAsStateWithLifecycle()

    var activeSubPage by remember { mutableStateOf(SettingsSubPage.HUB) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var showSubjectsSheet by remember { mutableStateOf(false) }
    var showLocalWhatsNewSheet by remember { mutableStateOf(false) }
    var showLocalBackupScreen by remember { mutableStateOf(false) }
    var showDiCalibrationScreen by remember { mutableStateOf(false) }
    var goalInputText by remember(settingsState.dailyGoalMinutes) {
        mutableStateOf(settingsState.dailyGoalMinutes.toString())
    }

    var hasOverlayPermission by remember { mutableStateOf(true) }
    var hasUsagePermission by remember { mutableStateOf(true) }
    var hasExactAlarmPermission by remember { mutableStateOf(true) }
    var hasNotificationAccess by remember { mutableStateOf(false) }
    var hasAccessibilityGuard by remember { mutableStateOf(false) }
    var hasPostNotifications by remember { mutableStateOf(true) }

    BackHandler(enabled = activeSubPage != SettingsSubPage.HUB) {
        activeSubPage = SettingsSubPage.HUB
    }

    LaunchedEffect(Unit) {
        hasOverlayPermission = FocusSettingsRepository.canDrawOverlaysAsync(context)
        hasUsagePermission = FocusSettingsRepository.hasUsageStatsPermissionAsync(context)
        hasExactAlarmPermission = ScheduleAlarmScheduler.canScheduleExactAlarms(context)
        hasNotificationAccess = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
            FocusNotificationBlockerService.isNotificationListenerEnabled(context)
        } else {
            false
        }
        hasAccessibilityGuard = if (BuildConfig.ENABLE_POWER_GUARD) {
            FocusPowerBlockerAccessibilityService.isPowerBlockerAccessibilityEnabled(context)
        } else {
            false
        }
        hasPostNotifications = if (BuildConfig.ENABLE_LIVE_PILL) {
            LivePillManager.hasNotificationPermission(context)
        } else {
            true
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    hasOverlayPermission = FocusSettingsRepository.canDrawOverlaysAsync(context)
                    hasUsagePermission = FocusSettingsRepository.hasUsageStatsPermissionAsync(context)
                    hasExactAlarmPermission = ScheduleAlarmScheduler.canScheduleExactAlarms(context)
                    hasNotificationAccess = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                        FocusNotificationBlockerService.isNotificationListenerEnabled(context)
                    } else {
                        false
                    }
                    hasAccessibilityGuard = if (BuildConfig.ENABLE_POWER_GUARD) {
                        FocusPowerBlockerAccessibilityService.isPowerBlockerAccessibilityEnabled(context)
                    } else {
                        false
                    }
                    hasPostNotifications = if (BuildConfig.ENABLE_LIVE_PILL) {
                        LivePillManager.hasNotificationPermission(context)
                    } else {
                        true
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(settingsState.allowedApps, settingsState.useDefaultAppIcons, palette.theme) {
        FocusSettingsRepository.preloadAppIcons(
            context = context,
            apps = settingsState.allowedApps,
            theme = palette.theme,
            useDefaultIcons = settingsState.useDefaultAppIcons
        )
    }

    val goalFormatted = remember(settingsState.dailyGoalMinutes) {
        val h = settingsState.dailyGoalMinutes / 60L
        val m = settingsState.dailyGoalMinutes % 60L
        when {
            h > 0L && m > 0L -> "${h}h ${m}m"
            h > 0L -> "${h}h"
            else -> "${m}m"
        }
    }

    val permissionItems = remember(
        hasOverlayPermission,
        hasUsagePermission,
        hasExactAlarmPermission,
        hasNotificationAccess,
        hasAccessibilityGuard,
        hasPostNotifications
    ) {
        buildList {
            add(hasOverlayPermission)
            add(hasUsagePermission)
            add(hasExactAlarmPermission)
            if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) add(hasNotificationAccess)
            if (BuildConfig.ENABLE_POWER_GUARD) add(hasAccessibilityGuard)
            if (BuildConfig.ENABLE_LIVE_PILL) add(hasPostNotifications)
        }
    }
    val totalPermissionsCount = permissionItems.size
    val readyPermissionsCount = permissionItems.count { it }

    val onSelectTheme = remember(context, view) {
        { theme: AppVisualTheme ->
            view.performClockTickHaptic()
            FocusSettingsRepository.setAppTheme(context, theme)
        }
    }
    val onResetDefaults = remember(context, view) {
        {
            view.performKeyTapHaptic()
            FocusSettingsRepository.resetAllowedAppsToDefaults(context)
        }
    }
    val onRemoveApp = remember(context, view) {
        { appId: String ->
            view.performKeyTapHaptic()
            FocusSettingsRepository.removeAllowedApp(context, appId)
        }
    }
    val onOpenAddApp = remember(view) {
        {
            view.performKeyTapHaptic()
            showAddAppDialog = true
        }
    }
    val onOpenGoalDialog = remember(settingsState.dailyGoalMinutes) {
        {
            goalInputText = settingsState.dailyGoalMinutes.toString()
            showGoalDialog = true
        }
    }
    val onToggleSessionTimer = remember(context) {
        { enabled: Boolean ->
            FocusSettingsRepository.setShowSessionTimer(context, enabled)
        }
    }
    val onToggleHapticKeypad = remember(context) {
        { enabled: Boolean ->
            FocusSettingsRepository.setHapticKeypad(context, enabled)
        }
    }
    val onToggleAutoClearWrongPin = remember(context) {
        { enabled: Boolean ->
            FocusSettingsRepository.setAutoClearWrongPin(context, enabled)
        }
    }
    val onSelectQuizDifficulty = remember(context, haptics) {
        { difficulty: QuizDifficulty ->
            haptics.tick()
            FocusSettingsRepository.setQuizDifficulty(context, difficulty)
        }
    }
    val onSelectGraceSeconds = remember(context, haptics) {
        { sec: Int ->
            haptics.tick()
            FocusSettingsRepository.setAppSwitchGraceSeconds(context, sec)
        }
    }
    val onOpenOverlaySettings = remember(context, haptics) {
        {
            haptics.tap()
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:${context.packageName}")
                    )
                )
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
            Unit
        }
    }
    val onOpenUsageSettings = remember(context, haptics) {
        {
            haptics.tap()
            runCatching {
                context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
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
            Unit
        }
    }
    val onOpenExactAlarmSettings = remember(context, haptics) {
        {
            haptics.tap()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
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
            } else {
                runCatching {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            }
            Unit
        }
    }
    val onOpenNotificationListenerSettings = remember(context, haptics) {
        {
            haptics.tap()
            runCatching {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
            Unit
        }
    }
    val onOpenAccessibilitySettings = remember(context, haptics) {
        {
            haptics.tap()
            runCatching {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            Unit
        }
    }

    val hubScrollState = rememberScrollState()
    val widgetScrollState = rememberScrollState()
    val dynamicIslandScrollState = rememberScrollState()
    val appsScrollState = rememberScrollState()
    val lockBehaviorScrollState = rememberScrollState()
    val permissionsScrollState = rememberScrollState()

    LaunchedEffect(activeSubPage) {
        when (activeSubPage) {
            SettingsSubPage.HUB -> Unit
            SettingsSubPage.WIDGET_STUDIO -> widgetScrollState.scrollTo(0)
            SettingsSubPage.DYNAMIC_ISLAND -> dynamicIslandScrollState.scrollTo(0)
            SettingsSubPage.LIVE_PILL -> dynamicIslandScrollState.scrollTo(0)
            SettingsSubPage.APPS_AND_LAYOUT -> appsScrollState.scrollTo(0)
            SettingsSubPage.LOCK_BEHAVIOR -> lockBehaviorScrollState.scrollTo(0)
            SettingsSubPage.PERMISSIONS -> permissionsScrollState.scrollTo(0)
        }
    }

    val scrollOffsetProvider = remember(
        activeSubPage,
        hubScrollState,
        widgetScrollState,
        dynamicIslandScrollState,
        appsScrollState,
        lockBehaviorScrollState,
        permissionsScrollState
    ) {
        {
            when (activeSubPage) {
                SettingsSubPage.HUB -> hubScrollState.value.toFloat()
                SettingsSubPage.WIDGET_STUDIO -> widgetScrollState.value.toFloat()
                SettingsSubPage.DYNAMIC_ISLAND, SettingsSubPage.LIVE_PILL -> dynamicIslandScrollState.value.toFloat()
                SettingsSubPage.APPS_AND_LAYOUT -> appsScrollState.value.toFloat()
                SettingsSubPage.LOCK_BEHAVIOR -> lockBehaviorScrollState.value.toFloat()
                SettingsSubPage.PERMISSIONS -> permissionsScrollState.value.toFloat()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding()
    ) {
        ThemeBackdropLayer(
            palette = palette,
            showBottomDecorations = false,
            scrollOffsetProvider = scrollOffsetProvider
        )
        ThemeScenicBackdropOverlay(
            variant = ScenicPageVariant.SETTINGS,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        AnimatedContent(
            targetState = activeSubPage,
            transitionSpec = {
                val enteringSubPage = targetState != SettingsSubPage.HUB
                if (enteringSubPage) {
                    (slideInHorizontally(tween(240)) { it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { -it / 6 } + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(tween(240)) { -it / 5 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(220)) { it / 5 } + fadeOut(tween(180)))
                }
            },
            label = "settings_subpage_transition",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) { page ->
            when (page) {
                SettingsSubPage.HUB -> {
                    val todaySubjectTotals = remember(statsState.sessions, subjectState.subjects) {
                        val todayCal = java.util.Calendar.getInstance()
                        val map = HashMap<String, Long>()
                        for (s in statsState.sessions) {
                            if (!com.example.isSameDay(s.startTime, todayCal)) continue
                            for (seg in FocusStatsRepository.resolveEffectiveSegments(s, subjectState.subjects)) {
                                map[seg.subjectId] = (map[seg.subjectId] ?: 0L) + seg.durationMs
                            }
                        }
                        map
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(hubScrollState)
                            .padding(start = 20.dp, top = 0.dp, end = 20.dp, bottom = 118.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = palette.displayFont,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                color = palette.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val allReady = readyPermissionsCount == totalPermissionsCount
                                val statusTint = if (allReady) palette.success else palette.warning
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(statusTint.copy(alpha = 0.13f), RoundedCornerShape(50))
                                        .border(0.75.dp, statusTint.copy(alpha = 0.35f), RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tap()
                                            activeSubPage = SettingsSubPage.PERMISSIONS
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(statusTint)
                                    )
                                    Text(
                                        text = if (allReady) "Ready" else "$readyPermissionsCount/$totalPermissionsCount",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = statusTint
                                    )
                                }
                                Text(
                                    text = "v$installedVersion",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .then(
                                            if (palette.isLiquidGlass) {
                                                Modifier.focusGlassPanel(shape = RoundedCornerShape(50), palette = palette, elevated = true, showOrnaments = false)
                                            } else {
                                                Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(palette.surfaceElevated.copy(alpha = 0.85f), RoundedCornerShape(50))
                                                    .border(0.85.dp, palette.borderHighlight.copy(alpha = 0.65f), RoundedCornerShape(50))
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                            // 1. APPEARANCE
                            ThemedSettingsSectionCard(title = "APPEARANCE") {
                                CompactThemeStrip(
                                    selectedTheme = settingsState.appTheme,
                                    onSelectTheme = onSelectTheme
                                )
                                ThemedDivider(
                                    palette = palette,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsStudioTile(
                                        icon = Icons.Outlined.Widgets,
                                        title = "Widgets",
                                        subtitle = "Home studio",
                                        badgeText = "6",
                                        onClick = { activeSubPage = SettingsSubPage.WIDGET_STUDIO },
                                        testTag = "settings_nav_widget_studio",
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                                        val totalIslandModules = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) 5 else 4
                                        val enabledIslandCount = listOfNotNull(
                                            settingsState.dynamicIslandCatEnabled,
                                            settingsState.dynamicIslandEssentialAppEnabled,
                                            settingsState.dynamicIslandScheduleWarningEnabled,
                                            settingsState.dynamicIslandCelebrationEnabled,
                                            if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                                                settingsState.dynamicIslandNotificationSummaryEnabled
                                            } else {
                                                null
                                            }
                                        ).count { it }
                                        SettingsStudioTile(
                                            icon = Icons.Outlined.CenterFocusWeak,
                                            title = "Dynamic Island",
                                            subtitle = if (settingsState.dynamicIslandEnabled) {
                                                settingsState.dynamicIslandTheme.displayName
                                            } else {
                                                "Off"
                                            },
                                            badgeText = if (settingsState.dynamicIslandEnabled) "$enabledIslandCount/$totalIslandModules" else "Off",
                                            onClick = { activeSubPage = SettingsSubPage.DYNAMIC_ISLAND },
                                            testTag = "settings_nav_dynamic_island",
                                            modifier = Modifier.weight(1f)
                                        )
                                    } else {
                                        val enabledLivePillCount = listOf(
                                            settingsState.livePillEssentialAppTimerEnabled,
                                            settingsState.livePillScheduleTimerEnabled,
                                            settingsState.livePillScheduleHeadsUpEnabled
                                        ).count { it }
                                        SettingsStudioTile(
                                            icon = Icons.Outlined.CenterFocusWeak,
                                            title = "Live Pill",
                                            subtitle = if (settingsState.livePillEnabled) "Status timer" else "Off",
                                            badgeText = if (settingsState.livePillEnabled) "$enabledLivePillCount/3" else "Off",
                                            onClick = { activeSubPage = SettingsSubPage.LIVE_PILL },
                                            testTag = "settings_nav_live_pill",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // 2. FOCUS
                            ThemedSettingsSectionCard(title = "FOCUS") {
                                val activeSub = subjectState.activeSubject
                                SettingsNavRow(
                                    icon = subjectIconForKey(activeSub.iconKey),
                                    title = "Work & Subjects",
                                    subtitle = "${subjectState.visibleSubjects.size} subjects · Active: ${activeSub.name}",
                                    badgeText = activeSub.name,
                                    badgeColor = Color(activeSub.colorHex),
                                    onClick = { showSubjectsSheet = true },
                                    testTag = "settings_nav_subjects"
                                )
                                ThemedDivider(
                                    palette = palette,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                SettingsNavRow(
                                    icon = Icons.Outlined.Flag,
                                    title = "Daily Focus Goal",
                                    subtitle = "+60 XP/hr · +150 goal bonus",
                                    badgeText = goalFormatted,
                                    onClick = onOpenGoalDialog,
                                    testTag = "settings_daily_goal_row"
                                )
                                ThemedDivider(
                                    palette = palette,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                SettingsNavRow(
                                    icon = Icons.Outlined.Apps,
                                    title = "Allowed Apps",
                                    subtitle = "${settingsState.allowedApps.size} apps",
                                    onClick = { activeSubPage = SettingsSubPage.APPS_AND_LAYOUT },
                                    testTag = "settings_nav_apps_layout"
                                )
                                ThemedDivider(
                                    palette = palette,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                SettingsNavRow(
                                    icon = Icons.Outlined.Tune,
                                    title = "Lock & Quiz Behavior",
                                    subtitle = "${settingsState.quizDifficulty.label} quiz · ${settingsState.appSwitchGraceSeconds}s grace",
                                    onClick = { activeSubPage = SettingsSubPage.LOCK_BEHAVIOR },
                                    testTag = "settings_nav_lock_behavior"
                                )
                            }

                            // 3. PROTECTION / PERMISSIONS
                            ThemedSettingsSectionCard(
                                title = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER || BuildConfig.ENABLE_POWER_GUARD) {
                                    "PROTECTION"
                                } else {
                                    "SYSTEM ACCESS"
                                }
                            ) {
                                if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER || BuildConfig.ENABLE_POWER_GUARD) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                                            ThemedSettingsSwitchRow(
                                                title = "Notification Shield",
                                                subtitle = "Silence alerts while locked (calls & alarms stay on)",
                                                checked = settingsState.blockNotificationsDuringLock,
                                                onCheckedChange = { enabled ->
                                                    FocusSettingsRepository.setBlockNotificationsDuringLock(context, enabled)
                                                },
                                                testTag = "switch_block_notifications"
                                            )

                                            if (blockerState.lastSessionSummary.isNotEmpty()) {
                                                SettingsActionButton(
                                                    text = "View Last Unlock Digest",
                                                    icon = Icons.Outlined.Visibility,
                                                    style = SettingsButtonStyle.SECONDARY,
                                                    onClick = { NotificationBlockerRepository.openLastSummarySheet(context) },
                                                    testTag = "view_unlock_summary_button"
                                                )
                                            }

                                            if (BuildConfig.ENABLE_POWER_GUARD) {
                                                ThemedDivider(palette = palette)
                                            }
                                        }

                                        if (BuildConfig.ENABLE_POWER_GUARD) {
                                            ThemedSettingsSwitchRow(
                                                title = "Power Menu Guard",
                                                subtitle = "Dismisses power & restart dialogs while locked",
                                                checked = settingsState.blockPowerMenuDuringLock,
                                                onCheckedChange = { enabled ->
                                                    FocusSettingsRepository.setBlockPowerMenuDuringLock(context, enabled)
                                                },
                                                testTag = "switch_block_power_menu"
                                            )
                                        }
                                    }

                                    ThemedDivider(
                                        palette = palette,
                                        modifier = Modifier.padding(horizontal = 16.dp)
                                    )
                                }

                                SettingsNavRow(
                                    icon = Icons.Outlined.Shield,
                                    title = "System Permissions",
                                    subtitle = if (BuildConfig.ENABLE_DYNAMIC_ISLAND) {
                                        "Overlay, usage, alarms, notifications & guard"
                                    } else {
                                        "Overlay, usage access, alarms & Live Pill alerts"
                                    },
                                    badgeText = if (readyPermissionsCount == totalPermissionsCount) "All Ready" else "$readyPermissionsCount/$totalPermissionsCount",
                                    badgeColor = if (readyPermissionsCount == totalPermissionsCount) palette.success else palette.primary,
                                    onClick = { activeSubPage = SettingsSubPage.PERMISSIONS },
                                    testTag = "settings_nav_permissions"
                                )
                            }

                            // 4. APP & DATA
                            ThemedSettingsSectionCard(title = "APP & DATA") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SettingsStudioTile(
                                        icon = Icons.Outlined.Restore,
                                        title = "Backup",
                                        subtitle = "Export & restore",
                                        badgeText = null,
                                        onClick = {
                                            if (onOpenBackupRestore != null) {
                                                onOpenBackupRestore()
                                            } else {
                                                showLocalBackupScreen = true
                                            }
                                        },
                                        testTag = "open_backup_restore_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                    SettingsStudioTile(
                                        icon = Icons.Outlined.AutoAwesome,
                                        title = "What's New",
                                        subtitle = "Latest release",
                                        badgeText = "v$installedVersion",
                                        onClick = {
                                            if (onOpenWhatsNew != null) {
                                                onOpenWhatsNew()
                                            } else {
                                                showLocalWhatsNewSheet = true
                                            }
                                        },
                                        testTag = "whats_new_settings_button",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                ThemedDivider(
                                    palette = palette,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                AppUpdatesFooter(
                                    updateUiState = updateUiState,
                                    onCheckForUpdates = onCheckForUpdates,
                                    onOpenUpdateSheet = onOpenUpdateSheet
                                )
                            }
                        }

                    if (showSubjectsSheet) {
                        SubjectQuickPickerSheet(
                            subjects = subjectState.visibleSubjects,
                            activeSubjectId = subjectState.activeSubjectId,
                            todayPerSubjectMs = todaySubjectTotals,
                            onSelectSubject = { sub ->
                                FocusSubjectRepository.selectActiveSubject(context, sub.id)
                                showSubjectsSheet = false
                            },
                            onDismiss = { showSubjectsSheet = false }
                        )
                    }
                }

                SettingsSubPage.WIDGET_STUDIO -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(widgetScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Home Widgets",
                            subtitle = "Preview, style & add to home screen",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp)
                        ) {
                            WidgetStudioSubPage(
                                settingsState = settingsState,
                                xpState = xpState
                            )
                        }
                    }
                }

                SettingsSubPage.DYNAMIC_ISLAND -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(dynamicIslandScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Dynamic Island",
                            subtitle = "Camera cutout, theme & alert modules",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp)
                        ) {
                            DynamicIslandStudioSubPage(
                                settingsState = settingsState,
                                hasOverlayPermission = hasOverlayPermission,
                                onOpenOverlaySettings = onOpenOverlaySettings,
                                onOpenCustomizeScreen = { showDiCalibrationScreen = true }
                            )
                        }
                    }
                }

                SettingsSubPage.LIVE_PILL -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(dynamicIslandScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Live Pill",
                            subtitle = "Android 16 Live Updates & ongoing timers",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp)
                        ) {
                            LivePillStudioSubPage(
                                settingsState = settingsState,
                                onRequestPostNotifications = {
                                    onRequestPostNotifications?.invoke()
                                        ?: LivePillManager.openNotificationPromotionSettings(context)
                                }
                            )
                        }
                    }
                }

                SettingsSubPage.APPS_AND_LAYOUT -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(appsScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Allowed Apps",
                            subtitle = "Choose apps available during focus lock",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            AllowedAppsSection(
                                allowedApps = settingsState.allowedApps,
                                iconCache = if (settingsState.useDefaultAppIcons) fullColorIconCache else iconCache,
                                useDefaultAppIcons = settingsState.useDefaultAppIcons,
                                onToggleDefaultAppIcons = { enabled ->
                                    FocusSettingsRepository.setUseDefaultAppIcons(context, enabled)
                                },
                                onResetDefaults = onResetDefaults,
                                onRemoveApp = onRemoveApp,
                                onOpenAddApp = onOpenAddApp
                            )
                        }
                    }
                }

                SettingsSubPage.LOCK_BEHAVIOR -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(lockBehaviorScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Lock & Quiz",
                            subtitle = "Timer, challenge difficulty & haptics",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp)
                        ) {
                            FocusBehaviorSection(
                                showSessionTimer = settingsState.showSessionTimer,
                                hapticKeypad = settingsState.hapticKeypad,
                                autoClearWrongPin = settingsState.autoClearWrongPin,
                                quizDifficulty = settingsState.quizDifficulty,
                                appSwitchGraceSeconds = settingsState.appSwitchGraceSeconds,
                                onToggleSessionTimer = onToggleSessionTimer,
                                onToggleHapticKeypad = onToggleHapticKeypad,
                                onToggleAutoClearWrongPin = onToggleAutoClearWrongPin,
                                onSelectQuizDifficulty = onSelectQuizDifficulty,
                                onSelectGraceSeconds = onSelectGraceSeconds
                            )
                        }
                    }
                }

                SettingsSubPage.PERMISSIONS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(permissionsScrollState)
                            .padding(bottom = 118.dp)
                    ) {
                        SettingsSubPageHeader(
                            title = "Permissions",
                            subtitle = "$readyPermissionsCount of $totalPermissionsCount active",
                            onBack = { activeSubPage = SettingsSubPage.HUB }
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, top = 4.dp, end = 20.dp)
                        ) {
                            PermissionsSection(
                                hasOverlayPermission = hasOverlayPermission,
                                hasUsagePermission = hasUsagePermission,
                                hasExactAlarmPermission = hasExactAlarmPermission,
                                hasNotificationAccess = hasNotificationAccess,
                                hasAccessibilityGuard = hasAccessibilityGuard,
                                hasPostNotifications = hasPostNotifications,
                                onOpenOverlaySettings = onOpenOverlaySettings,
                                onOpenUsageSettings = onOpenUsageSettings,
                                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                                onOpenNotificationSettings = onOpenNotificationListenerSettings,
                                onOpenAccessibilitySettings = onOpenAccessibilitySettings,
                                onRequestPostNotifications = {
                                    onRequestPostNotifications?.invoke()
                                        ?: LivePillManager.openNotificationPromotionSettings(context)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddAppDialog) {
        AddAllowedAppDialog(
            currentlyAllowed = settingsState.allowedApps,
            useDefaultAppIcons = settingsState.useDefaultAppIcons,
            onAddApps = { apps ->
                view.performKeyTapHaptic()
                FocusSettingsRepository.addAllowedApps(context, apps)
                showAddAppDialog = false
            },
            onDismiss = { showAddAppDialog = false }
        )
    }

    if (showGoalDialog) {
        DailyGoalDialog(
            goalInputText = goalInputText,
            onGoalInputChange = { goalInputText = it },
            onSave = {
                view.performKeyTapHaptic()
                val parsed = goalInputText.toLongOrNull() ?: 240L
                if (parsed > 0) {
                    FocusSettingsRepository.setDailyGoalMinutes(context, parsed)
                }
                showGoalDialog = false
            },
            onDismiss = { showGoalDialog = false }
        )
    }

    if (showLocalWhatsNewSheet) {
        WhatsNewBottomSheet(
            installedVersion = installedVersion,
            onDismiss = { showLocalWhatsNewSheet = false }
        )
    }

    if (showLocalBackupScreen) {
        BackupRestoreScreen(
            onBack = { showLocalBackupScreen = false }
        )
    }

    if (BuildConfig.ENABLE_DYNAMIC_ISLAND && showDiCalibrationScreen) {
        Dialog(
            onDismissRequest = { showDiCalibrationScreen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            DynamicIslandCalibrationScreen(
                settingsState = settingsState,
                onDone = { showDiCalibrationScreen = false }
            )
        }
    }
}

@Composable
private fun SettingsStudioTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badgeText: String?,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberSpringPressScale(interaction, pressedScale = 0.96f)
    val tileShape = remember { RoundedCornerShape(18.dp) }

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (palette.isLiquidGlass) {
                    Modifier.focusGlassPanel(shape = tileShape, palette = palette, elevated = false, showOrnaments = false)
                } else {
                    Modifier
                        .clip(tileShape)
                        .background(
                            color = when {
                                palette.isNothingDot -> palette.surfaceElevated
                                else -> palette.surfaceElevated.copy(alpha = 0.82f)
                            },
                            shape = tileShape
                        )
                        .border(0.85.dp, palette.border, tileShape)
                }
            )
            .clickable(interactionSource = interaction, indication = null) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(palette.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (badgeText != null) {
                Text(
                    text = badgeText,
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary.copy(alpha = 0.13f), RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = palette.displayFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppUpdatesFooter(
    updateUiState: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateSheet: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val pillShape = remember { RoundedCornerShape(50) }
    val isChecking = updateUiState is UpdateUiState.Checking
    val hasUpdate = updateUiState is UpdateUiState.UpdateAvailable

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (updateUiState) {
            is UpdateUiState.UpToDate -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(pillShape)
                        .background(palette.success.copy(alpha = 0.12f), pillShape)
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("latest_version_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = palette.success,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "You are using the latest version",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                }
            }
            is UpdateUiState.Error -> {
                Text(
                    text = updateUiState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = palette.primary
                )
            }
            else -> Unit
        }

        SettingsActionButton(
            text = when {
                isChecking -> "Checking for Updates..."
                hasUpdate -> "View Update (${(updateUiState as UpdateUiState.UpdateAvailable).release.tagName})"
                else -> "Check for Updates"
            },
            icon = Icons.Outlined.Refresh,
            style = if (hasUpdate) SettingsButtonStyle.PRIMARY else SettingsButtonStyle.SECONDARY,
            isLoading = isChecking,
            enabled = !isChecking,
            onClick = {
                if (hasUpdate) onOpenUpdateSheet() else onCheckForUpdates()
            },
            testTag = "check_updates_button"
        )
    }
}

@Composable
private fun AllowedAppsSection(
    allowedApps: List<AllowedApp>,
    iconCache: Map<String, ImageBitmap>,
    useDefaultAppIcons: Boolean,
    onToggleDefaultAppIcons: (Boolean) -> Unit,
    onResetDefaults: () -> Unit,
    onRemoveApp: (String) -> Unit,
    onOpenAddApp: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val iconShape = CircleShape

    ThemedSettingsSectionCard(title = "ALLOWED APPS (${allowedApps.size})") {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                ThemedSettingsSwitchRow(
                    title = "Default app icons",
                    subtitle = "Use original app colors instead of themed icons",
                    checked = useDefaultAppIcons,
                    onCheckedChange = onToggleDefaultAppIcons,
                    testTag = "switch_default_app_icons"
                )
            }
            ThemedDivider(palette = palette)
            if (allowedApps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Strict Lock Mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "No apps allowed during focus sessions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            } else {
                allowedApps.forEachIndexed { index, app ->
                    key(app.id) {
                        val rowHaptics = rememberFocusHaptics()
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value == SwipeToDismissBoxValue.EndToStart) {
                                    rowHaptics.reject()
                                    onRemoveApp(app.id)
                                    true
                                } else {
                                    false
                                }
                            }
                        )

                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromStartToEnd = false,
                            enableDismissFromEndToStart = true,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(palette.primaryContainer)
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Remove",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.primary
                                        )
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove ${app.label}",
                                            tint = palette.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (palette.isLiquidGlass) palette.modalSurface else palette.surface)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AllowedAppIconBadge(
                                    app = app,
                                    tint = palette.primary,
                                    badgeBackground = palette.surfaceElevated,
                                    iconSize = 18.dp,
                                    containerSize = 36.dp,
                                    shape = iconShape,
                                    preloadedIcon = iconCache[FocusSettingsRepository.iconCacheKey(app.packageName, palette.theme, useDefaultAppIcons)],
                                    loadIfMissing = true,
                                    useDefaultAppIcons = useDefaultAppIcons
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (app.isPreset) "Essential · Swipe to remove" else app.packageName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontSize = 11.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveApp(app.id) },
                                    modifier = Modifier.testTag("remove_app_${app.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Remove ${app.label}",
                                        tint = palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        if (index < allowedApps.lastIndex) {
                            ThemedDivider(
                                palette = palette,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }

            ThemedDivider(palette = palette)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingsActionButton(
                    text = "Add Allowed App",
                    icon = Icons.Outlined.Add,
                    style = SettingsButtonStyle.PRIMARY,
                    onClick = onOpenAddApp,
                    testTag = "add_allowed_app_button"
                )
                SettingsActionButton(
                    text = "Reset to Defaults",
                    icon = Icons.Outlined.RestartAlt,
                    style = SettingsButtonStyle.SECONDARY,
                    onClick = onResetDefaults,
                    testTag = "reset_apps_button"
                )
            }
        }
    }
}

@Composable
private fun FocusBehaviorSection(
    showSessionTimer: Boolean,
    hapticKeypad: Boolean,
    autoClearWrongPin: Boolean,
    quizDifficulty: QuizDifficulty,
    appSwitchGraceSeconds: Int,
    onToggleSessionTimer: (Boolean) -> Unit,
    onToggleHapticKeypad: (Boolean) -> Unit,
    onToggleAutoClearWrongPin: (Boolean) -> Unit,
    onSelectQuizDifficulty: (QuizDifficulty) -> Unit,
    onSelectGraceSeconds: (Int) -> Unit
) {
    val palette = LocalFocusTheme.current

    ThemedSettingsSectionCard(title = "LOCK & QUIZ BEHAVIOR") {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ThemedSettingsSwitchRow(
                title = "Live Session Timer",
                subtitle = "Show elapsed focus time on the lock screen",
                checked = showSessionTimer,
                onCheckedChange = onToggleSessionTimer,
                testTag = "switch_session_timer"
            )

            ThemedDivider(palette = palette)

            ThemedSettingsSwitchRow(
                title = "Keypad Haptics",
                subtitle = "Subtle tactile pulse during unlock questions",
                checked = hapticKeypad,
                onCheckedChange = onToggleHapticKeypad,
                testTag = "switch_haptic_keypad"
            )

            ThemedDivider(palette = palette)

            ThemedSettingsSwitchRow(
                title = "Auto-Clear Wrong Answer",
                subtitle = "Clear input automatically after a mistake",
                checked = autoClearWrongPin,
                onCheckedChange = onToggleAutoClearWrongPin,
                testTag = "switch_auto_clear_pin"
            )

            ThemedDivider(palette = palette)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = "Question Difficulty",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 14.5.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = quizDifficulty.description,
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                val difficultyOptions = remember {
                    listOf(
                        QuizDifficulty.EASY,
                        QuizDifficulty.DEFAULT,
                        QuizDifficulty.HARD
                    )
                }
                val difficultySegments = remember {
                    listOf(
                        ElasticPillSegment(QuizDifficulty.EASY.label),
                        ElasticPillSegment(QuizDifficulty.DEFAULT.label),
                        ElasticPillSegment(QuizDifficulty.HARD.label)
                    )
                }
                ElasticMorphingSegmentedPill(
                    segments = difficultySegments,
                    selectedIndex = difficultyOptions.indexOf(quizDifficulty).takeIf { it >= 0 } ?: 1,
                    onSelectIndex = { idx ->
                        difficultyOptions.getOrNull(idx)?.let(onSelectQuizDifficulty)
                    },
                    height = 42.dp,
                    fontSize = 13.sp,
                    useElevatedContainer = true,
                    modifier = Modifier.testTag("quiz_difficulty_selector")
                )
            }

            ThemedDivider(palette = palette)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(
                        text = "App Launch Grace Period",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 14.5.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Delay before re-locking if you leave an allowed app",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                val graceOptions = remember { listOf(1, 2, 3, 5) }
                val graceSegments = remember {
                    listOf(
                        ElasticPillSegment("1s"),
                        ElasticPillSegment("2s"),
                        ElasticPillSegment("3s"),
                        ElasticPillSegment("5s")
                    )
                }
                ElasticMorphingSegmentedPill(
                    segments = graceSegments,
                    selectedIndex = graceOptions.indexOf(appSwitchGraceSeconds).coerceAtLeast(0),
                    onSelectIndex = { idx ->
                        graceOptions.getOrNull(idx)?.let(onSelectGraceSeconds)
                    },
                    height = 42.dp,
                    fontSize = 13.sp,
                    useElevatedContainer = true
                )
            }
        }
    }
}

@Composable
private fun PermissionsSection(
    hasOverlayPermission: Boolean,
    hasUsagePermission: Boolean,
    hasExactAlarmPermission: Boolean,
    hasNotificationAccess: Boolean,
    hasAccessibilityGuard: Boolean,
    hasPostNotifications: Boolean,
    onOpenOverlaySettings: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onRequestPostNotifications: () -> Unit
) {
    val palette = LocalFocusTheme.current
    ThemedSettingsSectionCard(title = "SYSTEM ACCESS") {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PermissionStatusRow(
                title = "Display Over Other Apps",
                subtitle = "Required to show the focus lock screen",
                granted = hasOverlayPermission,
                onClick = onOpenOverlaySettings
            )
            ThemedDivider(palette = palette)
            PermissionStatusRow(
                title = "Usage Access Monitoring",
                subtitle = "Detects switching away from allowed apps",
                granted = hasUsagePermission,
                onClick = onOpenUsageSettings
            )
            ThemedDivider(palette = palette)
            PermissionStatusRow(
                title = "Alarms & Reminders",
                subtitle = "Starts scheduled locks on the exact minute",
                granted = hasExactAlarmPermission,
                onClick = onOpenExactAlarmSettings
            )
            if (BuildConfig.ENABLE_LIVE_PILL) {
                ThemedDivider(palette = palette)
                PermissionStatusRow(
                    title = "Live Pill Notifications",
                    subtitle = "Shows Android 16 Live Updates & ongoing focus timers",
                    granted = hasPostNotifications,
                    onClick = onRequestPostNotifications
                )
            }
            if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                ThemedDivider(palette = palette)
                PermissionStatusRow(
                    title = "Notification Listener Access",
                    subtitle = "Powers Notification Shield while locked",
                    granted = hasNotificationAccess,
                    onClick = onOpenNotificationSettings
                )
            }
            if (BuildConfig.ENABLE_POWER_GUARD) {
                ThemedDivider(palette = palette)
                PermissionStatusRow(
                    title = "Accessibility Power Guard",
                    subtitle = "Blocks power & restart dialogs during focus",
                    granted = hasAccessibilityGuard,
                    onClick = onOpenAccessibilitySettings
                )
            }
            if (BuildConfig.ENABLE_POWER_GUARD || BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                ThemedDivider(palette = palette)
                RestrictedSettingsVisualGuideCard(
                    defaultExpanded = !hasNotificationAccess || !hasAccessibilityGuard,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyGoalDialog(
    goalInputText: String,
    onGoalInputChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val view = LocalView.current
    val chipShape = remember { RoundedCornerShape(50) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = palette.modalSurface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        modifier = Modifier.obsidianGlassRim(RoundedCornerShape(28.dp), palette, elevated = true),
        title = { Text("Daily Focus Goal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Pick a daily target or enter custom minutes.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..12).forEach { hours ->
                        val minutes = hours * 60L
                        val isChosen = goalInputText == minutes.toString()
                        val chipBg = if (isChosen) palette.primary else palette.modalSurfaceElevated
                        val chipFg = if (isChosen) palette.onPrimary else palette.textPrimary
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(chipShape)
                                .background(
                                    color = chipBg,
                                    shape = chipShape
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = if (isChosen) chipBg else palette.border,
                                    shape = chipShape
                                )
                                .clickable {
                                    view.performClockTickHaptic()
                                    onGoalInputChange(minutes.toString())
                                }
                                .padding(horizontal = 14.dp)
                                .testTag("goal_hour_${hours}h"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${hours}h",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = chipFg
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = goalInputText,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() } && newValue.length <= 4) {
                            onGoalInputChange(newValue)
                        }
                    },
                    label = { Text("Minutes") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.borderHighlight,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLabelColor = palette.primary,
                        unfocusedLabelColor = palette.textSecondary,
                        cursorColor = palette.primary,
                        focusedContainerColor = palette.modalSurfaceElevated,
                        unfocusedContainerColor = palette.modalSurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "+60 XP/hr · +150 XP goal bonus · -100 XP missed · -300 XP early unlock",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = palette.textSecondary.copy(alpha = 0.85f)
                )
            }
        },
        confirmButton = {
            SettingsActionButton(
                text = "Save Goal",
                style = SettingsButtonStyle.PRIMARY,
                onClick = onSave,
                modifier = Modifier.width(126.dp)
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val pillShape = remember { RoundedCornerShape(50) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = if (granted) palette.success else palette.primary
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
            }
        }
        Text(
            text = if (granted) "Active" else "Enable",
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (granted) palette.success else palette.primary,
            modifier = Modifier
                .clip(pillShape)
                .background(
                    color = if (granted) palette.success.copy(alpha = 0.14f) else palette.primaryContainer,
                    shape = pillShape
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun AddAllowedAppDialog(
    currentlyAllowed: List<AllowedApp>,
    useDefaultAppIcons: Boolean,
    onAddApps: (List<AllowedApp>) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalFocusTheme.current
    val context = LocalContext.current
    val haptics = rememberFocusHaptics()
    var searchQuery by remember { mutableStateOf("") }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var selectedApps by remember { mutableStateOf<Map<String, AllowedApp>>(emptyMap()) }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        installedApps = FocusSettingsRepository.loadLaunchableApps(context)
        isLoadingApps = false
    }

    val existingPackages = remember(currentlyAllowed) {
        currentlyAllowed.map { it.packageName }.toSet()
    }

    val missingPresets = remember(currentlyAllowed) {
        FocusSettingsRepository.DEFAULT_ALLOWED_APPS.filter { it.packageName !in existingPackages }
    }

    val filteredInstalled = remember(installedApps, existingPackages, searchQuery) {
        installedApps.filter { app ->
            app.packageName !in existingPackages &&
                (searchQuery.isBlank() ||
                    app.label.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true))
        }
    }

    fun toggleSelection(app: AllowedApp) {
        haptics.tick()
        selectedApps = if (selectedApps.containsKey(app.packageName)) {
            selectedApps - app.packageName
        } else {
            selectedApps + (app.packageName to app)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = palette.modalSurface,
        titleContentColor = palette.textPrimary,
        textContentColor = palette.textSecondary,
        modifier = Modifier.obsidianGlassRim(RoundedCornerShape(28.dp), palette, elevated = true),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add Allowed Apps", fontWeight = FontWeight.Bold)
                if (selectedApps.isNotEmpty()) {
                    Text(
                        text = "${selectedApps.size} selected",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.primaryContainer)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search installed apps...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.primary,
                        unfocusedBorderColor = palette.borderHighlight,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        focusedLeadingIconColor = palette.primary,
                        unfocusedLeadingIconColor = palette.textSecondary,
                        cursorColor = palette.primary,
                        focusedContainerColor = palette.modalSurfaceElevated,
                        unfocusedContainerColor = palette.modalSurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (isLoadingApps) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 2.5.dp,
                            color = palette.primary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (missingPresets.isNotEmpty() && searchQuery.isBlank()) {
                            item(key = "presets_header", contentType = "dialog_header") {
                                Text(
                                    text = "BUILT-IN ESSENTIALS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                            items(
                                items = missingPresets,
                                key = { it.id },
                                contentType = { "preset_row" }
                            ) { preset ->
                                val isSelected = selectedApps.containsKey(preset.packageName)
                                val rowShape = RoundedCornerShape(20.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(
                                            if (isSelected) palette.primary.copy(alpha = 0.14f)
                                            else palette.modalSurfaceElevated,
                                            rowShape
                                        )
                                        .border(
                                            width = if (isSelected) 1.dp else 0.65.dp,
                                            color = if (isSelected) palette.primary else palette.border.copy(alpha = 0.55f),
                                            shape = rowShape
                                        )
                                        .clickable { toggleSelection(preset) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("add_app_row_${preset.packageName}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AllowedAppIconBadge(
                                        app = preset,
                                        tint = palette.primary,
                                        badgeBackground = palette.primaryContainer,
                                        iconSize = 18.dp,
                                        containerSize = 34.dp,
                                        shape = CircleShape,
                                        loadIfMissing = false,
                                        useDefaultAppIcons = useDefaultAppIcons
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 14.sp,
                                            color = palette.textPrimary
                                        )
                                        Text(
                                            text = "Quick essential preset",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) palette.primary else Color.Transparent,
                                                CircleShape
                                            )
                                            .border(
                                                width = 1.25.dp,
                                                color = if (isSelected) palette.primary else palette.borderHighlight,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = "Selected ${preset.label}",
                                                tint = palette.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (filteredInstalled.isNotEmpty()) {
                            item(key = "installed_apps_header", contentType = "dialog_header") {
                                Text(
                                    text = "INSTALLED APPS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                            items(
                                items = filteredInstalled,
                                key = { it.packageName },
                                contentType = { "installed_app_row" }
                            ) { info ->
                                val previewAllowedApp = remember(info) {
                                    AllowedApp(
                                        id = "pkg_${info.packageName}",
                                        label = info.label,
                                        packageName = info.packageName,
                                        isPreset = false
                                    )
                                }
                                val isSelected = selectedApps.containsKey(info.packageName)
                                val rowShape = RoundedCornerShape(20.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(rowShape)
                                        .background(
                                            if (isSelected) palette.primary.copy(alpha = 0.14f)
                                            else palette.modalSurfaceElevated,
                                            rowShape
                                        )
                                        .border(
                                            width = if (isSelected) 1.dp else 0.65.dp,
                                            color = if (isSelected) palette.primary else palette.border.copy(alpha = 0.55f),
                                            shape = rowShape
                                        )
                                        .clickable { toggleSelection(previewAllowedApp) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp)
                                        .testTag("add_app_row_${info.packageName}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AllowedAppIconBadge(
                                        app = previewAllowedApp,
                                        tint = palette.primary,
                                        badgeBackground = palette.modalSurface,
                                        iconSize = 18.dp,
                                        containerSize = 34.dp,
                                        shape = CircleShape,
                                        loadIfMissing = true,
                                        useDefaultAppIcons = useDefaultAppIcons
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = info.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 14.sp,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = info.packageName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontSize = 11.sp,
                                            color = palette.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) palette.primary else Color.Transparent,
                                                CircleShape
                                            )
                                            .border(
                                                width = 1.25.dp,
                                                color = if (isSelected) palette.primary else palette.borderHighlight,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Outlined.Check,
                                                contentDescription = "Selected ${info.label}",
                                                tint = palette.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (missingPresets.isEmpty()) {
                            item(key = "no_matching_apps") {
                                Text(
                                    text = "No matching apps available to add.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            SettingsActionButton(
                text = "Add (${selectedApps.size})",
                style = SettingsButtonStyle.PRIMARY,
                enabled = selectedApps.isNotEmpty(),
                onClick = {
                    haptics.confirm()
                    onAddApps(selectedApps.values.toList())
                },
                modifier = Modifier.width(126.dp),
                testTag = "confirm_add_allowed_apps_button"
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_add_allowed_apps_button")
            ) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    )
}
