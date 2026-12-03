package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FocusSchedule
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsState
import com.example.data.ScheduleRepeatMode
import com.example.service.ScheduleAlarmScheduler
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberLazyListScrollOffsetProvider
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ScheduleScreen(
    settingsState: FocusSettingsState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()

    val scheduleState by FocusScheduleRepository.observe(context).collectAsStateWithLifecycle()

    var editingSchedule by remember { mutableStateOf<FocusSchedule?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    var hasOverlayPermission by remember {
        mutableStateOf(runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false))
    }
    var hasExactAlarmPermission by remember {
        mutableStateOf(ScheduleAlarmScheduler.canScheduleExactAlarms(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasOverlayPermission = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)
                hasExactAlarmPermission = ScheduleAlarmScheduler.canScheduleExactAlarms(context)
                ScheduleAlarmScheduler.syncAllAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val nextWindow = remember(scheduleState.schedules) {
        FocusScheduleRepository.findNextUpcomingWindow(scheduleState.schedules)
    }
    val listState = rememberLazyListState()
    val scrollOffsetProvider = rememberLazyListScrollOffsetProvider(listState)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding()
            .testTag("schedule_screen_root")
    ) {
        ThemeBackdropLayer(
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )
        ThemeScenicBackdropOverlay(
            variant = ScenicPageVariant.SCHEDULE,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SchedulesListContent(
                listState = listState,
                headerContent = {
                    // Minimal Header (scrolls with page)
                    Row(
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                            .padding(start = 2.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Schedule",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = palette.displayFont,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = if (nextWindow != null) {
                                    val rel = FocusScheduleRepository.formatRelativeCountdown(nextWindow.startTimeMs)
                                    if (nextWindow.isCurrentlyActive) "Active · ${nextWindow.schedule.name}"
                                    else "Next · ${nextWindow.schedule.name} in $rel"
                                } else {
                                    "Automated strict countdown locks"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(50))
                                .background(palette.primary, RoundedCornerShape(50))
                                .border(0.85.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(50))
                                .clickable {
                                    haptics.tap()
                                    editingSchedule = null
                                    showCreateDialog = true
                                }
                                .padding(horizontal = 15.dp, vertical = 9.dp)
                                .testTag("add_schedule_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "New Schedule",
                                tint = palette.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "New",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.onPrimary
                            )
                        }
                    }
                },
                schedules = scheduleState.schedules,
                needsOverlayPermission = !hasOverlayPermission,
                needsExactAlarmPermission = !hasExactAlarmPermission,
                onRequestOverlayPermission = {
                    haptics.tap()
                    runCatching {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        context.startActivity(intent)
                    }
                },
                onRequestExactAlarmPermission = {
                    haptics.tap()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        runCatching {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                Uri.parse("package:${context.packageName}")
                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                            context.startActivity(intent)
                        }
                    }
                },
                onCreateClick = {
                    haptics.tap()
                    editingSchedule = null
                    showCreateDialog = true
                },
                onEditSchedule = { sched ->
                    haptics.tap()
                    editingSchedule = sched
                    showCreateDialog = true
                },
                onToggleSchedule = { id, enabled ->
                    haptics.tick()
                    FocusScheduleRepository.setScheduleEnabled(context, id, enabled)
                },
                onUnskipSchedule = { id ->
                    haptics.tick()
                    FocusScheduleRepository.unskipForToday(context, id)
                },
                onDeleteSchedule = { id ->
                    haptics.reject()
                    FocusScheduleRepository.deleteSchedule(context, id)
                }
            )
        }
    }

    if (showCreateDialog) {
        ScheduleEditorDialog(
            initialSchedule = editingSchedule,
            defaultWarningMinutes = settingsState.dynamicIslandScheduleWarningMinutes,
            onDismiss = { showCreateDialog = false },
            onSave = { saved ->
                haptics.confirm()
                FocusScheduleRepository.addOrUpdateSchedule(context, saved)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun SchedulesListContent(
    listState: LazyListState,
    headerContent: @Composable () -> Unit,
    schedules: List<FocusSchedule>,
    needsOverlayPermission: Boolean,
    needsExactAlarmPermission: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onCreateClick: () -> Unit,
    onEditSchedule: (FocusSchedule) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onUnskipSchedule: (String) -> Unit,
    onDeleteSchedule: (String) -> Unit
) {
    val palette = LocalFocusTheme.current
    val cardShape = remember { RoundedCornerShape(24.dp) }
    val emptyCardShape = remember { RoundedCornerShape(26.dp) }
    val pillShape = remember { RoundedCornerShape(50) }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "schedule_header", contentType = "header") {
            headerContent()
        }

        // One-tap permission pills when required for reliable on-time background locking
        if (needsOverlayPermission) {
            item(key = "schedule_overlay_permission_pill") {
                SchedulePermissionPill(
                    icon = Icons.Outlined.Layers,
                    title = "Display Over Other Apps",
                    subtitle = "Required to show the scheduled lock screen automatically.",
                    actionLabel = "Allow",
                    onClick = onRequestOverlayPermission,
                    testTag = "schedule_grant_overlay_button"
                )
            }
        }

        if (needsExactAlarmPermission) {
            item(key = "schedule_exact_alarm_permission_pill") {
                SchedulePermissionPill(
                    icon = Icons.Outlined.AlarmOn,
                    title = "Allow Exact Alarms",
                    subtitle = "Required on Android 12+ so schedules start on the exact minute.",
                    actionLabel = "Enable",
                    onClick = onRequestExactAlarmPermission,
                    testTag = "schedule_grant_exact_alarm_button"
                )
            }
        }

        // Quiet rule notice pill
        item(key = "schedule_rule_pill") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .focusGlassPanel(shape = RoundedCornerShape(22.dp), palette = palette)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LockClock,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = "Strict countdown locks unlock at end time and skip if an OTP lock is active.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                    lineHeight = 16.sp
                )
            }
        }

        if (schedules.isEmpty()) {
            item(key = "empty_schedules_card") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .focusGlassPanel(shape = emptyCardShape, palette = palette)
                        .padding(horizontal = 24.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(84.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val r = size.minDimension / 2f - 4.dp.toPx()
                            when (palette.theme) {
                                AppVisualTheme.LIQUID_GLASS -> {
                                    drawCircle(
                                        brush = Brush.sweepGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.05f),
                                                Color.White.copy(alpha = 0.24f),
                                                Color.White.copy(alpha = 0.05f)
                                            )
                                        ),
                                        radius = r,
                                        center = Offset(cx, cy),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                                AppVisualTheme.NOTHING_DOT -> {
                                    val dots = 16
                                    for (i in 0 until dots) {
                                        val rad = Math.toRadians(-90.0 + (360.0 / dots) * i)
                                        drawCircle(
                                            color = if (i % 4 == 0) palette.primary else palette.borderHighlight,
                                            radius = if (i % 4 == 0) 2.dp.toPx() else 1.1.dp.toPx(),
                                            center = Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
                                        )
                                    }
                                }
                                AppVisualTheme.SOLAR_AMBER -> {
                                    val ticks = 24
                                    for (i in 0 until ticks) {
                                        val rad = Math.toRadians(-90.0 + (360.0 / ticks) * i)
                                        val major = i % 6 == 0
                                        val inner = r - if (major) 4.dp.toPx() else 2.dp.toPx()
                                        drawLine(
                                            color = if (major) palette.primary.copy(alpha = 0.72f) else palette.borderHighlight,
                                            start = Offset(cx + (inner * cos(rad)).toFloat(), cy + (inner * sin(rad)).toFloat()),
                                            end = Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat()),
                                            strokeWidth = if (major) 1.5.dp.toPx() else 0.85.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(palette.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = palette.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Text(
                        text = "No Schedules Yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = palette.displayFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = "Create daily, weekday, or custom focus blocks that lock automatically on time.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 12.5.sp,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onCreateClick,
                        shape = pillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        modifier = Modifier.testTag("empty_create_schedule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Create Schedule", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        } else {
            items(items = schedules, key = { it.id }) { schedule ->
                val skippedToday = FocusScheduleRepository.isSkippedToday(schedule)
                val nextOcc = remember(schedule) {
                    FocusScheduleRepository.computeNextOccurrence(schedule)
                }
                val durMins = schedule.durationMinutes()
                val durLabel = if (durMins >= 60) {
                    val h = durMins / 60
                    val m = durMins % 60
                    if (m > 0) "${h}h ${m}m" else "${h}h"
                } else "${durMins}m"

                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .focusGlassPanel(
                            shape = cardShape,
                            palette = palette,
                            elevated = schedule.enabled
                        )
                        .clickable { onEditSchedule(schedule) }
                        .padding(horizontal = 18.dp, vertical = 15.dp)
                        .testTag("schedule_card_${schedule.id}"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = schedule.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (schedule.enabled) palette.textPrimary else palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = schedule.formattedTimeRange(),
                                fontFamily = JetBrainsMono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (schedule.enabled) palette.primary else palette.textSecondary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = { onDeleteSchedule(schedule.id) },
                                modifier = Modifier.testTag("delete_schedule_${schedule.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${schedule.name}",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Switch(
                                checked = schedule.enabled,
                                onCheckedChange = { onToggleSchedule(schedule.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onPrimary,
                                    checkedTrackColor = palette.primary,
                                    uncheckedThumbColor = palette.textSecondary,
                                    uncheckedTrackColor = palette.surfaceElevated
                                ),
                                modifier = Modifier.testTag("toggle_schedule_${schedule.id}")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val metaSummary = buildString {
                            append(schedule.repeatSummary())
                            append(" · ")
                            append(durLabel)
                            if (schedule.warningMinutesBefore > 0) {
                                append(" · Warn ${schedule.warningMinutesBefore}m")
                            }
                        }
                        Text(
                            text = metaSummary,
                            fontFamily = JetBrainsMono,
                            fontSize = 11.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        if (skippedToday) {
                            Box(
                                modifier = Modifier
                                    .clip(pillShape)
                                    .background(palette.warning.copy(alpha = 0.16f), pillShape)
                                    .clickable { onUnskipSchedule(schedule.id) }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Skipped today · Restore",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.warning
                                )
                            }
                        } else if (schedule.enabled && nextOcc != null) {
                            val rel = FocusScheduleRepository.formatRelativeCountdown(nextOcc.startTimeMs)
                            ScheduleMetaPill(
                                text = if (nextOcc.isCurrentlyActive) "Active now" else "In $rel",
                                accent = true
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SchedulePermissionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .widthIn(max = 600.dp)
            .fillMaxWidth()
            .focusGlassPanel(shape = RoundedCornerShape(26.dp), palette = palette, elevated = true)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.warning.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.warning,
                modifier = Modifier.size(17.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = palette.textSecondary,
                lineHeight = 14.5.sp
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(palette.primary)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = actionLabel,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onPrimary
            )
        }
    }
}

@Composable
private fun ScheduleMetaPill(text: String, accent: Boolean) {
    val palette = LocalFocusTheme.current
    val shape = remember { RoundedCornerShape(50) }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (accent) palette.primaryContainer else palette.surfaceElevated, shape)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (accent) palette.primary else palette.textSecondary
        )
    }
}

private enum class ScheduleTimeTab { START, STOP }

@Composable
private fun ScheduleEditorDialog(
    initialSchedule: FocusSchedule?,
    defaultWarningMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (FocusSchedule) -> Unit
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()

    val defaultTimes = remember(initialSchedule) {
        if (initialSchedule != null) {
            listOf(
                initialSchedule.startHour,
                initialSchedule.startMinute,
                initialSchedule.endHour,
                initialSchedule.endMinute
            )
        } else {
            val startCal = Calendar.getInstance().apply { add(Calendar.MINUTE, 2) }
            val endCal = (startCal.clone() as Calendar).apply { add(Calendar.HOUR_OF_DAY, 1) }
            listOf(
                startCal.get(Calendar.HOUR_OF_DAY),
                startCal.get(Calendar.MINUTE),
                endCal.get(Calendar.HOUR_OF_DAY),
                endCal.get(Calendar.MINUTE)
            )
        }
    }

    var name by remember(initialSchedule) { mutableStateOf(initialSchedule?.name ?: "Deep Focus") }
    var startHour by remember(initialSchedule) { mutableIntStateOf(defaultTimes[0]) }
    var startMinute by remember(initialSchedule) { mutableIntStateOf(defaultTimes[1]) }
    var endHour by remember(initialSchedule) { mutableIntStateOf(defaultTimes[2]) }
    var endMinute by remember(initialSchedule) { mutableIntStateOf(defaultTimes[3]) }
    var activeTab by remember(initialSchedule) { mutableStateOf(ScheduleTimeTab.START) }
    var repeatMode by remember(initialSchedule) {
        mutableStateOf(initialSchedule?.repeatMode ?: ScheduleRepeatMode.DAILY)
    }
    var customDays by remember(initialSchedule) {
        mutableStateOf(
            initialSchedule?.customDays ?: setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY
            )
        )
    }
    var warningMinutesBefore by remember(initialSchedule, defaultWarningMinutes) {
        mutableIntStateOf(initialSchedule?.warningMinutesBefore ?: defaultWarningMinutes)
    }

    val durationLabel = remember(startHour, startMinute, endHour, endMinute) {
        val diff = ((endHour * 60 + endMinute) - (startHour * 60 + startMinute)).let {
            if (it > 0) it else 24 * 60 + it
        }
        val h = diff / 60
        val m = diff % 60
        when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    val activeHour24 = if (activeTab == ScheduleTimeTab.START) startHour else endHour
    val activeMinute = if (activeTab == ScheduleTimeTab.START) startMinute else endMinute
    val activePrefix = if (activeTab == ScheduleTimeTab.START) "start" else "stop"

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogShape = remember { RoundedCornerShape(30.dp) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp)
                .clip(dialogShape)
                .background(palette.surface, dialogShape)
                .border(0.9.dp, palette.borderHighlight.copy(alpha = 0.6f), dialogShape)
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialSchedule == null) "New Schedule" else "Edit Schedule",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = palette.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Text(
                    text = durationLabel,
                    fontFamily = JetBrainsMono,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 28) name = it },
                    label = { Text("Schedule Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Modern Start / End 12-hour AM/PM selector cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeSlotTabCard(
                        label = "STARTS",
                        timeText = FocusSchedule.formatClock(startHour, startMinute),
                        selected = activeTab == ScheduleTimeTab.START,
                        onClick = {
                            haptics.segment()
                            activeTab = ScheduleTimeTab.START
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("time_tab_start")
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.65f),
                        modifier = Modifier.size(16.dp)
                    )
                    TimeSlotTabCard(
                        label = "ENDS",
                        timeText = FocusSchedule.formatClock(endHour, endMinute),
                        selected = activeTab == ScheduleTimeTab.STOP,
                        onClick = {
                            haptics.segment()
                            activeTab = ScheduleTimeTab.STOP
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("time_tab_stop")
                    )
                }

                // Modern 12-Hour Interactive Wheel + Fine Minute Stepper + AM/PM Toggle
                Modern12HourTimePicker(
                    hour24 = activeHour24,
                    minute = activeMinute,
                    tabKey = activeTab,
                    tagPrefix = activePrefix,
                    onTimeChange = { nextH24, nextMin ->
                        if (activeTab == ScheduleTimeTab.START) {
                            startHour = nextH24
                            startMinute = nextMin
                        } else {
                            endHour = nextH24
                            endMinute = nextMin
                        }
                    }
                )

                // Repeat mode grouped inside its own recessed card with tonal rounded-rect chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.background.copy(alpha = 0.62f))
                        .border(0.85.dp, palette.border.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "REPEAT",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.1.sp,
                        color = palette.textSecondary
                    )
                    val firstRow = listOf(ScheduleRepeatMode.DAILY, ScheduleRepeatMode.WEEKDAYS, ScheduleRepeatMode.WEEKENDS)
                    val secondRow = listOf(ScheduleRepeatMode.CUSTOM, ScheduleRepeatMode.ONCE)
                    val chipShape = remember { RoundedCornerShape(10.dp) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        firstRow.forEach { mode ->
                            val selected = repeatMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(chipShape)
                                    .background(
                                        if (selected) palette.primary.copy(alpha = 0.16f)
                                        else palette.surfaceElevated.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = if (selected) 1.2.dp else 0.75.dp,
                                        color = if (selected) palette.primary else palette.borderHighlight.copy(alpha = 0.35f),
                                        shape = chipShape
                                    )
                                    .clickable { haptics.tick(); repeatMode = mode },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.primary else palette.textSecondary
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        secondRow.forEach { mode ->
                            val selected = repeatMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clip(chipShape)
                                    .background(
                                        if (selected) palette.primary.copy(alpha = 0.16f)
                                        else palette.surfaceElevated.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = if (selected) 1.2.dp else 0.75.dp,
                                        color = if (selected) palette.primary else palette.borderHighlight.copy(alpha = 0.35f),
                                        shape = chipShape
                                    )
                                    .clickable { haptics.tick(); repeatMode = mode },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.primary else palette.textSecondary
                                )
                            }
                        }
                    }

                    // Custom days circular pills inside the same Repeat card
                    AnimatedVisibility(visible = repeatMode == ScheduleRepeatMode.CUSTOM) {
                        val days = listOf(
                            Calendar.MONDAY to "M",
                            Calendar.TUESDAY to "T",
                            Calendar.WEDNESDAY to "W",
                            Calendar.THURSDAY to "T",
                            Calendar.FRIDAY to "F",
                            Calendar.SATURDAY to "S",
                            Calendar.SUNDAY to "S"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            days.forEach { (dow, letter) ->
                                val active = dow in customDays
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) palette.primary.copy(alpha = 0.18f)
                                            else palette.surfaceElevated.copy(alpha = 0.55f)
                                        )
                                        .border(
                                            width = if (active) 1.2.dp else 0.75.dp,
                                            color = if (active) palette.primary else palette.borderHighlight.copy(alpha = 0.35f),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            haptics.tick()
                                            customDays = if (active && customDays.size > 1) {
                                                customDays - dow
                                            } else {
                                                customDays + dow
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = letter,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) palette.primary else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Per-Schedule Dynamic Island Warning Lead-Time Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.background.copy(alpha = 0.62f))
                        .border(0.85.dp, palette.border.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ISLAND COUNTDOWN WARNING",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            color = palette.textSecondary
                        )
                        Text(
                            text = if (warningMinutesBefore <= 0) "Off" else "${warningMinutesBefore}m before",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (warningMinutesBefore > 0) palette.primary else palette.textSecondary
                        )
                    }
                    val warningRowOne = listOf(0 to "Off", 1 to "1m", 2 to "2m", 5 to "5m")
                    val warningRowTwo = listOf(10 to "10m", 15 to "15m", 30 to "30m")
                    val warnChipShape = remember { RoundedCornerShape(10.dp) }
                    listOf(warningRowOne, warningRowTwo).forEach { rowChoices ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowChoices.forEach { (mins, label) ->
                                val selected = warningMinutesBefore == mins
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(warnChipShape)
                                        .background(
                                            if (selected) palette.primary.copy(alpha = 0.16f)
                                            else palette.surfaceElevated.copy(alpha = 0.55f)
                                        )
                                        .border(
                                            width = if (selected) 1.2.dp else 0.75.dp,
                                            color = if (selected) palette.primary else palette.borderHighlight.copy(alpha = 0.35f),
                                            shape = warnChipShape
                                        )
                                        .clickable {
                                            haptics.tick()
                                            warningMinutesBefore = mins
                                        }
                                        .testTag("schedule_warning_option_$mins"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.primary else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.85.dp,
                color = palette.borderHighlight.copy(alpha = 0.38f)
            )

            // Distinct Bottom Action Footer: Outlined Ghost Cancel + Solid Primary Save Schedule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Transparent)
                        .border(1.dp, palette.borderHighlight.copy(alpha = 0.7f), RoundedCornerShape(50))
                        .clickable {
                            haptics.tap()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancel",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.textPrimary
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.primary)
                        .clickable {
                            val result = if (initialSchedule != null) {
                                initialSchedule.copy(
                                    name = name.trim().ifBlank { "Focus Block" },
                                    startHour = startHour,
                                    startMinute = startMinute,
                                    endHour = endHour,
                                    endMinute = endMinute,
                                    repeatMode = repeatMode,
                                    customDays = customDays,
                                    skippedDateKey = null,
                                    warningMinutesBefore = warningMinutesBefore
                                )
                            } else {
                                FocusScheduleRepository.createNewSchedule(
                                    name = name,
                                    startHour = startHour,
                                    startMinute = startMinute,
                                    endHour = endHour,
                                    endMinute = endMinute,
                                    repeatMode = repeatMode,
                                    customDays = customDays,
                                    warningMinutesBefore = warningMinutesBefore
                                )
                            }
                            onSave(result)
                        }
                        .testTag("save_schedule_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        tint = palette.onPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save Schedule",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSlotTabCard(
    label: String,
    timeText: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val shape = remember { RoundedCornerShape(20.dp) }
    val bg by animateColorAsState(
        targetValue = if (selected) palette.primary.copy(alpha = 0.13f) else palette.surfaceElevated.copy(alpha = 0.72f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "time_slot_bg_$label"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.borderHighlight.copy(alpha = 0.45f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "time_slot_border_$label"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(width = if (selected) 1.3.dp else 0.8.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.1.sp,
            color = if (selected) palette.primary else palette.textSecondary
        )
        Text(
            text = timeText,
            fontFamily = JetBrainsMono,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary,
            maxLines = 1
        )
    }
}

private fun toHour12(hour24: Int): Int {
    val h = hour24.coerceIn(0, 23) % 12
    return if (h == 0) 12 else h
}

private fun toHour24(hour12: Int, isPm: Boolean): Int {
    val normalized = hour12.coerceIn(1, 12) % 12
    return if (isPm) normalized + 12 else normalized
}

@Composable
private fun Modern12HourTimePicker(
    hour24: Int,
    minute: Int,
    tabKey: ScheduleTimeTab,
    tagPrefix: String,
    onTimeChange: (Int, Int) -> Unit
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val containerShape = remember { RoundedCornerShape(24.dp) }

    val isPm = hour24 >= 12
    val hour12 = toHour12(hour24)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(palette.background.copy(alpha = 0.72f), containerShape)
            .border(0.85.dp, palette.borderHighlight.copy(alpha = 0.45f), containerShape)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hour 1..12 smooth drum + tap steppers
            TimeDrumColumn(
                label = "HOUR",
                values = remember { (1..12).toList() },
                selectedValue = hour12,
                syncKey = tabKey,
                formatValue = { String.format(Locale.US, "%d", it) },
                onValueSelected = { newH12 ->
                    haptics.tick()
                    onTimeChange(toHour24(newH12, isPm), minute)
                },
                minusTag = "${tagPrefix}_hour_minus",
                plusTag = "${tagPrefix}_hour_plus",
                valueTag = "${tagPrefix}_hour_value",
                modifier = Modifier.weight(1f)
            )

            Text(
                text = ":",
                fontFamily = JetBrainsMono,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.padding(top = 14.dp)
            )

            // Minute 00..59 smooth drum + tap steppers
            TimeDrumColumn(
                label = "MIN",
                values = remember { (0..59).toList() },
                selectedValue = minute,
                syncKey = tabKey,
                formatValue = { String.format(Locale.US, "%02d", it) },
                onValueSelected = { newMin ->
                    haptics.tick()
                    onTimeChange(hour24, newMin)
                },
                minusTag = "${tagPrefix}_minute_minus",
                plusTag = "${tagPrefix}_minute_plus",
                valueTag = "${tagPrefix}_minute_value",
                modifier = Modifier.weight(1f)
            )

            // Stacked AM / PM pill toggle
            Column(
                modifier = Modifier
                    .padding(top = 14.dp)
                    .width(62.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surfaceElevated)
                    .border(0.8.dp, palette.borderHighlight.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                    .padding(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to "AM", true to "PM").forEach { (pmFlag, text) ->
                    val active = isPm == pmFlag
                    val pillBg by animateColorAsState(
                        targetValue = if (active) palette.primary else Color.Transparent,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                        label = "ampm_bg_$text"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(pillBg)
                            .clickable {
                                if (!active) {
                                    haptics.segment()
                                    onTimeChange(toHour24(hour12, pmFlag), minute)
                                }
                            }
                            .testTag("${tagPrefix}_${text.lowercase()}_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text,
                            fontFamily = JetBrainsMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) palette.onPrimary else palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeDrumColumn(
    label: String,
    values: List<Int>,
    selectedValue: Int,
    syncKey: Any,
    formatValue: (Int) -> String,
    onValueSelected: (Int) -> Unit,
    minusTag: String,
    plusTag: String,
    valueTag: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val count = values.size
    val loops = 200
    val middleBase = (loops / 2) * count
    val currentIdx = values.indexOf(selectedValue).coerceAtLeast(0)
    val itemHeight = 36.dp
    val itemHeightPx = remember(density) { with(density) { itemHeight.roundToPx() } }

    val latestSelected by rememberUpdatedState(selectedValue)
    val latestOnValueSelected by rememberUpdatedState(onValueSelected)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = middleBase + currentIdx)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centeredIndex by remember(itemHeightPx) {
        derivedStateOf {
            if (listState.firstVisibleItemScrollOffset > itemHeightPx / 2) {
                listState.firstVisibleItemIndex + 1
            } else {
                listState.firstVisibleItemIndex
            }
        }
    }

    // Keep wheel aligned whenever external state changes (tab switch, quick chips, +/- buttons)
    LaunchedEffect(syncKey, selectedValue) {
        val visibleMod = ((centeredIndex % count) + count) % count
        if (visibleMod != currentIdx && !listState.isScrollInProgress) {
            listState.scrollToItem(middleBase + currentIdx)
        }
    }

    // Emit value changes cleanly when the user flick-scrolls the drum
    LaunchedEffect(listState, syncKey) {
        snapshotFlow { centeredIndex }
            .distinctUntilChanged()
            .drop(1)
            .collect { idx ->
                val mod = ((idx % count) + count) % count
                val picked = values[mod]
                if (picked != latestSelected) {
                    latestOnValueSelected(picked)
                }
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 9.5.sp,
            letterSpacing = 1.sp,
            color = palette.textSecondary
        )

        // Subtle up (−) stepper tap target
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    val prevIdx = (currentIdx - 1 + count) % count
                    val prevVal = values[prevIdx]
                    onValueSelected(prevVal)
                    scope.launch { listState.scrollToItem(middleBase + prevIdx) }
                }
                .testTag(minusTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = "Previous $label",
                tint = palette.textSecondary.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }

        // Scrollable 3-row snapping wheel drum
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * 3)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceElevated.copy(alpha = 0.65f)),
            contentAlignment = Alignment.Center
        ) {
            // Center highlight selection band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .height(itemHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.primary.copy(alpha = 0.14f))
                    .border(0.9.dp, palette.primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            )

            LazyColumn(
                state = listState,
                flingBehavior = flingBehavior,
                contentPadding = PaddingValues(vertical = itemHeight),
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                items(count = count * loops) { rawIdx ->
                    val v = values[rawIdx % count]
                    val isCenter = rawIdx == centeredIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight)
                            .clickable {
                                if (!isCenter) {
                                    onValueSelected(v)
                                    scope.launch { listState.animateScrollToItem(rawIdx) }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = formatValue(v),
                            fontFamily = JetBrainsMono,
                            fontSize = if (isCenter) 22.sp else 15.sp,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCenter) palette.textPrimary else palette.textSecondary.copy(alpha = 0.45f),
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = if (isCenter) 1f else 0.55f
                                }
                                .then(if (isCenter) Modifier.testTag(valueTag) else Modifier)
                        )
                    }
                }
            }
        }

        // Subtle down (+) stepper tap target
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                    val nextIdx = (currentIdx + 1) % count
                    val nextVal = values[nextIdx]
                    onValueSelected(nextVal)
                    scope.launch { listState.scrollToItem(middleBase + nextIdx) }
                }
                .testTag(plusTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Next $label",
                tint = palette.textSecondary.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
