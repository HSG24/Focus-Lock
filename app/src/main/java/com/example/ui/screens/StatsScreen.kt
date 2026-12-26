package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FocusSettingsRepository
import com.example.data.FocusStatsRepository
import com.example.data.FocusSubjectRepository
import com.example.data.FocusXpRepository
import com.example.data.ShareRepository
import com.example.data.StatsSyncStatus
import com.example.data.StatsTimeframe
import com.example.isSameDay
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.components.FocusHeatmapCard
import com.example.ui.components.ScenicPageVariant
import com.example.ui.components.StatsDateNavigatorSection
import com.example.ui.components.StatsSubjectBreakdownCard
import com.example.ui.components.StatsSubjectFilterStrip
import com.example.ui.components.StatsSyncStatusBadge
import com.example.ui.components.StatsTimeOfDayRhythmCard
import com.example.ui.components.StatsTimeframeSwitcher
import com.example.ui.components.SubjectQuickPickerSheet
import com.example.ui.components.ThemeBackdropLayer
import com.example.ui.components.ThemeScenicBackdropOverlay
import com.example.ui.components.TopBarRankXpPill
import com.example.ui.components.UnifiedBentoMetricsGrid
import com.example.ui.components.UnifiedHeroInfographicCard
import com.example.ui.components.focusGlassPanel
import com.example.ui.components.obsidianGlassRim
import com.example.ui.components.rememberFocusHaptics
import com.example.ui.components.rememberLazyListScrollOffsetProvider
import com.example.ui.components.rememberSpringPressScale
import com.example.ui.theme.LocalFocusTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    dailyGoalMinutes: Long,
    onOpenShare: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberFocusHaptics()
    val palette = LocalFocusTheme.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val statsState by FocusStatsRepository.observe(context).collectAsStateWithLifecycle()
    val xpState by FocusXpRepository.observe(context).collectAsStateWithLifecycle()
    val subjectState by FocusSubjectRepository.observe(context).collectAsStateWithLifecycle()

    var selectedTimeframe by remember { mutableStateOf(StatsTimeframe.DAY) }
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    var selectedBucketIndex by remember { mutableStateOf<Int?>(null) }
    var selectedSubjectFilterId by remember { mutableStateOf<String?>(null) }
    var isManualRefreshing by remember { mutableStateOf(false) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showRankXpSheet by remember { mutableStateOf(false) }
    var showSubjectManagerSheet by remember { mutableStateOf(false) }
    var showGoalDialog by remember { mutableStateOf(false) }
    var goalInputText by remember(dailyGoalMinutes) {
        mutableStateOf(dailyGoalMinutes.toString())
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                FocusStatsRepository.refreshNow(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val report = remember(
        statsState.sessions,
        selectedTimeframe,
        selectedDate,
        dailyGoalMinutes,
        selectedSubjectFilterId,
        subjectState.subjects
    ) {
        FocusStatsRepository.buildPeriodReport(
            sessions = statsState.sessions,
            timeframe = selectedTimeframe,
            selectedDate = selectedDate,
            dailyGoalMinutes = dailyGoalMinutes,
            subjectFilterId = selectedSubjectFilterId,
            knownSubjects = subjectState.subjects
        )
    }

    val heatmapData = remember(
        statsState.sessions,
        dailyGoalMinutes,
        selectedSubjectFilterId,
        subjectState.subjects
    ) {
        FocusStatsRepository.buildHeatmapData(
            sessions = statsState.sessions,
            dailyGoalMinutes = dailyGoalMinutes,
            weeksCount = 14,
            subjectFilterId = selectedSubjectFilterId,
            knownSubjects = subjectState.subjects
        )
    }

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

    val pullToRefreshState = rememberPullToRefreshState()
    val listState = rememberLazyListState()
    val scrollOffsetProvider = rememberLazyListScrollOffsetProvider(listState)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding()
            .pointerInput(Unit) {
                detectTapGestures {
                    selectedBucketIndex = null
                }
            }
            .testTag("stats_screen_root")
    ) {
        ThemeBackdropLayer(
            palette = palette,
            showBottomDecorations = false,
            scrollOffsetProvider = scrollOffsetProvider
        )
        ThemeScenicBackdropOverlay(
            variant = ScenicPageVariant.STATS,
            palette = palette,
            scrollOffsetProvider = scrollOffsetProvider
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            PullToRefreshBox(
                isRefreshing = isManualRefreshing || statsState.syncStatus == StatsSyncStatus.SYNCING,
                onRefresh = {
                    haptics.gestureStart()
                    isManualRefreshing = true
                    FocusStatsRepository.refreshNow(context)
                    coroutineScope.launch {
                        delay(550L)
                        isManualRefreshing = false
                        haptics.confirm()
                    }
                },
                state = pullToRefreshState,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = 6.dp,
                        end = 20.dp,
                        bottom = 116.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "stats_header", contentType = "header") {
                        // Calm, minimal top header with circular pill buttons (scrolls with page)
                        Row(
                            modifier = Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(start = 2.dp, top = 8.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Stats",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = palette.displayFont,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                StatsSyncStatusBadge(
                                    syncStatus = statsState.syncStatus,
                                    pendingUploadCount = statsState.pendingUploadCount
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TopBarRankXpPill(
                                    xpState = xpState,
                                    onClick = {
                                        haptics.tap()
                                        selectedBucketIndex = null
                                        showRankXpSheet = true
                                    }
                                )

                                StatsHeaderCircleButton(
                                    icon = Icons.Outlined.Share,
                                    contentDescription = "Share Stats",
                                    onClick = {
                                        haptics.tap()
                                        selectedBucketIndex = null
                                        onOpenShare(selectedDate.timeInMillis)
                                    },
                                    modifier = Modifier.testTag("stats_share_button")
                                )

                                StatsHeaderCircleButton(
                                    icon = Icons.Outlined.CalendarMonth,
                                    contentDescription = "Select Custom Date",
                                    onClick = {
                                        haptics.tap()
                                        selectedBucketIndex = null
                                        showDatePicker = true
                                    },
                                    modifier = Modifier.testTag("calendar_picker_button")
                                )
                            }
                        }
                    }

                    item(key = "timeframe_switcher", contentType = "switcher") {
                        StatsTimeframeSwitcher(
                            selectedTimeframe = selectedTimeframe,
                            onSelectTimeframe = { newTimeframe ->
                                selectedTimeframe = newTimeframe
                                selectedBucketIndex = null
                            },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "date_navigator_strip", contentType = "date_nav") {
                        StatsDateNavigatorSection(
                            report = report,
                            selectedDate = selectedDate,
                            onStepBackward = {
                                selectedBucketIndex = null
                                selectedDate = when (selectedTimeframe) {
                                    StatsTimeframe.DAY -> (selectedDate.clone() as Calendar).apply { add(Calendar.DATE, -1) }
                                    StatsTimeframe.WEEK -> FocusStatsRepository.stepMonthClippedWeekBackward(selectedDate)
                                    StatsTimeframe.MONTH -> (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
                                }
                            },
                            onStepForward = {
                                if (report.canStepForward) {
                                    selectedBucketIndex = null
                                    val now = Calendar.getInstance()
                                    val candidate = when (selectedTimeframe) {
                                        StatsTimeframe.DAY -> (selectedDate.clone() as Calendar).apply { add(Calendar.DATE, 1) }
                                        StatsTimeframe.WEEK -> FocusStatsRepository.stepMonthClippedWeekForward(selectedDate, now)
                                        StatsTimeframe.MONTH -> (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
                                    }
                                    selectedDate = if (candidate.after(now)) now else candidate
                                }
                            },
                            onJumpToToday = {
                                selectedBucketIndex = null
                                selectedDate = Calendar.getInstance()
                            },
                            onOpenCalendarPicker = {
                                showDatePicker = true
                            },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "subject_filter_strip", contentType = "subject_filters") {
                        StatsSubjectFilterStrip(
                            subjects = subjectState.visibleSubjects,
                            breakdown = report.subjectBreakdown,
                            selectedSubjectId = selectedSubjectFilterId,
                            onSelectSubjectFilter = { nextId ->
                                selectedSubjectFilterId = nextId
                                selectedBucketIndex = null
                            },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "unified_hero_infographic", contentType = "hero_infographic") {
                        UnifiedHeroInfographicCard(
                            report = report,
                            dailyGoalMinutes = dailyGoalMinutes,
                            selectedBucketIndex = selectedBucketIndex,
                            onSelectBucket = { idx ->
                                if (idx == null) {
                                    selectedBucketIndex = null
                                } else if ((report.chartBuckets.getOrNull(idx)?.durationMs ?: 0L) > 0L) {
                                    selectedBucketIndex = if (selectedBucketIndex == idx) null else idx
                                }
                            },
                            onScrubBucket = { idx ->
                                if ((report.chartBuckets.getOrNull(idx)?.durationMs ?: 0L) > 0L) {
                                    selectedBucketIndex = idx
                                }
                            },
                            onEditGoal = {
                                goalInputText = dailyGoalMinutes.toString()
                                showGoalDialog = true
                            },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "bento_metrics_grid", contentType = "bento_grid") {
                        val selectedBucket = selectedBucketIndex?.let { idx ->
                            report.chartBuckets.getOrNull(idx)
                        }
                        UnifiedBentoMetricsGrid(
                            report = report,
                            selectedBucket = selectedBucket,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "subject_breakdown_card", contentType = "subject_breakdown") {
                        val unfilteredPeriodMs = remember(report.subjectBreakdown) {
                            report.subjectBreakdown.sumOf { it.totalMs }
                        }
                        StatsSubjectBreakdownCard(
                            breakdown = report.subjectBreakdown,
                            totalUnfilteredMs = unfilteredPeriodMs,
                            selectedSubjectId = selectedSubjectFilterId,
                            onSelectSubjectFilter = { nextId ->
                                selectedSubjectFilterId = nextId
                                selectedBucketIndex = null
                            },
                            onManageSubjects = { showSubjectManagerSheet = true },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "time_of_day_rhythm", contentType = "rhythm_card") {
                        StatsTimeOfDayRhythmCard(
                            distribution = report.timeOfDay,
                            peakWindowLabel = report.peakWindowLabel,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }

                    item(key = "focus_heatmap_card", contentType = "heatmap") {
                        FocusHeatmapCard(
                            heatmap = heatmapData,
                            onJumpToDay = { dayMillis ->
                                selectedBucketIndex = null
                                selectedTimeframe = StatsTimeframe.DAY
                                selectedDate = Calendar.getInstance().apply {
                                    timeInMillis = dayMillis
                                }
                            },
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRankXpSheet) {
        Dialog(
            onDismissRequest = { showRankXpSheet = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            RankCardScreen(
                xpState = xpState,
                dailyGoalMinutes = dailyGoalMinutes,
                onBack = { showRankXpSheet = false },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    if (showSubjectManagerSheet) {
        SubjectQuickPickerSheet(
            subjects = subjectState.visibleSubjects,
            activeSubjectId = subjectState.activeSubjectId,
            todayPerSubjectMs = todayPerSubjectMs,
            onSelectSubject = { selected ->
                FocusSubjectRepository.selectActiveSubject(context, selected.id)
                selectedSubjectFilterId = selected.id
            },
            onDismiss = { showSubjectManagerSheet = false }
        )
    }

    if (showDatePicker) {
        SleekDatePickerDialog(
            initialLocalDateMs = selectedDate.timeInMillis,
            onDateSelected = { localStartOfDayMillis ->
                if (localStartOfDayMillis != null) {
                    haptics.confirm()
                    selectedBucketIndex = null
                    selectedDate = Calendar.getInstance().apply {
                        timeInMillis = localStartOfDayMillis
                    }
                }
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            shape = RoundedCornerShape(30.dp),
            containerColor = palette.modalSurface,
            titleContentColor = palette.textPrimary,
            textContentColor = palette.textSecondary,
            modifier = Modifier.obsidianGlassRim(RoundedCornerShape(30.dp), palette, elevated = true),
            title = { Text("Daily Focus Goal", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Target focus duration in minutes:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                    OutlinedTextField(
                        value = goalInputText,
                        onValueChange = { newValue ->
                            if (newValue.all { it.isDigit() } && newValue.length <= 4) {
                                goalInputText = newValue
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
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.confirm()
                        val parsed = goalInputText.toLongOrNull() ?: 240L
                        if (parsed > 0) {
                            FocusSettingsRepository.setDailyGoalMinutes(context, parsed)
                        }
                        showGoalDialog = false
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    )
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.tap()
                        showGoalDialog = false
                    }
                ) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun StatsHeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberSpringPressScale(interactionSource, pressedScale = 0.90f)

    Box(
        modifier = modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .focusGlassPanel(shape = CircleShape, palette = palette),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleekDatePickerDialog(
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit,
    initialLocalDateMs: Long = System.currentTimeMillis()
) {
    val palette = LocalFocusTheme.current
    val todayUtcMillis = remember {
        ShareRepository.localStartOfDayToUtcPickerMillis(
            ShareRepository.startOfDayMs(System.currentTimeMillis())
        )
    }
    val initialUtcMillis = remember(initialLocalDateMs) {
        ShareRepository.localStartOfDayToUtcPickerMillis(
            ShareRepository.startOfDayMs(initialLocalDateMs)
        )
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis <= todayUtcMillis
            }
        }
    )
    val pickerColors = DatePickerDefaults.colors(
        containerColor = palette.modalSurface,
        titleContentColor = palette.textPrimary,
        headlineContentColor = palette.textPrimary,
        weekdayContentColor = palette.textSecondary,
        subheadContentColor = palette.textSecondary,
        navigationContentColor = palette.textPrimary,
        yearContentColor = palette.textPrimary,
        disabledYearContentColor = palette.textSecondary.copy(alpha = 0.38f),
        currentYearContentColor = palette.primary,
        selectedYearContentColor = palette.onPrimary,
        selectedYearContainerColor = palette.primary,
        dayContentColor = palette.textPrimary,
        disabledDayContentColor = palette.textSecondary.copy(alpha = 0.38f),
        selectedDayContentColor = palette.onPrimary,
        disabledSelectedDayContentColor = palette.onPrimary.copy(alpha = 0.5f),
        selectedDayContainerColor = palette.primary,
        todayContentColor = palette.primary,
        todayDateBorderColor = palette.primary,
        dividerColor = palette.border
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        colors = pickerColors,
        modifier = Modifier.obsidianGlassRim(RoundedCornerShape(28.dp), palette, elevated = true),
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedUtc = datePickerState.selectedDateMillis
                    val localMs = selectedUtc?.let { ShareRepository.utcDatePickerMillisToLocalStartOfDay(it) }
                    onDateSelected(localMs)
                    onDismiss()
                }
            ) {
                Text("OK", color = palette.primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.textSecondary)
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            colors = pickerColors
        )
    }
}
