package com.example.ui.components

import android.content.Context
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CenterFocusWeak
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DynamicIslandTheme
import com.example.data.FocusSettingsState
import com.example.data.NotificationBlockerState
import com.example.service.ActiveIslandKind
import com.example.service.DynamicIslandCelebration
import com.example.service.DynamicIslandCelebrationType
import com.example.service.DynamicIslandEssentialApp
import com.example.service.DynamicIslandScheduleWarning
import com.example.service.DynamicIslandUiState
import com.example.ui.theme.AppVisualTheme
import com.example.ui.theme.FocusThemePalette
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalFocusTheme
import com.example.ui.theme.PlusJakartaSans
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class DynamicIslandVisualSpec(
    val theme: DynamicIslandTheme,
    val palette: FocusThemePalette,
    val smallPillFill: Color,
    val smallPillGlowBrush: Brush,
    val smallPillBorder: Brush,
    val largeCardFill: Color,
    val largeCardSubFill: Color,
    val largeCardBorder: Brush,
    val scrimColor: Color,
    val dotLedColor: Color
)

@Composable
fun rememberDynamicIslandVisualSpec(theme: DynamicIslandTheme): DynamicIslandVisualSpec {
    val context = LocalContext.current
    return remember(context, theme) {
        buildDynamicIslandVisualSpec(context, theme)
    }
}

fun buildDynamicIslandVisualSpec(
    context: Context,
    theme: DynamicIslandTheme
): DynamicIslandVisualSpec {
    if (theme == DynamicIslandTheme.DOT) {
        val dotPalette = FocusThemePalette.NothingDot.copy(
            surface = Color(0xEC08080A),
            surfaceElevated = Color(0xDC131318),
            pillGlassFill = Color(0xF6020203),
            border = Color(0xFF282832),
            borderHighlight = Color(0xFF424250)
        )
        return DynamicIslandVisualSpec(
            theme = DynamicIslandTheme.DOT,
            palette = dotPalette,
            smallPillFill = Color(0xF7000000),
            smallPillGlowBrush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0x2ED71921),
                    Color(0x00000000),
                    Color(0x1FD71921)
                )
            ),
            smallPillBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x46FFFFFF),
                    Color(0x22FFFFFF),
                    Color(0x44D71921)
                )
            ),
            largeCardFill = Color(0xEB070709),
            largeCardSubFill = Color(0xCC131318),
            largeCardBorder = Brush.verticalGradient(
                colors = listOf(
                    Color(0x48FFFFFF),
                    Color(0x1CFFFFFF),
                    Color(0x4AD71921)
                )
            ),
            scrimColor = Color.Black.copy(alpha = 0.54f),
            dotLedColor = Color(0xFFD71921)
        )
    }

    val dynColors: ColorScheme? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { dynamicDarkColorScheme(context) }.getOrNull()
    } else {
        null
    }

    val primary = dynColors?.primary ?: Color(0xFFA8C7FA)
    val onPrimary = dynColors?.onPrimary ?: Color(0xFF062E6F)
    val primaryContainer = dynColors?.primaryContainer ?: Color(0xFF1F3A60)
    val secondary = dynColors?.secondary ?: Color(0xFFBEC6DC)
    val tertiary = dynColors?.tertiary ?: Color(0xFFDDBCE0)
    val surface = (dynColors?.surfaceContainerHigh ?: dynColors?.surface ?: Color(0xFF141822)).copy(alpha = 0.90f)
    val surfaceElevated = (dynColors?.surfaceContainerHighest ?: dynColors?.surfaceVariant ?: Color(0xFF1E2433)).copy(alpha = 0.88f)
    val textPrimary = dynColors?.onSurface ?: Color(0xFFF1F3FA)
    val textSecondary = dynColors?.onSurfaceVariant ?: Color(0xFFB4BCCD)
    val outline = dynColors?.outlineVariant ?: Color(0xFF3E4659)

    val matPalette = FocusThemePalette(
        theme = AppVisualTheme.LIQUID_GLASS,
        background = Color(0xFF0B0E14),
        surface = surface,
        surfaceElevated = surfaceElevated,
        pillGlassFill = surface.copy(alpha = 0.95f),
        border = outline.copy(alpha = 0.50f),
        borderHighlight = primary.copy(alpha = 0.34f),
        primary = primary,
        primarySecondary = secondary,
        primaryDeep = primaryContainer,
        primaryGlow = primaryContainer.copy(alpha = 0.45f),
        primaryContainer = primaryContainer.copy(alpha = 0.68f),
        primaryBorderTint = primary.copy(alpha = 0.38f),
        onPrimary = onPrimary,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        success = tertiary,
        warning = Color(0xFFF6C65B),
        error = Color(0xFFFF6E75),
        displayFont = PlusJakartaSans,
        numeralFont = JetBrainsMono,
        bodyFont = PlusJakartaSans,
        isLiquidGlass = false
    )

    return DynamicIslandVisualSpec(
        theme = DynamicIslandTheme.MATERIAL_YOU,
        palette = matPalette,
        smallPillFill = (dynColors?.surfaceContainerLowest ?: Color(0xFF0D1017)).copy(alpha = 0.96f),
        smallPillGlowBrush = Brush.horizontalGradient(
            colors = listOf(
                primaryContainer.copy(alpha = 0.42f),
                Color.Transparent,
                tertiary.copy(alpha = 0.24f)
            )
        ),
        smallPillBorder = Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.42f),
                outline.copy(alpha = 0.36f),
                primaryContainer.copy(alpha = 0.50f)
            )
        ),
        largeCardFill = surface,
        largeCardSubFill = surfaceElevated,
        largeCardBorder = Brush.verticalGradient(
            colors = listOf(
                primary.copy(alpha = 0.44f),
                outline.copy(alpha = 0.30f),
                primaryContainer.copy(alpha = 0.48f)
            )
        ),
        scrimColor = Color.Black.copy(alpha = 0.48f),
        dotLedColor = primary
    )
}

