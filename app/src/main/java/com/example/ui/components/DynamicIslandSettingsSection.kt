package com.example.ui.components

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.DynamicIslandManager
import com.example.service.FocusPowerBlockerAccessibilityService
import com.example.ui.theme.DotGothic16
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlin.math.roundToInt

@Composable
fun DynamicIslandStudioSubPage(
    settingsState: FocusSettingsState,
    hasOverlayPermission: Boolean,
    onOpenOverlaySettings: () -> Unit,
    onOpenCustomizeScreen: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val islandUiState by DynamicIslandManager.uiState.collectAsState()
    val isA11yConnected by FocusPowerBlockerAccessibilityService.isConnectedFlow.collectAsState()
    var isA11yEnabledInSettings by remember {
        mutableStateOf(FocusPowerBlockerAccessibilityService.isPowerBlockerAccessibilityEnabled(context))
    }
    val isA11yReady = isA11yConnected || isA11yEnabledInSettings
    val canShowOverlay = hasOverlayPermission || isA11yReady
    val masterEnabled = settingsState.dynamicIslandEnabled
    val isLivePreviewActive = islandUiState.settingsPreviewActive
    var expandedTipKey by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isA11yEnabledInSettings =
                    FocusPowerBlockerAccessibilityService.isPowerBlockerAccessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            DynamicIslandManager.hideSettingsPreview(context)
        }
    }

    fun toggleTip(key: String) {
        haptics.tick()
        expandedTipKey = if (expandedTipKey == key) null else key
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Master Dynamic Island Toggle
        val masterShape = remember { RoundedCornerShape(24.dp) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusGlassPanel(shape = masterShape, palette = palette)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (masterEnabled) palette.primaryContainer else palette.surfaceElevated
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusWeak,
                            contentDescription = null,
                            tint = if (masterEnabled) palette.primary else palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Dynamic Island",
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (masterEnabled) palette.primaryContainer else palette.surfaceElevated
                    ) {
                        Text(
                            text = if (masterEnabled) "ON" else "OFF",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (masterEnabled) palette.primary else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    InfoTipIconButton(
                        expanded = expandedTipKey == "master",
                        contentDescription = "About Dynamic Island",
                        onClick = { toggleTip("master") }
                    )
                }

                Switch(
                    checked = masterEnabled,
                    onCheckedChange = { enabled ->
                        haptics.toggle(enabled)
                        FocusSettingsRepository.setDynamicIslandEnabled(context, enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onPrimary,
                        checkedTrackColor = palette.primary,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.surfaceElevated,
                        uncheckedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("switch_di_master")
                )
            }

            ExpandableInfoTip(
                visible = expandedTipKey == "master",
                text = if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                    "Turn off to disable all Focus Lock islands at once. Missed alerts fall back to the in-app popup and essential apps use the floating return button."
                } else {
                    "Turn off to disable all Focus Lock islands at once. Essential apps fall back to the floating return button."
                }
            )
        }

        // 2. Island Style (Dot vs Material You)
        ThemedSettingsSectionCard(
            title = "ISLAND STYLE",
            trailingAction = {
                InfoTipIconButton(
                    expanded = expandedTipKey == "theme",
                    contentDescription = "About Island Style",
                    onClick = { toggleTip("theme") }
                )
            }
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DynamicIslandThemeOptionCard(
                        theme = DynamicIslandTheme.DOT,
                        selected = settingsState.dynamicIslandTheme == DynamicIslandTheme.DOT,
                        enabled = masterEnabled,
                        onSelect = {
                            haptics.segment()
                            FocusSettingsRepository.setDynamicIslandTheme(context, DynamicIslandTheme.DOT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DynamicIslandThemeOptionCard(
                        theme = DynamicIslandTheme.MATERIAL_YOU,
                        selected = settingsState.dynamicIslandTheme == DynamicIslandTheme.MATERIAL_YOU,
                        enabled = masterEnabled,
                        onSelect = {
                            haptics.segment()
                            FocusSettingsRepository.setDynamicIslandTheme(context, DynamicIslandTheme.MATERIAL_YOU)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                ExpandableInfoTip(
                    visible = expandedTipKey == "theme",
                    text = "Dot uses dotted LED icons and pixel digits on pure black; Material You matches your phone's dynamic wallpaper colors."
                )
            }
        }

        // 3. Direct Customize Button + Show Live Preview directly underneath
        ThemedSettingsSectionCard(title = "SETUP & ALIGNMENT") {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!hasOverlayPermission) {
                    SettingsActionButton(
                        text = "Allow Display Over Apps",
                        icon = Icons.Outlined.Layers,
                        style = SettingsButtonStyle.PRIMARY,
                        enabled = masterEnabled,
                        onClick = onOpenOverlaySettings,
                        testTag = "di_grant_overlay_button"
                    )
                }

                if (!isA11yReady) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SettingsActionButton(
                            text = "Enable Cutout Taps",
                            icon = Icons.Outlined.TouchApp,
                            style = SettingsButtonStyle.SECONDARY,
                            enabled = masterEnabled,
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }
                            },
                            testTag = "di_enable_accessibility_button"
                        )
                        Text(
                            text = "Turn on Focus Lock in Accessibility so center & cutout taps stay priority even alongside other Dynamic Island apps.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                // Direct Customize button -> launches full-screen pure white calibration screen
                SettingsActionButton(
                    text = "Customize Position & Size",
                    icon = Icons.Outlined.Tune,
                    style = SettingsButtonStyle.PRIMARY,
                    enabled = masterEnabled && canShowOverlay,
                    onClick = {
                        haptics.tap()
                        DynamicIslandManager.hideSettingsPreview(context)
                        onOpenCustomizeScreen()
                    },
                    testTag = "di_customize_button"
                )

                // Show Live Preview sits directly underneath Customize
                SettingsActionButton(
                    text = if (isLivePreviewActive) "Hide Live Preview" else "Show Live Preview",
                    icon = if (isLivePreviewActive) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    style = if (isLivePreviewActive) SettingsButtonStyle.PRIMARY else SettingsButtonStyle.SECONDARY,
                    enabled = masterEnabled && canShowOverlay,
                    onClick = {
                        haptics.tap()
                        if (isLivePreviewActive) {
                            DynamicIslandManager.hideSettingsPreview(context)
                        } else {
                            DynamicIslandManager.showSettingsPreview(context)
                        }
                    },
                    testTag = "di_live_preview_toggle"
                )
            }
        }

        // 4. Individual Islands with clean everyday names
        ThemedSettingsSectionCard(title = "ISLANDS") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Island 1: Focus Cat (NEW — ON by default)
                MinimalModuleToggleRow(
                    title = "Focus Cat",
                    checked = settingsState.dynamicIslandCatEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_cat",
                    tipText = "A live Ginger Tabby companion on Focus Lock & Unlock Quiz. Tap to pet for purr vibrations, tap Feed to drop a bowl of food and watch it eat, and see it swat blocked alerts away.",
                    onToggleTip = { toggleTip("mod_cat") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandCatEnabled(context, enabled)
                    },
                    testTag = "switch_di_focus_cat"
                )

                ThemedDivider(palette = palette)

                // Island 2: Quick Return (formerly Essential App Mode)
                MinimalModuleToggleRow(
                    title = "Quick Return",
                    checked = settingsState.dynamicIslandEssentialAppEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_essential",
                    tipText = "Shows your live focus timer while inside an allowed app. Tap to expand your watchful Focus Cat with a Return to Focus Lock button.",
                    onToggleTip = { toggleTip("mod_essential") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandEssentialAppEnabled(context, enabled)
                        if (!enabled) {
                            DynamicIslandManager.hideEssentialAppMode(context)
                        }
                    },
                    testTag = "switch_di_essential"
                )

                ThemedDivider(palette = palette)

                // Island 3: Session Heads-Up (formerly Schedule Warning)
                val warningMins = settingsState.dynamicIslandScheduleWarningMinutes
                MinimalModuleToggleRow(
                    title = "Session Heads-Up",
                    valueChip = if (settingsState.dynamicIslandScheduleWarningEnabled) "${warningMins}m" else null,
                    checked = settingsState.dynamicIslandScheduleWarningEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_schedule",
                    tipText = "Shows a countdown before a scheduled lock begins. Swipe down to start early or delay that session once by 10 minutes.",
                    onToggleTip = { toggleTip("mod_schedule") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandScheduleWarningEnabled(context, enabled)
                    },
                    testTag = "switch_di_schedule_warning"
                )

                AnimatedVisibility(
                    visible = settingsState.dynamicIslandScheduleWarningEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(1, 2, 5, 10, 15, 30).forEach { mins ->
                                val selected = warningMins == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) palette.primary else palette.surfaceElevated.copy(alpha = 0.85f)
                                        )
                                        .border(
                                            width = 0.75.dp,
                                            color = if (selected) palette.primary else palette.border,
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable(enabled = masterEnabled) {
                                            haptics.tick()
                                            FocusSettingsRepository.setDynamicIslandScheduleWarningMinutes(context, mins)
                                        }
                                        .testTag("di_schedule_warning_min_$mins"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) palette.onPrimary else palette.textSecondary
                                    )
                                }
                            }
                        }

                        var lastWarningMin by remember { mutableIntStateOf(warningMins) }
                        Slider(
                            value = warningMins.toFloat(),
                            enabled = masterEnabled,
                            onValueChange = { raw ->
                                val mins = raw.roundToInt().coerceIn(
                                    FocusSettingsRepository.MIN_DI_SCHEDULE_WARNING_MIN,
                                    FocusSettingsRepository.MAX_DI_SCHEDULE_WARNING_MIN
                                )
                                if (mins != lastWarningMin) {
                                    lastWarningMin = mins
                                    haptics.tick()
                                }
                                FocusSettingsRepository.setDynamicIslandScheduleWarningMinutes(context, mins)
                            },
                            valueRange = FocusSettingsRepository.MIN_DI_SCHEDULE_WARNING_MIN.toFloat()..
                                FocusSettingsRepository.MAX_DI_SCHEDULE_WARNING_MIN.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primary,
                                activeTrackColor = palette.primary,
                                inactiveTrackColor = palette.borderHighlight
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .testTag("di_schedule_warning_slider")
                        )
                    }
                }

                ThemedDivider(palette = palette)

                // Island 4: Focus Wins (formerly Milestone Celebrations)
                val staySec = settingsState.dynamicIslandCelebrationDurationSec
                MinimalModuleToggleRow(
                    title = "Focus Wins",
                    valueChip = if (settingsState.dynamicIslandCelebrationEnabled) "${staySec}s" else null,
                    checked = settingsState.dynamicIslandCelebrationEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_celebration",
                    tipText = "Celebrates your streaks, daily goals, and rank-ups once you finish and unlock your phone.",
                    onToggleTip = { toggleTip("mod_celebration") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandCelebrationEnabled(context, enabled)
                    },
                    testTag = "switch_di_celebration"
                )

                AnimatedVisibility(
                    visible = settingsState.dynamicIslandCelebrationEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(3, 5, 8, 12, 15).forEach { sec ->
                            val selected = staySec == sec
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) palette.primary else palette.surfaceElevated.copy(alpha = 0.85f)
                                    )
                                    .border(
                                        width = 0.75.dp,
                                        color = if (selected) palette.primary else palette.border,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable(enabled = masterEnabled) {
                                        haptics.tick()
                                        FocusSettingsRepository.setDynamicIslandCelebrationDurationSec(context, sec)
                                    }
                                    .testTag("di_celebration_sec_$sec"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${sec}s",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) palette.onPrimary else palette.textSecondary
                                )
                            }
                        }
                    }
                }

                if (BuildConfig.ENABLE_NOTIFICATION_BLOCKER) {
                    ThemedDivider(palette = palette)

                    // Island 5: Missed Alerts (formerly Notification Summary)
                    MinimalModuleToggleRow(
                        title = "Missed Alerts",
                        checked = settingsState.dynamicIslandNotificationSummaryEnabled,
                        enabled = masterEnabled,
                        tipExpanded = expandedTipKey == "mod_notif",
                        tipText = "Holds your silenced notifications in the island after a session instead of popping up in-app. Swipe down to review and tap OK to clear.",
                        onToggleTip = { toggleTip("mod_notif") },
                        onCheckedChange = { enabled ->
                            FocusSettingsRepository.setDynamicIslandNotificationSummaryEnabled(context, enabled)
                            DynamicIslandManager.onNotificationSummarySettingChanged(context, enabled)
                        },
                        testTag = "switch_di_notif_summary"
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoTipIconButton(
    expanded: Boolean,
    contentDescription: String,
    onClick: () -> Unit
) {
    val palette = LocalFocusTheme.current
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(if (expanded) palette.primaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = contentDescription,
            tint = if (expanded) palette.primary else palette.textSecondary.copy(alpha = 0.75f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun ExpandableInfoTip(
    visible: Boolean,
    text: String
) {
    val palette = LocalFocusTheme.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 11.5.sp,
            lineHeight = 16.sp,
            color = palette.textSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceElevated.copy(alpha = 0.72f))
                .border(0.75.dp, palette.border.copy(alpha = 0.75f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun MinimalModuleToggleRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    tipExpanded: Boolean,
    tipText: String,
    onToggleTip: () -> Unit,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    valueChip: String? = null
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val titleColor = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.55f)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (valueChip != null) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = valueChip,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.primaryContainer)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                InfoTipIconButton(
                    expanded = tipExpanded,
                    contentDescription = "Info about $title",
                    onClick = onToggleTip
                )
            }

            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = { next ->
                    haptics.toggle(next)
                    onCheckedChange(next)
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary,
                    uncheckedThumbColor = palette.textSecondary,
                    uncheckedTrackColor = palette.surfaceElevated,
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag(testTag)
            )
        }

        ExpandableInfoTip(visible = tipExpanded, text = tipText)
    }
}

@Composable
fun DynamicIslandThemeOptionCard(
    theme: DynamicIslandTheme,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val isDot = theme == DynamicIslandTheme.DOT
    val borderColor by animateColorAsState(
        targetValue = if (selected && enabled) palette.primary else palette.border.copy(alpha = 0.85f),
        label = "di_theme_border"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected && enabled) palette.primaryContainer.copy(alpha = 0.55f) else palette.surfaceElevated.copy(alpha = 0.72f),
        label = "di_theme_bg"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(width = if (selected) 1.5.dp else 0.85.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .clickable(enabled = enabled, onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("di_theme_${theme.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mini pill preview demonstrating genuine Dot vs Material You look
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(50))
                .background(if (isDot) Color.Black else Color(0xFF101624))
                .border(
                    width = 0.8.dp,
                    color = if (isDot) Color(0x55FF3342) else palette.primary.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isDot) {
                    DotMatrixGlyphIcon(
                        glyph = DotMatrixGlyph.LOCK,
                        tint = Color(0xFFFF3342),
                        contentDescription = null,
                        unlitAlpha = 0f,
                        modifier = Modifier.size(11.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                }
                Text(
                    text = "05:00",
                    fontFamily = if (isDot) DotGothic16 else JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = theme.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Selected",
                    tint = palette.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
