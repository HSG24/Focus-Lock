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
import com.example.data.FocusSettingsRepository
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

/**
 * Shared sizing geometry between [com.example.service.DynamicIslandService] and
 * [SmallDynamicIslandPill] so the WindowManager hitbox and visible capsule stay pixel-locked.
 *
 * Scale 0.50 -> 116dp × 24dp (ultra-compact)
 * Scale 0.75 -> 152dp × 28dp (default balanced)
 * Scale 1.00 -> 188dp × 32dp (previous smallest size is now the largest)
 */
object DynamicIslandDimensions {
    const val MIN_SCALE = FocusSettingsRepository.MIN_DI_SCALE
    const val MAX_SCALE = FocusSettingsRepository.MAX_DI_SCALE
    const val MIN_WIDTH_DP = 116f
    const val MAX_WIDTH_DP = 188f
    const val MIN_HEIGHT_DP = 24f
    const val MAX_HEIGHT_DP = 32f
    const val SMALL_TOUCH_APRON_H_DP = 6f
    const val SMALL_TOUCH_APRON_BOTTOM_DP = 14f

    fun normalizedProgress(scale: Float): Float {
        val clamped = scale.coerceIn(MIN_SCALE, MAX_SCALE)
        return ((clamped - MIN_SCALE) / (MAX_SCALE - MIN_SCALE)).coerceIn(0f, 1f)
    }

    fun pillWidthDp(scale: Float, screenWidthDp: Float): Float {
        val t = normalizedProgress(scale)
        val raw = MIN_WIDTH_DP + (MAX_WIDTH_DP - MIN_WIDTH_DP) * t
        return raw.coerceAtMost((screenWidthDp - 16f).coerceAtLeast(MIN_WIDTH_DP))
    }

    fun pillHeightDp(scale: Float): Float {
        val t = normalizedProgress(scale)
        return MIN_HEIGHT_DP + (MAX_HEIGHT_DP - MIN_HEIGHT_DP) * t
    }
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
        DynamicIslandDimensions.MIN_SCALE,
        DynamicIslandDimensions.MAX_SCALE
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

/**
 * Compact capsule aligned to the front camera punch hole.
 * Uses a symmetric 3-zone wing layout (Left Wing | Center Camera Gap | Right Wing) so content
 * never clips, wraps, or touches the front camera cutout even at the smallest 116dp × 24dp size.
 * Wraps interactive pills with an invisible touch apron below/beside the capsule for effortless taps.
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

    val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(300).toFloat()
    val t = DynamicIslandDimensions.normalizedProgress(scale)
    val pillWidthDp = DynamicIslandDimensions.pillWidthDp(scale, screenWidthDp)
    val pillHeightDp = DynamicIslandDimensions.pillHeightDp(scale)
    val pillShape = RoundedCornerShape(50)
    val hPad = (7f + 4f * t).dp

    if (uiState.activeKind == ActiveIslandKind.ALIGNMENT_GUIDE) {
        // Real-location calibration guide: pure white island with crisp black outline
        // matching the exact footprint of the live Dynamic Island at the phone's camera cutout.
        Box(
            modifier = modifier
                .height(pillHeightDp.dp)
                .width(pillWidthDp.dp)
                .clip(pillShape)
                .background(Color.White)
                .border(width = 2.dp, color = Color.Black, shape = pillShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val strokePx = 1.4.dp.toPx()
                val ringRadius = (size.height * 0.25f).coerceIn(3.5.dp.toPx(), 8.dp.toPx())
                drawCircle(
                    color = Color.Black.copy(alpha = 0.85f),
                    radius = ringRadius,
                    center = Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx)
                )
                drawCircle(
                    color = Color.Black,
                    radius = 1.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
                val tickInset = 10.dp.toPx()
                val tickHalfH = (size.height * 0.16f).coerceAtLeast(2.5.dp.toPx())
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = Offset(tickInset, cy - tickHalfH),
                    end = Offset(tickInset, cy + tickHalfH),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = Offset(size.width - tickInset, cy - tickHalfH),
                    end = Offset(size.width - tickInset, cy + tickHalfH),
                    strokeWidth = strokePx
                )
            }
        }
        return
    }

    // Transparent touch apron expands the vertical tap target to 38-46dp while keeping the visible
    // pill ultra-sleek (24-32dp) and anchored to exact y = windowY.
    Box(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptics.tap()
                onClick()
            }
            .padding(
                start = DynamicIslandDimensions.SMALL_TOUCH_APRON_H_DP.dp,
                end = DynamicIslandDimensions.SMALL_TOUCH_APRON_H_DP.dp,
                bottom = DynamicIslandDimensions.SMALL_TOUCH_APRON_BOTTOM_DP.dp
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .height(pillHeightDp.dp)
                .width(pillWidthDp.dp)
                .clip(pillShape)
                .background(spec.smallPillFill)
                .background(spec.smallPillGlowBrush)
                .drawBehind {
                    if (spec.theme == DynamicIslandTheme.DOT) {
                        val step = (5.2f + 1.2f * t).dp.toPx()
                        var x = step * 0.8f
                        while (x < size.width - step * 0.5f) {
                            var y = step * 0.7f
                            while (y < size.height - step * 0.4f) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.045f),
                                    radius = 0.65.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                y += step
                            }
                            x += step
                        }
                    }
                }
                .border(width = 1.dp, brush = spec.smallPillBorder, shape = pillShape)
                .padding(horizontal = hPad),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = uiState.activeKind,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.94f, animationSpec = tween(200)))
                        .togetherWith(fadeOut(tween(150)) + scaleOut(targetScale = 0.94f, animationSpec = tween(150)))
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
                                progress = t,
                                pillWidthDp = pillWidthDp,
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
                                progress = t,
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
                                progress = t,
                                pillWidthDp = pillWidthDp,
                                ledPulse = ledPulse
                            )
                        }
                    }
                    ActiveIslandKind.NOTIFICATION_SUMMARY -> {
                        SmallNotificationSummaryContent(
                            blockerState = blockerState,
                            spec = spec,
                            progress = t,
                            pillWidthDp = pillWidthDp,
                            ledPulse = ledPulse
                        )
                    }
                    ActiveIslandKind.SETTINGS_PREVIEW -> {
                        SmallSettingsPreviewContent(
                            spec = spec,
                            progress = t,
                            ledPulse = ledPulse
                        )
                    }
                    ActiveIslandKind.ALIGNMENT_GUIDE,
                    ActiveIslandKind.NONE -> Unit
                }
            }
        }
    }
}

/**
 * Symmetric 3-zone layout keeping a clean center gap for the front camera punch hole so neither
 * wing can ever collide with the camera cutout at any width (116dp..188dp).
 */
@Composable
private fun CompactCameraWingRow(
    progress: Float,
    leftContent: @Composable () -> Unit,
    rightContent: @Composable () -> Unit
) {
    val cameraGapDp = (20f + 6f * progress).dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            leftContent()
        }
        Spacer(modifier = Modifier.width(cameraGapDp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            rightContent()
        }
    }
}

