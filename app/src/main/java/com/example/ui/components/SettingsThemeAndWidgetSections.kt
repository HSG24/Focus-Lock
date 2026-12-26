package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AddToHomeScreen
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.FocusScheduleRepository
import com.example.data.FocusSettingsState
import com.example.data.FocusXpState
import com.example.data.NothingWidgetKind
import com.example.data.WidgetCornerStyle
import com.example.data.WidgetStudioRepository
import com.example.data.WidgetSurfaceStyle
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import com.example.widget.NothingClockWidgetReceiver
import com.example.widget.NothingFocusWidgetReceiver
import com.example.widget.NothingGoalBarWidgetReceiver
import com.example.widget.NothingHeatmapWidgetReceiver
import com.example.widget.NothingScheduleWidgetReceiver
import com.example.widget.NothingStreakRankWidgetReceiver
import kotlinx.coroutines.delay

enum class SettingsButtonStyle {
    PRIMARY,
    SECONDARY
}

@Composable
fun ThemedSettingsSectionCard(
    title: String,
    trailingAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val palette = LocalFocusTheme.current
    val cardShape = remember { RoundedCornerShape(24.dp) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemedSectionHeader(
            title = title,
            palette = palette,
            trailing = trailingAction,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .focusGlassPanel(
                    shape = cardShape,
                    palette = palette
                )
        ) {
            content()
        }
    }
}

/**
 * Unified industrial-grade pill button used across every action in Settings for total visual consistency.
 */
@Composable
fun SettingsActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: SettingsButtonStyle = SettingsButtonStyle.SECONDARY,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTag: String? = null
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val shape = remember { RoundedCornerShape(50) }
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberSpringPressScale(interaction, pressedScale = 0.965f)

    val containerColor = when (style) {
        SettingsButtonStyle.PRIMARY -> palette.primary
        SettingsButtonStyle.SECONDARY -> palette.surfaceElevated.copy(alpha = 0.92f)
    }
    val contentColor = when (style) {
        SettingsButtonStyle.PRIMARY -> palette.onPrimary
        SettingsButtonStyle.SECONDARY -> palette.textPrimary
    }
    val iconTint = when (style) {
        SettingsButtonStyle.PRIMARY -> palette.onPrimary
        SettingsButtonStyle.SECONDARY -> palette.primary
    }
    val borderColor = when (style) {
        SettingsButtonStyle.PRIMARY -> Color.White.copy(alpha = 0.24f)
        SettingsButtonStyle.SECONDARY -> palette.borderHighlight.copy(alpha = 0.65f)
    }

    val appliedModifier = modifier
        .fillMaxWidth()
        .height(50.dp)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            alpha = if (enabled) 1f else 0.55f
        }
        .then(
            if (palette.isLiquidGlass && style == SettingsButtonStyle.SECONDARY) {
                Modifier.focusGlassPanel(shape = shape, palette = palette, elevated = true, showOrnaments = false)
            } else {
                Modifier
                    .clip(shape)
                    .background(containerColor, shape)
                    .border(0.85.dp, borderColor, shape)
            }
        )
        .clickable(
            enabled = enabled && !isLoading,
            interactionSource = interaction,
            indication = null
        ) {
            haptics.tap()
            onClick()
        }
        .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)

    Row(
        modifier = appliedModifier.padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = iconTint
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Clean, minimal Settings navigation row with uniform icon badge, title, concise subtitle,
 * optional status badge pill, and trailing chevron.
 */
@Composable
fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color? = null,
    testTag: String? = null
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val rowBg by animateColorAsState(
        targetValue = if (isPressed) palette.surfaceElevated.copy(alpha = 0.55f) else Color.Transparent,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
        label = "settings_nav_row_bg"
    )
    val badgeTint = badgeColor ?: palette.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(rowBg)
            .clickable(
                interactionSource = interaction,
                indication = null
            ) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    if (palette.isLiquidGlass) {
                        Modifier.focusGlassPanel(shape = RoundedCornerShape(10.dp), palette = palette, elevated = true, showOrnaments = false)
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.surfaceElevated)
                            .border(0.75.dp, palette.border.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(17.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeText != null) {
            Text(
                text = badgeText,
                fontFamily = JetBrainsMono,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = badgeTint,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeTint.copy(alpha = 0.13f))
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = palette.textSecondary.copy(alpha = 0.7f),
            modifier = Modifier.size(19.dp)
        )
    }
}

