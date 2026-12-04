package com.example.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.LivePillManager
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme

/**
 * Minimal Live Pill studio for the Standard APK powered by Android 16 (API 36) Live Updates.
 * Matches DynamicIslandStudioSubPage with collapsed-by-default expandable (i) info tips.
 */
@Composable
fun LivePillStudioSubPage(
    settingsState: FocusSettingsState,
    onRequestPostNotifications: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasNotifPermission by remember {
        mutableStateOf(LivePillManager.hasNotificationPermission(context))
    }
    var canPostPromoted by remember {
        mutableStateOf(LivePillManager.canPostPromotedLiveUpdates(context))
    }
    var expandedTipKey by remember { mutableStateOf<String?>(null) }

    fun toggleTip(key: String) {
        haptics.tick()
        expandedTipKey = if (expandedTipKey == key) null else key
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = LivePillManager.hasNotificationPermission(context)
                canPostPromoted = LivePillManager.canPostPromotedLiveUpdates(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val masterEnabled = settingsState.livePillEnabled
    val isAndroid16Plus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA
    val isReady = hasNotifPermission && (!isAndroid16Plus || canPostPromoted)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_pill_studio_page"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Master Live Pill Toggle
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
                        text = "Live Pill",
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
                    LivePillInfoButton(
                        expanded = expandedTipKey == "master",
                        contentDescription = "About Live Pill",
                        onClick = { toggleTip("master") }
                    )
                }

                Switch(
                    checked = masterEnabled,
                    onCheckedChange = { enabled ->
                        haptics.toggle(enabled)
                        FocusSettingsRepository.setLivePillEnabled(context, enabled)
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onPrimary,
                        checkedTrackColor = palette.primary,
                        uncheckedThumbColor = palette.textSecondary,
                        uncheckedTrackColor = palette.surfaceElevated,
                        uncheckedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("switch_live_pill_master")
                )
            }

            LivePillExpandableTip(
                visible = expandedTipKey == "master",
                text = if (isAndroid16Plus) {
                    "Shows Android 16 Promoted Ongoing status-bar pills & lock-screen timers without requiring Accessibility or Display Overlays."
                } else {
                    "Shows silent ongoing progress notifications for focus timers (Android 16+ promotes these to a native status-bar Live Pill)."
                }
            )
        }

        // 2. Compact Android 16 Live Update Status Card
        ThemedSettingsSectionCard(
            title = "ANDROID 16 LIVE UPDATES",
            trailingAction = {
                LivePillInfoButton(
                    expanded = expandedTipKey == "status",
                    contentDescription = "About Live Updates access",
                    onClick = { toggleTip("status") }
                )
            }
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            !hasNotifPermission -> "Notifications off"
                            isAndroid16Plus && canPostPromoted -> "Promoted pill active"
                            isAndroid16Plus -> "Promoted pill blocked"
                            else -> "Standard timer pill"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isReady) palette.success.copy(alpha = 0.14f) else palette.primaryContainer
                    ) {
                        Text(
                            text = if (isReady) "READY" else "SETUP",
                            fontFamily = JetBrainsMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isReady) palette.success else palette.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                LivePillExpandableTip(
                    visible = expandedTipKey == "status",
                    text = when {
                        !hasNotifPermission ->
                            "Grant Notification access so FocusLock can post silent Live Pill timers in your status bar."
                        isAndroid16Plus ->
                            "FocusLock uses Android 16 Promoted Ongoing notifications with ProgressStyle. You can manage promotion access in system notification settings."
                        else ->
                            "On Android 15 and below, Live Pill appears as a silent ongoing progress notification."
                    }
                )

                if (!hasNotifPermission) {
                    SettingsActionButton(
                        text = "Allow Notifications",
                        icon = Icons.Outlined.NotificationsActive,
                        style = SettingsButtonStyle.PRIMARY,
                        onClick = onRequestPostNotifications,
                        testTag = "lp_grant_notif_button"
                    )
                } else if (isAndroid16Plus && !canPostPromoted) {
                    SettingsActionButton(
                        text = "Allow Live Updates in Settings",
                        icon = Icons.Outlined.NotificationsActive,
                        style = SettingsButtonStyle.PRIMARY,
                        onClick = { LivePillManager.openNotificationPromotionSettings(context) },
                        testTag = "lp_promotion_settings_button"
                    )
                }
            }
        }

        // 3. Minimal Live Pill Triggers Card
        ThemedSettingsSectionCard(title = "PILL TRIGGERS") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LivePillMinimalToggleRow(
                    title = "Essential App Timer",
                    checked = settingsState.livePillEssentialAppTimerEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_essential",
                    tipText = "Shows your live focus timer in the status bar pill while using an allowed app, with a one-tap Return to Lock action.",
                    onToggleTip = { toggleTip("mod_essential") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillEssentialAppTimerEnabled(context, enabled)
                    },
                    testTag = "switch_lp_essential_timer"
                )

                ThemedDivider(palette = palette)

                LivePillMinimalToggleRow(
                    title = "Scheduled Lock Timer",
                    checked = settingsState.livePillScheduleTimerEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_schedule",
                    tipText = "Displays a live countdown progress pill in your status bar and lock screen while a scheduled session is active.",
                    onToggleTip = { toggleTip("mod_schedule") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillScheduleTimerEnabled(context, enabled)
                    },
                    testTag = "switch_lp_schedule_timer"
                )

                ThemedDivider(palette = palette)

                val warningMins = settingsState.dynamicIslandScheduleWarningMinutes
                LivePillMinimalToggleRow(
                    title = "Schedule Heads-Up",
                    valueChip = "${warningMins}m",
                    checked = settingsState.livePillScheduleHeadsUpEnabled,
                    enabled = masterEnabled,
                    tipExpanded = expandedTipKey == "mod_headsup",
                    tipText = "Shows a live countdown pill before a scheduled lock begins, with Start Now and Delay 10m actions.",
                    onToggleTip = { toggleTip("mod_headsup") },
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillScheduleHeadsUpEnabled(context, enabled)
                    },
                    testTag = "switch_lp_schedule_headsup"
                )

                AnimatedVisibility(
                    visible = masterEnabled && settingsState.livePillScheduleHeadsUpEnabled,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    val leadChoices = listOf(1, 2, 5, 10, 15, 30)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        leadChoices.forEach { mins ->
                            val selected = warningMins == mins
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 42.dp)
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (selected) palette.primary else palette.surfaceElevated)
                                    .border(
                                        width = 0.75.dp,
                                        color = if (selected) palette.primary else palette.borderHighlight,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        FocusSettingsRepository.setDynamicIslandScheduleWarningMinutes(context, mins)
                                    }
                                    .testTag("lp_warning_min_$mins"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${mins}m",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) palette.onPrimary else palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePillInfoButton(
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
private fun LivePillExpandableTip(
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
private fun LivePillMinimalToggleRow(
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
                        fontWeight = FontWeight.SemiBold,
                        color = if (enabled) palette.primary else palette.textSecondary.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (enabled) palette.primaryContainer else palette.surfaceElevated
                            )
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                LivePillInfoButton(
                    expanded = tipExpanded,
                    contentDescription = "About $title",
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

        LivePillExpandableTip(
            visible = tipExpanded,
            text = tipText
        )
    }
}