@Composable
private fun SmallEssentialAppContent(
    info: DynamicIslandEssentialApp,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    progress: Float,
    pillWidthDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val timerText = if (info.isScheduled && info.scheduledEndMs != null && info.scheduledEndMs > 0L) {
        formatCompactCountdown(info.scheduledEndMs - nowMs)
    } else {
        formatCompactElapsed(nowMs - info.sessionStartMs)
    }
    val badgeSize = (16f + 4f * progress).dp
    val iconSize = (9.5f + 2f * progress).dp
    val textSp = (9.5f + 1.5f * progress).sp

    CompactCameraWingRow(
        progress = progress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Return to Focus Lock",
                        tint = palette.primary,
                        modifier = Modifier.size(iconSize)
                    )
                }
                PulsingStatusDot(
                    color = spec.dotLedColor,
                    pulse = ledPulse,
                    dotDp = 5.5f + 1.5f * progress
                )
                if (pillWidthDp >= 166f) {
                    Text(
                        text = info.appLabel,
                        fontFamily = palette.displayFont,
                        fontSize = (9f + 1f * progress).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        rightContent = {
            Text(
                text = timerText,
                fontFamily = palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
}

@Composable
private fun SmallScheduleWarningContent(
    warning: DynamicIslandScheduleWarning,
    spec: DynamicIslandVisualSpec,
    nowMs: Long,
    progress: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val remainingMs = (warning.startTimeMs - nowMs).coerceAtLeast(0L)
    val countdownText = formatCompactCountdown(remainingMs)
    val badgeSize = (16f + 4f * progress).dp
    val iconSize = (9.5f + 2f * progress).dp
    val textSp = (9.5f + 1.5f * progress).sp

    // Small island stays super clean: icon + pulsing amber dot on left, just the countdown timer on right.
    CompactCameraWingRow(
        progress = progress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(palette.warning.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = "Upcoming Schedule",
                        tint = palette.warning,
                        modifier = Modifier.size(iconSize)
                    )
                }
                PulsingStatusDot(
                    color = palette.warning,
                    pulse = ledPulse,
                    dotDp = 5.5f + 1.5f * progress
                )
            }
        },
        rightContent = {
            Text(
                text = countdownText,
                fontFamily = palette.numeralFont,
                fontSize = textSp,
                fontWeight = FontWeight.Bold,
                color = palette.warning,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
}

@Composable
private fun SmallCelebrationContent(
    celebration: DynamicIslandCelebration,
    spec: DynamicIslandVisualSpec,
    progress: Float,
    pillWidthDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val accent = celebrationAccentColor(celebration.type, palette)
    val icon = celebrationIcon(celebration.type)
    val badgeSize = (16f + 4f * progress).dp
    val iconSize = (9.5f + 2f * progress).dp
    val compactLabel = if (pillWidthDp < 156f) {
        when (celebration.type) {
            DynamicIslandCelebrationType.STREAK -> "${celebration.streakDays}D"
            DynamicIslandCelebrationType.DAILY_GOAL -> "${celebration.goalPercent}%"
            DynamicIslandCelebrationType.RANK_UP -> "RANK+"
        }
    } else {
        celebration.badgeText.ifBlank { celebration.title }
    }

    CompactCameraWingRow(
        progress = progress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = celebration.title,
                        tint = accent,
                        modifier = Modifier.size(iconSize)
                    )
                }
                PulsingStatusDot(
                    color = accent,
                    pulse = ledPulse,
                    dotDp = 5.5f + 1.5f * progress
                )
            }
        },
        rightContent = {
            Text(
                text = compactLabel,
                fontFamily = JetBrainsMono,
                fontSize = (9f + 1.2f * progress).sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}

@Composable
private fun SmallNotificationSummaryContent(
    blockerState: NotificationBlockerState,
    spec: DynamicIslandVisualSpec,
    progress: Float,
    pillWidthDp: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val count = blockerState.totalBlockedCount
    val badgeSize = (16f + 4f * progress).dp
    val iconSize = (9.5f + 2f * progress).dp
    val countLabel = if (pillWidthDp >= 158f) "$count NEW" else "$count"

    CompactCameraWingRow(
        progress = progress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsOff,
                        contentDescription = "Blocked notifications",
                        tint = palette.primary,
                        modifier = Modifier.size(iconSize)
                    )
                }
                PulsingStatusDot(
                    color = spec.dotLedColor,
                    pulse = ledPulse,
                    dotDp = 5.5f + 1.5f * progress
                )
            }
        },
        rightContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = countLabel,
                    fontFamily = JetBrainsMono,
                    fontSize = (9.5f + 1.2f * progress).sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
                Icon(
                    imageVector = Icons.Outlined.KeyboardArrowDown,
                    contentDescription = "Expand summary",
                    tint = palette.primary,
                    modifier = Modifier.size((11f + 2f * progress).dp)
                )
            }
        }
    )
}