/**
 * Shared sub-page header with circular back button and display title.
 */
@Composable
fun SettingsSubPageHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val backInteraction = remember { MutableInteractionSource() }
    val backScale = rememberSpringPressScale(backInteraction, pressedScale = 0.9f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .graphicsLayer {
                    scaleX = backScale
                    scaleY = backScale
                }
                .then(
                    if (palette.isLiquidGlass) {
                        Modifier.focusGlassPanel(shape = CircleShape, palette = palette, elevated = true, showOrnaments = false)
                    } else {
                        Modifier
                            .clip(CircleShape)
                            .background(palette.surfaceElevated.copy(alpha = 0.9f))
                            .border(0.85.dp, palette.borderHighlight.copy(alpha = 0.6f), CircleShape)
                    }
                )
                .clickable(
                    interactionSource = backInteraction,
                    indication = null
                ) {
                    haptics.tap()
                    onBack()
                }
                .testTag("settings_subpage_back_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Back to Settings",
                tint = palette.textPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontFamily = palette.displayFont,
                fontSize = 20.sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 12.sp,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun ThemedSettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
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
                .padding(end = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = palette.textSecondary
            )
        }
        Switch(
            checked = checked,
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

/**
 * Clean 3-column visual theme picker for Dot, Glass, and Solar Amber.
 */
@Composable
fun CompactThemeStrip(
    selectedTheme: AppVisualTheme,
    onSelectTheme: (AppVisualTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val cardShape = remember { RoundedCornerShape(18.dp) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppVisualTheme.entries.forEach { themeOption ->
            val preview = remember(themeOption) { FocusThemePalette.from(themeOption) }
            val isSelected = selectedTheme == themeOption
            val interaction = remember { MutableInteractionSource() }
            val scale = rememberSpringPressScale(interaction, pressedScale = 0.95f)
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) preview.primary else palette.borderHighlight.copy(alpha = 0.45f),
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "theme_tile_border_${themeOption.id}"
            )
            val tileBg by animateColorAsState(
                targetValue = if (isSelected) {
                    preview.primary.copy(alpha = 0.10f)
                } else {
                    palette.surfaceElevated.copy(alpha = 0.52f)
                },
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "theme_tile_bg_${themeOption.id}"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(cardShape)
                    .background(tileBg, cardShape)
                    .border(
                        width = if (isSelected) 1.4.dp else 0.8.dp,
                        color = borderColor,
                        shape = cardShape
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null
                    ) {
                        if (!isSelected) {
                            haptics.segment()
                            onSelectTheme(themeOption)
                        }
                    }
                    .padding(8.dp)
                    .testTag("theme_option_${themeOption.id}")
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    ThemeMiniArtPreview(
                        theme = themeOption,
                        isSelected = isSelected,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(preview.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Selected ${themeOption.displayName}",
                                tint = preview.onPrimary,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }

                Text(
                    text = themeOption.displayName,
                    fontFamily = preview.displayFont,
                    fontSize = 12.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) palette.textPrimary else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun receiverClassForWidget(kind: NothingWidgetKind): Class<*> = when (kind) {
    NothingWidgetKind.GOAL_RING -> NothingFocusWidgetReceiver::class.java
    NothingWidgetKind.DOT_CLOCK -> NothingClockWidgetReceiver::class.java
    NothingWidgetKind.HEATMAP_MATRIX -> NothingHeatmapWidgetReceiver::class.java
    NothingWidgetKind.NEXT_SCHEDULE -> NothingScheduleWidgetReceiver::class.java
    NothingWidgetKind.GOAL_BAR -> NothingGoalBarWidgetReceiver::class.java
    NothingWidgetKind.STREAK_RANK -> NothingStreakRankWidgetReceiver::class.java
}

private enum class WidgetPinFeedback {
    NONE,
    REQUESTED,
    UNSUPPORTED
}

private fun requestPinWidgetToHomeScreen(context: Context, kind: NothingWidgetKind): WidgetPinFeedback {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return WidgetPinFeedback.UNSUPPORTED
    }
    return runCatching {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) {
            WidgetPinFeedback.UNSUPPORTED
        } else {
            val provider = ComponentName(context, receiverClassForWidget(kind))
            val launched = manager.requestPinAppWidget(provider, null, null)
            if (launched) WidgetPinFeedback.REQUESTED else WidgetPinFeedback.UNSUPPORTED
        }
    }.getOrDefault(WidgetPinFeedback.UNSUPPORTED)
}

/**
 * Clean, minimal Widget Studio sub-page:
 * - Pick any of the 6 home screen widgets
 * - Preview it live
 * - Direct "Add to Home Screen" button for each widget
 * - Only 3 clean controls: Theme, Style, and Curve (no show/hide clutter)
 */
@Composable
fun WidgetStudioSubPage(
    settingsState: FocusSettingsState,
    xpState: FocusXpState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalFocusTheme.current
    val haptics = rememberFocusHaptics()
    val studioState by WidgetStudioRepository.observe(context).collectAsStateWithLifecycle()
    val scheduleState by FocusScheduleRepository.observe(context).collectAsStateWithLifecycle()

    var selectedKind by remember { mutableStateOf(NothingWidgetKind.GOAL_RING) }
    var pinFeedback by remember { mutableStateOf(WidgetPinFeedback.NONE) }
    val activeConfig = studioState.configFor(selectedKind)

    LaunchedEffect(pinFeedback, selectedKind) {
        if (pinFeedback != WidgetPinFeedback.NONE) {
            delay(3600L)
            pinFeedback = WidgetPinFeedback.NONE
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Horizontal selector pills for all 6 widgets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NothingWidgetKind.entries.forEach { kind ->
                val isSelected = kind == selectedKind
                val chipInteraction = remember { MutableInteractionSource() }
                val chipScale = rememberSpringPressScale(chipInteraction, pressedScale = 0.94f)
                val chipBg by animateColorAsState(
                    targetValue = when {
                        isSelected && palette.isLiquidGlass -> Color(0xFF12161E)
                        isSelected -> palette.primary
                        else -> palette.surfaceElevated.copy(alpha = 0.85f)
                    },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    label = "widget_kind_bg_${kind.id}"
                )
                val chipFg by animateColorAsState(
                    targetValue = when {
                        isSelected && palette.isLiquidGlass -> palette.textPrimary
                        isSelected -> palette.onPrimary
                        else -> palette.textSecondary
                    },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                    label = "widget_kind_fg_${kind.id}"
                )
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .graphicsLayer {
                            scaleX = chipScale
                            scaleY = chipScale
                        }
                        .clip(RoundedCornerShape(50))
                        .background(chipBg)
                        .border(
                            width = 0.8.dp,
                            color = if (isSelected) Color.Transparent else palette.borderHighlight.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(
                            interactionSource = chipInteraction,
                            indication = null
                        ) {
                            haptics.segment()
                            selectedKind = kind
                            pinFeedback = WidgetPinFeedback.NONE
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("widget_kind_chip_${kind.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = kind.shortTitle,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = chipFg
                    )
                    Text(
                        text = kind.sizeBadge,
                        fontFamily = JetBrainsMono,
                        fontSize = 9.5.sp,
                        color = chipFg.copy(alpha = 0.72f)
                    )
                }
            }
        }

        // Live preview card + Direct Add to Home Screen button
        ThemedSettingsSectionCard(
            title = "${selectedKind.title.uppercase()} · ${selectedKind.sizeBadge}"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(palette.background.copy(alpha = 0.78f))
                        .border(
                            width = 0.8.dp,
                            color = palette.borderHighlight.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(24.dp)
                        )
                        .padding(vertical = 22.dp, horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    NothingWidgetStudioLivePreview(
                        kind = selectedKind,
                        config = activeConfig,
                        settingsState = settingsState,
                        xpState = xpState,
                        schedules = scheduleState.schedules
                    )
                }

                SettingsActionButton(
                    text = "Add to Home Screen",
                    icon = Icons.AutoMirrored.Outlined.AddToHomeScreen,
                    style = SettingsButtonStyle.PRIMARY,
                    onClick = {
                        pinFeedback = requestPinWidgetToHomeScreen(context, selectedKind)
                    },
                    testTag = "pin_widget_button"
                )

                AnimatedVisibility(
                    visible = pinFeedback != WidgetPinFeedback.NONE,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    val isOk = pinFeedback == WidgetPinFeedback.REQUESTED
                    val tint = if (isOk) palette.success else palette.textSecondary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(tint.copy(alpha = 0.12f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                            .testTag("pin_widget_feedback"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Outlined.CheckCircle else Icons.Outlined.Info,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isOk) {
                                "Confirm in the home screen prompt to place this widget."
                            } else {
                                "Long-press your home screen, open Widgets, and pick FocusLock."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }

        // ONLY 3 configurable options: Theme, Style, Curve
        ThemedSettingsSectionCard(title = "APPEARANCE") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Theme
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "THEME",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.textSecondary
                    )
                    ElasticMorphingSegmentedPill(
                        segments = remember {
                            listOf(
                                ElasticPillSegment("Nothing Mono"),
                                ElasticPillSegment("Material You")
                            )
                        },
                        selectedIndex = if (activeConfig.useNothingMono) 0 else 1,
                        onSelectIndex = { idx ->
                            haptics.segment()
                            WidgetStudioRepository.updateWidgetConfig(context, selectedKind) {
                                it.copy(useNothingMono = idx == 0)
                            }
                        },
                        height = 42.dp,
                        fontSize = 12.5.sp,
                        useElevatedContainer = true,
                        modifier = Modifier.testTag("widget_option_theme")
                    )
                }

                // 2. Style
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "STYLE",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.textSecondary
                    )
                    ElasticMorphingSegmentedPill(
                        segments = remember {
                            WidgetSurfaceStyle.entries.map { ElasticPillSegment(it.label) }
                        },
                        selectedIndex = WidgetSurfaceStyle.entries.indexOf(activeConfig.surfaceStyle).coerceAtLeast(0),
                        onSelectIndex = { idx ->
                            haptics.tick()
                            val next = WidgetSurfaceStyle.entries.getOrNull(idx) ?: WidgetSurfaceStyle.SOLID
                            WidgetStudioRepository.updateWidgetConfig(context, selectedKind) {
                                it.copy(surfaceStyle = next)
                            }
                        },
                        height = 42.dp,
                        fontSize = 12.sp,
                        useElevatedContainer = true,
                        modifier = Modifier.testTag("widget_option_style")
                    )
                }

                // 3. Curve
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CURVE",
                        fontFamily = JetBrainsMono,
                        fontSize = 10.sp,
                        letterSpacing = 1.2.sp,
                        color = palette.textSecondary
                    )
                    ElasticMorphingSegmentedPill(
                        segments = remember {
                            WidgetCornerStyle.entries.map { ElasticPillSegment(it.label) }
                        },
                        selectedIndex = WidgetCornerStyle.entries.indexOf(activeConfig.cornerStyle).coerceAtLeast(0),
                        onSelectIndex = { idx ->
                            haptics.tick()
                            val next = WidgetCornerStyle.entries.getOrNull(idx) ?: WidgetCornerStyle.PILL
                            WidgetStudioRepository.updateWidgetConfig(context, selectedKind) {
                                it.copy(cornerStyle = next)
                            }
                        },
                        height = 42.dp,
                        fontSize = 12.sp,
                        useElevatedContainer = true,
                        modifier = Modifier.testTag("widget_option_curve")
                    )
                }
            }
        }
    }
}