@Composable
fun DynamicIslandOverlayRoot(
    uiState: DynamicIslandUiState,
    settings: FocusSettingsState,
    blockerState: NotificationBlockerState,
    onIslandClick: () -> Unit,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit,
    onReturnToLock: () -> Unit
) {
    val spec = rememberDynamicIslandVisualSpec(settings.dynamicIslandTheme)
    val scale = settings.dynamicIslandScale.coerceIn(
        FocusSettingsRepositorySafeBounds.MIN_SCALE,
        FocusSettingsRepositorySafeBounds.MAX_SCALE
    )
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val needsSecondTicker = uiState.activeKind == ActiveIslandKind.ESSENTIAL_APP ||
        uiState.activeKind == ActiveIslandKind.SCHEDULE_WARNING ||
        uiState.activeKind == ActiveIslandKind.SETTINGS_PREVIEW

    LaunchedEffect(needsSecondTicker) {
        if (!needsSecondTicker) return@LaunchedEffect
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    CompositionLocalProvider(LocalFocusTheme provides spec.palette) {
        if (uiState.isExpanded && uiState.canExpandOnTap) {
            ExpandedLargeIslandOverlay(
                uiState = uiState,
                spec = spec,
                blockerState = blockerState,
                nowMs = nowMs,
                topOffsetDp = settings.dynamicIslandTopOffsetDp,
                onIslandClick = onIslandClick,
                onOutsideClick = onOutsideClick,
                onStartScheduleNow = onStartScheduleNow,
                onDismissNotificationSummary = onDismissNotificationSummary,
                onDismissCelebration = onDismissCelebration
            )
        } else {
            SmallDynamicIslandPill(
                uiState = uiState,
                spec = spec,
                blockerState = blockerState,
                nowMs = nowMs,
                scale = scale,
                onClick = {
                    if (uiState.activeKind == ActiveIslandKind.ESSENTIAL_APP) {
                        onReturnToLock()
                    } else {
                        onIslandClick()
                    }
                }
            )
        }
    }
}

private object FocusSettingsRepositorySafeBounds {
    const val MIN_SCALE = 0.75f
    const val MAX_SCALE = 1.35f
}

/**
 * Compact capsule aligned to the front camera punch hole.
 * Uses explicit scaled dimensions rather than scale transformations so Android's
 * WindowManager WRAP_CONTENT hitbox matches the pill pixel-for-pixel.
 */
@Composable
fun SmallDynamicIslandPill(
    uiState: DynamicIslandUiState,
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    nowMs: Long,
    scale: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberFocusHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "small_island_press"
    )

    val inf = rememberInfiniteTransition(label = "island_led")
    val ledPulse by inf.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "led_pulse"
    )

    val pillShape = RoundedCornerShape(50)
    val pillHeight = (36f * scale).dp
    val hPad = (12f * scale).dp
    val minPillWidth = (182f * scale).dp
    val maxPillWidth = (318f * scale).dp

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .height(pillHeight)
            .widthIn(min = minPillWidth, max = maxPillWidth)
            .clip(pillShape)
            .background(spec.smallPillFill)
            .background(spec.smallPillGlowBrush)
            .drawBehind {
                if (spec.theme == DynamicIslandTheme.DOT) {
                    val step = 6.dp.toPx() * scale
                    var x = step * 0.8f
                    while (x < size.width - step * 0.5f) {
                        var y = step * 0.7f
                        while (y < size.height - step * 0.4f) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.045f),
                                radius = (0.75f * scale).dp.toPx(),
                                center = Offset(x, y)
                            )
                            y += step
                        }
                        x += step
                    }
                }
            }
            .border(width = 1.dp, brush = spec.smallPillBorder, shape = pillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.tap()
                onClick()
            }
            .padding(horizontal = hPad),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = uiState.activeKind,
            transitionSpec = {
                (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220)))
                    .togetherWith(fadeOut(tween(160)) + scaleOut(targetScale = 0.94f, animationSpec = tween(160)))
            },
            label = "small_island_mode"
        ) { kind ->
            when (kind) {
                ActiveIslandKind.ESSENTIAL_APP -> {
                    val info = uiState.essentialApp
                    if (info != null) {
                        SmallEssentialAppContent(
                            info = info,
                            spec = spec,
                            nowMs = nowMs,
                            scale = scale,
                            ledPulse = ledPulse
                        )
                    }
                }
                ActiveIslandKind.SCHEDULE_WARNING -> {
                    val warning = uiState.scheduleWarning
                    if (warning != null) {
                        SmallScheduleWarningContent(
                            warning = warning,
                            spec = spec,
                            nowMs = nowMs,
                            scale = scale,
                            ledPulse = ledPulse
                        )
                    }
                }
                ActiveIslandKind.CELEBRATION -> {
                    val cel = uiState.activeCelebration
                    if (cel != null) {
                        SmallCelebrationContent(
                            celebration = cel,
                            spec = spec,
                            scale = scale,
                            ledPulse = ledPulse
                        )
                    }
                }
                ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                    SmallNotificationSummaryContent(
                        blockerState = blockerState,
                        spec = spec,
                        scale = scale,
                        ledPulse = ledPulse
                    )
                }
                ActiveIslandKind.SETTINGS_PREVIEW -> {
                    SmallSettingsPreviewContent(
                        spec = spec,
                        scale = scale,
                        ledPulse = ledPulse
                    )
                }
                ActiveIslandKind.NONE -> Unit
            }
        }
    }
}