@Composable
private fun SmallSettingsPreviewContent(
    spec: DynamicIslandVisualSpec,
    progress: Float,
    ledPulse: Float
) {
    val palette = spec.palette
    val badgeSize = (16f + 4f * progress).dp
    val iconSize = (9.5f + 2f * progress).dp

    CompactCameraWingRow(
        progress = progress,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(CircleShape)
                        .background(palette.primary.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Live preview",
                        tint = palette.primary,
                        modifier = Modifier.size(iconSize)
                    )
                }
                PulsingStatusDot(
                    color = spec.dotLedColor,
                    pulse = ledPulse,
                    dotDp = 5.5f + 1.5f * progress
                )
            }
        },
        rightContent = {
            Text(
                text = "05:00",
                fontFamily = palette.numeralFont,
                fontSize = (9.5f + 1.5f * progress).sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary,
                maxLines = 1,
                softWrap = false,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    )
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
    val topMargin = topOffsetDp.coerceIn(4, 36).dp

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
                    ActiveIslandKind.ALIGNMENT_GUIDE,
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
    dotDp: Float
) {
    Canvas(modifier = Modifier.size(dotDp.dp)) {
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

private fun formatCompactCountdown(remainingMs: Long): String {
    val totalSec = (remainingMs.coerceAtLeast(0L) + 999L) / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0 -> String.format(Locale.US, "%dh%02d", hours, mins)
        else -> String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}

private fun formatCompactElapsed(elapsedMs: Long): String {
    val totalSec = elapsedMs.coerceAtLeast(0L) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return if (mins >= 60L) {
        val hours = mins / 60L
        val remMins = mins % 60L
        String.format(Locale.US, "%dh%02d", hours, remMins)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
