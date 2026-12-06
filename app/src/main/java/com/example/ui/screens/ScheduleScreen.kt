package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlarmOn
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.BuildConfig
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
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
import com.example.data.FocusSubject
import com.example.data.FocusSubjectRepository
import com.example.data.ScheduleRepeatMode
import com.example.service.ScheduleAlarmScheduler
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberLazyListScrollOffsetProvider
import com.example.ui.components.subjectIconForKey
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
    val subjectState by FocusSubjectRepository.observe(context).collectAsStateWithLifecycle()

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
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        ) {
                            Text(
                                text = "Schedule",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = palette.displayFont,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.4).sp,
                                color = palette.textPrimary
                            )
                            if (nextWindow != null) {
                                val rel = FocusScheduleRepository.formatRelativeCountdown(nextWindow.startTimeMs)
                                val pillShape = RoundedCornerShape(50)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(pillShape)
                                        .background(palette.primary.copy(alpha = 0.14f), pillShape)
                                        .border(0.75.dp, palette.primary.copy(alpha = 0.32f), pillShape)
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary)
                                    )
                                    Text(
                                        text = if (nextWindow.isCurrentlyActive) "Active · ${nextWindow.schedule.name}"
                                        else "Next · ${nextWindow.schedule.name} in $rel",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Text(
                                    text = "Automated strict countdown locks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontSize = 12.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                subjects = subjectState.visibleSubjects,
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
            subjects = subjectState.visibleSubjects,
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
    subjects: List<FocusSubject> = emptyList(),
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
    val subjectById = remember(subjects) { subjects.associateBy { it.id } }
    val pulseTransition = rememberInfiniteTransition(label = "schedule_active_pulse")
    val activeDotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "schedule_dot_alpha"
    )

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
                val boundSubject = schedule.subjectId?.let { subjectById[it] }
                val barColor = when {
                    !schedule.enabled -> palette.textSecondary.copy(alpha = 0.24f)
                    boundSubject != null -> Color(boundSubject.colorHex)
                    else -> palette.primary
                }

                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .focusGlassPanel(
                            shape = cardShape,
                            palette = palette,
                            elevated = schedule.enabled
                        )
                        .clickable { onEditSchedule(schedule) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("schedule_card_${schedule.id}"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left subject/theme accent stripe
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .fillMaxHeight()
                            .padding(vertical = 2.dp)
                            .clip(CircleShape)
                            .background(barColor)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = schedule.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = palette.displayFont,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (schedule.enabled) palette.textPrimary else palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = schedule.formattedTimeRange(),
                                        fontFamily = palette.numeralFont,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (schedule.enabled) barColor else palette.textSecondary
                                    )
                                    if (boundSubject != null) {
                                        val subColor = Color(boundSubject.colorHex)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .clip(pillShape)
                                                .background(subColor.copy(alpha = 0.14f), pillShape)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = subjectIconForKey(boundSubject.iconKey),
                                                contentDescription = null,
                                                tint = subColor,
                                                modifier = Modifier.size(10.dp)
                                            )
                                            Text(
                                                text = boundSubject.name,
                                                fontFamily = JetBrainsMono,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = subColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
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
                                        checkedTrackColor = barColor,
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
                                if (nextOcc.isCurrentlyActive) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(palette.primaryContainer, pillShape)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(palette.primary.copy(alpha = activeDotAlpha))
                                        )
                                        Text(
                                            text = "Active now",
                                            fontFamily = JetBrainsMono,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.primary
                                        )
                                    }
                                } else {
                                    ScheduleMetaPill(
                                        text = "In $rel",
                                        accent = true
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
    subjects: List<FocusSubject> = emptyList(),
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
    var selectedSubjectId by remember(initialSchedule) {
        mutableStateOf(initialSchedule?.subjectId)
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
        val dialogShape = remember { RoundedCornerShape(28.dp) }
        val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.86f).dp
        val bentoTileBg = palette.background.copy(alpha = 0.56f)
        val bentoBorderColor = palette.borderHighlight.copy(alpha = 0.34f)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = maxDialogHeight)
                .navigationBarsPadding()
                .imePadding()
                .clip(dialogShape)
                .background(palette.surface, dialogShape)
                .border(0.85.dp, palette.borderHighlight.copy(alpha = 0.45f), dialogShape)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Header: Title + High-Contrast Duration Bento Badge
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
                    letterSpacing = (-0.2).sp,
                    color = palette.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.surfaceElevated)
                        .border(0.75.dp, bentoBorderColor, RoundedCornerShape(50))
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.primary)
                    )
                    Text(
                        text = durationLabel,
                        fontFamily = JetBrainsMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Bento Card 1: Clean Borderless Title Field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(bentoTileBg)
                        .border(0.75.dp, bentoBorderColor, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (name.isEmpty()) {
                            Text(
                                text = "Schedule name",
                                fontSize = 14.5.sp,
                                color = palette.textSecondary.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { if (it.length <= 28) name = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = palette.bodyFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary
                            ),
                            cursorBrush = SolidColor(palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Bento Row 2: Symmetric Start / End Time Bento Tiles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            .fillMaxHeight()
                            .testTag("time_tab_start")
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
                            .fillMaxHeight()
                            .testTag("time_tab_stop")
                    )
                }

                // Bento Card 3: Open-Air 12-Hour Time Wheel (Zero Nested Boxes)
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

                // Bento Card 4: Compact Single-Row Repeat Selector
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(bentoTileBg)
                        .border(0.75.dp, bentoBorderColor, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REPEAT",
                            fontFamily = JetBrainsMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.1.sp,
                            color = palette.textSecondary
                        )
                        Text(
                            text = repeatMode.shortLabel,
                            fontFamily = JetBrainsMono,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.primary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScheduleRepeatMode.entries.forEach { mode ->
                            val selected = repeatMode == mode
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) palette.primary
                                        else palette.surfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .clickable { haptics.tick(); repeatMode = mode }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) palette.onPrimary else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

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
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            days.forEach { (dow, letter) ->
                                val active = dow in customDays
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) palette.primary
                                            else palette.surfaceElevated.copy(alpha = 0.72f)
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
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) palette.onPrimary else palette.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bento Card 4.5: Optional Work / Subject Binding
                if (subjects.isNotEmpty()) {
                    val selectedSub = selectedSubjectId?.let { id -> subjects.firstOrNull { it.id == id } }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(bentoTileBg)
                            .border(0.75.dp, bentoBorderColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "WORK / SUBJECT",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.1.sp,
                                color = palette.textSecondary
                            )
                            Text(
                                text = selectedSub?.name ?: "Follow active",
                                fontFamily = JetBrainsMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selectedSub != null) Color(selectedSub.colorHex) else palette.textSecondary
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val useActiveSelected = selectedSubjectId == null
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (useActiveSelected) palette.primary
                                        else palette.surfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        selectedSubjectId = null
                                    }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Use Active",
                                    fontFamily = JetBrainsMono,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (useActiveSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (useActiveSelected) palette.onPrimary else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                            subjects.forEach { sub ->
                                val isSelected = selectedSubjectId == sub.id
                                val subColor = Color(sub.colorHex)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (isSelected) subColor.copy(alpha = 0.22f)
                                            else palette.surfaceElevated.copy(alpha = 0.72f)
                                        )
                                        .border(
                                            width = if (isSelected) 1.dp else 0.dp,
                                            color = if (isSelected) subColor else Color.Transparent,
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            haptics.tick()
                                            selectedSubjectId = sub.id
                                        }
                                        .padding(horizontal = 11.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(subColor)
                                    )
                                    Icon(
                                        imageVector = subjectIconForKey(sub.iconKey),
                                        contentDescription = null,
                                        tint = if (isSelected) subColor else palette.textSecondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = sub.name,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Bento Card 5: Compact Single-Row Island Warning Lead-Time Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(bentoTileBg)
                        .border(0.75.dp, bentoBorderColor, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (BuildConfig.ENABLE_DYNAMIC_ISLAND) "ISLAND WARNING" else "LIVE PILL WARNING",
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
                            fontWeight = FontWeight.Medium,
                            color = if (warningMinutesBefore > 0) palette.primary else palette.textSecondary
                        )
                    }
                    val warningChoices = listOf(0 to "Off", 1 to "1m", 2 to "2m", 5 to "5m", 10 to "10m", 15 to "15m", 30 to "30m")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        warningChoices.forEach { (mins, label) ->
                            val selected = warningMinutesBefore == mins
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 42.dp)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (selected) palette.primary
                                        else palette.surfaceElevated.copy(alpha = 0.72f)
                                    )
                                    .clickable {
                                        haptics.tick()
                                        warningMinutesBefore = mins
                                    }
                                    .padding(horizontal = 11.dp)
                                    .testTag("schedule_warning_option_$mins"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) palette.onPrimary else palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                thickness = 0.75.dp,
                color = palette.borderHighlight.copy(alpha = 0.28f)
            )

            // Pinned Action Footer (never clipped on smaller viewports)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.9f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Transparent)
                        .border(0.85.dp, palette.borderHighlight.copy(alpha = 0.55f), RoundedCornerShape(50))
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
                        .height(46.dp)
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
                                    warningMinutesBefore = warningMinutesBefore,
                                    subjectId = selectedSubjectId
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
                                    warningMinutesBefore = warningMinutesBefore,
                                    subjectId = selectedSubjectId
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
                        modifier = Modifier.size(16.dp)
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
        targetValue = if (selected) palette.primary.copy(alpha = 0.14f) else palette.background.copy(alpha = 0.56f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "time_slot_bg_$label"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary.copy(alpha = 0.72f) else palette.borderHighlight.copy(alpha = 0.34f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "time_slot_border_$label"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(bg, shape)
            .border(width = if (selected) 1.dp else 0.75.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.1.sp,
                color = if (selected) palette.primary else palette.textSecondary
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.primary)
                )
            }
        }
        Text(
            text = timeText,
            fontFamily = palette.numeralFont,
            fontSize = 17.sp,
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
    val containerShape = remember { RoundedCornerShape(22.dp) }

    val isPm = hour24 >= 12
    val hour12 = toHour12(hour24)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(palette.background.copy(alpha = 0.56f), containerShape)
            .border(0.75.dp, palette.borderHighlight.copy(alpha = 0.34f), containerShape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textSecondary.copy(alpha = 0.55f),
            modifier = Modifier.padding(top = 12.dp)
        )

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

        Column(
            modifier = Modifier
                .padding(top = 12.dp)
                .width(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.surfaceElevated.copy(alpha = 0.72f))
                .padding(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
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
                        .height(38.dp)
                        .clip(RoundedCornerShape(13.dp))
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) palette.onPrimary else palette.textSecondary
                    )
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
    val itemHeight = 34.dp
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

    LaunchedEffect(syncKey, selectedValue) {
        val visibleMod = ((centeredIndex % count) + count) % count
        if (visibleMod != currentIdx && !listState.isScrollInProgress) {
            listState.scrollToItem(middleBase + currentIdx)
        }
    }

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
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 9.sp,
            letterSpacing = 1.sp,
            color = palette.textSecondary
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(8.dp))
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
                tint = palette.textSecondary.copy(alpha = 0.78f),
                modifier = Modifier.size(17.dp)
            )
        }

        // Open-air snapping drum with subtle tonal selection band (zero heavy nested boxes)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight * 3)
                .clip(RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .height(itemHeight)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.primary.copy(alpha = 0.14f))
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
                            fontFamily = palette.numeralFont,
                            fontSize = if (isCenter) 21.sp else 14.sp,
                            fontWeight = if (isCenter) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCenter) palette.textPrimary else palette.textSecondary.copy(alpha = 0.42f),
                            modifier = Modifier
                                .graphicsLayer {
                                    alpha = if (isCenter) 1f else 0.50f
                                }
                                .then(if (isCenter) Modifier.testTag(valueTag) else Modifier)
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .clip(RoundedCornerShape(8.dp))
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
                tint = palette.textSecondary.copy(alpha = 0.78f),
                modifier = Modifier.size(17.dp)
            )
        }
    }
}
