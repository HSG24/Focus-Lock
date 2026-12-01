package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.data.NotificationBlockerState
import com.example.service.DynamicIslandManager
import com.example.service.DynamicIslandUiState
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun DynamicIslandStudioSubPage(
    settingsState: FocusSettingsState,
    hasOverlayPermission: Boolean,
    onOpenOverlaySettings: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val islandUiState by DynamicIslandManager.uiState.collectAsState()
    val isLivePreviewActive = islandUiState.settingsPreviewActive

    // Automatically close temporary Settings alignment preview when navigating back
    DisposableEffect(Unit) {
        onDispose {
            DynamicIslandManager.hideSettingsPreview(context)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // 1. Live Alignment & Scale Card
        ThemedSettingsSectionCard(
            title = "CAMERA CUTOUT ALIGNMENT",
            trailingAction = {
                Text(
                    text = if (isLivePreviewActive) "LIVE ON SCREEN" else "PREVIEW",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isLivePreviewActive) palette.primary else palette.textSecondary
                )
            }
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Interactive Mock Bezel + Real-Time Dynamic Island Thumbnail
                IslandAlignmentMockPreview(
                    settingsState = settingsState
                )

                if (!hasOverlayPermission) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, palette.primaryBorderTint),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Grant \"Display over other apps\" so Dynamic Island can float over your status bar and camera punch hole.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 12.sp,
                                color = palette.textPrimary
                            )
                            SettingsActionButton(
                                text = "Allow Display Over Apps",
                                icon = Icons.Outlined.Layers,
                                style = SettingsButtonStyle.PRIMARY,
                                onClick = onOpenOverlaySettings,
                                testTag = "di_grant_overlay_button"
                            )
                        }
                    }
                } else {
                    SettingsActionButton(
                        text = if (isLivePreviewActive) "Hide Live Screen Preview" else "Show Live Preview at Punch Hole",
                        icon = if (isLivePreviewActive) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        style = if (isLivePreviewActive) SettingsButtonStyle.PRIMARY else SettingsButtonStyle.SECONDARY,
                        onClick = {
                            if (isLivePreviewActive) {
                                DynamicIslandManager.hideSettingsPreview(context)
                            } else {
                                DynamicIslandManager.showSettingsPreview(context)
                            }
                        },
                        testTag = "di_live_preview_toggle"
                    )
                }

                ThemedDivider(palette = palette)

                // Horizontal X Position Slider
                var lastXBucket by remember { mutableIntStateOf((settingsState.dynamicIslandOffsetXFraction * 20f).roundToInt()) }
                val xPercent = (settingsState.dynamicIslandOffsetXFraction * 100f).roundToInt()
                val xLabel = when {
                    abs(xPercent) <= 2 -> "Center"
                    xPercent < 0 -> "Left ${abs(xPercent)}%"
                    else -> "Right ${xPercent}%"
                }

                IslandSliderBlock(
                    label = "HORIZONTAL POSITION",
                    valueBadge = xLabel,
                    resetLabel = if (abs(xPercent) > 2) "Center" else null,
                    onReset = {
                        haptics.confirm()
                        FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, 0f)
                    },
                    value = settingsState.dynamicIslandOffsetXFraction,
                    valueRange = -1f..1f,
                    onValueChange = { raw ->
                        val snapped = if (abs(raw) < 0.04f) 0f else raw
                        val bucket = (snapped * 20f).roundToInt()
                        if (bucket != lastXBucket) {
                            lastXBucket = bucket
                            haptics.tick()
                        }
                        FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, snapped)
                    },
                    leftHint = "Left Edge",
                    centerHint = "Center",
                    rightHint = "Right Edge",
                    testTag = "di_offset_x_slider"
                )

                ThemedDivider(palette = palette)

                // Vertical Top Y Offset Slider
                var lastYOffset by remember { mutableIntStateOf(settingsState.dynamicIslandTopOffsetDp) }
                IslandSliderBlock(
                    label = "VERTICAL TOP OFFSET",
                    valueBadge = "${settingsState.dynamicIslandTopOffsetDp}dp",
                    resetLabel = if (settingsState.dynamicIslandTopOffsetDp != 6) "Default" else null,
                    onReset = {
                        haptics.confirm()
                        FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, 6)
                    },
                    value = settingsState.dynamicIslandTopOffsetDp.toFloat(),
                    valueRange = FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP.toFloat()..
                        FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP.toFloat(),
                    onValueChange = { raw ->
                        val next = raw.roundToInt().coerceIn(
                            FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                            FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                        )
                        if (next != lastYOffset) {
                            lastYOffset = next
                            haptics.tick()
                        }
                        FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                    },
                    leftHint = "${FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP}dp Top",
                    centerHint = null,
                    rightHint = "${FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP}dp Lower",
                    testTag = "di_top_offset_slider"
                )

                ThemedDivider(palette = palette)

                // Island Size Scale Slider
                var lastScalePct by remember { mutableIntStateOf((settingsState.dynamicIslandScale * 100f).roundToInt()) }
                val scalePct = (settingsState.dynamicIslandScale * 100f).roundToInt()
                IslandSliderBlock(
                    label = "ISLAND SIZE",
                    valueBadge = "${scalePct}%",
                    resetLabel = if (scalePct != 100) "100%" else null,
                    onReset = {
                        haptics.confirm()
                        FocusSettingsRepository.setDynamicIslandScale(context, 1.0f)
                    },
                    value = settingsState.dynamicIslandScale,
                    valueRange = FocusSettingsRepository.MIN_DI_SCALE..FocusSettingsRepository.MAX_DI_SCALE,
                    onValueChange = { raw ->
                        val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(
                            FocusSettingsRepository.MIN_DI_SCALE,
                            FocusSettingsRepository.MAX_DI_SCALE
                        )
                        val pct = (stepped * 100f).roundToInt()
                        if (pct != lastScalePct) {
                            lastScalePct = pct
                            haptics.tick()
                        }
                        FocusSettingsRepository.setDynamicIslandScale(context, stepped)
                    },
                    leftHint = "75% Compact",
                    centerHint = "100%",
                    rightHint = "135% Large",
                    testTag = "di_scale_slider"
                )
            }
        }

        // 2. Independent Island Theme Card
        ThemedSettingsSectionCard(
            title = "ISLAND THEME",
            trailingAction = {
                Text(
                    text = "INDEPENDENT",
                    fontFamily = JetBrainsMono,
                    fontSize = 10.sp,
                    color = palette.textSecondary
                )
            }
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DynamicIslandThemeOptionCard(
                        theme = DynamicIslandTheme.DOT,
                        selected = settingsState.dynamicIslandTheme == DynamicIslandTheme.DOT,
                        onSelect = {
                            haptics.segment()
                            FocusSettingsRepository.setDynamicIslandTheme(context, DynamicIslandTheme.DOT)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DynamicIslandThemeOptionCard(
                        theme = DynamicIslandTheme.MATERIAL_YOU,
                        selected = settingsState.dynamicIslandTheme == DynamicIslandTheme.MATERIAL_YOU,
                        onSelect = {
                            haptics.segment()
                            FocusSettingsRepository.setDynamicIslandTheme(context, DynamicIslandTheme.MATERIAL_YOU)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Dynamic Island keeps its chosen look across Dot, Glass, and Solar Amber app themes.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary
                )
            }
        }

        // 3. Per-Feature Dynamic Islands
        ThemedSettingsSectionCard(title = "DYNAMIC ISLAND MODULES") {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ThemedSettingsSwitchRow(
                    title = "Essential App Mode",
                    subtitle = "Shows timer pill when using allowed apps. Replaces the floating button; tap island to return to lock screen.",
                    checked = settingsState.dynamicIslandEssentialAppEnabled,
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandEssentialAppEnabled(context, enabled)
                        if (!enabled) {
                            DynamicIslandManager.hideEssentialAppMode(context)
                        }
                    },
                    testTag = "switch_di_essential"
                )

                ThemedDivider(palette = palette)

                ThemedSettingsSwitchRow(
                    title = "Schedule Countdown Warning",
                    subtitle = "Counts down before a scheduled lock starts. Tap to open Start Now card; set lead minutes per schedule.",
                    checked = settingsState.dynamicIslandScheduleWarningEnabled,
                    onCheckedChange = { enabled ->
                        FocusSettingsRepository.setDynamicIslandScheduleWarningEnabled(context, enabled)
                        DynamicIslandManager.refreshActiveScheduleWarning(context)
                    },
                    testTag = "switch_di_schedule_warning"
                )

                ThemedDivider(palette = palette)

                ThemedSettingsSwitchRow(
                    title = "Streak, Goal & Rank Celebrations",
                    subtitle = "Shows milestone celebrations after Focus Lock and your phone are unlocked.",
                    checked = settingsState.dynamicIslandCelebrationEnabled,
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.surfaceElevated.copy(alpha = 0.72f))
                            .border(0.75.dp, palette.border, RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = palette.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Celebration Stay Duration",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontSize = 12.5.sp,
                                    color = palette.textPrimary
                                )
                            }
                            Text(
                                text = "${settingsState.dynamicIslandCelebrationDurationSec}s",
                                fontFamily = JetBrainsMono,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(3, 5, 8, 12, 15).forEach { sec ->
                                val selected = settingsState.dynamicIslandCelebrationDurationSec == sec
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (selected) palette.primary else palette.surface.copy(alpha = 0.85f)
                                        )
                                        .border(
                                            width = 0.75.dp,
                                            color = if (selected) palette.primary else palette.border,
                                            shape = RoundedCornerShape(50)
                                        )
                                        .clickable {
                                            haptics.tick()
                                            FocusSettingsRepository.setDynamicIslandCelebrationDurationSec(context, sec)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        fontFamily = JetBrainsMono,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) palette.onPrimary else palette.textSecondary
                                    )
                                }
                            }
                        }

                        var lastDurationSec by remember { mutableIntStateOf(settingsState.dynamicIslandCelebrationDurationSec) }
                        Slider(
                            value = settingsState.dynamicIslandCelebrationDurationSec.toFloat(),
                            onValueChange = { raw ->
                                val sec = raw.roundToInt().coerceIn(
                                    FocusSettingsRepository.MIN_DI_CELEBRATION_SEC,
                                    FocusSettingsRepository.MAX_DI_CELEBRATION_SEC
                                )
                                if (sec != lastDurationSec) {
                                    lastDurationSec = sec
                                    haptics.tick()
                                }
                                FocusSettingsRepository.setDynamicIslandCelebrationDurationSec(context, sec)
                            },
                            valueRange = FocusSettingsRepository.MIN_DI_CELEBRATION_SEC.toFloat()..
                                FocusSettingsRepository.MAX_DI_CELEBRATION_SEC.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.primary,
                                activeTrackColor = palette.primary,
                                inactiveTrackColor = palette.borderHighlight
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("di_celebration_duration_slider")
                        )
                    }
                }

                ThemedDivider(palette = palette)

                ThemedSettingsSwitchRow(
                    title = "Notification Summary Island",
                    subtitle = "Shows silenced alerts in Dynamic Island after unlock until you read them and tap OK (turn off for in-app popup).",
                    checked = settingsState.dynamicIslandNotificationSummaryEnabled,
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

@Composable
private fun IslandAlignmentMockPreview(
    settingsState: FocusSettingsState
) {
    val palette = LocalFocusTheme.current
    val spec = rememberDynamicIslandVisualSpec(settingsState.dynamicIslandTheme)
    val previewUi = remember { DynamicIslandUiState(settingsPreviewActive = true) }
    val emptyBlocker = remember { NotificationBlockerState() }
    val nowMs = remember { System.currentTimeMillis() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(78.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xFF06070A))
            .border(1.dp, palette.borderHighlight.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        val availPx = constraints.maxWidth.toFloat()
        val maxShiftPx = availPx * 0.24f
        val xOffsetPx = (settingsState.dynamicIslandOffsetXFraction.coerceIn(-1f, 1f) * maxShiftPx).roundToInt()
        val yOffsetPx = ((settingsState.dynamicIslandTopOffsetDp / 32f) * 14f).roundToInt()

        // Status bar time & signal markers for punch-hole context
        Text(
            text = "9:41",
            fontFamily = JetBrainsMono,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.textSecondary,
            modifier = Modifier.align(Alignment.TopStart).padding(top = 6.dp)
        )
        Text(
            text = "5G  100%",
            fontFamily = JetBrainsMono,
            fontSize = 10.sp,
            color = palette.textSecondary.copy(alpha = 0.78f),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 7.dp)
        )

        SmallDynamicIslandPill(
            uiState = previewUi,
            spec = spec,
            blockerState = emptyBlocker,
            nowMs = nowMs,
            scale = (settingsState.dynamicIslandScale * 0.88f).coerceIn(0.68f, 1.15f),
            onClick = {},
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(x = xOffsetPx, y = yOffsetPx) }
        )

        Text(
            text = "TOP STATUS BAR SIMULATOR",
            fontFamily = JetBrainsMono,
            fontSize = 9.sp,
            letterSpacing = 0.9.sp,
            color = palette.textSecondary.copy(alpha = 0.6f),
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun IslandSliderBlock(
    label: String,
    valueBadge: String,
    resetLabel: String?,
    onReset: () -> Unit,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    leftHint: String,
    centerHint: String?,
    rightHint: String,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textSecondary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (resetLabel != null) {
                    Text(
                        text = resetLabel,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.surfaceElevated)
                            .border(0.75.dp, palette.border, RoundedCornerShape(50))
                            .clickable(onClick = onReset)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.primaryContainer
                ) {
                    Text(
                        text = valueBadge,
                        fontFamily = JetBrainsMono,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = palette.primary,
                activeTrackColor = palette.primary,
                inactiveTrackColor = palette.borderHighlight
            ),
            modifier = Modifier.fillMaxWidth().testTag(testTag)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = leftHint,
                fontFamily = JetBrainsMono,
                fontSize = 9.5.sp,
                color = palette.textSecondary
            )
            if (centerHint != null) {
                Text(
                    text = centerHint,
                    fontFamily = JetBrainsMono,
                    fontSize = 9.5.sp,
                    color = palette.textSecondary
                )
            }
            Text(
                text = rightHint,
                fontFamily = JetBrainsMono,
                fontSize = 9.5.sp,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun DynamicIslandThemeOptionCard(
    theme: DynamicIslandTheme,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val spec = rememberDynamicIslandVisualSpec(theme)
    val shape = remember { RoundedCornerShape(20.dp) }
    val borderColor by animateColorAsState(
        targetValue = if (selected) palette.primary else palette.border,
        animationSpec = spring(stiffness = 400f),
        label = "di_theme_border"
    )

    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) palette.primaryContainer.copy(alpha = 0.55f)
                else palette.surfaceElevated.copy(alpha = 0.65f)
            )
            .border(if (selected) 1.4.dp else 0.85.dp, borderColor, shape)
            .clickable(onClick = onSelect)
            .padding(12.dp)
            .testTag("di_theme_option_${theme.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Miniature capsule swatch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF060709)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(22.dp)
                    .width(98.dp)
                    .clip(RoundedCornerShape(50))
                    .background(spec.smallPillFill)
                    .border(0.9.dp, spec.smallPillBorder, RoundedCornerShape(50))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(spec.dotLedColor)
                )
                Icon(
                    imageVector = Icons.Outlined.CenterFocusWeak,
                    contentDescription = null,
                    tint = spec.palette.textSecondary.copy(alpha = 0.6f),
                    modifier = Modifier.size(10.dp)
                )
                Text(
                    text = if (theme == DynamicIslandTheme.DOT) "DOT" else "MAT U",
                    fontFamily = spec.palette.displayFont,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = spec.palette.textPrimary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = theme.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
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

        Text(
            text = theme.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            color = palette.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
