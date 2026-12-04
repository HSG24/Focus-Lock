package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.Icon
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
 * Standard-variant Live Pill studio powered by Android 16 (API 36) Live Updates.
 * Replaces the Dynamic Island overlay / Accessibility setup cleanly without Play Protect flags.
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_pill_studio_page"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Master Live Pill Card
        ThemedSettingsSectionCard(title = "LIVE PILL · ANDROID 16 LIVE UPDATES") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(if (masterEnabled) palette.primaryContainer else palette.surfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CenterFocusWeak,
                        contentDescription = null,
                        tint = if (masterEnabled) palette.primary else palette.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Live Pill",
                        fontFamily = palette.displayFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = if (masterEnabled) {
                            if (isAndroid16Plus) {
                                "Native Android 16 status-bar pill & lock-screen Live Updates active"
                            } else {
                                "Ongoing live timer notifications active (Android 16 enables promoted pill)"
                            }
                        } else {
                            "Turned off"
                        },
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = palette.textSecondary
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
        }

        // 2. Android 16 Live Update Access & Promotion Status
        ThemedSettingsSectionCard(title = "SYSTEM STATUS") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (hasNotifPermission && (!isAndroid16Plus || canPostPromoted)) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.NotificationsActive
                        },
                        contentDescription = null,
                        tint = if (hasNotifPermission && (!isAndroid16Plus || canPostPromoted)) {
                            palette.success
                        } else {
                            palette.primary
                        },
                        modifier = Modifier.size(19.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when {
                                !hasNotifPermission -> "Notification permission required"
                                isAndroid16Plus && canPostPromoted -> "Android 16 Live Updates Ready"
                                isAndroid16Plus -> "Promoted Live Updates Restricted"
                                else -> "Live Timer Notification Ready"
                            },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary
                        )
                        Text(
                            text = when {
                                !hasNotifPermission ->
                                    "Allow Notifications so Live Pill timers can appear in your status bar."
                                isAndroid16Plus ->
                                    "FocusLock uses Android 16 Promoted Ongoing notifications with ProgressStyle — zero Accessibility permissions required."
                                else ->
                                    "Your device shows a silent ongoing progress notification for active focus timers."
                            },
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                if (!hasNotifPermission) {
                    SettingsActionButton(
                        text = "Allow Notifications",
                        icon = Icons.Outlined.NotificationsActive,
                        style = SettingsButtonStyle.PRIMARY,
                        onClick = onRequestPostNotifications,
                        testTag = "lp_grant_notif_button"
                    )
                } else if (isAndroid16Plus) {
                    SettingsActionButton(
                        text = if (canPostPromoted) "Manage Live Update Settings" else "Allow Live Updates in Settings",
                        icon = Icons.Outlined.NotificationsActive,
                        style = if (canPostPromoted) SettingsButtonStyle.SECONDARY else SettingsButtonStyle.PRIMARY,
                        onClick = { LivePillManager.openNotificationPromotionSettings(context) },
                        testTag = "lp_promotion_settings_button"
                    )
                }
            }
        }

        // 3. Individual Live Pill Options
        ThemedSettingsSectionCard(title = "WHEN TO SHOW LIVE PILL") {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LivePillToggleRow(
                    title = "Ongoing Essential App Timer",
                    subtitle = "Shows live elapsed or remaining focus time in the status bar pill whenever you switch to an allowed app, with a Return to Lock button.",
                    checked = settingsState.livePillEssentialAppTimerEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillEssentialAppTimerEnabled(context, enabled)
                    },
                    testTag = "switch_lp_essential_timer"
                )

                ThemedDivider(palette = palette)

                LivePillToggleRow(
                    title = "Scheduled Lock Timer",
                    subtitle = "Displays a live countdown progress pill in your status bar and lock screen while a scheduled session is active.",
                    checked = settingsState.livePillScheduleTimerEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillScheduleTimerEnabled(context, enabled)
                    },
                    testTag = "switch_lp_schedule_timer"
                )

                ThemedDivider(palette = palette)

                LivePillToggleRow(
                    title = "Upcoming Schedule Heads-Up",
                    subtitle = "Shows a live countdown pill before a scheduled focus lock begins, with Start Now and Delay 10m actions.",
                    checked = settingsState.livePillScheduleHeadsUpEnabled,
                    enabled = masterEnabled,
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setLivePillScheduleHeadsUpEnabled(context, enabled)
                    },
                    testTag = "switch_lp_schedule_headsup"
                )

                if (settingsState.livePillScheduleHeadsUpEnabled && masterEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "HEADS-UP LEAD TIME (${settingsState.dynamicIslandScheduleWarningMinutes}M BEFORE)",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = palette.textSecondary
                        )
                        val leadChoices = listOf(1, 2, 5, 10, 15, 30)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            leadChoices.forEach { mins ->
                                val selected = settingsState.dynamicIslandScheduleWarningMinutes == mins
                                Box(
                                    modifier = Modifier
                                        .widthIn(min = 44.dp)
                                        .height(32.dp)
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
}

@Composable
private fun LivePillToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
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
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) palette.textPrimary else palette.textSecondary
            )
            Text(
                text = subtitle,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = palette.textSecondary.copy(alpha = if (enabled) 1f else 0.72f)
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
}