@Composable
private fun SmallEssentialAppContent(
    info: DynamicIslandEssentialApp,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    scale: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val timerText = if (info.isScheduled && info.scheduledEndMs != null && info.scheduledEndMs > 0L) {
        formatShortCountdown(info.scheduledEndMs - nowMs)
    } else {
        formatElapsed(nowMs - info.sessionStartMs)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size((20f * scale).dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Return to Focus Lock",
                    tint = palette.primary,
                    modifier = Modifier.size((11f * scale).dp)
                )
            }
            Text(
                text = info.appLabel.uppercase(),
                fontFamily = palette.displayFont,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (0.5f * scale).sp,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Camera punch-hole clear space bridge
        Spacer(modifier = Modifier.width((20f * scale).dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
        ) {
            PulsingStatusDot(
                color = spec.dotLedColor,
                pulse = ledPulse,
                scale = scale
            )
            Text(
                text = timerText,
                fontFamily = palette.numeralFont,
                fontSize = (11f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun SmallScheduleWarningContent(
    warning: DynamicIslandScheduleWarning,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    scale: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val countdownText = formatShortCountdown(remainingMs)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size((20f * scale).dp)
                    .clip(CircleShape)
                    .background(palette.warning.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = "Upcoming Schedule",
                    tint = palette.warning,
                    modifier = Modifier.size((12f * scale).dp)
                )
            }
            Text(
                text = warning.scheduleName,
                fontFamily = palette.displayFont,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width((18f * scale).dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
        ) {
            PulsingStatusDot(
                color = palette.warning,
                pulse = ledPulse,
                scale = scale
            )
            Text(
                text = countdownText,
                fontFamily = palette.numeralFont,
                fontSize = (11.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.warning,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Expand",
                tint = palette.textSecondary,
                modifier = Modifier.size((13f * scale).dp)
            )
        }
    }
}

@Composable
private fun SmallCelebrationContent(
    celebration: DynamicIslandCelebration,
    spec: DynamicIslandVisualSpec,
    scale: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val accent = celebrationAccentColor(celebration.type, palette)
    val icon = celebrationIcon(celebration.type)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size((20f * scale).dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size((12f * scale).dp)
                )
            }
            Text(
                text = celebration.title,
                fontFamily = palette.displayFont,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width((16f * scale).dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
        ) {
            PulsingStatusDot(color = accent, pulse = ledPulse, scale = scale)
            if (celebration.badgeText.isNotBlank()) {
                Text(
                    text = celebration.badgeText,
                    fontFamily = JetBrainsMono,
                    fontSize = (9.5f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun SmallNotificationSummaryContent(
    blockerState: NotificationBlockerState,
    spec: DynamicIslandVisualSpec,
    scale: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val count = blockerState.totalBlockedCount

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((6f * scale).dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Box(
                modifier = Modifier
                    .size((20f * scale).dp)
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = "Blocked notifications",
                    tint = palette.primary,
                    modifier = Modifier.size((12f * scale).dp)
                )
            }
            Text(
                text = "$count Silenced",
                fontFamily = palette.displayFont,
                fontSize = (10.5f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width((20f * scale).dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
        ) {
            PulsingStatusDot(color = spec.dotLedColor, pulse = ledPulse, scale = scale)
            Text(
                text = "OPEN",
                fontFamily = JetBrainsMono,
                fontSize = (9.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (0.4f * scale).sp,
                color = palette.primary
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Expand summary",
                tint = palette.primary,
                modifier = Modifier.size((13f * scale).dp)
            )
        }
    }
}

@Composable
private fun SmallSettingsPreviewContent(
    spec: DynamicIslandVisualSpec,
    scale: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((5f * scale).dp)
        ) {
            PulsingStatusDot(color = spec.dotLedColor, pulse = ledPulse, scale = scale)
            Text(
                text = if (spec.theme == DynamicIslandTheme.DOT) "DOT MATRIX" else "MATERIAL U",
                fontFamily = palette.displayFont,
                fontSize = (10f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }

        // Camera punch-hole alignment reticle in center
        Icon(
            imageVector = Icons.Outlined.CenterFocusWeak,
            contentDescription = "Punch hole center alignment",
            tint = palette.primary.copy(alpha = 0.85f),
            modifier = Modifier.size((14f * scale).dp)
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy((4f * scale).dp)
        ) {
            Text(
                text = "ALIGN",
                fontFamily = JetBrainsMono,
                fontSize = (9.5f * scale).sp,
                fontWeight = FontWeight.Bold,
                color = palette.textSecondary
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Tap to preview expanded",
                tint = palette.primary,
                modifier = Modifier.size((12f * scale).dp)
            )
        }
    }
}

/**
 * Full-screen scrim + expanded Large Island covering the full status bar region.
 * Tapping anywhere outside the expanded island collapses/closes it per user spec.
 */
@Composable
private fun ExpandedLargeIslandOverlay(
    uiState: DynamicIslandUiState,
    spec: DynamicIslandVisualSpec,
    blockerState: NotificationBlockerState,
    nowMs: Long,
    topOffsetDp: Int,
    onIslandClick: () -> Unit,
    onOutsideClick: () -> Unit,
    onStartScheduleNow: () -> Unit,
    onDismissNotificationSummary: () -> Unit,
    onDismissCelebration: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val outsideInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }
    val cardShape = remember { RoundedCornerShape(30.dp) }
    val topMargin = topOffsetDp.coerceIn(4, 14).dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(spec.scrimColor)
            .clickable(
                interactionSource = outsideInteraction,
                indication = null
            ) {
                haptics.tick()
                onOutsideClick()
            }
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = topMargin, start = 10.dp, end = 10.dp)
                .clip(cardShape)
                .background(spec.largeCardFill)
                .drawBehind {
                    if (spec.theme == DynamicIslandTheme.DOT) {
                        val step = 12.dp.toPx()
                        var x = step * 0.8f
                        while (x < size.width - step * 0.5f) {
                            var y = step * 0.8f
                            while (y < size.height - step * 0.5f) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.036f),
                                    radius = 0.85.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                        // Signature Nothing crimson corner telemetry micro-LEDs
                        val inset = 14.dp.toPx()
                        drawCircle(
                            color = Color(0xCCD71921),
                            radius = 1.6.dp.toPx(),
                            center = Offset(size.width - inset, inset)
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to palette.primary.copy(alpha = 0.14f),
                                0.35f to Color.Transparent
                            )
                        )
                    }
                }
                .border(width = 1.dp, brush = spec.largeCardBorder, shape = cardShape)
                .clickable(
                    interactionSource = cardInteraction,
                    indication = null
                ) {
                    // Consume card background taps so they don't bubble to outside scrim
                }
                .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top camera punch-hole bridge indicator
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (spec.theme == DynamicIslandTheme.DOT) {
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD71921))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(palette.borderHighlight.copy(alpha = 0.72f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .clip(CircleShape)
                                .background(palette.textSecondary.copy(alpha = 0.55f))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.42f))
                        )
                    }
                }
                when (uiState.activeKind) {
                    ActiveIslandKind.SCHEDULE_WARNING -> {
                        val warning = uiState.scheduleWarning
                        if (warning != null) {
                            LargeScheduleWarningCardContent(
                                warning = warning,
                                spec = spec,
                                nowMs = nowMs,
                                onCollapse = onIslandClick,
                                onStartNow = onStartScheduleNow
                            )
                        }
                    }
                    ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                        LargeNotificationSummaryCardContent(
                            blockerState = blockerState,
                            spec = spec,
                            onCollapse = onIslandClick,
                            onOkDismiss = onDismissNotificationSummary
                        )
                    }
                    ActiveIslandKind.CELEBRATION -> {
                        val cel = uiState.activeCelebration
                        if (cel != null) {
                            LargeCelebrationCardContent(
                                celebration = cel,
                                spec = spec,
                                onDismiss = onDismissCelebration
                            )
                        }
                    }
                    ActiveIslandKind.SETTINGS_PREVIEW -> {
                        LargeSettingsPreviewCardContent(
                            spec = spec,
                            onCollapse = onIslandClick
                        )
                    }
                    ActiveIslandKind.ESSENTIAL_APP,
                    ActiveIslandKind.NONE -> Unit
                }
            }
        }
    }
}

@Composable
private fun LargeScheduleWarningCardContent(
    warning: DynamicIslandScheduleWarning,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    onCollapse: () -> Unit,
    onStartNow: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val totalLeadMs = (warning.warningMinutesBefore.coerceAtLeast(1) * 60_000L).toFloat()
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val progress = (1f - (remainingMs.toFloat() / totalLeadMs)).coerceIn(0f, 1f)
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(palette.warning.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = palette.warning,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = if (spec.theme == DynamicIslandTheme.DOT) "SCHEDULE COUNTDOWN" else "Upcoming Focus Block",
                    fontFamily = if (spec.theme == DynamicIslandTheme.DOT) JetBrainsMono else palette.bodyFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (spec.theme == DynamicIslandTheme.DOT) 1.sp else 0.sp,
                    color = palette.warning
                )
                Text(
                    text = warning.scheduleName,
                    fontFamily = palette.displayFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = {
                haptics.tick()
                onCollapse()
            },
            shape = CircleShape,
            color = spec.largeCardSubFill
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = "Collapse to small island",
                tint = palette.textSecondary,
                modifier = Modifier.padding(8.dp).size(18.dp)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Starts in",
                        fontFamily = palette.bodyFont,
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = formatShortCountdown(remainingMs),
                        fontFamily = palette.numeralFont,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Scheduled window",
                        fontFamily = palette.bodyFont,
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                    Text(
                        text = "${timeFmt.format(Date(warning.startTimeMs))} → ${timeFmt.format(Date(warning.endTimeMs))}",
                        fontFamily = JetBrainsMono,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary
                    )
                }
            }

            // Segmented dot track in Dot theme, sleek rounded bar in Material You
            if (spec.theme == DynamicIslandTheme.DOT) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val dotCount = 28
                    val radius = 2.1.dp.toPx()
                    val step = (size.width - radius * 2f) / (dotCount - 1).coerceAtLeast(1)
                    val litCount = (progress * dotCount).toInt().coerceIn(1, dotCount)
                    val cy = size.height * 0.5f
                    for (i in 0 until dotCount) {
                        val cx = radius + i * step
                        val isLit = i < litCount
                        drawCircle(
                            color = if (isLit) palette.warning else palette.borderHighlight.copy(alpha = 0.45f),
                            radius = if (isLit) radius else radius * 0.72f,
                            center = Offset(cx, cy)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.border.copy(alpha = 0.6f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(0.04f))
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(palette.warning)
                    )
                }
            }
        }
    }

    Button(
        onClick = {
            haptics.confirm()
            onStartNow()
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onPrimary
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Lock,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Start Now",
            fontFamily = palette.bodyFont,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun LargeNotificationSummaryCardContent(
    blockerState: NotificationBlockerState,
    spec: DynamicIslandVisualSpec,
    onCollapse: () -> Unit,
    onOkDismiss: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val listMaxHeight = (screenHeightDp * 0.44f).coerceIn(220f, 390f).dp

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BlockedNotificationSummaryContent(
            blockerState = blockerState,
            palette = palette,
            maxListHeight = listMaxHeight,
            headerIconSize = 40.dp
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = {
                haptics.tick()
                onCollapse()
            },
            shape = RoundedCornerShape(50),
            color = spec.largeCardSubFill,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.height(48.dp)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowUp,
                    contentDescription = "Minimize to small island",
                    tint = palette.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Button(
            onClick = {
                haptics.confirm()
                onOkDismiss()
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "OK",
                fontFamily = palette.bodyFont,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun LargeCelebrationCardContent(
    celebration: DynamicIslandCelebration,
    spec: DynamicIslandVisualSpec,
    onDismiss: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()
    val accent = celebrationAccentColor(celebration.type, palette)
    val icon = celebrationIcon(celebration.type)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = celebration.badgeText,
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = accent
            )
            Text(
                text = celebration.title,
                fontFamily = palette.displayFont,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Text(
                text = celebration.subtitle,
                fontFamily = palette.bodyFont,
                fontSize = 12.5.sp,
                color = palette.textSecondary
            )
        }

        Surface(
            onClick = {
                haptics.tap()
                onDismiss()
            },
            shape = CircleShape,
            color = spec.largeCardSubFill
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss celebration",
                tint = palette.textSecondary,
                modifier = Modifier.padding(8.dp).size(18.dp)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatChip(label = "RANK", value = celebration.rankTitle.ifBlank { "Initiate" }, color = palette.primary)
            StatChip(label = "STREAK", value = "${celebration.streakDays}d", color = palette.warning)
            StatChip(label = "TODAY", value = "${celebration.goalPercent}%", color = palette.success)
            if (celebration.xpDeltaText.isNotBlank()) {
                StatChip(label = "XP", value = celebration.xpDeltaText, color = accent)
            }
        }
    }

    Button(
        onClick = {
            haptics.confirm()
            onDismiss()
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = Color.Black
        ),
        modifier = Modifier.fillMaxWidth().height(46.dp)
    ) {
        Text(
            text = "Keep Going",
            fontFamily = palette.bodyFont,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun LargeSettingsPreviewCardContent(
    spec: DynamicIslandVisualSpec,
    onCollapse: () -> Unit
) {
    val palette = spec.palette
    val haptics = rememberFocusHaptics()

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (spec.theme == DynamicIslandTheme.DOT) "DOT LARGE ISLAND" else "MATERIAL YOU LARGE ISLAND",
                fontFamily = JetBrainsMono,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = palette.primary
            )
            Text(
                text = "Status Bar Translucent Preview",
                fontFamily = palette.displayFont,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
        }

        Surface(
            onClick = {
                haptics.tick()
                onCollapse()
            },
            shape = CircleShape,
            color = spec.largeCardSubFill
        ) {
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowUp,
                contentDescription = "Collapse preview",
                tint = palette.textSecondary,
                modifier = Modifier.padding(8.dp).size(18.dp)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = spec.largeCardSubFill,
        border = BorderStroke(1.dp, palette.border.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Schedule warnings, milestone celebrations, and your silenced notification digest expand right over the status bar like this. Tap anywhere outside to collapse.",
            fontFamily = palette.bodyFont,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            color = palette.textSecondary,
            modifier = Modifier.padding(14.dp)
        )
    }

    Button(
        onClick = {
            haptics.tap()
            onCollapse()
        },
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.onPrimary
        ),
        modifier = Modifier.fillMaxWidth().height(44.dp)
    ) {
        Text("Back to Small Island", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun StatChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = JetBrainsMono,
            fontSize = 9.sp,
            letterSpacing = 0.7.sp,
            color = Color(0xFF9494A0)
        )
        Text(
            text = value,
            fontFamily = JetBrainsMono,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun PulsingStatusDot(
    color: Color,
    pulse: Float,
    scale: Float
) {
    Canvas(modifier = Modifier.size((8f * scale).dp)) {
        drawCircle(
            color = color.copy(alpha = 0.28f * pulse),
            radius = size.minDimension * 0.5f
        )
        drawCircle(
            color = color.copy(alpha = 0.72f + 0.28f * pulse),
            radius = size.minDimension * 0.28f
        )
    }
}

private fun celebrationAccentColor(
    type: DynamicIslandCelebrationType,
    palette: FocusThemePalette
): Color = when (type) {
    DynamicIslandCelebrationType.RANK_UP -> palette.primary
    DynamicIslandCelebrationType.DAILY_GOAL -> palette.success
    DynamicIslandCelebrationType.STREAK -> palette.warning
}

private fun celebrationIcon(type: DynamicIslandCelebrationType) = when (type) {
    DynamicIslandCelebrationType.RANK_UP -> Icons.Outlined.Bolt
    DynamicIslandCelebrationType.DAILY_GOAL -> Icons.Outlined.EmojiEvents
    DynamicIslandCelebrationType.STREAK -> Icons.Outlined.LocalFireDepartment
}

private fun formatShortCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%dh %02dm", hours, mins)
        else -> String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatElapsed(elapsedMs: Long): String {
    val totalSec = elapsedMs.coerceAtLeast(0L) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (mins >= 60L) {
        val hours = mins / 60L
        val remMins = mins % 60L
        String.format(Locale.US, "%dh %02dm", hours, remMins)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
