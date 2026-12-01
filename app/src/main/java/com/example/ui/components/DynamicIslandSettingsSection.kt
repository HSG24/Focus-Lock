package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import android.content.Intent
import android.provider.Settings
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.TouchApp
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.DynamicIslandCoexistenceMode
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsRepository
import com.example.data.FocusSettingsState
import com.example.service.DynamicIslandManager
import com.example.service.FocusPowerBlockerAccessibilityService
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
    val isAlignmentGuideActive = islandUiState.alignmentGuideActive
    var expandedTipKey by remember { mutableStateOf<String?>(null) }

    val controlsAlpha by animateFloatAsState(
        targetValue = if (masterEnabled) 1f else 0.38f,
        label = "di_master_controls_alpha"
    )

    // Refresh Accessibility service status whenever user returns from Android Accessibility Settings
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

    fun triggerRealAlignmentGuide() {
        if (masterEnabled && canShowOverlay) {
            DynamicIslandManager.showAlignmentGuide(context)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // 1. Master Dynamic Island On/Off Card at the top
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
                text = "Turn off to disable all Focus Lock islands at once. Notification summaries fall back to the in-app popup and essential apps use the floating return button."
            )
        }

        // Everything below dims and disables cleanly when master Dynamic Island is OFF
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(controlsAlpha),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Island Theme
            ThemedSettingsSectionCard(
                title = "THEME",
                trailingAction = {
                    InfoTipIconButton(
                        expanded = expandedTipKey == "theme",
                        contentDescription = "About Island Theme",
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
                        text = "Independent from your app theme. Dot uses monochrome OLED with crimson accents; Material You adapts to your wallpaper colors."
                    )
                }
            }

            // 3. Position & Size + Show Live Preview directly underneath
            ThemedSettingsSectionCard(
                title = "POSITION & SIZE",
                trailingAction = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isAlignmentGuideActive || isLivePreviewActive) {
                            Text(
                                text = if (isAlignmentGuideActive) "ALIGNING" else "LIVE",
                                fontFamily = JetBrainsMono,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            )
                        }
                        InfoTipIconButton(
                            expanded = expandedTipKey == "position",
                            contentDescription = "About Position and Size",
                            onClick = { toggleTip("position") }
                        )
                    }
                }
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpandableInfoTip(
                        visible = expandedTipKey == "position",
                        text = "Adjusting any slider flashes a white outline pill at the exact spot where your real Dynamic Island appears so you can line it up with your camera cutout."
                    )

                    if (!hasOverlayPermission) {
                        SettingsActionButton(
                            text = "Allow Display Over Apps",
                            icon = Icons.Outlined.Layers,
                            style = SettingsButtonStyle.PRIMARY,
                            enabled = masterEnabled,
                            onClick = onOpenOverlaySettings,
                            testTag = "di_grant_overlay_button"
                        )
                        ThemedDivider(palette = palette)
                    }

                    if (!isA11yReady) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SettingsActionButton(
                                text = "Enable Cutout Taps & Auto Split",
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
                                text = "Turn on Focus Lock in Accessibility so cutout taps work above the status bar and Auto Split tracks other island apps.",
                                style = MaterialTheme.typography.bodyMedium,
                                fontSize = 11.sp,
                                lineHeight = 15.sp,
                                color = palette.textSecondary
                            )
                        }
                        ThemedDivider(palette = palette)
                    }

                    // Horizontal X Position
                    var lastXBucket by remember {
                        mutableIntStateOf((settingsState.dynamicIslandOffsetXFraction * 20f).roundToInt())
                    }
                    val xPercent = (settingsState.dynamicIslandOffsetXFraction * 100f).roundToInt()
                    val xLabel = when {
                        abs(xPercent) <= 2 -> "Center"
                        xPercent < 0 -> "L ${abs(xPercent)}%"
                        else -> "R ${xPercent}%"
                    }

                    CompactAdjustmentRow(
                        label = "Horizontal",
                        valueBadge = xLabel,
                        resetLabel = if (abs(xPercent) > 2) "Reset" else null,
                        enabled = masterEnabled,
                        onReset = {
                            haptics.confirm()
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, 0f)
                            triggerRealAlignmentGuide()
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
                            triggerRealAlignmentGuide()
                        },
                        decreaseIcon = Icons.Outlined.ChevronLeft,
                        decreaseDescription = "Move island left",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandOffsetXFraction - 0.05f).coerceIn(-1f, 1f)
                            val snapped = if (abs(next) < 0.03f) 0f else next
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, snapped)
                            triggerRealAlignmentGuide()
                        },
                        increaseIcon = Icons.Outlined.ChevronRight,
                        increaseDescription = "Move island right",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandOffsetXFraction + 0.05f).coerceIn(-1f, 1f)
                            val snapped = if (abs(next) < 0.03f) 0f else next
                            FocusSettingsRepository.setDynamicIslandOffsetXFraction(context, snapped)
                            triggerRealAlignmentGuide()
                        },
                        testTag = "di_offset_x_slider"
                    )

                    ThemedDivider(palette = palette)

                    // Vertical Y Offset
                    var lastYOffset by remember { mutableIntStateOf(settingsState.dynamicIslandTopOffsetDp) }
                    CompactAdjustmentRow(
                        label = "Vertical",
                        valueBadge = "${settingsState.dynamicIslandTopOffsetDp}dp",
                        resetLabel = if (settingsState.dynamicIslandTopOffsetDp != FocusSettingsRepository.DEFAULT_DI_TOP_OFFSET_DP) "Reset" else null,
                        enabled = masterEnabled,
                        onReset = {
                            haptics.confirm()
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(
                                context,
                                FocusSettingsRepository.DEFAULT_DI_TOP_OFFSET_DP
                            )
                            triggerRealAlignmentGuide()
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
                            triggerRealAlignmentGuide()
                        },
                        decreaseIcon = Icons.Outlined.KeyboardArrowUp,
                        decreaseDescription = "Move island up",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandTopOffsetDp - 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                                FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                            )
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                            triggerRealAlignmentGuide()
                        },
                        increaseIcon = Icons.Outlined.KeyboardArrowDown,
                        increaseDescription = "Move island down",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandTopOffsetDp + 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_TOP_OFFSET_DP,
                                FocusSettingsRepository.MAX_DI_TOP_OFFSET_DP
                            )
                            FocusSettingsRepository.setDynamicIslandTopOffsetDp(context, next)
                            triggerRealAlignmentGuide()
                        },
                        testTag = "di_top_offset_slider"
                    )

                    ThemedDivider(palette = palette)

                    // Island Width (50% compact .. 100% max)
                    var lastScalePct by remember {
                        mutableIntStateOf((settingsState.dynamicIslandScale * 100f).roundToInt())
                    }
                    val scalePct = (settingsState.dynamicIslandScale * 100f).roundToInt()
                    val defaultScalePct = (FocusSettingsRepository.DEFAULT_DI_SCALE * 100f).roundToInt()
                    CompactAdjustmentRow(
                        label = "Width",
                        valueBadge = "${scalePct}%",
                        resetLabel = if (scalePct != defaultScalePct) "Reset" else null,
                        enabled = masterEnabled,
                        onReset = {
                            haptics.confirm()
                            FocusSettingsRepository.setDynamicIslandScale(
                                context,
                                FocusSettingsRepository.DEFAULT_DI_SCALE
                            )
                            triggerRealAlignmentGuide()
                        },
                        value = settingsState.dynamicIslandScale.coerceIn(
                            FocusSettingsRepository.MIN_DI_SCALE,
                            FocusSettingsRepository.MAX_DI_SCALE
                        ),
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
                            triggerRealAlignmentGuide()
                        },
                        decreaseIcon = Icons.Outlined.Remove,
                        decreaseDescription = "Decrease island width",
                        onDecrease = {
                            haptics.tick()
                            val next = (((settingsState.dynamicIslandScale - 0.05f) * 20f).roundToInt() / 20f).coerceIn(
                                FocusSettingsRepository.MIN_DI_SCALE,
                                FocusSettingsRepository.MAX_DI_SCALE
                            )
                            FocusSettingsRepository.setDynamicIslandScale(context, next)
                            triggerRealAlignmentGuide()
                        },
                        increaseIcon = Icons.Outlined.Add,
                        increaseDescription = "Increase island width",
                        onIncrease = {
                            haptics.tick()
                            val next = (((settingsState.dynamicIslandScale + 0.05f) * 20f).roundToInt() / 20f).coerceIn(
                                FocusSettingsRepository.MIN_DI_SCALE,
                                FocusSettingsRepository.MAX_DI_SCALE
                            )
                            FocusSettingsRepository.setDynamicIslandScale(context, next)
                            triggerRealAlignmentGuide()
                        },
                        testTag = "di_scale_slider"
                    )

                    ThemedDivider(palette = palette)

                    // Island Height (28dp .. 46dp, default 34dp)
                    var lastHeightDp by remember { mutableIntStateOf(settingsState.dynamicIslandHeightDp) }
                    CompactAdjustmentRow(
                        label = "Height",
                        valueBadge = "${settingsState.dynamicIslandHeightDp}dp",
                        resetLabel = if (settingsState.dynamicIslandHeightDp != FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP) "Reset" else null,
                        enabled = masterEnabled,
                        onReset = {
                            haptics.confirm()
                            FocusSettingsRepository.setDynamicIslandHeightDp(
                                context,
                                FocusSettingsRepository.DEFAULT_DI_HEIGHT_DP
                            )
                            triggerRealAlignmentGuide()
                        },
                        value = settingsState.dynamicIslandHeightDp.toFloat(),
                        valueRange = FocusSettingsRepository.MIN_DI_HEIGHT_DP.toFloat()..
                            FocusSettingsRepository.MAX_DI_HEIGHT_DP.toFloat(),
                        onValueChange = { raw ->
                            val next = raw.roundToInt().coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            if (next != lastHeightDp) {
                                lastHeightDp = next
                                haptics.tick()
                            }
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                            triggerRealAlignmentGuide()
                        },
                        decreaseIcon = Icons.Outlined.Remove,
                        decreaseDescription = "Decrease island height",
                        onDecrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandHeightDp - 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                            triggerRealAlignmentGuide()
                        },
                        increaseIcon = Icons.Outlined.Add,
                        increaseDescription = "Increase island height",
                        onIncrease = {
                            haptics.tick()
                            val next = (settingsState.dynamicIslandHeightDp + 1).coerceIn(
                                FocusSettingsRepository.MIN_DI_HEIGHT_DP,
                                FocusSettingsRepository.MAX_DI_HEIGHT_DP
                            )
                            FocusSettingsRepository.setDynamicIslandHeightDp(context, next)
                            triggerRealAlignmentGuide()
                        },
                        testTag = "di_height_slider"
                    )

                    ThemedDivider(palette = palette)

                    // Coexistence with other Dynamic Island apps
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Other Island Apps",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                InfoTipIconButton(
                                    expanded = expandedTipKey == "coexistence",
                                    contentDescription = "About Other Island Apps",
                                    onClick = { toggleTip("coexistence") }
                                )
                            }
                            Text(
                                text = settingsState.dynamicIslandCoexistenceMode.shortLabel,
                                fontFamily = JetBrainsMono,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .background(palette.surfaceElevated.copy(alpha = 0.85f))
                                .border(0.75.dp, palette.border, RoundedCornerShape(50))
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            DynamicIslandCoexistenceMode.entries.forEach { mode ->
                                val selected = settingsState.dynamicIslandCoexistenceMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(if (selected) palette.primary else Color.Transparent)
                                        .clickable(enabled = masterEnabled) {
                                            haptics.segment()
                                            FocusSettingsRepository.setDynamicIslandCoexistenceMode(context, mode)
                                            triggerRealAlignmentGuide()
                                        }
                                        .testTag("di_coexistence_${mode.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.shortLabel,
                                        fontFamily = JetBrainsMono,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) palette.onPrimary else palette.textSecondary
                                    )
                                }
                            }
                        }

                        ExpandableInfoTip(
                            visible = expandedTipKey == "coexistence",
                            text = "Auto Split mirrors iOS twin-island behavior: when another app shows an active island (Hotspot, Music, Calls), Focus Lock detaches into a sleek side bubble right next to it on the exact same row — taking zero vertical space — and returns to center as soon as it closes. Side Bubble keeps it permanently docked beside your cutout; Cutout always stays centered."
                        )
                    }

                    if (canShowOverlay) {
                        ThemedDivider(palette = palette)

                        SettingsActionButton(
                            text = if (isLivePreviewActive) "Hide Live Preview" else "Show Live Preview",
                            icon = if (isLivePreviewActive) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            style = if (isLivePreviewActive) SettingsButtonStyle.PRIMARY else SettingsButtonStyle.SECONDARY,
                            enabled = masterEnabled,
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
                }
            }

            // 4. Modules — minimal single-line switches with tap-to-reveal info tips
            ThemedSettingsSectionCard(title = "MODULES") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Module 1: Essential App Mode
                    MinimalModuleToggleRow(
                        title = "Essential App Mode",
                        checked = settingsState.dynamicIslandEssentialAppEnabled,
                        enabled = masterEnabled,
                        tipExpanded = expandedTipKey == "mod_essential",
                        tipText = "Shows your live focus timer while inside an allowed app. Tap the island once to jump straight back to the Focus Lock screen.",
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

                    // Module 2: Schedule Countdown Warning
                    val warningMins = settingsState.dynamicIslandScheduleWarningMinutes
                    MinimalModuleToggleRow(
                        title = "Schedule Warning",
                        valueChip = if (settingsState.dynamicIslandScheduleWarningEnabled) "${warningMins}m" else null,
                        checked = settingsState.dynamicIslandScheduleWarningEnabled,
                        enabled = masterEnabled,
                        tipExpanded = expandedTipKey == "mod_schedule",
                        tipText = "Displays a compact countdown timer before a scheduled lock starts. Tap to expand and tap Start Now to lock early.",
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

                    // Module 3: Streak, Goal & Rank Celebrations
                    val staySec = settingsState.dynamicIslandCelebrationDurationSec
                    MinimalModuleToggleRow(
                        title = "Milestone Celebrations",
                        valueChip = if (settingsState.dynamicIslandCelebrationEnabled) "${staySec}s" else null,
                        checked = settingsState.dynamicIslandCelebrationEnabled,
                        enabled = masterEnabled,
                        tipExpanded = expandedTipKey == "mod_celebration",
                        tipText = "Celebrates streaks, daily goal hits, and rank-ups in the island. If earned during a lock, it waits until your phone is unlocked.",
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

                    ThemedDivider(palette = palette)

                    // Module 4: Notification Summary Island
                    MinimalModuleToggleRow(
                        title = "Notification Summary",
                        checked = settingsState.dynamicIslandNotificationSummaryEnabled,
                        enabled = masterEnabled,
                        tipExpanded = expandedTipKey == "mod_notif",
                        tipText = "Holds your silenced notification digest in the island after a session instead of popping up in-app. Tap to expand & scroll; stays until you tap OK.",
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
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.textPrimary,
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

        ExpandableInfoTip(visible = tipExpanded, text = tipText)
    }
}

@Composable
private fun CompactAdjustmentRow(
    label: String,
    valueBadge: String,
    resetLabel: String?,
    enabled: Boolean,
    onReset: () -> Unit,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    decreaseIcon: ImageVector,
    decreaseDescription: String,
    onDecrease: () -> Unit,
    increaseIcon: ImageVector,
    increaseDescription: String,
    onIncrease: () -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (resetLabel != null) {
                    Text(
                        text = resetLabel,
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.surfaceElevated)
                            .border(0.75.dp, palette.border, RoundedCornerShape(50))
                            .clickable(enabled = enabled, onClick = onReset)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = valueBadge,
                    fontFamily = JetBrainsMono,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primary
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NudgeStepButton(
                icon = decreaseIcon,
                contentDescription = decreaseDescription,
                enabled = enabled,
                onClick = onDecrease,
                testTag = "${testTag}_dec"
            )
            Slider(
                value = value,
                enabled = enabled,
                onValueChange = onValueChange,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = palette.primary,
                    activeTrackColor = palette.primary,
                    inactiveTrackColor = palette.borderHighlight
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(34.dp)
                    .testTag(testTag)
            )
            NudgeStepButton(
                icon = increaseIcon,
                contentDescription = increaseDescription,
                enabled = enabled,
                onClick = onIncrease,
                testTag = "${testTag}_inc"
            )
        }
    }
}

@Composable
private fun NudgeStepButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val palette = LocalFocusTheme.current
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = palette.surfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(0.75.dp, palette.border),
        modifier = Modifier
            .size(34.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DynamicIslandThemeOptionCard(
    theme: DynamicIslandTheme,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val spec = rememberDynamicIslandVisualSpec(theme)
    val shape = remember { RoundedCornerShape(18.dp) }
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
            .border(if (selected) 1.3.dp else 0.75.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onSelect)
            .padding(horizontal = 11.dp, vertical = 10.dp)
            .testTag("di_theme_option_${theme.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Miniature capsule swatch
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF060709)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(18.dp)
                    .width(82.dp)
                    .clip(RoundedCornerShape(50))
                    .background(spec.smallPillFill)
                    .border(0.8.dp, spec.smallPillBorder, RoundedCornerShape(50))
                    .padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(spec.dotLedColor)
                )
                Text(
                    text = "05:00",
                    fontFamily = JetBrainsMono,
                    fontSize = 8.sp,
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
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Selected",
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
